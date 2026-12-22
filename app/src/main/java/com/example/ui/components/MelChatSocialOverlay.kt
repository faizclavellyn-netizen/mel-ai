package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AgentSkillDoc
import com.example.data.DEV_DISPLAY_FOLLOWERS_TEXT
import com.example.data.DEV_DISPLAY_FOLLOWING_TEXT
import com.example.data.DmMessageDoc
import com.example.data.DmThreadDoc
import com.example.data.MelChatTab
import com.example.data.PublicProfileDoc
import com.example.data.formatCountId
import com.example.data.isProfileEffectivelyOnline
import com.example.ui.MelChatSocialViewModel
import com.example.ui.formatTimeShort
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily

@Composable
fun MelChatSocialOverlay(
    socialViewModel: MelChatSocialViewModel,
    myDisplayName: String,
    myUsername: String,
    myBio: String,
    myPhotoUrl: String?,
    myAvatarBitmap: Bitmap?,
    isDevAccount: Boolean,
    mySkills: List<AgentSkillDoc>,
    onInstallSharedSkill: (DmMessageDoc) -> Unit,
    onDismiss: () -> Unit
) {
    val uiState by socialViewModel.uiState.collectAsStateWithLifecycle()
    val publicProfiles by socialViewModel.publicProfiles.collectAsStateWithLifecycle()
    val followingIds by socialViewModel.followingIds.collectAsStateWithLifecycle()
    val followerIds by socialViewModel.followerIds.collectAsStateWithLifecycle()
    val blockedIds by socialViewModel.blockedIds.collectAsStateWithLifecycle()
    val dmThreads by socialViewModel.dmThreads.collectAsStateWithLifecycle()
    val activeThread by socialViewModel.activeThread.collectAsStateWithLifecycle()
    val activeMessages by socialViewModel.activeMessages.collectAsStateWithLifecycle()
    val notifications by socialViewModel.notifications.collectAsStateWithLifecycle()
    val ownerBroadcasts by socialViewModel.ownerBroadcasts.collectAsStateWithLifecycle()
    val inspectingFollowersCount by socialViewModel.inspectingFollowersCount.collectAsStateWithLifecycle()
    val inspectingFollowingCount by socialViewModel.inspectingFollowingCount.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val colors = MelTheme.colors
    val myUid = socialViewModel.currentUserId

    BackHandler {
        when {
            uiState.inspectingProfile != null -> socialViewModel.closeProfile()
            uiState.activePeerUid != null -> socialViewModel.closeActiveChat()
            else -> onDismiss()
        }
    }

    val profileById = remember(publicProfiles) {
        publicProfiles.associateBy { it.userId.ifBlank { it.id } }
    }
    val myPublicProfile = profileById[myUid]
    val installedSkillSlugs = remember(mySkills) { mySkills.map { it.slug }.toSet() }

    val mutualIds = remember(followingIds, followerIds) {
        followingIds intersect followerIds
    }

    // Strict username-only search: strangers are NEVER shown unless actively searched by @username
    val searchResults = remember(publicProfiles, blockedIds, myUid, uiState.searchQuery) {
        val q = uiState.searchQuery.trim().lowercase().removePrefix("@")
        if (q.isEmpty()) {
            emptyList()
        } else {
            publicProfiles.filter { p ->
                val pid = p.userId.ifBlank { p.id }
                val handle = p.username.trim().lowercase().removePrefix("@")
                pid != myUid && pid !in blockedIds && handle.contains(q)
            }
        }
    }

    val contactProfiles = remember(publicProfiles, blockedIds, myUid, mutualIds, uiState.searchQuery) {
        val q = uiState.searchQuery.trim().lowercase().removePrefix("@")
        publicProfiles.filter { p ->
            val pid = p.userId.ifBlank { p.id }
            val handle = p.username.trim().lowercase().removePrefix("@")
            pid != myUid &&
                pid !in blockedIds &&
                pid in mutualIds &&
                (q.isEmpty() || handle.contains(q))
        }
    }

    val activeThreads = remember(dmThreads, blockedIds, myUid) {
        dmThreads.filter { it.peerIdFor(myUid) !in blockedIds }
    }
    val inboxThreads = remember(activeThreads, followingIds, myUid) {
        activeThreads.filter { thread ->
            val peer = thread.peerIdFor(myUid)
            peer in followingIds || thread.lastSenderId == myUid
        }
    }
    val requestThreads = remember(activeThreads, followingIds, myUid) {
        activeThreads.filter { thread ->
            val peer = thread.peerIdFor(myUid)
            peer !in followingIds && thread.lastSenderId != myUid
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPage)
    ) {
        AnimatedContent(
            targetState = uiState.activePeerUid,
            transitionSpec = {
                if (targetState != null) {
                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 4 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 3 } + fadeOut())
                }
            },
            label = "melchatViewSwitch"
        ) { peerUid ->
            if (peerUid != null) {
                val peerProfile = profileById[peerUid] ?: PublicProfileDoc(
                    id = peerUid,
                    userId = peerUid,
                    displayName = "Pengguna Mel",
                    username = "meluser"
                )
                MelChatDmView(
                    myUid = myUid,
                    peerProfile = peerProfile,
                    activeThread = activeThread,
                    isFollowingPeer = peerUid in followingIds,
                    isPeerBlocked = peerUid in blockedIds,
                    messages = activeMessages,
                    installedSkillSlugs = installedSkillSlugs,
                    draftMessage = uiState.draftMessage,
                    isSendingMedia = uiState.isSendingMedia,
                    onDraftChange = socialViewModel::onDraftChange,
                    onSendMessage = socialViewModel::sendMessage,
                    onSendMedia = { uri, caption -> socialViewModel.sendMediaMessage(context, uri, caption) },
                    onOpenShareSkill = socialViewModel::openShareSkillDialog,
                    onInstallSharedSkill = onInstallSharedSkill,
                    onToggleFollow = { socialViewModel.toggleFollow(peerUid) },
                    onRequestBlock = { socialViewModel.openBlockDialog(peerProfile) },
                    onUnblock = { socialViewModel.unblockUser(peerUid) },
                    onRequestReport = { socialViewModel.openReportDialog(peerProfile) },
                    onOpenPeerProfile = { socialViewModel.openProfile(peerProfile) },
                    onBack = socialViewModel::closeActiveChat
                )
            } else {
                MelChatHubContent(
                    myUid = myUid,
                    myDisplayName = myDisplayName,
                    myUsername = myUsername,
                    myAvatarBitmap = myAvatarBitmap,
                    myPhotoUrl = myPhotoUrl,
                    myNoteText = myPublicProfile?.noteText.orEmpty(),
                    isDevAccount = isDevAccount,
                    selectedTab = uiState.selectedTab,
                    searchQuery = uiState.searchQuery,
                    followingIds = followingIds,
                    followerIds = followerIds,
                    mutualIds = mutualIds,
                    inboxThreads = inboxThreads,
                    requestThreads = requestThreads,
                    searchResults = searchResults,
                    contactProfiles = contactProfiles,
                    profileById = profileById,
                    notifications = notifications,
                    ownerBroadcasts = ownerBroadcasts,
                    onSelectTab = socialViewModel::selectTab,
                    onSearchChange = socialViewModel::onSearchChange,
                    onOpenNoteDialog = socialViewModel::openNoteDialog,
                    onOpenChat = socialViewModel::openChatWith,
                    onOpenProfile = socialViewModel::openProfile,
                    onToggleFollow = socialViewModel::toggleFollow,
                    onDeleteNotification = socialViewModel::deleteNotification,
                    onOpenBroadcastComposer = socialViewModel::openBroadcastComposer,
                    onDeleteBroadcast = socialViewModel::deleteOwnerBroadcast,
                    onDismiss = onDismiss
                )
            }
        }

        // Floating Fluid Glass Toast
        AnimatedVisibility(
            visible = !uiState.toastMessage.isNullOrBlank(),
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 76.dp)
        ) {
            FluidGlassPill(
                selected = true,
                accentTint = MelCyan,
                frostedOverlay = true,
                shadowElevation = 8.dp
            ) {
                Text(
                    text = uiState.toastMessage.orEmpty(),
                    color = colors.textPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = PlusJakartaSansFontFamily,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                )
            }
        }
    }

    if (uiState.showNoteDialog) {
        MelChatNoteDialog(
            currentNote = myPublicProfile?.noteText.orEmpty(),
            onSave = { note ->
                socialViewModel.saveMyNote(
                    noteText = note,
                    displayName = myDisplayName,
                    username = myUsername,
                    bio = myBio,
                    photoUrl = myPhotoUrl,
                    isDev = isDevAccount
                )
            },
            onDismiss = socialViewModel::closeNoteDialog
        )
    }

    if (uiState.showShareSkillDialog) {
        MelChatShareSkillDialog(
            skills = mySkills,
            onPickSkill = socialViewModel::shareSkill,
            onDismiss = socialViewModel::closeShareSkillDialog
        )
    }

    uiState.blockTarget?.let { target ->
        MelChatBlockDialog(
            target = target,
            onConfirm = { socialViewModel.confirmBlock(target.userId.ifBlank { target.id }) },
            onDismiss = socialViewModel::closeBlockDialog
        )
    }

    uiState.reportTarget?.let { target ->
        MelChatReportDialog(
            target = target,
            onSubmit = { reason -> socialViewModel.submitReport(target.userId.ifBlank { target.id }, reason) },
            onDismiss = socialViewModel::closeReportDialog
        )
    }

    if (uiState.showBroadcastComposerDialog) {
        OwnerBroadcastComposerDialog(
            isPublishing = uiState.isPublishingBroadcast,
            onPublish = socialViewModel::publishOwnerBroadcast,
            onDismiss = socialViewModel::closeBroadcastComposer
        )
    }

    uiState.inspectingProfile?.let { targetProfile ->
        val targetUid = targetProfile.userId.ifBlank { targetProfile.id }
        val liveTargetProfile = profileById[targetUid] ?: targetProfile
        PublicProfileSheet(
            profile = liveTargetProfile,
            isFollowing = targetUid in followingIds,
            isBlocked = targetUid in blockedIds,
            followersCount = inspectingFollowersCount,
            followingCount = inspectingFollowingCount,
            onToggleFollow = { socialViewModel.toggleFollow(targetUid) },
            onMessage = { socialViewModel.openChatWith(targetUid) },
            onReport = { socialViewModel.openReportDialog(liveTargetProfile) },
            onBlock = { socialViewModel.openBlockDialog(liveTargetProfile) },
            onUnblock = { socialViewModel.unblockUser(targetUid) },
            onDismiss = socialViewModel::closeProfile
        )
    }
}

