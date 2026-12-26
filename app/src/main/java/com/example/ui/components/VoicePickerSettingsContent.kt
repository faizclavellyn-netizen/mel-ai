package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.MelTtsState
import com.example.core.MelVoiceGender
import com.example.core.MelVoiceOption
import com.example.core.MelVoicePrefs
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.PlusJakartaSansFontFamily

@Composable
fun VoicePickerSettingsContent(
    selectedVoiceId: String,
    ttsState: MelTtsState,
    onSelectVoice: (MelVoiceOption) -> Unit,
    onPreviewVoice: (MelVoiceOption) -> Unit
) {
    val colors = MelTheme.colors
    val selectedVoice = MelVoicePrefs.findById(selectedVoiceId)
    val femaleVoices = MelVoicePrefs.AVAILABLE_VOICES.filter { it.gender == MelVoiceGender.FEMALE }
    val maleVoices = MelVoicePrefs.AVAILABLE_VOICES.filter { it.gender == MelVoiceGender.MALE }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "voice_active_summary") {
            FluidGlassCard(
                cornerRadius = 24.dp,
                frostedOverlay = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = if (selectedVoice.gender == MelVoiceGender.FEMALE) {
                                        listOf(MelPink, MelViolet)
                                    } else {
                                        listOf(MelCyan, MelViolet)
                                    }
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Suara aktif",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Suara aktif: ${selectedVoice.displayName} (${selectedVoice.gender.label})",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${selectedVoice.characterDesc} · Gemini 3.1 Flash TTS",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }

        item(key = "voice_header_female") {
            VoiceSectionHeader(title = "Suara Wanita (${femaleVoices.size})")
        }

        items(femaleVoices, key = { it.id }) { voice ->
            VoiceOptionCard(
                voice = voice,
                isSelected = voice.id == selectedVoice.id,
                ttsState = ttsState,
                onSelect = { onSelectVoice(voice) },
                onPreview = { onPreviewVoice(voice) }
            )
        }

        item(key = "voice_header_male") {
            VoiceSectionHeader(title = "Suara Pria (${maleVoices.size})")
        }

        items(maleVoices, key = { it.id }) { voice ->
            VoiceOptionCard(
                voice = voice,
                isSelected = voice.id == selectedVoice.id,
                ttsState = ttsState,
                onSelect = { onSelectVoice(voice) },
                onPreview = { onPreviewVoice(voice) }
            )
        }

        item(key = "voice_footnote") {
            Text(
                text = "Ketuk kartu untuk memilih suara default pembacaan jawaban. Ketuk tombol Coba untuk mendengarkan contoh suara langsung dari Gemini 3.1 Flash TTS.",
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 11.5.sp,
                lineHeight = 16.5.sp,
                color = colors.textMuted,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun VoiceSectionHeader(title: String) {
    val colors = MelTheme.colors
    Text(
        text = title,
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.5.sp,
        color = colors.textMuted,
        modifier = Modifier.padding(start = 6.dp, top = 6.dp)
    )
}

@Composable
private fun VoiceOptionCard(
    voice: MelVoiceOption,
    isSelected: Boolean,
    ttsState: MelTtsState,
    onSelect: () -> Unit,
    onPreview: () -> Unit
) {
    val colors = MelTheme.colors
    val previewKey = "preview_${voice.id}"
    val isLoadingPreview = ttsState is MelTtsState.Synthesizing && ttsState.targetKey == previewKey
    val isPlayingPreview = ttsState is MelTtsState.Playing && ttsState.targetKey == previewKey
    val accent = if (voice.gender == MelVoiceGender.FEMALE) MelPink else MelCyan
    val avatarGradient = if (voice.gender == MelVoiceGender.FEMALE) {
        listOf(MelPink.copy(alpha = 0.92f), MelViolet.copy(alpha = 0.88f))
    } else {
        listOf(MelCyan.copy(alpha = 0.92f), MelViolet.copy(alpha = 0.88f))
    }

    FluidGlassCard(
        cornerRadius = 22.dp,
        frostedOverlay = true,
        onClick = onSelect,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isSelected) {
                    Modifier.border(
                        width = 1.4.dp,
                        brush = Brush.linearGradient(avatarGradient),
                        shape = RoundedCornerShape(22.dp)
                    )
                } else {
                    Modifier
                }
            )
            .testTag("voice_option_${voice.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(avatarGradient)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = voice.displayName.first().uppercase(),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Color.White
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = voice.displayName,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = colors.textPrimary
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accent.copy(alpha = if (colors.isDark) 0.18f else 0.12f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = voice.gender.label,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            color = accent
                        )
                    }
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Terpilih",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${voice.characterDesc} · ${voice.geminiVoiceName}",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }

            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        when {
                            isPlayingPreview -> accent.copy(alpha = 0.22f)
                            colors.isDark -> Color.White.copy(alpha = 0.08f)
                            else -> Color.Black.copy(alpha = 0.05f)
                        }
                    )
                    .clickable(onClick = onPreview)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("voice_preview_${voice.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                when {
                    isLoadingPreview -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = accent
                        )
                        Text(
                            text = "Muat…",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = colors.textPrimary
                        )
                    }
                    isPlayingPreview -> {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Hentikan contoh suara",
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Stop",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = accent
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Coba suara ${voice.displayName}",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Coba",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }
    }
}
