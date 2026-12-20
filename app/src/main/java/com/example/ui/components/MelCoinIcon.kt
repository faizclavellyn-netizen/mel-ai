package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelViolet

@Composable
fun MelCoinIcon(
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val d = minOf(this.size.width, this.size.height)
        val center = Offset(d / 2f, d / 2f)
        val rimBrush = Brush.linearGradient(
            colors = listOf(Color(0xFF6CE2F8), MelViolet, MelPink),
            start = Offset.Zero,
            end = Offset(d, d)
        )
        // Outer minted rim
        drawCircle(brush = rimBrush, radius = d * 0.48f, center = center)
        // Inner frosted medallion face
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFFEBE4FF)),
                start = Offset(d * 0.2f, d * 0.1f),
                end = Offset(d * 0.8f, d * 0.9f)
            ),
            radius = d * 0.39f,
            center = center
        )
        // Subtle inner ring
        drawCircle(
            brush = rimBrush,
            radius = d * 0.35f,
            center = center,
            style = Stroke(width = (d * 0.03f).coerceAtLeast(0.7f))
        )
        // Relief blob core
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(MelCyan, Color(0xFFB698FF), Color(0xFFFF8EC0)),
                start = Offset(d * 0.25f, d * 0.25f),
                end = Offset(d * 0.75f, d * 0.75f)
            ),
            radius = d * 0.26f,
            center = center
        )
        // Signature white pill eyes
        val ew = d * 0.072f
        val eh = d * 0.16f
        val spacing = d * 0.088f
        val cr = CornerRadius(ew / 2f, ew / 2f)
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(center.x - spacing - ew / 2f, center.y - eh / 2f),
            size = Size(ew, eh),
            cornerRadius = cr
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(center.x + spacing - ew / 2f, center.y - eh / 2f),
            size = Size(ew, eh),
            cornerRadius = cr
        )
    }
}
