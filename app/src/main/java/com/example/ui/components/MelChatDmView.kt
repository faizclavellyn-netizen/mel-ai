package com.example.ui.components

import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DmMessageDoc
import com.example.data.DmThreadDoc
import com.example.data.ProfileMediaStore
import com.example.data.PublicProfileDoc
import com.example.data.TYPING_ACTIVE_WINDOW_MS
import com.example.data.formatDurationMmSs
import com.example.data.formatPresenceLabel
import com.example.data.isProfileEffectivelyOnline
import com.example.ui.formatTimeShort
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private val MelOnlineGreen = Color(0xFF22C55E)

@Composable
fun MelChatDmView(
    myUid: String,
    peerProfile: PublicProfileDoc,
    activeThread: DmThreadDoc?,
    isFollowingPeer: Boolean,
    isPeerBlocked: Boolean,
    messages: List<DmMessageDoc>,
    installedSkillSlugs: Set<String>,
    draftMessage: String,
    isSendingMedia: Boolean,
    onDraftChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onSendMedia: (Uri, String) -> Unit,
    onOpenShareSkill: () -> Unit,
    onInstallSharedSkill: (DmMessageDoc) -> Unit,
    onToggleFollow: () -> Unit,
    onRequestBlock: () -> Unit,
    onUnblock: () -> Unit,
    onRequestReport: () -> Unit,
    onOpenPeerProfile: () -> Unit = {},
    onBack: () -> Unit
) {
    val colors = MelTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var menuExpanded by remember { mutableStateOf(false) }
    var attachMenuExpanded by remember { mutableStateOf(false) }
    var dmInputFocused by remember { mutableStateOf(false) }
    var lightboxImageData by remember { mutableStateOf<String?>(null) }
    var playingVideoFile by remember { mutableStateOf<File?>(null) }
    var loadingVideoId by remember { mutableStateOf<String?>(null) }

    // Periodic clock ticker so "Online" and "sedang mengetik..." expire smoothly without extra writes.
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val peerReadSeq = remember(activeThread, myUid) {
        activeThread?.peerReadSeqFor(myUid) ?: 0L
    }
    val peerTypingAt = remember(activeThread, myUid) {
        activeThread?.peerTypingAtFor(myUid) ?: 0L
    }
    val isPeerTyping = remember(peerTypingAt, nowMs) {
        peerTypingAt > 0L && (nowMs - peerTypingAt) in -5_000L..TYPING_ACTIVE_WINDOW_MS
    }
    val isPeerOnline = remember(peerProfile, nowMs) {
        isProfileEffectivelyOnline(peerProfile, nowMs)
    }
    val presenceLabel = remember(peerProfile, nowMs) {
        formatPresenceLabel(peerProfile, nowMs)
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val caption = draftMessage.trim()
            if (caption.isNotEmpty()) onDraftChange("")
            onSendMedia(uri, caption)
        }
    }
    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val caption = draftMessage.trim()
            if (caption.isNotEmpty()) onDraftChange("")
            onSendMedia(uri, caption)
        }
    }

    LaunchedEffect(messages.size, isPeerTyping) {
        val total = messages.size + (if (isPeerTyping) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPage)
            .imePadding()
    ) {
        // DM Top Bar with Presence & Typing Indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("melchat_dm_back_button")
            ) {
                Icon(
                    imageVector = MelIcons.ArrowBack,
                    contentDescription = "Kembali ke daftar pesan",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenPeerProfile)
                    .padding(vertical = 4.dp, horizontal = 2.dp)
                    .testTag("melchat_dm_peer_profile_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(40.dp)) {
                    ProfileAvatarRing(
                        displayName = peerProfile.displayName,
                        avatarBitmap = null,
                        photoUrl = peerProfile.photoUrl,
                        avatarData = peerProfile.avatarData,
                        isDev = peerProfile.isDev,
                        size = 38.dp,
                        ringWidth = 2.dp,
                        fontSize = 12.sp,
                        contentDescription = peerProfile.displayName
                    )
                    if (isPeerOnline) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(colors.bgPage)
                                .padding(1.5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(MelOnlineGreen)
                            )
                        }
                    }
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = peerProfile.displayName.ifBlank { "Pengguna Mel" },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (peerProfile.isDev) {
                            DevBadgePill()
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isPeerTyping) {
                            Text(
                                text = "sedang mengetik…",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = MelCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            if (isPeerOnline) {
                                Box(
                                    modifier = Modifier
                                        .size(6.5.dp)
                                        .clip(CircleShape)
                                        .background(MelOnlineGreen)
                                )
                            }
                            Text(
                                text = presenceLabel,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp,
                                color = if (isPeerOnline) MelOnlineGreen else colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            var isPeerMuted by remember(peerProfile.userId) {
                mutableStateOf(com.example.core.MelChatMutePrefs.isPeerMuted(context, peerProfile.userId))
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("melchat_dm_more_button")
                ) {
                    Icon(
                        imageVector = MelIcons.MoreVertical,
                        contentDescription = "Opsi percakapan",
                        tint = if (isPeerMuted) colors.textMuted else colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = colors.glassMenu,
                    shadowElevation = 12.dp,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, colors.borderHairline)
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (isPeerMuted) "Bunyikan notifikasi" else "Bisukan notifikasi",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                MelIcons.Bell,
                                contentDescription = null,
                                tint = if (isPeerMuted) MelCyan else colors.textSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            val next = !isPeerMuted
                            com.example.core.MelChatMutePrefs.setPeerMuted(context, peerProfile.userId, next)
                            isPeerMuted = next
                            android.widget.Toast.makeText(
                                context,
                                if (next) "Notifikasi dari pengguna ini dibisukan" else "Notifikasi diaktifkan kembali",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.testTag("melchat_dm_mute_option")
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (isFollowingPeer) "Berhenti mengikuti" else "Ikuti pengguna",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                MelIcons.Users,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleFollow()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (isPeerBlocked) "Buka blokir" else "Blokir pengguna",
                                color = if (isPeerBlocked) colors.textPrimary else colors.danger,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                MelIcons.Ban,
                                contentDescription = null,
                                tint = if (isPeerBlocked) colors.textSecondary else colors.danger,
                                modifier = Modifier.size(17.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            if (isPeerBlocked) onUnblock() else onRequestBlock()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Laporkan",
                                color = colors.danger,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                MelIcons.ShieldAlert,
                                contentDescription = null,
                                tint = colors.danger,
                                modifier = Modifier.size(17.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onRequestReport()
                        }
                    )
                }
            }
        }

        HorizontalDivider(color = colors.borderSubtle)

        // Messages Thread
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileAvatarRing(
                            displayName = peerProfile.displayName,
                            avatarBitmap = null,
                            photoUrl = peerProfile.photoUrl,
                            avatarData = peerProfile.avatarData,
                            isDev = peerProfile.isDev,
                            size = 64.dp,
                            ringWidth = 2.5.dp,
                            fontSize = 20.sp
                        )
                        Text(
                            text = "Mulai ngobrol dengan ${peerProfile.displayName}",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "@${peerProfile.username.ifBlank { "meluser" }}",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = colors.textMuted
                        )
                        if (peerProfile.bio.isNotBlank()) {
                            Text(
                                text = peerProfile.bio,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == myUid
                val isPending = msg.createdAt == null
                val isReadByPeer = isMine && !isPending && peerReadSeq >= msg.seq
                DmMessageBubble(
                    message = msg,
                    isMine = isMine,
                    isPending = isPending,
                    isReadByPeer = isReadByPeer,
                    isLoadingVideo = loadingVideoId == msg.id,
                    isSkillInstalled = msg.skillSlug.isNotBlank() && msg.skillSlug in installedSkillSlugs,
                    onInstallSkill = { onInstallSharedSkill(msg) },
                    onOpenImage = { data -> lightboxImageData = data },
                    onOpenVideo = { videoMsg ->
                        if (videoMsg.mediaData.isNotBlank() && loadingVideoId == null) {
                            loadingVideoId = videoMsg.id
                            scope.launch {
                                val cached = ProfileMediaStore.writeBase64VideoToCache(
                                    context = context,
                                    cacheKey = videoMsg.id.ifBlank { videoMsg.seq.toString() },
                                    mediaData = videoMsg.mediaData
                                )
                                loadingVideoId = null
                                if (cached != null) {
                                    playingVideoFile = cached
                                }
                            }
                        }
                    }
                )
            }

            // Smooth Realtime Animated Typing Indicator Bubble
            item(key = "typing_bubble_slot") {
                AnimatedVisibility(
                    visible = isPeerTyping,
                    enter = fadeIn(tween(220)) +
                        expandVertically(tween(220)) +
                        slideInVertically(tween(220)) { it / 2 },
                    exit = fadeOut(tween(180)) +
                        shrinkVertically(tween(180)) +
                        slideOutVertically(tween(180)) { it / 2 }
                ) {
                    TypingIndicatorBubble(peerProfile = peerProfile)
                }
            }
        }

        // Subtle media upload progress strip
        AnimatedVisibility(visible = isSendingMedia) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.bgHover)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MelCyan
                )
                Text(
                    text = "Mengirim media…",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }
        }

        HorizontalDivider(color = colors.borderSubtle)

        if (isPeerBlocked) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Pengguna ini diblokir.",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = colors.textMuted
                )
                FluidGlassPill(
                    onClick = onUnblock,
                    shadowElevation = 3.dp
                ) {
                    Text(
                        text = "Buka blokir",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        } else {
            // Fluid Clear-Glass Composer Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box {
                    FluidGlassCircleButton(
                        onClick = { attachMenuExpanded = true },
                        visualSize = 42.dp,
                        modifier = Modifier.testTag("melchat_attach_button")
                    ) {
                        Icon(
                            imageVector = MelIcons.Plus,
                            contentDescription = "Kirim foto, video, atau keahlian",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = attachMenuExpanded,
                        onDismissRequest = { attachMenuExpanded = false },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = colors.glassMenu,
                        shadowElevation = 12.dp,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, colors.borderHairline)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Kirim Foto",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = MelIcons.Gallery,
                                    contentDescription = null,
                                    tint = MelCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                attachMenuExpanded = false
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Kirim Video (maks 500 KB)",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = MelIcons.Camera,
                                    contentDescription = null,
                                    tint = MelViolet,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                attachMenuExpanded = false
                                videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Bagikan Keahlian Agent",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = MelIcons.SkillDoc,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                attachMenuExpanded = false
                                onOpenShareSkill()
                            }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fluidGlassInputBar(
                            cornerRadiusDp = 24.dp,
                            focused = dmInputFocused
                        )
                        .padding(horizontal = 15.dp, vertical = 12.dp)
                ) {
                    if (draftMessage.isEmpty()) {
                        Text(
                            text = "Tulis pesan…",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = colors.textMuted
                        )
                    }
                    BasicTextField(
                        value = draftMessage,
                        onValueChange = { if (it.length <= 4000) onDraftChange(it) },
                        textStyle = TextStyle(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = colors.textPrimary
                        ),
                        cursorBrush = SolidColor(colors.textPrimary),
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { dmInputFocused = it.isFocused }
                            .testTag("melchat_dm_input")
                    )
                }

                val canSend = draftMessage.isNotBlank()
                FluidGlassCircleButton(
                    onClick = { if (canSend) onSendMessage() },
                    visualSize = 44.dp,
                    selected = canSend,
                    accentTint = if (canSend) MelCyan else null,
                    modifier = Modifier.testTag("melchat_dm_send_button")
                ) {
                    Icon(
                        imageVector = MelIcons.SendPlane,
                        contentDescription = "Kirim pesan",
                        tint = if (canSend) colors.textPrimary else colors.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    // Fullscreen image lightbox
    lightboxImageData?.let { imgData ->
        val bmp = remember(imgData) { ProfileMediaStore.decodeBase64Bitmap(imgData) }
        if (bmp != null) {
            Dialog(
                onDismissRequest = { lightboxImageData = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.94f))
                        .clickable { lightboxImageData = null }
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Pratinjau foto",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    )
                    FluidGlassCircleButton(
                        onClick = { lightboxImageData = null },
                        visualSize = 40.dp,
                        overDarkMedia = true,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(16.dp)
                    ) {
                        Icon(
                            imageVector = MelIcons.Close,
                            contentDescription = "Tutup foto",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    // Fullscreen looping MP4 video player
    playingVideoFile?.let { file ->
        Dialog(
            onDismissRequest = { playingVideoFile = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoPath(file.absolutePath)
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                start()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                )
                FluidGlassCircleButton(
                    onClick = { playingVideoFile = null },
                    visualSize = 40.dp,
                    overDarkMedia = true,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(16.dp)
                ) {
                    Icon(
                        imageVector = MelIcons.Close,
                        contentDescription = "Tutup video",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TypingIndicatorBubble(peerProfile: PublicProfileDoc) {
    val colors = MelTheme.colors
    val infinite = rememberInfiniteTransition(label = "typingDots")
    val dotOffsets = listOf(0, 140, 280).map { delayMs ->
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = -6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520, delayMillis = delayMs, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_$delayMs"
        ).value
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        ProfileAvatarRing(
            displayName = peerProfile.displayName,
            avatarBitmap = null,
            photoUrl = peerProfile.photoUrl,
            avatarData = peerProfile.avatarData,
            isDev = peerProfile.isDev,
            size = 28.dp,
            ringWidth = 1.5.dp,
            fontSize = 10.sp
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier.fluidGlass(
                shape = RoundedCornerShape(
                    topStart = 20.dp,
                    topEnd = 20.dp,
                    bottomStart = 6.dp,
                    bottomEnd = 20.dp
                ),
                shadowElevation = 3.dp,
                cornerRadiusDp = 20.dp
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dotColors = listOf(MelCyan, MelViolet, MelPink)
                dotOffsets.forEachIndexed { idx, offsetY ->
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .graphicsLayer { translationY = offsetY.dp.toPx() }
                            .clip(CircleShape)
                            .background(dotColors[idx])
                    )
                }
            }
        }
    }
}

@Composable
private fun MelAiReadReceiptTicks(
    isPending: Boolean,
    isReadByPeer: Boolean,
    mutedColor: Color
) {
    if (isReadByPeer) {
        // Double glowing MelAI gradient ticks (dibaca oleh penerima)
        Canvas(modifier = Modifier.size(width = 20.dp, height = 13.dp)) {
            val w = size.width
            val h = size.height
            val gradient = Brush.linearGradient(
                colors = listOf(MelCyan, MelViolet, MelPink),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
            val tick1 = Path().apply {
                moveTo(w * 0.08f, h * 0.56f)
                lineTo(w * 0.30f, h * 0.80f)
                lineTo(w * 0.64f, h * 0.24f)
            }
            val tick2 = Path().apply {
                moveTo(w * 0.38f, h * 0.56f)
                lineTo(w * 0.58f, h * 0.80f)
                lineTo(w * 0.92f, h * 0.22f)
            }
            // Soft MelAI ambient glow behind the double checks
            drawPath(
                path = tick1,
                brush = gradient,
                alpha = 0.36f,
                style = Stroke(width = 4.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = tick2,
                brush = gradient,
                alpha = 0.36f,
                style = Stroke(width = 4.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Crisp glowing gradient stroke on top
            drawPath(
                path = tick1,
                brush = gradient,
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = tick2,
                brush = gradient,
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    } else if (isPending) {
        // Single gray tick while sending
        Canvas(modifier = Modifier.size(width = 12.dp, height = 12.dp)) {
            val w = size.width
            val h = size.height
            val tick = Path().apply {
                moveTo(w * 0.14f, h * 0.56f)
                lineTo(w * 0.42f, h * 0.82f)
                lineTo(w * 0.88f, h * 0.22f)
            }
            drawPath(
                path = tick,
                color = mutedColor.copy(alpha = 0.65f),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    } else {
        // Double gray ticks (terkirim, belum dibuka / di luar aplikasi / di recent apps)
        Canvas(modifier = Modifier.size(width = 18.dp, height = 12.dp)) {
            val w = size.width
            val h = size.height
            val c = mutedColor.copy(alpha = 0.72f)
            val tick1 = Path().apply {
                moveTo(w * 0.08f, h * 0.56f)
                lineTo(w * 0.30f, h * 0.82f)
                lineTo(w * 0.64f, h * 0.22f)
            }
            val tick2 = Path().apply {
                moveTo(w * 0.38f, h * 0.56f)
                lineTo(w * 0.58f, h * 0.82f)
                lineTo(w * 0.92f, h * 0.22f)
            }
            drawPath(
                path = tick1,
                color = c,
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = tick2,
                color = c,
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
private fun DmMessageBubble(
    message: DmMessageDoc,
    isMine: Boolean,
    isPending: Boolean,
    isReadByPeer: Boolean,
    isLoadingVideo: Boolean,
    isSkillInstalled: Boolean,
    onInstallSkill: () -> Unit,
    onOpenImage: (String) -> Unit,
    onOpenVideo: (DmMessageDoc) -> Unit
) {
    val colors = MelTheme.colors
    val timeLabel = remember(message.createdAt, message.seq) {
        val ms = message.createdAt?.toDate()?.time ?: message.seq
        formatTimeShort(ms)
    }
    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isMine) 20.dp else 6.dp,
        bottomEnd = if (isMine) 6.dp else 20.dp
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 285.dp)
        ) {
            when {
                message.messageType == "image" && message.mediaData.isNotBlank() -> {
                    val bmp = remember(message.mediaData) {
                        ProfileMediaStore.decodeBase64Bitmap(message.mediaData)
                    }
                    Box(
                        modifier = Modifier.fluidGlass(
                            shape = bubbleShape,
                            selected = isMine,
                            accentTint = if (isMine) MelCyan else null,
                            shadowElevation = 4.dp,
                            cornerRadiusDp = 20.dp
                        )
                    ) {
                        Column(modifier = Modifier.padding(6.dp)) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Foto pesan",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 140.dp, max = 260.dp)
                                        .aspectRatio(
                                            (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat())
                                                .coerceIn(0.75f, 1.5f)
                                        )
                                        .clip(RoundedCornerShape(15.dp))
                                        .clickable { onOpenImage(message.mediaData) }
                                )
                            }
                            if (message.text.isNotBlank()) {
                                Text(
                                    text = message.text,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                message.messageType == "video" && message.mediaData.isNotBlank() -> {
                    val posterBmp = remember(message.mediaThumbData) {
                        ProfileMediaStore.decodeBase64Bitmap(message.mediaThumbData)
                    }
                    Box(
                        modifier = Modifier.fluidGlass(
                            shape = bubbleShape,
                            selected = isMine,
                            accentTint = if (isMine) MelCyan else null,
                            shadowElevation = 4.dp,
                            cornerRadiusDp = 20.dp
                        )
                    ) {
                        Column(modifier = Modifier.padding(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(230.dp)
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(Color(0xFF10131C))
                                    .clickable { onOpenVideo(message) }
                            ) {
                                if (posterBmp != null) {
                                    Image(
                                        bitmap = posterBmp.asImageBitmap(),
                                        contentDescription = "Thumbnail video",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.25f))
                                )
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .align(Alignment.Center)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.55f))
                                        .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isLoadingVideo) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Canvas(modifier = Modifier.size(18.dp)) {
                                            val p = Path().apply {
                                                moveTo(size.width * 0.28f, size.height * 0.16f)
                                                lineTo(size.width * 0.86f, size.height * 0.50f)
                                                lineTo(size.width * 0.28f, size.height * 0.84f)
                                                close()
                                            }
                                            drawPath(p, color = Color.White)
                                        }
                                    }
                                }
                                if (message.mediaDurationMs > 0L) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.62f),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(8.dp)
                                    ) {
                                        Text(
                                            text = formatDurationMmSs(message.mediaDurationMs),
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.5.sp,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            if (message.text.isNotBlank()) {
                                Text(
                                    text = message.text,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                message.messageType == "skill" && message.skillSlug.isNotBlank() -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isMine) colors.accentSolid.copy(alpha = 0.08f) else colors.bgHover,
                        modifier = Modifier.border(1.dp, colors.borderHairline, RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = MelIcons.SkillDoc,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Keahlian Agent",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = colors.textMuted
                                )
                            }
                            Text(
                                text = message.skillTitle.ifBlank { message.skillSlug },
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "@${message.skillSlug}",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = colors.textSecondary
                            )
                            if (message.skillDescription.isNotBlank()) {
                                Text(
                                    text = message.skillDescription,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.5.sp,
                                    color = colors.textSecondary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!isMine && message.skillInstructions.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Button(
                                    onClick = onInstallSkill,
                                    enabled = !isSkillInstalled,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentSolid,
                                        contentColor = colors.textInverse,
                                        disabledContainerColor = colors.bgActive,
                                        disabledContentColor = colors.textMuted
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isSkillInstalled) "Sudah terpasang" else "Pasang ke Tools",
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    Box(
                        modifier = Modifier.fluidGlass(
                            shape = bubbleShape,
                            selected = isMine,
                            accentTint = if (isMine) MelCyan else null,
                            shadowElevation = 3.dp,
                            cornerRadiusDp = 20.dp
                        )
                    ) {
                        Text(
                            text = message.text,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Text(
                    text = timeLabel,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.5.sp,
                    color = colors.textMuted
                )
                if (isMine) {
                    MelAiReadReceiptTicks(
                        isPending = isPending,
                        isReadByPeer = isReadByPeer,
                        mutedColor = colors.textMuted
                    )
                }
            }
        }
    }
}
