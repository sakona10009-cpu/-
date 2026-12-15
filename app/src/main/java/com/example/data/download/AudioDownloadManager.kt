package com.example.data.download

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.data.local.AudioFileEntity
import com.example.data.local.ReaderDao
import com.example.domain.model.DownloadStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class ActiveDownloadProgress(
    val audioId: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val status: DownloadStatus
) {
    val progressFraction: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

class AudioDownloadManager(
    context: Context,
    private val readerDao: ReaderDao
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val downloadDir: File = File(appContext.filesDir, "offline_audio").apply {
        if (!exists()) mkdirs()
    }

    private val activeJobs = mutableMapOf<String, Job>()
    private val _activeProgress = MutableStateFlow<Map<String, ActiveDownloadProgress>>(emptyMap())
    val activeProgress: StateFlow<Map<String, ActiveDownloadProgress>> = _activeProgress.asStateFlow()

    fun startOrResumeDownload(audioFile: AudioFileEntity, onCompleted: (AudioFileEntity) -> Unit = {}) {
        if (audioFile.audioUrl.isBlank() || (!audioFile.audioUrl.startsWith("http://") && !audioFile.audioUrl.startsWith("https://"))) {
            return
        }
        if (activeJobs[audioFile.id]?.isActive == true) return

        val job = scope.launch {
            val ext = audioFile.audioUrl.substringAfterLast('.', "mp3").take(4).ifBlank { "mp3" }
            val finalFile = File(downloadDir, "${audioFile.id}.$ext")
            val partFile = File(downloadDir, "${audioFile.id}.$ext.part")

            var existingBytes = if (partFile.exists()) partFile.length() else 0L
            updateState(audioFile.id, existingBytes, audioFile.totalBytes, DownloadStatus.DOWNLOADING)
            readerDao.upsertAudioFile(
                audioFile.copy(
                    downloadStatus = DownloadStatus.DOWNLOADING.name,
                    downloadedBytes = existingBytes
                )
            )

            try {
                val requestBuilder = Request.Builder().url(audioFile.audioUrl)
                if (existingBytes > 0L) {
                    requestBuilder.addHeader("Range", "bytes=$existingBytes-")
                }

                client.newCall(requestBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }
                    val isPartial = response.code == 206
                    if (!isPartial && existingBytes > 0L) {
                        existingBytes = 0L
                        if (partFile.exists()) partFile.delete()
                    }
                    val body = response.body ?: throw IllegalStateException("Empty body")
                    val contentLen = body.contentLength().coerceAtLeast(0L)
                    val totalSize = if (isPartial && contentLen > 0L) existingBytes + contentLen else contentLen.coerceAtLeast(audioFile.totalBytes)

                    body.byteStream().use { input ->
                        FileOutputStream(partFile, isPartial).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var copied = existingBytes
                            var lastEmit = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                copied += read
                                val now = System.currentTimeMillis()
                                if (now - lastEmit >= 250L) {
                                    lastEmit = now
                                    updateState(audioFile.id, copied, totalSize, DownloadStatus.DOWNLOADING)
                                }
                            }
                            output.flush()
                        }
                    }

                    if (finalFile.exists()) finalFile.delete()
                    partFile.renameTo(finalFile)
                    val finalBytes = finalFile.length()
                    val updated = audioFile.copy(
                        localFilePath = finalFile.absolutePath,
                        downloadedBytes = finalBytes,
                        totalBytes = finalBytes,
                        downloadStatus = DownloadStatus.COMPLETED.name
                    )
                    readerDao.upsertAudioFile(updated)
                    updateState(audioFile.id, finalBytes, finalBytes, DownloadStatus.COMPLETED)
                    onCompleted(updated)
                }
            } catch (e: CancellationException) {
                val currentBytes = if (partFile.exists()) partFile.length() else existingBytes
                readerDao.upsertAudioFile(
                    audioFile.copy(
                        downloadedBytes = currentBytes,
                        downloadStatus = DownloadStatus.PAUSED.name
                    )
                )
                updateState(audioFile.id, currentBytes, audioFile.totalBytes, DownloadStatus.PAUSED)
                throw e
            } catch (e: Exception) {
                Log.e("AudioDownloadManager", "Download failed for ${audioFile.id}", e)
                val currentBytes = if (partFile.exists()) partFile.length() else existingBytes
                readerDao.upsertAudioFile(
                    audioFile.copy(
                        downloadedBytes = currentBytes,
                        downloadStatus = DownloadStatus.FAILED.name
                    )
                )
                updateState(audioFile.id, currentBytes, audioFile.totalBytes, DownloadStatus.FAILED)
            }
        }
        activeJobs[audioFile.id] = job
    }

    fun pauseDownload(audioId: String) {
        activeJobs[audioId]?.cancel()
        activeJobs.remove(audioId)
    }

    suspend fun deleteDownload(audioFile: AudioFileEntity) = withContext(Dispatchers.IO) {
        pauseDownload(audioFile.id)
        audioFile.localFilePath?.let { path ->
            runCatching { File(path).delete() }
        }
        downloadDir.listFiles()?.filter { it.name.startsWith("${audioFile.id}.") }?.forEach {
            runCatching { it.delete() }
        }
        readerDao.upsertAudioFile(
            audioFile.copy(
                localFilePath = null,
                downloadedBytes = 0L,
                downloadStatus = DownloadStatus.NOT_DOWNLOADED.name
            )
        )
        _activeProgress.update { it - audioFile.id }
    }

    suspend fun importLocalAudioFile(
        uri: Uri,
        readerId: String,
        readerName: String,
        readerGroup: String,
        supplicationId: String,
        sectionNumber: Int,
        customTitle: String
    ): Result<AudioFileEntity> = withContext(Dispatchers.IO) {
        try {
            val fileId = "local_${readerId}_${supplicationId}_${sectionNumber}_${System.currentTimeMillis()}"
            val displayName = queryDisplayName(uri) ?: customTitle
            val ext = displayName.substringAfterLast('.', "mp3").take(4).ifBlank { "mp3" }
            val destFile = File(downloadDir, "$fileId.$ext")

            appContext.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext Result.failure(IllegalStateException("تعذر فتح الملف الصوتي المختار"))

            val bytes = destFile.length()
            val entity = AudioFileEntity(
                id = fileId,
                readerId = readerId,
                readerName = readerName,
                readerGroup = readerGroup,
                supplicationId = supplicationId,
                sectionNumber = sectionNumber,
                title = customTitle.ifBlank { displayName },
                audioUrl = Uri.fromFile(destFile).toString(),
                localFilePath = destFile.absolutePath,
                downloadedBytes = bytes,
                totalBytes = bytes,
                downloadStatus = DownloadStatus.COMPLETED.name,
                durationMs = 0L,
                verifiedPermission = true
            )
            readerDao.upsertAudioFile(entity)
            Result.success(entity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getUsedStorageBytes(): Long {
        return downloadDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    private fun queryDisplayName(uri: Uri): String? {
        return appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    private fun updateState(audioId: String, downloaded: Long, total: Long, status: DownloadStatus) {
        _activeProgress.update { map ->
            map + (audioId to ActiveDownloadProgress(audioId, downloaded, total, status))
        }
    }
}
