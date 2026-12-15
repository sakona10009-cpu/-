package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.PlaybackController
import com.example.audio.PlaybackUiState
import com.example.data.download.ActiveDownloadProgress
import com.example.data.download.AudioDownloadManager
import com.example.data.local.AppPreferences
import com.example.data.local.AudioFileEntity
import com.example.data.local.LocalAchievementEntity
import com.example.data.local.LocalNotificationEntity
import com.example.data.local.LocalPlaybackStateEntity
import com.example.data.local.LocalProgressEntity
import com.example.data.local.LocalReviewEntity
import com.example.data.local.ReaderEntity
import com.example.data.local.SupplicationCatalog
import com.example.data.local.SupplicationEntity
import com.example.data.local.SupplicationSectionEntity
import com.example.data.local.UserPreferencesStore
import com.example.data.repository.ConnectivityObserver
import com.example.data.repository.RifqatRepository
import com.example.data.repository.SocialAndAdminRepository
import com.example.domain.model.BlockModel
import com.example.domain.model.ChallengeModel
import com.example.domain.model.ContinueMode
import com.example.domain.model.FriendRequestModel
import com.example.domain.model.FriendshipModel
import com.example.domain.model.GroupModel
import com.example.domain.model.InvitationLinkModel
import com.example.domain.model.MemorizationStatus
import com.example.domain.model.PrivacySettingsModel
import com.example.domain.model.ReaderGroup
import com.example.domain.model.RepeatMode
import com.example.domain.model.ReportModel
import com.example.domain.model.UserProfile
import com.example.domain.model.UsernameDirectoryEntry
import com.example.data.remote.unwrapFirestoreFailure
import com.google.firebase.auth.auth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SocialUiState(
    val searchQuery: String = "",
    val searchResult: UsernameDirectoryEntry? = null,
    val searchCompleted: Boolean = false,
    val selectedFriendProfile: UserProfile? = null,
    val pendingInviteResolution: InvitationLinkModel? = null,
    val friendProfilesMap: Map<String, UserProfile> = emptyMap(),
    val isAdmin: Boolean = false,
    val adminReports: List<ReportModel> = emptyList(),
    val message: String? = null,
    val error: String? = null
)

