package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.AppReleaseDoc
import com.example.core.AppUpdateDownloadState
import com.example.data.BroadcastCategory
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.PlusJakartaSansFontFamily
import java.util.Locale

@Composable
fun AppUpdateDialog(
    installedVersionCode: Long,
    installedVersionName: String,
    latestRelease: AppReleaseDoc?,
    downloadState: AppUpdateDownloadState,
    canInstallPackages: Boolean,
    isDevAccount: Boolean,
    isPublishingRelease: Boolean,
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
    onDismiss: () -> Unit
) {
    val colors = MelTheme.colors
    val hasUpdate = latestRelease != null && latestRelease.versionCode > installedVersionCode
    var showDevEditor by remember { mutableStateOf(isDevAccount && latestRelease == null) }

    var showCustomUrl by remember { mutableStateOf(false) }

    val suggestedBuild = maxOf(installedVersionCode, latestRelease?.versionCode ?: 0L) + 1L
    var draftVersionCode by remember(latestRelease, installedVersionCode) {
        mutableStateOf(suggestedBuild.toString())
    }
    var draftVersionName by remember(latestRelease, installedVersionCode) {
        mutableStateOf("1.0.$suggestedBuild")
    }
    var draftUrl by remember(latestRelease) {
        mutableStateOf(
            latestRelease?.downloadUrl?.trim()?.takeIf { it.startsWith("https://") }
                ?: com.example.core.AppUpdateManager.DEFAULT_RELEASE_APK_URL
        )
    }
    var draftChangelog by remember(latestRelease) {
        mutableStateOf(latestRelease?.changelog.orEmpty())
    }
    var draftMandatory by remember(latestRelease) {
        mutableStateOf(latestRelease?.mandatory ?: false)
    }

    val isDownloading = downloadState is AppUpdateDownloadState.Downloading
    val dismissAllowed = !isDownloading && !(latestRelease?.mandatory == true && hasUpdate)

    Dialog(onDismissRequest = { if (dismissAllowed) onDismiss() }) {
        FluidGlassCard(
            cornerRadius = 26.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_update_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (colors.isDark) Color(0xFF14161D).copy(alpha = 0.86f)
                        else Color.White.copy(alpha = 0.86f)
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasUpdate) "Pembaruan Tersedia" else "Versi Mel AI",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (hasUpdate && latestRelease != null) {
                                "v$installedVersionName → v${latestRelease.versionName}"
                            } else {
                                "Terpasang: v$installedVersionName (build $installedVersionCode)"
                            },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp,
                            color = colors.textSecondary
                        )
                    }
                    if (dismissAllowed) {
                        FluidGlassCircleButton(
                            onClick = onDismiss,
                            visualSize = 36.dp,
                            modifier = Modifier.testTag("app_update_close_button")
                        ) {
                            Icon(
                                imageVector = MelIcons.Close,
                                contentDescription = "Tutup dialog pembaruan",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (hasUpdate && latestRelease != null) {
                    FluidGlassCard(
                        cornerRadius = 18.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Yang baru di v${latestRelease.versionName}",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = colors.textPrimary
                            )
                            Text(
                                text = latestRelease.changelog.ifBlank {
                                    "Perbaikan performa, stabilitas, dan penyegaran tampilan Mel AI."
                                },
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = colors.textSecondary
                            )
                        }
                    }

                    // Download progress or status indicator
                    when (downloadState) {
                        is AppUpdateDownloadState.Downloading -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LinearProgressIndicator(
                                    progress = { (downloadState.progressPercent / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = MelCyan,
                                    trackColor = colors.bgActive
                                )
                                val sizeInfo = if (downloadState.totalMb > 0f) {
                                    String.format(
                                        Locale.US,
                                        "Mengunduh %d%% (%.1f / %.1f MB)",
                                        downloadState.progressPercent,
                                        downloadState.downloadedMb,
                                        downloadState.totalMb
                                    )
                                } else {
                                    String.format(
                                        Locale.US,
                                        "Mengunduh %.1f MB…",
                                        downloadState.downloadedMb
                                    )
                                }
                                Text(
                                    text = sizeInfo,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        is AppUpdateDownloadState.Error -> {
                            Text(
                                text = downloadState.message,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = colors.danger
                            )
                        }

                        is AppUpdateDownloadState.ReadyToInstall -> {
                            Text(
                                text = "APK siap dipasang! Ketuk Pasang Sekarang untuk memperbarui tanpa menghapus data.",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = MelCyan
                            )
                        }

                        AppUpdateDownloadState.Idle -> Unit
                    }

                    if (!canInstallPackages) {
                        Text(
                            text = "Saat pertama kali update, aktifkan izin \"Izinkan instalasi dari sumber ini\" agar Mel AI bisa memasang APK otomatis.",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            color = colors.textMuted
                        )
                    }

                    // Primary Update Action
                    when {
                        downloadState is AppUpdateDownloadState.Downloading -> {
                            FluidGlassPill(
                                selected = true,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp),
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
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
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
                                    .testTag("app_update_permission_button")
                            ) {
                                Text(
                                    text = "Izinkan Instalasi",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(vertical = 12.dp)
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
                                    .testTag("app_update_install_button")
                            ) {
                                Text(
                                    text = "Pasang Sekarang",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            }
                        }

                        else -> {
                            RotatingConicBorderPill(
                                gradientColors = broadcastCategoryConicColors(BroadcastCategory.UPDATE),
                                selected = true,
                                onClick = {
                                    if (!canInstallPackages) onRequestInstallPermission()
                                    else onStartDownload(latestRelease)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("app_update_download_button")
                            ) {
                                Text(
                                    text = if (!canInstallPackages) "Izinkan & Unduh Update" else "Perbarui Sekarang",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            }
                        }
                    }
                } else {
                    FluidGlassCard(
                        cornerRadius = 18.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = MelIcons.ShieldCheck,
                                contentDescription = null,
                                tint = MelCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Aplikasi Mel AI kamu sudah menggunakan versi terbaru.",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                // DEV-only Release Publisher Section
                if (isDevAccount) {
                    Spacer(Modifier.height(2.dp))
                    FluidGlassPill(
                        selected = showDevEditor,
                        onClick = { showDevEditor = !showDevEditor },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dev_release_toggle_button")
                    ) {
                        Text(
                            text = if (showDevEditor) "Tutup Panel Rilis DEV" else "Kelola Rilis APK (DEV)",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = MelViolet,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }

                    AnimatedVisibility(visible = showDevEditor) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = draftVersionCode,
                                    onValueChange = { draftVersionCode = it.filter(Char::isDigit) },
                                    label = { Text("Build #", fontSize = 11.5.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(0.42f)
                                )
                                OutlinedTextField(
                                    value = draftVersionName,
                                    onValueChange = { draftVersionName = it.take(32) },
                                    label = { Text("Versi", fontSize = 11.5.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(0.58f)
                                )
                            }
                            OutlinedTextField(
                                value = draftChangelog,
                                onValueChange = { draftChangelog = it.take(1000) },
                                label = { Text("Deskripsi / Catatan Pembaruan", fontSize = 11.5.sp) },
                                minLines = 3,
                                maxLines = 6,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Link APK GitHub terhubung otomatis di latar belakang.",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                color = MelCyan,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            FluidGlassPill(
                                onClick = { showCustomUrl = !showCustomUrl },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dev_release_toggle_url")
                            ) {
                                Text(
                                    text = if (showCustomUrl) "Tutup Pengaturan Link" else "Ubah Link APK (Opsional)",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.5.sp,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(vertical = 7.dp)
                                )
                            }
                            AnimatedVisibility(visible = showCustomUrl) {
                                OutlinedTextField(
                                    value = draftUrl,
                                    onValueChange = { draftUrl = it.take(500) },
                                    label = { Text("Link Direct APK (https://...)", fontSize = 11.5.sp) },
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
                                    fontSize = 12.5.sp,
                                    color = colors.textSecondary
                                )
                            }
                            val resolvedUrl = draftUrl.trim().ifBlank {
                                com.example.core.AppUpdateManager.DEFAULT_RELEASE_APK_URL
                            }
                            val canPublish = draftVersionCode.toLongOrNull() != null &&
                                draftVersionName.isNotBlank() &&
                                resolvedUrl.startsWith("https://") &&
                                !isPublishingRelease
                            FluidGlassPill(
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
                                    .testTag("dev_release_publish_button")
                            ) {
                                Text(
                                    text = if (isPublishingRelease) "Meluncurkan…" else "Luncurkan Pembaruan",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (canPublish) colors.textPrimary else colors.textMuted,
                                    modifier = Modifier.padding(vertical = 11.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
