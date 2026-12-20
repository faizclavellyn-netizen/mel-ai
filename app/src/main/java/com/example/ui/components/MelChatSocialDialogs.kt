package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AgentSkillDoc
import com.example.data.PublicProfileDoc
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelTheme
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily

@Composable
fun MelChatNoteDialog(
    currentNote: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MelTheme.colors
    var text by remember(currentNote) { mutableStateOf(currentNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = colors.glassMenu,
        title = {
            Text(
                text = "Catatan singkat",
                fontFamily = NewsreaderFontFamily,
                fontSize = 21.sp,
                color = colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Bagikan status singkat ke pengguna MelChat lain (maksimal 80 karakter).",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.sp,
                    color = colors.textSecondary
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 80) text = it },
                    placeholder = { Text("Lagi ngoding apa hari ini?") },
                    shape = RoundedCornerShape(14.dp),
                    singleLine = false,
                    maxLines = 3,
                    supportingText = {
                        Text(
                            text = "${text.length}/80",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(text.trim()) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentSolid,
                    contentColor = colors.textInverse
                )
            ) {
                Text("Simpan", fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (currentNote.isNotBlank()) {
                    TextButton(onClick = { onSave("") }) {
                        Text("Hapus", color = colors.danger, fontFamily = PlusJakartaSansFontFamily)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Batal", color = colors.textSecondary, fontFamily = PlusJakartaSansFontFamily)
                }
            }
        }
    )
}

@Composable
fun MelChatShareSkillDialog(
    skills: List<AgentSkillDoc>,
    onPickSkill: (AgentSkillDoc) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MelTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = colors.glassMenu,
        title = {
            Text(
                text = "Bagikan keahlian Agent",
                fontFamily = NewsreaderFontFamily,
                fontSize = 21.sp,
                color = colors.textPrimary
            )
        },
        text = {
            if (skills.isEmpty()) {
                Text(
                    text = "Kamu belum memiliki keahlian di Tools. Buka mode Agent lalu pasang atau buat keahlian terlebih dahulu.",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.sp,
                    color = colors.textSecondary
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(skills, key = { it.slug }) { skill ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.bgHover)
                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                                .clickable { onPickSkill(skill) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.glassSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = MelIcons.SkillDoc,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = skill.title,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "@${skill.slug}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = colors.textMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = colors.textSecondary, fontFamily = PlusJakartaSansFontFamily)
            }
        }
    )
}

@Composable
fun MelChatBlockDialog(
    target: PublicProfileDoc,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MelTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = colors.glassMenu,
        title = {
            Text(
                text = "Blokir ${target.displayName}?",
                fontFamily = NewsreaderFontFamily,
                fontSize = 20.sp,
                color = colors.textPrimary
            )
        },
        text = {
            Text(
                text = "Pengguna ini akan disembunyikan dari daftar MelChat kamu dan kamu tidak dapat mengirim atau menerima pesan baru dengannya.",
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 13.sp,
                color = colors.textSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.danger,
                    contentColor = colors.textInverse
                )
            ) {
                Text("Blokir", fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = colors.textSecondary, fontFamily = PlusJakartaSansFontFamily)
            }
        }
    )
}

@Composable
fun MelChatReportDialog(
    target: PublicProfileDoc,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MelTheme.colors
    val quickReasons = listOf(
        "Spam atau penipuan",
        "Pelecehan atau ujaran kebencian",
        "Konten tidak pantas",
        "Akun palsu / peniruan identitas"
    )
    var selectedReason by remember { mutableStateOf(quickReasons.first()) }
    var customDetail by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = colors.glassMenu,
        title = {
            Text(
                text = "Laporkan @${target.username.ifBlank { "pengguna" }}",
                fontFamily = NewsreaderFontFamily,
                fontSize = 20.sp,
                color = colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pilih alasan laporan untuk membantu menjaga MelChat tetap aman.",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.5.sp,
                    color = colors.textSecondary
                )
                quickReasons.forEach { reason ->
                    val active = selectedReason == reason
                    Surface(
                        onClick = { selectedReason = reason },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) colors.accentSolid.copy(alpha = 0.1f) else colors.bgHover,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (active) colors.textPrimary.copy(alpha = 0.5f) else colors.borderSubtle,
                                RoundedCornerShape(12.dp)
                            )
                    ) {
                        Text(
                            text = reason,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                OutlinedTextField(
                    value = customDetail,
                    onValueChange = { if (it.length <= 180) customDetail = it },
                    placeholder = { Text("Catatan tambahan (opsional)") },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val combined = if (customDetail.isBlank()) selectedReason
                    else "$selectedReason — ${customDetail.trim()}"
                    onSubmit(combined.take(300))
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.danger,
                    contentColor = colors.textInverse
                )
            ) {
                Text("Kirim laporan", fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = colors.textSecondary, fontFamily = PlusJakartaSansFontFamily)
            }
        }
    )
}
