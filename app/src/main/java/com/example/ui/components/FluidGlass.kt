package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MelTheme

/**
 * Clean translucent Fluid Liquid Glass modifier modeled after diagonal dual-arc
 * specular crystal rims: clear neutral frost fill with crisp bright glossy lines
 * along top-left and bottom-right edges fading softly through mid-edges.
 */
@Composable
fun Modifier.fluidGlass(
    shape: Shape = CircleShape,
    selected: Boolean = false,
    @Suppress("UNUSED_PARAMETER") accentTint: Color? = null,
    overDarkMedia: Boolean = false,
    frostedOverlay: Boolean = false,
    @Suppress("UNUSED_PARAMETER") shadowElevation: Dp = 0.dp,
    cornerRadiusDp: Dp = 999.dp
): Modifier {
    val isDark = MelTheme.colors.isDark
    val density = LocalDensity.current

    val fillBrush = when {
        overDarkMedia -> Brush.linearGradient(
            colors = if (selected) {
                listOf(Color.White.copy(alpha = 0.22f), Color.Black.copy(alpha = 0.36f))
            } else {
                listOf(Color.White.copy(alpha = 0.14f), Color.Black.copy(alpha = 0.24f))
            }
        )
        frostedOverlay && isDark -> Brush.verticalGradient(
            colors = if (selected) {
                listOf(Color(0xFF252834).copy(alpha = 0.90f), Color(0xFF141720).copy(alpha = 0.86f))
            } else {
                listOf(Color(0xFF1C1F2A).copy(alpha = 0.86f), Color(0xFF11131B).copy(alpha = 0.82f))
            }
        )
        frostedOverlay -> Brush.verticalGradient(
            colors = if (selected) {
                listOf(Color.White.copy(alpha = 0.94f), Color(0xFFF3F6FC).copy(alpha = 0.88f))
            } else {
                listOf(Color.White.copy(alpha = 0.88f), Color(0xFFF0F3FA).copy(alpha = 0.80f))
            }
        )
        isDark -> Brush.linearGradient(
            colors = if (selected) {
                listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.08f))
            } else {
                listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.04f))
            }
        )
        else -> Brush.linearGradient(
            colors = if (selected) {
                listOf(Color.White.copy(alpha = 0.82f), Color.White.copy(alpha = 0.60f))
            } else {
                listOf(Color.White.copy(alpha = 0.60f), Color.White.copy(alpha = 0.38f))
            }
        )
    }

    val strokeWidthPx = with(density) { (if (selected) 1.35.dp else 1.15.dp).toPx() }
    val subtleBackingColor = when {
        overDarkMedia -> Color.Black.copy(alpha = 0.20f)
        isDark -> Color.Black.copy(alpha = 0.22f)
        else -> Color.Black.copy(alpha = if (selected) 0.12f else 0.08f)
    }

    val topLeftAlpha = when {
        overDarkMedia -> if (selected) 0.96f else 0.86f
        isDark -> if (selected) 0.92f else 0.78f
        else -> if (selected) 0.98f else 0.92f
    }
    val bottomRightAlpha = when {
        overDarkMedia -> if (selected) 0.88f else 0.76f
        isDark -> if (selected) 0.80f else 0.66f
        else -> if (selected) 0.92f else 0.84f
    }
    val midAlpha = when {
        overDarkMedia -> 0.18f
        isDark -> if (selected) 0.20f else 0.13f
        else -> 0.22f
    }

    return this
        .clip(shape)
        .background(fillBrush, shape)
        .drawWithContent {
            drawContent()

            val inset = strokeWidthPx / 2f
            val arcW = (size.width - strokeWidthPx).coerceAtLeast(1f)
            val arcH = (size.height - strokeWidthPx).coerceAtLeast(1f)
            val isPill = shape == CircleShape || cornerRadiusDp >= 900.dp
            val resolvedRadius = if (isPill) {
                minOf(arcW, arcH) / 2f
            } else {
                minOf(with(density) { cornerRadiusDp.toPx() }, minOf(arcW, arcH) / 2f)
            }

            // Diagonal dual-arc specular crystal rim matching reference glass elements
            val rimBrush = Brush.linearGradient(
                0.00f to Color.White.copy(alpha = topLeftAlpha),
                0.24f to Color.White.copy(alpha = topLeftAlpha * 0.44f),
                0.50f to Color.White.copy(alpha = midAlpha),
                0.76f to Color.White.copy(alpha = bottomRightAlpha * 0.44f),
                1.00f to Color.White.copy(alpha = bottomRightAlpha),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )

            // Crisp micro-bevel outer backing so white specular rim stays legible on light surfaces too
            val outline = shape.createOutline(size, layoutDirection, this)
            when (outline) {
                is Outline.Rounded -> {
                    drawRoundRect(
                        color = subtleBackingColor,
                        topLeft = Offset(0.5f, 0.5f),
                        size = Size((size.width - 1f).coerceAtLeast(1f), (size.height - 1f).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius(resolvedRadius, resolvedRadius),
                        style = Stroke(width = if (isDark) 0.9f else 1.4f)
                    )
                    drawRoundRect(
                        brush = rimBrush,
                        topLeft = Offset(inset, inset),
                        size = Size(arcW, arcH),
                        cornerRadius = CornerRadius(resolvedRadius, resolvedRadius),
                        style = Stroke(width = strokeWidthPx)
                    )
                }
                else -> {
                    drawRoundRect(
                        color = subtleBackingColor,
                        topLeft = Offset(0.5f, 0.5f),
                        size = Size((size.width - 1f).coerceAtLeast(1f), (size.height - 1f).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius(resolvedRadius, resolvedRadius),
                        style = Stroke(width = if (isDark) 0.9f else 1.4f)
                    )
                    drawRoundRect(
                        brush = rimBrush,
                        topLeft = Offset(inset, inset),
                        size = Size(arcW, arcH),
                        cornerRadius = CornerRadius(resolvedRadius, resolvedRadius),
                        style = Stroke(width = strokeWidthPx)
                    )
                }
            }
        }
}

/**
 * Specialized 3D top-arch Fluid Glass modifier for chat input bars:
 * clean translucent frosted body with a thin crisp glossy highlight starting halfway up
 * the left side, sweeping across the full top edge, and fading out halfway down the right side.
 */
@Composable
fun Modifier.fluidGlassInputBar(
    cornerRadiusDp: Dp = 28.dp,
    focused: Boolean = false
): Modifier {
    val isDark = MelTheme.colors.isDark
    val density = LocalDensity.current
    val shape = RoundedCornerShape(cornerRadiusDp)

    val fillBrush = if (isDark) {
        Brush.verticalGradient(
            colors = if (focused) {
                listOf(Color(0xFF232630).copy(alpha = 0.80f), Color(0xFF14161D).copy(alpha = 0.72f))
            } else {
                listOf(Color(0xFF1C1F27).copy(alpha = 0.74f), Color(0xFF111319).copy(alpha = 0.66f))
            }
        )
    } else {
        Brush.verticalGradient(
            colors = if (focused) {
                listOf(Color.White.copy(alpha = 0.88f), Color.White.copy(alpha = 0.70f))
            } else {
                listOf(Color.White.copy(alpha = 0.76f), Color.White.copy(alpha = 0.58f))
            }
        )
    }

    val strokePx = with(density) { (if (focused) 1.5.dp else 1.25.dp).toPx() }
    val subtleBottomColor = if (isDark) {
        Color.White.copy(alpha = 0.06f)
    } else {
        Color.Black.copy(alpha = 0.09f)
    }
    val topArchPeakAlpha = when {
        isDark -> if (focused) 0.96f else 0.82f
        else -> if (focused) 1.00f else 0.92f
    }

    return this
        .clip(shape)
        .background(fillBrush, shape)
        .drawWithContent {
            drawContent()

            val inset = strokePx / 2f
            val w = size.width
            val h = size.height
            val r = minOf(with(density) { cornerRadiusDp.toPx() }, minOf(w, h) / 2f)

            // Whisper-thin neutral base outline so lower contour stays softly grounded in 3D
            drawRoundRect(
                color = subtleBottomColor,
                topLeft = Offset(inset, inset),
                size = Size((w - strokePx).coerceAtLeast(1f), (h - strokePx).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = 0.8.dp.toPx())
            )

            // Top-lit 3D glossy arch: left mid-edge -> top-left arc -> top edge -> top-right arc -> right mid-edge
            val startY = (h * 0.60f).coerceAtLeast(r + 2f)
            val archPath = Path().apply {
                moveTo(inset, startY)
                lineTo(inset, r)
                quadraticTo(inset, inset, r, inset)
                lineTo(w - r, inset)
                quadraticTo(w - inset, inset, w - inset, r)
                lineTo(w - inset, startY)
            }

            // Soft specular depth bloom directly under the thin 3D glossy top line
            val verticalFade = Brush.verticalGradient(
                0.00f to Color.White.copy(alpha = topArchPeakAlpha),
                0.28f to Color.White.copy(alpha = topArchPeakAlpha * 0.62f),
                0.56f to Color.White.copy(alpha = topArchPeakAlpha * 0.16f),
                1.00f to Color.Transparent,
                startY = 0f,
                endY = startY
            )
            drawPath(
                path = archPath,
                brush = verticalFade,
                alpha = if (isDark) 0.24f else 0.36f,
                style = Stroke(width = strokePx * 2.4f)
            )
            drawPath(
                path = archPath,
                brush = verticalFade,
                style = Stroke(width = strokePx)
            )
        }
}

@Composable
fun FluidGlassPill(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    accentTint: Color? = null,
    overDarkMedia: Boolean = false,
    frostedOverlay: Boolean = false,
    compactVisual: Boolean = false,
    shadowElevation: Dp = 0.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val visualMod = Modifier.fluidGlass(
        shape = CircleShape,
        selected = selected,
        accentTint = accentTint,
        overDarkMedia = overDarkMedia,
        frostedOverlay = frostedOverlay,
        shadowElevation = shadowElevation,
        cornerRadiusDp = 999.dp
    )

    if (onClick != null && compactVisual) {
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = visualMod.indication(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true)
                ),
                contentAlignment = Alignment.Center,
                content = content
            )
        }
    } else if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .then(visualMod)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center,
            content = content
        )
    } else {
        Box(
            modifier = modifier.then(visualMod),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
fun FluidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    selected: Boolean = false,
    accentTint: Color? = null,
    frostedOverlay: Boolean = false,
    shadowElevation: Dp = 0.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseMod = modifier.fluidGlass(
        shape = shape,
        selected = selected,
        accentTint = accentTint,
        frostedOverlay = frostedOverlay,
        shadowElevation = shadowElevation,
        cornerRadiusDp = cornerRadius
    )
    val finalMod = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        baseMod.clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            onClick = onClick
        )
    } else {
        baseMod
    }
    Box(modifier = finalMod, content = content)
}

