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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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

/**
 * Populates [target] with a smooth, squishy, asymmetric slime contour using
 * multi-harmonic radial lobes and Catmull-Rom-style quadratic smoothing.
 * Reuses [target] to avoid per-frame allocations at 60-120Hz.
 */
private fun populateSlimePath(
    target: Path,
    baseRadius: Float,
    time: Float,
    morphAmp: Float,
    morphSpeed: Float,
    skewPhase: Float = 0f,
    points: Int = 44
): Path {
    target.reset()
    val twoPi = (2.0 * PI).toFloat()
    val xs = FloatArray(points)
    val ys = FloatArray(points)

    for (i in 0 until points) {
        val angle = (i.toFloat() / points) * twoPi
        // Asymmetric jelly lobes inspired by the glossy Mel AI slime logo
        val lobe2 = cos(angle * 2f - time * morphSpeed * 0.72f + skewPhase) * (morphAmp * 0.44f)
        val lobe3 = sin(angle * 3f + time * morphSpeed * 1.05f - 0.55f) * (morphAmp * 0.42f)
        val lobe4 = sin(angle * 4f - time * morphSpeed * 1.48f + 1.1f) * (morphAmp * 0.16f)
        // Subtle heavier bottom belly so it feels soft & gelatinous with gravity
        val gravitySag = if (sin(angle) > 0f) sin(angle) * morphAmp * 0.24f else 0f
        val r = baseRadius + lobe2 + lobe3 + lobe4 + gravitySag
        xs[i] = cos(angle) * r
        ys[i] = sin(angle) * r
    }

    val startMidX = (xs[points - 1] + xs[0]) * 0.5f
    val startMidY = (ys[points - 1] + ys[0]) * 0.5f
    target.moveTo(startMidX, startMidY)
    for (i in 0 until points) {
        val next = (i + 1) % points
        val midX = (xs[i] + xs[next]) * 0.5f
        val midY = (ys[i] + ys[next]) * 0.5f
        target.quadraticTo(xs[i], ys[i], midX, midY)
    }
    target.close()
    return target
}

private fun DrawScope.drawSparkleStar(
    path: Path,
    center: Offset,
    radius: Float,
    color: Color,
    alpha: Float
) {
    if (alpha <= 0.02f) return
    path.reset()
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
    path: Path,
    centerX: Float,
    centerY: Float,
    eyeWidth: Float,
    archHeight: Float,
    strokeWidth: Float
) {
    path.reset()
    path.moveTo(centerX - eyeWidth / 2f, centerY + archHeight * 0.35f)
    path.quadraticTo(centerX, centerY - archHeight, centerX + eyeWidth / 2f, centerY + archHeight * 0.35f)
    drawPath(
        path = path,
        color = Color.White,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawWinkChevronEye(
    path: Path,
    centerX: Float,
    centerY: Float,
    width: Float,
    height: Float,
    strokeWidth: Float
) {
    path.reset()
    path.moveTo(centerX + width * 0.48f, centerY - height * 0.42f)
    path.lineTo(centerX - width * 0.46f, centerY)
    path.lineTo(centerX + width * 0.48f, centerY + height * 0.42f)
    drawPath(
        path = path,
        color = Color.White,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawGlossyDroplet(
    center: Offset,
    radius: Float,
    topColor: Color,
    midColor: Color,
    botColor: Color
) {
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to midColor.copy(alpha = 0.38f),
            0.65f to botColor.copy(alpha = 0.14f),
            1.0f to Color.Transparent,
            center = center,
            radius = radius * 1.65f
        ),
        center = center,
        radius = radius * 1.65f
    )
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to Color.White.copy(alpha = 0.92f),
            0.22f to topColor.copy(alpha = 0.96f),
            0.62f to midColor.copy(alpha = 0.92f),
            1.0f to botColor.copy(alpha = 0.96f),
            center = Offset(center.x - radius * 0.30f, center.y - radius * 0.32f),
            radius = radius * 1.35f
        ),
        center = center,
        radius = radius
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.72f),
        radius = radius * 0.24f,
        center = Offset(center.x - radius * 0.30f, center.y - radius * 0.32f)
    )
}

