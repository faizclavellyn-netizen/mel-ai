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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AgentWarmOrange
import com.example.ui.theme.MelDeepViolet
import com.example.ui.theme.MelTheme
import com.example.ui.theme.NewsreaderFontFamily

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
    if (steps.isEmpty()) return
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
    val dotPulse by infinite.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cotDotPulse"
    )

    val accentDot = if (isAgentMode) AgentWarmOrange else MelDeepViolet
    val labelText = when {
        isThinking -> "Sedang berpikir…"
        !durationText.isNullOrBlank() -> "Langkah berpikir · $durationText"
        else -> "Langkah berpikir"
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
            Text(
                text = labelText,
                style = if (isThinking) {
                    TextStyle(
                        fontFamily = NewsreaderFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = 14.sp,
                        brush = Brush.linearGradient(
                            colors = listOf(colors.textMuted, colors.textPrimary, accentDot, colors.textMuted),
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
                }
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(240)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(220)) + fadeOut(tween(180))
        ) {
            Row(
                modifier = Modifier
                    .padding(start = 7.dp, bottom = 6.dp)
                    .height(IntrinsicSize.Min)
            ) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .padding(vertical = 4.dp)
                        .background(colors.borderSubtle)
                )
                Spacer(Modifier.width(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    steps.forEachIndexed { idx, step ->
                        val isDone = !isThinking || idx < activeStepIndex
                        val isActive = isThinking && idx == activeStepIndex
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .scale(if (isActive) dotPulse else 1f)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isActive -> accentDot
                                            isDone -> colors.textMuted.copy(alpha = 0.72f)
                                            else -> colors.borderStrong
                                        }
                                    )
                            )
                            Text(
                                text = step,
                                style = TextStyle(
                                    fontFamily = NewsreaderFontFamily,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    color = if (isActive) colors.textSecondary else colors.textMuted
                                ),
                                modifier = Modifier.alpha(
                                    when {
                                        isActive -> 0.92f
                                        isDone -> 0.68f
                                        else -> 0.42f
                                    }
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
