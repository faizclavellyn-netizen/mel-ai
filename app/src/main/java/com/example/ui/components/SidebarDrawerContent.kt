package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlobMood
import com.example.data.ConversationDoc
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun SidebarDrawerContent(
    conversations: List<ConversationDoc>,
    activeConversationId: String?,
    searchQuery: String,
    isDarkMode: Boolean,
    isAgentMode: Boolean,
    showCloseButton: Boolean,
    userDisplayName: String,
    userUsername: String,
    userCredits: Long,
    isDevAccount: Boolean = false,
    userAvatarBitmap: Bitmap?,
    onSearchQueryChange: (String) -> Unit,
    onNewChat: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onTogglePinConversation: (String, Boolean) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenTools: () -> Unit = {},
    onOpenMelChat: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    hasUpdateAvailable: Boolean = false,
    latestVersionLabel: String = "",
    onOpenSettings: () -> Unit = {},
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    var renamingConv by remember { mutableStateOf<ConversationDoc?>(null) }
    var renameText by remember { mutableStateOf("") }

    val filtered = remember(conversations, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) conversations
        else conversations.filter {
            it.title.lowercase().contains(q) || it.lastMessagePreview.lowercase().contains(q)
        }
    }

    val pinned = remember(filtered) { filtered.filter { it.pinned } }
    val todayStartMs = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val todayItems = remember(filtered, todayStartMs) {
        filtered.filter { !it.pinned && ((it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()) >= todayStartMs) }
    }
    val earlierItems = remember(filtered, todayStartMs) {
        filtered.filter { !it.pinned && ((it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()) < todayStartMs) }
    }

    val drawerShape = if (showCloseButton) {
        RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
    } else {
        RoundedCornerShape(0.dp)
    }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .then(
                if (showCloseButton) Modifier.fillMaxWidth(0.84f).widthIn(max = 312.dp)
                else Modifier.width(292.dp)
            )
            .clip(drawerShape)
            .background(
                Brush.verticalGradient(
                    colors = if (colors.isDark) {
                        listOf(Color(0xFF171922).copy(alpha = 0.88f), Color(0xFF101218).copy(alpha = 0.90f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.84f), Color(0xFFF6F7FB).copy(alpha = 0.88f))
                    }
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
        // Brand Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onNewChat)
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            ) {
                MelMiniBlobAvatar(
                    mood = BlobMood.IDLE,
                    isAgentMode = isAgentMode,
                    showThinkingHalo = false,
                    size = 26.dp
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Mel AI",
                    style = TextStyle(
                        fontFamily = NewsreaderFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary
                    )
                )
            }
            if (showCloseButton) {
                IconButton(
                    onClick = onCloseDrawer,
                    modifier = Modifier.testTag("close_sidebar_button")
                ) {
                    Icon(
                        imageVector = MelIcons.SidebarClose,
                        contentDescription = "Tutup panel samping",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // New Chat Fluid Glass Pill
        FluidGlassPill(
            shadowElevation = 4.dp,
            onClick = onNewChat,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sidebar_new_chat_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = MelIcons.Plus,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Obrolan baru",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = colors.textPrimary
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // MelChat Social Entry Fluid Glass Pill
        FluidGlassPill(
            selected = true,
            accentTint = MelCyan,
            shadowElevation = 4.dp,
            onClick = onOpenMelChat,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sidebar_melchat_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = MelIcons.Users,
                    contentDescription = "MelChat",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "MelChat",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Sosial",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = colors.textMuted
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Agent-only Tools Fluid Glass Pill
        if (isAgentMode) {
            FluidGlassPill(
                shadowElevation = 4.dp,
                onClick = onOpenTools,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sidebar_tools_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = MelIcons.Tools,
                        contentDescription = "Tools",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = "Tools",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = colors.textPrimary
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // Fluid Glass Search Bar Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fluidGlass(
                    shape = CircleShape,
                    shadowElevation = 3.dp,
                    cornerRadiusDp = 999.dp
                )
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = MelIcons.Search,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 11.dp)
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Cari percakapan…",
                        fontSize = 13.sp,
                        color = colors.textMuted,
                        fontFamily = PlusJakartaSansFontFamily
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.sp,
                        color = colors.textPrimary
                    ),
                    cursorBrush = SolidColor(colors.textPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input")
                )
            }
            if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchQueryChange("") }) {
                    Icon(
                        imageVector = MelIcons.Close,
                        contentDescription = "Bersihkan pencarian",
                        tint = colors.textMuted,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Grouped Conversation History
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    Text(
                        text = if (searchQuery.isBlank()) "Belum ada riwayat percakapan." else "Tidak ada percakapan yang cocok.",
                        fontSize = 12.5.sp,
                        color = colors.textMuted,
                        fontFamily = PlusJakartaSansFontFamily,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp)
                    )
                }
            }

            if (pinned.isNotEmpty()) {
                item { HistoryGroupLabel("Disematkan") }
                items(pinned, key = { "pin_${it.id}" }) { conv ->
                    ConversationRow(
                        conv = conv,
                        active = conv.id == activeConversationId,
                        onClick = { onSelectConversation(conv.id) },
                        onPin = { onTogglePinConversation(conv.id, !conv.pinned) },
                        onRename = {
                            renamingConv = conv
                            renameText = conv.title
                        },
                        onDelete = { onDeleteConversation(conv.id) },
                        modifier = Modifier.animateItem()
                    )
                }
                item { Spacer(Modifier.height(10.dp)) }
            }

            if (todayItems.isNotEmpty()) {
                item { HistoryGroupLabel("Hari ini") }
                items(todayItems, key = { "today_${it.id}" }) { conv ->
                    ConversationRow(
                        conv = conv,
                        active = conv.id == activeConversationId,
                        onClick = { onSelectConversation(conv.id) },
                        onPin = { onTogglePinConversation(conv.id, !conv.pinned) },
                        onRename = {
                            renamingConv = conv
                            renameText = conv.title
                        },
                        onDelete = { onDeleteConversation(conv.id) },
                        modifier = Modifier.animateItem()
                    )
                }
                item { Spacer(Modifier.height(10.dp)) }
            }

            if (earlierItems.isNotEmpty()) {
                item { HistoryGroupLabel("Sebelumnya") }
                items(earlierItems, key = { "prev_${it.id}" }) { conv ->
                    ConversationRow(
                        conv = conv,
                        active = conv.id == activeConversationId,
                        onClick = { onSelectConversation(conv.id) },
                        onPin = { onTogglePinConversation(conv.id, !conv.pinned) },
                        onRename = {
                            renamingConv = conv
                            renameText = conv.title
                        },
                        onDelete = { onDeleteConversation(conv.id) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }

        HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(vertical = 8.dp))

        // Unified Pengaturan Pill (keeps sidebar uncluttered; highlights when an update is available)
        if (hasUpdateAvailable) {
            RotatingConicBorderPill(
                gradientColors = broadcastCategoryConicColors(com.example.data.BroadcastCategory.UPDATE),
                selected = true,
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sidebar_settings_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = MelIcons.Settings,
                        contentDescription = "Pengaturan",
                        tint = MelCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Pengaturan",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        fontFamily = PlusJakartaSansFontFamily,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (latestVersionLabel.isNotBlank()) "v$latestVersionLabel" else "Update",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MelCyan,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MelCyan)
                    )
                }
            }
        } else {
            FluidGlassPill(
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sidebar_settings_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = MelIcons.Settings,
                        contentDescription = "Pengaturan",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Pengaturan",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                        fontFamily = PlusJakartaSansFontFamily
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        // About Mel AI Footer Fluid Glass Pill
        FluidGlassPill(
            onClick = onOpenAbout,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sidebar_about_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = MelIcons.Info,
                    contentDescription = "Tentang Mel AI",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Tentang Mel AI",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                    fontFamily = PlusJakartaSansFontFamily
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Theme Toggle Footer Fluid Glass Pill
        FluidGlassPill(
            onClick = onToggleTheme,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("theme_toggle_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (isDarkMode) MelIcons.Sun else MelIcons.Moon,
                    contentDescription = "Ganti tema",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isDarkMode) "Mode terang" else "Mode gelap",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                    fontFamily = PlusJakartaSansFontFamily
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Sidebar Bottom Profile Card
        val formattedCredits = remember(userCredits) {
            NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).format(userCredits)
        }
        val cleanHandle = userUsername.trim().removePrefix("@").ifBlank { "meluser" }
        FluidGlassCard(
            cornerRadius = 20.dp,
            shadowElevation = 4.dp,
            onClick = onOpenProfile,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sidebar_profile_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileAvatarRing(
                    displayName = userDisplayName,
                    avatarBitmap = userAvatarBitmap,
                    isDev = isDevAccount,
                    size = 38.dp,
                    ringWidth = 2.dp,
                    fontSize = 12.sp,
                    contentDescription = "Foto profil"
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = userDisplayName.ifBlank { "Pengguna Mel" },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isDevAccount) {
                            DevBadgePill()
                        }
                    }
                    Text(
                        text = "@$cleanHandle",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MelCoinIcon(size = 16.dp)
                    Text(
                        text = if (isDevAccount) "∞" else formattedCredits,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = if (isDevAccount) 15.sp else 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary
                    )
                }
            }
        }
        }
        // Subtle right-edge hairline so drawer stays flush edge-to-edge on phone height
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(1.dp)
                .background(colors.borderHairline)
        )
    }

    val toRename = renamingConv
    if (toRename != null) {
        AlertDialog(
            onDismissRequest = { renamingConv = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = colors.glassMenu,
            title = { Text("Ubah judul percakapan", fontFamily = NewsreaderFontFamily) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it.take(120) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text("Judul") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = renameText.trim()
                        if (trimmed.isNotEmpty()) {
                            onRenameConversation(toRename.id, trimmed)
                        }
                        renamingConv = null
                    }
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingConv = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun HistoryGroupLabel(title: String) {
    Text(
        text = title.uppercase(),
        fontSize = 10.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
        color = MelTheme.colors.textMuted,
        fontFamily = PlusJakartaSansFontFamily,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

@Composable
private fun ConversationRow(
    conv: ConversationDoc,
    active: Boolean,
    onClick: () -> Unit,
    onPin: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) colors.bgActive else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (conv.pinned) {
            Icon(
                imageVector = MelIcons.Pin,
                contentDescription = "Disematkan",
                tint = colors.textMuted,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(13.dp)
            )
        }
        Text(
            text = conv.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 13.5.sp,
            fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
            color = if (active) colors.textPrimary else colors.textSecondary,
            fontFamily = PlusJakartaSansFontFamily,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp)
        )
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = MelIcons.MoreHorizontal,
                    contentDescription = "Opsi percakapan",
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                shape = RoundedCornerShape(20.dp),
                containerColor = colors.glassMenu,
                shadowElevation = 14.dp,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, colors.borderHairline)
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            if (conv.pinned) "Lepas sematan" else "Sematkan",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.5.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            MelIcons.Pin,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onPin()
                    },
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            "Ubah judul",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.5.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            MelIcons.Edit,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onRename()
                    },
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            "Hapus",
                            color = colors.danger,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.5.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            MelIcons.Trash,
                            contentDescription = null,
                            tint = colors.danger,
                            modifier = Modifier.size(17.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    },
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
        }
    }
}
