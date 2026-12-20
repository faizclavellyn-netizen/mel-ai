package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.ui.components.AuthDivider
import com.example.ui.components.AuthInfoDialog
import com.example.ui.components.AuthInteriorField
import com.example.ui.components.AuthSegmentedTabs
import com.example.ui.components.AuthTabMode
import com.example.ui.components.GoogleLogoGlyph
import com.example.ui.components.LiquidBackdrop
import com.example.ui.components.MelAuthBlobGlyph
import com.example.ui.components.MelCoinIcon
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

    var showHelpDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }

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

    val cardAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(260),
        label = "card_alpha"
    )
    val cardScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.95f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 340f),
        label = "card_scale"
    )
    val cardTranslateY by animateFloatAsState(
        targetValue = if (entered) 0f else 14f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 340f),
        label = "card_ty"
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

    val cardShape = RoundedCornerShape(26.dp)
    val specularBorder = Brush.linearGradient(
        colors = listOf(colors.borderStrong, colors.borderHairline, colors.borderSubtle)
    )

    Box(modifier = Modifier.fillMaxSize()) {
        LiquidBackdrop(isAgentMode = false)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
        ) {
            // Top bar with subtle brand pill & theme switcher
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.glassSurface,
                    modifier = Modifier.border(1.dp, colors.borderHairline, CircleShape)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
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

                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.glassSurface)
                        .border(1.dp, colors.borderHairline, CircleShape)
                        .testTag("auth_theme_toggle")
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (isDarkTheme) "Ganti ke mode terang" else "Ganti ke mode gelap",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Centered scrollable modal card (faithful to HTML .auth-modal)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = cardShape,
                    color = colors.glassMenu,
                    shadowElevation = if (colors.isDark) 0.dp else 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 396.dp)
                        .graphicsLayer {
                            alpha = cardAlpha
                            scaleX = cardScale
                            scaleY = cardScale
                            translationY = cardTranslateY.dp.toPx()
                        }
                        .border(1.dp, specularBorder, cardShape)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // .auth-head
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MelAuthBlobGlyph(
                                isThinking = isLoading || isCheckingSession,
                                isHappy = blobHappy,
                                onTap = { blobHappy = true },
                                size = 46.dp
                            )

                            Text(
                                text = if (activeTab == AuthTabMode.LOGIN) {
                                    "Masuk ke Mel AI"
                                } else {
                                    "Buat akun Mel AI"
                                },
                                style = TextStyle(
                                    fontFamily = NewsreaderFontFamily,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textPrimary,
                                    letterSpacing = (-0.5).sp
                                ),
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = if (activeTab == AuthTabMode.LOGIN) {
                                    "Simpan riwayat percakapan dan akses saldo Mel Coin kamu."
                                } else {
                                    "Mulai gratis dengan 5.000 Mel Coin dan sinkronisasi cloud."
                                },
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }

                        // .auth-tabs
                        AuthSegmentedTabs(
                            selectedTab = activeTab,
                            onSelectTab = { next ->
                                activeTab = next
                                errorMessage = null
                            }
                        )

                        // .google-auth-btn (glass surface matching HTML)
                        Surface(
                            onClick = { startGoogleAuth(validateTerms = activeTab == AuthTabMode.REGISTER) },
                            enabled = !isLoading && !isCheckingSession,
                            shape = RoundedCornerShape(14.dp),
                            color = colors.glassSurface,
                            shadowElevation = if (colors.isDark) 0.dp else 4.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .border(1.dp, colors.borderHairline, RoundedCornerShape(14.dp))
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
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary
                                    )
                                } else {
                                    GoogleLogoGlyph(modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = if (activeTab == AuthTabMode.LOGIN) {
                                            "Lanjutkan dengan Google"
                                        } else {
                                            "Daftar dengan Google"
                                        },
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }

                        // .auth-divider
                        AuthDivider(
                            text = if (activeTab == AuthTabMode.LOGIN) {
                                "detail akses akun"
                            } else {
                                "lengkapi profil baru"
                            }
                        )

                        // Interior login/register form panel (matching HTML .auth-form rhythm)
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = {
                                (fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 8 }) togetherWith
                                    (fadeOut(tween(150)) + slideOutVertically(tween(160)) { -it / 10 })
                            },
                            label = "auth_interior_switch"
                        ) { tab ->
                            if (tab == AuthTabMode.LOGIN) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    AuthInteriorField(
                                        label = "Metode autentikasi",
                                        leading = {
                                            Icon(
                                                imageVector = Icons.Rounded.VerifiedUser,
                                                contentDescription = "Keamanan akun",
                                                tint = colors.ok,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        },
                                        title = "Akun Google (OAuth 2.0)",
                                        subtitle = "Terverifikasi melalui Credential Manager",
                                        trailing = {
                                            Surface(
                                                shape = CircleShape,
                                                color = colors.ok.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = "Aman",
                                                    fontFamily = PlusJakartaSansFontFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.ok,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    )

                                    AuthInteriorField(
                                        label = "Sinkronisasi cloud",
                                        leading = {
                                            Icon(
                                                imageVector = Icons.Rounded.CloudDone,
                                                contentDescription = "Sinkronisasi cloud",
                                                tint = MelViolet,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        },
                                        title = "Percakapan & saldo Mel Coin",
                                        subtitle = "Tersimpan otomatis di semua perangkat"
                                    )

                                    // .auth-row-meta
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
                                                .clickable { showHelpDialog = true }
                                                .padding(horizontal = 6.dp)
                                                .testTag("auth_forgot_link")
                                        ) {
                                            Text(
                                                text = "Bantuan masuk?",
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.textSecondary,
                                                textDecoration = TextDecoration.Underline
                                            )
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    // Editable Nama Tampilan input matching HTML #authNameField
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Nama tampilan (opsional)",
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
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (nameFocused) colors.glassSurface else colors.bgHover)
                                                .border(
                                                    width = 1.dp,
                                                    color = if (nameFocused) colors.borderStrong else colors.borderSubtle,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .padding(horizontal = 12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PersonOutline,
                                                contentDescription = null,
                                                tint = colors.textMuted,
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Box(modifier = Modifier.weight(1f)) {
                                                if (displayNameInput.isEmpty()) {
                                                    Text(
                                                        text = "Mis. Raka Pratama",
                                                        fontFamily = PlusJakartaSansFontFamily,
                                                        fontSize = 13.5.sp,
                                                        color = colors.textMuted
                                                    )
                                                }
                                                BasicTextField(
                                                    value = displayNameInput,
                                                    onValueChange = { displayNameInput = it.take(120) },
                                                    singleLine = true,
                                                    textStyle = TextStyle(
                                                        fontFamily = PlusJakartaSansFontFamily,
                                                        fontSize = 13.5.sp,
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
                                    }

                                    AuthInteriorField(
                                        label = "Bonus pengguna baru",
                                        leading = { MelCoinIcon(size = 22.dp) },
                                        title = "5.000 Mel Coin gratis",
                                        subtitle = "Langsung aktif untuk Percakapan & Agent",
                                        trailing = {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = "Aktif otomatis",
                                                tint = colors.ok,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    )

                                    // Terms checkbox row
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
                                                .clickable { showTermsDialog = true }
                                                .padding(horizontal = 6.dp)
                                        ) {
                                            Text(
                                                text = "Baca",
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.textSecondary,
                                                textDecoration = TextDecoration.Underline
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // .auth-error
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
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.danger.copy(alpha = 0.08f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }

                        // .auth-submit-btn
                        Surface(
                            onClick = { startGoogleAuth(validateTerms = activeTab == AuthTabMode.REGISTER) },
                            enabled = !isLoading && !isCheckingSession,
                            shape = RoundedCornerShape(14.dp),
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
                                if (isLoading || isCheckingSession) {
                                    CircularProgressIndicator(
                                        color = colors.textInverse,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(19.dp)
                                    )
                                } else {
                                    Text(
                                        text = if (activeTab == AuthTabMode.LOGIN) "Masuk" else "Daftar Sekarang",
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textInverse
                                    )
                                }
                            }
                        }

                        // .auth-note
                        Text(
                            text = "Masuk aman menggunakan akun Google & Firebase Auth — kata sandi tidak pernah disimpan di aplikasi ini.",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = "©2028 MEL AI | RIZVERSE.ID",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 10.5.sp,
                    color = colors.textMuted,
                    letterSpacing = 0.6.sp
                )
            }
        }
    }

    if (showHelpDialog) {
        AuthInfoDialog(
            title = "Bantuan Masuk Mel AI",
            paragraphs = listOf(
                "Mel AI menggunakan autentikasi Google (OAuth 2.0) untuk keamanan terbaik tanpa perlu menghafal kata sandi baru.",
                "Jika kamu mengalami kendala saat masuk, pastikan koneksi internet aktif, akun Google sudah terdaftar di perangkat, lalu tekan \"Lanjutkan dengan Google\".",
                "Jika lupa kata sandi akun Google, kamu dapat memulihkannya langsung melalui halaman pemulihan akun Google."
            ),
            onDismiss = { showHelpDialog = false }
        )
    }

    if (showTermsDialog) {
        AuthInfoDialog(
            title = "Ketentuan & Privasi",
            paragraphs = listOf(
                "Riwayat percakapan, preferensi model, tema, dan saldo Mel Coin disimpan secara pribadi berdasarkan akun Google kamu.",
                "Akun lain tidak dapat membaca atau mengubah percakapanmu. Kamu dapat keluar atau menghapus percakapan kapan saja dari dalam aplikasi.",
                "Lampiran gambar atau berkas yang kamu kirim hanya digunakan untuk memproses permintaan AI yang sedang aktif."
            ),
            onDismiss = { showTermsDialog = false }
        )
    }
}