private fun Modifier.softUnboundedBlur(radius: Dp): Modifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.blur(radius = radius, edgeTreatment = BlurredEdgeTreatment.Unbounded)
    } else {
        this
    }

/**
 * Glossy, squishy/slime organic Mel AI companion inspired by the new brand logo:
 * - Asymmetric morphing jelly silhouette with volume-preserving squash & stretch
 * - Curved glossy specular sheen + warm pastel bottom bounce + soft ground shadow
 * - Two orbiting iridescent mini-droplets
 * - Living expressions: natural blink, playful `| <` wink, curious thinking gaze,
 *   speaking jelly bounce, and joyful happy arcs with sparkles
 * - Lifecycle-aware frame loop to save battery when backgrounded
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
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var frameNanos by remember { mutableLongStateOf(0L) }
    var modeStartNanos by remember(mood) { mutableLongStateOf(0L) }

    LaunchedEffect(isResumed) {
        if (!isResumed) return@LaunchedEffect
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

    val outerPath = remember { Path() }
    val corePath = remember { Path() }
    val sheenPath = remember { Path() }
    val fxPath = remember { Path() }

    val colorAnim = tween<Color>(durationMillis = 520, easing = FastOutSlowInEasing)
    val topColor by animateColorAsState(if (isAgentMode) AgentCyan else MelCyan, colorAnim, label = "blobTop")
    val midColor by animateColorAsState(if (isAgentMode) AgentSky else MelViolet, colorAnim, label = "blobMid")
    val botColor by animateColorAsState(if (isAgentMode) AgentOrange else MelPink, colorAnim, label = "blobBot")
    val coreHighlight by animateColorAsState(
        if (isAgentMode) Color(0xFF99F6E4) else Color(0xFF98EEFF),
        colorAnim,
        label = "blobCoreHi"
    )
    val bottomWarmCenter by animateColorAsState(
        if (isAgentMode) Color(0xFFFFEDD5) else Color(0xFFFFE6F2),
        colorAnim,
        label = "blobBottomCenter"
    )
    val bottomWarmMid by animateColorAsState(
        if (isAgentMode) AgentWarmOrange.copy(alpha = 0.44f) else MelPink.copy(alpha = 0.38f),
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
        isSpeaking -> 3.0f
        isThinking -> 2.4f
        else -> 1.55f
    }
    val floatAmp = when {
        isSpeaking -> 6.5f
        isThinking -> 7.0f
        else -> 5.8f
    }
    val morphSpeed = when {
        isSpeaking -> 4.6f
        isThinking -> 3.3f
        isHappy -> 3.8f
        else -> 1.65f
    }
    // Generous squishy organic wobble so it feels like soft slime, never a stiff circle
    val morphAmp = when {
        isSpeaking -> 9.4f
        isThinking -> 7.8f
        isHappy -> 8.2f
        else -> 6.8f
    }
    val breathSpeed = when {
        isSpeaking -> 5.8f
        isHappy -> 3.8f
        else -> 2.1f
    }
    val breathAmp = when {
        isSpeaking -> 0.065f
        isHappy -> 0.055f
        else -> 0.038f
    }

    var jumpY = 0f
    // Volume-preserving organic squash & stretch even in IDLE
    var stretchX = 1f + sin(t * 1.45f) * 0.048f + cos(t * 0.85f) * 0.025f
    var stretchY = (1f / stretchX.coerceAtLeast(0.85f))
    var tiltDeg = sin(t * 0.9f) * 3.8f
    var happyBlend = 0f

    if (isHappy) {
        val dur = 2400f
        val fadeOut = if (elapsed > dur - 350f) (1f - (elapsed - (dur - 350f)) / 350f).coerceIn(0f, 1f) else 1f
        happyBlend = (elapsed / 160f).coerceIn(0f, 1f) * fadeOut
        when {
            elapsed < 340f -> {
                val arc = sin((elapsed / 340f) * PI.toFloat())
                jumpY = -22f * arc
                stretchX = 1f - 0.14f * arc
                stretchY = 1f + 0.17f * arc
            }
            elapsed < 660f -> {
                val arc = sin(((elapsed - 340f) / 320f) * PI.toFloat())
                jumpY = -14f * arc
                stretchX = 1f + 0.12f * arc
                stretchY = 1f - 0.10f * arc
            }
            else -> {
                val wiggle = sin((elapsed - 660f) * 0.011f)
                jumpY = -abs(wiggle) * 6f * fadeOut
                tiltDeg = wiggle * 8f * fadeOut
                stretchX = 1f + abs(wiggle) * 0.08f * fadeOut
                stretchY = 1f - abs(wiggle) * 0.06f * fadeOut
            }
        }
    } else if (isThinking) {
        val bob = sin(t * 3.8f)
        jumpY = -6f * abs(bob)
        stretchX = 1f + 0.075f * bob
        stretchY = 1f - 0.065f * bob
        tiltDeg = -6f + sin(t * 1.9f) * 5f
    } else if (isSpeaking) {
        val beat = sin(t * 11.5f)
        stretchX = 1f + 0.085f * beat
        stretchY = 1f - 0.075f * beat
        tiltDeg = sin(t * 4.2f) * 4.5f
    }

    val scaleRatio = size.value / 228f
    val outerBlurDp = (11f * scaleRatio).coerceAtLeast(3.5f).dp
    val coreBlurDp = (3.8f * scaleRatio).coerceAtLeast(1.5f).dp
    val hasHardwareBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Karakter Mel AI" }
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        // Layer 1: Soft outer ambient halo + diffused slime aura
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .softUnboundedBlur(outerBlurDp)
        ) {
            val sf = minOf(this.size.width, this.size.height) / 260f
            val floatX = cos(t * floatSpeed * 0.65f) * floatAmp * 0.50f * sf
            val floatY = sin(t * floatSpeed) * floatAmp * sf + jumpY * sf
            val cx = this.size.width / 2f + floatX
            val cy = this.size.height / 2f + floatY
            val breath = 1f + sin(t * breathSpeed) * breathAmp
            val baseRadius = 59f * sf * breath

            // Soft floating shadow underneath the jelly body
            val shadowScale = (1f - ((-floatY / (42f * sf)).coerceIn(-0.18f, 0.28f)))
            drawOval(
                brush = Brush.radialGradient(
                    0.0f to (if (isDarkMode) midColor else Color(0xFF818CF8)).copy(alpha = if (isDarkMode) 0.22f else 0.18f),
                    1.0f to Color.Transparent,
                    center = Offset(cx, this.size.height / 2f + 78f * sf),
                    radius = 52f * sf * shadowScale
                ),
                topLeft = Offset(cx - 50f * sf * shadowScale, this.size.height / 2f + 68f * sf),
                size = Size(100f * sf * shadowScale, 20f * sf * shadowScale)
            )

            // Ambient aura glow
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to topColor.copy(alpha = if (isDarkMode) 0.28f else 0.34f),
                    0.42f to midColor.copy(alpha = if (isDarkMode) 0.20f else 0.22f),
                    0.72f to botColor.copy(alpha = if (isDarkMode) 0.09f else 0.10f),
                    1.0f to Color.Transparent,
                    center = Offset(cx, cy),
                    radius = baseRadius * 1.92f
                ),
                center = Offset(cx, cy),
                radius = baseRadius * 1.92f
            )

            translate(left = cx, top = cy) {
                rotate(degrees = tiltDeg, pivot = Offset.Zero) {
                    scale(scaleX = stretchX, scaleY = stretchY, pivot = Offset.Zero) {
                        populateSlimePath(
                            target = outerPath,
                            baseRadius = baseRadius * 1.07f,
                            time = t,
                            morphAmp = morphAmp * 1.15f * sf,
                            morphSpeed = morphSpeed
                        )
                        drawPath(
                            path = outerPath,
                            brush = Brush.linearGradient(
                                0.0f to topColor.copy(alpha = if (hasHardwareBlur) 0.72f else 0.38f),
                                0.50f to midColor.copy(alpha = if (hasHardwareBlur) 0.68f else 0.34f),
                                1.0f to botColor.copy(alpha = if (hasHardwareBlur) 0.74f else 0.38f),
                                start = Offset(-baseRadius * 0.85f, -baseRadius * 0.9f),
                                end = Offset(baseRadius * 0.85f, baseRadius * 0.95f)
                            )
                        )
                    }
                }
            }
        }

        // Layer 2: Glossy sculpted squishy slime body
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .softUnboundedBlur(coreBlurDp * 0.55f)
        ) {
            val sf = minOf(this.size.width, this.size.height) / 260f
            val cx = this.size.width / 2f + cos(t * floatSpeed * 0.65f) * floatAmp * 0.50f * sf
            val cy = this.size.height / 2f + sin(t * floatSpeed) * floatAmp * sf + jumpY * sf
            val breath = 1f + sin(t * breathSpeed) * breathAmp
            val baseRadius = 59f * sf * breath

            translate(left = cx, top = cy) {
                rotate(degrees = tiltDeg, pivot = Offset.Zero) {
                    scale(scaleX = stretchX, scaleY = stretchY, pivot = Offset.Zero) {
                        populateSlimePath(
                            target = corePath,
                            baseRadius = baseRadius,
                            time = t + 0.35f,
                            morphAmp = morphAmp * sf,
                            morphSpeed = morphSpeed,
                            skewPhase = 0.4f
                        )
                        // Base rich diagonal slime gradient (cyan -> lavender -> pink)
                        drawPath(
                            path = corePath,
                            brush = Brush.linearGradient(
                                0.0f to coreHighlight.copy(alpha = 0.98f),
                                0.36f to topColor.copy(alpha = 0.96f),
                                0.66f to midColor.copy(alpha = 0.95f),
                                1.0f to botColor.copy(alpha = 0.98f),
                                start = Offset(-baseRadius * 0.72f, -baseRadius * 0.95f),
                                end = Offset(baseRadius * 0.78f, baseRadius * 0.98f)
                            )
                        )
                        // Internal 3D jelly subsurface volume highlight
                        drawPath(
                            path = corePath,
                            brush = Brush.radialGradient(
                                0.0f to Color.White.copy(alpha = 0.48f),
                                0.38f to coreHighlight.copy(alpha = 0.24f),
                                0.78f to Color.Transparent,
                                1.0f to bottomWarmMid.copy(alpha = 0.25f),
                                center = Offset(-baseRadius * 0.28f, -baseRadius * 0.36f),
                                radius = baseRadius * 1.15f
                            )
                        )
                        // Soft warm lower bounce reflection inside the slime belly
                        drawPath(
                            path = corePath,
                            brush = Brush.radialGradient(
                                0.0f to bottomWarmCenter.copy(alpha = 0.56f),
                                0.62f to bottomWarmMid.copy(alpha = 0.22f),
                                1.0f to Color.Transparent,
                                center = Offset(baseRadius * 0.22f, baseRadius * 0.58f),
                                radius = baseRadius * 0.78f
                            )
                        )
                        // Whisper-thin glossy rim highlight tracing the contour
                        drawPath(
                            path = corePath,
                            brush = Brush.linearGradient(
                                0.0f to Color.White.copy(alpha = 0.68f),
                                0.45f to Color.White.copy(alpha = 0.14f),
                                1.0f to Color.White.copy(alpha = 0.42f),
                                start = Offset(-baseRadius, -baseRadius),
                                end = Offset(baseRadius, baseRadius)
                            ),
                            style = Stroke(width = (1.6f * sf).coerceAtLeast(1f))
                        )
                    }
                }
            }
        }

        // Layer 3: Crisp glossy specular highlight crescent, floating mini-droplets & dynamic face
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sf = minOf(this.size.width, this.size.height) / 260f
            val floatX = cos(t * floatSpeed * 0.65f) * floatAmp * 0.50f * sf
            val floatY = sin(t * floatSpeed) * floatAmp * sf + jumpY * sf
            val cx = this.size.width / 2f + floatX
            val cy = this.size.height / 2f + floatY
            val breath = 1f + sin(t * breathSpeed) * breathAmp
            val baseRadius = 59f * sf * breath

            // Two orbiting iridescent mini-droplets matching the new logo
            val orbitAmp = if (isSpeaking || isHappy) 7.5f else 4.2f
            val d1Center = Offset(
                x = cx + 68f * sf + cos(t * 1.4f) * orbitAmp * sf,
                y = cy - 52f * sf + sin(t * 1.9f) * (orbitAmp + 1.5f) * sf
            )
            val d2Center = Offset(
                x = cx - 64f * sf + sin(t * 1.6f + 1.2f) * (orbitAmp * 0.8f) * sf,
                y = cy + 50f * sf + cos(t * 1.5f + 0.7f) * orbitAmp * sf
            )
            drawGlossyDroplet(
                center = d1Center,
                radius = (11.5f + sin(t * 2.4f) * 1.1f) * sf,
                topColor = topColor,
                midColor = midColor,
                botColor = botColor
            )
            drawGlossyDroplet(
                center = d2Center,
                radius = (8.0f + cos(t * 2.1f) * 0.8f) * sf,
                topColor = topColor,
                midColor = midColor,
                botColor = botColor
            )

            // Smooth periodic blinking + playful `| <` wink in IDLE mode
            val expressionCycle = t % 6.8f
            val isPlayfulWink = !isHappy && !isThinking && !isSpeaking && expressionCycle in 4.35f..5.05f
            val blinkCycle = t % 3.2f
            val blinkProgress = if (!isHappy && !isPlayfulWink && blinkCycle in 2.98f..3.16f) {
                sin(((blinkCycle - 2.98f) / 0.18f) * PI.toFloat())
            } else {
                0f
            }
            val openScale = (1f - blinkProgress * 0.92f).coerceAtLeast(0.08f)

            translate(left = cx, top = cy) {
                rotate(degrees = tiltDeg, pivot = Offset.Zero) {
                    scale(scaleX = stretchX, scaleY = stretchY, pivot = Offset.Zero) {
                        // Curved glossy jelly specular highlight crescent on upper-left
                        sheenPath.reset()
                        sheenPath.moveTo(-baseRadius * 0.56f, -baseRadius * 0.22f)
                        sheenPath.quadraticTo(
                            -baseRadius * 0.44f, -baseRadius * 0.68f,
                            -baseRadius * 0.04f, -baseRadius * 0.74f
                        )
                        drawPath(
                            path = sheenPath,
                            color = Color.White.copy(alpha = 0.46f),
                            style = Stroke(width = (5.2f * sf).coerceAtLeast(2f), cap = StrokeCap.Round)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.52f),
                            radius = (3.4f * sf).coerceAtLeast(1.5f),
                            center = Offset(-baseRadius * 0.58f, -baseRadius * 0.05f)
                        )

                        // Soft rosy blush glow during happy mood or playful wink
                        if (happyBlend > 0.25f || isPlayfulWink) {
                            val blushAlpha = if (happyBlend > 0.25f) happyBlend * 0.34f else 0.24f
                            drawOval(
                                color = Color(0xFFFF85B3).copy(alpha = blushAlpha),
                                topLeft = Offset(-36f * sf, 10f * sf),
                                size = Size(18f * sf, 10f * sf)
                            )
                            drawOval(
                                color = Color(0xFFFF85B3).copy(alpha = blushAlpha),
                                topLeft = Offset(18f * sf, 10f * sf),
                                size = Size(18f * sf, 10f * sf)
                            )
                        }

                        // Subtle living eye gaze
                        val eyeOffsetX = when {
                            isThinking -> (7f + sin(t * 2.2f) * 3.8f) * sf
                            isSpeaking -> sin(t * 3.1f) * 2.2f * sf
                            else -> sin(t * 0.85f) * 2.8f * sf
                        }
                        val eyeOffsetY = when {
                            isThinking -> (-6.5f + cos(t * 1.7f) * 2.2f) * sf
                            isSpeaking -> sin(t * 6.5f) * 1.5f * sf
                            else -> cos(t * 0.65f) * 1.4f * sf - 1.5f * sf
                        }
                        val spacing = 16.5f * sf

                        if (happyBlend > 0.35f) {
                            drawHappyEyeArc(
                                path = fxPath,
                                centerX = -spacing + eyeOffsetX * 0.4f,
                                centerY = eyeOffsetY,
                                eyeWidth = 14f * sf,
                                archHeight = 8.5f * sf * happyBlend,
                                strokeWidth = (4.6f * sf).coerceAtLeast(2.2f)
                            )
                            drawHappyEyeArc(
                                path = fxPath,
                                centerX = spacing + eyeOffsetX * 0.4f,
                                centerY = eyeOffsetY,
                                eyeWidth = 14f * sf,
                                archHeight = 8.5f * sf * happyBlend,
                                strokeWidth = (4.6f * sf).coerceAtLeast(2.2f)
                            )
                        } else if (isPlayfulWink) {
                            // Iconic Mel AI wink: vertical pill left eye + playful `<` right eye
                            val ew = 8.8f * sf
                            val eh = 20.5f * sf
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(-spacing + eyeOffsetX * 0.6f - ew / 2f, eyeOffsetY - eh / 2f),
                                size = Size(ew, eh),
                                cornerRadius = CornerRadius(ew / 2f, ew / 2f)
                            )
                            drawWinkChevronEye(
                                path = fxPath,
                                centerX = spacing + eyeOffsetX * 0.6f,
                                centerY = eyeOffsetY,
                                width = 14.5f * sf,
                                height = 16.5f * sf,
                                strokeWidth = (4.8f * sf).coerceAtLeast(2.2f)
                            )
                        } else {
                            val speakStretch = if (isSpeaking) 0.90f + sin(t * 14f) * 0.14f else 1f
                            val ew = (if (isThinking) 8.4f else 8.8f) * sf
                            val ehLeft = (20.5f * sf * speakStretch * openScale).coerceAtLeast(2.4f * sf)
                            val ehRight = (if (isThinking) ehLeft * 0.84f else ehLeft).coerceAtLeast(2.4f * sf)
                            val cr = CornerRadius(ew / 2f, ew / 2f)

                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(-spacing + eyeOffsetX - ew / 2f, eyeOffsetY - ehLeft / 2f),
                                size = Size(ew, ehLeft),
                                cornerRadius = cr
                            )
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(spacing + eyeOffsetX - ew / 2f, eyeOffsetY - ehRight / 2f),
                                size = Size(ew, ehRight),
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
                        val rad = (76f + (idx % 2) * 14f + sin(localT * 3.2f) * 6f) * sf
                        val sx = cx + cos(ang) * rad
                        val sy = cy + sin(ang) * rad
                        val pulse = 0.55f + sin(localT * 8f + delay) * 0.45f
                        drawSparkleStar(
                            path = fxPath,
                            center = Offset(sx, sy),
                            radius = (4.6f + (idx % 2) * 1.8f) * sf * pulse,
                            color = if (isDarkMode) Color(0xFFFFD1E3) else botColor,
                            alpha = pulse * fadeOut
                        )
                    }
                }
            }

            if (isThinking) {
                val dotBaseX = cx + 36f * sf
                val dotBaseY = cy - baseRadius - 12f * sf + sin(t * 4.5f) * 4f * sf
                drawCircle(
                    color = topColor.copy(alpha = 0.92f),
                    radius = 4.2f * sf,
                    center = Offset(dotBaseX - 8f * sf, dotBaseY + sin(t * 6f) * 2.5f * sf)
                )
                drawCircle(
                    color = midColor.copy(alpha = 0.92f),
                    radius = 4.2f * sf,
                    center = Offset(dotBaseX + 4f * sf, dotBaseY + sin(t * 6f + 0.9f) * 2.5f * sf)
                )
                drawCircle(
                    color = botColor.copy(alpha = 0.92f),
                    radius = 4.2f * sf,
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
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "miniPulse"
    )

    val miniPath = remember { Path() }
    val eyePath = remember { Path() }

    val colorAnim = tween<Color>(durationMillis = 480, easing = FastOutSlowInEasing)
    val topColor by animateColorAsState(if (isAgentMode) AgentCyan else MelCyan, colorAnim, label = "miniTop")
    val midColor by animateColorAsState(if (isAgentMode) AgentSky else MelViolet, colorAnim, label = "miniMid")
    val botColor by animateColorAsState(if (isAgentMode) AgentOrange else MelPink, colorAnim, label = "miniBot")

    Box(
        modifier = modifier.size(size + 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .softUnboundedBlur(1.8.dp)
        ) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val blobRadius = (size.toPx() / 2f) * (
                if (mood == BlobMood.SPEAKING) 0.94f + sin(pulse * 3f) * 0.06f
                else 0.92f + sin(pulse) * 0.035f
            )

            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to midColor.copy(alpha = 0.40f),
                    0.6f to botColor.copy(alpha = 0.14f),
                    1.0f to Color.Transparent,
                    center = center,
                    radius = blobRadius * 1.48f
                ),
                center = center,
                radius = blobRadius * 1.48f
            )

            translate(left = center.x, top = center.y) {
                populateSlimePath(
                    target = miniPath,
                    baseRadius = blobRadius,
                    time = pulse,
                    morphAmp = blobRadius * 0.11f,
                    morphSpeed = if (mood == BlobMood.SPEAKING) 2.6f else 1.0f,
                    points = 28
                )
                drawPath(
                    path = miniPath,
                    brush = Brush.linearGradient(
                        0.0f to topColor.copy(alpha = 0.98f),
                        0.50f to midColor.copy(alpha = 0.94f),
                        1.0f to botColor.copy(alpha = 0.98f),
                        start = Offset(-blobRadius * 0.7f, -blobRadius * 0.8f),
                        end = Offset(blobRadius * 0.7f, blobRadius * 0.8f)
                    )
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.36f),
                    radius = blobRadius * 0.24f,
                    center = Offset(-blobRadius * 0.30f, -blobRadius * 0.32f)
                )
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val blobRadius = (size.toPx() / 2f) * (
                if (mood == BlobMood.SPEAKING) 0.94f + sin(pulse * 3f) * 0.06f
                else 0.92f + sin(pulse) * 0.035f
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
                        style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            val lookX = if (mood == BlobMood.THINKING) sin(pulse * 2f) * 1.4.dp.toPx() else 0f
            val lookY = if (mood == BlobMood.THINKING) (-1.0).dp.toPx() else 0f
            val spacing = blobRadius * 0.26f
            val blinkPhase = (pulse / (2f * PI.toFloat()))
            val blinkScale = if (mood != BlobMood.HAPPY && blinkPhase > 0.90f) {
                (1f - sin(((blinkPhase - 0.90f) / 0.10f) * PI.toFloat()) * 0.88f).coerceAtLeast(0.12f)
            } else {
                1f
            }

            if (mood == BlobMood.HAPPY) {
                drawHappyEyeArc(eyePath, center.x - spacing, center.y, blobRadius * 0.34f, blobRadius * 0.22f, 1.4.dp.toPx())
                drawHappyEyeArc(eyePath, center.x + spacing, center.y, blobRadius * 0.34f, blobRadius * 0.22f, 1.4.dp.toPx())
            } else {
                val ew = (blobRadius * 0.16f).coerceAtLeast(1.8.dp.toPx())
                val eh = (blobRadius * 0.38f * blinkScale).coerceAtLeast(1.6.dp.toPx())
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