@Composable
private fun MelChatHubContent(
    myUid: String,
    myDisplayName: String,
    myUsername: String,
    myAvatarBitmap: Bitmap?,
    myPhotoUrl: String?,
    myNoteText: String,
    isDevAccount: Boolean,
    selectedTab: MelChatTab,
    searchQuery: String,
    followingIds: Set<String>,
    followerIds: Set<String>,
    mutualIds: Set<String>,
    inboxThreads: List<DmThreadDoc>,
    requestThreads: List<DmThreadDoc>,
    searchResults: List<PublicProfileDoc>,
    contactProfiles: List<PublicProfileDoc>,
    profileById: Map<String, PublicProfileDoc>,
    notifications: List<com.example.data.SocialNotificationDoc>,
    ownerBroadcasts: List<com.example.data.OwnerBroadcastDoc>,
    onSelectTab: (MelChatTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenNoteDialog: () -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenProfile: (PublicProfileDoc) -> Unit,
    onToggleFollow: (String) -> Unit,
    onDeleteNotification: (String) -> Unit,
    onOpenBroadcastComposer: () -> Unit,
    onDeleteBroadcast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MelTheme.colors
    // Notes strip strictly shows self + mutual MelChat contacts only (no strangers)
    val notesUsers = remember(contactProfiles, mutualIds) {
        contactProfiles.filter {
            val uid = it.userId.ifBlank { it.id }
            uid in mutualIds && it.noteText.isNotBlank()
        }.take(14)
    }
    val headerFollowersText = if (isDevAccount) DEV_DISPLAY_FOLLOWERS_TEXT else formatCountId(followerIds.size)
    val headerFollowingText = if (isDevAccount) DEV_DISPLAY_FOLLOWING_TEXT else formatCountId(followingIds.size)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding()
    ) {
        // Header (left column weighted so long @username never squishes or distorts + Catatan pill)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("melchat_close_button")
                ) {
                    Icon(
                        imageVector = MelIcons.ArrowBack,
                        contentDescription = "Kembali ke Mel AI",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MelChat",
                        fontFamily = NewsreaderFontFamily,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = "@${myUsername.ifBlank { "meluser" }} · $headerFollowersText pengikut · $headerFollowingText mengikuti",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.5.sp,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FluidGlassPill(
                compactVisual = true,
                shadowElevation = 4.dp,
                onClick = onOpenNoteDialog,
                modifier = Modifier.testTag("melchat_note_button")
            ) {
                Text(
                    text = if (myNoteText.isBlank()) "+ Catatan" else "Catatan",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp,
                    color = colors.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
        }

        // Notes horizontal strip (self + mutual MelChat contacts only)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                NoteBubbleItem(
                    name = "Catatan kamu",
                    noteText = myNoteText.ifBlank { "Tulis status…" },
                    avatarBitmap = myAvatarBitmap,
                    photoUrl = myPhotoUrl,
                    avatarData = null,
                    isDev = isDevAccount,
                    isPlaceholder = myNoteText.isBlank(),
                    onClick = onOpenNoteDialog
                )
            }
            items(notesUsers, key = { "note_${it.userId.ifBlank { it.id }}" }) { user ->
                NoteBubbleItem(
                    name = user.displayName.substringBefore(' '),
                    noteText = user.noteText,
                    avatarBitmap = null,
                    photoUrl = user.photoUrl,
                    avatarData = user.avatarData,
                    isDev = user.isDev,
                    isPlaceholder = false,
                    onClick = { onOpenProfile(user) }
                )
            }
        }

        // Fluid Clear-Glass Search Bar Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .fluidGlass(
                    shape = CircleShape,
                    shadowElevation = 4.dp,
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
                    .padding(vertical = 10.dp)
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Cari berdasarkan @username…",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.sp,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.sp,
                        color = colors.textPrimary
                    ),
                    cursorBrush = SolidColor(colors.textPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("melchat_search_input")
                )
            }
            if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchChange("") }) {
                    Icon(
                        imageVector = MelIcons.Close,
                        contentDescription = "Bersihkan pencarian",
                        tint = colors.textMuted,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        // Fluid Clear-Glass Pill Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MelChatTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                val badgeCount = when (tab) {
                    MelChatTab.REQUESTS -> requestThreads.size
                    MelChatTab.NOTIFICATIONS -> notifications.size + ownerBroadcasts.size
                    else -> 0
                }
                FluidGlassPill(
                    selected = selected,
                    accentTint = if (selected) MelCyan else null,
                    compactVisual = true,
                    shadowElevation = if (selected) 7.dp else 2.dp,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.testTag("melchat_tab_${tab.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = tab.label,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 13.sp,
                            color = if (selected) colors.textPrimary else colors.textSecondary
                        )
                        if (badgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (tab == MelChatTab.REQUESTS) colors.danger else MelViolet)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = colors.borderSubtle)

        // Tab Body
        if (selectedTab == MelChatTab.NOTIFICATIONS) {
            MelChatNotificationsTab(
                isDevAccount = isDevAccount,
                myUid = myUid,
                myAvatarBitmap = myAvatarBitmap,
                broadcasts = ownerBroadcasts,
                notifications = notifications,
                profilesByUid = profileById,
                onOpenProfile = onOpenProfile,
                onOpenChat = onOpenChat,
                onDeleteNotification = onDeleteNotification,
                onOpenBroadcastComposer = onOpenBroadcastComposer,
                onDeleteBroadcast = onDeleteBroadcast
            )
        } else {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                MelChatTab.INBOX -> {
                    if (inboxThreads.isEmpty()) {
                        item {
                            MelChatEmptyState(
                                title = "Belum ada pesan",
                                subtitle = "Cari pengguna lewat @username di tab Cari, lalu saling mengikuti untuk menjadi kontak MelChat."
                            )
                        }
                    } else {
                        items(inboxThreads, key = { it.id }) { thread ->
                            val peerId = thread.peerIdFor(myUid)
                            val peer = profileById[peerId]
                            ThreadRowCard(
                                thread = thread,
                                peer = peer,
                                onClick = { onOpenChat(peerId) }
                            )
                        }
                    }
                }

                MelChatTab.REQUESTS -> {
                    if (requestThreads.isEmpty()) {
                        item {
                            MelChatEmptyState(
                                title = "Tidak ada permintaan pesan",
                                subtitle = "Pesan dari pengguna yang belum saling mengikuti akan tampil di sini."
                            )
                        }
                    } else {
                        items(requestThreads, key = { it.id }) { thread ->
                            val peerId = thread.peerIdFor(myUid)
                            val peer = profileById[peerId]
                            ThreadRowCard(
                                thread = thread,
                                peer = peer,
                                isRequest = true,
                                onClick = { onOpenChat(peerId) }
                            )
                        }
                    }
                }

                MelChatTab.NOTIFICATIONS -> Unit

                MelChatTab.EXPLORE -> {
                    val cleanQuery = searchQuery.trim().removePrefix("@")
                    if (cleanQuery.isEmpty()) {
                        item {
                            MelChatEmptyState(
                                title = "Cari pengguna via @username",
                                subtitle = "Akun pengguna lain tidak ditampilkan langsung. Ketik username untuk menemukan akun, lalu saling mengikuti untuk menjadi kontak MelChat."
                            )
                        }
                    } else if (searchResults.isEmpty()) {
                        item {
                            MelChatEmptyState(
                                title = "Tidak ditemukan",
                                subtitle = "Tidak ada pengguna dengan username yang cocok dengan \"@$cleanQuery\"."
                            )
                        }
                    } else {
                        items(searchResults, key = { it.userId.ifBlank { it.id } }) { user ->
                            val uid = user.userId.ifBlank { user.id }
                            UserDirectoryCard(
                                profile = user,
                                isFollowing = uid in followingIds,
                                isFollower = uid in followerIds,
                                onOpenProfile = { onOpenProfile(user) },
                                onToggleFollow = { onToggleFollow(uid) },
                                onChat = { onOpenChat(uid) }
                            )
                        }
                    }
                }

                MelChatTab.FRIENDS -> {
                    if (contactProfiles.isEmpty()) {
                        item {
                            MelChatEmptyState(
                                title = "Belum ada kontak MelChat",
                                subtitle = "Cari pengguna lewat @username lalu saling mengikuti untuk otomatis menjadi satu kontak MelChat."
                            )
                        }
                    } else {
                        items(contactProfiles, key = { "contact_${it.userId.ifBlank { it.id }}" }) { user ->
                            val uid = user.userId.ifBlank { user.id }
                            UserDirectoryCard(
                                profile = user,
                                isFollowing = uid in followingIds,
                                isFollower = uid in followerIds,
                                onOpenProfile = { onOpenProfile(user) },
                                onToggleFollow = { onToggleFollow(uid) },
                                onChat = { onOpenChat(uid) }
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun NoteBubbleItem(
    name: String,
    noteText: String,
    avatarBitmap: Bitmap?,
    photoUrl: String?,
    avatarData: String?,
    isDev: Boolean,
    isPlaceholder: Boolean,
    onClick: () -> Unit
) {
    val colors = MelTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(88.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = 52.dp, max = 86.dp)
                .fluidGlass(
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 3.dp,
                    cornerRadiusDp = 14.dp
                )
                .padding(horizontal = 8.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = noteText,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                color = if (isPlaceholder) colors.textMuted else colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(6.dp))
        ProfileAvatarRing(
            displayName = name,
            avatarBitmap = avatarBitmap,
            photoUrl = photoUrl,
            avatarData = avatarData,
            isDev = isDev,
            size = 48.dp,
            ringWidth = 2.dp,
            fontSize = 14.sp
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = name,
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 11.sp,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ThreadRowCard(
    thread: DmThreadDoc,
    peer: PublicProfileDoc?,
    isRequest: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MelTheme.colors
    val name = peer?.displayName?.ifBlank { "Pengguna Mel" } ?: "Pengguna Mel"
    val timeText = remember(thread.updatedAt) {
        val ms = thread.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
        formatTimeShort(ms)
    }
    FluidGlassCard(
        cornerRadius = 20.dp,
        shadowElevation = 3.dp,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.size(48.dp)) {
            ProfileAvatarRing(
                displayName = name,
                avatarBitmap = null,
                photoUrl = peer?.photoUrl,
                avatarData = peer?.avatarData,
                isDev = peer?.isDev == true,
                size = 46.dp,
                ringWidth = 2.dp,
                fontSize = 14.sp
            )
            if (isProfileEffectivelyOnline(peer)) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(colors.bgPage)
                        .padding(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color(0xFF22C55E))
                    )
                }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = name,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (peer?.isDev == true) DevBadgePill()
                if (isRequest) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.bgActive)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "Baru",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            color = colors.textSecondary
                        )
                    }
                }
            }
            Text(
                text = thread.lastMessageText.ifBlank { "Ketuk untuk melihat pesan" },
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 12.5.sp,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = timeText,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.5.sp,
            color = colors.textMuted
        )
    }
    }
}

