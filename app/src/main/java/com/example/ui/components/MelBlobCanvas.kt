package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.BlobMood
import com.example.ui.theme.AgentCyan
import com.example.ui.theme.AgentOrange
import com.example.ui.theme.AgentSky
import com.example.ui.theme.AgentWarmOrange
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelSoftPink
import com.example.ui.theme.MelViolet
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private fun buildOrganicCirclePath(
    baseRadius: Float,
    time: Float,
    morphAmp: Float,
    morphSpeed: Float
): Path {
    val path = Path()
    val points = 60
    for (i in 0..points) {
        val angle = (i.toFloat() / points) * (2f * PI.toFloat())
        val wave1 = sin(angle * 3f + time * morphSpeed) * (morphAmp * 0.55f)
        val wave2 = cos(angle * 2f - time * (morphSpeed * 0.8f)) * (morphAmp * 0.45f)
        val r = baseRadius + wave1 + wave2
        val x = cos(angle) * r
        val y = sin(angle) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun DrawScope.drawSparkleStar(
    center: Offset,
    radius: Float,
    color: Color,
    alpha: Float
) {
    if (alpha <= 0.02f) return
    val path = Path()
    for (i in 0 until 4) {
        val rot = (i * PI / 2.0).toFloat()
        val ox = center.x + cos(rot) * radius
        val oy = center.y + sin(rot) * radius
        val ix = center.x + cos(rot + (PI / 4.0).toFloat()) * (radius * 0.28f)
        val iy = center.y + sin(rot + (PI / 4.0).toFloat()) * (radius * 0.28f)
        if (i == 0) path.moveTo(ox, oy) else path.lineTo(ox, oy)
        path.lineTo(ix, iy)
    }
    path.close()
    drawPath(path, color = color.copy(alpha = alpha.coerceIn(0f, 1f)))
}

private fun DrawScope.drawHappyEyeArc(
    centerX: Float,
    centerY: Float,
    eyeWidth: Float,
    archHeight: Float,
    strokeWidth: Float
) {
    val p = Path().apply {
        moveTo(centerX - eyeWidth / 2f, centerY + archHeight * 0.35f)
        quadraticTo(centerX, centerY - archHeight, centerX + eyeWidth / 2f, centerY + archHeight * 0.35f)
    }
    drawPath(
        path = p,
        color = Color.White,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

@Composable
fun MelBlobCanvas(
    mood: BlobMood,
    isAgentMode: Boolean,
    isDarkMode: Boolean,
    size: Dp = 228.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var frameNanos by remember { mutableLongStateOf(0L) }
    var modeStartNanos by remember(mood) { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { nanos ->
                frameNanos = nanos
                if (modeStartNanos == 0L) modeStartNanos = nanos
            }
        }
    }

    LaunchedEffect(mood) {
        modeStartNanos = frameNanos
    }

    val colorAnim = tween<Color>(durationMillis = 480)
    val topColor by animateColorAsState(if (isAgentMode) AgentCyan else MelCyan, colorAnim, label = "blobTop")
    val midColor by animateColorAsState(if (isAgentMode) AgentSky else MelViolet, colorAnim, label = "blobMid")
    val botColor by animateColorAsState(if (isAgentMode) AgentOrange else MelPink, colorAnim, label = "blobBot")
    val glowColor by animateColorAsState(
        if (isAgentMode) AgentWarmOrange.copy(alpha = 0.42f) else MelSoftPink.copy(alpha = 0.42f),
        colorAnim,
        label = "blobGlow"
    )

    val interaction = remember { MutableInteractionSource() }
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Karakter Mel AI" }
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = (frameNanos / 1_000_000_000.0).toFloat()
            val elapsed = ((frameNanos - modeStartNanos).coerceAtLeast(0L) / 1_000_000.0).toFloat()
            val sf = minOf(this.size.width, this.size.height) / 260f

            val isThinking = mood == BlobMood.THINKING
            val isSpeaking = mood == BlobMood.SPEAKING
            val isHappy = mood == BlobMood.HAPPY

            val floatSpeed = when {
                isSpeaking -> 3.2f
                isThinking -> 2.8f
                else -> 1.6f
            }
            val floatAmp = when {
                isSpeaking -> 6f
                isThinking -> 7f
                else -> 5.2f
            }
            val morphSpeed = when {
                isSpeaking -> 5.0f
                isThinking -> 3.6f
                else -> 1.45f
            }
            val morphAmp = when {
                isSpeaking -> 4.8f
                isThinking -> 3.8f
                else -> 2.2f
            }
            val breathSpeed = when {
                isSpeaking -> 6.2f
                isHappy -> 3.6f
                else -> 2.0f
            }
            val breathAmp = when {
                isSpeaking -> 0.075f
                isHappy -> 0.055f
                else -> 0.036f
            }

            var jumpY = 0f
            var stretchX = 1f
            var stretchY = 1f
            var tiltDeg = 0f
            var happyBlend = 0f

            if (isHappy) {
                val dur = 2400f
                val fadeOut = if (elapsed > dur - 350f) (1f - (elapsed - (dur - 350f)) / 350f).coerceIn(0f, 1f) else 1f
                happyBlend = (elapsed / 160f).coerceIn(0f, 1f) * fadeOut
                when {
                    elapsed < 340f -> {
                        val arc = sin((elapsed / 340f) * PI.toFloat())
                        jumpY = -20f * arc
                        stretchX = 1f - 0.1f * arc
                        stretchY = 1f + 0.12f * arc
                    }
                    elapsed < 660f -> {
                        val arc = sin(((elapsed - 340f) / 320f) * PI.toFloat())
                        jumpY = -14f * arc
                        stretchX = 1f - 0.07f * arc
                        stretchY = 1f + 0.09f * arc
                    }
                    else -> {
                        val wiggle = sin((elapsed - 660f) * 0.011f)
                        jumpY = -abs(wiggle) * 5f * fadeOut
                        tiltDeg = wiggle * 6f * fadeOut
                        stretchX = 1f + abs(wiggle) * 0.04f * fadeOut
                        stretchY = 1f - abs(wiggle) * 0.03f * fadeOut
                    }
                }
            } else if (isThinking) {
                val bob = sin(t * 4.5f)
                jumpY = -6f * abs(bob)
                stretchX = 1f + 0.03f * bob
                stretchY = 1f - 0.03f * bob
            }

            // Periodic smooth blinking
            val blinkCycle = t % 3.4f
            val blinkProgress = if (!isHappy && blinkCycle in 3.18f..3.35f) {
                sin(((blinkCycle - 3.18f) / 0.17f) * PI.toFloat())
            } else {
                0f
            }
            val openScale = (1f - blinkProgress * 0.92f).coerceAtLeast(0.08f)

            val cx = this.size.width / 2f + cos(t * floatSpeed * 0.65f) * floatAmp * 0.42f * sf
            val cy = this.size.height / 2f + sin(t * floatSpeed) * floatAmp * sf + jumpY * sf

            val breath = 1f + sin(t * breathSpeed) * breathAmp + if (isSpeaking) sin(t * 17f) * 0.025f else 0f
            val baseRadius = 58f * sf * breath

            // Outer ambient halo glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        topColor.copy(alpha = if (isDarkMode) 0.28f else 0.34f),
                        midColor.copy(alpha = if (isDarkMode) 0.20f else 0.24f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = baseRadius * 1.65f
                ),
                center = Offset(cx, cy),
                radius = baseRadius * 1.65f
            )

            translate(left = cx, top = cy) {
                rotate(degrees = tiltDeg, pivot = Offset.Zero) {
                    scale(scaleX = stretchX, scaleY = stretchY, pivot = Offset.Zero) {
                        // Soft diffused outer body
                        val outerPath = buildOrganicCirclePath(
                            baseRadius = baseRadius * 1.10f,
                            time = t,
                            morphAmp = morphAmp * 1.25f * sf,
                            morphSpeed = morphSpeed
                        )
                        drawPath(
                            path = outerPath,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    topColor.copy(alpha = 0.55f),
                                    midColor.copy(alpha = 0.50f),
                                    botColor.copy(alpha = 0.58f)
                                ),
                                start = Offset(-baseRadius, -baseRadius),
                                end = Offset(baseRadius, baseRadius)
                            )
                        )

                        // Luminous core body
                        val corePath = buildOrganicCirclePath(
                            baseRadius = baseRadius * 0.96f,
                            time = t + 0.8f,
                            morphAmp = morphAmp * sf,
                            morphSpeed = morphSpeed
                        )
                        drawPath(
                            path = corePath,
                            brush = Brush.linearGradient(
                                colors = listOf(topColor, midColor, botColor),
                                start = Offset(-baseRadius * 0.65f, -baseRadius * 0.85f),
                                end = Offset(baseRadius * 0.72f, baseRadius * 0.92f)
                            )
                        )

                        // Subtle specular top highlight
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.42f), Color.Transparent),
                                center = Offset(-baseRadius * 0.28f, -baseRadius * 0.38f),
                                radius = baseRadius * 0.56f
                            ),
                            center = Offset(-baseRadius * 0.28f, -baseRadius * 0.38f),
                            radius = baseRadius * 0.56f
                        )

                        // Bottom inner glow sheen
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.38f), glowColor, Color.Transparent),
                                center = Offset(0f, baseRadius * 0.48f),
                                radius = baseRadius * 0.65f
                            ),
                            center = Offset(0f, baseRadius * 0.48f),
                            radius = baseRadius * 0.65f
                        )

                        // Expressive pill eyes
                        val eyeOffsetX = if (isThinking) (5.5f + sin(t * 2.2f) * 3f) * sf else sin(t * 0.9f) * 1.4f * sf
                        val eyeOffsetY = if (isThinking) (-6f + cos(t * 1.7f) * 1.8f) * sf else -2f * sf
                        val spacing = 13.5f * sf

                        if (happyBlend > 0.35f) {
                            drawHappyEyeArc(
                                centerX = -spacing + eyeOffsetX * 0.5f,
                                centerY = eyeOffsetY,
                                eyeWidth = 12f * sf,
                                archHeight = 7.5f * sf * happyBlend,
                                strokeWidth = (3.8f * sf).coerceAtLeast(2f)
                            )
                            drawHappyEyeArc(
                                centerX = spacing + eyeOffsetX * 0.5f,
                                centerY = eyeOffsetY,
                                eyeWidth = 12f * sf,
                                archHeight = 7.5f * sf * happyBlend,
                                strokeWidth = (3.8f * sf).coerceAtLeast(2f)
                            )
                        } else {
                            val speakStretch = if (isSpeaking) 0.92f + sin(t * 16f) * 0.08f else 1f
                            val ew = 7.2f * sf
                            val eh = (17.5f * sf * speakStretch * openScale).coerceAtLeast(2f * sf)
                            val cr = CornerRadius(ew / 2f, ew / 2f)

                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(-spacing + eyeOffsetX - ew / 2f, eyeOffsetY - eh / 2f),
                                size = Size(ew, eh),
                                cornerRadius = cr
                            )
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(spacing + eyeOffsetX - ew / 2f, eyeOffsetY - eh / 2f),
                                size = Size(ew, eh),
                                cornerRadius = cr
                            )
                        }
                    }
                }
            }

            // Happy sparkle stars
            if (isHappy) {
                val angles = listOf(-2.5f, -1.95f, -1.2f, -0.65f, -0.2f, 3.35f)
                val dur = 2400f
                val fadeOut = if (elapsed > dur - 350f) (1f - (elapsed - (dur - 350f)) / 350f).coerceIn(0f, 1f) else 1f
                angles.forEachIndexed { idx, ang ->
                    val delay = idx * 45f
                    val localT = ((elapsed - delay) / 1000f).coerceAtLeast(0f)
                    if (localT > 0f) {
                        val rad = (70f + (idx % 2) * 14f + sin(localT * 3.2f) * 6f) * sf
                        val sx = cx + cos(ang) * rad
                        val sy = cy + sin(ang) * rad
                        val pulse = 0.55f + sin(localT * 8f + delay) * 0.45f
                        drawSparkleStar(
                            center = Offset(sx, sy),
                            radius = (4.2f + (idx % 2) * 1.8f) * sf * pulse,
                            color = if (isDarkMode) Color(0xFFFFD1E3) else botColor,
                            alpha = pulse * fadeOut
                        )
                    }
                }
            }

            // Floating thinking indicator dots above blob
            if (isThinking) {
                val dotBaseX = cx + 32f * sf
                val dotBaseY = cy - baseRadius - 14f * sf + sin(t * 4.5f) * 4f * sf
                drawCircle(
                    color = topColor.copy(alpha = 0.9f),
                    radius = 4f * sf,
                    center = Offset(dotBaseX - 8f * sf, dotBaseY + sin(t * 6f) * 2.5f * sf)
                )
                drawCircle(
                    color = midColor.copy(alpha = 0.9f),
                    radius = 4f * sf,
                    center = Offset(dotBaseX + 4f * sf, dotBaseY + sin(t * 6f + 0.9f) * 2.5f * sf)
                )
                drawCircle(
                    color = botColor.copy(alpha = 0.9f),
                    radius = 4f * sf,
                    center = Offset(dotBaseX + 16f * sf, dotBaseY + sin(t * 6f + 1.8f) * 2.5f * sf)
                )
            }
        }
    }
}

