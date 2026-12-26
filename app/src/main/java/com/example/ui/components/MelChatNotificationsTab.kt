package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BroadcastCategory
import com.example.data.OwnerBroadcastDoc
import com.example.data.PublicProfileDoc
import com.example.data.SocialNotificationDoc
import com.example.ui.theme.AgentOrange
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.PlusJakartaSansFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class NotificationArchiveFilter(val label: String) {
    ALL("Semua"),
    UPDATE("Update"),
    SERVER("Server"),
    INFO("Info"),
    ACTIVITY("Aktivitas")
}

@Composable
fun MelChatNotificationsTab(
    isDevAccount: Boolean,
    myUid: String,
    myAvatarBitmap: Bitmap? = null,
    broadcasts: List<OwnerBroadcastDoc>,
    notifications: List<SocialNotificationDoc>,
    profilesByUid: Map<String, PublicProfileDoc>,
    onOpenProfile: (PublicProfileDoc) -> Unit,
    onOpenChat: (String) -> Unit,
    onDeleteNotification: (String) -> Unit,
    onOpenBroadcastComposer: () -> Unit,
    onDeleteBroadcast: (String) -> Unit
) {
    val colors = MelTheme.colors
    var activeFilter by remember { mutableStateOf(NotificationArchiveFilter.ALL) }

    val filteredBroadcasts = remember(broadcasts, activeFilter) {
        when (activeFilter) {
            NotificationArchiveFilter.ALL -> broadcasts
            NotificationArchiveFilter.UPDATE -> broadcasts.filter { BroadcastCategory.fromRaw(it.category) == BroadcastCategory.UPDATE }
            NotificationArchiveFilter.SERVER -> broadcasts.filter { BroadcastCategory.fromRaw(it.category) == BroadcastCategory.SERVER }
            NotificationArchiveFilter.INFO -> broadcasts.filter { BroadcastCategory.fromRaw(it.category) == BroadcastCategory.INFO }
            NotificationArchiveFilter.ACTIVITY -> emptyList()
        }
    }
    val filteredNotifications = remember(notifications, activeFilter) {
        when (activeFilter) {
            NotificationArchiveFilter.ALL, NotificationArchiveFilter.ACTIVITY -> notifications
            else -> emptyList()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("melchat_notifications_list"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (isDevAccount) {
            item(key = "dev_broadcast_cta") {
                FluidGlassPill(
                    selected = true,
                    accentTint = MelCyan,
                    shadowElevation = 7.dp,
                    onClick = onOpenBroadcastComposer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("melchat_create_broadcast_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = MelIcons.Megaphone,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Buat Notifikasi Owner (Update / Server)",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        item(key = "archive_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NotificationArchiveFilter.entries.forEach { filter ->
                    val selected = activeFilter == filter
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (selected) colors.accentSolid
                                else if (colors.isDark) Color.White.copy(alpha = 0.06f)
                                else Color.Black.copy(alpha = 0.05f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) colors.accentSolid else colors.borderSubtle,
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable { activeFilter = filter }
                            .padding(horizontal = 13.dp, vertical = 7.dp)
                            .testTag("notif_filter_${filter.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = filter.label,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) colors.textInverse else colors.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (filteredBroadcasts.isNotEmpty()) {
            item(key = "hdr_owner_broadcasts") {
                SectionMiniHeader("Arsip Pengumuman Owner (${filteredBroadcasts.size})")
            }
            items(filteredBroadcasts, key = { "bc_${it.id}" }) { bc ->
                val authorProfile = profilesByUid[bc.authorUid]
                OwnerBroadcastCard(
                    broadcast = bc,
                    authorProfile = authorProfile,
                    myUid = myUid,
                    myAvatarBitmap = myAvatarBitmap,
                    canDelete = isDevAccount,
                    onDelete = { onDeleteBroadcast(bc.id) },
                    onTapAuthor = {
                        val target = authorProfile ?: PublicProfileDoc(
                            id = bc.authorUid,
                            userId = bc.authorUid,
                            displayName = bc.authorName.ifBlank { "Owner Mel AI" },
                            username = bc.authorUsername.ifBlank { "mel" },
                            photoUrl = bc.authorPhotoUrl,
                            avatarData = bc.authorAvatarData,
                            isDev = true
                        )
                        if (target.userId != myUid) {
                            onOpenProfile(target.copy(isDev = true))
                        }
                    }
                )
            }
        }

        if (filteredNotifications.isNotEmpty()) {
            item(key = "hdr_activity") {
                SectionMiniHeader("Aktivitas Kamu")
            }
            items(filteredNotifications, key = { "notif_${it.id}" }) { notif ->
                ActivityNotificationRow(
                    notif = notif,
                    profilesByUid = profilesByUid,
                    onOpenProfile = onOpenProfile,
                    onOpenChat = onOpenChat,
                    onDelete = { onDeleteNotification(notif.id) }
                )
            }
        }

        if (filteredBroadcasts.isEmpty() && filteredNotifications.isEmpty()) {
            item(key = "notif_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (activeFilter == NotificationArchiveFilter.ALL) {
                            "Belum ada notifikasi saat ini."
                        } else {
                            "Belum ada arsip kategori ${activeFilter.label}."
                        },
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.5.sp,
                        color = colors.textMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionMiniHeader(title: String) {
    Text(
        text = title,
        fontFamily = PlusJakartaSansFontFamily,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = MelTheme.colors.textMuted,
        modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 2.dp)
    )
}

@Composable
private fun OwnerBroadcastCard(
    broadcast: OwnerBroadcastDoc,
    authorProfile: PublicProfileDoc?,
    myUid: String,
    myAvatarBitmap: Bitmap?,
    canDelete: Boolean,
    onDelete: () -> Unit,
    onTapAuthor: () -> Unit
) {
    val colors = MelTheme.colors
    val category = BroadcastCategory.fromRaw(broadcast.category)
    val accentColor = when (category) {
        BroadcastCategory.UPDATE -> MelCyan
        BroadcastCategory.SERVER -> AgentOrange
        BroadcastCategory.INFO -> MelViolet
    }
    val ownerHandle = (authorProfile?.username?.ifBlank { null } ?: broadcast.authorUsername)
        .trim()
        .removePrefix("@")
        .ifBlank { "mel" }
    val resolvedAvatarBmp = if (broadcast.authorUid == myUid) myAvatarBitmap else null
    val resolvedAvatarData = authorProfile?.avatarData?.ifBlank { null }
        ?: broadcast.authorAvatarData.ifBlank { null }
    val resolvedPhotoUrl = authorProfile?.photoUrl?.ifBlank { null }
        ?: broadcast.authorPhotoUrl.ifBlank { null }
    val timeText = formatNotifTime(broadcast.createdAt?.toDate())

    FluidGlassCard(
        cornerRadius = 22.dp,
        selected = true,
        accentTint = accentColor,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("owner_broadcast_card_${broadcast.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onTapAuthor),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    ProfileAvatarRing(
                        displayName = authorProfile?.displayName?.ifBlank { null } ?: broadcast.authorName,
                        avatarBitmap = resolvedAvatarBmp,
                        isDev = true,
                        size = 38.dp,
                        ringWidth = 2.dp,
                        fontSize = 12.sp,
                        photoUrl = resolvedPhotoUrl,
                        avatarData = resolvedAvatarData
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "@$ownerHandle",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            DevBadgePill()
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RotatingConicBorderPill(
                                gradientColors = broadcastCategoryConicColors(category),
                                borderWidth = 1.3.dp,
                                rotationDurationMs = 5800
                            ) {
                                Text(
                                    text = category.badgeLabel,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            if (timeText.isNotEmpty()) {
                                Text(
                                    text = timeText,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 10.5.sp,
                                    color = colors.textMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_broadcast_${broadcast.id}")
                    ) {
                        Icon(
                            imageVector = MelIcons.Trash,
                            contentDescription = "Hapus pengumuman owner",
                            tint = colors.danger,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            Text(
                text = broadcast.title,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary
            )
            Text(
                text = broadcast.message,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 12.8.sp,
                lineHeight = 18.sp,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun ActivityNotificationRow(
    notif: SocialNotificationDoc,
    profilesByUid: Map<String, PublicProfileDoc>,
    onOpenProfile: (PublicProfileDoc) -> Unit,
    onOpenChat: (String) -> Unit,
    onDelete: () -> Unit
) {
    val colors = MelTheme.colors
    val actorHandle = notif.actorUsername.trim().removePrefix("@").ifBlank { "meluser" }
    val actorProfile = profilesByUid[notif.actorUid] ?: PublicProfileDoc(
        userId = notif.actorUid,
        displayName = notif.actorName,
        username = actorHandle,
        photoUrl = notif.actorPhotoUrl,
        isDev = notif.actorIsDev
    )
    val typeIcon = when (notif.type) {
        "follow" -> MelIcons.UserPlus
        "profile_view" -> MelIcons.Eye
        else -> MelIcons.ChatBubble
    }
    val typeTint = when (notif.type) {
        "follow" -> MelCyan
        "profile_view" -> MelViolet
        else -> MelPink
    }
    val typeLabel = when (notif.type) {
        "follow" -> "Mengikuti"
        "profile_view" -> "Cek profil"
        else -> "Pesan baru"
    }
    val timeText = formatNotifTime(notif.createdAt?.toDate())

    FluidGlassCard(
        cornerRadius = 20.dp,
        shadowElevation = 3.dp,
        onClick = {
            if (notif.type == "dm") onOpenChat(notif.actorUid)
            else onOpenProfile(actorProfile)
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("activity_notif_${notif.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.clickable { onOpenProfile(actorProfile) }
            ) {
                ProfileAvatarRing(
                    displayName = actorProfile.displayName,
                    avatarBitmap = null,
                    isDev = actorProfile.isDev,
                    size = 42.dp,
                    ringWidth = 2.dp,
                    fontSize = 13.sp,
                    photoUrl = actorProfile.photoUrl.ifBlank { notif.actorPhotoUrl },
                    avatarData = actorProfile.avatarData.ifBlank { notif.actorAvatarData }
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "@$actorHandle",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (actorProfile.isDev) DevBadgePill()
                    Icon(
                        imageVector = typeIcon,
                        contentDescription = typeLabel,
                        tint = typeTint,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = notif.message,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.5.sp,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$typeLabel${if (timeText.isNotEmpty()) " · $timeText" else ""}",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 10.5.sp,
                    color = colors.textMuted
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_notif_${notif.id}")
            ) {
                Icon(
                    imageVector = MelIcons.Close,
                    contentDescription = "Hapus notifikasi",
                    tint = colors.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun OwnerBroadcastComposerDialog(
    isPublishing: Boolean,
    onPublish: (category: BroadcastCategory, title: String, message: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MelTheme.colors
    var category by remember { mutableStateOf(BroadcastCategory.UPDATE) }
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (colors.isDark) Color(0xFF14161D) else Color.White,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = MelIcons.Megaphone,
                    contentDescription = null,
                    tint = MelCyan,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Notifikasi Owner",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    color = colors.textPrimary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Tampil di popup pill Mel AI, tab Notifikasi MelChat, dan panel notifikasi Android pengguna.",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    color = colors.textMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BroadcastCategory.entries.forEach { cat ->
                        val selected = category == cat
                        val rotDuration = when (cat) {
                            BroadcastCategory.UPDATE -> 5600
                            BroadcastCategory.SERVER -> 5200
                            BroadcastCategory.INFO -> 6200
                        }
                        RotatingConicBorderPill(
                            gradientColors = broadcastCategoryConicColors(cat),
                            selected = selected,
                            borderWidth = if (selected) 2.dp else 1.3.dp,
                            rotationDurationMs = rotDuration,
                            compactVisual = true,
                            onClick = { category = cat },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("broadcast_cat_${cat.raw}")
                        ) {
                            Text(
                                text = cat.badgeLabel,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) colors.textPrimary else colors.textSecondary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    label = { Text("Judul") },
                    placeholder = { Text("Contoh: Pembaruan Mel AI v2.1") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("broadcast_title_input")
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(500) },
                    label = { Text("Isi pemberitahuan") },
                    placeholder = { Text("Contoh: Server kembali normal dan fitur baru sudah siap.") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("broadcast_message_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onPublish(category, title, message) },
                enabled = !isPublishing && title.trim().isNotEmpty() && message.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentSolid,
                    contentColor = colors.textInverse
                ),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("broadcast_publish_button")
            ) {
                Text(if (isPublishing) "Mengirim..." else "Kirim")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

private fun formatNotifTime(date: Date?): String {
    if (date == null) return ""
    val diffMs = System.currentTimeMillis() - date.time
    val mins = diffMs / 60_000L
    return when {
        mins < 1 -> "Baru saja"
        mins < 60 -> "$mins mnt lalu"
        mins < 1440 -> "${mins / 60} jam lalu"
        else -> SimpleDateFormat("d MMM", Locale.forLanguageTag("id-ID")).format(date)
    }
}
