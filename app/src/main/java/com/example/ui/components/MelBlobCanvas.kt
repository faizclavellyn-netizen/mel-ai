package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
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
    val points = 64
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

private fun Modifier.softUnboundedBlur(radius: Dp): Modifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.blur(radius = radius, edgeTreatment = BlurredEdgeTreatment.Unbounded)
    } else {
        this
    }

/**
 * Dreamy multi-layer organic Mel Blob faithfully matching the HTML Canvas
 * (`blur(13px)` diffused body + `blur(5px)` radial core + `blur(8.5px)` bottom glow + crisp eyes).
 */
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

    val colorAnim = tween<Color>(durationMillis = 520, easing = FastOutSlowInEasing)
    val topColor by animateColorAsState(if (isAgentMode) AgentCyan else MelCyan, colorAnim, label = "blobTop")
    val midColor by animateColorAsState(if (isAgentMode) AgentSky else MelViolet, colorAnim, label = "blobMid")
    val botColor by animateColorAsState(if (isAgentMode) AgentOrange else MelPink, colorAnim, label = "blobBot")
    val coreHighlight by animateColorAsState(
        if (isAgentMode) Color(0xFF67E8F9) else Color(0xFF7DE8FF),
        colorAnim,
        label = "blobCoreHi"
    )
    val bottomWarmCenter by animateColorAsState(
        if (isAgentMode) Color(0xFFFFEDD5) else Color(0xFFFFE4F0),
        colorAnim,
        label = "blobBottomCenter"
    )
    val bottomWarmMid by animateColorAsState(
        if (isAgentMode) AgentWarmOrange.copy(alpha = 0.42f) else MelPink.copy(alpha = 0.36f),
        colorAnim,
        label = "blobBottomMid"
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

    val t = (frameNanos / 1_000_000_000.0).toFloat()
    val elapsed = ((frameNanos - modeStartNanos).coerceAtLeast(0L) / 1_000_000.0).toFloat()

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
        else -> 5.5f
    }
    val morphSpeed = when {
        isSpeaking -> 5.2f
        isThinking -> 3.8f
        else -> 1.4f
    }
    val morphAmp = when {
        isSpeaking -> 5.0f
        isThinking -> 4.2f
        else -> 2.2f
    }
    val breathSpeed = when {
        isSpeaking -> 6.5f
        isHappy -> 3.6f
        else -> 2.0f
    }
    val breathAmp = when {
        isSpeaking -> 0.08f
        isHappy -> 0.055f
        else -> 0.035f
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

    val scaleRatio = size.value / 228f
    val outerBlurDp = (13f * scaleRatio).coerceAtLeast(4f).dp
    val coreBlurDp = (5.5f * scaleRatio).coerceAtLeast(2f).dp
    val bottomBlurDp = (8.5f * scaleRatio).coerceAtLeast(3.5f).dp
    val hasHardwareBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Karakter Mel AI" }
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        // Layer 1: Diffused outer soft aura (matches HTML blur(13px) organic body)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .softUnboundedBlur(outerBlurDp)
        ) {
            val sf = minOf(this.size.width, this.size.height) / 260f
            val cx = this.size.width / 2f + cos(t * floatSpeed * 0.65f) * floatAmp * 0.45f * sf
            val cy = this.size.height / 2f + sin(t * floatSpeed) * floatAmp * sf + jumpY * sf
            val breath = 1f + sin(t * breathSpeed) * breathAmp + if (isSpeaking) sin(t * 17f) * 0.025f else 0f
            val baseRadius = 56f * sf * breath

            // Soft feathered ambient halo to prevent any banding or hard edge on older Android
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to topColor.copy(alpha = if (isDarkMode) 0.30f else 0.36f),
                    0.38f to midColor.copy(alpha = if (isDarkMode) 0.22f else 0.26f),
                    0.68f to botColor.copy(alpha = if (isDarkMode) 0.10f else 0.12f),
                    1.0f to Color.Transparent,
                    center = Offset(cx, cy),
                    radius = baseRadius * 1.85f
                ),
                center = Offset(cx, cy),
                radius = baseRadius * 1.85f
            )

            translate(left = cx, top = cy) {
                rotate(degrees = tiltDeg, pivot = Offset.Zero) {
                    scale(scaleX = stretchX, scaleY = stretchY, pivot = Offset.Zero) {
                        val outerPath = buildOrganicCirclePath(
                            baseRadius = baseRadius * 1.12f,
                            time = t,
                            morphAmp = morphAmp * 1.3f * sf,
                            morphSpeed = morphSpeed
                        )
                        drawPath(
                            path = outerPath,
                            brush = Brush.linearGradient(
                                0.0f to topColor.copy(alpha = if (hasHardwareBlur) 0.94f else 0.44f),
                                0.48f to midColor.copy(alpha = if (hasHardwareBlur) 0.94f else 0.42f),
                                1.0f to botColor.copy(alpha = if (hasHardwareBlur) 0.96f else 0.45f),
                                start = Offset(-baseRadius * 0.45f, -baseRadius * 1.1f),
                                end = Offset(baseRadius * 0.45f, baseRadius * 1.1f)
                            )
                        )
                    }
                }
            }
        }

        // Layer 2: Soft luminous radial core (matches HTML blur(5px) radial core)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .softUnboundedBlur(coreBlurDp)
        ) {
            val sf = minOf(this.size.width, this.size.height) / 260f
            val cx = this.size.width / 2f + cos(t * floatSpeed * 0.65f) * floatAmp * 0.45f * sf
            val cy = this.size.height / 2f + sin(t * floatSpeed) * floatAmp * sf + jumpY * sf
            val breath = 1f + sin(t * breathSpeed) * breathAmp + if (isSpeaking) sin(t * 17f) * 0.025f else 0f
            val baseRadius = 56f * sf * breath

            translate(left = cx, top = cy) {
                rotate(degrees = tiltDeg, pivot = Offset.Zero) {
                    scale(scaleX = stretchX, scaleY = stretchY, pivot = Offset.Zero) {
                        val corePath = buildOrganicCirclePath(
                            baseRadius = baseRadius * 0.97f,
                            time = t + 0.8f,
                            morphAmp = morphAmp * sf,
                            morphSpeed = morphSpeed
                        )
                        drawPath(
                            path = corePath,
                            brush = Brush.radialGradient(
                                0.0f to coreHighlight.copy(alpha = 0.96f),
                                0.46f to midColor.copy(alpha = 0.90f),
                                0.84f to botColor.copy(alpha = if (hasHardwareBlur) 0.94f else 0.72f),
                                1.0f to botColor.copy(alpha = if (hasHardwareBlur) 0.16f else 0.0f),
                                center = Offset(-baseRadius * 0.24f, -baseRadius * 0.36f),
                                radius = baseRadius * 1.18f
                            )
                        )
                    }
                }
            }
        }

        // Layer 3: Soft warm inner bottom glow sheen (matches HTML blur(8.5px) bottomGlow)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .softUnboundedBlur(bottomBlurDp)
        ) {
            val sf = minOf(this.size.width, this.size.height) / 260f
            val cx = this.size.width / 2f + cos(t * floatSpeed * 0.65f) * floatAmp * 0.45f * sf
            val cy = this.size.height / 2f + sin(t * floatSpeed) * floatAmp * sf + jumpY * sf
            val breath = 1f + sin(t * breathSpeed) * breathAmp + if (isSpeaking) sin(t * 17f) * 0.025f else 0f
            val baseRadius = 56f * sf * breath

            translate(left = cx, top = cy) {
                rotate(degrees = tiltDeg, pivot = Offset.Zero) {
                    scale(scaleX = stretchX, scaleY = stretchY, pivot = Offset.Zero) {
                        // Subtle top-left gloss pool
                        drawCircle(
                            brush = Brush.radialGradient(
                                0.0f to Color.White.copy(alpha = 0.42f),
                                0.55f to Color.White.copy(alpha = 0.12f),
                                1.0f to Color.Transparent,
                                center = Offset(-baseRadius * 0.26f, -baseRadius * 0.36f),
                                radius = baseRadius * 0.52f
                            ),
                            center = Offset(-baseRadius * 0.26f, -baseRadius * 0.36f),
                            radius = baseRadius * 0.52f
                        )

                        // Bottom warm pastel glow
                        drawCircle(
                            brush = Brush.radialGradient(
                                0.0f to bottomWarmCenter.copy(alpha = 0.90f),
                                0.58f to bottomWarmMid,
                                1.0f to Color.Transparent,
                                center = Offset(0f, baseRadius * 0.48f),
                                radius = baseRadius * 0.72f
                            ),
                            center = Offset(0f, baseRadius * 0.48f),
                            radius = baseRadius * 0.72f
                        )
                    }
                }
            }
        }

        // Layer 4: Crisp unblurred eyes, happy sparkles, and thinking dots
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sf = minOf(this.size.width, this.size.height) / 260f
            val cx = this.size.width / 2f + cos(t * floatSpeed * 0.65f) * floatAmp * 0.45f * sf
            val cy = this.size.height / 2f + sin(t * floatSpeed) * floatAmp * sf + jumpY * sf
            val breath = 1f + sin(t * breathSpeed) * breathAmp + if (isSpeaking) sin(t * 17f) * 0.025f else 0f
            val baseRadius = 56f * sf * breath

            // Periodic smooth blinking
            val blinkCycle = t % 3.4f
            val blinkProgress = if (!isHappy && blinkCycle in 3.18f..3.35f) {
                sin(((blinkCycle - 3.18f) / 0.17f) * PI.toFloat())
            } else {
                0f
            }
            val openScale = (1f - blinkProgress * 0.92f).coerceAtLeast(0.08f)

            translate(left = cx, top = cy) {
                rotate(degrees = tiltDeg, pivot = Offset.Zero) {
                    scale(scaleX = stretchX, scaleY = stretchY, pivot = Offset.Zero) {
                        val eyeOffsetX = if (isThinking) (5.5f + sin(t * 2.2f) * 3f) * sf else sin(t * 0.9f) * 1.4f * sf
                        val eyeOffsetY = if (isThinking) (-6f + cos(t * 1.7f) * 1.8f) * sf else -2f * sf
                        val spacing = 12.8f * sf

                        if (happyBlend > 0.35f) {
                            drawHappyEyeArc(
                                centerX = -spacing + eyeOffsetX * 0.5f,
                                centerY = eyeOffsetY,
                                eyeWidth = 11.5f * sf,
                                archHeight = 7.5f * sf * happyBlend,
                                strokeWidth = (3.8f * sf).coerceAtLeast(2f)
                            )
                            drawHappyEyeArc(
                                centerX = spacing + eyeOffsetX * 0.5f,
                                centerY = eyeOffsetY,
                                eyeWidth = 11.5f * sf,
                                archHeight = 7.5f * sf * happyBlend,
                                strokeWidth = (3.8f * sf).coerceAtLeast(2f)
                            )
                        } else {
                            val speakStretch = if (isSpeaking) 0.92f + sin(t * 16f) * 0.08f else 1f
                            val ew = 6.8f * sf
                            val eh = (16.5f * sf * speakStretch * openScale).coerceAtLeast(2f * sf)
                            val cr = CornerRadius(ew / 2f, ew / 2f)
                            val eyeBrush = Brush.verticalGradient(
                                colors = listOf(Color.White, Color(0xFFFFF5F9)),
                                startY = eyeOffsetY - eh / 2f,
                                endY = eyeOffsetY + eh / 2f
                            )

                            drawRoundRect(
                                brush = eyeBrush,
                                topLeft = Offset(-spacing + eyeOffsetX - ew / 2f, eyeOffsetY - eh / 2f),
                                size = Size(ew, eh),
                                cornerRadius = cr
                            )
                            drawRoundRect(
                                brush = eyeBrush,
                                topLeft = Offset(spacing + eyeOffsetX - ew / 2f, eyeOffsetY - eh / 2f),
                                size = Size(ew, eh),
                                cornerRadius = cr
                            )
                        }
                    }
                }
            }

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

    val colorAnim = tween<Color>(durationMillis = 480, easing = FastOutSlowInEasing)
    val topColor by animateColorAsState(if (isAgentMode) AgentCyan else MelCyan, colorAnim, label = "miniTop")
    val midColor by animateColorAsState(if (isAgentMode) AgentSky else MelViolet, colorAnim, label = "miniMid")
    val botColor by animateColorAsState(if (isAgentMode) AgentOrange else MelPink, colorAnim, label = "miniBot")

    Box(
        modifier = modifier.size(size + 8.dp),
        contentAlignment = Alignment.Center
    ) {
        // Soft blurred mini glow sphere
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .softUnboundedBlur(2.2.dp)
        ) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val blobRadius = (size.toPx() / 2f) * (
                if (mood == BlobMood.SPEAKING) 0.95f + sin(pulse * 3f) * 0.06f
                else 0.93f + sin(pulse) * 0.03f
            )

            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to midColor.copy(alpha = 0.42f),
                    0.6f to botColor.copy(alpha = 0.16f),
                    1.0f to Color.Transparent,
                    center = center,
                    radius = blobRadius * 1.45f
                ),
                center = center,
                radius = blobRadius * 1.45f
            )

            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to topColor.copy(alpha = 0.96f),
                    0.50f to midColor.copy(alpha = 0.92f),
                    0.88f to botColor.copy(alpha = 0.94f),
                    1.0f to botColor.copy(alpha = 0.18f),
                    center = Offset(center.x - blobRadius * 0.25f, center.y - blobRadius * 0.28f),
                    radius = blobRadius * 1.28f
                ),
                radius = blobRadius,
                center = center
            )
        }

        // Crisp thinking ring & pill eyes
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val blobRadius = (size.toPx() / 2f) * (
                if (mood == BlobMood.SPEAKING) 0.95f + sin(pulse * 3f) * 0.06f
                else 0.93f + sin(pulse) * 0.03f
            )

            if (showThinkingHalo) {
                rotate(degrees = haloAngle, pivot = center) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(Color.Transparent, topColor, midColor, botColor, Color.Transparent),
                            center = center
                        ),
                        radius = blobRadius + 3.2.dp.toPx(),
                        center = center,
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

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
