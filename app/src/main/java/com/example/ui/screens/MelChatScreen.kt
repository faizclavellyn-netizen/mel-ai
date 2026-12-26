package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.AppReleaseDoc
import com.example.core.AppUpdateDownloadState
import com.example.core.AppUpdateManager
import com.example.core.ChatNotificationHelper
import com.example.core.MelNotificationSyncJobService
import com.example.core.MelTtsPlayer
import com.example.core.MelTtsState
import com.example.core.MelVoicePrefs
import com.example.core.OwnerNotificationHelper
import com.example.core.ShareCardExporter
import com.example.core.signOutUser
import com.example.data.AgentConnectorId
import com.example.data.AppMode
import com.example.data.BannerMedia
import com.example.data.BlobMood
import com.example.data.ChatMessageDoc
import com.example.data.MAX_MEL_CREDITS
import com.example.data.MelChatRepository
import com.example.data.MelChatTab
import com.example.data.PendingAttachment
import com.example.data.ProfileMediaStore
import com.example.data.SandboxTab
import com.example.data.ToolsTab
import com.example.data.defaultUsernameFrom
import com.example.ui.MelChatSocialViewModel
import com.example.ui.MelViewModel
import com.example.ui.StreamState
import com.example.ui.components.AboutMelScreen
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.ChainOfThoughtTimeline
import com.example.ui.components.ComposerDock
import com.example.ui.components.CreateEditSkillDialog
import com.example.ui.components.FluidGlassCircleButton
import com.example.ui.components.FluidGlassPill
import com.example.ui.components.LiquidBackdrop
import com.example.ui.components.MarkdownText
import com.example.ui.components.MelBlobCanvas
import com.example.ui.components.MelChatSocialOverlay
import com.example.ui.components.MelIcons
import com.example.ui.components.MelMiniBlobAvatar
import com.example.ui.components.OnboardingConsentDialog
import com.example.ui.components.OwnerBroadcastPopupPill
import com.example.ui.components.ProfileAvatarRing
import com.example.assistant.MelAccessibilityAgentService
import com.example.assistant.MelAssistantHelper
import com.example.ui.components.ProfileSheet
import com.example.ui.components.SandboxBottomSheet
import com.example.ui.components.SettingsScreen
import com.example.ui.components.SidebarDrawerContent
import com.example.ui.components.ToolsFullScreenOverlay
import com.example.ui.components.WhatsNewDialog
import com.example.ui.components.WhatsNewPrefs
import com.example.ui.formatTimeShort
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

