package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MelTheme

/**
 * Clean neutral clear-glass ("kaca bening") surface modifier.
 * Deliberately free of bluish/colored gradients, inner white highlight boxes,
 * and translucent shadow bleed artifacts so pills and cards stay crisp and clean.
 */
@Composable
fun Modifier.fluidGlass(
    shape: Shape = CircleShape,
    selected: Boolean = false,
    @Suppress("UNUSED_PARAMETER") accentTint: Color? = null,
    overDarkMedia: Boolean = false,
    frostedOverlay: Boolean = false,
    @Suppress("UNUSED_PARAMETER") shadowElevation: Dp = 0.dp,
    @Suppress("UNUSED_PARAMETER") cornerRadiusDp: Dp = 999.dp
): Modifier {
    val isDark = MelTheme.colors.isDark

    val fillColor = when {
        overDarkMedia -> if (selected) {
            Color.Black.copy(alpha = 0.44f)
        } else {
            Color.Black.copy(alpha = 0.28f)
        }
        frostedOverlay && isDark -> if (selected) {
            Color(0xFF1A1B1F).copy(alpha = 0.88f)
        } else {
            Color(0xFF141518).copy(alpha = 0.80f)
        }
        frostedOverlay -> if (selected) {
            Color.White.copy(alpha = 0.94f)
        } else {
            Color.White.copy(alpha = 0.86f)
        }
        isDark -> if (selected) {
            Color.White.copy(alpha = 0.14f)
        } else {
            Color.White.copy(alpha = 0.06f)
        }
        else -> if (selected) {
            Color.White.copy(alpha = 0.94f)
        } else {
            Color.White.copy(alpha = 0.72f)
        }
    }

    val borderBrush: Brush = when {
        overDarkMedia -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (selected) 0.42f else 0.28f),
                Color.White.copy(alpha = if (selected) 0.20f else 0.12f)
            )
        )
        isDark -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (selected) 0.28f else 0.16f),
                Color.White.copy(alpha = if (selected) 0.12f else 0.07f)
            )
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                Color.Black.copy(alpha = if (selected) 0.14f else 0.09f),
                Color.Black.copy(alpha = if (selected) 0.09f else 0.06f)
            )
        )
    }

    return this
        .clip(shape)
        .background(fillColor, shape)
        .border(
            width = if (selected) 1.dp else 0.85.dp,
            brush = borderBrush,
            shape = shape
        )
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
    shadowElevation: Dp = 0.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseMod = modifier.fluidGlass(
        shape = shape,
        selected = selected,
        accentTint = accentTint,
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