@Composable
fun FluidGlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    visualSize: Dp = 40.dp,
    overDarkMedia: Boolean = false,
    selected: Boolean = false,
    accentTint: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 24.dp),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = visualSize, minHeight = visualSize)
                .fluidGlass(
                    shape = CircleShape,
                    selected = selected,
                    accentTint = accentTint,
                    overDarkMedia = overDarkMedia,
                    cornerRadiusDp = 999.dp
                ),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

fun broadcastCategoryConicColors(category: com.example.data.BroadcastCategory): List<Color> =
    when (category) {
        com.example.data.BroadcastCategory.UPDATE -> listOf(
            Color(0xFF06B6D4),
            Color(0xFF38BDF8),
            Color(0xFF6366F1),
            Color(0xFF14B8A6),
            Color(0xFF06B6D4)
        )
        com.example.data.BroadcastCategory.SERVER -> listOf(
            Color(0xFFF59E0B),
            Color(0xFFF97316),
            Color(0xFFEF4444),
            Color(0xFFFDE047),
            Color(0xFFF59E0B)
        )
        com.example.data.BroadcastCategory.INFO -> listOf(
            Color(0xFF8B5CF6),
            Color(0xFFC084FC),
            Color(0xFFEC4899),
            Color(0xFF818CF8),
            Color(0xFF8B5CF6)
        )
    }

