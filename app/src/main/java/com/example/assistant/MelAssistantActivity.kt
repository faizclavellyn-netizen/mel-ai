package com.example.assistant

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.MainActivity
import com.example.core.configureAppCheck
import com.example.data.AppMode
import com.example.data.BlobMood
import com.example.data.MelAiService
import com.example.data.MelModelMode
import com.example.data.ProfileMediaStore
import com.example.data.isDevAccountEmail
import com.example.ui.components.FluidGlassCard
import com.example.ui.components.FluidGlassCircleButton
import com.example.ui.components.FluidGlassPill
import com.example.ui.components.MarkdownText
import com.example.ui.components.MelBlobCanvas
import com.example.ui.components.MelIcons
import com.example.ui.components.MelMiniBlobAvatar
import com.example.ui.components.ProfileAvatarRing
import com.example.ui.components.fluidGlass
import com.example.ui.theme.AgentCyan
import com.example.ui.theme.MelAiTheme
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Asisten MelAI floating overlay with:
 * - True frosted Android 12+ background blur + richer frosted glass pills/bubbles
 * - Elastic "ping-pong" bottom-to-center MelBlob intro with bottom pulsing gradient wave
 * - "Ketuk karakter Mel AI" prompt that triggers expressive HAPPY animation before revealing controls
 * - Top-left Close (X) and Top-right Fullscreen buttons framing the chat area
 * - Transparent borderless AI replies on the left (with Mel character + Salin/Bagikan)
 * - Frosted Fluid Glass user bubbles on the right (with read-only profile avatar)
 * - Soft feathered top/bottom scroll fades (no harsh cut edges)
 */
class MelAssistantActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        // Enable real system frosted blur behind the assistant window on Android 12+ when supported by OEM
        val supportsCrossWindowBlur = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val enabled = runCatching { windowManager.isCrossWindowBlurEnabled }.getOrDefault(false)
            if (enabled) {
                runCatching {
                    window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    window.attributes = window.attributes.apply {
                        blurBehindRadius = 42
                    }
                    window.setBackgroundBlurRadius(36)
                }
            }
            enabled
        } else {
            false
        }

        val initialPrompt = intent?.getStringExtra(MelAssistantHelper.EXTRA_INITIAL_PROMPT).orEmpty()

        setContent {
            val isDark = isSystemInDarkTheme()
            MelAiTheme(darkTheme = isDark) {
                MelAssistantExperience(
                    initialPrompt = initialPrompt,
                    hasNativeWindowBlur = supportsCrossWindowBlur,
                    onOpenMainApp = {
                        val mainIntent = Intent(this, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        }
                        runCatching { startActivity(mainIntent) }
                        finish()
                    },
                    onDismiss = { finish() }
                )
            }
        }
    }
}

private enum class AssistantFlowPhase {
    INTRO_BOUNCE,
    HAPPY_TRANSITION,
    ACTIVE
}

private enum class AssistantVoiceStage {
    IDLE,
    LISTENING,
    THINKING,
    ERROR
}