@Composable
fun MelMiniBlobAvatar(
    mood: BlobMood,
    isAgentMode: Boolean,
    showThinkingHalo: Boolean,
    size: Dp = 30.dp,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "miniBlob")
    val haloAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "haloSpin"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "miniPulse"
    )

    val topColor = if (isAgentMode) AgentCyan else MelCyan
    val midColor = if (isAgentMode) AgentSky else MelViolet
    val botColor = if (isAgentMode) AgentOrange else MelPink

    Box(
        modifier = modifier.size(size + 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val blobRadius = (size.toPx() / 2f) * (
                if (mood == BlobMood.SPEAKING) 0.95f + sin(pulse * 3f) * 0.06f
                else 0.93f + sin(pulse) * 0.03f
            )

            // Spinning conic halo ring during thinking
            if (showThinkingHalo) {
                rotate(degrees = haloAngle, pivot = center) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(Color.Transparent, topColor, midColor, botColor, Color.Transparent),
                            center = center
                        ),
                        radius = blobRadius + 3.dp.toPx(),
                        center = center,
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Soft aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(midColor.copy(alpha = 0.35f), Color.Transparent),
                    center = center,
                    radius = blobRadius * 1.3f
                ),
                center = center,
                radius = blobRadius * 1.3f
            )

            // Main mini blob sphere
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(topColor, midColor, botColor),
                    start = Offset(center.x - blobRadius, center.y - blobRadius),
                    end = Offset(center.x + blobRadius, center.y + blobRadius)
                ),
                radius = blobRadius,
                center = center
            )

            val lookX = if (mood == BlobMood.THINKING) sin(pulse * 2f) * 1.6.dp.toPx() else 0f
            val lookY = if (mood == BlobMood.THINKING) (-1.1).dp.toPx() else 0f
            val spacing = blobRadius * 0.25f

            if (mood == BlobMood.HAPPY) {
                drawHappyEyeArc(center.x - spacing, center.y, blobRadius * 0.35f, blobRadius * 0.22f, 1.4.dp.toPx())
                drawHappyEyeArc(center.x + spacing, center.y, blobRadius * 0.35f, blobRadius * 0.22f, 1.4.dp.toPx())
            } else {
                val ew = (blobRadius * 0.16f).coerceAtLeast(1.8.dp.toPx())
                val eh = (blobRadius * 0.38f).coerceAtLeast(3.8.dp.toPx())
                val cr = CornerRadius(ew / 2f, ew / 2f)
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(center.x - spacing + lookX - ew / 2f, center.y + lookY - eh / 2f),
                    size = Size(ew, eh),
                    cornerRadius = cr
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(center.x + spacing + lookX - ew / 2f, center.y + lookY - eh / 2f),
                    size = Size(ew, eh),
                    cornerRadius = cr
                )
            }
        }
    }
}
