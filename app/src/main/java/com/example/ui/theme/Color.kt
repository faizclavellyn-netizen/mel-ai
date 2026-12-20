package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Brand & Signature Orb Colors — Chat Mode (Cyan -> Lavender -> Pink)
val MelCyan = Color(0xFF38D9F5)
val MelViolet = Color(0xFFC4ACFF)
val MelPink = Color(0xFFFF9EC6)
val MelSoftPink = Color(0xFFFFBDD7)
val MelDeepViolet = Color(0xFF9E8CFF)

// Agent Mode Shift Colors (Cyan -> Sky -> Orange)
val AgentCyan = Color(0xFF06B6D4)
val AgentSky = Color(0xFF38BDF8)
val AgentOrange = Color(0xFFF97316)
val AgentWarmOrange = Color(0xFFFB923C)
val AgentTeal = Color(0xFF0891B2)

// Light Mode Tokens (pure white canvas so only Blob & Composer glow pop)
val LightBgPage = Color(0xFFFFFFFF)
val LightGlassSurface = Color(0xFFF5F6F9)
val LightGlassSurfaceHover = Color(0xFFECEEF3)
val LightGlassSidebar = Color(0xFFFAFAFC)
val LightGlassComposer = Color(0xFFFFFFFF)
val LightGlassUserBubble = Color(0xFFF1F4FA)
val LightGlassMenu = Color(0xFFFFFFFF)
val LightBorderHairline = Color(0x14141824)
val LightBorderSubtle = Color(0x121E2846)
val LightBorderStrong = Color(0x28141824)
val LightBgHover = Color(0x0E181E2E)
val LightBgActive = Color(0xB8FFFFFF)
val LightTextPrimary = Color(0xFF141824)
val LightTextSecondary = Color(0xFF434B5F)
val LightTextMuted = Color(0xFF656E85)
val LightTextInverse = Color(0xFFFFFFFF)
val LightAccentSolid = Color(0xFF161B28)
val LightCodeBg = Color(0xB3F7F9FF)
val LightCodeBorder = Color(0x1A1E2846)
val LightDanger = Color(0xFFC0392B)
val LightOk = Color(0xFF1F7A53)

// Dark Mode Tokens (matches HTML data-theme="dark" pure OLED black)
val DarkBgPage = Color(0xFF000000)
val DarkGlassSurface = Color(0x14FFFFFF)
val DarkGlassSurfaceHover = Color(0x22FFFFFF)
val DarkGlassSidebar = Color(0xF00B0C0F)
val DarkGlassComposer = Color(0xFF0D0E11)
val DarkGlassUserBubble = Color(0x1CFFFFFF)
val DarkGlassMenu = Color(0xF5111216)
val DarkBorderHairline = Color(0x1FFFFFFF)
val DarkBorderSubtle = Color(0x17FFFFFF)
val DarkBorderStrong = Color(0x3DFFFFFF)
val DarkBgHover = Color(0x12FFFFFF)
val DarkBgActive = Color(0x1CFFFFFF)
val DarkTextPrimary = Color(0xFFF5F5F7)
val DarkTextSecondary = Color(0xFFB8B8C2)
val DarkTextMuted = Color(0xFF84848F)
val DarkTextInverse = Color(0xFF000000)
val DarkAccentSolid = Color(0xFFF5F5F7)
val DarkCodeBg = Color(0xE60E0E11)
val DarkCodeBorder = Color(0x1AFFFFFF)
val DarkDanger = Color(0xFFF08072)
val DarkOk = Color(0xFF78D2A2)

// Terminal Surface (always dark)
val TerminalBg = Color(0xFF0C0D11)
val TerminalText = Color(0xFFD8DEEA)
val TerminalCmd = Color(0xFF7DD3FC)
val TerminalOk = Color(0xFF86EFAC)
val TerminalMuted = Color(0xFF8E96AB)

@Immutable
data class MelColors(
    val isDark: Boolean,
    val bgPage: Color,
    val glassSurface: Color,
    val glassSurfaceHover: Color,
    val glassSidebar: Color,
    val glassComposer: Color,
    val glassUserBubble: Color,
    val glassMenu: Color,
    val borderHairline: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val bgHover: Color,
    val bgActive: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textInverse: Color,
    val accentSolid: Color,
    val codeBg: Color,
    val codeBorder: Color,
    val danger: Color,
    val ok: Color,
    val orb1: Color,
    val orb2: Color,
    val orb3: Color
)

val LightMelColors = MelColors(
    isDark = false,
    bgPage = LightBgPage,
    glassSurface = LightGlassSurface,
    glassSurfaceHover = LightGlassSurfaceHover,
    glassSidebar = LightGlassSidebar,
    glassComposer = LightGlassComposer,
    glassUserBubble = LightGlassUserBubble,
    glassMenu = LightGlassMenu,
    borderHairline = LightBorderHairline,
    borderSubtle = LightBorderSubtle,
    borderStrong = LightBorderStrong,
    bgHover = LightBgHover,
    bgActive = LightBgActive,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textMuted = LightTextMuted,
    textInverse = LightTextInverse,
    accentSolid = LightAccentSolid,
    codeBg = LightCodeBg,
    codeBorder = LightCodeBorder,
    danger = LightDanger,
    ok = LightOk,
    orb1 = Color(0x4D38D9F5),
    orb2 = Color(0x4DBA9EFF),
    orb3 = Color(0x47FF9EC6)
)

val DarkMelColors = MelColors(
    isDark = true,
    bgPage = DarkBgPage,
    glassSurface = DarkGlassSurface,
    glassSurfaceHover = DarkGlassSurfaceHover,
    glassSidebar = DarkGlassSidebar,
    glassComposer = DarkGlassComposer,
    glassUserBubble = DarkGlassUserBubble,
    glassMenu = DarkGlassMenu,
    borderHairline = DarkBorderHairline,
    borderSubtle = DarkBorderSubtle,
    borderStrong = DarkBorderStrong,
    bgHover = DarkBgHover,
    bgActive = DarkBgActive,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textMuted = DarkTextMuted,
    textInverse = DarkTextInverse,
    accentSolid = DarkAccentSolid,
    codeBg = DarkCodeBg,
    codeBorder = DarkCodeBorder,
    danger = DarkDanger,
    ok = DarkOk,
    orb1 = Color(0x1E38D9F5),
    orb2 = Color(0x21B094FF),
    orb3 = Color(0x18FF8CBE)
)

val LocalMelColors = staticCompositionLocalOf { LightMelColors }