@Composable
private fun UserDirectoryCard(
    profile: PublicProfileDoc,
    isFollowing: Boolean,
    isFollower: Boolean,
    onOpenProfile: () -> Unit,
    onToggleFollow: () -> Unit,
    onChat: () -> Unit
) {
    val colors = MelTheme.colors
    val isMutual = isFollowing && isFollower
    FluidGlassCard(
        cornerRadius = 20.dp,
        shadowElevation = 3.dp,
        onClick = onOpenProfile,
        modifier = Modifier.fillMaxWidth()
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(modifier = Modifier.size(48.dp)) {
            ProfileAvatarRing(
                displayName = profile.displayName,
                avatarBitmap = null,
                photoUrl = profile.photoUrl,
                avatarData = profile.avatarData,
                isDev = profile.isDev,
                size = 46.dp,
                ringWidth = 2.dp,
                fontSize = 14.sp
            )
            if (isProfileEffectivelyOnline(profile)) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(colors.bgPage)
                        .padding(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color(0xFF22C55E))
                    )
                }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = profile.displayName.ifBlank { "Pengguna Mel" },
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (profile.isDev) DevBadgePill()
            }
            Text(
                text = buildString {
                    append("@${profile.username.ifBlank { "meluser" }}")
                    if (profile.isDev) append(" · $DEV_DISPLAY_FOLLOWERS_TEXT pengikut")
                    if (isMutual) append(" · Mutual")
                    else if (isFollower) append(" · Mengikutimu")
                },
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (profile.bio.isNotBlank()) {
                Text(
                    text = profile.bio,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        FluidGlassPill(
            selected = !isFollowing,
            accentTint = if (!isFollowing) MelCyan else null,
            compactVisual = true,
            shadowElevation = if (!isFollowing) 5.dp else 2.dp,
            onClick = onToggleFollow,
            modifier = Modifier.testTag("directory_follow_${profile.userId.ifBlank { profile.id }}")
        ) {
            Text(
                text = if (isFollowing) "Mengikuti" else "Ikuti",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
            )
        }
        IconButton(onClick = onChat) {
            Icon(
                imageVector = MelIcons.ChatBubble,
                contentDescription = "Kirim pesan ke ${profile.displayName}",
                tint = colors.textPrimary,
                modifier = Modifier.size(19.dp)
            )
        }
    }
    }
}

@Composable
private fun MelChatEmptyState(
    title: String,
    subtitle: String
) {
    val colors = MelTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = MelIcons.Users,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(34.dp)
        )
        Text(
            text = title,
            fontFamily = NewsreaderFontFamily,
            fontSize = 20.sp,
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 13.sp,
            color = colors.textMuted,
            textAlign = TextAlign.Center
        )
    }
}
