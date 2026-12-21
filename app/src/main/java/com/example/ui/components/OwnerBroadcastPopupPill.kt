package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BroadcastCategory
import com.example.data.OwnerBroadcastDoc
import com.example.data.PublicProfileDoc
import com.example.ui.theme.AgentOrange
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.PlusJakartaSansFontFamily

/**
 * Floating rounded pill popup ala iPhone Dynamic Island dengan gaya fluid kaca bening.
 * Menampilkan notifikasi resmi dari owner/DEV langsung di layar Mel AI tanpa perlu membuka MelChat.
 */
@Composable
fun OwnerBroadcastPopupPill(
    broadcast: OwnerBroadcastDoc?,
    authorProfile: PublicProfileDoc? = null,
    myUid: String = "",
    myAvatarBitmap: Bitmap? = null,
    onOpenNotifications: () -> Unit,
    onDismiss: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    var expanded by remember(broadcast?.id) { mutableStateOf(false) }

    AnimatedVisibility(
        visible = broadcast != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        if (broadcast != null) {
            val category = BroadcastCategory.fromRaw(broadcast.category)
            val accent = when (category) {
                BroadcastCategory.UPDATE -> MelCyan
                BroadcastCategory.SERVER -> AgentOrange
                BroadcastCategory.INFO -> MelViolet
            }
            val ownerHandle = broadcast.authorUsername.trim().removePrefix("@").ifBlank { "mel" }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .fluidGlass(
                            shape = RoundedCornerShape(if (expanded) 26.dp else 999.dp),
                            selected = true,
                            accentTint = accent,
                            frostedOverlay = true,
                            shadowElevation = 10.dp,
                            cornerRadiusDp = if (expanded) 26.dp else 999.dp
                        )
                        .clickable { expanded = !expanded }
                        .testTag("owner_broadcast_popup_pill")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            val resolvedAvatarBmp = if (broadcast.authorUid == myUid) myAvatarBitmap else null
                            val resolvedAvatarData = authorProfile?.avatarData?.ifBlank { null }
                                ?: broadcast.authorAvatarData.ifBlank { null }
                            val resolvedPhotoUrl = authorProfile?.photoUrl?.ifBlank { null }
                                ?: broadcast.authorPhotoUrl.ifBlank { null }
                            ProfileAvatarRing(
                                displayName = broadcast.authorName,
                                avatarBitmap = resolvedAvatarBmp,
                                isDev = true,
                                size = 34.dp,
                                ringWidth = 2.dp,
                                fontSize = 11.sp,
                                photoUrl = resolvedPhotoUrl,
                                avatarData = resolvedAvatarData,
                                contentDescription = "Foto owner ${broadcast.authorName}"
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "@$ownerHandle",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    DevBadgePill()
                                    RotatingConicBorderPill(
                                        gradientColors = broadcastCategoryConicColors(category),
                                        borderWidth = 1.2.dp,
                                        rotationDurationMs = 6000
                                    ) {
                                        Text(
                                            text = category.badgeLabel,
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = broadcast.title,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 12.8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = if (expanded) 2 else 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onDismiss(broadcast.id) },
                                modifier = Modifier.testTag("owner_broadcast_popup_dismiss")
                            ) {
                                Icon(
                                    imageVector = MelIcons.Close,
                                    contentDescription = "Tutup pemberitahuan owner",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = expanded,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 43.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = broadcast.message,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    color = colors.textSecondary
                                )
                                FluidGlassPill(
                                    selected = true,
                                    accentTint = accent,
                                    compactVisual = true,
                                    shadowElevation = 3.dp,
                                    onClick = onOpenNotifications,
                                    modifier = Modifier.testTag("owner_broadcast_open_melchat_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = MelIcons.Bell,
                                            contentDescription = null,
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Lihat di MelChat",
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary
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
