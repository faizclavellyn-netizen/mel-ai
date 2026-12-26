package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.AgentOrange
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.PlusJakartaSansFontFamily

private const val WHATS_NEW_PREFS = "mel_whats_new_prefs"
private const val KEY_LAST_SEEN_VERSION = "last_seen_version_code"

object WhatsNewPrefs {
    fun shouldShow(context: Context): Boolean {
        val prefs = context.getSharedPreferences(WHATS_NEW_PREFS, Context.MODE_PRIVATE)
        val seen = prefs.getInt(KEY_LAST_SEEN_VERSION, -1)
        return seen < BuildConfig.VERSION_CODE
    }

    fun markSeen(context: Context) {
        val prefs = context.getSharedPreferences(WHATS_NEW_PREFS, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_LAST_SEEN_VERSION, BuildConfig.VERSION_CODE).apply()
    }
}

private data class WhatsNewHighlight(
    val icon: ImageVector,
    val accent: Color,
    val title: String,
    val description: String
)

private val FASE_3_HIGHLIGHTS = listOf(
    WhatsNewHighlight(
        icon = Icons.Rounded.AutoAwesome,
        accent = MelCyan,
        title = "Logo Baru, Splash Droplet Merge & Blob Slime",
        description = "Ikon rounded baru, animasi pembuka tetesan cairan yang menyatu, dan karakter Mel yang kenyal lengkap dengan kedipan playful."
    ),
    WhatsNewHighlight(
        icon = Icons.Rounded.Share,
        accent = MelPink,
        title = "Kartu Bagikan Karya AI",
        description = "Ubah jawaban atau kode keren jadi kartu gambar Liquid Glass yang siap langsung dibagikan ke WhatsApp, IG Story, atau TikTok."
    ),
    WhatsNewHighlight(
        icon = Icons.Rounded.NotificationsActive,
        accent = MelViolet,
        title = "MelChat Lebih Aman & Arsip Pengumuman",
        description = "Bisukan notifikasi per-chat, filter riwayat pengumuman Owner (Update/Server/Info), dan notifikasi balasan yang makin rapi."
    ),
    WhatsNewHighlight(
        icon = Icons.Rounded.Speed,
        accent = AgentOrange,
        title = "Performa Halus 60–120Hz & Hemat Baterai",
        description = "Animasi blob otomatis berhenti saat aplikasi di latar belakang, memori grafis lebih efisien, dan aturan R8 makin aman."
    )
)

@Composable
fun WhatsNewDialog(
    onOpenAnnouncements: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MelTheme.colors

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 430.dp)
                    .fluidGlass(
                        shape = RoundedCornerShape(30.dp),
                        selected = true,
                        accentTint = MelCyan,
                        frostedOverlay = true,
                        cornerRadiusDp = 30.dp
                    )
                    .testTag("whats_new_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFFF6F8FC))
                            .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.mel_logo_brand),
                            contentDescription = "Logo Mel AI",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "FASE 3 · v${BuildConfig.VERSION_NAME}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (colors.isDark) MelCyan else Color(0xFF0284C7),
                        letterSpacing = 0.8.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Apa yang Baru di Mel AI",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Melangkah makin dekat menuju rilis besar 8 Agustus 2028.",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 12.5.sp,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(18.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FASE_3_HIGHLIGHTS.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (colors.isDark) Color.White.copy(alpha = 0.05f)
                                        else Color.Black.copy(alpha = 0.035f)
                                    )
                                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(11.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(item.accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = item.accent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = item.description,
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 11.8.sp,
                                        lineHeight = 16.5.sp,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onOpenAnnouncements,
                            modifier = Modifier.weight(1f).testTag("whats_new_owner_button")
                        ) {
                            Text(
                                text = "Arsip Owner",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textSecondary
                            )
                        }
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentSolid,
                                contentColor = colors.textInverse
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("whats_new_continue_button")
                        ) {
                            Text(
                                text = "Sip, Lanjut!",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