private data class AssistantChatTurn(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val badge: String? = null,
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

@Composable
private fun MelAssistantExperience(
    initialPrompt: String,
    hasNativeWindowBlur: Boolean,
    onOpenMainApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MelTheme.colors
    val aiService = remember { MelAiService() }

    // Read-only current user profile for user chat bubbles
    val authUser = remember { runCatching { Firebase.auth.currentUser }.getOrNull() }
    val userAvatarBitmap = remember(authUser?.uid) {
        val uid = authUser?.uid.orEmpty()
        if (uid.isNotBlank()) ProfileMediaStore.loadAvatar(context, uid) else null
    }
    val userDisplayName = remember(authUser) {
        authUser?.displayName?.takeIf { it.isNotBlank() } ?: "Kamu"
    }
    val isDevUser = remember(authUser) {
        isDevAccountEmail(authUser?.email, authUser?.isEmailVerified ?: false)
    }

    var flowPhase by remember {
        mutableStateOf(
            if (initialPrompt.isNotBlank()) AssistantFlowPhase.ACTIVE
            else AssistantFlowPhase.INTRO_BOUNCE
        )
    }
    var voiceStage by remember { mutableStateOf(AssistantVoiceStage.IDLE) }
    var inputText by remember { mutableStateOf("") }
    var statusHint by remember { mutableStateOf("Tanya atau perintah MelAI…") }
    var introReady by remember { mutableStateOf(false) }

    val turns = remember { mutableStateListOf<AssistantChatTurn>() }
    val listState = rememberLazyListState()

    // Ping-pong elastic bounce animation states for the intro blob
    val introOffsetY = remember { Animatable(420f) }
    val introRotation = remember { Animatable(-210f) }
    val introScaleX = remember { Animatable(0.76f) }
    val introScaleY = remember { Animatable(1.24f) }

    val recognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        } else null
    }

    fun scrollToLatest() {
        if (turns.isNotEmpty()) {
            scope.launch {
                runCatching { listState.animateScrollToItem(turns.lastIndex) }
            }
        }
    }

    fun handleResolvedAction(action: AssistantActionResult, allowAiIntentFallback: Boolean) {
        when (action) {
            is AssistantActionResult.AppLaunched -> {
                voiceStage = AssistantVoiceStage.IDLE
                statusHint = "Membuka ${action.appName}…"
                turns.add(
                    AssistantChatTurn(
                        isUser = false,
                        badge = "Membuka ${action.appName}",
                        text = "MelAI langsung membuka **${action.appName}** untuk kamu."
                    )
                )
                scrollToLatest()
                scope.launch {
                    delay(800L)
                    onDismiss()
                }
            }

            is AssistantActionResult.SettingsOpened -> {
                voiceStage = AssistantVoiceStage.IDLE
                turns.add(
                    AssistantChatTurn(
                        isUser = false,
                        badge = action.pageName,
                        text = "MelAI langsung membuka **${action.pageName}**."
                    )
                )
                scrollToLatest()
                scope.launch {
                    delay(650L)
                    onDismiss()
                }
            }

            is AssistantActionResult.AgentTaskDispatched -> {
                voiceStage = AssistantVoiceStage.IDLE
                turns.add(
                    AssistantChatTurn(
                        isUser = false,
                        badge = "Agen Otomatisasi",
                        text = action.summary
                    )
                )
                scrollToLatest()
                scope.launch {
                    delay(480L)
                    onDismiss()
                }
            }

            is AssistantActionResult.AccessibilityRequired -> {
                voiceStage = AssistantVoiceStage.IDLE
                turns.add(
                    AssistantChatTurn(
                        isUser = false,
                        badge = "Aksesibilitas Opsional",
                        text = "Untuk **${action.actionLabel}**, aktifkan dulu fitur opsional **Mode Agen Aksesibilitas** di **Pengaturan MelAI → Asisten Digital MelAI**."
                    )
                )
                scrollToLatest()
            }

            is AssistantActionResult.AlarmScheduled -> {
                voiceStage = AssistantVoiceStage.IDLE
                turns.add(
                    AssistantChatTurn(
                        isUser = false,
                        badge = action.label,
                        text = "**${action.label}** lewat aplikasi Jam Android."
                    )
                )
                scrollToLatest()
                scope.launch {
                    delay(1100L)
                    onDismiss()
                }
            }

            is AssistantActionResult.TimerScheduled -> {
                voiceStage = AssistantVoiceStage.IDLE
                turns.add(
                    AssistantChatTurn(
                        isUser = false,
                        badge = action.label,
                        text = "**${action.label}** lewat aplikasi Jam Android."
                    )
                )
                scrollToLatest()
                scope.launch {
                    delay(1100L)
                    onDismiss()
                }
            }

            is AssistantActionResult.YouTubeSearchOpened -> {
                voiceStage = AssistantVoiceStage.IDLE
                turns.add(
                    AssistantChatTurn(
                        isUser = false,
                        badge = "YouTube • ${action.query}",
                        text = "Mencari **${action.query}** di YouTube."
                    )
                )
                scrollToLatest()
                scope.launch {
                    delay(900L)
                    onDismiss()
                }
            }

            is AssistantActionResult.WebSearchOpened -> {
                voiceStage = AssistantVoiceStage.IDLE
                turns.add(
                    AssistantChatTurn(
                        isUser = false,
                        badge = "Google • ${action.query}",
                        text = "Membuka pencarian web untuk **${action.query}**."
                    )
                )
                scrollToLatest()
                scope.launch {
                    delay(900L)
                    onDismiss()
                }
            }

            is AssistantActionResult.WhatsAppDraftOpened -> {
                voiceStage = AssistantVoiceStage.IDLE
                turns.add(
                    AssistantChatTurn(
                        isUser = false,
                        badge = "Draft WhatsApp siap",
                        text = "Draft pesan sudah dibuka di WhatsApp:\n\n> ${action.message}"
                    )
                )
                scrollToLatest()
                scope.launch {
                    delay(1200L)
                    onDismiss()
                }
            }

            is AssistantActionResult.AppNotFound -> {
                voiceStage = AssistantVoiceStage.IDLE
                statusHint = "Tanya atau perintah MelAI…"
                turns.add(
                    AssistantChatTurn(
                        isUser = false,
                        text = "Belum menemukan aplikasi **${action.requestedName}** di HP ini. Coba sebut nama aplikasinya dengan jelas."
                    )
                )
                scrollToLatest()
            }

            is AssistantActionResult.NeedsAi -> {
                voiceStage = AssistantVoiceStage.THINKING
                statusHint = "Memahami maksudmu…"
                scrollToLatest()
                scope.launch {
                    // Layer 2: understand casual wording / typos / slang via fast JSON intent classifier
                    if (allowAiIntentFallback) {
                        val intentJson = aiService.classifyAssistantIntent(action.prompt)
                        if (!intentJson.isNullOrBlank()) {
                            val resolved = MelAssistantActionExecutor.tryExecuteAiIntent(context, intentJson)
                            if (resolved != null && resolved !is AssistantActionResult.NeedsAi) {
                                handleResolvedAction(resolved, allowAiIntentFallback = false)
                                return@launch
                            }
                        }
                    }

                    statusHint = "Berpikir…"
                    val aiTurnId = UUID.randomUUID().toString()
                    turns.add(
                        AssistantChatTurn(
                            id = aiTurnId,
                            isUser = false,
                            text = "",
                            isStreaming = true
                        )
                    )
                    scrollToLatest()
                    runCatching {
                        aiService.streamReply(
                            appMode = AppMode.CHAT,
                            modelMode = MelModelMode.MEL_3_LYRIA,
                            priorHistory = emptyList(),
                            userPrompt = "Jawab dalam Bahasa Indonesia yang jernih, ramah, dan ringkas (langsung ke inti, boleh pakai poin singkat jika perlu):\n${action.prompt}",
                            attachments = emptyList(),
                            onFirstChunk = {
                                statusHint = "Menulis jawaban…"
                            },
                            onTextUpdate = { updated ->
                                val idx = turns.indexOfFirst { it.id == aiTurnId }
                                if (idx >= 0) {
                                    turns[idx] = turns[idx].copy(text = updated, isStreaming = true)
                                }
                            }
                        )
                    }.onSuccess { finalText ->
                        voiceStage = AssistantVoiceStage.IDLE
                        statusHint = "Tanya lagi…"
                        val idx = turns.indexOfFirst { it.id == aiTurnId }
                        if (idx >= 0) {
                            turns[idx] = turns[idx].copy(
                                text = turns[idx].text.ifBlank { finalText },
                                isStreaming = false
                            )
                        }
                        scrollToLatest()
                    }.onFailure { err ->
                        voiceStage = AssistantVoiceStage.ERROR
                        statusHint = "Gagal terhubung"
                        val idx = turns.indexOfFirst { it.id == aiTurnId }
                        if (idx >= 0) {
                            turns[idx] = turns[idx].copy(
                                text = err.message ?: "Tidak bisa terhubung ke otak MelAI saat ini.",
                                isStreaming = false,
                                isError = true
                            )
                        }
                        scrollToLatest()
                    }
                }
            }
        }
    }

    fun executeCommand(rawPrompt: String) {
        val clean = rawPrompt.trim()
        if (clean.isEmpty()) return
        if (flowPhase != AssistantFlowPhase.ACTIVE) {
            flowPhase = AssistantFlowPhase.ACTIVE
        }
        inputText = ""
        turns.add(AssistantChatTurn(isUser = true, text = clean))
        scrollToLatest()

        val initialAction = MelAssistantActionExecutor.tryExecute(context, clean)
        handleResolvedAction(initialAction, allowAiIntentFallback = true)
    }

    fun startVoiceListening() {
        val sr = recognizer
        if (sr == null) {
            statusHint = "Layanan suara tidak tersedia"
            voiceStage = AssistantVoiceStage.IDLE
            return
        }
        val listenIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        voiceStage = AssistantVoiceStage.LISTENING
        statusHint = "Mendengarkan…"
        runCatching { sr.startListening(listenIntent) }.onFailure {
            voiceStage = AssistantVoiceStage.IDLE
            statusHint = "Tanya atau perintah MelAI…"
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceListening()
        } else {
            voiceStage = AssistantVoiceStage.IDLE
            statusHint = "Mode ketik aktif"
        }
    }

    DisposableEffect(recognizer) {
        if (recognizer != null) {
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    voiceStage = AssistantVoiceStage.LISTENING
                    statusHint = "Mendengarkan…"
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    if (voiceStage == AssistantVoiceStage.LISTENING) statusHint = "Memproses suara…"
                }

                override fun onError(error: Int) {
                    if (voiceStage == AssistantVoiceStage.LISTENING) {
                        voiceStage = AssistantVoiceStage.IDLE
                        statusHint = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH,
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Tidak ada suara terdeteksi"
                            SpeechRecognizer.ERROR_NETWORK,
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Koneksi terputus saat mendengar"
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Layanan suara sedang sibuk"
                            SpeechRecognizer.ERROR_AUDIO -> "Mikrofon sedang dipakai app lain"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Izinkan mic untuk suara"
                            else -> "Ketuk mic untuk bicara"
                        }
                    }
                }

                override fun onResults(results: Bundle?) {
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (spoken.isNotEmpty()) {
                        executeCommand(spoken)
                    } else {
                        voiceStage = AssistantVoiceStage.IDLE
                        statusHint = "Tanya atau perintah MelAI…"
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotEmpty() && voiceStage == AssistantVoiceStage.LISTENING) {
                        inputText = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        onDispose {
            runCatching { recognizer?.destroy() }
        }
    }

    // Playful ping-pong elastic bounce entrance when triggered by Power/Home
    LaunchedEffect(Unit) {
        if (initialPrompt.isNotBlank()) {
            executeCommand(initialPrompt)
            return@LaunchedEffect
        }
        // Launch upward past center while rotating slightly
        launch {
            introOffsetY.animateTo(
                targetValue = -46f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
            // Elastic ping-pong bounce settling into center
            introOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.42f,
                    stiffness = 280f
                )
            )
        }
        launch {
            introRotation.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.56f,
                    stiffness = 210f
                )
            )
        }
        launch {
            // Rubber squash & stretch sequence on ping-pong bounce
            introScaleX.animateTo(0.84f, tween(180))
            introScaleX.animateTo(1.16f, tween(130))
            introScaleX.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 260f))
        }
        launch {
            introScaleY.animateTo(1.18f, tween(180))
            introScaleY.animateTo(0.84f, tween(130))
            introScaleY.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 260f))
        }
        delay(420L)
        introReady = true
    }

    // Trigger expressive transition when user taps the center Mel AI blob
    fun onTapIntroBlob() {
        if (flowPhase != AssistantFlowPhase.INTRO_BOUNCE) return
        flowPhase = AssistantFlowPhase.HAPPY_TRANSITION
        scope.launch {
            delay(560L)
            flowPhase = AssistantFlowPhase.ACTIVE
            delay(140L)
            if (MelAssistantHelper.hasRecordAudioPermission(context)) {
                startVoiceListening()
            } else {
                statusHint = "Ketuk mic atau ketik perintah…"
            }
        }
    }

    BackHandler { onDismiss() }

    val infinite = rememberInfiniteTransition(label = "assistantPulseGlow")
    val glowPulse by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulseAlpha"
    )
    val glowShift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowWaveShift"
    )
    val promptAlpha by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tapPromptPulse"
    )
    val micScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(620, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pillMicScale"
    )

    // Bottom Mel AI gradient glow height: tall & airy during intro, shorter when input bar is active!
    val glowHeight by animateDpAsState(
        targetValue = if (flowPhase == AssistantFlowPhase.ACTIVE) 118.dp else 250.dp,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 200f),
        label = "bottomGlowHeight"
    )
    // Deeper frosted milk-glass fallback when OEM disables window blur (e.g. Samsung Galaxy A06 5G)
    val scrimAlpha by animateFloatAsState(
        targetValue = if (hasNativeWindowBlur) {
            if (flowPhase == AssistantFlowPhase.ACTIVE) {
                if (colors.isDark) 0.56f else 0.40f
            } else {
                if (colors.isDark) 0.42f else 0.28f
            }
        } else {
            if (flowPhase == AssistantFlowPhase.ACTIVE) {
                if (colors.isDark) 0.86f else 0.80f
            } else {
                if (colors.isDark) 0.78f else 0.70f
            }
        },
        animationSpec = tween(380),
        label = "assistantScrimAlpha"
    )

    val pillBlobMood = when (voiceStage) {
        AssistantVoiceStage.LISTENING -> BlobMood.SPEAKING
        AssistantVoiceStage.THINKING -> BlobMood.THINKING
        else -> BlobMood.IDLE
    }

    val quickChips = remember {
        listOf("Buka YouTube", "Buka Mobile Legends", "Alarm 06:00", "Caption IG")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (colors.isDark) Color(0xFF0A0C12).copy(alpha = scrimAlpha)
                else Color(0xFFEEF2F9).copy(alpha = scrimAlpha)
            )
    ) {
        // Bottom pulsing Mel AI signature gradient glow (stays alive & shortens when input is visible)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(glowHeight)
                .alpha(glowPulse * if (flowPhase == AssistantFlowPhase.ACTIVE) 0.78f else 0.95f)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to MelViolet.copy(alpha = 0.26f + glowShift * 0.10f),
                        0.78f to MelCyan.copy(alpha = 0.34f + (1f - glowShift) * 0.12f),
                        1.0f to MelPink.copy(alpha = 0.42f)
                    )
                )
        )

        // INTRO & HAPPY TRANSITION PHASE (Centered ping-pong Mel AI character blob)
        AnimatedVisibility(
            visible = flowPhase != AssistantFlowPhase.ACTIVE,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(240)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (introReady && flowPhase == AssistantFlowPhase.INTRO_BOUNCE) {
                                onTapIntroBlob()
                            }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                translationY = introOffsetY.value
                                rotationZ = introRotation.value
                                scaleX = introScaleX.value
                                scaleY = introScaleY.value
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onTapIntroBlob() }
                            )
                            .testTag("assistant_intro_blob")
                    ) {
                        MelBlobCanvas(
                            mood = if (flowPhase == AssistantFlowPhase.HAPPY_TRANSITION) {
                                BlobMood.HAPPY
                            } else {
                                BlobMood.IDLE
                            },
                            isAgentMode = false,
                            isDarkMode = colors.isDark,
                            size = 156.dp,
                            onClick = { onTapIntroBlob() }
                        )
                    }

                    AnimatedVisibility(
                        visible = introReady && flowPhase == AssistantFlowPhase.INTRO_BOUNCE,
                        enter = fadeIn(tween(320)) + slideInVertically(initialOffsetY = { it / 2 }),
                        exit = fadeOut(tween(180))
                    ) {
                        Text(
                            text = "Ketuk karakter Mel AI",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp,
                            letterSpacing = 0.2.sp,
                            color = colors.textPrimary.copy(alpha = promptAlpha),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(horizontal = 24.dp)
                                .testTag("assistant_tap_prompt")
                        )
                    }
                }
            }
        }

        // ACTIVE PHASE (Top-Left X, Top-Right Fullscreen, Transparent Scrolling Chat, Fluid Frosted Input Pill)
        AnimatedVisibility(
            visible = flowPhase == AssistantFlowPhase.ACTIVE,
            enter = fadeIn(tween(260)) + slideInVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialOffsetY = { it / 5 }
            ),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Top Boundaries: Close (X) on LEFT, Fullscreen Expand on RIGHT
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FluidGlassCircleButton(
                        onClick = onDismiss,
                        visualSize = 40.dp,
                        selected = true,
                        modifier = Modifier.testTag("assistant_close_button")
                    ) {
                        Icon(
                            imageVector = MelIcons.Close,
                            contentDescription = "Tutup Asisten MelAI",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    FluidGlassPill(frostedOverlay = true) {
                        Text(
                            text = "Asisten MelAI",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }

                    FluidGlassCircleButton(
                        onClick = onOpenMainApp,
                        visualSize = 40.dp,
                        selected = true,
                        modifier = Modifier.testTag("assistant_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = MelIcons.Expand,
                            contentDescription = "Buka Mel AI layar penuh",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Transparent Chat Area with Soft Feathered Top & Bottom Scroll Fades
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0.00f to Color.Transparent,
                                    0.07f to Color.Black,
                                    0.91f to Color.Black,
                                    1.00f to Color.Transparent
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                ) {
                    if (turns.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MelBlobCanvas(
                                    mood = pillBlobMood,
                                    isAgentMode = voiceStage == AssistantVoiceStage.THINKING,
                                    isDarkMode = colors.isDark,
                                    size = 92.dp,
                                    onClick = {
                                        if (MelAssistantHelper.hasRecordAudioPermission(context)) {
                                            startVoiceListening()
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                )
                                Text(
                                    text = "Ada yang bisa MelAI bantu?",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Ucapkan atau ketik perintah seperti \"Buka Mobile Legends\" atau tanya apa saja.",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.widthIn(max = 300.dp)
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                end = 14.dp,
                                top = 16.dp,
                                bottom = 22.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(turns, key = { it.id }) { turn ->
                                if (turn.isUser) {
                                    // User Bubble (Right): Frosted Fluid Glass bubble + read-only profile avatar
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        FluidGlassCard(
                                            cornerRadius = 20.dp,
                                            frostedOverlay = true,
                                            modifier = Modifier.widthIn(max = 268.dp)
                                        ) {
                                            Text(
                                                text = turn.text,
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 14.sp,
                                                lineHeight = 20.sp,
                                                color = colors.textPrimary,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                            )
                                        }
                                        Spacer(Modifier.size(8.dp))
                                        ProfileAvatarRing(
                                            displayName = userDisplayName,
                                            avatarBitmap = userAvatarBitmap,
                                            isDev = isDevUser,
                                            size = 32.dp,
                                            ringWidth = 1.6.dp,
                                            fontSize = 11.sp,
                                            contentDescription = "Profil pengguna",
                                            photoUrl = authUser?.photoUrl?.toString()
                                        )
                                    }
                                } else {
                                    // Mel AI Reply (Left): Transparent borderless text + animated MelBlob logo + Salin & Bagikan
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Start,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        MelMiniBlobAvatar(
                                            mood = if (turn.isStreaming) BlobMood.THINKING else BlobMood.IDLE,
                                            isAgentMode = turn.isStreaming,
                                            showThinkingHalo = turn.isStreaming,
                                            size = 28.dp,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                        Spacer(Modifier.size(8.dp))
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 18.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (!turn.badge.isNullOrBlank()) {
                                                FluidGlassPill(frostedOverlay = true) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = MelIcons.Sparkle,
                                                            contentDescription = null,
                                                            tint = MelCyan,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Text(
                                                            text = turn.badge,
                                                            fontFamily = PlusJakartaSansFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 11.5.sp,
                                                            color = MelCyan
                                                        )
                                                    }
                                                }
                                            }

                                            if (turn.text.isBlank() && turn.isStreaming) {
                                                Text(
                                                    text = "Mengetik jawaban…",
                                                    fontFamily = PlusJakartaSansFontFamily,
                                                    fontWeight = FontWeight.Medium,
                                                    fontSize = 13.5.sp,
                                                    color = colors.textMuted
                                                )
                                            } else if (turn.isError) {
                                                Text(
                                                    text = turn.text,
                                                    fontFamily = PlusJakartaSansFontFamily,
                                                    fontWeight = FontWeight.Medium,
                                                    fontSize = 13.5.sp,
                                                    color = colors.danger
                                                )
                                            } else {
                                                MarkdownText(
                                                    markdown = turn.text,
                                                    isStreaming = turn.isStreaming,
                                                    onCopyCode = { code ->
                                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                        cm.setPrimaryClip(ClipData.newPlainText("Kode", code))
                                                        Toast.makeText(context, "Kode disalin", Toast.LENGTH_SHORT).show()
                                                    },
                                                    onPreviewCode = { _, _ -> onOpenMainApp() }
                                                )
                                            }

                                            // Salin & Bagikan actions below finished AI message
                                            if (!turn.isStreaming && turn.text.isNotBlank() && !turn.isError) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    FluidGlassPill(
                                                        frostedOverlay = true,
                                                        compactVisual = true,
                                                        onClick = {
                                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                            cm.setPrimaryClip(ClipData.newPlainText("MelAI", turn.text))
                                                            Toast.makeText(context, "Jawaban disalin", Toast.LENGTH_SHORT).show()
                                                        }
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.ContentCopy,
                                                                contentDescription = "Salin jawaban",
                                                                tint = colors.textSecondary,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                            Text(
                                                                text = "Salin",
                                                                fontFamily = PlusJakartaSansFontFamily,
                                                                fontWeight = FontWeight.SemiBold,
                                                                fontSize = 11.5.sp,
                                                                color = colors.textSecondary
                                                            )
                                                        }
                                                    }

                                                    FluidGlassPill(
                                                        frostedOverlay = true,
                                                        compactVisual = true,
                                                        onClick = {
                                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                                type = "text/plain"
                                                                putExtra(Intent.EXTRA_TEXT, turn.text)
                                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                            }
                                                            runCatching {
                                                                context.startActivity(
                                                                    Intent.createChooser(shareIntent, "Bagikan jawaban MelAI")
                                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                                )
                                                            }
                                                        }
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Share,
                                                                contentDescription = "Bagikan jawaban",
                                                                tint = colors.textSecondary,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                            Text(
                                                                text = "Bagikan",
                                                                fontFamily = PlusJakartaSansFontFamily,
                                                                fontWeight = FontWeight.SemiBold,
                                                                fontSize = 11.5.sp,
                                                                color = colors.textSecondary
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Input Dock (Quick Chips + Frosted Fluid Glass Input Pill)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                        .align(Alignment.CenterHorizontally)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (turns.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickChips.forEach { chip ->
                                FluidGlassPill(
                                    frostedOverlay = true,
                                    onClick = { executeCommand(chip) }
                                ) {
                                    Text(
                                        text = chip,
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fluidGlass(
                                shape = CircleShape,
                                selected = voiceStage == AssistantVoiceStage.LISTENING || inputText.isNotEmpty(),
                                frostedOverlay = true,
                                cornerRadiusDp = 999.dp
                            )
                            .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                            .testTag("mel_assistant_overlay_sheet"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (MelAssistantHelper.hasRecordAudioPermission(context)) {
                                        startVoiceListening()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            MelMiniBlobAvatar(
                                mood = pillBlobMood,
                                isAgentMode = voiceStage == AssistantVoiceStage.THINKING || voiceStage == AssistantVoiceStage.LISTENING,
                                showThinkingHalo = voiceStage == AssistantVoiceStage.THINKING,
                                size = 30.dp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 12.dp)
                        ) {
                            if (inputText.isEmpty()) {
                                Text(
                                    text = statusHint,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = when (voiceStage) {
                                        AssistantVoiceStage.LISTENING -> AgentCyan
                                        AssistantVoiceStage.THINKING -> MelViolet
                                        AssistantVoiceStage.ERROR -> colors.danger
                                        else -> colors.textMuted
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp,
                                    color = colors.textPrimary
                                ),
                                cursorBrush = SolidColor(MelCyan),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = {
                                    if (inputText.isNotBlank()) executeCommand(inputText)
                                }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("assistant_input_field")
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FluidGlassCircleButton(
                                onClick = {
                                    if (voiceStage == AssistantVoiceStage.LISTENING) {
                                        runCatching { recognizer?.stopListening() }
                                        voiceStage = AssistantVoiceStage.IDLE
                                        statusHint = "Tanya atau perintah MelAI…"
                                    } else if (MelAssistantHelper.hasRecordAudioPermission(context)) {
                                        startVoiceListening()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                visualSize = 36.dp,
                                selected = voiceStage == AssistantVoiceStage.LISTENING,
                                modifier = Modifier
                                    .scale(if (voiceStage == AssistantVoiceStage.LISTENING) micScale else 1f)
                                    .testTag("assistant_mic_button")
                            ) {
                                Icon(
                                    imageVector = MelIcons.Mic,
                                    contentDescription = "Perintah suara",
                                    tint = if (voiceStage == AssistantVoiceStage.LISTENING) AgentCyan else colors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            FluidGlassCircleButton(
                                onClick = {
                                    if (inputText.isNotBlank()) {
                                        executeCommand(inputText)
                                    } else if (MelAssistantHelper.hasRecordAudioPermission(context)) {
                                        startVoiceListening()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                visualSize = 36.dp,
                                selected = inputText.isNotBlank(),
                                modifier = Modifier.testTag("assistant_send_button")
                            ) {
                                Icon(
                                    imageVector = MelIcons.SendPlane,
                                    contentDescription = "Kirim perintah",
                                    tint = if (inputText.isNotBlank()) MelCyan else colors.textSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
