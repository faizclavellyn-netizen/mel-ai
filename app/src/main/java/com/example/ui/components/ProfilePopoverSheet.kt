package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MAX_MEL_CREDITS
import com.example.data.MelModelMode
import com.example.data.daysInMonth
import com.example.data.formatBirthDate
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSheet(
    displayName: String,
    username: String,
    bio: String,
    birthDay: Int,
    birthMonth: Int,
    birthYear: Int,
    email: String,
    credits: Long,
    currentModel: MelModelMode,
    avatarBitmap: Bitmap?,
    bannerBitmap: Bitmap?,
    onPickAvatar: () -> Unit,
    onPickBanner: () -> Unit,
    onRemoveBanner: () -> Unit,
    onSaveProfile: (displayName: String, username: String, bio: String, birthDay: Int, birthMonth: Int, birthYear: Int) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MelTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val formattedCredits = remember(credits) {
        NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).format(credits)
    }
    val fillFraction = (credits.toFloat() / MAX_MEL_CREDITS.toFloat()).coerceIn(0f, 1f)

    var isEditing by remember { mutableStateOf(false) }
    var nameDraft by remember(displayName, isEditing) { mutableStateOf(displayName) }
    var usernameDraft by remember(username, isEditing) { mutableStateOf(username) }
    var bioDraft by remember(bio, isEditing) { mutableStateOf(bio) }
    var birthDayDraft by remember(birthDay, isEditing) { mutableIntStateOf(if (birthDay in 1..31) birthDay else 15) }
    var birthMonthDraft by remember(birthMonth, isEditing) { mutableIntStateOf(if (birthMonth in 1..12) birthMonth else 6) }
    var birthYearDraft by remember(birthYear, isEditing) { mutableIntStateOf(if (birthYear in 1900..2026) birthYear else 2002) }

    val sheetBg = colors.glassMenu
    val shownName = displayName.ifBlank { "Pengguna Mel" }
    val shownHandle = username.trim().removePrefix("@").ifBlank { "meluser" }
    val shownBio = bio.trim()
    val shownBirthDate = remember(birthDay, birthMonth, birthYear) {
        formatBirthDate(birthDay, birthMonth, birthYear)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = sheetBg,
        scrimColor = Color.Black.copy(alpha = 0.48f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
        ) {
            // Top Banner with seamless vertical gradient fade into the sheet background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clickable(onClick = onPickBanner)
                    .testTag("profile_banner_box")
            ) {
                if (bannerBitmap != null) {
                    Image(
                        bitmap = bannerBitmap.asImageBitmap(),
                        contentDescription = "Banner profil",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = if (colors.isDark) {
                                        listOf(
                                            MelCyan.copy(alpha = 0.34f),
                                            MelViolet.copy(alpha = 0.30f),
                                            MelPink.copy(alpha = 0.28f)
                                        )
                                    } else {
                                        listOf(
                                            MelCyan.copy(alpha = 0.48f),
                                            MelViolet.copy(alpha = 0.42f),
                                            MelPink.copy(alpha = 0.44f)
                                        )
                                    }
                                )
                            )
                    )
                }

                // Multi-stop smooth fade into sheetBg (zero sharp edge!)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.00f to Color.Transparent,
                                0.34f to Color.Transparent,
                                0.56f to sheetBg.copy(alpha = 0.26f),
                                0.72f to sheetBg.copy(alpha = 0.62f),
                                0.87f to sheetBg.copy(alpha = 0.90f),
                                1.00f to sheetBg
                            )
                        )
                )

                // Subtle top scrim for icon readability
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.32f))
                            .testTag("profile_close_button")
                    ) {
                        Icon(
                            imageVector = MelIcons.Close,
                            contentDescription = "Tutup profil",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (bannerBitmap != null) {
                            IconButton(
                                onClick = onRemoveBanner,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.32f))
                                    .testTag("profile_remove_banner_button")
                            ) {
                                Icon(
                                    imageVector = MelIcons.Trash,
                                    contentDescription = "Hapus banner",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = onPickBanner,
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.34f),
                            modifier = Modifier.testTag("profile_change_banner_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = MelIcons.Gallery,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Banner",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Main Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Side-by-side Profile Header: Left = Name, @username, Bio | Right = Avatar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = shownName,
                            style = TextStyle(
                                fontFamily = NewsreaderFontFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "@$shownHandle",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.5.sp,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (shownBio.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = shownBio,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = colors.textSecondary,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Tambahkan bio singkat di Edit profil.",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 12.5.sp,
                                color = colors.textMuted
                            )
                        }
                        if (shownBirthDate.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.bgHover,
                                border = BorderStroke(1.dp, colors.borderSubtle),
                                modifier = Modifier.testTag("profile_birthdate_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = MelIcons.Calendar,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = shownBirthDate,
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 11.5.sp,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Avatar on the RIGHT
                    Box(
                        modifier = Modifier
                            .size(82.dp)
                            .clickable(onClick = onPickAvatar)
                            .testTag("profile_avatar_picker"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.sweepGradient(listOf(MelCyan, MelViolet, MelPink, MelCyan))
                                )
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(Color(0xFF1A1F2E)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (avatarBitmap != null) {
                                    Image(
                                        bitmap = avatarBitmap.asImageBitmap(),
                                        contentDescription = "Foto profil",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = initialsOf(shownName),
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 24.sp,
                                        fontFamily = PlusJakartaSansFontFamily
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(colors.accentSolid)
                                .border(2.dp, sheetBg, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = MelIcons.Camera,
                                contentDescription = "Ganti foto profil",
                                tint = colors.textInverse,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                // Edit Profile toggle & Email caption
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { isEditing = !isEditing },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_edit_toggle_button")
                    ) {
                        Icon(
                            imageVector = MelIcons.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isEditing) "Tutup editor" else "Edit profil",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    OutlinedButton(
                        onClick = onPickAvatar,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("profile_photo_button")
                    ) {
                        Icon(
                            imageVector = MelIcons.Camera,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Foto",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Inline Customization Form
                AnimatedVisibility(
                    visible = isEditing,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.bgHover,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = nameDraft,
                                onValueChange = { nameDraft = it.take(120) },
                                label = { Text("Nama tampilan") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_name_input")
                            )
                            OutlinedTextField(
                                value = usernameDraft,
                                onValueChange = {
                                    usernameDraft = it.lowercase()
                                        .removePrefix("@")
                                        .replace(Regex("[^a-z0-9._]"), "")
                                        .take(32)
                                },
                                label = { Text("Username") },
                                prefix = { Text("@") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_username_input")
                            )
                            OutlinedTextField(
                                value = bioDraft,
                                onValueChange = { bioDraft = it.take(200) },
                                label = { Text("Bio singkat") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                supportingText = { Text("${bioDraft.length}/200") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_bio_input")
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Tanggal lahir",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textSecondary
                                )
                                BirthDatePickerRow(
                                    day = birthDayDraft,
                                    month = birthMonthDraft,
                                    year = birthYearDraft,
                                    onDateChange = { d, m, y ->
                                        birthDayDraft = d
                                        birthMonthDraft = m
                                        birthYearDraft = y
                                    }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { isEditing = false }) {
                                    Text("Batal")
                                }
                                Spacer(Modifier.width(6.dp))
                                Button(
                                    onClick = {
                                        val maxD = daysInMonth(birthMonthDraft, birthYearDraft)
                                        onSaveProfile(
                                            nameDraft,
                                            usernameDraft,
                                            bioDraft,
                                            birthDayDraft.coerceIn(1, maxD),
                                            birthMonthDraft.coerceIn(1, 12),
                                            birthYearDraft.coerceIn(1900, 2026)
                                        )
                                        isEditing = false
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentSolid,
                                        contentColor = colors.textInverse
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("profile_save_button")
                                ) {
                                    Text(
                                        text = "Simpan perubahan",
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // Credit Box (NO Reset button and NO 24-hour reset notice!)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.bgHover,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MelCoinIcon(size = 24.dp)
                                Text(
                                    text = "Kredit Mel Coin",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.5.sp,
                                    color = colors.textSecondary
                                )
                            }
                            Text(
                                text = formattedCredits,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = colors.textPrimary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(colors.borderSubtle)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fillFraction)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(MelCyan, MelViolet, MelPink)))
                            )
                        }

                        Text(
                            text = "-${currentModel.creditCost} / chat ${currentModel.shortName}",
                            fontSize = 12.sp,
                            color = colors.textMuted,
                            fontFamily = PlusJakartaSansFontFamily
                        )
                    }
                }

                // Account Info
                if (email.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Akun Google",
                            fontSize = 12.5.sp,
                            color = colors.textSecondary,
                            fontFamily = PlusJakartaSansFontFamily
                        )
                        Text(
                            text = email,
                            fontSize = 12.sp,
                            color = colors.textMuted,
                            fontFamily = PlusJakartaSansFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(color = colors.borderSubtle)

                Surface(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("logout_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Keluar",
                            tint = colors.danger,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Keluar",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = colors.danger
                        )
                    }
                }
            }
        }
    }
}

fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "M"
    }
}
