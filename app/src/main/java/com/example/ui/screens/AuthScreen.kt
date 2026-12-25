package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.core.attemptAutoSignIn
import com.example.core.onGoogleSignInClicked
import com.example.ui.components.AuthSegmentedTabs
import com.example.ui.components.AuthTabMode
import com.example.ui.components.FluidGlassCircleButton
import com.example.ui.components.FluidGlassPill
import com.example.ui.components.GoogleLogoGlyph
import com.example.ui.components.LiquidBackdrop
import com.example.ui.components.MelAuthBlobGlyph
import com.example.ui.components.MelCoinIcon
import com.example.ui.components.fluidGlass
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.delay

const val MEL_AUTH_PREFS = "mel_auth_prefs"
const val KEY_REMEMBER_SESSION = "remember_session"
const val KEY_PENDING_DISPLAY_NAME = "pending_display_name"

@Composable
fun AuthScreen(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(MEL_AUTH_PREFS, Context.MODE_PRIVATE)
    }
    val colors = MelTheme.colors

    var activeTab by remember { mutableStateOf(AuthTabMode.LOGIN) }
    var displayNameInput by remember { mutableStateOf("") }
    var nameFocused by remember { mutableStateOf(false) }
    var rememberSession by remember {
        mutableStateOf(prefs.getBoolean(KEY_REMEMBER_SESSION, true))
    }
    var acceptedTerms by remember { mutableStateOf(true) }

    var isLoading by remember { mutableStateOf(false) }
    var isCheckingSession by remember { mutableStateOf(rememberSession) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var blobHappy by remember { mutableStateOf(false) }
    var entered by remember { mutableStateOf(false) }

    // Inline expandable info (zero popup dialogs on the login screen)
    var showInlineHelp by remember { mutableStateOf(false) }
    var showInlineTerms by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        entered = true
        if (rememberSession) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isCheckingSession = false
                    onAuthSuccess()
                },
                onUnauthenticated = {
                    isCheckingSession = false
                },
                scope = scope
            )
        } else {
            isCheckingSession = false
        }
    }

    LaunchedEffect(blobHappy) {
        if (blobHappy) {
            delay(1200)
            blobHappy = false
        }
    }

    val contentAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(320),
        label = "auth_alpha"
    )
    val contentTranslateY by animateFloatAsState(
        targetValue = if (entered) 0f else 18f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 320f),
        label = "auth_ty"
    )

    fun startGoogleAuth(validateTerms: Boolean) {
        if (isLoading || isCheckingSession) return
        if (validateTerms && !acceptedTerms) {
            errorMessage = "Setujui Ketentuan & Privasi untuk melanjutkan pendaftaran."
            return
        }
        errorMessage = null

        val trimmedName = displayNameInput.trim().take(120)
        prefs.edit().apply {
            putBoolean(KEY_REMEMBER_SESSION, rememberSession)
            if (activeTab == AuthTabMode.REGISTER && trimmedName.isNotEmpty()) {
                putString(KEY_PENDING_DISPLAY_NAME, trimmedName)
            } else {
                remove(KEY_PENDING_DISPLAY_NAME)
            }
            apply()
        }

        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed ambient liquid canvas — no modal popup card
        LiquidBackdrop(isAgentMode = false)

        // Subtle atmospheric top aura behind the MelAI character
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            MelCyan.copy(alpha = if (colors.isDark) 0.18f else 0.14f),
                            MelViolet.copy(alpha = if (colors.isDark) 0.12f else 0.08f),
                            Color.Transparent
                        ),
                        radius = 760f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
        ) {
            // Minimal edge-to-edge top bar with Liquid Glass pills
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                FluidGlassPill(
                    selected = false,
                    chromaticRim = true
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(MelCyan, MelViolet, MelPink))
                                )
                        )
                        Text(
                            text = "Mel AI",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    }
                }

                FluidGlassCircleButton(
                    onClick = onToggleTheme,
                    visualSize = 42.dp,
                    modifier = Modifier.testTag("auth_theme_toggle")
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (isDarkTheme) "Ganti ke mode terang" else "Ganti ke mode gelap",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Open, breathable full-screen auth layout (ZERO popup card)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .graphicsLayer {
                        alpha = contentAlpha
                        translationY = contentTranslateY.dp.toPx()
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(28.dp))

                    // Hero character blob floating directly on the open canvas
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(92.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            MelCyan.copy(alpha = if (colors.isDark) 0.28f else 0.18f),
                                            MelViolet.copy(alpha = if (colors.isDark) 0.18f else 0.10f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        MelAuthBlobGlyph(
                            isThinking = isLoading || isCheckingSession,
                            isHappy = blobHappy,
                            onTap = { blobHappy = true },
                            size = 64.dp
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically { it / 6 }) togetherWith
                                (fadeOut(tween(140)) + slideOutVertically { -it / 8 })
                        },
                        label = "auth_hero_title"
                    ) { tab ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (tab == AuthTabMode.LOGIN) {
                                    "Masuk ke Mel AI"
                                } else {
                                    "Mulai dengan Mel AI"
                                },
                                style = TextStyle(
                                    fontFamily = NewsreaderFontFamily,
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textPrimary,
                                    letterSpacing = (-0.8).sp
                                ),
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = if (tab == AuthTabMode.LOGIN) {
                                    "Asisten AI & MelChat tersinkronisasi aman di satu akun Google."
                                } else {
                                    "Gratis 5.000 Mel Coin untuk Percakapan, Agent & sinkronisasi cloud."
                                },
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(30.dp))

                    // Draggable Optical Liquid Glass Segmented Pill (Masuk <-> Daftar)
                    AuthSegmentedTabs(
                        selectedTab = activeTab,
                        onSelectTab = { next ->
                            activeTab = next
                            errorMessage = null
                            showInlineHelp = false
                            showInlineTerms = false
                        }
                    )

                    Spacer(Modifier.height(22.dp))

                    // Tab-specific minimal open-canvas controls
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            (fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 8 }) togetherWith
                                (fadeOut(tween(140)) + slideOutVertically(tween(160)) { -it / 10 })
                        },
                        label = "auth_mode_fields"
                    ) { tab ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (tab == AuthTabMode.REGISTER) {
                                // Clean Liquid Glass capsule input for optional display name
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .fluidGlass(
                                            shape = CircleShape,
                                            selected = nameFocused,
                                            accentTint = if (nameFocused) MelCyan else null,
                                            chromaticRim = nameFocused,
                                            cornerRadiusDp = 999.dp
                                        )
                                        .padding(horizontal = 18.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonOutline,
                                        contentDescription = null,
                                        tint = if (nameFocused) MelCyan else colors.textMuted,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (displayNameInput.isEmpty()) {
                                            Text(
                                                text = "Nama tampilan (opsional)",
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontSize = 14.sp,
                                                color = colors.textMuted
                                            )
                                        }
                                        BasicTextField(
                                            value = displayNameInput,
                                            onValueChange = { displayNameInput = it.take(120) },
                                            singleLine = true,
                                            textStyle = TextStyle(
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontSize = 14.sp,
                                                color = colors.textPrimary
                                            ),
                                            cursorBrush = SolidColor(colors.textPrimary),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .onFocusChanged { nameFocused = it.isFocused }
                                                .testTag("auth_name_input")
                                        )
                                    }
                                }

                                // Compact inline bonus pill
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .fluidGlass(shape = CircleShape, cornerRadiusDp = 999.dp)
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    MelCoinIcon(size = 18.dp)
                                    Text(
                                        text = "Bonus 5.000 Mel Coin aktif otomatis",
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary
                                    )
                                }
                            } else {
                                // Subtle flat feature strip — no stacked popup boxes
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VerifiedUser,
                                            contentDescription = null,
                                            tint = colors.ok,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Google OAuth 2.0",
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontSize = 12.sp,
                                            color = colors.textSecondary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(3.dp)
                                            .clip(CircleShape)
                                            .background(colors.textMuted.copy(alpha = 0.5f))
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDone,
                                            contentDescription = null,
                                            tint = MelViolet,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Sinkronisasi Cloud",
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontSize = 12.sp,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    // Primary Liquid Glass Google Auth Pill
                    FluidGlassPill(
                        selected = true,
                        chromaticRim = true,
                        accentTint = MelCyan,
                        onClick = {
                            if (!isLoading && !isCheckingSession) {
                                startGoogleAuth(validateTerms = activeTab == AuthTabMode.REGISTER)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (isLoading || isCheckingSession) {
                                CircularProgressIndicator(
                                    color = colors.textPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = if (isCheckingSession) "Memeriksa sesi…" else "Menghubungkan…",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textPrimary
                                )
                            } else {
                                GoogleLogoGlyph(modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(11.dp))
                                Text(
                                    text = if (activeTab == AuthTabMode.LOGIN) {
                                        "Lanjutkan dengan Google"
                                    } else {
                                        "Daftar dengan Google"
                                    },
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Secondary solid high-contrast submit CTA pill
                    Surface(
                        onClick = { startGoogleAuth(validateTerms = activeTab == AuthTabMode.REGISTER) },
                        enabled = !isLoading && !isCheckingSession,
                        shape = CircleShape,
                        color = colors.accentSolid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("auth_submit_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text(
                                text = if (activeTab == AuthTabMode.LOGIN) "Masuk Sekarang" else "Buat Akun Baru",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textInverse
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Remember / Terms row directly on open canvas
                    if (activeTab == AuthTabMode.LOGIN) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        rememberSession = !rememberSession
                                        prefs.edit().putBoolean(KEY_REMEMBER_SESSION, rememberSession).apply()
                                    }
                                    .padding(end = 6.dp)
                                    .testTag("auth_remember_checkbox")
                            ) {
                                Checkbox(
                                    checked = rememberSession,
                                    onCheckedChange = { checked ->
                                        rememberSession = checked
                                        prefs.edit().putBoolean(KEY_REMEMBER_SESSION, checked).apply()
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = colors.accentSolid,
                                        checkmarkColor = colors.textInverse,
                                        uncheckedColor = colors.textMuted
                                    ),
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Ingat saya",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 12.5.sp,
                                    color = colors.textSecondary
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showInlineHelp = !showInlineHelp }
                                    .padding(horizontal = 6.dp)
                                    .testTag("auth_forgot_link")
                            ) {
                                Text(
                                    text = if (showInlineHelp) "Tutup bantuan" else "Bantuan masuk?",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textSecondary,
                                    textDecoration = TextDecoration.Underline
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showInlineHelp,
                            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                        ) {
                            Text(
                                text = "Mel AI memakai autentikasi Google (OAuth 2.0) tanpa kata sandi terpisah. Pastikan koneksi internet aktif dan akun Google sudah terdaftar di HP ini, lalu ketuk Lanjutkan dengan Google.",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Start,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                                    .fluidGlass(shape = RoundedCornerShape(16.dp), cornerRadiusDp = 16.dp)
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        acceptedTerms = !acceptedTerms
                                        if (acceptedTerms) errorMessage = null
                                    }
                                    .padding(end = 6.dp)
                                    .testTag("auth_terms_checkbox")
                            ) {
                                Checkbox(
                                    checked = acceptedTerms,
                                    onCheckedChange = { checked ->
                                        acceptedTerms = checked
                                        if (checked) errorMessage = null
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = colors.accentSolid,
                                        checkmarkColor = colors.textInverse,
                                        uncheckedColor = colors.textMuted
                                    ),
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Setuju Ketentuan & Privasi",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 12.5.sp,
                                    color = colors.textSecondary
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showInlineTerms = !showInlineTerms }
                                    .padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = if (showInlineTerms) "Tutup" else "Baca",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textSecondary,
                                    textDecoration = TextDecoration.Underline
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showInlineTerms,
                            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                        ) {
                            Text(
                                text = "Riwayat percakapan, tema, dan saldo Mel Coin tersimpan pribadi berdasarkan akun Google kamu. Lampiran hanya diproses untuk permintaan AI yang sedang aktif, dan kamu dapat keluar kapan saja.",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = colors.textSecondary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                                    .fluidGlass(shape = RoundedCornerShape(16.dp), cornerRadiusDp = 16.dp)
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }

                    // Inline error banner
                    AnimatedVisibility(
                        visible = !errorMessage.isNullOrBlank(),
                        enter = fadeIn(tween(180)) + slideInVertically { -it / 4 },
                        exit = fadeOut(tween(120))
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = colors.danger,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.danger.copy(alpha = 0.10f))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                // Bottom footer anchored cleanly at the edge of the open canvas
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 28.dp, bottom = 8.dp)
                ) {
                    Text(
                        text = "Kata sandi Google tidak pernah disimpan di aplikasi ini.",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 11.sp,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "©2028 MEL AI | RIZVERSE.ID",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 10.5.sp,
                        color = colors.textMuted.copy(alpha = 0.8f),
                        letterSpacing = 0.8.sp
                    )
                }
            }
        }
    }
}
