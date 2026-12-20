package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AgentCyan
import com.example.ui.theme.AgentOrange
import com.example.ui.theme.AgentSky
import com.example.ui.theme.MelTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LiquidBackdrop(
    isAgentMode: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    val animSpec = tween<Color>(durationMillis = 550, easing = FastOutSlowInEasing)

    val targetOrb1 = when {
        isAgentMode && colors.isDark -> AgentCyan.copy(alpha = 0.14f)
        isAgentMode -> AgentCyan.copy(alpha = 0.34f)
        else -> colors.orb1
    }
    val targetOrb2 = when {
        isAgentMode && colors.isDark -> AgentSky.copy(alpha = 0.10f)
        isAgentMode -> AgentSky.copy(alpha = 0.26f)
        else -> colors.orb2
    }
    val targetOrb3 = when {
        isAgentMode && colors.isDark -> AgentOrange.copy(alpha = 0.13f)
        isAgentMode -> AgentOrange.copy(alpha = 0.30f)
        else -> colors.orb3
    }

    val orb1Color by animateColorAsState(targetOrb1, animSpec, label = "orb1")
    val orb2Color by animateColorAsState(targetOrb2, animSpec, label = "orb2")
    val orb3Color by animateColorAsState(targetOrb3, animSpec, label = "orb3")

    val infinite = rememberInfiniteTransition(label = "liquidOrbs")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbPhase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPage)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val maxDim = maxOf(w, h)

            // Smooth multi-stop radial orbs to prevent OLED gradient banding
            val c1 = Offset(
                x = w * (0.12f + 0.08f * sin(phase)),
                y = h * (0.08f + 0.06f * cos(phase * 0.9f))
            )
            val r1 = maxDim * 0.64f
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to orb1Color,
                    0.28f to orb1Color.copy(alpha = orb1Color.alpha * 0.72f),
                    0.56f to orb1Color.copy(alpha = orb1Color.alpha * 0.34f),
                    0.82f to orb1Color.copy(alpha = orb1Color.alpha * 0.09f),
                    1.0f to Color.Transparent,
                    center = c1,
                    radius = r1
                ),
                center = c1,
                radius = r1
            )

            val c2 = Offset(
                x = w * (0.88f + 0.09f * cos(phase * 0.85f)),
                y = h * (0.32f + 0.09f * sin(phase * 1.1f))
            )
            val r2 = maxDim * 0.60f
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to orb2Color,
                    0.28f to orb2Color.copy(alpha = orb2Color.alpha * 0.72f),
                    0.56f to orb2Color.copy(alpha = orb2Color.alpha * 0.34f),
                    0.82f to orb2Color.copy(alpha = orb2Color.alpha * 0.09f),
                    1.0f to Color.Transparent,
                    center = c2,
                    radius = r2
                ),
                center = c2,
                radius = r2
            )

            val c3 = Offset(
                x = w * (0.46f + 0.12f * sin(phase * 0.75f + 1.2f)),
                y = h * (0.90f + 0.08f * cos(phase * 0.95f))
            )
            val r3 = maxDim * 0.58f
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to orb3Color,
                    0.28f to orb3Color.copy(alpha = orb3Color.alpha * 0.72f),
                    0.56f to orb3Color.copy(alpha = orb3Color.alpha * 0.34f),
                    0.82f to orb3Color.copy(alpha = orb3Color.alpha * 0.09f),
                    1.0f to Color.Transparent,
                    center = c3,
                    radius = r3
                ),
                center = c3,
                radius = r3
            )
        }
    }
}
