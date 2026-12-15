package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.AudioFileEntity
import com.example.data.local.SupplicationCatalog
import com.example.domain.model.ContinueMode
import com.example.domain.model.RepeatMode
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import java.io.File

data class PlaybackUiState(
    val supplicationId: String = SupplicationCatalog.DUA_SABAH_ID,
    val supplicationTitle: String = "دعاء الصباح",
    val readerId: String = SupplicationCatalog.READER_HAMAD_ID,
    val readerName: String = "حمد أبو علي",
    val currentSectionNumber: Int = 1,
    val totalSections: Int = 13,
    val activeAudioId: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isOfflinePlayback: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: RepeatMode = RepeatMode.NONE,
    val repeatTargetCount: Int = 1,
    val remainingRepeats: Int = 0,
    val rangeStartSection: Int = 1,
    val rangeEndSection: Int = 5,
    val continueMode: ContinueMode = ContinueMode.AUTO_NEXT,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class PlaybackController(
    context: Context,
    private val onPersistState: (PlaybackUiState) -> Unit = {}
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressPollingJob: Job? = null

    private var currentPlaylistFiles: List<AudioFileEntity> = emptyList()
    private var lastPersistTimestamp = 0L

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                startPolling()
            } else {
                stopPolling()
                persistSnapshot(force = true)
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val controller = mediaController ?: return
            _uiState.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = controller.duration.coerceAtLeast(0L)
                )
            }
            if (playbackState == Player.STATE_ENDED) {
                handleTrackEnded()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val controller = mediaController ?: return
            val index = controller.currentMediaItemIndex
            val matched = currentPlaylistFiles.getOrNull(index)
            if (matched != null) {
                _uiState.update {
                    it.copy(
                        activeAudioId = matched.id,
                        currentSectionNumber = if (matched.sectionNumber > 0) matched.sectionNumber else it.currentSectionNumber,
                        isOfflinePlayback = isLocalFileReady(matched)
                    )
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.e("PlaybackController", "ExoPlayer error: ${error.errorCodeName}", error)
            _uiState.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "تعذر تشغيل الملف الصوتي. تأكد من الاتصال أو من تحميل الملف محلياً."
                )
            }
        }
    }

    suspend fun ensureConnected(): MediaController? {
        mediaController?.let { return it }
        return try {
            val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
            val future = controllerFuture ?: MediaController.Builder(appContext, token).buildAsync().also {
                controllerFuture = it
            }
            val controller = future.await()
            if (mediaController == null) {
                mediaController = controller
                controller.addListener(playerListener)
                controller.setPlaybackSpeed(_uiState.value.playbackSpeed)
            }
            controller
        } catch (e: Exception) {
            Log.e("PlaybackController", "Failed to connect MediaController", e)
            null
        }
    }

    fun restoreSavedPreferences(
        readerId: String,
        readerName: String,
        speed: Float,
        repeatMode: RepeatMode,
        repeatCount: Int,
        rangeStart: Int,
        rangeEnd: Int,
        lastSupplicationId: String,
        lastSectionNumber: Int,
        lastPositionMs: Long
    ) {
        _uiState.update {
            it.copy(
                readerId = readerId,
                readerName = readerName,
                playbackSpeed = speed,
                repeatMode = repeatMode,
                repeatTargetCount = repeatCount,
                remainingRepeats = if (repeatMode == RepeatMode.NONE) 0 else repeatCount,
                rangeStartSection = rangeStart,
                rangeEndSection = rangeEnd,
                supplicationId = lastSupplicationId,
                supplicationTitle = if (lastSupplicationId == SupplicationCatalog.DUA_KUMAYL_ID) "دعاء كميل" else "دعاء الصباح",
                currentSectionNumber = lastSectionNumber,
                positionMs = lastPositionMs
            )
        }
        mediaController?.setPlaybackSpeed(speed)
    }

    fun playAudio(
        supplicationId: String,
        supplicationTitle: String,
        totalSections: Int,
        readerId: String,
        readerName: String,
        sectionNumber: Int,
        availableFiles: List<AudioFileEntity>,
        resumeFromPositionMs: Long = 0L
    ) {
        scope.launch {
            val state = _uiState.value
            val resolvedFiles = resolvePlaylist(
                availableFiles = availableFiles,
                supplicationId = supplicationId,
                readerId = readerId,
                targetSection = sectionNumber,
                repeatMode = state.repeatMode,
                rangeStart = state.rangeStartSection,
                rangeEnd = state.rangeEndSection
            )

            if (resolvedFiles.isEmpty()) {
                _uiState.update {
                    it.copy(
                        supplicationId = supplicationId,
                        supplicationTitle = supplicationTitle,
                        totalSections = totalSections,
                        readerId = readerId,
                        readerName = readerName,
                        currentSectionNumber = sectionNumber.coerceAtLeast(1),
                        isPlaying = false,
                        errorMessage = "لا يوجد تسجيل صوتي موثّق مضاف للقارئ «$readerName» في هذا الدعاء بعد. يمكنك إضافة رابط التسجيل المأذون به أو استيراد ملف صوتي من جهازك."
                    )
                }
                return@launch
            }

            val controller = ensureConnected() ?: run {
                _uiState.update { it.copy(errorMessage = "تعذر تشغيل خدمة الصوت في الخلفية") }
                return@launch
            }

            currentPlaylistFiles = resolvedFiles
            val mediaItems = resolvedFiles.map { file ->
                val uri = resolvePlayableUri(file)
                val titleLabel = if (file.sectionNumber > 0) {
                    "$supplicationTitle — المقطع ${file.sectionNumber}"
                } else {
                    supplicationTitle
                }
                MediaItem.Builder()
                    .setMediaId(file.id)
                    .setUri(uri)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(titleLabel)
                            .setArtist(readerName)
                            .setAlbumTitle("رفقة الذكر")
                            .build()
                    )
                    .build()
            }

            val startIndex = resolvedFiles.indexOfFirst { it.sectionNumber == sectionNumber }
                .takeIf { it >= 0 } ?: 0

            val firstFile = resolvedFiles[startIndex]
            val initialRemaining = when (state.repeatMode) {
                RepeatMode.NONE -> 0
                RepeatMode.INFINITE -> -1
                else -> (state.repeatTargetCount - 1).coerceAtLeast(0)
            }

            _uiState.update {
                it.copy(
                    supplicationId = supplicationId,
                    supplicationTitle = supplicationTitle,
                    totalSections = totalSections,
                    readerId = readerId,
                    readerName = readerName,
                    currentSectionNumber = if (firstFile.sectionNumber > 0) firstFile.sectionNumber else sectionNumber.coerceAtLeast(1),
                    activeAudioId = firstFile.id,
                    isOfflinePlayback = isLocalFileReady(firstFile),
                    remainingRepeats = initialRemaining,
                    errorMessage = null,
                    statusMessage = if (isLocalFileReady(firstFile)) "تشغيل محلي دون إنترنت" else null
                )
            }

            controller.setMediaItems(mediaItems, startIndex, resumeFromPositionMs)
            controller.setPlaybackSpeed(_uiState.value.playbackSpeed)
            controller.prepare()
            controller.play()
        }
    }

    private fun resolvePlaylist(
        availableFiles: List<AudioFileEntity>,
        supplicationId: String,
        readerId: String,
        targetSection: Int,
        repeatMode: RepeatMode,
        rangeStart: Int,
        rangeEnd: Int
    ): List<AudioFileEntity> {
        val matching = availableFiles.filter {
            it.readerId == readerId && it.supplicationId == supplicationId
        }.sortedBy { it.sectionNumber }

        if (matching.isEmpty()) return emptyList()

        val perSection = matching.filter { it.sectionNumber > 0 }
        val fullTrack = matching.firstOrNull { it.sectionNumber == 0 }

        return when {
            repeatMode == RepeatMode.SECTION_RANGE && perSection.isNotEmpty() -> {
                val min = minOf(rangeStart, rangeEnd)
                val max = maxOf(rangeStart, rangeEnd)
                perSection.filter { it.sectionNumber in min..max }.ifEmpty { perSection }
            }
            repeatMode == RepeatMode.SINGLE_SECTION && perSection.isNotEmpty() -> {
                listOfNotNull(perSection.firstOrNull { it.sectionNumber == targetSection } ?: perSection.firstOrNull())
            }
            perSection.isNotEmpty() -> perSection
            fullTrack != null -> listOf(fullTrack)
            else -> emptyList()
        }
    }

    private fun handleTrackEnded() {
        val controller = mediaController ?: return
        val state = _uiState.value
        when (state.repeatMode) {
            RepeatMode.INFINITE -> {
                controller.seekTo(0, 0L)
                controller.play()
            }
            RepeatMode.SINGLE_SECTION, RepeatMode.SECTION_RANGE, RepeatMode.FULL_SUPPLICATION -> {
                if (state.remainingRepeats > 0) {
                    _uiState.update { it.copy(remainingRepeats = it.remainingRepeats - 1) }
                    controller.seekTo(0, 0L)
                    controller.play()
                } else {
                    _uiState.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                    persistSnapshot(force = true)
                }
            }
            RepeatMode.NONE -> {
                if (state.continueMode == ContinueMode.REPLAY_CURRENT) {
                    controller.seekToCurrentPositionZero()
                    controller.play()
                } else {
                    _uiState.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                    persistSnapshot(force = true)
                }
            }
        }
    }

    private fun MediaController.seekToCurrentPositionZero() {
        seekTo(currentMediaItemIndex, 0L)
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_ENDED) {
                controller.seekTo(0, 0L)
            }
            controller.play()
        }
    }

    fun pause() {
        mediaController?.pause()
    }

    fun resume() {
        mediaController?.play()
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        controller.seekTo(positionMs.coerceAtLeast(0L))
        _uiState.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
        persistSnapshot(force = true)
    }

    fun seekToNextSection(): Int {
        val controller = mediaController
        val state = _uiState.value
        if (controller != null && controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        }
        val next = (state.currentSectionNumber + 1).coerceAtMost(state.totalSections)
        _uiState.update { it.copy(currentSectionNumber = next) }
        persistSnapshot(force = true)
        return next
    }

    fun seekToPreviousSection(): Int {
        val controller = mediaController
        val state = _uiState.value
        if (controller != null && controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        }
        val prev = (state.currentSectionNumber - 1).coerceAtLeast(1)
        _uiState.update { it.copy(currentSectionNumber = prev) }
        persistSnapshot(force = true)
        return prev
    }

    fun setCurrentSectionIndex(sectionNumber: Int) {
        _uiState.update { it.copy(currentSectionNumber = sectionNumber.coerceIn(1, it.totalSections)) }
        val controller = mediaController ?: return
        val idx = currentPlaylistFiles.indexOfFirst { it.sectionNumber == sectionNumber }
        if (idx >= 0) {
            controller.seekTo(idx, 0L)
        }
        persistSnapshot(force = true)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        mediaController?.setPlaybackSpeed(clamped)
        _uiState.update { it.copy(playbackSpeed = clamped) }
        persistSnapshot(force = true)
    }

    fun configureRepeat(
        mode: RepeatMode,
        count: Int,
        rangeStart: Int = _uiState.value.rangeStartSection,
        rangeEnd: Int = _uiState.value.rangeEndSection
    ) {
        val safeCount = count.coerceIn(1, 999)
        val remaining = when (mode) {
            RepeatMode.NONE -> 0
            RepeatMode.INFINITE -> -1
            else -> (safeCount - 1).coerceAtLeast(0)
        }
        _uiState.update {
            it.copy(
                repeatMode = mode,
                repeatTargetCount = safeCount,
                remainingRepeats = remaining,
                rangeStartSection = minOf(rangeStart, rangeEnd).coerceAtLeast(1),
                rangeEndSection = maxOf(rangeStart, rangeEnd).coerceAtLeast(1)
            )
        }
        persistSnapshot(force = true)
    }

    fun setContinueMode(mode: ContinueMode) {
        _uiState.update { it.copy(continueMode = mode) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun startPolling() {
        progressPollingJob?.cancel()
        progressPollingJob = scope.launch {
            while (true) {
                val controller = mediaController
                if (controller != null) {
                    _uiState.update {
                        it.copy(
                            positionMs = controller.currentPosition.coerceAtLeast(0L),
                            durationMs = controller.duration.coerceAtLeast(0L)
                        )
                    }
                    persistSnapshot(force = false)
                }
                delay(500L)
            }
        }
    }

    private fun stopPolling() {
        progressPollingJob?.cancel()
        progressPollingJob = null
    }

    private fun persistSnapshot(force: Boolean) {
        val now = System.currentTimeMillis()
        if (force || now - lastPersistTimestamp >= 5000L) {
            lastPersistTimestamp = now
            onPersistState(_uiState.value)
        }
    }

    private fun isLocalFileReady(file: AudioFileEntity): Boolean {
        val path = file.localFilePath ?: return false
        return File(path).exists() && File(path).length() > 0L
    }

    private fun resolvePlayableUri(file: AudioFileEntity): Uri {
        val localPath = file.localFilePath
        if (!localPath.isNullOrBlank()) {
            val localFile = File(localPath)
            if (localFile.exists() && localFile.length() > 0L) {
                return Uri.fromFile(localFile)
            }
        }
        return Uri.parse(file.audioUrl)
    }

    fun release() {
        stopPolling()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }
}