class MainViewModel(
    val currentUserId: String,
    val isSignedIn: Boolean,
    private val rifqatRepo: RifqatRepository,
    private val socialRepo: SocialAndAdminRepository,
    private val downloadManager: AudioDownloadManager,
    private val prefsStore: UserPreferencesStore,
    private val connectivityObserver: ConnectivityObserver,
    val playbackController: PlaybackController
) : ViewModel() {

    companion object {
        const val LOCAL_GUEST_ID = "local_guest"
    }

    val isOnline: StateFlow<Boolean> = connectivityObserver.observeOnline()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), connectivityObserver.isCurrentlyOnline())

    val appPreferences: StateFlow<AppPreferences> = prefsStore.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppPreferences())

    val supplications: StateFlow<List<SupplicationEntity>> = rifqatRepo.observeSupplications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sabahSections: StateFlow<List<SupplicationSectionEntity>> =
        rifqatRepo.observeSections(SupplicationCatalog.DUA_SABAH_ID)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val kumaylSections: StateFlow<List<SupplicationSectionEntity>> =
        rifqatRepo.observeSections(SupplicationCatalog.DUA_KUMAYL_ID)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val readers: StateFlow<List<ReaderEntity>> = rifqatRepo.observeReaders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val audioFiles: StateFlow<List<AudioFileEntity>> = rifqatRepo.observeAudioFiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeDownloads: StateFlow<Map<String, ActiveDownloadProgress>> = downloadManager.activeProgress

    val progressList: StateFlow<List<LocalProgressEntity>> = rifqatRepo.observeProgress(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val reviewsList: StateFlow<List<LocalReviewEntity>> = rifqatRepo.observeReviews(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val achievements: StateFlow<List<LocalAchievementEntity>> = rifqatRepo.observeAchievements(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<LocalNotificationEntity>> = rifqatRepo.observeNotifications(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val playbackUiState: StateFlow<PlaybackUiState> = playbackController.uiState

    val userProfile: StateFlow<UserProfile?> = if (isSignedIn) {
        rifqatRepo.observeUserProfile(currentUserId)
            .catch { err ->
                val root = unwrapFirestoreFailure(err)
                _socialUi.update { it.copy(error = root.message) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)
    } else {
        appPreferences.map { prefs ->
            UserProfile(
                userId = currentUserId,
                username = "rifqat_local",
                usernameLower = "rifqat_local",
                displayName = prefs.localDisplayName,
                bio = "اجعل الذكر رفيق يومك",
                inviteCode = "rifqat",
                privateAccount = true,
                shareProgressWithFriends = false,
                weeklyGoalSections = prefs.localWeeklyGoal.toLong()
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)
    }

    val privacySettings: StateFlow<PrivacySettingsModel?> = if (isSignedIn) {
        rifqatRepo.observePrivacySettings(currentUserId)
            .catch { err -> unwrapFirestoreFailure(err) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)
    } else {
        appPreferences.map { prefs ->
            PrivacySettingsModel(
                userId = currentUserId,
                privateAccount = true,
                shareProgressWithFriends = false,
                dailyWirdReminderEnabled = prefs.localDailyReminderEnabled,
                encouragementNotificationsEnabled = prefs.localEncouragementEnabled,
                reminderHour = prefs.reminderHour.toLong(),
                reminderMinute = prefs.reminderMinute.toLong()
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)
    }

    val friendRequests: StateFlow<List<FriendRequestModel>> = if (isSignedIn) {
        socialRepo.observeFriendRequests(currentUserId)
            .catch { err -> unwrapFirestoreFailure(err) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        flowOf(emptyList<FriendRequestModel>()).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val friendships: StateFlow<List<FriendshipModel>> = if (isSignedIn) {
        socialRepo.observeFriendships(currentUserId)
            .catch { err -> unwrapFirestoreFailure(err) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        flowOf(emptyList<FriendshipModel>()).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val blocks: StateFlow<List<BlockModel>> = if (isSignedIn) {
        socialRepo.observeBlocks(currentUserId)
            .catch { err -> unwrapFirestoreFailure(err) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        flowOf(emptyList<BlockModel>()).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val groups: StateFlow<List<GroupModel>> = if (isSignedIn) {
        socialRepo.observeGroups(currentUserId)
            .catch { err -> unwrapFirestoreFailure(err) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        flowOf(emptyList<GroupModel>()).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val challenges: StateFlow<List<ChallengeModel>> = if (isSignedIn) {
        socialRepo.observeChallenges(currentUserId)
            .catch { err -> unwrapFirestoreFailure(err) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        flowOf(emptyList<ChallengeModel>()).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    private val _socialUi = MutableStateFlow(SocialUiState())
    val socialUi: StateFlow<SocialUiState> = _socialUi.asStateFlow()

    private val _encouragementBanner = MutableStateFlow<String?>(null)
    val encouragementBanner: StateFlow<String?> = _encouragementBanner.asStateFlow()

    private val _selectedSupplicationId = MutableStateFlow(SupplicationCatalog.DUA_SABAH_ID)
    val selectedSupplicationId: StateFlow<String> = _selectedSupplicationId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeSections: StateFlow<List<SupplicationSectionEntity>> = _selectedSupplicationId
        .flatMapLatest { id -> rifqatRepo.observeSections(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun observeSectionsFor(supplicationId: String): Flow<List<SupplicationSectionEntity>> =
        rifqatRepo.observeSections(supplicationId)

    private val _selectedReaderId = MutableStateFlow(SupplicationCatalog.READER_HAMAD_ID)
    val selectedReaderId: StateFlow<String> = _selectedReaderId.asStateFlow()

    private var playbackRestored = false

    init {
        viewModelScope.launch {
            rifqatRepo.ensureLocalCatalogSeeded()
            if (isSignedIn) {
                rifqatRepo.migrateGuestDataToUser(LOCAL_GUEST_ID, currentUserId)
                com.google.firebase.Firebase.auth.currentUser?.let { fbUser ->
                    rifqatRepo.ensureUserInitialized(fbUser)
                }
            }
            playbackController.ensureConnected()
            if (isSignedIn) {
                val adminFlag = socialRepo.checkIsAdmin()
                _socialUi.update { it.copy(isAdmin = adminFlag) }
            }
        }

        // Restore saved playback preferences & last reading/listening position
        viewModelScope.launch {
            combine(
                rifqatRepo.observePlaybackState(currentUserId),
                readers
            ) { saved, readerList -> saved to readerList }.collectLatest { (saved, readerList) ->
                if (!playbackRestored && saved != null) {
                    playbackRestored = true
                    val readerName = readerList.firstOrNull { it.id == saved.preferredReaderId }?.name ?: "حمد أبو علي"
                    _selectedReaderId.value = saved.preferredReaderId
                    _selectedSupplicationId.value = saved.lastSupplicationId
                    playbackController.restoreSavedPreferences(
                        readerId = saved.preferredReaderId,
                        readerName = readerName,
                        speed = saved.playbackSpeed,
                        repeatMode = RepeatMode.fromRaw(saved.repeatMode),
                        repeatCount = saved.repeatCount,
                        rangeStart = saved.rangeStartSection,
                        rangeEnd = saved.rangeEndSection,
                        lastSupplicationId = saved.lastSupplicationId,
                        lastSectionNumber = saved.lastSectionNumber,
                        lastPositionMs = saved.lastPositionMs
                    )
                }
            }
        }

        // Auto-sync offline progress & catalog whenever online and signed in
        viewModelScope.launch {
            isOnline.collectLatest { online ->
                if (online && isSignedIn) {
                    rifqatRepo.syncAllFromCloudIfOnline(currentUserId)
                }
            }
        }

        // Resolve friend profiles automatically when friendships change
        viewModelScope.launch {
            friendships.collectLatest { list ->
                if (!isSignedIn) return@collectLatest
                val map = mutableMapOf<String, UserProfile>()
                for (f in list) {
                    val otherUid = if (f.user1Uid == currentUserId) f.user2Uid else f.user1Uid
                    socialRepo.getFriendProfile(otherUid).getOrNull()?.let { prof ->
                        map[otherUid] = prof
                    }
                }
                _socialUi.update { it.copy(friendProfilesMap = map) }
            }
        }
    }

    fun selectSupplication(supplicationId: String) {
        _selectedSupplicationId.value = supplicationId
    }

    fun selectReader(readerId: String) {
        _selectedReaderId.value = readerId
        val current = playbackUiState.value
        val readerName = readers.value.firstOrNull { it.id == readerId }?.name ?: "حمد أبو علي"
        viewModelScope.launch {
            rifqatRepo.savePlaybackState(
                LocalPlaybackStateEntity(
                    userId = currentUserId,
                    preferredReaderId = readerId,
                    playbackSpeed = current.playbackSpeed,
                    repeatMode = current.repeatMode.name,
                    repeatCount = current.repeatTargetCount,
                    rangeStartSection = current.rangeStartSection,
                    rangeEndSection = current.rangeEndSection,
                    lastSupplicationId = current.supplicationId,
                    lastSectionNumber = current.currentSectionNumber,
                    lastPositionMs = current.positionMs
                )
            )
            playbackController.restoreSavedPreferences(
                readerId = readerId,
                readerName = readerName,
                speed = current.playbackSpeed,
                repeatMode = current.repeatMode,
                repeatCount = current.repeatTargetCount,
                rangeStart = current.rangeStartSection,
                rangeEnd = current.rangeEndSection,
                lastSupplicationId = current.supplicationId,
                lastSectionNumber = current.currentSectionNumber,
                lastPositionMs = current.positionMs
            )
        }
    }

    fun persistPlaybackUi(state: PlaybackUiState) {
        viewModelScope.launch {
            rifqatRepo.savePlaybackState(
                LocalPlaybackStateEntity(
                    userId = currentUserId,
                    preferredReaderId = state.readerId,
                    playbackSpeed = state.playbackSpeed,
                    repeatMode = state.repeatMode.name,
                    repeatCount = state.repeatTargetCount,
                    rangeStartSection = state.rangeStartSection,
                    rangeEndSection = state.rangeEndSection,
                    lastSupplicationId = state.supplicationId,
                    lastSectionNumber = state.currentSectionNumber,
                    lastPositionMs = state.positionMs
                )
            )
        }
    }

    fun playSupplication(
        supplicationId: String,
        sectionNumber: Int = 1,
        resumeFromLast: Boolean = false
    ) {
        val sup = supplications.value.firstOrNull { it.id == supplicationId }
        val title = sup?.title ?: if (supplicationId == SupplicationCatalog.DUA_KUMAYL_ID) "دعاء كميل" else "دعاء الصباح"
        val total = sup?.sectionCount ?: if (supplicationId == SupplicationCatalog.DUA_KUMAYL_ID) 28 else 13
        val readerId = _selectedReaderId.value
        val readerName = readers.value.firstOrNull { it.id == readerId }?.name ?: "حمد أبو علي"
        val savedState = playbackUiState.value
        val resumeMs = if (resumeFromLast && savedState.supplicationId == supplicationId) savedState.positionMs else 0L
        val targetSec = if (resumeFromLast && savedState.supplicationId == supplicationId) savedState.currentSectionNumber else sectionNumber

        playbackController.playAudio(
            supplicationId = supplicationId,
            supplicationTitle = title,
            totalSections = total,
            readerId = readerId,
            readerName = readerName,
            sectionNumber = targetSec,
            availableFiles = audioFiles.value,
            resumeFromPositionMs = resumeMs
        )
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setDarkTheme(enabled) }
    }

    fun setShowTashkeel(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setShowTashkeel(enabled) }
    }

    fun setReaderFontFamily(fontKey: String) {
        viewModelScope.launch { prefsStore.setReaderFontFamily(fontKey) }
    }

    fun changeFontSize(deltaSp: Float) {
        viewModelScope.launch {
            prefsStore.setFontSizeSp(appPreferences.value.readerFontSizeSp + deltaSp)
        }
    }

    fun toggleBookmark(supplicationId: String, sectionNumber: Int) {
        viewModelScope.launch { rifqatRepo.toggleBookmark(currentUserId, supplicationId, sectionNumber) }
    }

    fun markSectionRead(supplicationId: String, sectionNumber: Int) {
        viewModelScope.launch {
            val encEnabled = privacySettings.value?.encouragementNotificationsEnabled ?: true
            val msg = rifqatRepo.markSectionRead(currentUserId, supplicationId, sectionNumber, encEnabled)
            if (msg != null) _encouragementBanner.value = msg
        }
    }

    fun rescheduleReview(supplicationId: String, sectionNumber: Int, intervalDays: Int) {
        viewModelScope.launch {
            rifqatRepo.rescheduleReviewManually(currentUserId, supplicationId, sectionNumber, intervalDays)
            _socialUi.update { it.copy(message = "تم تعديل موعد المراجعة إلى بعد $intervalDays يوم") }
        }
    }

    fun recordAcademyStage(
        supplicationId: String,
        sectionNumber: Int,
        stageCompleted: Int,
        scorePercent: Int
    ) {
        viewModelScope.launch {
            val encEnabled = privacySettings.value?.encouragementNotificationsEnabled ?: true
            val msg = rifqatRepo.recordMemorizationStage(
                userId = currentUserId,
                supplicationId = supplicationId,
                sectionNumber = sectionNumber,
                stageCompleted = stageCompleted,
                scorePercent = scorePercent,
                encouragementEnabled = encEnabled
            )
            val memorizedCount = progressList.value.count {
                it.status == MemorizationStatus.MEMORIZED.name || it.status == MemorizationStatus.TESTED.name
            } + 1
            val weeklyGoal = (userProfile.value?.weeklyGoalSections ?: 5L).toInt()
            val weeklyMsg = rifqatRepo.grantWeeklyGoalAchievementIfReached(
                userId = currentUserId,
                memorizedTotal = memorizedCount,
                weeklyGoal = weeklyGoal,
                showPush = encEnabled
            )
            val banner = weeklyMsg ?: msg
            if (banner != null) _encouragementBanner.value = banner
        }
    }

    fun dismissEncouragementBanner() {
        _encouragementBanner.value = null
    }

    fun markNotificationsRead() {
        viewModelScope.launch { rifqatRepo.markNotificationsRead(currentUserId) }
    }

    // --- DOWNLOADS & LOCAL AUTHORIZED AUDIO ---

    fun downloadAudio(audio: AudioFileEntity) {
        downloadManager.startOrResumeDownload(audio) { completed ->
            viewModelScope.launch { rifqatRepo.recordDownloadInCloud(completed) }
        }
    }

    fun downloadAllForReader(readerId: String) {
        val pending = audioFiles.value.filter {
            it.readerId == readerId &&
                it.audioUrl.startsWith("http") &&
                it.downloadStatus != com.example.domain.model.DownloadStatus.COMPLETED.name
        }
        if (pending.isEmpty()) {
            _socialUi.update { it.copy(message = "لا توجد تسجيلات إضافية متاحة للتحميل لهذا القارئ") }
            return
        }
        pending.forEach { audio -> downloadAudio(audio) }
        _socialUi.update { it.copy(message = "بدأ تحميل ${pending.size} تسجيلات للعمل دون إنترنت") }
    }

    fun pauseDownload(audioId: String) {
        downloadManager.pauseDownload(audioId)
    }

    fun deleteDownload(audio: AudioFileEntity) {
        viewModelScope.launch { downloadManager.deleteDownload(audio) }
    }

    fun importLocalAudio(
        uri: Uri,
        reader: ReaderEntity,
        supplicationId: String,
        sectionNumber: Int,
        title: String
    ) {
        viewModelScope.launch {
            val res = downloadManager.importLocalAudioFile(
                uri = uri,
                readerId = reader.id,
                readerName = reader.name,
                readerGroup = reader.groupType,
                supplicationId = supplicationId,
                sectionNumber = sectionNumber,
                customTitle = title
            )
            res.onSuccess {
                _socialUi.update { it.copy(message = "تم حفظ التسجيل الصوتي محلياً بنجاح") }
            }.onFailure { err ->
                _socialUi.update { it.copy(error = err.message ?: "تعذر استيراد الملف") }
            }
        }
    }

    fun getUsedStorageMb(): String {
        val bytes = downloadManager.getUsedStorageBytes()
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return String.format(java.util.Locale.US, "%.2f MB", mb)
    }

    // --- PROFILE, PRIVACY & SOCIAL ---

    fun updateProfile(displayName: String, username: String, bio: String, photoUrl: String, weeklyGoal: Int) {
        viewModelScope.launch {
            if (!isSignedIn) {
                prefsStore.setLocalProfile(displayName, weeklyGoal)
                _socialUi.update { it.copy(message = "تم حفظ الاسم والهدف محلياً بنجاح") }
                return@launch
            }
            val res = rifqatRepo.updateProfile(displayName, username, bio, photoUrl, weeklyGoal)
            res.onSuccess {
                _socialUi.update { it.copy(message = "تم تحديث الملف الشخصي بنجاح") }
            }.onFailure { err ->
                _socialUi.update { it.copy(error = err.message ?: "تعذر تحديث الملف الشخصي") }
            }
        }
    }

    fun updatePrivacyAndNotifications(
        privateAccount: Boolean,
        shareProgress: Boolean,
        dailyReminder: Boolean,
        encouragement: Boolean,
        reminderHour: Int,
        reminderMinute: Int
    ) {
        viewModelScope.launch {
            prefsStore.setLocalNotificationPrefs(dailyReminder, encouragement, reminderHour, reminderMinute)
            if (!isSignedIn) {
                _socialUi.update { it.copy(message = "تم حفظ إعدادات التذكير والتشجيع محلياً") }
                return@launch
            }
            val res = rifqatRepo.updatePrivacyAndNotifications(
                privateAccount, shareProgress, dailyReminder, encouragement, reminderHour, reminderMinute
            )
            res.onSuccess {
                _socialUi.update { it.copy(message = "تم حفظ إعدادات الخصوصية والإشعارات") }
            }.onFailure { err ->
                _socialUi.update { it.copy(error = err.message) }
            }
        }
    }

    fun searchUsername(query: String) {
        viewModelScope.launch {
            _socialUi.update { it.copy(searchQuery = query, searchCompleted = false, error = null) }
            val res = socialRepo.searchByUsername(query)
            res.onSuccess { entry ->
                _socialUi.update { it.copy(searchResult = entry, searchCompleted = true) }
            }.onFailure { err ->
                _socialUi.update { it.copy(error = err.message, searchCompleted = true) }
            }
        }
    }

    fun handleIncomingInviteCode(code: String) {
        if (!isSignedIn) {
            _socialUi.update {
                it.copy(message = "تم استلام رمز الدعوة ($code). يمكنك متابعة استخدام التطبيق مباشرة أو ربط حسابك من تبويب الرفقة لإرسال طلب الصداقة.")
            }
            return
        }
        viewModelScope.launch {
            socialRepo.resolveInviteCode(code).onSuccess { link ->
                if (link != null && link.ownerUid != currentUserId) {
                    _socialUi.update { it.copy(pendingInviteResolution = link) }
                }
            }
        }
    }

    fun dismissInviteResolution() {
        _socialUi.update { it.copy(pendingInviteResolution = null) }
    }

    fun sendFriendRequest(targetUid: String, targetUsername: String) {
        val me = userProfile.value ?: return
        viewModelScope.launch {
            socialRepo.sendFriendRequest(me, targetUid, targetUsername)
                .onSuccess {
                    _socialUi.update { it.copy(message = "تم إرسال طلب الصداقة إلى @$targetUsername", pendingInviteResolution = null) }
                }
                .onFailure { err ->
                    _socialUi.update { it.copy(error = err.message ?: "تعذر إرسال طلب الصداقة") }
                }
        }
    }

    fun respondToFriendRequest(request: FriendRequestModel, accept: Boolean) {
        viewModelScope.launch {
            socialRepo.respondToFriendRequest(request, accept)
                .onSuccess {
                    _socialUi.update { it.copy(message = if (accept) "تم قبول الصداقة" else "تم رفض الطلب") }
                }
                .onFailure { err -> _socialUi.update { it.copy(error = err.message) } }
        }
    }

    fun openFriendProfile(friendUid: String) {
        viewModelScope.launch {
            socialRepo.getFriendProfile(friendUid)
                .onSuccess { prof -> _socialUi.update { it.copy(selectedFriendProfile = prof) } }
                .onFailure { err -> _socialUi.update { it.copy(error = err.message) } }
        }
    }

    fun closeFriendProfile() {
        _socialUi.update { it.copy(selectedFriendProfile = null) }
    }

    fun removeFriend(friendUid: String) {
        viewModelScope.launch {
            socialRepo.removeFriend(friendUid)
                .onSuccess { _socialUi.update { it.copy(message = "تمت إزالة الصديق", selectedFriendProfile = null) } }
                .onFailure { err -> _socialUi.update { it.copy(error = err.message) } }
        }
    }

    fun blockUser(targetUid: String, targetUsername: String) {
        viewModelScope.launch {
            socialRepo.blockUser(targetUid, targetUsername)
                .onSuccess { _socialUi.update { it.copy(message = "تم حظر المستخدم", selectedFriendProfile = null) } }
                .onFailure { err -> _socialUi.update { it.copy(error = err.message) } }
        }
    }

    fun unblockUser(targetUid: String) {
        viewModelScope.launch {
            socialRepo.unblockUser(targetUid)
                .onSuccess { _socialUi.update { it.copy(message = "تم إلغاء الحظر") } }
                .onFailure { err -> _socialUi.update { it.copy(error = err.message) } }
        }
    }

    fun createGroup(name: String, description: String, invitedUids: List<String>) {
        val me = userProfile.value ?: return
        viewModelScope.launch {
            socialRepo.createGroup(name, description, me, invitedUids)
                .onSuccess { _socialUi.update { it.copy(message = "تم إنشاء المجموعة الخاصة بنجاح") } }
                .onFailure { err -> _socialUi.update { it.copy(error = err.message) } }
        }
    }

    fun createChallenge(group: GroupModel, supplicationId: String, title: String, targetSections: Int) {
        viewModelScope.launch {
            socialRepo.createGroupChallenge(group, supplicationId, title, targetSections)
                .onSuccess { _socialUi.update { it.copy(message = "تم إطلاق التحدي داخل المجموعة") } }
                .onFailure { err -> _socialUi.update { it.copy(error = err.message) } }
        }
    }

    fun completeChallenge(challenge: ChallengeModel) {
        viewModelScope.launch {
            socialRepo.markChallengeCompleted(challenge)
                .onSuccess { _socialUi.update { it.copy(message = "تقبّل الله! تم تسجيل إتمامك للتحدي") } }
                .onFailure { err -> _socialUi.update { it.copy(error = err.message) } }
        }
    }

    fun submitReport(targetId: String, targetType: String, reason: String) {
        viewModelScope.launch {
            socialRepo.submitReport(targetId, targetType, reason)
                .onSuccess { _socialUi.update { it.copy(message = "تم إرسال البلاغ للإدارة للمراجعة") } }
                .onFailure { err -> _socialUi.update { it.copy(error = err.message) } }
        }
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            rifqatRepo.deleteAccountCompletely()
                .onSuccess { onDeleted() }
                .onFailure { err -> _socialUi.update { it.copy(error = err.message ?: "تعذر حذف الحساب") } }
        }
    }

    // --- ADMIN ACTIONS ---

    fun adminSaveReader(
        readerId: String?,
        name: String,
        group: ReaderGroup,
        bio: String,
        photoUrl: String,
        verifiedSource: String,
        featuredOrder: Int
    ) {
        viewModelScope.launch {
            socialRepo.adminSaveReader(readerId, name, group, bio, photoUrl, verifiedSource, featuredOrder)
                .onSuccess { _socialUi.update { it.copy(message = "تم حفظ القارئ في قاعدة البيانات") } }
                .onFailure { err -> _socialUi.update { it.copy(error = err.message) } }
        }
    }

    fun adminAddAudioUrl(
        reader: ReaderEntity,
        supplicationId: String,
        sectionNumber: Int,
        title: String,
        audioUrl: String,
        fileSizeBytes: Long
    ) {
        viewModelScope.launch {
            socialRepo.adminSaveAudioFile(reader, supplicationId, sectionNumber, title, audioUrl, fileSizeBytes)
                .onSuccess { _socialUi.update { it.copy(message = "تمت إضافة التسجيل الصوتي الموثق") } }
                .onFailure { err -> _socialUi.update { it.copy(error = err.message) } }
        }
    }

    fun adminUpdateSupplication(supplication: SupplicationEntity, title: String, subtitle: String, source: String) {
        viewModelScope.launch {
            socialRepo.adminUpdateSupplicationSource(supplication, title, subtitle, source)
                .onSuccess { _socialUi.update { it.copy(message = "تم تحديث بيانات الدعاء والمصدر") } }
                .onFailure { err -> _socialUi.update { it.copy(error = err.message) } }
        }
    }

    fun adminCreateSupplication(title: String, subtitle: String, sourceName: String, firstSectionText: String) {
        viewModelScope.launch {
            socialRepo.adminCreateSupplication(title, subtitle, sourceName, firstSectionText)
                .onSuccess { _socialUi.update { it.copy(message = "تمت إضافة الدعاء الجديد إلى المكتبة بنجاح") } }
                .onFailure { err -> _socialUi.update { it.copy(error = err.message) } }
        }
    }

    fun adminAddSection(supplication: SupplicationEntity, textWithTashkeel: String) {
        viewModelScope.launch {
            socialRepo.adminAddSection(supplication, textWithTashkeel)
                .onSuccess { _socialUi.update { it.copy(message = "تمت إضافة مقطع جديد للدعاء بنجاح") } }
                .onFailure { err -> _socialUi.update { it.copy(error = err.message) } }
        }
    }

    fun adminUpdateSection(section: SupplicationSectionEntity, newText: String) {
        viewModelScope.launch {
            socialRepo.adminUpdateSectionText(section, newText)
                .onSuccess { _socialUi.update { it.copy(message = "تم تحديث نص المقطع") } }
                .onFailure { err -> _socialUi.update { it.copy(error = err.message) } }
        }
    }

    fun adminLoadReports() {
        viewModelScope.launch {
            socialRepo.adminFetchReports()
                .onSuccess { list -> _socialUi.update { it.copy(adminReports = list) } }
                .onFailure { err -> _socialUi.update { it.copy(error = err.message) } }
        }
    }

    fun adminResolveReport(reportId: String) {
        viewModelScope.launch {
            socialRepo.adminResolveReport(reportId)
                .onSuccess {
                    adminLoadReports()
                    _socialUi.update { it.copy(message = "تم إغلاق البلاغ") }
                }
                .onFailure { err -> _socialUi.update { it.copy(error = err.message) } }
        }
    }

    fun clearSocialMessages() {
        _socialUi.update { it.copy(message = null, error = null) }
    }

    override fun onCleared() {
        playbackController.release()
        super.onCleared()
    }
}
