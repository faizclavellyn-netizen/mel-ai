package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.CotStepItem
import com.example.core.CotStepKind
import com.example.core.CotStepParser
import com.example.ui.theme.AgentWarmOrange
import com.example.ui.theme.MelDeepViolet
import com.example.ui.theme.MelTheme
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily

@Composable
fun ChainOfThoughtTimeline(
    steps: List<String>,
    activeStepIndex: Int,
    isThinking: Boolean,
    expanded: Boolean,
    durationText: String?,
    isAgentMode: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val parsedSteps = remember(steps) {
        steps.mapNotNull { CotStepParser.parseSingleLine(it) }
    }
    if (parsedSteps.isEmpty()) return

    val colors = MelTheme.colors
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = tween(220),
        label = "cotChevron"
    )

    val infinite = rememberInfiniteTransition(label = "cotShimmer")
    val shimmerOffset by infinite.animateFloat(
        initialValue = -200f,
        targetValue = 500f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )
    val iconPulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(720),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cotIconPulse"
    )

    val accentColor = if (isAgentMode) AgentWarmOrange else MelDeepViolet
    val activeStep = if (isThinking) {
        parsedSteps.getOrNull(activeStepIndex.coerceIn(0, parsedSteps.lastIndex))
    } else null

    val labelText = when {
        isThinking && activeStep != null -> activeStep.title
        isThinking -> "Sedang berpikir…"
        !durationText.isNullOrBlank() -> "${parsedSteps.size} langkah selesai · $durationText"
        else -> "${parsedSteps.size} langkah berpikir"
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onToggleExpand)
                .heightIn(min = 48.dp)
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = if (expanded) "Tutup langkah berpikir" else "Buka langkah berpikir",
                tint = colors.textMuted,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(rotation)
            )
            Spacer(Modifier.width(6.dp))
            if (isThinking && activeStep != null) {
                val activeTint = CotStepParser.accentTintFor(activeStep.kind, colors.isDark)
                Icon(
                    imageVector = cotVectorIconFor(activeStep.kind),
                    contentDescription = null,
                    tint = activeTint,
                    modifier = Modifier
                        .size(14.dp)
                        .scale(iconPulse)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = labelText,
                style = if (isThinking) {
                    TextStyle(
                        fontFamily = NewsreaderFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = 14.sp,
                        brush = Brush.linearGradient(
                            colors = listOf(colors.textMuted, colors.textPrimary, accentColor, colors.textMuted),
                            start = Offset(shimmerOffset, 0f),
                            end = Offset(shimmerOffset + 220f, 0f)
                        )
                    )
                } else {
                    TextStyle(
                        fontFamily = NewsreaderFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = 14.sp,
                        color = colors.textMuted
                    )
                },
                maxLines = 1
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(240)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(220)) + fadeOut(tween(180))
        ) {
            Row(
                modifier = Modifier
                    .padding(start = 10.dp, bottom = 8.dp)
                    .height(IntrinsicSize.Min)
            ) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp)
                        .background(colors.borderSubtle)
                )
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    parsedSteps.forEachIndexed { idx, step ->
                        val isDone = !isThinking || idx < activeStepIndex
                        val isActive = isThinking && idx == activeStepIndex
                        CotStepRow(
                            step = step,
                            isDone = isDone,
                            isActive = isActive,
                            pulseScale = if (isActive) iconPulse else 1f
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CotStepRow(
    step: CotStepItem,
    isDone: Boolean,
    isActive: Boolean,
    pulseScale: Float
) {
    val colors = MelTheme.colors
    val tint = CotStepParser.accentTintFor(step.kind, colors.isDark)
    val badgeBg = when {
        isActive -> tint.copy(alpha = if (colors.isDark) 0.24f else 0.16f)
        isDone -> tint.copy(alpha = if (colors.isDark) 0.14f else 0.10f)
        else -> colors.borderSubtle.copy(alpha = 0.45f)
    }
    val iconTint = when {
        isActive -> tint
        isDone -> tint.copy(alpha = 0.88f)
        else -> colors.textMuted.copy(alpha = 0.55f)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .scale(pulseScale)
                .clip(RoundedCornerShape(8.dp))
                .background(badgeBg)
                .then(
                    if (isActive) {
                        Modifier.border(
                            width = 1.dp,
                            color = tint.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(8.dp)
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = cotVectorIconFor(step.kind),
                contentDescription = step.title,
                tint = iconTint,
                modifier = Modifier.size(14.5.dp)
            )
        }

        Text(
            text = step.title,
            style = TextStyle(
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = when {
                    isActive -> colors.textPrimary
                    isDone -> colors.textSecondary
                    else -> colors.textMuted
                }
            ),
            modifier = Modifier
                .weight(1f)
                .alpha(
                    when {
                        isActive -> 1f
                        isDone -> 0.84f
                        else -> 0.48f
                    }
                )
        )
    }
}

private fun cotVectorIconFor(kind: CotStepKind): ImageVector = when (kind) {
    CotStepKind.FOUNDATION -> CotSvgIcons.Foundation
    CotStepKind.STRUCTURE -> CotSvgIcons.Structure
    CotStepKind.DESIGN -> CotSvgIcons.Design
    CotStepKind.READ_DOC -> CotSvgIcons.ReadDoc
    CotStepKind.IMAGE -> CotSvgIcons.ImageRef
    CotStepKind.CODE -> CotSvgIcons.Code
    CotStepKind.TERMINAL -> CotSvgIcons.Terminal
    CotStepKind.DATA -> CotSvgIcons.Data
    CotStepKind.SIMPLIFY -> CotSvgIcons.Simplify
    CotStepKind.VERIFY -> CotSvgIcons.Verify
    CotStepKind.WRITE -> CotSvgIcons.Write
    CotStepKind.PLAN -> CotSvgIcons.Plan
}

private object CotSvgIcons {
    private val Stroke = SolidColor(Color.White)

    private fun svgIcon(
        name: String,
        draw: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(draw).build()

    val Foundation: ImageVector by lazy {
        svgIcon("cot_foundation") {
            path(
                fill = null,
                stroke = Stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(3f, 8f)
                lineTo(12f, 13f)
                lineTo(21f, 8f)
                close()
                moveTo(3f, 12.5f)
                lineTo(12f, 17.5f)
                lineTo(21f, 12.5f)
                moveTo(3f, 16.5f)
                lineTo(12f, 21f)
                lineTo(21f, 16.5f)
            }
        }
    }

    val Structure: ImageVector by lazy {
        svgIcon("cot_structure") {
            path(
                fill = null,
                stroke = Stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 4f); lineTo(20f, 4f); lineTo(20f, 9f); lineTo(4f, 9f); close()
                moveTo(4f, 12f); lineTo(10.5f, 12f); lineTo(10.5f, 20f); lineTo(4f, 20f); close()
                moveTo(13.5f, 12f); lineTo(20f, 12f); lineTo(20f, 20f); lineTo(13.5f, 20f); close()
            }
        }
    }

    val Design: ImageVector by lazy {
        svgIcon("cot_design") {
            path(
                fill = null,
                stroke = Stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                curveTo(7f, 3f, 3f, 7f, 3f, 12f)
                curveTo(3f, 17f, 7f, 21f, 12f, 21f)
                curveTo(13.7f, 21f, 14.5f, 19.7f, 14.5f, 18.5f)
                curveTo(14.5f, 17.4f, 15.3f, 16.5f, 16.5f, 16.5f)
                lineTo(18f, 16.5f)
                curveTo(19.7f, 16.5f, 21f, 15.1f, 21f, 13.4f)
                curveTo(21f, 7.6f, 17f, 3f, 12f, 3f)
                close()
                moveTo(8f, 10.5f); lineTo(8.01f, 10.5f)
                moveTo(12f, 7.5f); lineTo(12.01f, 7.5f)
                moveTo(16f, 10.5f); lineTo(16.01f, 10.5f)
            }
        }
    }

    val ReadDoc: ImageVector by lazy {
        svgIcon("cot_read_doc") {
            path(
                fill = null,
                stroke = Stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 3f); lineTo(14f, 3f); lineTo(19f, 8f); lineTo(19f, 21f); lineTo(6f, 21f); close()
                moveTo(14f, 3f); lineTo(14f, 8f); lineTo(19f, 8f)
                moveTo(9.5f, 12.5f); lineTo(15.5f, 12.5f)
                moveTo(9.5f, 16.5f); lineTo(14f, 16.5f)
            }
        }
    }

    val ImageRef: ImageVector by lazy {
        svgIcon("cot_image_ref") {
            path(
                fill = null,
                stroke = Stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 19f); lineTo(4f, 19f); close()
                moveTo(4f, 16f); lineTo(9f, 11f); lineTo(13.5f, 15.5f); lineTo(16.5f, 12.5f); lineTo(20f, 16f)
                moveTo(8.5f, 9f); lineTo(8.51f, 9f)
            }
        }
    }

    val Code: ImageVector by lazy {
        svgIcon("cot_code") {
            path(
                fill = null,
                stroke = Stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 7f); lineTo(3f, 12f); lineTo(8f, 17f)
                moveTo(16f, 7f); lineTo(21f, 12f); lineTo(16f, 17f)
                moveTo(13.5f, 5f); lineTo(10.5f, 19f)
            }
        }
    }

    val Terminal: ImageVector by lazy {
        svgIcon("cot_terminal") {
            path(
                fill = null,
                stroke = Stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 19f); lineTo(4f, 19f); close()
                moveTo(7.5f, 9.5f); lineTo(10.5f, 12f); lineTo(7.5f, 14.5f)
                moveTo(12.5f, 14.5f); lineTo(16.5f, 14.5f)
            }
        }
    }

    val Data: ImageVector by lazy {
        svgIcon("cot_data") {
            path(
                fill = null,
                stroke = Stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 6.5f)
                curveTo(5f, 4.8f, 8.1f, 3.5f, 12f, 3.5f)
                curveTo(15.9f, 3.5f, 19f, 4.8f, 19f, 6.5f)
                curveTo(19f, 8.2f, 15.9f, 9.5f, 12f, 9.5f)
                curveTo(8.1f, 9.5f, 5f, 8.2f, 5f, 6.5f)
                close()
                moveTo(5f, 6.5f); lineTo(5f, 17.5f)
                curveTo(5f, 19.2f, 8.1f, 20.5f, 12f, 20.5f)
                curveTo(15.9f, 20.5f, 19f, 19.2f, 19f, 17.5f)
                lineTo(19f, 6.5f)
                moveTo(5f, 12f)
                curveTo(5f, 13.7f, 8.1f, 15f, 12f, 15f)
                curveTo(15.9f, 15f, 19f, 13.7f, 19f, 12f)
            }
        }
    }

    val Simplify: ImageVector by lazy {
        svgIcon("cot_simplify") {
            path(
                fill = null,
                stroke = Stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f); lineTo(13.8f, 8.2f); lineTo(19f, 10f); lineTo(13.8f, 11.8f)
                lineTo(12f, 17f); lineTo(10.2f, 11.8f); lineTo(5f, 10f); lineTo(10.2f, 8.2f); close()
                moveTo(18.5f, 15.5f); lineTo(19.2f, 17.8f); lineTo(21.5f, 18.5f); lineTo(19.2f, 19.2f)
                lineTo(18.5f, 21.5f); lineTo(17.8f, 19.2f); lineTo(15.5f, 18.5f); lineTo(17.8f, 17.8f); close()
            }
        }
    }

    val Verify: ImageVector by lazy {
        svgIcon("cot_verify") {
            path(
                fill = null,
                stroke = Stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                lineTo(19f, 12f)
                curveTo(19f, 16.5f, 15.8f, 19.6f, 12f, 21f)
                curveTo(8.2f, 19.6f, 5f, 16.5f, 5f, 12f)
                lineTo(5f, 6f)
                close()
                moveTo(9f, 12f); lineTo(11.2f, 14.2f); lineTo(15.5f, 9.8f)
            }
        }
    }

    val Write: ImageVector by lazy {
        svgIcon("cot_write") {
            path(
                fill = null,
                stroke = Stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 20f); lineTo(8.5f, 19f); lineTo(18.5f, 9f); lineTo(15f, 5.5f); lineTo(5f, 15.5f); close()
                moveTo(13.5f, 7f); lineTo(17f, 10.5f)
            }
        }
    }

    val Plan: ImageVector by lazy {
        svgIcon("cot_plan") {
            path(
                fill = null,
                stroke = Stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                curveTo(8.4f, 3f, 5.5f, 5.9f, 5.5f, 9.5f)
                curveTo(5.5f, 11.8f, 6.7f, 13.8f, 8.6f, 15f)
                lineTo(8.6f, 17.5f)
                lineTo(15.4f, 17.5f)
                lineTo(15.4f, 15f)
                curveTo(17.3f, 13.8f, 18.5f, 11.8f, 18.5f, 9.5f)
                curveTo(18.5f, 5.9f, 15.6f, 3f, 12f, 3f)
                close()
                moveTo(9.5f, 20.5f); lineTo(14.5f, 20.5f)
            }
        }
    }
}
