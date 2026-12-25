package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelTheme
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

data class LiquidGlassSegment(
    val label: String,
    val icon: ImageVector? = null,
    val badgeCount: Int = 0,
    val badgeColor: Color = Color(0xFF8B5CF6),
    val accentTint: Color? = null,
    val testTag: String? = null
)

/**
 * Draggable optical Liquid Glass segmented pill bar inspired by convex glass camera lenses:
 * - Users can either DRAG the glass lens smoothly across options OR tap any segment directly.
 * - While dragging, the lens stretches slightly with velocity and reveals a crisp prismatic
 *   chromatic dispersion rim (cyan / violet / amber / rose).
 * - Fires subtle haptic ticks when crossing segment boundaries.
 */
@Composable
fun LiquidGlassDraggablePill(
    segments: List<LiquidGlassSegment>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    fontSize: TextUnit = 12.sp,
    trackPadding: Dp = 3.dp
) {
    if (segments.isEmpty()) return
    val count = segments.size
    val safeSelected = selectedIndex.coerceIn(0, count - 1)
    val colors = MelTheme.colors
    val isDark = colors.isDark
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val animIndex = remember { Animatable(safeSelected.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var lastHapticIdx by remember { mutableIntStateOf(safeSelected) }
    var dragVelocityBoost by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(safeSelected, isDragging) {
        if (!isDragging) {
            animIndex.animateTo(
                targetValue = safeSelected.toFloat(),
                animationSpec = spring(dampingRatio = 0.70f, stiffness = 380f)
            )
        }
    }

    val lensBoost by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
        label = "lens_drag_boost"
    )
    val stretchFactor by animateFloatAsState(
        targetValue = if (isDragging) (1f + dragVelocityBoost.coerceIn(0f, 0.08f)) else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 480f),
        label = "lens_stretch"
    )
    val squashY by animateFloatAsState(
        targetValue = if (isDragging) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 480f),
        label = "lens_squash_y"
    )

    val activeAccent = segments.getOrNull(
        animIndex.value.roundToInt().coerceIn(0, count - 1)
    )?.accentTint

    BoxWithConstraints(
        modifier = modifier
            .height(height)
            .fluidGlass(
                shape = CircleShape,
                selected = false,
                chromaticRim = false,
                cornerRadiusDp = 999.dp
            )
            .padding(trackPadding)
            .pointerInput(count) {
                val segWidthPx = (size.width / count.toFloat()).coerceAtLeast(1f)
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        isDragging = true
                        val target = (startOffset.x / segWidthPx - 0.5f).coerceIn(0f, (count - 1).toFloat())
                        scope.launch { animIndex.snapTo(target) }
                        val idx = target.roundToInt().coerceIn(0, count - 1)
                        lastHapticIdx = idx
                    },
                    onDragEnd = {
                        val finalIdx = animIndex.value.roundToInt().coerceIn(0, count - 1)
                        isDragging = false
                        dragVelocityBoost = 0f
                        if (finalIdx != safeSelected) {
                            onSelect(finalIdx)
                        }
                        scope.launch {
                            animIndex.animateTo(
                                targetValue = finalIdx.toFloat(),
                                animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f)
                            )
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        dragVelocityBoost = 0f
                        scope.launch {
                            animIndex.animateTo(
                                targetValue = safeSelected.toFloat(),
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f)
                            )
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragVelocityBoost = (abs(dragAmount) / 36f).coerceIn(0f, 0.08f)
                        val next = (animIndex.value + dragAmount / segWidthPx)
                            .coerceIn(0f, (count - 1).toFloat())
                        scope.launch { animIndex.snapTo(next) }
                        val hoveredIdx = next.roundToInt().coerceIn(0, count - 1)
                        if (hoveredIdx != lastHapticIdx) {
                            lastHapticIdx = hoveredIdx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                )
            }
    ) {
        val innerWidthPx = with(density) { maxWidth.toPx() }
        val segWidthDp = maxWidth / count.toFloat()
        val thumbOffsetPx = (innerWidthPx / count.toFloat()) * animIndex.value

        // Optical sliding Liquid Glass lens thumb
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffsetPx.roundToInt(), 0) }
                .width(segWidthDp)
                .fillMaxHeight()
                .graphicsLayer {
                    scaleX = stretchFactor + lensBoost * 0.03f
                    scaleY = squashY + lensBoost * 0.04f
                }
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = if (isDark) {
                            listOf(
                                Color.White.copy(alpha = 0.24f + lensBoost * 0.08f),
                                Color(0xFF141824).copy(alpha = 0.38f),
                                Color.White.copy(alpha = 0.10f + lensBoost * 0.05f)
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = 0.96f),
                                Color(0xFFEDF2FC).copy(alpha = 0.74f),
                                Color.White.copy(alpha = 0.88f)
                            )
                        }
                    ),
                    CircleShape
                )
                .drawWithContent {
                    val w = size.width
                    val h = size.height
                    val strokePx = 1.45.dp.toPx()
                    val inset = strokePx / 2f
                    val r = minOf(w, h) / 2f

                    // Subtle accent caustic inside the lens
                    if (activeAccent != null) {
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    activeAccent.copy(alpha = if (isDark) 0.28f else 0.18f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.5f, h * 0.78f),
                                radius = maxOf(w, h) * 0.72f
                            ),
                            cornerRadius = CornerRadius(r, r)
                        )
                    }

                    // Top optical meniscus glint
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (isDark) 0.28f else 0.70f),
                            1f to Color.Transparent,
                            startY = 0f,
                            endY = h * 0.48f
                        ),
                        topLeft = Offset(inset, inset),
                        size = Size((w - strokePx).coerceAtLeast(1f), (h * 0.48f).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius(r, r)
                    )

                    // Prismatic chromatic dispersion rim (intensifies smoothly while dragging!)
                    val chromaAlpha = (if (isDark) 0.52f else 0.36f) + lensBoost * 0.36f
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            0.00f to Color(0xFF22D3EE).copy(alpha = chromaAlpha),
                            0.28f to Color(0xFFA78BFA).copy(alpha = chromaAlpha * 0.86f),
                            0.52f to Color.White.copy(alpha = 0.22f),
                            0.74f to Color(0xFFF59E0B).copy(alpha = chromaAlpha * 0.82f),
                            1.00f to Color(0xFFFB7185).copy(alpha = chromaAlpha * 0.90f),
                            start = Offset(0f, 0f),
                            end = Offset(w, h)
                        ),
                        topLeft = Offset(inset, inset),
                        size = Size((w - strokePx).coerceAtLeast(1f), (h - strokePx).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = strokePx * (1f + lensBoost * 0.35f))
                    )

                    // Crisp dual-arc white Fresnel specular highlight over dispersion edge
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            0.00f to Color.White.copy(alpha = if (isDark) 0.92f else 1.0f),
                            0.30f to Color.White.copy(alpha = 0.16f),
                            0.70f to Color.White.copy(alpha = 0.14f),
                            1.00f to Color.White.copy(alpha = if (isDark) 0.78f else 0.92f),
                            start = Offset(0f, 0f),
                            end = Offset(w, h)
                        ),
                        topLeft = Offset(inset, inset),
                        size = Size((w - strokePx).coerceAtLeast(1f), (h - strokePx).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = 1.15.dp.toPx())
                    )
                    drawContent()
                }
        )

        // Foreground labels & icons
        Row(modifier = Modifier.fillMaxSize()) {
            val activePos = animIndex.value
            segments.forEachIndexed { idx, seg ->
                val proximity = (1f - abs(activePos - idx)).coerceIn(0f, 1f)
                val tint by animateColorAsState(
                    targetValue = if (proximity > 0.5f) colors.textPrimary else colors.textMuted,
                    animationSpec = tween(160),
                    label = "seg_tint_$idx"
                )
                val isSelected = idx == safeSelected
                val tagMod = if (seg.testTag != null) Modifier.testTag(seg.testTag) else Modifier
                val interactionSource = remember { MutableInteractionSource() }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {
                                if (idx != safeSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(idx)
                                }
                            }
                        )
                        .then(tagMod)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (seg.icon != null) {
                        Icon(
                            imageVector = seg.icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(14.5.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = seg.label,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = fontSize,
                        fontWeight = if (isSelected || proximity > 0.5f) FontWeight.SemiBold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (seg.badgeCount > 0) {
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(seg.badgeColor)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = if (seg.badgeCount > 99) "99+" else seg.badgeCount.toString(),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
