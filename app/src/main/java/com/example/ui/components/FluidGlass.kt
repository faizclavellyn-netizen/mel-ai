package com.example.ui.components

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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MelTheme

/**
 * Optical Liquid Glass modifier inspired by convex glass lenses:
 * - Translucent smoky/frosted body with subtle inner caustic bounce glow
 * - Double-beveled bezel (outer soft rim + crisp inner Fresnel specular edge)
 * - Curved top specular crescent sheen
 * - Whisper-thin prismatic chromatic dispersion rim (cyan / violet / amber / rose)
 *   on selected / lens surfaces.
 */
@Composable
fun Modifier.fluidGlass(
    shape: Shape = CircleShape,
    selected: Boolean = false,
    accentTint: Color? = null,
    overDarkMedia: Boolean = false,
    frostedOverlay: Boolean = false,
    chromaticRim: Boolean = selected,
    @Suppress("UNUSED_PARAMETER") shadowElevation: Dp = 0.dp,
    cornerRadiusDp: Dp = 999.dp
): Modifier {
    val isDark = MelTheme.colors.isDark
    val density = LocalDensity.current

    val fillBrush = when {
        overDarkMedia -> Brush.verticalGradient(
            colors = if (selected) {
                listOf(Color.White.copy(alpha = 0.24f), Color.Black.copy(alpha = 0.34f))
            } else {
                listOf(Color.White.copy(alpha = 0.14f), Color.Black.copy(alpha = 0.26f))
            }
        )
        frostedOverlay && isDark -> Brush.verticalGradient(
            colors = if (selected) {
                listOf(Color(0xFF282C3A).copy(alpha = 0.90f), Color(0xFF141722).copy(alpha = 0.86f))
            } else {
                listOf(Color(0xFF1E212E).copy(alpha = 0.86f), Color(0xFF10121A).copy(alpha = 0.82f))
            }
        )
        frostedOverlay -> Brush.verticalGradient(
            colors = if (selected) {
                listOf(Color.White.copy(alpha = 0.95f), Color(0xFFEEF3FC).copy(alpha = 0.88f))
            } else {
                listOf(Color.White.copy(alpha = 0.88f), Color(0xFFECF1FA).copy(alpha = 0.80f))
            }
        )
        isDark -> Brush.verticalGradient(
            colors = if (selected) {
                listOf(Color.White.copy(alpha = 0.20f), Color(0xFF0E1018).copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f))
            } else {
                listOf(Color.White.copy(alpha = 0.11f), Color(0xFF0C0E14).copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f))
            }
        )
        else -> Brush.verticalGradient(
            colors = if (selected) {
                listOf(Color.White.copy(alpha = 0.90f), Color(0xFFF1F5FD).copy(alpha = 0.64f), Color.White.copy(alpha = 0.78f))
            } else {
                listOf(Color.White.copy(alpha = 0.68f), Color(0xFFEEF2FA).copy(alpha = 0.42f), Color.White.copy(alpha = 0.52f))
            }
        )
    }

    val strokeWidthPx = with(density) { (if (selected) 1.4.dp else 1.1.dp).toPx() }
    val outerBezelColor = when {
        overDarkMedia -> Color.Black.copy(alpha = 0.28f)
        isDark -> Color.Black.copy(alpha = 0.42f)
        else -> Color.Black.copy(alpha = if (selected) 0.16f else 0.11f)
    }

    val topLeftAlpha = when {
        overDarkMedia -> if (selected) 0.96f else 0.82f
        isDark -> if (selected) 0.94f else 0.74f
        else -> if (selected) 1.00f else 0.90f
    }
    val bottomRightAlpha = when {
        overDarkMedia -> if (selected) 0.86f else 0.70f
        isDark -> if (selected) 0.76f else 0.56f
        else -> if (selected) 0.92f else 0.80f
    }
    val midAlpha = when {
        overDarkMedia -> 0.16f
        isDark -> if (selected) 0.18f else 0.11f
        else -> 0.20f
    }

    return this
        .clip(shape)
        .background(fillBrush, shape)
        .drawWithContent {
            val w = size.width
            val h = size.height
            val inset = strokeWidthPx / 2f
            val arcW = (w - strokeWidthPx).coerceAtLeast(1f)
            val arcH = (h - strokeWidthPx).coerceAtLeast(1f)
            val isPill = shape == CircleShape || cornerRadiusDp >= 900.dp
            val resolvedRadius = if (isPill) {
                minOf(arcW, arcH) / 2f
            } else {
                minOf(with(density) { cornerRadiusDp.toPx() }, minOf(arcW, arcH) / 2f)
            }

            // Internal optical caustic tint wash (matches active colored bubbles in reference Image 2)
            if (accentTint != null && selected) {
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentTint.copy(alpha = if (isDark) 0.26f else 0.18f),
                            accentTint.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, h * 0.82f),
                        radius = maxOf(w, h) * 0.75f
                    ),
                    cornerRadius = CornerRadius(resolvedRadius, resolvedRadius)
                )
            }

            // Soft convex top glass sheen before foreground content so text/icons stay crisp
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.00f to Color.White.copy(alpha = if (isDark) (if (selected) 0.20f else 0.11f) else (if (selected) 0.55f else 0.34f)),
                    0.46f to Color.White.copy(alpha = 0.02f),
                    1.00f to Color.Transparent,
                    startY = 0f,
                    endY = h * 0.56f
                ),
                topLeft = Offset(inset, inset),
                size = Size(arcW, (arcH * 0.56f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(resolvedRadius, resolvedRadius)
            )

            // Bottom inner caustic bounce light
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.00f to Color.Transparent,
                    1.00f to (accentTint ?: Color.White).copy(
                        alpha = if (isDark) (if (selected) 0.18f else 0.07f) else (if (selected) 0.28f else 0.16f)
                    ),
                    startY = h * 0.62f,
                    endY = h
                ),
                cornerRadius = CornerRadius(resolvedRadius, resolvedRadius)
            )

            drawContent()

            // Outer micro-bevel backing for true 3D glass depth on both dark & light themes
            drawRoundRect(
                color = outerBezelColor,
                topLeft = Offset(0.5f, 0.5f),
                size = Size((w - 1f).coerceAtLeast(1f), (h - 1f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(resolvedRadius, resolvedRadius),
                style = Stroke(width = if (isDark) 1.0f else 1.5f)
            )

            // Subtle prismatic chromatic dispersion edge (inspired by reference Image 1)
            if (chromaticRim && !overDarkMedia) {
                val chromaAlpha = if (isDark) (if (selected) 0.55f else 0.28f) else (if (selected) 0.38f else 0.20f)
                val chromaBrush = Brush.linearGradient(
                    0.00f to Color(0xFF38BDF8).copy(alpha = chromaAlpha),
                    0.28f to Color(0xFFA78BFA).copy(alpha = chromaAlpha * 0.8f),
                    0.52f to Color.White.copy(alpha = chromaAlpha * 0.25f),
                    0.76f to Color(0xFFF59E0B).copy(alpha = chromaAlpha * 0.72f),
                    1.00f to Color(0xFFFB7185).copy(alpha = chromaAlpha * 0.85f),
                    start = Offset(0f, h * 0.1f),
                    end = Offset(w, h * 0.9f)
                )
                drawRoundRect(
                    brush = chromaBrush,
                    topLeft = Offset(inset + 0.6f, inset + 0.6f),
                    size = Size((arcW - 1.2f).coerceAtLeast(1f), (arcH - 1.2f).coerceAtLeast(1f)),
                    cornerRadius = CornerRadius(resolvedRadius, resolvedRadius),
                    style = Stroke(width = strokeWidthPx * 1.15f)
                )
            }

            // Crisp diagonal dual-arc Fresnel specular rim
            val rimBrush = Brush.linearGradient(
                0.00f to Color.White.copy(alpha = topLeftAlpha),
                0.24f to Color.White.copy(alpha = topLeftAlpha * 0.42f),
                0.50f to Color.White.copy(alpha = midAlpha),
                0.76f to (accentTint ?: Color.White).copy(alpha = bottomRightAlpha * 0.46f),
                1.00f to (accentTint ?: Color.White).copy(alpha = bottomRightAlpha),
                start = Offset(0f, 0f),
                end = Offset(w, h)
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

/**
 * Specialized Optical Liquid Glass modifier for chat input bars:
 * unified closed rim with soft dimmed ambient falloff (no harsh white cut-off).
 */
@Composable
fun Modifier.fluidGlassInputBar(
    cornerRadiusDp: Dp = 28.dp,
    focused: Boolean = false,
    accentTint: Color? = null
): Modifier {
    val isDark = MelTheme.colors.isDark
    val density = LocalDensity.current
    val shape = RoundedCornerShape(cornerRadiusDp)

    val fillBrush = if (isDark) {
        Brush.verticalGradient(
            colors = if (focused) {
                listOf(Color(0xFF202432).copy(alpha = 0.88f), Color(0xFF10131C).copy(alpha = 0.86f))
            } else {
                listOf(Color(0xFF1A1D27).copy(alpha = 0.84f), Color(0xFF0E1017).copy(alpha = 0.82f))
            }
        )
    } else {
        Brush.verticalGradient(
            colors = if (focused) {
                listOf(Color.White.copy(alpha = 0.94f), Color(0xFFF1F5FC).copy(alpha = 0.86f))
            } else {
                listOf(Color.White.copy(alpha = 0.86f), Color(0xFFEEF2FA).copy(alpha = 0.78f))
            }
        )
    }

    val strokePx = with(density) { (if (focused) 1.25.dp else 1.05.dp).toPx() }
    val rimTopColor = when {
        isDark -> if (focused) Color(0xFFD6E2F5).copy(alpha = 0.34f) else Color(0xFFD0D9E8).copy(alpha = 0.22f)
        else -> if (focused) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.78f)
    }
    val rimMidColor = when {
        isDark -> if (focused) Color(0xFF94A3B8).copy(alpha = 0.16f) else Color(0xFF94A3B8).copy(alpha = 0.11f)
        else -> if (focused) Color(0xFF64748B).copy(alpha = 0.16f) else Color(0xFF64748B).copy(alpha = 0.11f)
    }
    val rimBottomColor = when {
        isDark -> if (focused) Color(0xFF94A3B8).copy(alpha = 0.12f) else Color(0xFF64748B).copy(alpha = 0.09f)
        else -> if (focused) Color(0xFF475569).copy(alpha = 0.14f) else Color(0xFF475569).copy(alpha = 0.10f)
    }
    val outerSoftBezel = if (isDark) Color.Black.copy(alpha = 0.38f) else Color.Black.copy(alpha = 0.08f)

    return this
        .clip(shape)
        .background(fillBrush, shape)
        .drawWithContent {
            val inset = strokePx / 2f
            val w = size.width
            val h = size.height
            val r = minOf(with(density) { cornerRadiusDp.toPx() }, minOf(w, h) / 2f)
            val arcW = (w - strokePx).coerceAtLeast(1f)
            val arcH = (h - strokePx).coerceAtLeast(1f)

            // Soft interior ambient top wash that dissolves gently downward
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.00f to Color.White.copy(alpha = if (isDark) (if (focused) 0.08f else 0.05f) else 0.38f),
                    0.42f to Color.White.copy(alpha = 0.01f),
                    1.00f to Color.Transparent,
                    startY = 0f,
                    endY = h * 0.62f
                ),
                cornerRadius = CornerRadius(r, r)
            )

            // Subtle bottom inner bounce light to keep bottom edge grounded & enclosed
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.00f to Color.Transparent,
                    1.00f to (accentTint ?: if (isDark) Color(0xFF94A3B8) else Color.White).copy(
                        alpha = if (isDark) (if (focused) 0.09f else 0.05f) else 0.22f
                    ),
                    startY = h * 0.65f,
                    endY = h
                ),
                cornerRadius = CornerRadius(r, r)
            )

            drawContent()

            // Outer soft bezel backing for cohesive depth around the entire pill
            drawRoundRect(
                color = outerSoftBezel,
                topLeft = Offset(0.5f, 0.5f),
                size = Size((w - 1f).coerceAtLeast(1f), (h - 1f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = if (isDark) 1.0f else 1.2f)
            )

            // Subtle diffused chromatic sheen that wraps softly when focused (never stark white)
            if (focused) {
                val tintA = (accentTint ?: Color(0xFF38BDF8)).copy(alpha = if (isDark) 0.30f else 0.24f)
                val tintB = (if (accentTint != null) Color(0xFF38BDF8) else Color(0xFFA78BFA))
                    .copy(alpha = if (isDark) 0.22f else 0.18f)
                val tintC = (if (accentTint != null) accentTint else Color(0xFFFB7185))
                    .copy(alpha = if (isDark) 0.18f else 0.15f)
                val focusHaloBrush = Brush.linearGradient(
                    0.00f to tintA,
                    0.38f to tintB,
                    0.72f to tintC,
                    1.00f to rimBottomColor,
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
                drawRoundRect(
                    brush = focusHaloBrush,
                    topLeft = Offset(inset, inset),
                    size = Size(arcW, arcH),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = strokePx * 1.9f)
                )
            }

            // Unified closed vertical-fade rim: gently luminous on top, smoothly dimmed & closed at sides/bottom
            val unifiedRimBrush = Brush.verticalGradient(
                0.00f to rimTopColor,
                0.28f to rimTopColor.copy(alpha = rimTopColor.alpha * 0.65f),
                0.62f to rimMidColor,
                1.00f to rimBottomColor,
                startY = 0f,
                endY = h
            )
            drawRoundRect(
                brush = unifiedRimBrush,
                topLeft = Offset(inset, inset),
                size = Size(arcW, arcH),
                cornerRadius = CornerRadius(r, r),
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
    chromaticRim: Boolean = selected,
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
        chromaticRim = chromaticRim,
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
    chromaticRim: Boolean = selected,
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
        chromaticRim = chromaticRim,
        shadowElevation = shadowElevation,
        cornerRadiusDp = cornerRadius
    )
    val finalMod = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        baseMod
            .minimumInteractiveComponentSize()
            .clickable(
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
                    chromaticRim = selected,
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
