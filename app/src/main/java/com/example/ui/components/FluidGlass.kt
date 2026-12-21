package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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
