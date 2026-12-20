package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.delay

enum class AuthTabMode {
    LOGIN,
    REGISTER
}

/**
 * Mini gradient Mel Blob matching the HTML auth modal header mark,
 * with ambient breathing, periodic eye blink, and interactive happy tap bounce.
 */
@Composable
fun MelAuthBlobGlyph(
    isThinking: Boolean,
    isHappy: Boolean,
    onTap: () -> Unit,
    size: Dp = 46.dp,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "mel_auth_blob")
    val floatOffset by infinite.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_offset"
    )
    val haloAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo_angle"
    )

    var blinking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3200)
            blinking = true
            delay(140)
            blinking = false
        }
    }

    val bounce = remember { Animatable(1f) }
    LaunchedEffect(isHappy) {
        if (isHappy) {
            bounce.animateTo(1.16f, spring(dampingRatio = 0.45f, stiffness = 500f))
            bounce.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 360f))
        }
    }

    val colors = MelTheme.colors

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 28.dp),
                onClickLabel = "Sapa Mel",
                onClick = onTap
            )
    ) {
        Canvas(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = bounce.value
                    scaleY = bounce.value
                    translationY = floatOffset.dp.toPx()
                }
        ) {
            val d = this.size.minDimension
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Soft outer aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MelViolet.copy(alpha = if (colors.isDark) 0.34f else 0.28f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = d * 0.56f
                ),
                radius = d * 0.56f,
                center = center
            )

            // Thinking spinning halo
            if (isThinking) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            MelCyan,
                            MelViolet,
                            MelPink,
                            Color.Transparent
                        ),
                        center = center
                    ),
                    startAngle = haloAngle,
                    sweepAngle = 220f,
                    useCenter = false,
                    topLeft = Offset(center.x - d * 0.49f, center.y - d * 0.49f),
                    size = Size(d * 0.98f, d * 0.98f),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Core Mel gradient orb (#38d9f5 -> #c4acff -> #ff9ec6)
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(MelCyan, MelViolet, MelPink),
                    start = Offset(d * 0.12f, d * 0.12f),
                    end = Offset(d * 0.88f, d * 0.88f)
                ),
                radius = d * 0.41f,
                center = center
            )

            // Specular highlight gloss
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.48f), Color.Transparent),
                    center = Offset(center.x - d * 0.12f, center.y - d * 0.16f),
                    radius = d * 0.22f
                ),
                topLeft = Offset(center.x - d * 0.26f, center.y - d * 0.30f),
                size = Size(d * 0.34f, d * 0.26f)
            )

            // Signature white pill eyes
            val eyeW = d * 0.074f
            val eyeH = when {
                blinking -> d * 0.025f
                isHappy -> d * 0.12f
                else -> d * 0.155f
            }
            val spacing = d * 0.095f
            val eyeCenterY = center.y + if (isHappy) -d * 0.015f else 0f
            val cr = CornerRadius(eyeW / 2f, eyeW / 2f)

            drawRoundRect(
                color = Color.White,
                topLeft = Offset(center.x - spacing - eyeW / 2f, eyeCenterY - eyeH / 2f),
                size = Size(eyeW, eyeH),
                cornerRadius = cr
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(center.x + spacing - eyeW / 2f, eyeCenterY - eyeH / 2f),
                size = Size(eyeW, eyeH),
                cornerRadius = cr
            )
        }
    }
}

/**
 * Exact 4-path Google "G" emblem matching the user's HTML auth modal SVG.
 */
@Composable
fun GoogleLogoGlyph(modifier: Modifier = Modifier) {
    val bluePath = remember {
        PathParser().parsePathString(
            "M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"
        ).toPath()
    }
    val greenPath = remember {
        PathParser().parsePathString(
            "M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"
        ).toPath()
    }
    val yellowPath = remember {
        PathParser().parsePathString(
            "M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l3.66-2.84z"
        ).toPath()
    }
    val redPath = remember {
        PathParser().parsePathString(
            "M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z"
        ).toPath()
    }

    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        withTransform({ scale(sx, sy, pivot = Offset.Zero) }) {
            drawPath(bluePath, color = Color(0xFF4285F4))
            drawPath(greenPath, color = Color(0xFF34A853))
            drawPath(yellowPath, color = Color(0xFFFBBC05))
            drawPath(redPath, color = Color(0xFFEA4335))
        }
    }
}

/**
 * Segmented glass tab bar matching HTML `.auth-tabs` / `.auth-tab`.
 */
@Composable
fun AuthSegmentedTabs(
    selectedTab: AuthTabMode,
    onSelectTab: (AuthTabMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.bgHover)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        AuthSegmentTabItem(
            label = "Masuk",
            selected = selectedTab == AuthTabMode.LOGIN,
            onClick = { onSelectTab(AuthTabMode.LOGIN) },
            modifier = Modifier
                .weight(1f)
                .testTag("auth_tab_login")
        )
        AuthSegmentTabItem(
            label = "Daftar",
            selected = selectedTab == AuthTabMode.REGISTER,
            onClick = { onSelectTab(AuthTabMode.REGISTER) },
            modifier = Modifier
                .weight(1f)
                .testTag("auth_tab_register")
        )
    }
}

@Composable
private fun AuthSegmentTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) colors.glassSurfaceHover else Color.Transparent,
        animationSpec = tween(180),
        label = "auth_tab_bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) colors.textPrimary else colors.textSecondary,
        animationSpec = tween(180),
        label = "auth_tab_fg"
    )
    val shape = RoundedCornerShape(9.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .then(
                if (selected && !colors.isDark) {
                    Modifier.shadow(2.dp, shape, ambientColor = Color(0x142D3A60), spotColor = Color(0x142D3A60))
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(bg)
            .then(
                if (selected) Modifier.border(0.75.dp, colors.borderHairline, shape) else Modifier
            )
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 13.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor
        )
    }
}

/**
 * Hairline divider with centered label matching HTML `.auth-divider`.
 */
@Composable
fun AuthDivider(
    text: String,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(colors.borderSubtle)
        )
        Text(
            text = text,
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 11.5.sp,
            color = colors.textMuted
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(colors.borderSubtle)
        )
    }
}

/**
 * Compact interior field box matching HTML `.auth-field` + `.auth-input` styling.
 */
@Composable
fun AuthInteriorField(
    label: String,
    leading: @Composable () -> Unit,
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = colors.textSecondary,
            modifier = Modifier.padding(start = 2.dp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.bgHover)
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            leading()
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 11.5.sp,
                        color = colors.textMuted
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

/**
 * Liquid-glass informational dialog used for "Lupa akses?" and "Ketentuan & Privasi".
 */
@Composable
fun AuthInfoDialog(
    title: String,
    paragraphs: List<String>,
    onDismiss: () -> Unit
) {
    val colors = MelTheme.colors
    val shape = RoundedCornerShape(24.dp)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = shape,
            color = colors.glassMenu,
            shadowElevation = if (colors.isDark) 0.dp else 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.borderHairline, shape)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = title,
                        style = TextStyle(
                            fontFamily = NewsreaderFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup dialog",
                            tint = colors.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                paragraphs.forEach { text ->
                    Text(
                        text = text,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = colors.textSecondary
                    )
                }

                Spacer(Modifier.height(4.dp))

                Surface(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    color = colors.accentSolid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Mengerti",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textInverse
                        )
                    }
                }
            }
        }
    }
}
