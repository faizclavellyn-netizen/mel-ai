package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import com.example.data.DEV_DISPLAY_FOLLOWERS_TEXT
import com.example.data.DEV_DISPLAY_FOLLOWING_TEXT
import com.example.data.ProfileMediaStore
import com.example.data.PublicProfileDoc
import com.example.data.formatCountId
import com.example.data.formatPresenceLabel
import com.example.data.isProfileEffectivelyOnline
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicProfileSheet(
    profile: PublicProfileDoc,
    isFollowing: Boolean,
    isBlocked: Boolean,
    followersCount: Int,
    followingCount: Int,
    onToggleFollow: () -> Unit,
    onMessage: () -> Unit,
    onReport: () -> Unit,
    onBlock: () -> Unit,
    onUnblock: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MelTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val solidSheetBg = if (colors.isDark) Color(0xFF101116) else Color(0xFFFFFFFF)
    val shownName = profile.displayName.ifBlank { "Pengguna Mel" }
    val shownHandle = profile.username.trim().removePrefix("@").ifBlank { "meluser" }
    var showMenu by remember { mutableStateOf(false) }
    val customBannerBitmap = remember(profile.bannerData) {
        ProfileMediaStore.decodeBase64Bitmap(profile.bannerData)
    }
    val displayFollowersText = if (profile.isDev) DEV_DISPLAY_FOLLOWERS_TEXT else formatCountId(followersCount)
    val displayFollowingText = if (profile.isDev) DEV_DISPLAY_FOLLOWING_TEXT else formatCountId(followingCount)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = solidSheetBg,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.50f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(solidSheetBg)
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Custom synced banner photo (or built-in gradient fallback)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    ) {
                        if (customBannerBitmap != null) {
                            Image(
                                bitmap = customBannerBitmap.asImageBitmap(),
                                contentDescription = "Banner profil $shownName",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colors = if (profile.isDev) {
                                                listOf(
                                                    MelCyan.copy(alpha = if (colors.isDark) 0.42f else 0.55f),
                                                    MelViolet.copy(alpha = if (colors.isDark) 0.36f else 0.48f),
                                                    MelPink.copy(alpha = if (colors.isDark) 0.32f else 0.44f)
                                                )
                                            } else {
                                                listOf(
                                                    MelCyan.copy(alpha = if (colors.isDark) 0.28f else 0.38f),
                                                    MelViolet.copy(alpha = if (colors.isDark) 0.25f else 0.34f),
                                                    MelPink.copy(alpha = if (colors.isDark) 0.20f else 0.28f)
                                                )
                                            }
                                        )
                                    )
                            )
                        }
                        // Smooth eased vertical fade into opaque sheet surface
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.00f to Color.Transparent,
                                        0.24f to Color.Transparent,
                                        0.42f to solidSheetBg.copy(alpha = 0.12f),
                                        0.62f to solidSheetBg.copy(alpha = 0.45f),
                                        0.82f to solidSheetBg.copy(alpha = 0.85f),
                                        1.00f to solidSheetBg
                                    )
                                )
                        )

                        // Top controls: Close X on top-left, subtle safety menu on top-right
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FluidGlassCircleButton(
                                onClick = onDismiss,
                                visualSize = 38.dp,
                                overDarkMedia = true,
                                modifier = Modifier.testTag("public_profile_close_button")
                            ) {
                                Icon(
                                    imageVector = MelIcons.Close,
                                    contentDescription = "Tutup profil pengguna",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Box {
                                FluidGlassCircleButton(
                                    onClick = { showMenu = true },
                                    visualSize = 38.dp,
                                    overDarkMedia = true,
                                    modifier = Modifier.testTag("public_profile_menu_button")
                                ) {
                                    Icon(
                                        imageVector = MelIcons.MoreVertical,
                                        contentDescription = "Opsi pengguna",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Laporkan") },
                                        leadingIcon = {
                                            Icon(
                                                MelIcons.ShieldAlert,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            onReport()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isBlocked) "Buka blokir" else "Blokir") },
                                        leadingIcon = {
                                            Icon(
                                                MelIcons.Ban,
                                                contentDescription = null,
                                                tint = if (isBlocked) colors.textPrimary else colors.danger,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            if (isBlocked) onUnblock() else onBlock()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Profile body overlapping cleanly with banner
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 132.dp, start = 22.dp, end = 22.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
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
                                    if (profile.isDev) {
                                        DevBadgePill()
                                    }
                                }
                                Text(
                                    text = "@$shownHandle",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val isOnline = isProfileEffectivelyOnline(profile)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (isOnline) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF22C55E))
                                        )
                                    }
                                    Text(
                                        text = formatPresenceLabel(profile),
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.5.sp,
                                        color = if (isOnline) Color(0xFF22C55E) else colors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (profile.bio.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = profile.bio.trim(),
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        color = colors.textSecondary,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            ProfileAvatarRing(
                                displayName = shownName,
                                avatarBitmap = null,
                                isDev = profile.isDev,
                                size = 84.dp,
                                ringWidth = 3.dp,
                                fontSize = 24.sp,
                                photoUrl = profile.photoUrl,
                                avatarData = profile.avatarData,
                                contentDescription = "Foto profil $shownName"
                            )
                        }

                        // Followers & Following counters directly below bio
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProfileStatPill(
                                countText = displayFollowersText,
                                label = "Pengikut",
                                modifier = Modifier.testTag("public_profile_followers_stat")
                            )
                            ProfileStatPill(
                                countText = displayFollowingText,
                                label = "Mengikuti",
                                modifier = Modifier.testTag("public_profile_following_stat")
                            )
                        }

                        // Pure text status note if present
                        if (profile.noteText.isNotBlank()) {
                            FluidGlassCard(
                                cornerRadius = 18.dp,
                                shadowElevation = 3.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Status catatan",
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textMuted
                                    )
                                    Text(
                                        text = "“${profile.noteText.trim()}”",
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 13.5.sp,
                                        lineHeight = 19.sp,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Easy thumb-reach bottom action bar: Ikuti / Mengikuti + Kirim pesan
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FluidGlassPill(
                    selected = !isFollowing,
                    accentTint = if (!isFollowing) MelCyan else null,
                    shadowElevation = if (!isFollowing) 8.dp else 3.dp,
                    onClick = onToggleFollow,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("public_profile_follow_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isFollowing) MelIcons.Check else MelIcons.UserPlus,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = if (isFollowing) "Mengikuti" else "Ikuti",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                    }
                }

                FluidGlassPill(
                    selected = true,
                    accentTint = MelViolet,
                    shadowElevation = 6.dp,
                    onClick = onMessage,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("public_profile_message_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = MelIcons.ChatBubble,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "Pesan",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
