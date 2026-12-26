package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ide B — "Droplet Merge" cinematic splash intro (~1.85s, tap anywhere to skip):
 * 1) Three glossy iridescent droplets (cyan, violet, pink) glide toward center
 * 2) Droplets merge into a squishy slime with soft ripple ring inside a rounded frosted squircle
 * 3) Mini corner droplets detach & glossy brand logo (`| <` wink) shines with diagonal glint
 * 4) Smooth scale-and-fade reveal straight into the full Mel AI interface.
 */
@Composable
fun MelSplashOverlay(
    isDark: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    val blobPath = remember { Path() }
    val sheenPath = remember { Path() }
    val interaction = remember { MutableInteractionSource() }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1850, easing = LinearEasing)
        )
        onFinished()
    }

    val p = progress.value
    val bgColor = if (isDark) Color(0xFF07080D) else Color(0xFFF6F8FD)
    val textPrimary = if (isDark) Color.White else Color(0xFF141824)
    val textMuted = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    // Fade whole splash out cleanly during final 0.80 -> 1.00
    val exitT = ((p - 0.80f) / 0.20f).coerceIn(0f, 1f)
    val easedExit = FastOutSlowInEasing.transform(exitT)
    val rootAlpha = 1f - easedExit
    val rootScale = 1f + easedExit * 0.14f

    // Phase timings
    val mergeT = (p / 0.34f).coerceIn(0f, 1f)
    val easedMerge = FastOutSlowInEasing.transform(mergeT)
    val bounceT = ((p - 0.32f) / 0.28f).coerceIn(0f, 1f)
    val logoRevealT = ((p - 0.44f) / 0.22f).coerceIn(0f, 1f)
    val easedLogoReveal = FastOutSlowInEasing.transform(logoRevealT)
    val wordmarkT = ((p - 0.50f) / 0.18f).coerceIn(0f, 1f)
    val rippleT = ((p - 0.32f) / 0.34f).coerceIn(0f, 1f)
    val glintT = ((p - 0.52f) / 0.24f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = rootAlpha
                scaleX = rootScale
                scaleY = rootScale
            }
            .background(bgColor)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onFinished
            )
            .testTag("mel_splash_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f - 24.dp.toPx()
            val minDim = minOf(size.width, size.height)

            // Ambient soft aurora background bloom
            val bloomAlpha = (0.14f + 0.18f * easedMerge).coerceIn(0f, 0.32f)
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to MelCyan.copy(alpha = bloomAlpha),
                    0.45f to MelViolet.copy(alpha = bloomAlpha * 0.65f),
                    0.75f to MelPink.copy(alpha = bloomAlpha * 0.35f),
                    1.0f to Color.Transparent,
                    center = Offset(cx, cy),
                    radius = minDim * 0.55f
                ),
                center = Offset(cx, cy),
                radius = minDim * 0.55f
            )

            // Expanding soft ripple rings on collision
            if (rippleT in 0.01f..0.99f) {
                val rr = 48.dp.toPx() + rippleT * 116.dp.toPx()
                drawCircle(
                    brush = Brush.linearGradient(listOf(MelCyan, MelViolet, MelPink)),
                    radius = rr,
                    center = Offset(cx, cy),
                    alpha = (1f - rippleT) * 0.55f,
                    style = Stroke(width = (3.dp.toPx() * (1f - rippleT * 0.65f)).coerceAtLeast(1f))
                )
            }

            // Phase 1: Three gliding iridescent droplets merging at center
            if (p < 0.48f) {
                val dropletFade = if (p > 0.34f) (1f - (p - 0.34f) / 0.14f).coerceIn(0f, 1f) else 1f
                val dist = (1f - easedMerge) * minDim * 0.34f
                val spin = (1f - easedMerge) * 1.15f
                val dRadius = (18.dp.toPx() + easedMerge * 8.dp.toPx()) * (0.7f + 0.3f * dropletFade)

                val angles = listOf(-2.25f + spin, -0.15f + spin, 1.95f + spin)
                val colors = listOf(MelCyan, MelViolet, MelPink)

                angles.forEachIndexed { idx, ang ->
                    val dx = cx + cos(ang) * dist
                    val dy = cy + sin(ang) * dist
                    val c = colors[idx]
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to c.copy(alpha = 0.55f * dropletFade),
                            1.0f to Color.Transparent,
                            center = Offset(dx, dy),
                            radius = dRadius * 2.2f
                        ),
                        center = Offset(dx, dy),
                        radius = dRadius * 2.2f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to Color.White.copy(alpha = 0.90f * dropletFade),
                            0.28f to c.copy(alpha = 0.98f * dropletFade),
                            1.0f to colors[(idx + 1) % 3].copy(alpha = 0.92f * dropletFade),
                            center = Offset(dx - dRadius * 0.3f, dy - dRadius * 0.3f),
                            radius = dRadius * 1.35f
                        ),
                        center = Offset(dx, dy),
                        radius = dRadius
                    )
                }
            }

            // Phase 2: Squishy merged jelly blob pulsing before the crisp brand squircle settles
            if (p in 0.30f..0.62f) {
                val jellyAlpha = when {
                    p < 0.36f -> (p - 0.30f) / 0.06f
                    p > 0.48f -> (1f - (p - 0.48f) / 0.14f).coerceIn(0f, 1f)
                    else -> 1f
                }
                val damp = (1f - bounceT)
                val sx = 1f + sin(bounceT * PI.toFloat() * 2.5f) * 0.24f * damp
                val sy = (1f / sx.coerceAtLeast(0.75f))
                val baseR = 46.dp.toPx() * (0.72f + 0.28f * FastOutSlowInEasing.transform((bounceT * 2f).coerceIn(0f, 1f)))

                translate(left = cx, top = cy) {
                    scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
                        blobPath.reset()
                        val pts = 36
                        for (i in 0..pts) {
                            val a = (i.toFloat() / pts) * (2f * PI.toFloat())
                            val w = sin(a * 3f + p * 18f) * 5.dp.toPx() * damp +
                                cos(a * 2f - p * 12f) * 4.dp.toPx() * damp
                            val r = baseR + w
                            val x = cos(a) * r
                            val y = sin(a) * r
                            if (i == 0) blobPath.moveTo(x, y) else blobPath.lineTo(x, y)
                        }
                        blobPath.close()
                        drawPath(
                            path = blobPath,
                            brush = Brush.linearGradient(
                                0.0f to MelCyan.copy(alpha = jellyAlpha),
                                0.50f to MelViolet.copy(alpha = jellyAlpha),
                                1.0f to MelPink.copy(alpha = jellyAlpha),
                                start = Offset(-baseR, -baseR),
                                end = Offset(baseR, baseR)
                            )
                        )
                    }
                }
            }

            // Diagonal glass glint sweep over the squircle tile
            if (glintT in 0.01f..0.99f && easedLogoReveal > 0.2f) {
                val tileHalf = 58.dp.toPx()
                val sweepX = cx - tileHalf * 1.4f + glintT * tileHalf * 2.8f
                sheenPath.reset()
                sheenPath.moveTo(sweepX - 18.dp.toPx(), cy - tileHalf)
                sheenPath.lineTo(sweepX + 8.dp.toPx(), cy - tileHalf)
                sheenPath.lineTo(sweepX - 14.dp.toPx(), cy + tileHalf)
                sheenPath.lineTo(sweepX - 40.dp.toPx(), cy + tileHalf)
                sheenPath.close()
                drawRoundRect(
                    color = Color.White.copy(alpha = (1f - glintT) * 0.22f * easedLogoReveal),
                    topLeft = Offset(cx - tileHalf, cy - tileHalf),
                    size = Size(tileHalf * 2f, tileHalf * 2f),
                    cornerRadius = CornerRadius(30.dp.toPx(), 30.dp.toPx())
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(0.dp))
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .graphicsLayer {
                        val popScale = 0.78f + easedLogoReveal * 0.22f +
                            if (logoRevealT in 0.2f..0.9f) sin((logoRevealT - 0.2f) * PI.toFloat()) * 0.045f else 0f
                        scaleX = popScale
                        scaleY = popScale
                        alpha = easedLogoReveal
                    }
                    .clip(RoundedCornerShape(34.dp))
                    .background(Color(0xFFF6F8FC)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.mel_logo_brand),
                    contentDescription = "Logo Mel AI",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(Modifier.height(18.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.alpha(FastOutSlowInEasing.transform(wordmarkT))
            ) {
                Text(
                    text = "Mel AI",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    letterSpacing = (-0.4).sp
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Teman Cerdas & Kreatifmu",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.5.sp,
                    color = textMuted
                )
            }
        }
    }
}
