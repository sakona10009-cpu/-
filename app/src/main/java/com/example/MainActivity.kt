package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.PlaybackController
import com.example.data.download.AudioDownloadManager
import com.example.data.local.RifqatDatabase
import com.example.data.local.SupplicationCatalog
import com.example.data.local.UserPreferencesStore
import com.example.data.repository.ConnectivityObserver
import com.example.data.repository.RifqatRepository
import com.example.data.repository.SocialAndAdminRepository
import com.example.notifications.EncouragementNotifier
import com.example.ui.MainViewModel
import com.example.ui.components.FullAudioPlayerSheet
import com.example.ui.components.MiniAudioPlayerBar
import com.example.ui.screens.AcademyScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DuasReaderScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RecitersAndOfflineScreen
import com.example.ui.screens.SettingsAndProfileScreen
import com.example.ui.screens.ShareStoryScreen
import com.example.ui.screens.SocialScreen
import com.example.ui.theme.RifqatAlDhikrTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow

enum class MainDestination(val label: String, val icon: ImageVector, val tag: String) {
    HOME("الرئيسية", Icons.Default.Home, "nav_home"),
    DUAS("الأدعية", Icons.Default.MenuBook, "nav_duas"),
    RECITERS("القراء", Icons.Default.Headphones, "nav_reciters"),
    ACADEMY("الحفظ", Icons.Default.School, "nav_academy"),
    SOCIAL("الرفقة", Icons.Default.Group, "nav_social")
}

enum class SecondaryRoute {
    NONE, SHARE_STORY, SETTINGS, ADMIN
}

class MainActivity : ComponentActivity() {

    private val incomingInviteCode = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            val prefsStore = remember(applicationContext) { UserPreferencesStore(applicationContext) }
            val appPrefs by prefsStore.preferences.collectAsStateWithLifecycle(initialValue = com.example.data.local.AppPreferences())
            val currentUser by authStateFlow().collectAsState(initial = Firebase.auth.currentUser)
            val pendingInvite by incomingInviteCode.collectAsStateWithLifecycle()

