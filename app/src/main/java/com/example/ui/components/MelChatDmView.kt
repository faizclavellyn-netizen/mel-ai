package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DmMessageDoc
import com.example.data.PublicProfileDoc
import com.example.ui.formatTimeShort
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelTheme
import com.example.ui.theme.PlusJakartaSansFontFamily

@Composable
fun MelChatDmView(
    myUid: String,
    peerProfile: PublicProfileDoc,
    isFollowingPeer: Boolean,
    isPeerBlocked: Boolean,
    messages: List<DmMessageDoc>,
    installedSkillSlugs: Set<String>,
    draftMessage: String,
    onDraftChange: (String) -> Unit,
    onSendMessage: () -> Unit,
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
    val listState = rememberLazyListState()
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPage)
            .imePadding()
    ) {
        // DM Top Bar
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

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = peerProfile.displayName.ifBlank { "Pengguna Mel" },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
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
                    Text(
                        text = "@${peerProfile.username.ifBlank { "meluser" }}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.5.sp,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("melchat_dm_more_button")
                ) {
                    Icon(
                        imageVector = MelIcons.MoreVertical,
                        contentDescription = "Opsi percakapan",
                        tint = colors.textSecondary,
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
                                text = if (isFollowingPeer) "Berhenti mengikuti" else "Ikuti pengguna",
                                fontFamily = PlusJakartaSansFontFamily,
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
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = colors.textPrimary
                        )
                        if (peerProfile.bio.isNotBlank()) {
                            Text(
                                text = peerProfile.bio,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 12.5.sp,
                                color = colors.textMuted
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == myUid
                DmMessageBubble(
                    message = msg,
                    isMine = isMine,
                    isSkillInstalled = msg.skillSlug.isNotBlank() && msg.skillSlug in installedSkillSlugs,
                    onInstallSkill = { onInstallSharedSkill(msg) }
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
                        fontWeight = FontWeight.Medium,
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
                FluidGlassCircleButton(
                    onClick = onOpenShareSkill,
                    visualSize = 42.dp,
                    modifier = Modifier.testTag("melchat_share_skill_button")
                ) {
                    Icon(
                        imageVector = MelIcons.Plus,
                        contentDescription = "Bagikan keahlian Agent",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fluidGlass(
                            shape = RoundedCornerShape(24.dp),
                            shadowElevation = 5.dp,
                            cornerRadiusDp = 24.dp
                        )
                        .padding(horizontal = 15.dp, vertical = 12.dp)
                ) {
                    if (draftMessage.isEmpty()) {
                        Text(
                            text = "Tulis pesan…",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 14.sp,
                            color = colors.textMuted
                        )
                    }
                    BasicTextField(
                        value = draftMessage,
                        onValueChange = { if (it.length <= 4000) onDraftChange(it) },
                        textStyle = TextStyle(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 14.sp,
                            color = colors.textPrimary
                        ),
                        cursorBrush = SolidColor(colors.textPrimary),
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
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
}

@Composable
private fun DmMessageBubble(
    message: DmMessageDoc,
    isMine: Boolean,
    isSkillInstalled: Boolean,
    onInstallSkill: () -> Unit
) {
    val colors = MelTheme.colors
    val timeLabel = remember(message.createdAt, message.seq) {
        val ms = message.createdAt?.toDate()?.time ?: message.seq
        formatTimeShort(ms)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 285.dp)
        ) {
            if (message.messageType == "skill" && message.skillSlug.isNotBlank()) {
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
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.5.sp,
                                color = colors.textMuted
                            )
                        }
                        Text(
                            text = message.skillTitle.ifBlank { message.skillSlug },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "@${message.skillSlug}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.5.sp,
                            color = colors.textSecondary
                        )
                        if (message.skillDescription.isNotBlank()) {
                            Text(
                                text = message.skillDescription,
                                fontFamily = PlusJakartaSansFontFamily,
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
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            } else {
                val bubbleShape = RoundedCornerShape(
                    topStart = 20.dp,
                    topEnd = 20.dp,
                    bottomStart = if (isMine) 20.dp else 6.dp,
                    bottomEnd = if (isMine) 6.dp else 20.dp
                )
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
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Text(
                text = timeLabel,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = colors.textMuted,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}
