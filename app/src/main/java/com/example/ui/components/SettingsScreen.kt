package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.AppReleaseDoc
import com.example.core.AppUpdateDownloadState
import com.example.core.AppUpdateManager
import com.example.core.MelTtsState
import com.example.core.MelVoiceOption
import com.example.core.MelVoicePrefs
import com.example.data.BlobMood
import com.example.data.BroadcastCategory
import com.example.ui.theme.AgentCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.delay
import java.util.Locale

private enum class SettingsSubPage {
    ROOT,
    UPDATE_OWNER,
    RELEASE_EDITOR,
    ASSISTANT,
    VOICE_PICKER,
    NOTIFICATIONS
}

/**
 * Clean minimalist full-screen Pengaturan page:
 * - Root shows ONLY compact feature titles: "Pembaruan Aplikasi MelAI" & "Asisten Digital MelAI"
 * - Regular users tapping Pembaruan Aplikasi MelAI immediately check for updates with a loading pill,
 *   opening a rounded bottom sheet if an update exists or a center pill notification if up to date.
 * - Owner/DEV accounts see 2 options inside Pembaruan Aplikasi MelAI: "Cek Pembaruan" & "Rilis Pembaruan".
 */
@Composable
fun SettingsScreen(
    installedVersionCode: Long,
    installedVersionName: String,
    latestRelease: AppReleaseDoc?,
    hasUpdateAvailable: Boolean,
    isCheckingUpdate: Boolean,
    updateSizeMb: Float?,
    showUpdateSheet: Boolean,
    centerNoticePill: String?,
    downloadState: AppUpdateDownloadState,
    canInstallPackages: Boolean,
    isDevAccount: Boolean,
    isPublishingRelease: Boolean,
    releasePublishedSignal: Int,
    isDefaultAssistant: Boolean,
    hasMicPermission: Boolean,
    isAccessibilityAgentEnabled: Boolean = false,
    selectedVoiceId: String = MelVoicePrefs.DEFAULT_VOICE.id,
    ttsState: MelTtsState = MelTtsState.Idle,
    onSelectVoice: (MelVoiceOption) -> Unit = {},
    onPreviewVoice: (MelVoiceOption) -> Unit = {},
    onCheckForUpdate: () -> Unit,
    onDismissUpdateSheet: () -> Unit,
    onDismissCenterNotice: () -> Unit,
    onStartDownload: (AppReleaseDoc) -> Unit,
    onRequestInstallPermission: () -> Unit,
    onInstallReadyApk: () -> Unit,
    onPublishRelease: (
        versionCode: Long,
        versionName: String,
        downloadUrl: String,
        changelog: String,
        mandatory: Boolean
    ) -> Unit,
    onSetDefaultAssistant: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit = {},
    onTestAssistantOverlay: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentPage by remember { mutableStateOf(SettingsSubPage.ROOT) }
    var lastHandledPublishSignal by remember { mutableStateOf(releasePublishedSignal) }

    // Return to owner update menu automatically after a release is published
    LaunchedEffect(releasePublishedSignal) {
        if (releasePublishedSignal > lastHandledPublishSignal) {
            lastHandledPublishSignal = releasePublishedSignal
            if (currentPage == SettingsSubPage.RELEASE_EDITOR) {
                currentPage = SettingsSubPage.UPDATE_OWNER
            }
        }
    }

    // Auto-dismiss centered notice pill after a comfortable read duration
    LaunchedEffect(centerNoticePill) {
        if (!centerNoticePill.isNullOrBlank()) {
            delay(2800L)
            onDismissCenterNotice()
        }
    }

    fun navigateBack() {
        when {
            showUpdateSheet && downloadState !is AppUpdateDownloadState.Downloading -> onDismissUpdateSheet()
            currentPage == SettingsSubPage.RELEASE_EDITOR -> currentPage = SettingsSubPage.UPDATE_OWNER
            currentPage == SettingsSubPage.UPDATE_OWNER -> currentPage = SettingsSubPage.ROOT
            currentPage == SettingsSubPage.ASSISTANT -> currentPage = SettingsSubPage.ROOT
            currentPage == SettingsSubPage.VOICE_PICKER -> currentPage = SettingsSubPage.ROOT
            currentPage == SettingsSubPage.NOTIFICATIONS -> currentPage = SettingsSubPage.ROOT
            else -> onDismiss()
        }
    }

    BackHandler { navigateBack() }

    val colors = MelTheme.colors
    val headerTitle = when (currentPage) {
        SettingsSubPage.ROOT -> "Pengaturan"
        SettingsSubPage.UPDATE_OWNER -> "Pembaruan Aplikasi MelAI"
        SettingsSubPage.RELEASE_EDITOR -> "Rilis Pembaruan"
        SettingsSubPage.ASSISTANT -> "Asisten Digital MelAI"
        SettingsSubPage.VOICE_PICKER -> "Pilih Suara Mel AI"
        SettingsSubPage.NOTIFICATIONS -> "Notifikasi & Stabilitas"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPage)
            .testTag("settings_screen")
    ) {
        LiquidBackdrop(isAgentMode = false)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
        ) {
            // Sticky Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { navigateBack() },
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = MelIcons.ArrowBack,
                        contentDescription = "Kembali",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = headerTitle,
                    fontFamily = NewsreaderFontFamily,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = colors.borderSubtle)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                AnimatedContent(
                    targetState = currentPage,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        (fadeIn(tween(180)) + slideInHorizontally { w -> if (forward) w / 6 else -w / 6 })
                            .togetherWith(
                                fadeOut(tween(140)) + slideOutHorizontally { w -> if (forward) -w / 6 else w / 6 }
                            )
                    },
                    label = "settingsSubPage"
                ) { page ->
                    when (page) {
                        SettingsSubPage.ROOT -> {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 640.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // 1. Pembaruan Aplikasi MelAI (compact title-only row)
                                item(key = "menu_update") {
                                    SettingsMenuRow(
                                        icon = MelIcons.Sparkle,
                                        iconTint = if (hasUpdateAvailable) MelCyan else MelViolet,
                                        title = "Pembaruan Aplikasi MelAI",
                                        showDot = hasUpdateAvailable,
                                        onClick = {
                                            if (isDevAccount) {
                                                currentPage = SettingsSubPage.UPDATE_OWNER
                                            } else {
                                                onCheckForUpdate()
                                            }
                                        },
                                        modifier = Modifier.testTag("settings_menu_update")
                                    )
                                }

                                // 2. Asisten Digital MelAI (compact title-only row)
                                item(key = "menu_assistant") {
                                    SettingsMenuRow(
                                        icon = MelIcons.Mic,
                                        iconTint = if (isDefaultAssistant) AgentCyan else colors.textPrimary,
                                        title = "Asisten Digital MelAI",
                                        showDot = false,
                                        onClick = { currentPage = SettingsSubPage.ASSISTANT },
                                        modifier = Modifier.testTag("settings_menu_assistant")
                                    )
                                }

                                // 3. Pilih Suara Mel AI (Gemini 3.1 Flash TTS)
                                item(key = "menu_voice_picker") {
                                    SettingsMenuRow(
                                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                        iconTint = MelPink,
                                        title = "Pilih Suara Mel AI",
                                        showDot = false,
                                        onClick = { currentPage = SettingsSubPage.VOICE_PICKER },
                                        modifier = Modifier.testTag("settings_menu_voice_picker")
                                    )
                                }

                                // 4. Notifikasi & Stabilitas Lintas Perangkat
                                item(key = "menu_notifications") {
                                    SettingsMenuRow(
                                        icon = MelIcons.Bell,
                                        iconTint = MelCyan,
                                        title = "Notifikasi & Stabilitas",
                                        showDot = false,
                                        onClick = { currentPage = SettingsSubPage.NOTIFICATIONS },
                                        modifier = Modifier.testTag("settings_menu_notifications")
                                    )
                                }
                            }
                        }

                        SettingsSubPage.UPDATE_OWNER -> {
                            // Owner/DEV sees ONLY 2 compact options: Cek Pembaruan & Rilis Pembaruan
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 640.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item(key = "owner_check_update") {
                                    SettingsMenuRow(
                                        icon = MelIcons.Sparkle,
                                        iconTint = if (hasUpdateAvailable) MelCyan else colors.textPrimary,
                                        title = "Cek Pembaruan",
                                        showDot = hasUpdateAvailable,
                                        onClick = onCheckForUpdate,
                                        modifier = Modifier.testTag("settings_owner_check_update")
                                    )
                                }
                                item(key = "owner_release_update") {
                                    SettingsMenuRow(
                                        icon = MelIcons.Megaphone,
                                        iconTint = MelViolet,
                                        title = "Rilis Pembaruan",
                                        showDot = false,
                                        onClick = { currentPage = SettingsSubPage.RELEASE_EDITOR },
                                        modifier = Modifier.testTag("settings_owner_release_update")
                                    )
                                }
                            }
                        }

                        SettingsSubPage.RELEASE_EDITOR -> {
                            OwnerReleaseEditorContent(
                                installedVersionCode = installedVersionCode,
                                latestRelease = latestRelease,
                                isPublishingRelease = isPublishingRelease,
                                onPublishRelease = onPublishRelease
                            )
                        }

                        SettingsSubPage.ASSISTANT -> {
                            AssistantSettingsDetailContent(
                                isDefaultAssistant = isDefaultAssistant,
                                hasMicPermission = hasMicPermission,
                                isAccessibilityAgentEnabled = isAccessibilityAgentEnabled,
                                onSetDefaultAssistant = onSetDefaultAssistant,
                                onRequestMicPermission = onRequestMicPermission,
                                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                                onTestAssistantOverlay = onTestAssistantOverlay
                            )
                        }

                        SettingsSubPage.VOICE_PICKER -> {
                            VoicePickerSettingsContent(
                                selectedVoiceId = selectedVoiceId,
                                ttsState = ttsState,
                                onSelectVoice = onSelectVoice,
                                onPreviewVoice = onPreviewVoice
                            )
                        }

                        SettingsSubPage.NOTIFICATIONS -> {
                            NotificationsSettingsDetailContent()
                        }
                    }
                }
            }
        }

        // Loading pill while checking updates ("Mengecek Pembaruan MelAI...")
        AnimatedVisibility(
            visible = isCheckingUpdate,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (colors.isDark) 0.34f else 0.16f))
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                FluidGlassPill(
                    frostedOverlay = true,
                    selected = true,
                    modifier = Modifier.testTag("update_checking_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.2.dp,
                            color = MelCyan
                        )
                        Text(
                            text = "Mengecek Pembaruan MelAI...",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }

        // Center popup notification pill ("Versi Aplikasi Sudah Baru..." or "Pembaruan Sudah Diterapkan...")
        AnimatedVisibility(
            visible = !centerNoticePill.isNullOrBlank() && !isCheckingUpdate,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissCenterNotice
                    ),
                contentAlignment = Alignment.Center
            ) {
                FluidGlassPill(
                    frostedOverlay = true,
                    selected = true,
                    modifier = Modifier
                        .padding(horizontal = 28.dp)
                        .testTag("settings_center_notice_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = MelIcons.ShieldCheck,
                            contentDescription = null,
                            tint = MelCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = centerNoticePill.orEmpty(),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Rounded Bottom Sheet when an update IS available ("Pembaruan Tersedia")
        AnimatedVisibility(
            visible = showUpdateSheet && latestRelease != null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            val release = latestRelease
            val isDownloading = downloadState is AppUpdateDownloadState.Downloading
            val allowDismiss = !isDownloading && !(release?.mandatory == true)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (colors.isDark) 0.44f else 0.24f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { if (allowDismiss) onDismissUpdateSheet() }
                    ),
                contentAlignment = Alignment.BottomCenter
            ) {
                AnimatedVisibility(
                    visible = showUpdateSheet && release != null,
                    enter = slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        initialOffsetY = { it }
                    ),
                    exit = slideOutVertically(targetOffsetY = { it })
                ) {
                    if (release != null) {
                        UpdateAvailableBottomSheet(
                            release = release,
                            updateSizeMb = updateSizeMb,
                            downloadState = downloadState,
                            canInstallPackages = canInstallPackages,
                            allowDismiss = allowDismiss,
                            onStartDownload = { onStartDownload(release) },
                            onRequestInstallPermission = onRequestInstallPermission,
                            onInstallReadyApk = onInstallReadyApk,
                            onDismiss = onDismissUpdateSheet
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    showDot: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    FluidGlassCard(
        cornerRadius = 22.dp,
        frostedOverlay = true,
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(iconTint.copy(alpha = if (colors.isDark) 0.16f else 0.11f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MelCyan)
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun UpdateAvailableBottomSheet(
    release: AppReleaseDoc,
    updateSizeMb: Float?,
    downloadState: AppUpdateDownloadState,
    canInstallPackages: Boolean,
    allowDismiss: Boolean,
    onStartDownload: () -> Unit,
    onRequestInstallPermission: () -> Unit,
    onInstallReadyApk: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MelTheme.colors
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val sizeLabel = remember(updateSizeMb) {
        if (updateSizeMb != null && updateSizeMb > 0f) {
            String.format(Locale.US, "%.1f MB", updateSizeMb)
        } else {
            "Otomatis saat mengunduh"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 580.dp)
            .clip(sheetShape)
            .background(
                Brush.verticalGradient(
                    colors = if (colors.isDark) {
                        listOf(Color(0xFF1E212C).copy(alpha = 0.96f), Color(0xFF12141B).copy(alpha = 0.98f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.96f), Color(0xFFF3F6FC).copy(alpha = 0.98f))
                    }
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 16.dp)
            .testTag("update_available_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Handle bar
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .widthIn(min = 42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(MelCyan, MelViolet, MelPink)))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pembaruan Tersedia",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (allowDismiss) {
                    FluidGlassCircleButton(
                        onClick = onDismiss,
                        visualSize = 36.dp,
                        modifier = Modifier.testTag("update_sheet_close_button")
                    ) {
                        Icon(
                            imageVector = MelIcons.Close,
                            contentDescription = "Tutup",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Structured bullet details matching requested format
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UpdateBulletLine(label = "Versi", value = release.versionName.ifBlank { "1.0.${release.versionCode}" })
                UpdateBulletLine(label = "Build", value = release.versionCode.toString())
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "•",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MelCyan
                    )
                    Text(
                        text = release.changelog.ifBlank {
                            "Perbaikan performa, stabilitas, dan penyegaran tampilan Mel AI."
                        },
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        color = colors.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
                UpdateBulletLine(label = "Ukuran Pembaruan", value = sizeLabel)
            }

            // Download progress or status message
            when (downloadState) {
                is AppUpdateDownloadState.Downloading -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { (downloadState.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape),
                            color = MelCyan,
                            trackColor = colors.bgActive
                        )
                        val info = if (downloadState.totalMb > 0f) {
                            String.format(
                                Locale.US,
                                "Mengunduh %d%% (%.1f / %.1f MB)",
                                downloadState.progressPercent,
                                downloadState.downloadedMb,
                                downloadState.totalMb
                            )
                        } else {
                            String.format(Locale.US, "Mengunduh %.1f MB…", downloadState.downloadedMb)
                        }
                        Text(
                            text = info,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = colors.textSecondary
                        )
                    }
                }
                is AppUpdateDownloadState.Error -> {
                    Text(
                        text = downloadState.message,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        color = colors.danger
                    )
                }
                is AppUpdateDownloadState.ReadyToInstall -> {
                    Text(
                        text = "APK siap dipasang tanpa menghapus data aplikasi.",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = MelCyan
                    )
                }
                AppUpdateDownloadState.Idle -> Unit
            }

            Spacer(Modifier.height(2.dp))

            // Full-width bottom pill action button
            when {
                downloadState is AppUpdateDownloadState.Downloading -> {
                    FluidGlassPill(
                        frostedOverlay = true,
                        selected = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MelCyan
                            )
                            Text(
                                text = "Mengunduh pembaruan…",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                !canInstallPackages && downloadState is AppUpdateDownloadState.ReadyToInstall -> {
                    RotatingConicBorderPill(
                        gradientColors = broadcastCategoryConicColors(BroadcastCategory.UPDATE),
                        selected = true,
                        onClick = onRequestInstallPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_sheet_permission_button")
                    ) {
                        Text(
                            text = "Izinkan Instalasi",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(vertical = 14.dp)
                        )
                    }
                }

                downloadState is AppUpdateDownloadState.ReadyToInstall -> {
                    RotatingConicBorderPill(
                        gradientColors = broadcastCategoryConicColors(BroadcastCategory.UPDATE),
                        selected = true,
                        onClick = onInstallReadyApk,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_sheet_install_button")
                    ) {
                        Text(
                            text = "Pasang Sekarang",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(vertical = 14.dp)
                        )
                    }
                }

                else -> {
                    RotatingConicBorderPill(
                        gradientColors = broadcastCategoryConicColors(BroadcastCategory.UPDATE),
                        selected = true,
                        onClick = {
                            if (!canInstallPackages) onRequestInstallPermission()
                            else onStartDownload()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_sheet_primary_button")
                    ) {
                        Text(
                            text = if (!canInstallPackages) "Izinkan & Perbarui Sekarang" else "Perbarui Sekarang",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(vertical = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateBulletLine(
    label: String,
    value: String
) {
    val colors = MelTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "•",
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = MelCyan
        )
        Text(
            text = "$label: ",
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            color = colors.textSecondary
        )
        Text(
            text = value,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            color = colors.textPrimary
        )
    }
}

@Composable
private fun OwnerReleaseEditorContent(
    installedVersionCode: Long,
    latestRelease: AppReleaseDoc?,
    isPublishingRelease: Boolean,
    onPublishRelease: (
        versionCode: Long,
        versionName: String,
        downloadUrl: String,
        changelog: String,
        mandatory: Boolean
    ) -> Unit
) {
    val colors = MelTheme.colors
    val suggestedBuild = maxOf(installedVersionCode, latestRelease?.versionCode ?: 0L) + 1L
    var draftVersionCode by remember(latestRelease, installedVersionCode) {
        mutableStateOf(suggestedBuild.toString())
    }
    var draftVersionName by remember(latestRelease, installedVersionCode) {
        mutableStateOf("1.0.$suggestedBuild")
    }
    var draftChangelog by remember { mutableStateOf("") }
    var draftUrl by remember(latestRelease) {
        mutableStateOf(
            latestRelease?.downloadUrl?.trim()?.takeIf { it.startsWith("https://") }
                ?: AppUpdateManager.DEFAULT_RELEASE_APK_URL
        )
    }
    var draftMandatory by remember { mutableStateOf(false) }
    var showCustomUrl by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            FluidGlassCard(
                cornerRadius = 26.dp,
                frostedOverlay = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Rilis Pembaruan APK",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = colors.textPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = draftVersionCode,
                            onValueChange = { draftVersionCode = it.filter(Char::isDigit) },
                            label = { Text("Build #", fontSize = 12.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(0.42f)
                        )
                        OutlinedTextField(
                            value = draftVersionName,
                            onValueChange = { draftVersionName = it.take(32) },
                            label = { Text("Versi", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(0.58f)
                        )
                    }
                    OutlinedTextField(
                        value = draftChangelog,
                        onValueChange = { draftChangelog = it.take(1000) },
                        label = { Text("Deskripsi / Catatan Pembaruan", fontSize = 12.sp) },
                        minLines = 3,
                        maxLines = 7,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Link APK GitHub terhubung otomatis di latar belakang.",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.5.sp,
                        color = MelCyan
                    )
                    FluidGlassPill(
                        onClick = { showCustomUrl = !showCustomUrl },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (showCustomUrl) "Tutup Pengaturan Link" else "Ubah Link APK (Opsional)",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    AnimatedVisibility(visible = showCustomUrl) {
                        OutlinedTextField(
                            value = draftUrl,
                            onValueChange = { draftUrl = it.take(500) },
                            label = { Text("Link Direct APK (https://...)", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Checkbox(
                            checked = draftMandatory,
                            onCheckedChange = { draftMandatory = it }
                        )
                        Text(
                            text = "Wajib diperbarui",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = colors.textSecondary
                        )
                    }

                    val resolvedUrl = draftUrl.trim().ifBlank { AppUpdateManager.DEFAULT_RELEASE_APK_URL }
                    val canPublish = draftVersionCode.toLongOrNull() != null &&
                        draftVersionName.isNotBlank() &&
                        resolvedUrl.startsWith("https://") &&
                        !isPublishingRelease

                    RotatingConicBorderPill(
                        gradientColors = broadcastCategoryConicColors(BroadcastCategory.UPDATE),
                        selected = canPublish,
                        onClick = {
                            if (canPublish) {
                                onPublishRelease(
                                    draftVersionCode.toLong(),
                                    draftVersionName.trim(),
                                    resolvedUrl,
                                    draftChangelog.trim(),
                                    draftMandatory
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_launch_release_button")
                    ) {
                        Text(
                            text = if (isPublishingRelease) "Meluncurkan…" else "Luncurkan Pembaruan",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (canPublish) colors.textPrimary else colors.textMuted,
                            modifier = Modifier.padding(vertical = 13.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantSettingsDetailContent(
    isDefaultAssistant: Boolean,
    hasMicPermission: Boolean,
    isAccessibilityAgentEnabled: Boolean,
    onSetDefaultAssistant: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onTestAssistantOverlay: () -> Unit
) {
    val colors = MelTheme.colors
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            FluidGlassCard(
                cornerRadius = 26.dp,
                frostedOverlay = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_assistant_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MelMiniBlobAvatar(
                            mood = if (isDefaultAssistant) BlobMood.HAPPY else BlobMood.IDLE,
                            isAgentMode = isDefaultAssistant,
                            showThinkingHalo = false,
                            size = 42.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Asisten Digital Android",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (isDefaultAssistant) {
                                    "Aktif sebagai asisten default HP"
                                } else {
                                    "Belum menjadi asisten default"
                                },
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = if (isDefaultAssistant) AgentCyan else colors.textSecondary
                            )
                        }
                    }

                    Text(
                        text = "Panggil Asisten MelAI dengan menahan tombol Power atau Home untuk membuka aplikasi (mis. Mobile Legends, YouTube), mengatur alarm/timer, membuat draft WhatsApp, atau bertanya cepat lewat suara.",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        lineHeight = 18.5.sp,
                        color = colors.textSecondary
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistantStatusRow(
                            label = "Asisten Default HP",
                            value = if (isDefaultAssistant) "Aktif" else "Nonaktif",
                            active = isDefaultAssistant
                        )
                        AssistantStatusRow(
                            label = "Izin Mikrofon",
                            value = if (hasMicPermission) "Diizinkan" else "Belum diizinkan",
                            active = hasMicPermission
                        )
                    }

                    FluidGlassPill(
                        selected = true,
                        onClick = onSetDefaultAssistant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_set_default_assistant_button")
                    ) {
                        Text(
                            text = if (isDefaultAssistant) "Atur Ulang Asisten Default" else "Jadikan Asisten Default",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FluidGlassPill(
                            onClick = onTestAssistantOverlay,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_test_assistant_button")
                        ) {
                            Text(
                                text = "Coba Overlay",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(vertical = 11.dp)
                            )
                        }
                        if (!hasMicPermission) {
                            FluidGlassPill(
                                onClick = onRequestMicPermission,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_mic_permission_button")
                            ) {
                                Text(
                                    text = "Izinkan Mic",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = MelCyan,
                                    modifier = Modifier.padding(vertical = 11.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colors.borderSubtle)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Contoh perintah suara / ketik:",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "• \"Carikan pengaturan tampilan\" / \"Buka Wi-Fi\"\n• \"Hidupkan hotspot\" / \"Matikan hotspot\"\n• \"Buka Mobile Legends\" / \"Buka YouTube\"\n• \"Pasang alarm jam 06:00\" / \"Timer 5 menit\"",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = colors.textSecondary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Penting untuk Samsung / HP baru: jika tahan tombol Home masih membuka Google, matikan fitur \"Lingkari untuk Telusuri\" (Circle to Search) di Pengaturan HP → Tampilan → Bilah navigasi, lalu atur tombol Power/Samping ke Aplikasi asisten digital.",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            lineHeight = 16.5.sp,
                            color = colors.textMuted
                        )
                    }
                }
            }
        }

        // Optional Experimental Accessibility Automation Agent Card
        item(key = "assistant_accessibility_card") {
            FluidGlassCard(
                cornerRadius = 26.dp,
                frostedOverlay = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_accessibility_agent_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Mode Agen Aksesibilitas (Opsional)",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = colors.textPrimary
                    )
                    AssistantStatusRow(
                        label = "Status Agen Klik/Geser",
                        value = if (isAccessibilityAgentEnabled) "Aktif" else "Nonaktif (Opsional)",
                        active = isAccessibilityAgentEnabled
                    )
                    Text(
                        text = "Khusus eksperimen APK: mengizinkan MelAI menggeser layar dan menekan tombol tertentu (seperti sakelar Hotspot) secara otomatis memakai pencocokan label lintas merek HP (Samsung, Xiaomi, Oppo, Vivo). Aplikasi keuangan, hapus data, & sandi selalu diblokir otomatis.",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        lineHeight = 17.5.sp,
                        color = colors.textSecondary
                    )
                    FluidGlassPill(
                        selected = isAccessibilityAgentEnabled,
                        onClick = onOpenAccessibilitySettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_accessibility_button")
                    ) {
                        Text(
                            text = if (isAccessibilityAgentEnabled) "Kelola Aksesibilitas MelAI" else "Aktifkan Mode Agen (Opsional)",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                    Text(
                        text = "Catatan APK GitHub (Android 13–16): jika pilihan Mel AI terlihat abu-abu, buka Info Aplikasi Mel AI → ikon titik tiga kanan atas → pilih \"Izinkan pengaturan terbatas\".",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = colors.textMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun AssistantStatusRow(
    label: String,
    value: String,
    active: Boolean
) {
    val colors = MelTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.5.sp,
            color = colors.textSecondary
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (active) MelCyan else colors.textMuted.copy(alpha = 0.5f))
            )
            Text(
                text = value,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = if (active) MelCyan else colors.textMuted
            )
        }
    }
}

@Composable
private fun NotificationsSettingsDetailContent() {
    val colors = MelTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    fun readNotificationsEnabled(): Boolean {
        val systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val postGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return systemEnabled && postGranted
    }

    fun readBatteryUnrestricted(): Boolean {
        val pm = context.getSystemService(PowerManager::class.java)
        return pm?.isIgnoringBatteryOptimizations(context.packageName) == true
    }

    var notificationsActive by remember { mutableStateOf(readNotificationsEnabled()) }
    var batteryUnrestricted by remember { mutableStateOf(readBatteryUnrestricted()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsActive = readNotificationsEnabled()
                batteryUnrestricted = readBatteryUnrestricted()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun openAppNotificationSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
        runCatching { context.startActivity(intent) }
    }

    fun openBatteryOptimizationSettings() {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        val launched = runCatching { context.startActivity(intent) }.isSuccess
        if (!launched) {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "notif_status_card") {
            FluidGlassCard(
                cornerRadius = 26.dp,
                frostedOverlay = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_notifications_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Status Notifikasi Perangkat",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = colors.textPrimary
                    )
                    AssistantStatusRow(
                        label = "Izin Notifikasi Sistem",
                        value = if (notificationsActive) "Aktif" else "Perlu Diaktifkan",
                        active = notificationsActive
                    )
                    AssistantStatusRow(
                        label = "Baterai Tidak Dibatasi",
                        value = if (batteryUnrestricted) "Optimal" else "Dibatasi Sistem",
                        active = batteryUnrestricted
                    )
                    Text(
                        text = "Pastikan kedua status di atas aktif agar pesan MelChat, info pembaruan, status server, dan pengumuman owner selalu masuk tepat waktu ke panel notifikasi.",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = colors.textSecondary
                    )
                    FluidGlassPill(
                        selected = true,
                        onClick = ::openAppNotificationSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_notification_system_button")
                    ) {
                        Text(
                            text = "Buka Pengaturan Notifikasi",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                    FluidGlassPill(
                        selected = !batteryUnrestricted,
                        onClick = ::openBatteryOptimizationSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_battery_button")
                    ) {
                        Text(
                            text = "Kelola Optimasi Baterai",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = if (batteryUnrestricted) colors.textPrimary else MelCyan,
                            modifier = Modifier.padding(vertical = 11.dp)
                        )
                    }
                }
            }
        }

        item(key = "notif_oem_tips_card") {
            FluidGlassCard(
                cornerRadius = 26.dp,
                frostedOverlay = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Panduan per Merek HP",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Beberapa HP mematikan layanan latar belakang secara otomatis sehingga notifikasi terlambat atau tidak muncul:",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 17.5.sp,
                        color = colors.textSecondary
                    )
                    HorizontalDivider(color = colors.borderSubtle)
                    OemTipLine(
                        brand = "Xiaomi / HyperOS",
                        tip = "Aktifkan Autostart, lalu atur Penghemat Baterai ke \"Tidak ada pembatasan\"."
                    )
                    OemTipLine(
                        brand = "Oppo / Realme",
                        tip = "Izinkan aktivitas latar belakang dan aktifkan notifikasi layar kunci & spanduk."
                    )
                    OemTipLine(
                        brand = "Vivo / FuntouchOS",
                        tip = "Aktifkan konsumsi daya latar belakang tinggi di Pengaturan Baterai."
                    )
                    OemTipLine(
                        brand = "Samsung / One UI",
                        tip = "Masukkan Mel AI ke \"Aplikasi yang tidak pernah tidur\" di Perawatan Perangkat."
                    )
                }
            }
        }
    }
}

@Composable
private fun OemTipLine(
    brand: String,
    tip: String
) {
    val colors = MelTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = brand,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            color = colors.textPrimary
        )
        Text(
            text = tip,
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = colors.textSecondary
        )
    }
}

