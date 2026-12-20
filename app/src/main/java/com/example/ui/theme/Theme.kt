package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp

private val MelDarkColorScheme = darkColorScheme(
    primary = DarkAccentSolid,
    onPrimary = DarkTextInverse,
    secondary = MelViolet,
    onSecondary = DarkTextInverse,
    tertiary = MelPink,
    background = DarkBgPage,
    onBackground = DarkTextPrimary,
    surface = DarkGlassComposer,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkGlassSurface,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorderHairline,
    outlineVariant = DarkBorderSubtle,
    error = DarkDanger
)

private val MelLightColorScheme = lightColorScheme(
    primary = LightAccentSolid,
    onPrimary = LightTextInverse,
    secondary = MelDeepViolet,
    onSecondary = LightTextInverse,
    tertiary = MelPink,
    background = LightBgPage,
    onBackground = LightTextPrimary,
    surface = LightGlassComposer,
    onSurface = LightTextPrimary,
    surfaceVariant = LightGlassSurface,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorderHairline,
    outlineVariant = LightBorderSubtle,
    error = LightDanger
)

val MelShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object MelTheme {
    val colors: MelColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMelColors.current
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MelAiTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val melColors = if (darkTheme) DarkMelColors else LightMelColors
    val m3Colors = if (darkTheme) MelDarkColorScheme else MelLightColorScheme

    CompositionLocalProvider(
        LocalMelColors provides melColors,
        LocalRippleConfiguration provides null
    ) {
        MaterialTheme(
            colorScheme = m3Colors,
            typography = MelTypography,
            shapes = MelShapes,
            content = content
        )
    }
}
