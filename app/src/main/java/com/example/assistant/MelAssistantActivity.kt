package com.example.assistant

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.MainActivity
import com.example.core.configureAppCheck
import com.example.data.AppMode
import com.example.data.BlobMood
import com.example.data.MelAiService
import com.example.data.MelModelMode
import com.example.ui.components.FluidGlassCard
import com.example.ui.components.FluidGlassCircleButton
import com.example.ui.components.FluidGlassPill
import com.example.ui.components.MarkdownText
import com.example.ui.components.MelIcons
import com.example.ui.components.MelMiniBlobAvatar
import com.example.ui.components.fluidGlass
import com.example.ui.theme.AgentCyan
import com.example.ui.theme.MelAiTheme
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Compact Google/Gemini-style floating Fluid Liquid Glass pill overlay for Asisten MelAI.
 * Left: animated MelBlob logo. Center: live voice/text input. Right: Mic + Send.
 * Floating controls above the pill: Fullscreen expand button + Close (X) button.
 */
class MelAssistantActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        val previewMode = intent?.getBooleanExtra(MelAssistantHelper.EXTRA_PREVIEW_MODE, false) ?: false
        val initialPrompt = intent?.getStringExtra(MelAssistantHelper.EXTRA_INITIAL_PROMPT).orEmpty()

        setContent {
            val isDark = isSystemInDarkTheme()
            MelAiTheme(darkTheme = isDark) {
                MelAssistantFloatingPillOverlay(
                    previewMode = previewMode,
                    initialPrompt = initialPrompt,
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

private enum class AssistantStage {
    IDLE,
    LISTENING,
    THINKING,
    RESPONDED,
    ERROR
}

@Composable
private fun MelAssistantFloatingPillOverlay(
    previewMode: Boolean,
    initialPrompt: String,
    onOpenMainApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MelTheme.colors
    val aiService = remember { MelAiService() }

    var overlayVisible by remember { mutableStateOf(false) }
    var stage by remember { mutableStateOf(AssistantStage.IDLE) }
    var inputText by remember { mutableStateOf(initialPrompt) }
    var statusHint by remember { mutableStateOf("Tanya atau perintah MelAI…") }
    var lastUserQuery by remember { mutableStateOf("") }
    var responseText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var actionSuccessBadge by remember { mutableStateOf<String?>(null) }

    val recognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        } else null
    }

    fun executeCommand(rawPrompt: String) {
        val clean = rawPrompt.trim()
        if (clean.isEmpty()) return
        lastUserQuery = clean
        inputText = ""
        errorMessage = ""
        actionSuccessBadge = null

        when (val action = MelAssistantActionExecutor.tryExecute(context, clean)) {
            is AssistantActionResult.AppLaunched -> {
                stage = AssistantStage.RESPONDED
                statusHint = "Membuka ${action.appName}…"
                actionSuccessBadge = "Membuka ${action.appName}"
                responseText = "MelAI langsung membuka **${action.appName}** untuk kamu."
                scope.launch {
                    delay(850L)
                    onDismiss()
                }
            }

            is AssistantActionResult.AlarmScheduled -> {
                stage = AssistantStage.RESPONDED
                statusHint = action.label
                actionSuccessBadge = action.label
                responseText = "**${action.label}** lewat aplikasi Jam Android."
                scope.launch {
                    delay(1050L)
                    onDismiss()
                }
            }

            is AssistantActionResult.TimerScheduled -> {
                stage = AssistantStage.RESPONDED
                statusHint = action.label
                actionSuccessBadge = action.label
                responseText = "**${action.label}** lewat aplikasi Jam Android."
                scope.launch {
                    delay(1050L)
                    onDismiss()
                }
            }

            is AssistantActionResult.YouTubeSearchOpened -> {
                stage = AssistantStage.RESPONDED
                statusHint = "Membuka YouTube…"
                actionSuccessBadge = "Cari: ${action.query}"
                responseText = "Mencari **${action.query}** di YouTube."
                scope.launch {
                    delay(850L)
                    onDismiss()
                }
            }

            is AssistantActionResult.WebSearchOpened -> {
                stage = AssistantStage.RESPONDED
                statusHint = "Membuka Google…"
                actionSuccessBadge = "Google: ${action.query}"
                responseText = "Membuka pencarian web untuk **${action.query}**."
                scope.launch {
                    delay(850L)
                    onDismiss()
                }
            }

            is AssistantActionResult.WhatsAppDraftOpened -> {
                stage = AssistantStage.RESPONDED
                statusHint = "Draft WhatsApp dibuka"
                actionSuccessBadge = "Draft siap dikirim"
                responseText = "Draft pesan dibuka di WhatsApp:\n\n> ${action.message}"
                scope.launch {
                    delay(1150L)
                    onDismiss()
                }
            }

            is AssistantActionResult.AppNotFound -> {
                stage = AssistantStage.RESPONDED
                statusHint = "Aplikasi tidak ditemukan"
                responseText = "Belum menemukan aplikasi **${action.requestedName}** di HP ini."
            }

            is AssistantActionResult.NeedsAi -> {
                stage = AssistantStage.THINKING
                statusHint = "Berpikir…"
                responseText = ""
                scope.launch {
                    runCatching {
                        aiService.streamReply(
                            appMode = AppMode.CHAT,
                            modelMode = MelModelMode.MEL_3_LYRIA,
                            priorHistory = emptyList(),
                            userPrompt = "Jawab singkat, padat, dan praktis (maksimal 3 kalimat) sebagai asisten overlay HP:\n${action.prompt}",
                            attachments = emptyList(),
                            onFirstChunk = {
                                stage = AssistantStage.RESPONDED
                                statusHint = "Tanya lagi…"
                            },
                            onTextUpdate = { updated ->
                                responseText = updated
                            }
                        )
                    }.onSuccess { finalText ->
                        stage = AssistantStage.RESPONDED
                        statusHint = "Tanya lagi…"
                        if (responseText.isBlank()) responseText = finalText
                    }.onFailure { err ->
                        stage = AssistantStage.ERROR
                        statusHint = "Gagal terhubung"
                        errorMessage = err.message ?: "Tidak bisa terhubung ke otak MelAI saat ini."
                    }
                }
            }
        }
    }

    fun startVoiceListening() {
        val sr = recognizer
        if (sr == null) {
            statusHint = "Layanan suara tidak tersedia"
            stage = AssistantStage.IDLE
            return
        }
        val listenIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        stage = AssistantStage.LISTENING
        statusHint = "Mendengarkan…"
        actionSuccessBadge = null
        errorMessage = ""
        runCatching { sr.startListening(listenIntent) }.onFailure {
            stage = AssistantStage.IDLE
            statusHint = "Tanya atau perintah MelAI…"
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceListening()
        } else {
            stage = AssistantStage.IDLE
            statusHint = "Mode ketik aktif"
        }
    }

    DisposableEffect(recognizer) {
        if (recognizer != null) {
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    stage = AssistantStage.LISTENING
                    statusHint = "Mendengarkan…"
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    if (stage == AssistantStage.LISTENING) statusHint = "Memproses suara…"
                }

                override fun onError(error: Int) {
                    if (stage == AssistantStage.LISTENING) {
                        stage = AssistantStage.IDLE
                        statusHint = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH,
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Tidak ada suara terdeteksi"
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
                        stage = AssistantStage.IDLE
                        statusHint = "Tanya atau perintah MelAI…"
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotEmpty() && stage == AssistantStage.LISTENING) {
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

    LaunchedEffect(Unit) {
        overlayVisible = true
        delay(100L)
        if (initialPrompt.isNotBlank()) {
            executeCommand(initialPrompt)
        } else if (!previewMode) {
            if (MelAssistantHelper.hasRecordAudioPermission(context)) {
                startVoiceListening()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    BackHandler { onDismiss() }

    val blobMood = when (stage) {
        AssistantStage.LISTENING -> BlobMood.SPEAKING
        AssistantStage.THINKING -> BlobMood.THINKING
        AssistantStage.RESPONDED -> BlobMood.HAPPY
        else -> BlobMood.IDLE
    }

    val infinite = rememberInfiniteTransition(label = "pillMicPulse")
    val micScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(620, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pillMicPulseScale"
    )

    val hasResponseCard = responseText.isNotBlank() || errorMessage.isNotBlank() || actionSuccessBadge != null
    val quickChips = remember {
        listOf(
            "Buka YouTube",
            "Buka Mobile Legends",
            "Alarm 06:00",
            "Caption IG"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (colors.isDark) 0.24f else 0.10f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = overlayVisible,
            enter = fadeIn(tween(180)) + slideInVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialOffsetY = { it / 2 }
            ),
            exit = fadeOut(tween(140)) + slideOutVertically(targetOffsetY = { it / 2 })
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Floating response card (only expands when MelAI answers or runs an action)
                AnimatedVisibility(
                    visible = hasResponseCard,
                    enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { it / 3 }),
                    exit = fadeOut(tween(120))
                ) {
                    FluidGlassCard(
                        cornerRadius = 24.dp,
                        shadowElevation = 16.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = if (colors.isDark) {
                                            listOf(
                                                Color(0xFF1A1D28).copy(alpha = 0.90f),
                                                Color(0xFF11131B).copy(alpha = 0.94f)
                                            )
                                        } else {
                                            listOf(
                                                Color.White.copy(alpha = 0.90f),
                                                Color(0xFFF3F6FC).copy(alpha = 0.94f)
                                            )
                                        }
                                    )
                                )
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (lastUserQuery.isNotBlank()) {
                                Text(
                                    text = lastUserQuery,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (actionSuccessBadge != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = MelIcons.Sparkle,
                                            contentDescription = null,
                                            tint = MelCyan,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = actionSuccessBadge.orEmpty(),
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = MelCyan
                                        )
                                    }
                                }
                                if (errorMessage.isNotBlank()) {
                                    Text(
                                        text = errorMessage,
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = colors.danger
                                    )
                                } else if (responseText.isNotBlank()) {
                                    MarkdownText(
                                        markdown = responseText,
                                        isStreaming = stage == AssistantStage.THINKING,
                                        onCopyCode = { code ->
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("Kode", code))
                                            Toast.makeText(context, "Kode disalin", Toast.LENGTH_SHORT).show()
                                        },
                                        onPreviewCode = { _, _ -> onOpenMainApp() }
                                    )
                                }
                            }

                            if (responseText.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FluidGlassPill(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("MelAI", responseText))
                                            Toast.makeText(context, "Jawaban disalin", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "Salin",
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = colors.textPrimary,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    }
                                    FluidGlassPill(
                                        onClick = { MelAssistantActionExecutor.openWhatsAppDraft(context, responseText) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "Kirim WA",
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = colors.textPrimary,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact top utility row: quick chips on left + Fullscreen & Close (X) Fluid Glass circles on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!hasResponseCard) {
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

                    // Fullscreen / Expand to Mel AI app
                    FluidGlassCircleButton(
                        onClick = onOpenMainApp,
                        visualSize = 38.dp,
                        modifier = Modifier.testTag("assistant_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = MelIcons.Expand,
                            contentDescription = "Buka Mel AI layar penuh",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // Close (X) Fluid Glass button
                    FluidGlassCircleButton(
                        onClick = onDismiss,
                        visualSize = 38.dp,
                        modifier = Modifier.testTag("assistant_close_button")
                    ) {
                        Icon(
                            imageVector = MelIcons.Close,
                            contentDescription = "Tutup Asisten MelAI",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                // Google/Gemini-inspired floating Fluid Liquid Glass Input Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fluidGlass(
                            shape = CircleShape,
                            selected = stage == AssistantStage.LISTENING || inputText.isNotEmpty(),
                            frostedOverlay = true,
                            cornerRadiusDp = 999.dp
                        )
                        .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                        .testTag("mel_assistant_overlay_sheet"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Left: Animated MelBlob logo (in the exact Google "G" / Gemini slot)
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
                            mood = blobMood,
                            isAgentMode = stage == AssistantStage.THINKING || stage == AssistantStage.LISTENING,
                            showThinkingHalo = stage == AssistantStage.THINKING,
                            size = 30.dp
                        )
                    }

                    // Center: Input / live transcript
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
                                color = when (stage) {
                                    AssistantStage.LISTENING -> AgentCyan
                                    AssistantStage.THINKING -> MelViolet
                                    AssistantStage.ERROR -> colors.danger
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

                    // Right: Mic button + Send button side by side
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        FluidGlassCircleButton(
                            onClick = {
                                if (stage == AssistantStage.LISTENING) {
                                    runCatching { recognizer?.stopListening() }
                                    stage = AssistantStage.IDLE
                                    statusHint = "Tanya atau perintah MelAI…"
                                } else if (MelAssistantHelper.hasRecordAudioPermission(context)) {
                                    startVoiceListening()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            visualSize = 36.dp,
                            selected = stage == AssistantStage.LISTENING,
                            modifier = Modifier
                                .scale(if (stage == AssistantStage.LISTENING) micScale else 1f)
                                .testTag("assistant_mic_button")
                        ) {
                            Icon(
                                imageVector = MelIcons.Mic,
                                contentDescription = "Perintah suara",
                                tint = if (stage == AssistantStage.LISTENING) AgentCyan else colors.textPrimary,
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