@Composable
fun MelChatScreen(
    viewModel: MelViewModel,
    pendingOpenPeerUid: String? = null,
    pendingOpenAppUpdate: Boolean = false,
    onConsumePendingOpenPeer: () -> Unit = {},
    onConsumePendingOpenUpdate: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val skills by viewModel.skills.collectAsStateWithLifecycle()

    LaunchedEffect(context, viewModel.currentUserId) {
        viewModel.loadConnectors(context)
        viewModel.loadWorkspaceMemory(context)
    }

    val colors = MelTheme.colors
    val isAgent = uiState.appMode == AppMode.AGENT
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var showProfileSheet by remember { mutableStateOf(false) }
    var showMelChatOverlay by remember { mutableStateOf(false) }
    var showAboutOverlay by remember { mutableStateOf(false) }
    var showSettingsOverlay by remember { mutableStateOf(false) }
    var showWhatsNewDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showUpdateSheet by remember { mutableStateOf(false) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateSizeMb by remember { mutableStateOf<Float?>(null) }
    var centerNoticePill by remember { mutableStateOf<String?>(null) }
    var releasePublishedSignal by remember { mutableStateOf(0) }
    var checkedReleaseOverride by remember { mutableStateOf<AppReleaseDoc?>(null) }
    var updateDownloadState by remember { mutableStateOf<AppUpdateDownloadState>(AppUpdateDownloadState.Idle) }
    var isPublishingRelease by remember { mutableStateOf(false) }
    var canInstallPackages by remember { mutableStateOf(AppUpdateManager.canRequestPackageInstalls(context)) }
    var isDefaultAssistant by remember { mutableStateOf(MelAssistantHelper.isDefaultDigitalAssistant(context)) }
    var isAccessibilityAgentEnabled by remember { mutableStateOf(MelAccessibilityAgentService.isEnabled(context)) }
    var hasAssistantMicPermission by remember { mutableStateOf(MelAssistantHelper.hasRecordAudioPermission(context)) }
    val installedVersionCode = remember(context) { AppUpdateManager.getInstalledVersionCode(context) }
    val installedVersionName = remember(context) { AppUpdateManager.getInstalledVersionName(context) }
    val appUpdateDb = remember(context) {
        val dbId = context.applicationContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }
    val latestRelease by remember(appUpdateDb) {
        AppUpdateManager.observeLatestRelease(appUpdateDb)
    }.collectAsStateWithLifecycle(initialValue = null)
    val effectiveRelease = checkedReleaseOverride ?: latestRelease
    val hasUpdateAvailable = effectiveRelease != null && effectiveRelease.versionCode > installedVersionCode

    fun runLiveUpdateCheck() {
        if (isCheckingUpdate) return
        isCheckingUpdate = true
        centerNoticePill = null
        showUpdateSheet = false
        scope.launch {
            val fresh = AppUpdateManager.fetchLatestReleaseOnce(appUpdateDb) ?: latestRelease
            if (fresh != null) {
                checkedReleaseOverride = fresh
            }
            if (fresh != null && fresh.versionCode > installedVersionCode) {
                updateSizeMb = AppUpdateManager.fetchApkSizeMb(fresh.downloadUrl)
                isCheckingUpdate = false
                showUpdateSheet = true
            } else {
                kotlinx.coroutines.delay(550L)
                isCheckingUpdate = false
                centerNoticePill = "Versi Aplikasi Sudah Baru Tidak Ada Pembaruan"
            }
        }
    }

    val socialViewModel: MelChatSocialViewModel = viewModel(
        key = "melchat_${viewModel.currentUserId}",
        factory = viewModelFactory {
            initializer {
                val dbId = context.applicationContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                MelChatSocialViewModel(
                    repository = MelChatRepository(db, Firebase.auth),
                    currentUserId = viewModel.currentUserId
                )
            }
        }
    )
    val myGooglePhotoUrl = remember(viewModel.currentUserId) {
        Firebase.auth.currentUser?.photoUrl?.toString()
    }
    val socialUiState by socialViewModel.uiState.collectAsStateWithLifecycle()
    val myFollowerIds by socialViewModel.followerIds.collectAsStateWithLifecycle()
    val myFollowingIds by socialViewModel.followingIds.collectAsStateWithLifecycle()
    val ownerBroadcasts by socialViewModel.ownerBroadcasts.collectAsStateWithLifecycle()
    val activePopupBroadcast = remember(ownerBroadcasts, socialUiState.dismissedBroadcastIds) {
        ownerBroadcasts.firstOrNull { it.id !in socialUiState.dismissedBroadcastIds }
    }

    var hasNotifPermission by remember {
        mutableStateOf(OwnerNotificationHelper.canPostNotifications(context))
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        hasNotifPermission = OwnerNotificationHelper.canPostNotifications(context)
        if (hasNotifPermission) {
            MelNotificationSyncJobService.schedule(context)
        }
    }

    val assistantMicPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAssistantMicPermission = granted
        if (granted) {
            viewModel.showToast("Izin mikrofon Asisten MelAI aktif")
        }
    }

    LaunchedEffect(context) {
        OwnerNotificationHelper.ensureChannel(context)
        ChatNotificationHelper.ensureChannel(context)
        hasNotifPermission = OwnerNotificationHelper.canPostNotifications(context)
        if (hasNotifPermission) {
            MelNotificationSyncJobService.schedule(context)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            OwnerNotificationHelper.shouldPromptNotificationPermission(context)
        ) {
            OwnerNotificationHelper.markPermissionPrompted(context)
            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Kirim notifikasi panel Android untuk broadcast resmi owner/DEV (update, server, info).
    LaunchedEffect(ownerBroadcasts.firstOrNull()?.id, hasNotifPermission) {
        if (!hasNotifPermission) return@LaunchedEffect
        val latest = ownerBroadcasts.firstOrNull() ?: return@LaunchedEffect
        OwnerNotificationHelper.postOwnerBroadcastIfNew(context, latest)
    }

    // Kirim notifikasi panel Android saat rilis APK baru tersedia di appMeta/latestRelease.
    LaunchedEffect(latestRelease?.versionCode, hasNotifPermission) {
        if (!hasNotifPermission) return@LaunchedEffect
        val release = latestRelease ?: return@LaunchedEffect
        OwnerNotificationHelper.postAppUpdateIfNew(context, release, installedVersionCode)
    }

    // Buka halaman Pengaturan & langsung cek pembaruan saat user mengetuk notifikasi update di panel Android.
    LaunchedEffect(pendingOpenAppUpdate) {
        if (pendingOpenAppUpdate) {
            showSettingsOverlay = true
            runLiveUpdateCheck()
            onConsumePendingOpenUpdate()
        }
    }

    val publicProfiles by socialViewModel.publicProfiles.collectAsStateWithLifecycle()
    val dmThreads by socialViewModel.dmThreads.collectAsStateWithLifecycle()
    val activeMessages by socialViewModel.activeMessages.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppForeground by remember { mutableStateOf(true) }
    var seededChatNotifs by remember(viewModel.currentUserId) { mutableStateOf(false) }

    // Real-time online / last-seen presence synced with Android foreground lifecycle
    DisposableEffect(lifecycleOwner, socialViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    isAppForeground = true
                    socialViewModel.setAppInForeground(true)
                }
                Lifecycle.Event.ON_RESUME -> {
                    canInstallPackages = AppUpdateManager.canRequestPackageInstalls(context)
                    isDefaultAssistant = MelAssistantHelper.isDefaultDigitalAssistant(context)
                    isAccessibilityAgentEnabled = MelAccessibilityAgentService.isEnabled(context)
                    hasAssistantMicPermission = MelAssistantHelper.hasRecordAudioPermission(context)
                    val notifNow = OwnerNotificationHelper.canPostNotifications(context)
                    hasNotifPermission = notifNow
                    if (notifNow) {
                        MelNotificationSyncJobService.schedule(context)
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    isAppForeground = false
                    socialViewModel.setAppInForeground(false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(isAppForeground, socialViewModel) {
        if (!isAppForeground) return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(25_000L)
            socialViewModel.heartbeatPresence()
        }
    }

    // Open straight into DM thread when tapping a MelChat system notification
    LaunchedEffect(pendingOpenPeerUid) {
        if (!pendingOpenPeerUid.isNullOrBlank()) {
            showMelChatOverlay = true
            socialViewModel.openChatWith(pendingOpenPeerUid)
            onConsumePendingOpenPeer()
        }
    }

    // Post rich Android system notifications for incoming MelChat DMs with circular avatar & direct reply
    LaunchedEffect(dmThreads, publicProfiles, showMelChatOverlay, socialUiState.activePeerUid, isAppForeground, hasNotifPermission) {
        if (!hasNotifPermission || dmThreads.isEmpty()) return@LaunchedEffect
        if (!seededChatNotifs) {
            ChatNotificationHelper.seedExistingThreadsIfNeeded(context, viewModel.currentUserId, dmThreads)
            seededChatNotifs = true
        }
        val profilesMap = publicProfiles.associateBy { it.userId.ifBlank { it.id } }
        dmThreads.forEach { thread ->
            if (thread.lastSenderId.isNotBlank() && thread.lastSenderId != viewModel.currentUserId) {
                val peerUid = thread.peerIdFor(viewModel.currentUserId)
                val viewingThisNow = isAppForeground && showMelChatOverlay && socialUiState.activePeerUid == peerUid
                ChatNotificationHelper.postIncomingMessageIfNew(
                    context = context,
                    myUid = viewModel.currentUserId,
                    thread = thread,
                    peerProfile = profilesMap[peerUid],
                    isViewingThisPeerInForeground = viewingThisNow
                )
            }
        }
    }

    // Mark active DM read (triggers MelAI glowing double checks on sender's side) & clear notification
    LaunchedEffect(activeMessages.lastOrNull()?.seq, showMelChatOverlay, socialUiState.activePeerUid, isAppForeground) {
        if (isAppForeground && showMelChatOverlay && !socialUiState.activePeerUid.isNullOrBlank()) {
            val peerUid = socialUiState.activePeerUid ?: return@LaunchedEffect
            val threadId = com.example.data.dmThreadIdFor(viewModel.currentUserId, peerUid)
            ChatNotificationHelper.cancelChatNotification(context, threadId)
            val latestSeq = activeMessages.maxOfOrNull { it.seq } ?: 0L
            if (latestSeq > 0L) {
                socialViewModel.markActiveThreadReadIfNeeded(latestSeq)
            }
        }
    }

    // Locally persisted custom profile avatar & banner (image or video, zero-permission Photo Picker)
    var avatarBitmap by remember(viewModel.currentUserId) {
        mutableStateOf(ProfileMediaStore.loadAvatar(context, viewModel.currentUserId))
    }
    var bannerMedia by remember(viewModel.currentUserId) {
        mutableStateOf(ProfileMediaStore.loadBannerMedia(context, viewModel.currentUserId))
    }
    var avatarBase64 by remember(viewModel.currentUserId) { mutableStateOf<String?>(null) }
    var bannerBase64 by remember(viewModel.currentUserId) { mutableStateOf<String?>(null) }
    val isDevAccount = viewModel.isDevAccount

    val effectiveDisplayName = profile?.displayName?.ifBlank { viewModel.userDisplayName } ?: viewModel.userDisplayName
    val effectiveEmail = profile?.email?.ifBlank { viewModel.userEmail } ?: viewModel.userEmail
    val effectiveUsername = profile?.username?.ifBlank { defaultUsernameFrom(effectiveDisplayName, effectiveEmail) }
        ?: defaultUsernameFrom(effectiveDisplayName, effectiveEmail)
    val effectiveBio = profile?.bio.orEmpty()
    val effectiveCredits = profile?.credits ?: MAX_MEL_CREDITS
    val showOnboarding = profile != null && profile?.onboardingCompleted == false

    // Keep compressed Base64 copies in sync with local avatar & banner so other users & owner broadcasts show them
    LaunchedEffect(avatarBitmap) {
        avatarBase64 = if (avatarBitmap != null) ProfileMediaStore.encodeAvatarBase64(avatarBitmap) else ""
    }
    LaunchedEffect(bannerMedia) {
        bannerBase64 = if (bannerMedia != null) ProfileMediaStore.encodeBannerBase64(bannerMedia) else ""
    }

    val profileAvatarPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = ProfileMediaStore.saveAvatar(context, viewModel.currentUserId, uri)
                if (saved != null) {
                    avatarBitmap = saved
                    val encoded = ProfileMediaStore.encodeAvatarBase64(saved)
                    avatarBase64 = encoded
                    if (profile != null) {
                        socialViewModel.syncMyProfile(
                            displayName = effectiveDisplayName,
                            username = effectiveUsername,
                            bio = effectiveBio,
                            photoUrl = myGooglePhotoUrl,
                            avatarData = encoded,
                            bannerData = bannerBase64,
                            isDev = isDevAccount
                        )
                    }
                    viewModel.showToast("Foto profil diperbarui")
                } else {
                    viewModel.showToast("Gagal memuat foto profil")
                }
            }
        }
    }
    val profileBannerPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                ProfileMediaStore.saveBannerMedia(context, viewModel.currentUserId, uri)
                    .onSuccess { media ->
                        bannerMedia = media
                        val encoded = ProfileMediaStore.encodeBannerBase64(media)
                        bannerBase64 = encoded
                        if (profile != null) {
                            socialViewModel.syncMyProfile(
                                displayName = effectiveDisplayName,
                                username = effectiveUsername,
                                bio = effectiveBio,
                                photoUrl = myGooglePhotoUrl,
                                avatarData = avatarBase64,
                                bannerData = encoded,
                                isDev = isDevAccount
                            )
                        }
                        val label = if (media is BannerMedia.Video) "Banner video diperbarui" else "Banner foto diperbarui"
                        viewModel.showToast(label)
                    }
                    .onFailure { err ->
                        viewModel.showToast(err.message ?: "Gagal memuat banner profil")
                    }
            }
        }
    }

    LaunchedEffect(
        effectiveDisplayName,
        effectiveUsername,
        effectiveBio,
        myGooglePhotoUrl,
        avatarBase64,
        bannerBase64,
        isDevAccount
    ) {
        if (profile != null && avatarBase64 != null && bannerBase64 != null) {
            socialViewModel.syncMyProfile(
                displayName = effectiveDisplayName,
                username = effectiveUsername,
                bio = effectiveBio,
                photoUrl = myGooglePhotoUrl,
                avatarData = avatarBase64,
                bannerData = bannerBase64,
                isDev = isDevAccount
            )
        }
    }

    // Gemini 3.1 Flash TTS player & saved Indonesian voice choice
    val melTtsPlayer = remember(context) { MelTtsPlayer(context.applicationContext) }
    val ttsState by melTtsPlayer.state.collectAsStateWithLifecycle()
    var selectedVoiceId by remember { mutableStateOf(MelVoicePrefs.getSelectedVoiceId(context)) }
    DisposableEffect(melTtsPlayer) {
        onDispose {
            melTtsPlayer.release()
        }
    }

    // Speech-to-Text dictation helper
    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }
    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                viewModel.updateVoiceStatus("Siap mendengar…")
            }
            override fun onBeginningOfSpeech() {
                viewModel.updateVoiceStatus("Mendengarkan…")
            }
            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                viewModel.updateVoiceLevel(normalized)
            }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                viewModel.updateVoiceStatus("Memproses suara…")
                viewModel.updateVoiceLevel(0f)
            }
            override fun onError(error: Int) {
                viewModel.setVoiceRecording(false)
                val friendlyError = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "Suara belum terdengar jelas, coba ulangi ya."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Tidak ada suara terdeteksi."
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Koneksi terputus saat memproses suara."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Layanan suara sedang sibuk, coba sebentar lagi."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Izin mikrofon diperlukan untuk dikte suara."
                    SpeechRecognizer.ERROR_AUDIO -> "Mikrofon sedang dipakai aplikasi lain."
                    else -> "Gagal mengenali suara, silakan coba lagi."
                }
                viewModel.showToast(friendlyError)
            }
            override fun onResults(results: Bundle?) {
                viewModel.setVoiceRecording(false)
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull()
                if (!text.isNullOrBlank()) viewModel.appendVoiceTranscript(text)
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    viewModel.updateVoicePartial(partial)
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            speechRecognizer?.destroy()
        }
    }

    fun startDictation() {
        val sr = speechRecognizer ?: run {
            viewModel.showToast("Dikte suara belum tersedia di perangkat ini")
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Bicara untuk Mel AI…")
        }
        viewModel.setVoiceRecording(true, "Siap mendengar…")
        runCatching { sr.startListening(intent) }.onFailure {
            viewModel.setVoiceRecording(false)
            viewModel.showToast("Tidak bisa memulai mikrofon saat ini")
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startDictation() else viewModel.showToast("Izin mikrofon diperlukan untuk dikte suara")
    }

    // Zero-permission Photo Picker (Google Play compliant) with background decoding
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            viewModel.setProcessingAttachment(
                true,
                if (uris.size > 1) "Memproses ${uris.size} gambar…" else "Memproses gambar…"
            )
            var addedCount = 0
            var failedCount = 0
            uris.forEach { uri ->
                val result = withContext(Dispatchers.IO) {
                    val bmp = decodeBitmapFromUri(context, uri)
                    val name = queryFileName(context, uri) ?: "gambar.jpg"
                    if (bmp != null) name to bmp else null
                }
                if (result != null) {
                    viewModel.addAttachment(
                        PendingAttachment(
                            id = UUID.randomUUID().toString(),
                            name = result.first,
                            mimeType = "image/jpeg",
                            imageBitmap = result.second
                        )
                    )
                    addedCount++
                } else {
                    failedCount++
                }
            }
            viewModel.setProcessingAttachment(false)
            when {
                failedCount > 0 && addedCount == 0 -> viewModel.showToast("Gambar tidak dapat dibaca. Coba pilih file lain.")
                failedCount > 0 -> viewModel.showToast("$addedCount gambar siap, $failedCount gagal dimuat.")
                addedCount > 1 -> viewModel.showToast("$addedCount gambar siap dikirim")
            }
        }
    }

    // Camera capture preview (with runtime CAMERA permission)
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            viewModel.addAttachment(
                PendingAttachment(
                    id = UUID.randomUUID().toString(),
                    name = "kamera_${System.currentTimeMillis() % 10000}.jpg",
                    mimeType = "image/jpeg",
                    imageBitmap = bitmap
                )
            )
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) cameraLauncher.launch(null)
        else viewModel.showToast("Izin kamera diperlukan untuk memotret")
    }

    // Zero-permission File Picker via Storage Access Framework with background reading
    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            viewModel.setProcessingAttachment(true, "Membaca dokumen…")
            val loaded = withContext(Dispatchers.IO) {
                val fileName = queryFileName(context, uri) ?: "dokumen.txt"
                val mime = context.contentResolver.getType(uri) ?: "text/plain"
                val textContent = readTextSafeFromUri(context, uri)
                Triple(fileName, mime, textContent)
            }
            viewModel.setProcessingAttachment(false)
            val (fileName, mime, textContent) = loaded
            if (textContent.isNullOrBlank()) {
                viewModel.showToast("Dokumen \"$fileName\" kosong atau formatnya belum didukung.")
            } else {
                viewModel.addAttachment(
                    PendingAttachment(
                        id = UUID.randomUUID().toString(),
                        name = fileName,
                        mimeType = mime,
                        textContent = textContent
                    )
                )
                viewModel.showToast("Dokumen $fileName siap dikirim")
            }
        }
    }

    var pendingExportCode by remember { mutableStateOf<Pair<String, String>?>(null) }

    val exportCodeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? ->
        val pending = pendingExportCode
        pendingExportCode = null
        if (uri == null || pending == null) return@rememberLauncherForActivityResult
        val (fileName, content) = pending
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("Output stream kosong")
                }
            }
            if (saved.isSuccess) {
                viewModel.showToast("File $fileName berhasil disimpan")
            } else {
                viewModel.showToast("Gagal menyimpan file. Coba lokasi folder lain.")
            }
        }
    }

    fun exportCodeFile(fileName: String, code: String) {
        if (code.isBlank()) {
            viewModel.showToast("Tidak ada kode untuk diekspor")
            return
        }
        val safeName = fileName.trim().ifBlank { "snippet.txt" }
        pendingExportCode = safeName to code
        runCatching {
            exportCodeLauncher.launch(safeName)
        }.onFailure {
            pendingExportCode = null
            viewModel.showToast("Tidak dapat membuka penyimpanan file")
        }
    }

    fun shareCodeText(fileName: String, code: String) {
        if (code.isBlank()) {
            viewModel.showToast("Tidak ada kode untuk dibagikan")
            return
        }
        runCatching {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, fileName)
                putExtra(Intent.EXTRA_TEXT, code)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Bagikan $fileName"))
        }.onFailure {
            viewModel.showToast("Gagal membuka menu berbagi")
        }
    }

    fun copyToClipboard(text: String, feedback: String = "Jawaban disalin") {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Mel AI", text))
        viewModel.showToast(feedback)
    }

    fun speakText(targetKey: String, raw: String) {
        if (isAgent && !viewModel.isConnectorEnabled(AgentConnectorId.TTS_SPEAKER)) {
            viewModel.showToast("Aktifkan Pembaca Suara (TTS) di Tools > Konektor terlebih dahulu")
            return
        }
        val activeVoice = MelVoicePrefs.findById(selectedVoiceId)
        val current = ttsState
        val isStoppingSame = (current is MelTtsState.Synthesizing && current.targetKey == targetKey) ||
            (current is MelTtsState.Playing && current.targetKey == targetKey)
        melTtsPlayer.speak(
            targetKey = targetKey,
            rawText = raw,
            voice = activeVoice,
            onError = { err -> viewModel.showToast(err) }
        )
        if (!isStoppingSame) {
            viewModel.showToast("Menyiapkan suara ${activeVoice.displayName}…")
        }
    }

    var homeEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        homeEntered = true
    }

    val topMenuAlpha by animateFloatAsState(
        targetValue = if (homeEntered) 1f else 0f,
        animationSpec = tween(durationMillis = 360, delayMillis = 20, easing = FastOutSlowInEasing),
        label = "topMenuAlpha"
    )
    val topMenuOffsetY by animateDpAsState(
        targetValue = if (homeEntered) 0.dp else (-18).dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "topMenuOffsetY"
    )
    val topBrandAlpha by animateFloatAsState(
        targetValue = if (homeEntered) 1f else 0f,
        animationSpec = tween(durationMillis = 380, delayMillis = 60, easing = FastOutSlowInEasing),
        label = "topBrandAlpha"
    )
    val topActionScale by animateFloatAsState(
        targetValue = if (homeEntered) 1f else 0.76f,
        animationSpec = spring(dampingRatio = 0.66f, stiffness = Spring.StiffnessMediumLow),
        label = "topActionScale"
    )
    val topMelChatAlpha by animateFloatAsState(
        targetValue = if (homeEntered) 1f else 0f,
        animationSpec = tween(durationMillis = 340, delayMillis = 90, easing = FastOutSlowInEasing),
        label = "topMelChatAlpha"
    )
    val topNewChatAlpha by animateFloatAsState(
        targetValue = if (homeEntered) 1f else 0f,
        animationSpec = tween(durationMillis = 340, delayMillis = 135, easing = FastOutSlowInEasing),
        label = "topNewChatAlpha"
    )
    val topProfileAlpha by animateFloatAsState(
        targetValue = if (homeEntered) 1f else 0f,
        animationSpec = tween(durationMillis = 360, delayMillis = 180, easing = FastOutSlowInEasing),
        label = "topProfileAlpha"
    )
    val composerAlpha by animateFloatAsState(
        targetValue = if (homeEntered) 1f else 0f,
        animationSpec = tween(durationMillis = 420, delayMillis = 110, easing = FastOutSlowInEasing),
        label = "composerAlpha"
    )
    val composerOffsetY by animateDpAsState(
        targetValue = if (homeEntered) 0.dp else 110.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 260f),
        label = "composerOffsetY"
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedTablet = maxWidth >= 840.dp
        val isDrawerOpenOrOpening = !isExpandedTablet && drawerState.targetValue == DrawerValue.Open
        val focusBlurRadius by animateDpAsState(
            targetValue = when {
                showOnboarding -> 14.dp
                isDrawerOpenOrOpening -> 14.dp
                else -> 0.dp
            },
            animationSpec = tween(durationMillis = 260),
            label = "workspaceFocusBlur"
        )
        val workspaceScale by animateFloatAsState(
            targetValue = when {
                isDrawerOpenOrOpening -> 0.972f
                showOnboarding -> 0.985f
                else -> 1f
            },
            animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
            label = "workspaceFocusScale"
        )
        val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && focusBlurRadius > 0.dp) {
            Modifier.blur(focusBlurRadius)
        } else {
            Modifier
        }

        val mainWorkspace: @Composable (showMenuBtn: Boolean) -> Unit = { showMenuBtn ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = workspaceScale
                        scaleY = workspaceScale
                    }
                    .then(blurMod)
            ) {
                LiquidBackdrop(isAgentMode = isAgent)

                Column(modifier = Modifier.fillMaxSize()) {
                    // Top Bar with Glass Circles & Staggered Entrance Animation
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (showMenuBtn) {
                                FluidGlassCircleButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    visualSize = 40.dp,
                                    modifier = Modifier
                                        .graphicsLayer {
                                            alpha = topMenuAlpha
                                            translationY = topMenuOffsetY.toPx()
                                            scaleX = topActionScale
                                            scaleY = topActionScale
                                        }
                                        .testTag("open_sidebar_button")
                                ) {
                                    Box {
                                        Icon(
                                            imageVector = MelIcons.Menu,
                                            contentDescription = "Buka riwayat percakapan",
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        if (hasUpdateAvailable) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .align(Alignment.TopEnd)
                                                    .clip(CircleShape)
                                                    .background(MelCyan)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.width(if (showMenuBtn) 4.dp else 10.dp))
                            Text(
                                text = "Mel AI",
                                style = TextStyle(
                                    fontFamily = NewsreaderFontFamily,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                ),
                                modifier = Modifier.graphicsLayer {
                                    alpha = topBrandAlpha
                                    translationY = topMenuOffsetY.toPx() * 0.7f
                                }
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            AnimatedVisibility(
                                visible = isAgent || uiState.sandbox.terminalLogs.size > 4,
                                enter = fadeIn() + scaleIn(),
                                exit = fadeOut() + scaleOut()
                            ) {
                                FluidGlassCircleButton(
                                    onClick = { viewModel.toggleSandbox() },
                                    visualSize = 38.dp,
                                    modifier = Modifier.testTag("open_sandbox_button")
                                ) {
                                    Icon(
                                        imageVector = MelIcons.Terminal,
                                        contentDescription = "Buka atau tutup Terminal",
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            FluidGlassCircleButton(
                                onClick = { showMelChatOverlay = true },
                                visualSize = 38.dp,
                                modifier = Modifier
                                    .graphicsLayer {
                                        alpha = topMelChatAlpha
                                        translationY = topMenuOffsetY.toPx()
                                        scaleX = topActionScale
                                        scaleY = topActionScale
                                    }
                                    .testTag("top_melchat_button")
                            ) {
                                Icon(
                                    imageVector = MelIcons.Users,
                                    contentDescription = "Buka MelChat sosial",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            FluidGlassCircleButton(
                                onClick = { viewModel.startNewChat() },
                                visualSize = 38.dp,
                                modifier = Modifier
                                    .graphicsLayer {
                                        alpha = topNewChatAlpha
                                        translationY = topMenuOffsetY.toPx()
                                        scaleX = topActionScale
                                        scaleY = topActionScale
                                    }
                                    .testTag("top_new_chat_button")
                            ) {
                                Icon(
                                    imageVector = MelIcons.NewChat,
                                    contentDescription = "Obrolan baru",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            IconButton(
                                onClick = { showProfileSheet = true },
                                modifier = Modifier
                                    .graphicsLayer {
                                        alpha = topProfileAlpha
                                        translationY = topMenuOffsetY.toPx()
                                        scaleX = topActionScale
                                        scaleY = topActionScale
                                    }
                                    .testTag("profile_button")
                            ) {
                                ProfileAvatarRing(
                                    displayName = effectiveDisplayName,
                                    avatarBitmap = avatarBitmap,
                                    photoUrl = myGooglePhotoUrl,
                                    isDev = isDevAccount,
                                    size = 34.dp,
                                    ringWidth = 2.dp,
                                    fontSize = 11.sp,
                                    contentDescription = "Profil pengguna"
                                )
                            }
                        }
                    }

                    // Dynamic Island Owner/DEV Broadcast Popup (terlihat langsung di Mel AI tanpa buka MelChat)
                    val activeAuthorProfile = remember(publicProfiles, activePopupBroadcast?.authorUid) {
                        activePopupBroadcast?.authorUid?.let { uid ->
                            publicProfiles.firstOrNull { it.userId == uid || it.id == uid }
                        }
                    }
                    OwnerBroadcastPopupPill(
                        broadcast = activePopupBroadcast,
                        authorProfile = activeAuthorProfile,
                        myUid = viewModel.currentUserId,
                        myAvatarBitmap = avatarBitmap,
                        onOpenNotifications = {
                            socialViewModel.selectTab(MelChatTab.NOTIFICATIONS)
                            showMelChatOverlay = true
                        },
                        onDismiss = { id -> socialViewModel.dismissPopupBroadcast(id) }
                    )

                    // Error Banner
                    AnimatedVisibility(visible = !uiState.errorBanner.isNullOrBlank()) {
                        Surface(
                            color = colors.danger.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .border(1.dp, colors.danger.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = uiState.errorBanner.orEmpty(),
                                    color = colors.danger,
                                    fontSize = 12.5.sp,
                                    modifier = Modifier.weight(1f),
                                    fontFamily = PlusJakartaSansFontFamily
                                )
                                IconButton(onClick = { viewModel.clearError() }) {
                                    Icon(
                                        imageVector = MelIcons.Close,
                                        contentDescription = "Tutup pesan error",
                                        tint = colors.danger,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Main Content: Hero Empty State OR Active Thread
                    val showEmptyHero = uiState.activeConversationId == null &&
                        messages.isEmpty() &&
                        uiState.streamState is StreamState.Idle

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        AnimatedContent(
                            targetState = showEmptyHero,
                            transitionSpec = {
                                (fadeIn(tween(240)) +
                                    slideInVertically(spring(stiffness = Spring.StiffnessMediumLow)) { it / 14 } +
                                    scaleIn(initialScale = 0.97f, animationSpec = tween(240))) togetherWith
                                    (fadeOut(tween(170)) +
                                        slideOutVertically(tween(180)) { -it / 18 })
                            },
                            label = "heroThreadTransition",
                            modifier = Modifier.fillMaxSize()
                        ) { empty ->
                            if (empty) {
                                HeroEmptyStage(
                                    mood = uiState.blobMood,
                                    isAgentMode = isAgent,
                                    isDarkMode = colors.isDark,
                                    onBlobClick = { viewModel.triggerHappyBlob() }
                                )
                            } else {
                                ActiveChatThread(
                                    messages = messages,
                                    streamState = uiState.streamState,
                                    activeConvId = uiState.activeConversationId,
                                    isAgentMode = isAgent,
                                    userDisplayName = effectiveDisplayName,
                                    userAvatarBitmap = avatarBitmap,
                                    isDevAccount = isDevAccount,
                                    editingMessageId = uiState.editingMessageId,
                                    expandedCotIds = uiState.expandedCotMessageIds,
                                    onCopyText = { copyToClipboard(it) },
                                    onCopyCode = { copyToClipboard(it, "Kode disalin") },
                                    onPreviewCode = { lang, code -> viewModel.openCodeInSandbox(lang, code) },
                                    onFullscreenCode = { lang, code ->
                                        viewModel.openCodeInSandbox(
                                            language = lang,
                                            code = code,
                                            initialTab = SandboxTab.CODE,
                                            fullscreen = true
                                        )
                                    },
                                    onDownloadCode = { lang, code ->
                                        exportCodeFile(viewModel.fileNameForLanguage(lang), code)
                                    },
                                    onLike = { msg -> viewModel.toggleFeedback(msg, 1) },
                                    onDislike = { msg -> viewModel.toggleFeedback(msg, -1) },
                                    favoriteMessageIds = remember(uiState.favoriteMessages) {
                                        uiState.favoriteMessages.map { it.messageId }.toSet()
                                    },
                                    onToggleFavorite = { msg -> viewModel.toggleFavoriteMessage(context, msg) },
                                    onShareCard = { msg ->
                                        scope.launch {
                                            viewModel.showToast("Menyiapkan kartu bagikan…")
                                            ShareCardExporter.shareAiCard(
                                                context = context,
                                                title = if (isAgent) "Mel Agent · Kode & Aksi" else "Jawaban Mel AI",
                                                body = msg.text,
                                                badgeLabel = if (isAgent) "Mel 4.0 Quantum" else uiState.modelMode.displayName,
                                                isCodeCard = msg.text.contains("```")
                                            ).onFailure {
                                                viewModel.showToast("Gagal membuat kartu bagikan")
                                            }
                                        }
                                    },
                                    ttsState = ttsState,
                                    onSpeak = { msgId, text -> speakText("msg_$msgId", text) },
                                    onRegenerate = { viewModel.regenerateLastReply() },
                                    onStartEdit = { viewModel.startEditingMessage(it) },
                                    onSaveEdit = { msg, text -> viewModel.editAndResendMessage(msg, text) },
                                    onToggleCot = { viewModel.toggleCotForMessage(it) },
                                    onToggleStreamingCot = { viewModel.toggleStreamingCotExpanded() }
                                )
                            }
                        }

                        // Floating Toast Pill
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !uiState.toastMessage.isNullOrBlank(),
                            enter = fadeIn() + slideInVertically { it / 2 },
                            exit = fadeOut() + slideOutVertically { it / 2 },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp)
                        ) {
                            FluidGlassPill(
                                selected = true,
                                accentTint = MelCyan,
                                frostedOverlay = true,
                                shadowElevation = 8.dp
                            ) {
                                Text(
                                    text = uiState.toastMessage.orEmpty(),
                                    color = colors.textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }

                    // Bottom Floating Composer
                    ComposerDock(
                        inputText = uiState.inputText,
                        appMode = uiState.appMode,
                        modelMode = uiState.modelMode,
                        attachments = uiState.attachments,
                        isGenerating = uiState.streamState !is StreamState.Idle,
                        isRecordingVoice = uiState.isRecordingVoice,
                        voiceLevel = uiState.voiceLevel,
                        voiceStatusLabel = uiState.voiceStatusLabel,
                        voicePartialText = uiState.voicePartialText,
                        onCancelVoice = {
                            runCatching { speechRecognizer?.cancel() }
                            viewModel.setVoiceRecording(false)
                        },
                        isProcessingAttachment = uiState.isProcessingAttachment,
                        attachmentStatusLabel = uiState.attachmentStatusLabel,
                        showModeSwitcher = showEmptyHero,
                        agentSkills = skills,
                        onOpenCreateSkill = { viewModel.openCreateSkillDialog() },
                        onOpenTools = { viewModel.openToolsSheet(ToolsTab.EXPLORE) },
                        onInputChange = { viewModel.onInputChange(it) },
                        onModeChange = { viewModel.setAppMode(it) },
                        onModelChange = { viewModel.setModelMode(it) },
                        onPickCamera = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                PackageManager.PERMISSION_GRANTED
                            ) {
                                cameraLauncher.launch(null)
                            } else {
                                cameraPermLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        onPickGallery = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onPickFile = {
                            if (isAgent && !viewModel.isConnectorEnabled(AgentConnectorId.DOC_ATTACH)) {
                                viewModel.showToast("Aktifkan Lampiran Dokumen di Tools > Konektor terlebih dahulu")
                            } else {
                                fileLauncher.launch(
                                    arrayOf("text/*", "application/json", "application/xml", "text/csv", "text/markdown")
                                )
                            }
                        },
                        onRemoveAttachment = { viewModel.removeAttachment(it) },
                        onVoiceClick = {
                            if (isAgent && !viewModel.isConnectorEnabled(AgentConnectorId.VOICE_DICTATION)) {
                                viewModel.showToast("Aktifkan Dikte Suara di Tools > Konektor terlebih dahulu")
                                return@ComposerDock
                            }
                            if (uiState.isRecordingVoice) {
                                speechRecognizer?.stopListening()
                                viewModel.setVoiceRecording(false)
                            } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                PackageManager.PERMISSION_GRANTED
                            ) {
                                startDictation()
                            } else {
                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onSendOrStop = { viewModel.sendOrStop() },
                        modifier = Modifier.graphicsLayer {
                            alpha = composerAlpha
                            translationY = composerOffsetY.toPx()
                        }
                    )
                }
            }
        }

        if (isExpandedTablet) {
            Row(modifier = Modifier.fillMaxSize()) {
                SidebarDrawerContent(
                    conversations = conversations,
                    activeConversationId = uiState.activeConversationId,
                    searchQuery = uiState.searchQuery,
                    isDarkMode = colors.isDark,
                    isAgentMode = isAgent,
                    showCloseButton = false,
                    userDisplayName = effectiveDisplayName,
                    userUsername = effectiveUsername,
                    userCredits = effectiveCredits,
                    isDevAccount = isDevAccount,
                    userAvatarBitmap = avatarBitmap,
                    onSearchQueryChange = { viewModel.onSearchQueryChange(it) },
                    onNewChat = { viewModel.startNewChat() },
                    onSelectConversation = { viewModel.selectConversation(it) },
                    onRenameConversation = { id, title -> viewModel.renameConversation(id, title) },
                    onTogglePinConversation = { id, pinned -> viewModel.togglePinConversation(id, pinned) },
                    onDeleteConversation = { viewModel.deleteConversation(it) },
                    onToggleTheme = { viewModel.toggleTheme() },
                    onOpenProfile = { showProfileSheet = true },
                    onOpenTools = { viewModel.openToolsSheet(ToolsTab.EXPLORE) },
                    onOpenMelChat = { showMelChatOverlay = true },
                    onOpenAbout = { showAboutOverlay = true },
                    hasUpdateAvailable = hasUpdateAvailable,
                    latestVersionLabel = latestRelease?.versionName.orEmpty(),
                    conversationFolders = uiState.conversationFolders,
                    favoriteMessages = uiState.favoriteMessages,
                    activeFolderFilter = uiState.activeFolderFilter,
                    onFolderFilterChange = { viewModel.setFolderFilter(it) },
                    onAssignFolder = { convId, folder -> viewModel.setConversationFolder(context, convId, folder) },
                    onRemoveFavorite = { msgId -> viewModel.removeFavoriteMessage(context, msgId) },
                    onOpenSettings = { showSettingsOverlay = true },
                    onCloseDrawer = {}
                )
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    mainWorkspace(false)
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                scrimColor = Color.Black.copy(alpha = 0.42f),
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = Color.Transparent,
                        drawerContentColor = Color.Unspecified,
                        drawerTonalElevation = 0.dp,
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        SidebarDrawerContent(
                            conversations = conversations,
                            activeConversationId = uiState.activeConversationId,
                            searchQuery = uiState.searchQuery,
                            isDarkMode = colors.isDark,
                            isAgentMode = isAgent,
                            showCloseButton = true,
                            userDisplayName = effectiveDisplayName,
                            userUsername = effectiveUsername,
                            userCredits = effectiveCredits,
                            isDevAccount = isDevAccount,
                            userAvatarBitmap = avatarBitmap,
                            onSearchQueryChange = { viewModel.onSearchQueryChange(it) },
                            onNewChat = {
                                viewModel.startNewChat()
                                scope.launch { drawerState.close() }
                            },
                            onSelectConversation = { id ->
                                viewModel.selectConversation(id)
                                scope.launch { drawerState.close() }
                            },
                            onRenameConversation = { id, title -> viewModel.renameConversation(id, title) },
                            onTogglePinConversation = { id, pinned -> viewModel.togglePinConversation(id, pinned) },
                            onDeleteConversation = { viewModel.deleteConversation(it) },
                            onToggleTheme = { viewModel.toggleTheme() },
                            onOpenProfile = {
                                scope.launch { drawerState.close() }
                                showProfileSheet = true
                            },
                            onOpenTools = {
                                scope.launch { drawerState.close() }
                                viewModel.openToolsSheet(ToolsTab.EXPLORE)
                            },
                            onOpenMelChat = {
                                scope.launch { drawerState.close() }
                                showMelChatOverlay = true
                            },
                            onOpenAbout = {
                                scope.launch { drawerState.close() }
                                showAboutOverlay = true
                            },
                            hasUpdateAvailable = hasUpdateAvailable,
                            latestVersionLabel = latestRelease?.versionName.orEmpty(),
                            conversationFolders = uiState.conversationFolders,
                            favoriteMessages = uiState.favoriteMessages,
                            activeFolderFilter = uiState.activeFolderFilter,
                            onFolderFilterChange = { viewModel.setFolderFilter(it) },
                            onAssignFolder = { convId, folder -> viewModel.setConversationFolder(context, convId, folder) },
                            onRemoveFavorite = { msgId -> viewModel.removeFavoriteMessage(context, msgId) },
                            onOpenSettings = {
                                scope.launch { drawerState.close() }
                                showSettingsOverlay = true
                            },
                            onCloseDrawer = { scope.launch { drawerState.close() } }
                        )
                    }
                }
            ) {
                mainWorkspace(true)
            }
        }

        // Smooth radial wave overlay when toggling Percakapan <-> Agent
        com.example.ui.components.ModeShockwaveOverlay(isAgentMode = isAgent)
    }

    if (showProfileSheet) {
        ProfileSheet(
            displayName = effectiveDisplayName,
            username = effectiveUsername,
            bio = effectiveBio,
            birthDay = profile?.birthDay ?: 0,
            birthMonth = profile?.birthMonth ?: 0,
            birthYear = profile?.birthYear ?: 0,
            email = effectiveEmail,
            credits = effectiveCredits,
            isDevAccount = isDevAccount,
            currentModel = uiState.modelMode,
            avatarBitmap = avatarBitmap,
            bannerMedia = bannerMedia,
            followersCount = if (isDevAccount) com.example.data.DEV_DISPLAY_FOLLOWERS else myFollowerIds.size,
            followingCount = if (isDevAccount) com.example.data.DEV_DISPLAY_FOLLOWING else myFollowingIds.size,
            followersText = if (isDevAccount) com.example.data.DEV_DISPLAY_FOLLOWERS_TEXT else null,
            followingText = if (isDevAccount) com.example.data.DEV_DISPLAY_FOLLOWING_TEXT else null,
            onPickAvatar = {
                profileAvatarPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onPickBanner = {
                profileBannerPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                )
            },
            onRemoveBanner = {
                scope.launch {
                    ProfileMediaStore.clearBanner(context, viewModel.currentUserId)
                    bannerMedia = null
                    bannerBase64 = ""
                    if (profile != null) {
                        socialViewModel.syncMyProfile(
                            displayName = effectiveDisplayName,
                            username = effectiveUsername,
                            bio = effectiveBio,
                            photoUrl = myGooglePhotoUrl,
                            avatarData = avatarBase64,
                            bannerData = "",
                            isDev = isDevAccount
                        )
                    }
                    viewModel.showToast("Banner profil dihapus")
                }
            },
            onSaveProfile = { newName, newUsername, newBio, newBirthDay, newBirthMonth, newBirthYear ->
                viewModel.updateProfileDetails(
                    displayName = newName,
                    username = newUsername,
                    bio = newBio,
                    birthDay = newBirthDay,
                    birthMonth = newBirthMonth,
                    birthYear = newBirthYear
                )
            },
            onOpenAbout = {
                showProfileSheet = false
                showAboutOverlay = true
            },
            onSignOut = {
                showProfileSheet = false
                viewModel.stopGeneration()
                signOutUser(credentialManager, scope)
            },
            onDismiss = { showProfileSheet = false }
        )
    }

    if (showOnboarding) {
        OnboardingConsentDialog(
            initialDisplayName = effectiveDisplayName,
            initialBirthDay = profile?.birthDay ?: 0,
            initialBirthMonth = profile?.birthMonth ?: 0,
            initialBirthYear = profile?.birthYear ?: 0,
            onComplete = { chosenName, day, month, year, updatesOptIn ->
                viewModel.completeOnboarding(
                    displayName = chosenName,
                    birthDay = day,
                    birthMonth = month,
                    birthYear = year,
                    updatesOptIn = updatesOptIn
                )
            }
        )
    }

    LaunchedEffect(profile?.onboardingCompleted, showOnboarding) {
        if (profile?.onboardingCompleted == true && !showOnboarding && WhatsNewPrefs.shouldShow(context)) {
            kotlinx.coroutines.delay(2000L)
            if (WhatsNewPrefs.shouldShow(context)) {
                showWhatsNewDialog = true
            }
        }
    }

    if (showWhatsNewDialog) {
        WhatsNewDialog(
            onOpenAnnouncements = {
                WhatsNewPrefs.markSeen(context)
                showWhatsNewDialog = false
                socialViewModel.selectTab(MelChatTab.NOTIFICATIONS)
                showMelChatOverlay = true
            },
            onDismiss = {
                WhatsNewPrefs.markSeen(context)
                showWhatsNewDialog = false
            }
        )
    }

    if (uiState.sandbox.visible) {
        SandboxBottomSheet(
            state = uiState.sandbox,
            onSelectTab = { viewModel.selectSandboxTab(it) },
            onToggleFullscreen = { viewModel.toggleSandboxFullscreen() },
            onRunCommand = { viewModel.runSandboxCommand(it) },
            onClearTerminal = { viewModel.clearTerminalLogs() },
            onCopyLogs = { logs -> copyToClipboard(logs, "Log terminal disalin") },
            onConsoleMessage = { level, msg -> viewModel.logConsoleMessage(level, msg) },
            onCopyCode = { copyToClipboard(uiState.sandbox.code, "Kode workspace disalin") },
            onExportCode = { fileName, code -> exportCodeFile(fileName, code) },
            onShareCode = { fileName, code -> shareCodeText(fileName, code) },
            onDismiss = { viewModel.closeSandbox() }
        )
    }

    if (uiState.showToolsSheet && isAgent) {
        ToolsFullScreenOverlay(
            installedSkills = skills,
            connectors = uiState.connectors,
            initialTab = uiState.toolsInitialTab,
            onInstallPreset = { viewModel.installPresetSkill(it) },
            onToggleSkill = { skill, enabled -> viewModel.toggleSkill(skill, enabled) },
            onDeleteSkill = { viewModel.deleteSkill(it) },
            onEditSkill = { viewModel.openCreateSkillDialog(it) },
            onOpenCreateSkill = { viewModel.openCreateSkillDialog() },
            onUseSkillMention = { mention -> viewModel.insertSkillMention(mention) },
            onToggleConnector = { id, enabled -> viewModel.toggleConnector(context, id, enabled) },
            onDismiss = { viewModel.closeToolsSheet() }
        )
    }

    if (uiState.showCreateSkillDialog) {
        CreateEditSkillDialog(
            editingSkill = uiState.editingSkill,
            onSave = { slug, title, desc, instr, category ->
                viewModel.saveCustomSkill(slug, title, desc, instr, category)
            },
            onDismiss = { viewModel.closeCreateSkillDialog() }
        )
    }

    if (showMelChatOverlay) {
        MelChatSocialOverlay(
            socialViewModel = socialViewModel,
            myDisplayName = effectiveDisplayName,
            myUsername = effectiveUsername,
            myBio = effectiveBio,
            myPhotoUrl = myGooglePhotoUrl,
            myAvatarBitmap = avatarBitmap,
            isDevAccount = isDevAccount,
            mySkills = skills,
            onInstallSharedSkill = { msg ->
                viewModel.installSharedSkill(
                    slug = msg.skillSlug,
                    title = msg.skillTitle,
                    description = msg.skillDescription,
                    instructions = msg.skillInstructions
                )
                socialViewModel.showToast("@${msg.skillSlug} dipasang ke Tools")
            },
            onDismiss = { showMelChatOverlay = false }
        )
    }

    if (showAboutOverlay) {
        AboutMelScreen(
            onDismiss = { showAboutOverlay = false }
        )
    }

    if (showSettingsOverlay) {
        SettingsScreen(
            installedVersionCode = installedVersionCode,
            installedVersionName = installedVersionName,
            latestRelease = effectiveRelease,
            hasUpdateAvailable = hasUpdateAvailable,
            isCheckingUpdate = isCheckingUpdate,
            updateSizeMb = updateSizeMb,
            showUpdateSheet = showUpdateSheet,
            centerNoticePill = centerNoticePill,
            downloadState = updateDownloadState,
            canInstallPackages = canInstallPackages,
            isDevAccount = isDevAccount,
            isPublishingRelease = isPublishingRelease,
            releasePublishedSignal = releasePublishedSignal,
            isDefaultAssistant = isDefaultAssistant,
            isAccessibilityAgentEnabled = isAccessibilityAgentEnabled,
            hasMicPermission = hasAssistantMicPermission,
            selectedVoiceId = selectedVoiceId,
            ttsState = ttsState,
            onSelectVoice = { voice ->
                selectedVoiceId = voice.id
                MelVoicePrefs.saveSelectedVoice(context, voice.id)
                viewModel.showToast("Suara Mel AI diubah ke ${voice.displayName}")
            },
            onPreviewVoice = { voice ->
                melTtsPlayer.speak(
                    targetKey = "preview_${voice.id}",
                    rawText = voice.sampleGreeting,
                    voice = voice,
                    onError = { err -> viewModel.showToast(err) }
                )
            },
            onCheckForUpdate = { runLiveUpdateCheck() },
            onDismissUpdateSheet = { showUpdateSheet = false },
            onDismissCenterNotice = { centerNoticePill = null },
            onStartDownload = { release ->
                updateDownloadState = AppUpdateDownloadState.Downloading(0, 0f, 0f)
                scope.launch {
                    val result = AppUpdateManager.downloadApk(
                        context = context,
                        downloadUrl = release.downloadUrl,
                        versionCode = release.versionCode,
                        onProgress = { progress -> updateDownloadState = progress }
                    )
                    result.onSuccess { file ->
                        updateDownloadState = AppUpdateDownloadState.ReadyToInstall(file)
                        if (AppUpdateManager.canRequestPackageInstalls(context)) {
                            AppUpdateManager.launchApkInstaller(context, file)
                                .onFailure { err ->
                                    viewModel.showToast(err.message ?: "Gagal membuka installer")
                                }
                        } else {
                            viewModel.showToast("Izinkan instalasi sumber ini untuk memasang APK")
                        }
                    }.onFailure { err ->
                        updateDownloadState = AppUpdateDownloadState.Error(
                            err.message ?: "Gagal mengunduh APK pembaruan."
                        )
                    }
                }
            },
            onRequestInstallPermission = {
                AppUpdateManager.openInstallPermissionSettings(context)
            },
            onInstallReadyApk = {
                val readyFile = (updateDownloadState as? AppUpdateDownloadState.ReadyToInstall)?.apkFile
                if (readyFile != null) {
                    AppUpdateManager.launchApkInstaller(context, readyFile)
                        .onFailure { err ->
                            viewModel.showToast(err.message ?: "Gagal membuka installer Android")
                        }
                }
            },
            onPublishRelease = { vCode, vName, url, changelog, mandatory ->
                isPublishingRelease = true
                scope.launch {
                    AppUpdateManager.publishLatestRelease(
                        db = appUpdateDb,
                        auth = Firebase.auth,
                        versionCode = vCode,
                        versionName = vName,
                        downloadUrl = url,
                        changelog = changelog,
                        mandatory = mandatory
                    ).onSuccess {
                        checkedReleaseOverride = AppReleaseDoc(
                            versionCode = vCode,
                            versionName = vName,
                            downloadUrl = url,
                            changelog = changelog,
                            mandatory = mandatory
                        )
                        releasePublishedSignal++
                        centerNoticePill = "Pembaruan Sudah Diterapkan Silahkan Cek Pembaruan"
                    }.onFailure { err ->
                        viewModel.showToast(err.message ?: "Gagal menerbitkan pembaruan")
                    }
                    isPublishingRelease = false
                }
            },
            onSetDefaultAssistant = { MelAssistantHelper.openDigitalAssistantSettings(context) },
            onOpenAccessibilitySettings = { MelAccessibilityAgentService.openAccessibilitySettings(context) },
            onRequestMicPermission = {
                assistantMicPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onTestAssistantOverlay = {
                MelAssistantHelper.launchAssistantOverlay(context, previewMode = true)
            },
            onDismiss = {
                showUpdateSheet = false
                centerNoticePill = null
                showSettingsOverlay = false
            }
        )
    }

    if (showUpdateDialog) {
        AppUpdateDialog(
            installedVersionCode = installedVersionCode,
            installedVersionName = installedVersionName,
            latestRelease = latestRelease,
            downloadState = updateDownloadState,
            canInstallPackages = canInstallPackages,
            isDevAccount = isDevAccount,
            isPublishingRelease = isPublishingRelease,
            onStartDownload = { release ->
                updateDownloadState = AppUpdateDownloadState.Downloading(0, 0f, 0f)
                scope.launch {
                    val result = AppUpdateManager.downloadApk(
                        context = context,
                        downloadUrl = release.downloadUrl,
                        versionCode = release.versionCode,
                        onProgress = { progress -> updateDownloadState = progress }
                    )
                    result.onSuccess { file ->
                        updateDownloadState = AppUpdateDownloadState.ReadyToInstall(file)
                        if (AppUpdateManager.canRequestPackageInstalls(context)) {
                            AppUpdateManager.launchApkInstaller(context, file)
                                .onFailure { err ->
                                    viewModel.showToast(err.message ?: "Gagal membuka installer")
                                }
                        } else {
                            viewModel.showToast("Izinkan instalasi sumber ini untuk memasang APK")
                        }
                    }.onFailure { err ->
                        updateDownloadState = AppUpdateDownloadState.Error(
                            err.message ?: "Gagal mengunduh APK pembaruan."
                        )
                    }
                }
            },
            onRequestInstallPermission = {
                AppUpdateManager.openInstallPermissionSettings(context)
            },
            onInstallReadyApk = {
                val readyFile = (updateDownloadState as? AppUpdateDownloadState.ReadyToInstall)?.apkFile
                if (readyFile != null) {
                    AppUpdateManager.launchApkInstaller(context, readyFile)
                        .onFailure { err ->
                            viewModel.showToast(err.message ?: "Gagal membuka installer Android")
                        }
                }
            },
            onPublishRelease = { vCode, vName, url, changelog, mandatory ->
                isPublishingRelease = true
                scope.launch {
                    AppUpdateManager.publishLatestRelease(
                        db = appUpdateDb,
                        auth = Firebase.auth,
                        versionCode = vCode,
                        versionName = vName,
                        downloadUrl = url,
                        changelog = changelog,
                        mandatory = mandatory
                    ).onSuccess {
                        viewModel.showToast("Pembaruan v$vName diterbitkan")
                        showUpdateDialog = false
                    }.onFailure { err ->
                        viewModel.showToast(err.message ?: "Gagal menerbitkan pembaruan")
                    }
                    isPublishingRelease = false
                }
            },
            onDismiss = { showUpdateDialog = false }
        )
    }
}

@Composable
private fun HeroEmptyStage(
    mood: BlobMood,
    isAgentMode: Boolean,
    isDarkMode: Boolean,
    onBlobClick: () -> Unit
) {
    val colors = MelTheme.colors
    var stageEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        stageEntered = true
    }

    val blobEnterScale by animateFloatAsState(
        targetValue = if (stageEntered) 1f else 0.66f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow),
        label = "blobEnterScale"
    )
    val blobEnterAlpha by animateFloatAsState(
        targetValue = if (stageEntered) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "blobEnterAlpha"
    )
    val greetingEnterAlpha by animateFloatAsState(
        targetValue = if (stageEntered) 1f else 0f,
        animationSpec = tween(durationMillis = 460, delayMillis = 190, easing = FastOutSlowInEasing),
        label = "greetingEnterAlpha"
    )
    val greetingEnterOffsetY by animateDpAsState(
        targetValue = if (stageEntered) 0.dp else 28.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 240f),
        label = "greetingEnterOffsetY"
    )
    val greetingEnterScale by animateFloatAsState(
        targetValue = if (stageEntered) 1f else 0.93f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
        label = "greetingEnterScale"
    )

    val greetingInfinite = rememberInfiniteTransition(label = "greetingFade")
    val breathingAlpha by greetingInfinite.animateFloat(
        initialValue = 0.52f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "greetingAlpha"
    )
    val blobFloatOffset by greetingInfinite.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blobFloatOffset"
    )
    val blobBreathScale by greetingInfinite.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.018f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blobBreathScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                alpha = blobEnterAlpha
                translationY = blobFloatOffset.dp.toPx()
                val s = blobEnterScale * blobBreathScale
                scaleX = s
                scaleY = s
            }
        ) {
            MelBlobCanvas(
                mood = mood,
                isAgentMode = isAgentMode,
                isDarkMode = isDarkMode,
                size = 228.dp,
                onClick = onBlobClick
            )
        }

        Spacer(Modifier.height(8.dp))

        AnimatedContent(
            targetState = isAgentMode,
            transitionSpec = {
                (fadeIn(tween(420, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(340)) { it / 4 }) togetherWith
                    fadeOut(tween(220, easing = FastOutSlowInEasing))
            },
            label = "greetingModeFade"
        ) { agent ->
            Text(
                text = if (agent) "Apa yang ingin dibangun Mel Agent hari ini?" else "Haii, Ada yang bisa Mel bantu Hari Ini?",
                style = TextStyle(
                    fontFamily = NewsreaderFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                    color = colors.textPrimary,
                    letterSpacing = (-0.5).sp
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .padding(horizontal = 8.dp)
                    .graphicsLayer {
                        alpha = greetingEnterAlpha * breathingAlpha
                        translationY = greetingEnterOffsetY.toPx()
                        scaleX = greetingEnterScale
                        scaleY = greetingEnterScale
                    }
            )
        }
    }
}

@Composable
private fun ActiveChatThread(
    messages: List<ChatMessageDoc>,
    streamState: StreamState,
    activeConvId: String?,
    isAgentMode: Boolean,
    userDisplayName: String,
    userAvatarBitmap: Bitmap?,
    isDevAccount: Boolean,
    editingMessageId: String?,
    expandedCotIds: Set<String>,
    onCopyText: (String) -> Unit,
    onCopyCode: (String) -> Unit,
    onPreviewCode: (String, String) -> Unit,
    onFullscreenCode: (String, String) -> Unit,
    onDownloadCode: (String, String) -> Unit,
    onLike: (ChatMessageDoc) -> Unit,
    onDislike: (ChatMessageDoc) -> Unit,
    favoriteMessageIds: Set<String> = emptySet(),
    onToggleFavorite: (ChatMessageDoc) -> Unit = {},
    onShareCard: (ChatMessageDoc) -> Unit = {},
    ttsState: MelTtsState = MelTtsState.Idle,
    onSpeak: (String, String) -> Unit,
    onRegenerate: () -> Unit,
    onStartEdit: (String?) -> Unit,
    onSaveEdit: (ChatMessageDoc, String) -> Unit,
    onToggleCot: (String) -> Unit,
    onToggleStreamingCot: () -> Unit
) {
    val listState = rememberLazyListState()
    val colors = MelTheme.colors
    val streamSeq = when (streamState) {
        is StreamState.Thinking -> streamState.assistantSeq
        is StreamState.Streaming -> streamState.assistantSeq
        StreamState.Idle -> 0L
    }
    val alreadyPersistedInList = streamSeq > 0L && messages.any {
        it.role == "assistant" && it.seq == streamSeq
    }
    val hasStreamForConv = !alreadyPersistedInList && (
        (streamState is StreamState.Thinking && streamState.conversationId == activeConvId) ||
            (streamState is StreamState.Streaming && streamState.conversationId == activeConvId)
        )

    val streamTextLength = (streamState as? StreamState.Streaming)?.partialText?.length ?: 0

    LaunchedEffect(messages.size, streamState is StreamState.Thinking, streamTextLength / 80) {
        val total = messages.size + if (hasStreamForConv) 1 else 0
        if (total > 0) {
            listState.scrollToItem(total - 1)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        itemsIndexed(messages, key = { _, msg -> msg.id }) { idx, msg ->
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    if (msg.role == "user") {
                        UserMessageItem(
                            message = msg,
                            userDisplayName = userDisplayName,
                            userAvatarBitmap = userAvatarBitmap,
                            isDevAccount = isDevAccount,
                            isEditing = editingMessageId == msg.id,
                            onStartEdit = { onStartEdit(msg.id) },
                            onCancelEdit = { onStartEdit(null) },
                            onSaveEdit = { newText -> onSaveEdit(msg, newText) }
                        )
                    } else {
                        val isLast = idx == messages.lastIndex && !hasStreamForConv
                        AssistantMessageItem(
                            message = msg,
                            isLast = isLast,
                            isAgentMode = isAgentMode,
                            cotExpanded = msg.id in expandedCotIds,
                            onToggleCot = { onToggleCot(msg.id) },
                            onCopyText = { onCopyText(msg.text) },
                            onCopyCode = onCopyCode,
                            onPreviewCode = onPreviewCode,
                            onFullscreenCode = onFullscreenCode,
                            onDownloadCode = onDownloadCode,
                            onLike = { onLike(msg) },
                            onDislike = { onDislike(msg) },
                            isFavorite = msg.id in favoriteMessageIds,
                            onToggleFavorite = { onToggleFavorite(msg) },
                            onShareCard = { onShareCard(msg) },
                            ttsTargetKey = "msg_${msg.id}",
                            ttsState = ttsState,
                            onSpeak = { onSpeak(msg.id, msg.text) },
                            onRegenerate = onRegenerate
                        )
                    }
                }
            }
        }

        if (hasStreamForConv) {
            item(key = "streaming_bubble") {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isThinking = streamState is StreamState.Thinking
                        MelMiniBlobAvatar(
                            mood = if (isThinking) BlobMood.THINKING else BlobMood.SPEAKING,
                            isAgentMode = isAgentMode,
                            showThinkingHalo = isThinking,
                            size = 28.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mel AI",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                fontFamily = PlusJakartaSansFontFamily
                            )
                            when (streamState) {
                                is StreamState.Thinking -> {
                                    if (streamState.steps.isNotEmpty()) {
                                        ChainOfThoughtTimeline(
                                            steps = streamState.steps,
                                            activeStepIndex = streamState.activeStepIndex,
                                            isThinking = true,
                                            expanded = streamState.expanded,
                                            durationText = null,
                                            isAgentMode = isAgentMode,
                                            onToggleExpand = onToggleStreamingCot
                                        )
                                    } else {
                                        Text(
                                            text = "Sedang menyusun jawaban…",
                                            fontStyle = FontStyle.Italic,
                                            fontSize = 13.5.sp,
                                            color = colors.textMuted,
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                    }
                                }
                                is StreamState.Streaming -> {
                                    if (streamState.steps.isNotEmpty()) {
                                        ChainOfThoughtTimeline(
                                            steps = streamState.steps,
                                            activeStepIndex = streamState.steps.size,
                                            isThinking = false,
                                            expanded = streamState.cotExpanded,
                                            durationText = streamState.durationText,
                                            isAgentMode = isAgentMode,
                                            onToggleExpand = onToggleStreamingCot
                                        )
                                    }
                                    MarkdownText(
                                        markdown = streamState.partialText,
                                        isStreaming = true,
                                        onCopyCode = onCopyCode,
                                        onPreviewCode = onPreviewCode,
                                        onFullscreenCode = onFullscreenCode,
                                        onDownloadCode = onDownloadCode
                                    )
                                }
                                StreamState.Idle -> {}
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserMessageItem(
    message: ChatMessageDoc,
    userDisplayName: String,
    userAvatarBitmap: Bitmap?,
    isDevAccount: Boolean,
    isEditing: Boolean,
    onStartEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onSaveEdit: (String) -> Unit
) {
    val colors = MelTheme.colors
    var editDraft by remember(message.id, isEditing) { mutableStateOf(message.text) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.End
        ) {
            if (isEditing) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.glassComposer,
                    modifier = Modifier
                        .fillMaxWidth(0.95f)
                        .border(1.dp, colors.borderStrong, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = editDraft,
                            onValueChange = { editDraft = it },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(onClick = onCancelEdit) {
                                Text("Batal")
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = { onSaveEdit(editDraft) }) {
                                Text("Simpan & Kirim")
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 22.dp,
                        topEnd = 6.dp,
                        bottomStart = 22.dp,
                        bottomEnd = 22.dp
                    ),
                    color = colors.glassUserBubble,
                    modifier = Modifier
                        .widthIn(max = 290.dp)
                        .border(
                            1.dp,
                            colors.borderHairline,
                            RoundedCornerShape(topStart = 22.dp, topEnd = 6.dp, bottomStart = 22.dp, bottomEnd = 22.dp)
                        )
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)) {
                        if (message.attachmentLabels.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(bottom = 6.dp)
                            ) {
                                message.attachmentLabels.take(3).forEach { label ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colors.bgHover,
                                        modifier = Modifier.border(1.dp, colors.borderSubtle, RoundedCornerShape(8.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                MelIcons.FileDoc,
                                                contentDescription = null,
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = label,
                                                fontSize = 11.5.sp,
                                                color = colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.widthIn(max = 120.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Text(
                            text = message.text,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            color = colors.textPrimary,
                            fontFamily = PlusJakartaSansFontFamily
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .padding(top = 2.dp, end = 2.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onStartEdit)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = MelIcons.Edit,
                        contentDescription = "Edit pesan",
                        tint = colors.textMuted,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Edit",
                        fontSize = 11.5.sp,
                        color = colors.textMuted,
                        fontFamily = PlusJakartaSansFontFamily
                    )
                }
            }
        }
        Spacer(Modifier.width(9.dp))
        ProfileAvatarRing(
            displayName = userDisplayName,
            avatarBitmap = userAvatarBitmap,
            isDev = isDevAccount,
            size = 29.dp,
            ringWidth = 1.8.dp,
            fontSize = 9.5.sp,
            contentDescription = "Avatar pengguna",
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun AssistantMessageItem(
    message: ChatMessageDoc,
    isLast: Boolean,
    isAgentMode: Boolean,
    cotExpanded: Boolean,
    onToggleCot: () -> Unit,
    onCopyText: () -> Unit,
    onCopyCode: (String) -> Unit,
    onPreviewCode: (String, String) -> Unit,
    onFullscreenCode: (String, String) -> Unit,
    onDownloadCode: (String, String) -> Unit,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onShareCard: () -> Unit = {},
    ttsTargetKey: String = "",
    ttsState: MelTtsState = MelTtsState.Idle,
    onSpeak: () -> Unit,
    onRegenerate: () -> Unit
) {
    val colors = MelTheme.colors
    val timeText = remember(message.seq, message.createdAt) {
        val ms = message.createdAt?.toDate()?.time ?: message.seq
        if (ms > 0) formatTimeShort(ms) else ""
    }
    val cotSteps = remember(message.cotSummary) {
        message.cotSummary.lines().map { it.trim() }.filter { it.isNotEmpty() }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MelMiniBlobAvatar(
            mood = if (isLast && message.liked == 1) BlobMood.HAPPY else BlobMood.IDLE,
            isAgentMode = isAgentMode,
            showThinkingHalo = false,
            size = 28.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Mel AI",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    fontFamily = PlusJakartaSansFontFamily
                )
                if (timeText.isNotEmpty()) {
                    Text(
                        text = timeText,
                        fontSize = 11.5.sp,
                        color = colors.textMuted,
                        fontFamily = PlusJakartaSansFontFamily
                    )
                }
            }

            if (cotSteps.isNotEmpty()) {
                ChainOfThoughtTimeline(
                    steps = cotSteps,
                    activeStepIndex = cotSteps.size,
                    isThinking = false,
                    expanded = cotExpanded,
                    durationText = message.cotDurationText.ifBlank { null },
                    isAgentMode = isAgentMode,
                    onToggleExpand = onToggleCot
                )
            } else {
                Spacer(Modifier.height(4.dp))
            }

            MarkdownText(
                markdown = message.text,
                isStreaming = false,
                onCopyCode = onCopyCode,
                onPreviewCode = onPreviewCode,
                onFullscreenCode = onFullscreenCode,
                onDownloadCode = onDownloadCode
            )

            // Action Bar
            Row(
                modifier = Modifier.padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCopyText) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Salin jawaban",
                        tint = colors.textMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(onClick = onLike) {
                    Icon(
                        imageVector = if (message.liked == 1) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                        contentDescription = "Suka jawaban ini",
                        tint = if (message.liked == 1) colors.textPrimary else colors.textMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(onClick = onDislike) {
                    Icon(
                        imageVector = if (message.liked == -1) Icons.Rounded.ThumbDown else Icons.Outlined.ThumbDown,
                        contentDescription = "Kurang sesuai",
                        tint = if (message.liked == -1) colors.textPrimary else colors.textMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("message_favorite_button")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                        contentDescription = if (isFavorite) "Hapus dari favorit" else "Simpan ke favorit",
                        tint = if (isFavorite) MelPink else colors.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onShareCard,
                    modifier = Modifier.testTag("message_share_card_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Bagikan kartu AI",
                        tint = colors.textMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
                val isTtsLoading = ttsState is MelTtsState.Synthesizing && ttsState.targetKey == ttsTargetKey
                val isTtsPlaying = ttsState is MelTtsState.Playing && ttsState.targetKey == ttsTargetKey
                IconButton(
                    onClick = onSpeak,
                    modifier = Modifier.testTag("message_tts_button")
                ) {
                    when {
                        isTtsLoading -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = colors.textPrimary
                            )
                        }
                        isTtsPlaying -> {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Hentikan suara",
                                tint = MelPink,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Bacakan jawaban",
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                if (isLast) {
                    IconButton(onClick = onRegenerate) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Buat ulang jawaban",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun decodeBitmapFromUri(context: Context, uri: Uri, maxDim: Int = 1600): Bitmap? = try {
    val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val largest = maxOf(info.size.width, info.size.height)
            if (largest > maxDim) {
                val scale = maxDim.toFloat() / largest.toFloat()
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1)
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = false
        }
    } else {
        @Suppress("DEPRECATION")
        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
    }
    if (maxOf(raw.width, raw.height) > maxDim) {
        val scale = maxDim.toFloat() / maxOf(raw.width, raw.height).toFloat()
        Bitmap.createScaledBitmap(
            raw,
            (raw.width * scale).toInt().coerceAtLeast(1),
            (raw.height * scale).toInt().coerceAtLeast(1),
            true
        )
    } else {
        raw
    }
} catch (_: Exception) {
    null
}

private fun queryFileName(context: Context, uri: Uri): String? = try {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
} catch (_: Exception) {
    null
}

private fun readTextSafeFromUri(context: Context, uri: Uri): String? = try {
    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
        reader.readText().take(12_000)
    }
} catch (_: Exception) {
    null
}
