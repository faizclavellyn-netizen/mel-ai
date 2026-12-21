package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ProfileMediaStore
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelTheme
import com.example.ui.theme.PlusJakartaSansFontFamily

/**
 * Shared profile avatar with conic ring:
 * - Dev account: animated rotating prismatic conic gradient border.
 * - Regular account: clean white conic sweep border.
 */
@Composable
fun ProfileAvatarRing(
    displayName: String,
    avatarBitmap: Bitmap?,
    isDev: Boolean,
    size: Dp,
    ringWidth: Dp = 2.dp,
    fontSize: TextUnit = 11.sp,
    contentDescription: String = "Foto profil",
    photoUrl: String? = null,
    avatarData: String? = null,
    modifier: Modifier = Modifier
) {
    val isDark = MelTheme.colors.isDark
    val effectiveBitmap = remember(avatarBitmap, avatarData) {
        avatarBitmap ?: ProfileMediaStore.decodeBase64Bitmap(avatarData)
    }
    val rotation = if (isDev) {
        val infinite = rememberInfiniteTransition(label = "devConicRing")
        val deg by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "devConicDeg"
        )
        deg
    } else {
        0f
    }

    val ringColors = if (isDev) {
        listOf(
            Color(0xFF38D9F5),
            Color(0xFF6366F1),
            Color(0xFFC4ACFF),
            Color(0xFFEC4899),
            Color(0xFFF97316),
            Color(0xFFFDE047),
            Color(0xFF38D9F5)
        )
    } else {
        if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.96f),
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.72f),
                Color.White.copy(alpha = 0.22f),
                Color.White.copy(alpha = 0.96f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 1f),
                Color(0xFFDDE3F0),
                Color.White.copy(alpha = 0.95f),
                Color(0xFFCFD6E6),
                Color.White.copy(alpha = 1f)
            )
        }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .rotate(rotation)
        ) {
            val strokePx = ringWidth.toPx()
            drawCircle(
                brush = Brush.sweepGradient(ringColors),
                style = Stroke(width = strokePx)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(ringWidth + 1.dp)
                .clip(CircleShape)
                .background(Color(0xFF191F2E)),
            contentAlignment = Alignment.Center
        ) {
            if (effectiveBitmap != null) {
                Image(
                    bitmap = effectiveBitmap.asImageBitmap(),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (!photoUrl.isNullOrBlank() && photoUrl.startsWith("https://")) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = initialsOf(displayName),
                    color = Color.White,
                    fontSize = fontSize,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PlusJakartaSansFontFamily
                )
            }
        }
    }
}

@Composable
fun DevBadgePill(modifier: Modifier = Modifier) {
    val isDark = MelTheme.colors.isDark
    val borderBrush = Brush.linearGradient(
        listOf(
            Color(0xFF38D9F5),
            Color(0xFFC4ACFF),
            Color(0xFFEC4899),
            Color(0xFFF97316)
        )
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (isDark) Color(0xFF141824) else Color(0xFFF6F8FF)
            )
            .border(1.dp, borderBrush, RoundedCornerShape(999.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "DEV",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            color = if (isDark) Color(0xFFE6F4FF) else Color(0xFF1C2438)
        )
    }
}
