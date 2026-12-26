package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AgentSkillDoc
import com.example.data.AppMode
import com.example.data.MelModelMode
import com.example.data.PendingAttachment
import com.example.data.applyMentionReplacement
import com.example.data.detectActiveMentionQuery
import com.example.ui.theme.AgentCyan
import com.example.ui.theme.AgentOrange
import com.example.ui.theme.AgentSky
import com.example.ui.theme.AgentTeal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun ComposerDock(
    inputText: String,
    appMode: AppMode,
    modelMode: MelModelMode,
    attachments: List<PendingAttachment>,
    isGenerating: Boolean,
    isRecordingVoice: Boolean,
    voiceLevel: Float = 0f,
    voiceStatusLabel: String = "Mendengarkan…",
    voicePartialText: String = "",
    onCancelVoice: () -> Unit = {},
    isProcessingAttachment: Boolean = false,
    attachmentStatusLabel: String = "",
    showModeSwitcher: Boolean = true,
    agentSkills: List<AgentSkillDoc> = emptyList(),
    onOpenCreateSkill: () -> Unit = {},
    onOpenTools: () -> Unit = {},
    onInputChange: (String) -> Unit,
    onModeChange: (AppMode) -> Unit,
    onModelChange: (MelModelMode) -> Unit,
    onPickCamera: () -> Unit,
    onPickGallery: () -> Unit,
    onPickFile: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onVoiceClick: () -> Unit,
    onSendOrStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    val isAgent = appMode == AppMode.AGENT
    var attachMenuOpen by remember { mutableStateOf(false) }
    var modelMenuOpen by remember { mutableStateOf(false) }
    var inputFocused by remember { mutableStateOf(false) }

    val activeMentionQuery = if (isAgent) detectActiveMentionQuery(inputText) else null
    val matchingMentionSkills = remember(agentSkills, activeMentionQuery) {
        val q = activeMentionQuery ?: return@remember emptyList()
        agentSkills.filter {
            q.isEmpty() ||
                it.slug.lowercase().contains(q) ||
                it.title.lowercase().contains(q)
        }.take(4)
    }
    val showPromptShortcut = activeMentionQuery != null && ("prompt".startsWith(activeMentionQuery) || activeMentionQuery.isEmpty())
    val showCreateShortcut = activeMentionQuery != null && ("buat".startsWith(activeMentionQuery) || "skill".startsWith(activeMentionQuery) || activeMentionQuery.isEmpty())
    val showMentionPopup = isAgent && activeMentionQuery != null && (showPromptShortcut || showCreateShortcut || matchingMentionSkills.isNotEmpty())

    val attachRotate by animateFloatAsState(if (attachMenuOpen) 45f else 0f, spring(dampingRatio = 0.65f), label = "attachRot")
    val modelChevronRotate by animateFloatAsState(if (modelMenuOpen) 180f else 0f, spring(dampingRatio = 0.65f), label = "modelChev")
    val focusGlowBoost by animateFloatAsState(if (inputFocused) 1f else 0.88f, tween(260), label = "focusGlow")

    val infinite = rememberInfiniteTransition(label = "composerGlow")
    val glowPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4600, easing = LinearEasing), RepeatMode.Restart),
        label = "glowPhase"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.70f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glowPulse"
    )
    val voiceRingScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "voicePulse"
    )

    val colorAnim = tween<Color>(durationMillis = 480, easing = FastOutSlowInEasing)
    val glowStart by animateColorAsState(if (isAgent) AgentCyan else MelCyan, colorAnim, label = "g1")
    val glowMid by animateColorAsState(if (isAgent) AgentSky else Color(0xFFA77DFF), colorAnim, label = "g2")
    val glowEnd by animateColorAsState(if (isAgent) AgentOrange else Color(0xFFFF72B6), colorAnim, label = "g3")
    val sendGradStart by animateColorAsState(if (isAgent) AgentTeal else colors.accentSolid, colorAnim, label = "send1")
    val sendGradEnd by animateColorAsState(if (isAgent) AgentOrange else colors.accentSolid, colorAnim, label = "send2")
    val cursorColor by animateColorAsState(if (isAgent) AgentOrange else colors.textPrimary, colorAnim, label = "cursor")
    val composerBorderColor by animateColorAsState(
        targetValue = when {
            isAgent && inputFocused -> AgentOrange.copy(alpha = 0.55f)
            inputFocused -> colors.borderStrong
            else -> colors.borderHairline
        },
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "composerBorder"
    )

    val canSend = isGenerating || inputText.isNotBlank() || attachments.isNotEmpty()
    val hasHardwareBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Column(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Agent-only @mention / @prompt / @buat autocomplete popup
            AnimatedVisibility(
                visible = showMentionPopup,
                enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(150))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .fluidGlass(
                            shape = RoundedCornerShape(22.dp),
                            frostedOverlay = true,
                            cornerRadiusDp = 22.dp
                        )
                        .testTag("agent_mention_popup")
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp)) {
                        if (showCreateShortcut) {
                            MentionPopupRow(
                                icon = MelIcons.Plus,
                                iconTint = AgentOrange,
                                tagLabel = "@buat",
                                subtitle = "Buat keahlian khusus baru untuk Mel Agent",
                                onClick = {
                                    onInputChange(applyMentionReplacement(inputText, "").trimEnd())
                                    onOpenCreateSkill()
                                }
                            )
                        }
                        if (showPromptShortcut) {
                            MentionPopupRow(
                                icon = MelIcons.Tools,
                                iconTint = AgentCyan,
                                tagLabel = "@prompt",
                                subtitle = "Buka Tools atau terapkan instruksi terstruktur",
                                onClick = {
                                    onInputChange(applyMentionReplacement(inputText, "@prompt"))
                                }
                            )
                        }
                        matchingMentionSkills.forEach { skill ->
                            MentionPopupRow(
                                icon = MelIcons.SkillDoc,
                                iconTint = if (skill.enabled) AgentSky else colors.textMuted,
                                tagLabel = "@${skill.slug}",
                                subtitle = skill.description.ifBlank { skill.title },
                                onClick = {
                                    onInputChange(applyMentionReplacement(inputText, "@${skill.slug}"))
                                }
                            )
                        }
                        MentionPopupRow(
                            icon = MelIcons.Connector,
                            iconTint = colors.textSecondary,
                            tagLabel = "Tools",
                            subtitle = "Kelola konektor & daftar keahlian Agent",
                            onClick = {
                                onInputChange(applyMentionReplacement(inputText, "").trimEnd())
                                onOpenTools()
                            }
                        )
                    }
                }
            }

            // Live Voice Dictation Liquid Glass Pill
            AnimatedVisibility(
                visible = isRecordingVoice,
                enter = fadeIn(tween(160)) + expandVertically(tween(180)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
            ) {
                LiveVoicePill(
                    statusLabel = voiceStatusLabel.ifBlank { "Mendengarkan…" },
                    partialText = voicePartialText,
                    voiceLevel = voiceLevel,
                    onCancel = onCancelVoice,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            // Mode Switcher Pill: visible only before a conversation starts (Focus Mode)
            AnimatedVisibility(
                visible = showModeSwitcher,
                enter = fadeIn(tween(220)) + expandVertically(tween(240)),
                exit = fadeOut(tween(180)) + shrinkVertically(tween(220))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ModeSwitcherPill(
                        appMode = appMode,
                        onModeChange = onModeChange
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }

            // Composer Container: matchParentSize() glow Canvas so Box height == EXACTLY Surface height!
            Box(modifier = Modifier.fillMaxWidth()) {
                // Do NOT apply .alpha() on this blurred Canvas; opacity lives in gradient stops.
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(y = (-14).dp)
                        .then(
                            if (hasHardwareBlur) {
                                Modifier.blur(26.dp, BlurredEdgeTreatment.Unbounded)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    val w = size.width
                    val h = size.height
                    val drift = sin(glowPhase) * w * 0.06f
                    val drift2 = sin(glowPhase + 1.4f) * w * 0.045f
                    val masterOpacity = (
                        glowPulse *
                            focusGlowBoost *
                            if (colors.isDark) 0.72f else 0.86f
                        ).coerceIn(0f, 1f)
                    val base = masterOpacity * if (hasHardwareBlur) 0.96f else 0.54f
                    val scaleY = 0.62f + 0.14f * glowPulse

                    fun drawSoftPool(color: Color, cx: Float, cy: Float, radiusPx: Float, weight: Float) {
                        val a = (base * weight).coerceIn(0f, 1f)
                        scale(scaleX = 1.65f, scaleY = scaleY, pivot = Offset(cx, cy)) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    0.00f to color.copy(alpha = a),
                                    0.24f to color.copy(alpha = a * 0.74f),
                                    0.48f to color.copy(alpha = a * 0.36f),
                                    0.72f to color.copy(alpha = a * 0.13f),
                                    1.00f to Color.Transparent,
                                    center = Offset(cx, cy),
                                    radius = radiusPx
                                ),
                                center = Offset(cx, cy),
                                radius = radiusPx
                            )
                        }
                    }

                    val poolRadius = minOf(w * 0.28f, maxOf(h * 0.95f, 82.dp.toPx()))
                    val baseCy = h * 0.32f

                    drawSoftPool(glowStart, w * 0.22f + drift, baseCy + 4.dp.toPx(), poolRadius, 0.95f)
                    drawSoftPool(glowMid, w * 0.50f - drift2, baseCy - 4.dp.toPx(), poolRadius * 1.15f, 1.0f)
                    drawSoftPool(glowEnd, w * 0.78f - drift, baseCy + 4.dp.toPx(), poolRadius, 0.92f)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fluidGlassInputBar(
                            cornerRadiusDp = 28.dp,
                            focused = inputFocused,
                            accentTint = if (isAgent) AgentOrange else null
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 2.dp)
                    ) {
                        // Attachment Tray
                        if (attachments.isNotEmpty() || isProcessingAttachment) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isProcessingAttachment) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.bgHover,
                                        modifier = Modifier
                                            .border(1.dp, MelCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                            .testTag("attachment_loading_chip")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                                color = MelCyan
                                            )
                                            Text(
                                                text = attachmentStatusLabel.ifBlank { "Memproses lampiran…" },
                                                fontSize = 11.5.sp,
                                                fontFamily = PlusJakartaSansFontFamily,
                                                color = colors.textSecondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                attachments.forEach { att ->
                                    AttachmentChip(
                                        attachment = att,
                                        onRemove = { onRemoveAttachment(att.id) }
                                    )
                                }
                            }
                        }

                        // Expanding Text Input
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp)
                        ) {
                            if (inputText.isEmpty()) {
                                Text(
                                    text = if (isAgent) "Beri tugas untuk Mel Agent… (@ untuk Tools)" else "Tulis sesuatu untuk Mel",
                                    color = colors.textMuted,
                                    fontSize = 15.sp,
                                    fontFamily = PlusJakartaSansFontFamily
                                )
                            }
                            BasicTextField(
                                value = inputText,
                                onValueChange = onInputChange,
                                maxLines = 6,
                                textStyle = TextStyle(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    color = colors.textPrimary
                                ),
                                cursorBrush = SolidColor(cursorColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 26.dp)
                                    .onFocusChanged { inputFocused = it.isFocused }
                                    .testTag("composer_input")
                            )
                        }

                        // Toolbar Row: + & model flush left, mic & send flush right (no awkward dead gaps)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy((-6).dp)
                            ) {
                                // Attach Button + Rounded Dropdown Menu
                                Box {
                                    IconButton(
                                        onClick = { attachMenuOpen = true },
                                        modifier = Modifier.testTag("attach_button")
                                    ) {
                                        Icon(
                                            imageVector = MelIcons.Plus,
                                            contentDescription = "Lampirkan",
                                            tint = colors.textSecondary,
                                            modifier = Modifier
                                                .size(21.dp)
                                                .rotate(attachRotate)
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = attachMenuOpen,
                                        onDismissRequest = { attachMenuOpen = false },
                                        shape = RoundedCornerShape(22.dp),
                                        containerColor = colors.glassMenu,
                                        shadowElevation = 16.dp,
                                        tonalElevation = 0.dp,
                                        border = BorderStroke(1.dp, colors.borderHairline)
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "Kamera",
                                                    fontFamily = PlusJakartaSansFontFamily,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = colors.textPrimary
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    MelIcons.Camera,
                                                    contentDescription = null,
                                                    tint = colors.textSecondary,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            },
                                            onClick = {
                                                attachMenuOpen = false
                                                onPickCamera()
                                            },
                                            modifier = Modifier
                                                .padding(horizontal = 6.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "Gambar Galeri",
                                                    fontFamily = PlusJakartaSansFontFamily,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = colors.textPrimary
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    MelIcons.Gallery,
                                                    contentDescription = null,
                                                    tint = colors.textSecondary,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            },
                                            onClick = {
                                                attachMenuOpen = false
                                                onPickGallery()
                                            },
                                            modifier = Modifier
                                                .padding(horizontal = 6.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "File",
                                                    fontFamily = PlusJakartaSansFontFamily,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = colors.textPrimary
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    MelIcons.FileDoc,
                                                    contentDescription = null,
                                                    tint = colors.textSecondary,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            },
                                            onClick = {
                                                attachMenuOpen = false
                                                onPickFile()
                                            },
                                            modifier = Modifier
                                                .padding(horizontal = 6.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                    }
                                }

                                // Model Picker Fluid Glass Pill (locked to Mel 4.0 Quantum in Agent mode)
                                Box {
                                    FluidGlassPill(
                                        selected = !isAgent && modelMenuOpen,
                                        accentTint = if (isAgent) AgentOrange else MelCyan,
                                        compactVisual = true,
                                        shadowElevation = 3.dp,
                                        onClick = if (isAgent) null else ({ modelMenuOpen = true }),
                                        modifier = Modifier.testTag("model_picker_button")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 34.dp)
                                                .padding(horizontal = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = if (isAgent) MelModelMode.MEL_4_QUANTUM.displayName else modelMode.displayName,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.textPrimary,
                                                fontFamily = PlusJakartaSansFontFamily,
                                                maxLines = 1
                                            )
                                            if (!isAgent) {
                                                Icon(
                                                    imageVector = MelIcons.ChevronUp,
                                                    contentDescription = "Pilih model",
                                                    tint = colors.textSecondary,
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .rotate(modelChevronRotate)
                                                )
                                            }
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = !isAgent && modelMenuOpen,
                                        onDismissRequest = { modelMenuOpen = false },
                                        shape = RoundedCornerShape(22.dp),
                                        containerColor = colors.glassMenu,
                                        shadowElevation = 16.dp,
                                        tonalElevation = 0.dp,
                                        border = BorderStroke(1.dp, colors.borderHairline)
                                    ) {
                                        MelModelMode.entries.forEach { option ->
                                            val selected = option == modelMode
                                            val optIcon = when (option) {
                                                MelModelMode.MEL_4_QUANTUM -> MelIcons.Sparkle
                                                MelModelMode.MEL_35_QUANTUM -> MelIcons.Layers
                                                MelModelMode.MEL_3_LYRIA -> MelIcons.Bolt
                                            }
                                            DropdownMenuItem(
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = optIcon,
                                                        contentDescription = null,
                                                        tint = if (selected) colors.textPrimary else colors.textSecondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                text = {
                                                    Column {
                                                        Text(
                                                            text = option.displayName,
                                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                            fontSize = 13.5.sp,
                                                            fontFamily = PlusJakartaSansFontFamily,
                                                            color = colors.textPrimary
                                                        )
                                                        Text(
                                                            text = "${option.description} · -${option.creditCost} kredit",
                                                            fontSize = 11.5.sp,
                                                            fontFamily = PlusJakartaSansFontFamily,
                                                            color = colors.textMuted
                                                        )
                                                    }
                                                },
                                                trailingIcon = {
                                                    if (selected) {
                                                        Icon(
                                                            imageVector = MelIcons.Check,
                                                            contentDescription = "Terpilih",
                                                            tint = colors.textPrimary,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    modelMenuOpen = false
                                                    onModelChange(option)
                                                },
                                                modifier = Modifier
                                                    .padding(horizontal = 6.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(
                                                        if (selected) colors.bgHover else Color.Transparent,
                                                        RoundedCornerShape(14.dp)
                                                    )
                                            )
                                        }
                                    }
                                }
                            }

                            // Right Tools: Voice + Send/Stop tucked right next to each other
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy((-8).dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isRecordingVoice) {
                                        val dynamicScale = (voiceRingScale + voiceLevel * 0.28f).coerceAtMost(1.52f)
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .scale(dynamicScale)
                                                .clip(CircleShape)
                                                .background(MelPink.copy(alpha = (0.24f + voiceLevel * 0.22f).coerceAtMost(0.46f)))
                                        )
                                    }
                                    IconButton(
                                        onClick = onVoiceClick,
                                        modifier = Modifier.testTag("voice_button")
                                    ) {
                                        Icon(
                                            imageVector = MelIcons.Mic,
                                            contentDescription = if (isRecordingVoice) "Hentikan dikte" else "Dikte suara",
                                            tint = if (isRecordingVoice) MelPink else colors.textSecondary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = onSendOrStop,
                                    enabled = canSend,
                                    modifier = Modifier.testTag("send_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .alpha(if (canSend) 1f else 0.34f)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(listOf(sendGradStart, sendGradEnd))
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isGenerating) Icons.Rounded.Stop else Icons.Rounded.ArrowUpward,
                                            contentDescription = if (isGenerating) "Hentikan" else "Kirim pesan",
                                            tint = if (isAgent && canSend) Color.White else colors.textInverse,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = "©2028 MEL AI | RIZVERSE.ID",
                fontSize = 9.5.sp,
                color = colors.textMuted,
                letterSpacing = 0.4.sp,
                fontFamily = PlusJakartaSansFontFamily,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}

@Composable
private fun MentionPopupRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    tagLabel: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = MelTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(15.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tagLabel,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1
            )
            Text(
                text = subtitle,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 11.5.sp,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ModeSwitcherPill(
    appMode: AppMode,
    onModeChange: (AppMode) -> Unit
) {
    val isAgent = appMode == AppMode.AGENT
    val segments = remember {
        listOf(
            LiquidGlassSegment(
                label = "Percakapan",
                icon = MelIcons.ChatBubble,
                accentTint = MelCyan,
                testTag = "mode_chat_button"
            ),
            LiquidGlassSegment(
                label = "Agent",
                icon = MelIcons.Terminal,
                accentTint = AgentOrange,
                testTag = "mode_agent_button"
            )
        )
    }

    LiquidGlassDraggablePill(
        segments = segments,
        selectedIndex = if (isAgent) 1 else 0,
        onSelect = { idx ->
            onModeChange(if (idx == 1) AppMode.AGENT else AppMode.CHAT)
        },
        modifier = Modifier.width(256.dp),
        height = 44.dp,
        fontSize = 12.sp
    )
}

@Composable
private fun ModePillTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    activeTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    val tint by animateColorAsState(
        targetValue = if (selected) activeTint else colors.textMuted,
        animationSpec = tween(220),
        label = "tabTint"
    )
    Row(
        modifier = modifier
            .height(36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.5.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = tint,
            fontFamily = PlusJakartaSansFontFamily,
            maxLines = 1
        )
    }
}

@Composable
private fun AttachmentChip(
    attachment: PendingAttachment,
    onRemove: () -> Unit
) {
    val colors = MelTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.bgHover,
        modifier = Modifier.border(1.dp, colors.borderSubtle, RoundedCornerShape(10.dp))
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (attachment.imageBitmap != null) {
                Image(
                    bitmap = attachment.imageBitmap.asImageBitmap(),
                    contentDescription = attachment.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            } else {
                Icon(
                    imageVector = MelIcons.FileDoc,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = attachment.name,
                fontSize = 12.sp,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 120.dp)
            )
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = MelIcons.Close,
                    contentDescription = "Hapus lampiran",
                    tint = colors.textMuted,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveVoicePill(
    statusLabel: String,
    partialText: String,
    voiceLevel: Float,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    val infinite = rememberInfiniteTransition(label = "voiceBars")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase"
    )
    val clampedLevel = voiceLevel.coerceIn(0f, 1f)

    FluidGlassPill(
        selected = true,
        accentTint = MelPink,
        frostedOverlay = true,
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_voice_pill")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.height(22.dp)
            ) {
                val baseWeights = listOf(0.45f, 0.78f, 1.0f, 0.72f, 0.42f)
                baseWeights.forEachIndexed { idx, w ->
                    val wave = ((sin(wavePhase + idx * 0.9f) + 1f) * 0.5f)
                    val barHeight = (6f + (4f + clampedLevel * 12f) * w * (0.45f + 0.55f * wave)).dp
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(barHeight)
                            .clip(CircleShape)
                            .background(MelPink)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = statusLabel,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MelPink,
                    maxLines = 1
                )
                if (partialText.isNotBlank()) {
                    Text(
                        text = partialText,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 12.5.sp,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onCancel,
                modifier = Modifier.testTag("cancel_voice_button")
            ) {
                Icon(
                    imageVector = MelIcons.Close,
                    contentDescription = "Batalkan dikte suara",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

