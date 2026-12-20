package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AgentCyan
import com.example.ui.theme.AgentOrange
import com.example.ui.theme.AgentSky
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelViolet
import kotlinx.coroutines.launch

/**
 * One-UI radial shockwave expansion ring matching HTML `.fp-shock-ring` & `.fp-shock-echo`
 * whenever switching between Percakapan and Agent modes.
 */
@Composable
fun ModeShockwaveOverlay(
    isAgentMode: Boolean,
    modifier: Modifier = Modifier
) {
    var initialized by remember { mutableStateOf(false) }
    var lastWaveAgent by remember { mutableStateOf(isAgentMode) }
    val ringProgress = remember { Animatable(1f) }
    val echoProgress = remember { Animatable(1f) }

    LaunchedEffect(isAgentMode) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        lastWaveAgent = isAgentMode
        ringProgress.snapTo(0f)
        echoProgress.snapTo(0f)
        val ease = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
        launch {
            ringProgress.animateTo(1f, tween(durationMillis = 700, easing = ease))
        }
        launch {
            echoProgress.animateTo(1f, tween(durationMillis = 840, easing = ease))
        }
    }

    val p1 = ringProgress.value
    val p2 = echoProgress.value
    if (p1 >= 1f && p2 >= 1f) return

    val primaryRing = if (lastWaveAgent) AgentSky else MelViolet
    val accentGlow = if (lastWaveAgent) AgentOrange else MelPink
    val leadGlow = if (lastWaveAgent) AgentCyan else MelCyan

    Canvas(modifier = modifier.fillMaxSize()) {
        val origin = Offset(size.width / 2f, size.height * 0.78f)
        val maxRadius = maxOf(size.width, size.height) * 1.15f

        if (p2 < 1f) {
            val r2 = maxRadius * (0.04f + 0.96f * p2)
            val alpha2 = ((1f - p2) * 0.42f).coerceIn(0f, 1f)
            drawCircle(
                brush = Brush.radialGradient(
                    0.55f to Color.Transparent,
                    0.76f to accentGlow.copy(alpha = alpha2 * 0.72f),
                    0.92f to leadGlow.copy(alpha = alpha2 * 0.85f),
                    1.0f to Color.Transparent,
                    center = origin,
                    radius = r2
                ),
                radius = r2,
                center = origin
            )
        }

        if (p1 < 1f) {
            val r1 = maxRadius * (0.04f + 0.96f * p1)
            val alpha1 = ((1f - p1) * 0.82f).coerceIn(0f, 1f)
            drawCircle(
                color = primaryRing.copy(alpha = alpha1),
                radius = r1,
                center = origin,
                style = Stroke(width = (3.dp.toPx() * (1f - p1 * 0.5f)).coerceAtLeast(1f))
            )
            drawCircle(
                color = leadGlow.copy(alpha = alpha1 * 0.35f),
                radius = (r1 + 6.dp.toPx()).coerceAtLeast(1f),
                center = origin,
                style = Stroke(width = (10.dp.toPx() * (1f - p1 * 0.6f)).coerceAtLeast(1f))
            )
        }
    }
}