/**
 * Pill with a slow-rotating conic (sweep) gradient edge, used for DEV notification categories
 * ("Pembaruan", "Status Server", "Info Owner") over a clean neutral inner surface.
 */
@Composable
fun RotatingConicBorderPill(
    gradientColors: List<Color>,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    borderWidth: Dp = 1.6.dp,
    rotationDurationMs: Int = 5800,
    compactVisual: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MelTheme.colors.isDark
    val infinite = rememberInfiniteTransition(label = "conicBorderPill")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = rotationDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "conicBorderAngle"
    )
    val innerFill = when {
        isDark -> if (selected) Color(0xFF1D2029) else Color(0xFF12141A)
        else -> if (selected) Color.White else Color(0xFFF8F9FC)
    }
    val sweepColors = remember(gradientColors) {
        if (gradientColors.size >= 2) gradientColors else listOf(Color.Cyan, Color.Magenta, Color.Cyan)
    }

    val pillVisual: @Composable (Modifier) -> Unit = { innerMod ->
        Box(
            modifier = innerMod
                .clip(CircleShape)
                .drawBehind {
                    val radius = maxOf(size.width, size.height) * 0.72f
                    rotate(degrees = angle, pivot = center) {
                        drawCircle(
                            brush = Brush.sweepGradient(colors = sweepColors, center = center),
                            radius = radius,
                            center = center
                        )
                    }
                }
                .padding(borderWidth)
                .clip(CircleShape)
                .background(innerFill, CircleShape),
            contentAlignment = Alignment.Center,
            content = content
        )
    }

    if (onClick != null && compactVisual) {
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            pillVisual(
                Modifier.indication(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true)
                )
            )
        }
    } else if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        pillVisual(
            modifier
                .minimumInteractiveComponentSize()
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = onClick
                )
        )
    } else {
        pillVisual(modifier)
    }
}
