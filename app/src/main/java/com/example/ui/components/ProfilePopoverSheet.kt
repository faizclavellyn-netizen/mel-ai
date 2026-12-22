package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.BannerMedia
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
import java.io.File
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
    isDevAccount: Boolean,
    currentModel: MelModelMode,
    avatarBitmap: Bitmap?,
    bannerMedia: BannerMedia?,
    followersCount: Int = 0,
    followingCount: Int = 0,
    followersText: String? = null,
    followingText: String? = null,
    onPickAvatar: () -> Unit,
    onPickBanner: () -> Unit,
    onRemoveBanner: () -> Unit,
    onSaveProfile: (displayName: String, username: String, bio: String, birthDay: Int, birthMonth: Int, birthYear: Int) -> Unit,
    onOpenAbout: (() -> Unit)? = null,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MelTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val formattedCredits = remember(credits) {
        NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).format(credits)
    }
    val fillFraction = if (isDevAccount) 1f else (credits.toFloat() / MAX_MEL_CREDITS.toFloat()).coerceIn(0f, 1f)

    var isEditing by remember { mutableStateOf(false) }
    var nameDraft by remember(displayName, isEditing) { mutableStateOf(displayName) }
    var usernameDraft by remember(username, isEditing) { mutableStateOf(username) }
    var bioDraft by remember(bio, isEditing) { mutableStateOf(bio) }
    var birthDayDraft by remember(birthDay, isEditing) { mutableIntStateOf(if (birthDay in 1..31) birthDay else 15) }
    var birthMonthDraft by remember(birthMonth, isEditing) { mutableIntStateOf(if (birthMonth in 1..12) birthMonth else 6) }
    var birthYearDraft by remember(birthYear, isEditing) { mutableIntStateOf(if (birthYear in 1900..2026) birthYear else 2002) }

    // IMPORTANT: Fully opaque sheet background guarantees ZERO horizontal seam where the banner fades out.
    val solidSheetBg = if (colors.isDark) Color(0xFF101116) else Color(0xFFFFFFFF)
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
        containerColor = solidSheetBg,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.50f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(solidSheetBg)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
        ) {
            // Top Banner (Image or Muted Looping Video) extending beneath the content header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(236.dp)
                    .then(if (isEditing) Modifier.clickable(onClick = onPickBanner) else Modifier)
                    .testTag("profile_banner_box")
            ) {
                when (bannerMedia) {
                    is BannerMedia.Video -> {
                        LoopingVideoBanner(
                            file = bannerMedia.file,
                            version = bannerMedia.version,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    is BannerMedia.Image -> {
                        Image(
                            bitmap = bannerMedia.bitmap.asImageBitmap(),
                            contentDescription = "Banner profil",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    null -> {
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
                                                MelCyan.copy(alpha = 0.45f),
                                                MelViolet.copy(alpha = 0.40f),
                                                MelPink.copy(alpha = 0.42f)
                                            )
                                        }
                                    )
                                )
                        )
                    }
                }

                // Ultra-smooth 9-stop eased vertical fade into 100% opaque solidSheetBg (zero sharp line!)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.00f to Color.Transparent,
                                0.24f to Color.Transparent,
                                0.38f to solidSheetBg.copy(alpha = 0.08f),
                                0.52f to solidSheetBg.copy(alpha = 0.24f),
                                0.65f to solidSheetBg.copy(alpha = 0.48f),
                                0.76f to solidSheetBg.copy(alpha = 0.72f),
                                0.85f to solidSheetBg.copy(alpha = 0.90f),
                                0.92f to solidSheetBg.copy(alpha = 0.98f),
                                1.00f to solidSheetBg
                            )
                        )
                )

                // Banner Top Action Buttons: Close X + Edit Icon together in top-left; banner controls ONLY in edit mode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FluidGlassCircleButton(
                            onClick = onDismiss,
                            visualSize = 38.dp,
                            overDarkMedia = true,
                            modifier = Modifier.testTag("profile_close_button")
                        ) {
                            Icon(
                                imageVector = MelIcons.Close,
                                contentDescription = "Tutup profil",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        FluidGlassCircleButton(
                            onClick = { isEditing = !isEditing },
                            visualSize = 38.dp,
                            overDarkMedia = true,
                            selected = isEditing,
                            accentTint = if (isEditing) MelCyan else null,
                            modifier = Modifier.testTag("profile_edit_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isEditing) MelIcons.Check else MelIcons.Edit,
                                contentDescription = if (isEditing) "Tutup editor profil" else "Edit profil",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    if (isEditing) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (bannerMedia != null) {
                                FluidGlassCircleButton(
                                    onClick = onRemoveBanner,
                                    visualSize = 38.dp,
                                    overDarkMedia = true,
                                    modifier = Modifier.testTag("profile_remove_banner_button")
                                ) {
                                    Icon(
                                        imageVector = MelIcons.Trash,
                                        contentDescription = "Hapus banner",
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            FluidGlassPill(
                                onClick = onPickBanner,
                                overDarkMedia = true,
                                compactVisual = true,
                                modifier = Modifier.testTag("profile_change_banner_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = MelIcons.Gallery,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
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
            }

            // Main Body overlapping smoothly onto the lower faded portion of the banner
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 148.dp, start = 22.dp, end = 22.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Side-by-side Profile Header: Left = Name, @username, Bio, Birthdate | Right = Avatar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isDevAccount) {
                                DevBadgePill()
                            }
                        }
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
                            FluidGlassPill(
                                shadowElevation = 2.dp,
                                modifier = Modifier.testTag("profile_birthdate_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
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

                    // Avatar on the RIGHT with Dev prismatic conic ring or standard white conic ring
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .then(if (isEditing) Modifier.clickable(onClick = onPickAvatar) else Modifier)
                            .testTag("profile_avatar_picker"),
                        contentAlignment = Alignment.Center
                    ) {
                        ProfileAvatarRing(
                            displayName = shownName,
                            avatarBitmap = avatarBitmap,
                            isDev = isDevAccount,
                            size = 84.dp,
                            ringWidth = 3.dp,
                            fontSize = 24.sp,
                            contentDescription = "Foto profil"
                        )

                        if (isEditing) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(colors.accentSolid)
                                    .border(2.dp, solidSheetBg, CircleShape),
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
                }

                // Followers & Following stats directly below bio (replacing removed action row)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val resolvedFollowersText = followersText ?: if (isDevAccount) {
                        com.example.data.DEV_DISPLAY_FOLLOWERS_TEXT
                    } else {
                        com.example.data.formatCountId(followersCount)
                    }
                    val resolvedFollowingText = followingText ?: if (isDevAccount) {
                        com.example.data.DEV_DISPLAY_FOLLOWING_TEXT
                    } else {
                        com.example.data.formatCountId(followingCount)
                    }
                    ProfileStatPill(
                        countText = resolvedFollowersText,
                        label = "Pengikut",
                        modifier = Modifier.testTag("profile_followers_stat")
                    )
                    ProfileStatPill(
                        countText = resolvedFollowingText,
                        label = "Mengikuti",
                        modifier = Modifier.testTag("profile_following_stat")
                    )
                }

                // Unified 1-Set Customization Form (Photo + Banner + Identity + Bio + Birthdate)
                AnimatedVisibility(
                    visible = isEditing,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    FluidGlassCard(
                        cornerRadius = 22.dp,
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Edit profil & tampilan",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                            // Unified Photo & Banner controls together in 1 set
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FluidGlassPill(
                                    onClick = onPickAvatar,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_photo_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = MelIcons.Camera,
                                            contentDescription = null,
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Foto profil",
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                                FluidGlassPill(
                                    onClick = onPickBanner,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_edit_banner_set_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = MelIcons.Gallery,
                                            contentDescription = null,
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Banner",
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (bannerMedia != null) {
                                    FluidGlassCircleButton(
                                        onClick = onRemoveBanner,
                                        visualSize = 38.dp,
                                        modifier = Modifier.testTag("profile_edit_remove_banner_button")
                                    ) {
                                        Icon(
                                            imageVector = MelIcons.Trash,
                                            contentDescription = "Hapus banner",
                                            tint = colors.danger,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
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
                                label = { Text("Username unik") },
                                prefix = { Text("@") },
                                supportingText = { Text("Minimal 3 karakter, tidak boleh sama dengan pengguna lain.") },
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

                // Credit Box (fluid clear glass)
                FluidGlassCard(
                    cornerRadius = 20.dp,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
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
                                text = if (isDevAccount) "∞ Unlimited" else formattedCredits,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = if (isDevAccount) 14.sp else 16.sp,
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
                            text = if (isDevAccount) {
                                "Akses Developer aktif · tanpa batas kredit Mel Coin"
                            } else {
                                "-${currentModel.creditCost} / chat ${currentModel.shortName}"
                            },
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

                if (onOpenAbout != null) {
                    Surface(
                        onClick = {
                            onDismiss()
                            onOpenAbout()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_about_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = MelIcons.Info,
                                contentDescription = "Tentang Mel AI",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Tentang Mel AI",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = colors.textPrimary
                            )
                        }
                    }
                }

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

/**
 * Muted looping center-cropped video banner rendered on a TextureView so Compose
 * rounded corners and smooth gradient fades composite cleanly with zero z-order holes.
 */
@Composable
private fun LoopingVideoBanner(
    file: File,
    version: Long,
    modifier: Modifier = Modifier
) {
    val holder = remember(file.absolutePath, version) { VideoBannerPlayerHolder() }

    DisposableEffect(holder) {
        onDispose {
            holder.release()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            TextureView(context).apply {
                isOpaque = false
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        holder.attach(this@apply, surface, file, width, height)
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                        holder.updateTransform(this@apply, width, height)
                    }

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        holder.release()
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                }
            }
        },
        update = { view ->
            if (view.isAvailable && view.surfaceTexture != null && holder.boundVersion != version) {
                holder.boundVersion = version
                holder.attach(view, view.surfaceTexture!!, file, view.width, view.height)
            }
        },
        onRelease = {
            holder.release()
        }
    )
}

private class VideoBannerPlayerHolder {
    private var mediaPlayer: MediaPlayer? = null
    private var surface: Surface? = null
    private var videoWidth = 0
    private var videoHeight = 0
    var boundVersion: Long = -1L

    fun attach(view: TextureView, texture: SurfaceTexture, file: File, viewW: Int, viewH: Int) {
        release()
        if (!file.exists() || file.length() == 0L) return
        try {
            val s = Surface(texture)
            surface = s
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setSurface(s)
                isLooping = true
                setVolume(0f, 0f)
                setOnVideoSizeChangedListener { _, w, h ->
                    this@VideoBannerPlayerHolder.videoWidth = w
                    this@VideoBannerPlayerHolder.videoHeight = h
                    updateTransform(view, view.width, view.height)
                }
                setOnPreparedListener { player ->
                    updateTransform(view, viewW, viewH)
                    player.start()
                }
                setOnErrorListener { _, _, _ -> true }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            release()
        }
    }

    fun updateTransform(view: TextureView, viewW: Int, viewH: Int) {
        if (viewW <= 0 || viewH <= 0 || videoWidth <= 0 || videoHeight <= 0) return
        val scaleX = viewW.toFloat() / videoWidth.toFloat()
        val scaleY = viewH.toFloat() / videoHeight.toFloat()
        val maxScale = maxOf(scaleX, scaleY)
        val matrix = Matrix().apply {
            setScale(
                maxScale / scaleX,
                maxScale / scaleY,
                viewW / 2f,
                viewH / 2f
            )
        }
        view.setTransform(matrix)
    }

    fun release() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        try {
            surface?.release()
        } catch (_: Exception) {
        }
        surface = null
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

@Composable
fun ProfileStatPill(
    count: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    ProfileStatPill(
        countText = com.example.data.formatCountId(count),
        label = label,
        modifier = modifier
    )
}

@Composable
fun ProfileStatPill(
    countText: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    FluidGlassPill(
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = countText,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = colors.textPrimary
            )
            Text(
                text = label,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 12.5.sp,
                color = colors.textSecondary,
                maxLines = 1
            )
        }
    }
}
