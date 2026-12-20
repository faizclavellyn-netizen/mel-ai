package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MAX_MEL_CREDITS
import com.example.data.MelModelMode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.PlusJakartaSansFontFamily
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSheet(
    displayName: String,
    email: String,
    credits: Long,
    currentModel: MelModelMode,
    onResetCredits: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MelTheme.colors
    val formattedCredits = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).format(credits)
    val fillFraction = (credits.toFloat() / MAX_MEL_CREDITS.toFloat()).coerceIn(0f, 1f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.glassMenu,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Brush.sweepGradient(listOf(MelCyan, MelViolet, MelPink, MelCyan)))
                        .padding(2.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(43.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1A1F2E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initialsOf(displayName),
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            fontFamily = PlusJakartaSansFontFamily
                        )
                    }
                }
                Column {
                    Text(
                        text = displayName.ifBlank { "Pengguna Mel" },
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = colors.textPrimary
                    )
                    if (email.isNotBlank()) {
                        Text(
                            text = email,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.5.sp,
                            color = colors.textMuted
                        )
                    }
                }
            }

            // Credit Box
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.bgHover,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MelCoinIcon(size = 22.dp)
                            Text(
                                text = "Kredit AI",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = colors.textSecondary
                            )
                        }
                        Text(
                            text = formattedCredits,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = colors.textPrimary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(colors.borderSubtle)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fillFraction)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(MelCyan, MelViolet, MelPink)))
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "-${currentModel.creditCost} / chat ${currentModel.shortName}",
                            fontSize = 11.5.sp,
                            color = colors.textMuted,
                            fontFamily = PlusJakartaSansFontFamily
                        )
                        TextButton(
                            onClick = onResetCredits,
                            modifier = Modifier.testTag("credit_reset_button")
                        ) {
                            Text(
                                text = "Reset",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Akun Google",
                    fontSize = 12.5.sp,
                    color = colors.textSecondary,
                    fontFamily = PlusJakartaSansFontFamily
                )
                Text(
                    text = "Mel Pro",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    fontFamily = PlusJakartaSansFontFamily
                )
            }

            HorizontalDivider(color = colors.borderSubtle)

            Surface(
                onClick = onSignOut,
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("logout_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Keluar",
                        tint = colors.danger,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Keluar",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = colors.danger
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "M"
    }
}
