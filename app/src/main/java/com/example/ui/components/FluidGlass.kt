package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet

/**
 * Fluid clear-glass ("kaca bening / air mantul") styling helper.
 * Produces a luminous translucent surface with top specular water glint,
 * delicate bottom bounce rim, and soft ambient shadow on both light & dark themes.
 */
@Composable
fun Modifier.fluidGlass(
    shape: Shape = CircleShape,
    selected: Boolean = false,
    accentTint: Color? = null,
    overDarkMedia: Boolean = false,
    shadowElevation: Dp = if (selected) 8.dp else 4.dp,
    cornerRadiusDp: Dp = 999.dp
): Modifier {
    val isDark = MelTheme.colors.isDark || overDarkMedia
    val baseFill = when {
        overDarkMedia -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.10f),
                MelCyan.copy(alpha = 0.08f)
            )
        )
        selected && accentTint != null -> Brush.linearGradient(
            colors = listOf(
                accentTint.copy(alpha = if (isDark) 0.30f else 0.20f),
                Color.White.copy(alpha = if (isDark) 0.14f else 0.72f),
                MelViolet.copy(alpha = if (isDark) 0.20f else 0.14f)
            )
        )
        selected -> Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.22f),
                    MelCyan.copy(alpha = 0.14f),
                    MelViolet.copy(alpha = 0.14f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.94f),
                    MelCyan.copy(alpha = 0.13f),
                    MelViolet.copy(alpha = 0.11f)
                )
            }
        )
        isDark -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.05f),
                Color(0xFFA5F3FC).copy(alpha = 0.06f)
            )
        )
        else -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.82f),
                Color(0xFFF3F8FF).copy(alpha = 0.56f),
                Color(0xFFF7F2FF).copy(alpha = 0.52f)
            )
        )
    }

    val rimBorder = when {
        overDarkMedia -> Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.72f),
            0.45f to Color.White.copy(alpha = 0.16f),
            1.0f to Color(0xFFB3F4FF).copy(alpha = 0.42f)
        )
        selected -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.78f else 1.0f),
                (accentTint ?: MelCyan).copy(alpha = if (isDark) 0.65f else 0.58f),
                MelPink.copy(alpha = if (isDark) 0.42f else 0.34f)
            )
        )
        isDark -> Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.46f),
            0.45f to Color.White.copy(alpha = 0.09f),
            1.0f to Color(0xFF99F6FF).copy(alpha = 0.24f)
        )
        else -> Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.98f),
            0.48f to Color(0xFFCBD5E1).copy(alpha = 0.42f),
            1.0f to Color(0xFFBAE6FD).copy(alpha = 0.65f)
        )
    }

    val ambientColor = if (isDark) Color.Black.copy(alpha = 0.45f) else Color(0xFF5A79B8).copy(alpha = 0.16f)
    val spotColor = if (isDark) Color.Black.copy(alpha = 0.55f) else Color(0xFF47649E).copy(alpha = 0.20f)
    val shimmerAlpha = if (isDark) 0.16f else 0.55f
    val bottomBounceAlpha = if (isDark) 0.10f else 0.26f

    return this
        .shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = ambientColor,
            spotColor = spotColor,
            clip = false
        )
        .clip(shape)
        .background(baseFill, shape)
        .drawWithContent {
            // Subtle inner top liquid reflection band
            val cornerPx = minOf(cornerRadiusDp.toPx(), size.height / 2f)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = shimmerAlpha),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.48f
                ),
                topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                size = Size(
                    width = (size.width - 2.dp.toPx()).coerceAtLeast(0f),
                    height = (size.height * 0.46f).coerceAtLeast(0f)
                ),
                cornerRadius = CornerRadius(cornerPx, cornerPx)
            )
            // Soft bottom bounce highlight ("pantulan air")
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        MelCyan.copy(alpha = bottomBounceAlpha * 0.45f)
                    ),
                    startY = size.height * 0.65f,
                    endY = size.height
                ),
                topLeft = Offset(2.dp.toPx(), size.height * 0.62f),
                size = Size(
                    width = (size.width - 4.dp.toPx()).coerceAtLeast(0f),
                    height = (size.height * 0.36f).coerceAtLeast(0f)
                ),
                cornerRadius = CornerRadius(cornerPx, cornerPx)
            )
            drawContent()
        }
        .border(
            width = if (selected) 1.25.dp else 1.dp,
            brush = rimBorder,
            shape = shape
        )
}

@Composable
fun FluidGlassPill(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    accentTint: Color? = null,
    overDarkMedia: Boolean = false,
    shadowElevation: Dp = if (selected) 7.dp else 3.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val clickMod = if (onClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .fluidGlass(
                shape = CircleShape,
                selected = selected,
                accentTint = accentTint,
                overDarkMedia = overDarkMedia,
                shadowElevation = shadowElevation,
                cornerRadiusDp = 999.dp
            )
            .clickable(onClick = onClick)
    } else {
        Modifier.fluidGlass(
            shape = CircleShape,
            selected = selected,
            accentTint = accentTint,
            overDarkMedia = overDarkMedia,
            shadowElevation = shadowElevation,
            cornerRadiusDp = 999.dp
        )
    }
    Box(
        modifier = modifier.then(clickMod),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun FluidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    selected: Boolean = false,
    accentTint: Color? = null,
    shadowElevation: Dp = 5.dp,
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
        baseMod.clickable(onClick = onClick)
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
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(onClick = onClick),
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
                    shadowElevation = 4.dp,
                    cornerRadiusDp = 999.dp
                ),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}
