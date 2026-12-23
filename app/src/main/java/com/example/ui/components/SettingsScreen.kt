package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppReleaseDoc
import com.example.data.BlobMood
import com.example.data.BroadcastCategory
import com.example.ui.theme.AgentCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily

/**
 * Full-screen Pengaturan page keeping the sidebar uncluttered.
 * Houses two core sections: Pembaruan MelAI and Asisten MelAI.
 */
@Composable
fun SettingsScreen(
    installedVersionCode: Long,
    installedVersionName: String,
    latestRelease: AppReleaseDoc?,
    hasUpdateAvailable: Boolean,
    isDevAccount: Boolean,
    isDefaultAssistant: Boolean,
    hasMicPermission: Boolean,
    onOpenUpdateDialog: () -> Unit,
    onSetDefaultAssistant: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onTestAssistantOverlay: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onDismiss() }

    val colors = MelTheme.colors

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
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = MelIcons.ArrowBack,
                            contentDescription = "Kembali dari Pengaturan",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = "Pengaturan",
                        fontFamily = NewsreaderFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary
                    )
                }

                FluidGlassPill(shadowElevation = 2.dp) {
                    Text(
                        text = "v$installedVersionName",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }

            HorizontalDivider(color = colors.borderSubtle)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Section 1: Pembaruan MelAI
                    item(key = "section_update") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SettingsSectionHeader(
                                eyebrow = "SISTEM & VERSI",
                                title = "Pembaruan MelAI"
                            )
                            FluidGlassCard(
                                cornerRadius = 26.dp,
                                shadowElevation = 6.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_update_card")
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
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    (if (hasUpdateAvailable) MelCyan else MelViolet)
                                                        .copy(alpha = if (colors.isDark) 0.18f else 0.13f)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = MelIcons.Sparkle,
                                                contentDescription = null,
                                                tint = if (hasUpdateAvailable) MelCyan else MelViolet,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = if (hasUpdateAvailable) {
                                                        "Update v${latestRelease?.versionName.orEmpty()} Tersedia"
                                                    } else {
                                                        "Mel AI Sudah Terbaru"
                                                    },
                                                    fontFamily = PlusJakartaSansFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 15.sp,
                                                    color = colors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (hasUpdateAvailable) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(MelCyan)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "Terpasang: v$installedVersionName (Build $installedVersionCode)",
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 12.5.sp,
                                                color = colors.textSecondary
                                            )
                                        }
                                    }

                                    if (hasUpdateAvailable && !latestRelease?.changelog.isNullOrBlank()) {
                                        Text(
                                            text = latestRelease?.changelog.orEmpty(),
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.5.sp,
                                            lineHeight = 18.sp,
                                            color = colors.textSecondary,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else if (!hasUpdateAvailable) {
                                        Text(
                                            text = "Pembaruan APK resmi akan muncul otomatis di sini beserta notifikasi panel Android saat versi baru diterbitkan.",
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.5.sp,
                                            lineHeight = 18.sp,
                                            color = colors.textSecondary
                                        )
                                    }

                                    if (hasUpdateAvailable) {
                                        RotatingConicBorderPill(
                                            gradientColors = broadcastCategoryConicColors(BroadcastCategory.UPDATE),
                                            selected = true,
                                            onClick = onOpenUpdateDialog,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("settings_open_update_button")
                                        ) {
                                            Text(
                                                text = "Unduh & Pasang Pembaruan",
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = colors.textPrimary,
                                                modifier = Modifier.padding(vertical = 12.dp)
                                            )
                                        }
                                    } else {
                                        FluidGlassPill(
                                            selected = isDevAccount,
                                            onClick = onOpenUpdateDialog,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("settings_open_update_button")
                                        ) {
                                            Text(
                                                text = if (isDevAccount) "Kelola / Rilis Pembaruan APK (DEV)" else "Periksa Pembaruan",
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.5.sp,
                                                color = colors.textPrimary,
                                                modifier = Modifier.padding(vertical = 12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Section 2: Asisten MelAI
                    item(key = "section_assistant") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SettingsSectionHeader(
                                eyebrow = "ASISTEN SISTEM ANDROID",
                                title = "Asisten MelAI"
                            )
                            FluidGlassCard(
                                cornerRadius = 26.dp,
                                shadowElevation = 6.dp,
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

                                    // Status Rows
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

                                    // Primary Buttons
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

                                    // Short practical setup tips
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Contoh perintah suara / ketik:",
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "• \"Buka Mobile Legends\" atau \"Buka YouTube\"\n• \"Pasang alarm jam 06:00\" / \"Timer 5 menit\"\n• \"Cari tutorial Kotlin di YouTube\"\n• \"Kirim WA halo saya lagi di jalan\"",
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
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(
    eyebrow: String,
    title: String
) {
    val colors = MelTheme.colors
    Column(
        modifier = Modifier.padding(start = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = eyebrow,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = colors.textMuted
        )
        Text(
            text = title,
            fontFamily = NewsreaderFontFamily,
            fontSize = 22.sp,
            fontWeight = FontWeight.Medium,
            color = colors.textPrimary
        )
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