            RifqatAlDhikrTheme(darkTheme = appPrefs.darkTheme) {
                val isSignedIn = currentUser != null
                val effectiveUid = currentUser?.uid ?: MainViewModel.LOCAL_GUEST_ID
                key(effectiveUid) {
                    AuthenticatedRifqatShell(
                        userId = effectiveUid,
                        isSignedIn = isSignedIn,
                        prefsStore = prefsStore,
                        pendingInviteCode = pendingInvite,
                        onConsumeInviteCode = { incomingInviteCode.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val data: Uri = intent?.data ?: return
        val segments = data.pathSegments
        val code = when {
            data.scheme == "rifqatdhikr" && data.host == "invite" ->
                segments.firstOrNull()
            data.scheme == "https" && data.host == "rifqat-al-dhikr.web.app" && segments.firstOrNull() == "invite" ->
                segments.getOrNull(1)
            else -> null
        }
        if (!code.isNullOrBlank()) {
            incomingInviteCode.value = code.trim()
        }
    }

    private fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
        Firebase.auth.addAuthStateListener(listener)
        trySend(Firebase.auth.currentUser)
        awaitClose { Firebase.auth.removeAuthStateListener(listener) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedRifqatShell(
    userId: String,
    isSignedIn: Boolean,
    prefsStore: UserPreferencesStore,
    pendingInviteCode: String?,
    onConsumeInviteCode: () -> Unit
) {
    val context = LocalContext.current
    val appCtx = context.applicationContext

    val viewModel: MainViewModel = viewModel(
        key = "${userId}_$isSignedIn",
        factory = viewModelFactory {
            initializer {
                val localDb = RifqatDatabase.getInstance(appCtx)
                val notifier = EncouragementNotifier(appCtx)
                val rifqatRepo = RifqatRepository(appCtx)
                val socialRepo = SocialAndAdminRepository(appCtx)
                val downloadMgr = AudioDownloadManager(appCtx, localDb.readerDao())
                val connectivity = ConnectivityObserver(appCtx)
                var vmRef: MainViewModel? = null
                val playbackController = PlaybackController(appCtx) { snapshot ->
                    vmRef?.persistPlaybackUi(snapshot)
                }
                val createdVm = MainViewModel(
                    currentUserId = userId,
                    isSignedIn = isSignedIn,
                    rifqatRepo = rifqatRepo,
                    socialRepo = socialRepo,
                    downloadManager = downloadMgr,
                    prefsStore = prefsStore,
                    connectivityObserver = connectivity,
                    playbackController = playbackController
                )
                vmRef = createdVm
                createdVm
            }
        }
    )

    val appPrefs by viewModel.appPreferences.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val supplications by viewModel.supplications.collectAsStateWithLifecycle()
    val activeSections by viewModel.activeSections.collectAsStateWithLifecycle()
    val readers by viewModel.readers.collectAsStateWithLifecycle()
    val audioFiles by viewModel.audioFiles.collectAsStateWithLifecycle()
    val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
    val progressList by viewModel.progressList.collectAsStateWithLifecycle()
    val reviewsList by viewModel.reviewsList.collectAsStateWithLifecycle()
    val achievements by viewModel.achievements.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackUiState.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val privacySettings by viewModel.privacySettings.collectAsStateWithLifecycle()
    val friendRequests by viewModel.friendRequests.collectAsStateWithLifecycle()
    val friendships by viewModel.friendships.collectAsStateWithLifecycle()
    val blocks by viewModel.blocks.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val challenges by viewModel.challenges.collectAsStateWithLifecycle()
    val socialUi by viewModel.socialUi.collectAsStateWithLifecycle()
    val encouragementBanner by viewModel.encouragementBanner.collectAsStateWithLifecycle()
    val selectedSupId by viewModel.selectedSupplicationId.collectAsStateWithLifecycle()
    val selectedReaderId by viewModel.selectedReaderId.collectAsStateWithLifecycle()

    var currentDest by remember { mutableStateOf(MainDestination.HOME) }
    var secondaryRoute by remember { mutableStateOf(SecondaryRoute.NONE) }
    var academyInitialSection by remember { mutableIntStateOf(1) }
    var showFullPlayer by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(userId) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        EncouragementNotifier(appCtx).scheduleDailyWirdReminder(
            enabled = appPrefs.localDailyReminderEnabled,
            hour = appPrefs.reminderHour,
            minute = appPrefs.reminderMinute
        )
    }

    LaunchedEffect(pendingInviteCode) {
        if (!pendingInviteCode.isNullOrBlank()) {
            viewModel.handleIncomingInviteCode(pendingInviteCode)
            secondaryRoute = SecondaryRoute.NONE
            currentDest = MainDestination.SOCIAL
            onConsumeInviteCode()
        }
    }

    LaunchedEffect(socialUi.message, socialUi.error) {
        val msg = socialUi.error ?: socialUi.message
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSocialMessages()
        }
    }

    val activeSectionsState = activeSections

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (secondaryRoute == SecondaryRoute.NONE) {
                    TopAppBar(
                        title = {
                            Text(
                                text = currentDest.label,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        actions = {
                            IconButton(
                                onClick = { secondaryRoute = SecondaryRoute.SETTINGS },
                                modifier = Modifier.testTag("top_settings_button")
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = "الإعدادات والحساب")
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (!useRail && secondaryRoute == SecondaryRoute.NONE) {
                    Column {
                        MiniAudioPlayerBar(
                            state = playbackState,
                            onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
                            onNextSection = { viewModel.playbackController.seekToNextSection() },
                            onExpandPlayer = { showFullPlayer = true }
                        )
                        NavigationBar {
                            MainDestination.entries.forEach { dest ->
                                NavigationBarItem(
                                    selected = currentDest == dest,
                                    onClick = { currentDest = dest },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag(dest.tag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && secondaryRoute == SecondaryRoute.NONE) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        MainDestination.entries.forEach { dest ->
                            NavigationRailItem(
                                selected = currentDest == dest,
                                onClick = { currentDest = dest },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        AnimatedVisibility(visible = encouragementBanner != null) {
                            encouragementBanner?.let { banner ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                            Spacer(Modifier.width(8.dp))
                                            Text(banner, fontWeight = FontWeight.Bold)
                                        }
                                        TextButton(onClick = { viewModel.dismissEncouragementBanner() }) {
                                            Text("الحمد لله")
                                        }
                                    }
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            when (secondaryRoute) {
                                SecondaryRoute.SHARE_STORY -> ShareStoryScreen(
                                    userProfile = userProfile,
                                    onBack = { secondaryRoute = SecondaryRoute.NONE }
                                )

                                SecondaryRoute.SETTINGS -> SettingsAndProfileScreen(
                                    isSignedIn = isSignedIn,
                                    userProfile = userProfile,
                                    privacySettings = privacySettings,
                                    preferences = appPrefs,
                                    isAdmin = socialUi.isAdmin,
                                    onUpdateProfile = viewModel::updateProfile,
                                    onUpdatePrivacyAndNotifications = viewModel::updatePrivacyAndNotifications,
                                    onToggleDarkTheme = viewModel::setDarkTheme,
                                    onOpenAdminPanel = { secondaryRoute = SecondaryRoute.ADMIN },
                                    onDeleteAccount = { onDel -> viewModel.deleteAccount(onDel) },
                                    onSignedOut = { secondaryRoute = SecondaryRoute.NONE },
                                    onBack = { secondaryRoute = SecondaryRoute.NONE }
                                )

                                SecondaryRoute.ADMIN -> AdminScreen(
                                    isAdmin = socialUi.isAdmin,
                                    supplications = supplications,
                                    selectedSupplicationId = selectedSupId,
                                    activeSections = activeSectionsState,
                                    readers = readers,
                                    reports = socialUi.adminReports,
                                    onSelectSupplication = viewModel::selectSupplication,
                                    onSaveReader = viewModel::adminSaveReader,
                                    onAddAudioUrl = viewModel::adminAddAudioUrl,
                                    onCreateSupplication = viewModel::adminCreateSupplication,
                                    onAddSection = viewModel::adminAddSection,
                                    onUpdateSupplicationSource = viewModel::adminUpdateSupplication,
                                    onUpdateSectionText = viewModel::adminUpdateSection,
                                    onLoadReports = viewModel::adminLoadReports,
                                    onResolveReport = viewModel::adminResolveReport,
                                    onBack = { secondaryRoute = SecondaryRoute.SETTINGS }
                                )

                                SecondaryRoute.NONE -> when (currentDest) {
                                    MainDestination.HOME -> HomeScreen(
                                        userProfile = userProfile,
                                        supplications = supplications,
                                        progressList = progressList,
                                        reviewsList = reviewsList,
                                        achievements = achievements,
                                        notifications = notifications,
                                        playbackState = playbackState,
                                        isOnline = isOnline,
                                        onOpenSupplication = { supId ->
                                            viewModel.selectSupplication(supId)
                                            currentDest = MainDestination.DUAS
                                        },
                                        onListenSupplication = { supId ->
                                            viewModel.selectSupplication(supId)
                                            viewModel.playSupplication(supId, resumeFromLast = true)
                                            showFullPlayer = true
                                        },
                                        onOpenAcademy = { supId ->
                                            viewModel.selectSupplication(supId)
                                            academyInitialSection = 1
                                            currentDest = MainDestination.ACADEMY
                                        },
                                        onOpenRecitersOffline = { currentDest = MainDestination.RECITERS },
                                        onOpenSocial = { currentDest = MainDestination.SOCIAL },
                                        onOpenSettings = { secondaryRoute = SecondaryRoute.SETTINGS },
                                        onOpenShareStory = { secondaryRoute = SecondaryRoute.SHARE_STORY },
                                        onMarkNotificationsRead = { viewModel.markNotificationsRead() }
                                    )

                                    MainDestination.DUAS -> DuasReaderScreen(
                                        supplications = supplications,
                                        selectedSupplicationId = selectedSupId,
                                        sections = activeSectionsState,
                                        progressList = progressList,
                                        preferences = appPrefs,
                                        playbackState = playbackState,
                                        onSelectSupplication = viewModel::selectSupplication,
                                        onToggleTashkeel = viewModel::setShowTashkeel,
                                        onSelectFontFamily = viewModel::setReaderFontFamily,
                                        onChangeFontSize = viewModel::changeFontSize,
                                        onPlayFull = { supId, sec ->
                                            viewModel.playSupplication(supId, sec, resumeFromLast = false)
                                            showFullPlayer = true
                                        },
                                        onPlaySection = { supId, sec ->
                                            viewModel.playSupplication(supId, sec, resumeFromLast = false)
                                        },
                                        onPrevSection = { viewModel.playbackController.seekToPreviousSection() },
                                        onNextSection = { viewModel.playbackController.seekToNextSection() },
                                        onToggleBookmark = viewModel::toggleBookmark,
                                        onMarkRead = viewModel::markSectionRead,
                                        onOpenAcademyForSection = { supId, sec ->
                                            viewModel.selectSupplication(supId)
                                            academyInitialSection = sec
                                            currentDest = MainDestination.ACADEMY
                                        }
                                    )

                                    MainDestination.RECITERS -> RecitersAndOfflineScreen(
                                        readers = readers,
                                        audioFiles = audioFiles,
                                        selectedReaderId = selectedReaderId,
                                        activeDownloads = activeDownloads,
                                        usedStorageMb = viewModel.getUsedStorageMb(),
                                        isAdmin = socialUi.isAdmin,
                                        onSelectFavoriteReader = viewModel::selectReader,
                                        onListenRecording = { reader, audio ->
                                            viewModel.selectReader(reader.id)
                                            viewModel.playSupplication(audio.supplicationId, audio.sectionNumber.coerceAtLeast(1))
                                            showFullPlayer = true
                                        },
                                        onDownloadAudio = viewModel::downloadAudio,
                                        onDownloadAllForReader = viewModel::downloadAllForReader,
                                        onPauseDownload = viewModel::pauseDownload,
                                        onDeleteDownload = viewModel::deleteDownload,
                                        onImportLocalAudio = viewModel::importLocalAudio,
                                        onOpenAdminPanel = { secondaryRoute = SecondaryRoute.ADMIN }
                                    )

                                    MainDestination.ACADEMY -> AcademyScreen(
                                        supplications = supplications,
                                        selectedSupplicationId = selectedSupId,
                                        sections = activeSectionsState,
                                        progressList = progressList,
                                        reviewsList = reviewsList,
                                        preferences = appPrefs,
                                        initialSectionNumber = academyInitialSection,
                                        onSelectSupplication = viewModel::selectSupplication,
                                        onPlaySection = { supId, sec ->
                                            viewModel.playSupplication(supId, sec, resumeFromLast = false)
                                        },
                                        onRecordStage = viewModel::recordAcademyStage,
                                        onRescheduleReview = viewModel::rescheduleReview
                                    )

                                    MainDestination.SOCIAL -> SocialScreen(
                                        currentUserId = userId,
                                        isSignedIn = isSignedIn,
                                        socialUi = socialUi,
                                        friendRequests = friendRequests,
                                        friendships = friendships,
                                        blocks = blocks,
                                        groups = groups,
                                        challenges = challenges,
                                        onSearchUsername = viewModel::searchUsername,
                                        onSendFriendRequest = viewModel::sendFriendRequest,
                                        onRespondFriendRequest = viewModel::respondToFriendRequest,
                                        onOpenFriendProfile = viewModel::openFriendProfile,
                                        onCloseFriendProfile = viewModel::closeFriendProfile,
                                        onRemoveFriend = viewModel::removeFriend,
                                        onBlockUser = viewModel::blockUser,
                                        onUnblockUser = viewModel::unblockUser,
                                        onCreateGroup = viewModel::createGroup,
                                        onCreateChallenge = viewModel::createChallenge,
                                        onCompleteChallenge = viewModel::completeChallenge,
                                        onSubmitReport = viewModel::submitReport,
                                        onDismissInviteResolution = viewModel::dismissInviteResolution,
                                        onOpenShareStory = { secondaryRoute = SecondaryRoute.SHARE_STORY }
                                    )
                                }
                            }
                        }

                        if (useRail && secondaryRoute == SecondaryRoute.NONE) {
                            MiniAudioPlayerBar(
                                state = playbackState,
                                onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
                                onNextSection = { viewModel.playbackController.seekToNextSection() },
                                onExpandPlayer = { showFullPlayer = true }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFullPlayer) {
        FullAudioPlayerSheet(
            state = playbackState,
            onDismiss = { showFullPlayer = false },
            onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
            onSeekTo = { viewModel.playbackController.seekTo(it) },
            onPreviousSection = { viewModel.playbackController.seekToPreviousSection() },
            onNextSection = { viewModel.playbackController.seekToNextSection() },
            onSpeedSelected = { viewModel.playbackController.setPlaybackSpeed(it) },
            onConfigureRepeat = { mode, count, start, end ->
                viewModel.playbackController.configureRepeat(mode, count, start, end)
            },
            onContinueModeSelected = { viewModel.playbackController.setContinueMode(it) },
            onClearError = { viewModel.playbackController.clearError() }
        )
    }
}
