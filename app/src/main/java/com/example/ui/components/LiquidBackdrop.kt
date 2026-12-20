package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.MelTheme

@Composable
fun LiquidBackdrop(
    @Suppress("UNUSED_PARAMETER") isAgentMode: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    val targetBg = if (colors.isDark) Color.Black else Color.White
    val bgColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "pureBackdrop"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    )
}
