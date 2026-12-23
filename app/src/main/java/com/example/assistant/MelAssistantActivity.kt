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
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.ui.components.MelBlobCanvas
import com.example.ui.components.MelIcons
import com.example.ui.components.fluidGlassInputBar
import com.example.ui.theme.AgentCyan
import com.example.ui.theme.MelAiTheme
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Floating translucent Fluid Liquid Glass overlay for Asisten MelAI.
 * Triggered by Android Digital Assistant gesture (long-press Power/Home), ACTION_ASSIST,
 * ACTION_VOICE_COMMAND, or the "Coba Asisten" button inside Pengaturan.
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
                MelAssistantOverlaySheet(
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
private fun MelAssistantOverlaySheet(
    previewMode: Boolean,
    initialPrompt: String,
    onOpenMainApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MelTheme.colors
    val aiService = remember { MelAiService() }

    var sheetVisible by remember { mutableStateOf(false) }
    var stage by remember { mutableStateOf(AssistantStage.IDLE) }
    var inputText by remember { mutableStateOf(initialPrompt) }
    var statusLabel by remember { mutableStateOf("Siap membantu") }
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
                statusLabel = "Berhasil dibuka"
                actionSuccessBadge = "Membuka ${action.appName}"
                responseText = "MelAI langsung membuka **${action.appName}** untuk kamu."
                scope.launch {
                    delay(900L)
                    onDismiss()
                }
            }

            is AssistantActionResult.AlarmScheduled -> {
                stage = AssistantStage.RESPONDED
                statusLabel = "Alarm disiapkan"
                actionSuccessBadge = action.label
                responseText = "**${action.label}** lewat aplikasi Jam Android."
                scope.launch {
                    delay(1100L)
                    onDismiss()
                }
            }

            is AssistantActionResult.TimerScheduled -> {
                stage = AssistantStage.RESPONDED
                statusLabel = "Timer disiapkan"
                actionSuccessBadge = action.label
                responseText = "**${action.label}** lewat aplikasi Jam Android."
                scope.launch {
                    delay(1100L)
                    onDismiss()
                }
            }

            is AssistantActionResult.YouTubeSearchOpened -> {
                stage = AssistantStage.RESPONDED
                statusLabel = "Membuka YouTube"
                actionSuccessBadge = "Cari: ${action.query}"
                responseText = "Mencari **${action.query}** di YouTube."
                scope.launch {
                    delay(900L)
                    onDismiss()
                }
            }

            is AssistantActionResult.WebSearchOpened -> {
                stage = AssistantStage.RESPONDED
                statusLabel = "Membuka pencarian"
                actionSuccessBadge = "Google: ${action.query}"
                responseText = "Membuka pencarian web untuk **${action.query}**."
                scope.launch {
                    delay(900L)
                    onDismiss()
                }
            }

            is AssistantActionResult.WhatsAppDraftOpened -> {
                stage = AssistantStage.RESPONDED
                statusLabel = "Draft WhatsApp"
                actionSuccessBadge = "Draft siap dikirim"
                responseText = "Draft pesan sudah dibuka di WhatsApp:\n\n> ${action.message}"
                scope.launch {
                    delay(1200L)
                    onDismiss()
                }
            }

            is AssistantActionResult.AppNotFound -> {
                stage = AssistantStage.RESPONDED
                statusLabel = "Aplikasi tidak ditemukan"
                responseText = "Maaf, MelAI belum menemukan aplikasi **${action.requestedName}** di HP ini. Pastikan namanya sesuai atau sudah terpasang."
            }

            is AssistantActionResult.NeedsAi -> {
                stage = AssistantStage.THINKING
                statusLabel = "Berpikir…"
                responseText = ""
                scope.launch {
                    runCatching {
                        aiService.streamReply(
                            appMode = AppMode.CHAT,
                            modelMode = MelModelMode.MEL_3_LYRIA,
                            priorHistory = emptyList(),
                            userPrompt = "Jawab singkat, padat, dan praktis (maksimal 3-4 kalimat atau poin ringkas) sebagai asisten overlay HP:\n${action.prompt}",
                            attachments = emptyList(),
                            onFirstChunk = {
                                stage = AssistantStage.RESPONDED
                                statusLabel = "Menjawab"
                            },
                            onTextUpdate = { updated ->
                                responseText = updated
                            }
                        )
                    }.onSuccess { finalText ->
                        stage = AssistantStage.RESPONDED
                        statusLabel = "Selesai"
                        if (responseText.isBlank()) responseText = finalText
                    }.onFailure { err ->
                        stage = AssistantStage.ERROR
                        statusLabel = "Gagal terhubung"
                        errorMessage = err.message ?: "Tidak bisa terhubung ke otak MelAI saat ini."
                    }
                }
            }
        }
    }

    fun startVoiceListening() {
        val sr = recognizer
        if (sr == null) {
            statusLabel = "Layanan suara tidak tersedia"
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
        statusLabel = "Mendengarkan…"
        actionSuccessBadge = null
        errorMessage = ""
        runCatching { sr.startListening(listenIntent) }.onFailure {
            stage = AssistantStage.IDLE
            statusLabel = "Ketuk mikrofon atau ketik perintah"
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceListening()
        } else {
            stage = AssistantStage.IDLE
            statusLabel = "Mode ketik aktif (izin mic ditolak)"
        }
    }

    DisposableEffect(recognizer) {
        if (recognizer != null) {
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    stage = AssistantStage.LISTENING
                    statusLabel = "Mendengarkan…"
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    if (stage == AssistantStage.LISTENING) {
                        statusLabel = "Memproses suara…"
                    }
                }

                override fun onError(error: Int) {
                    if (stage == AssistantStage.LISTENING) {
                        stage = AssistantStage.IDLE
                        statusLabel = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH,
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Tidak ada suara terdeteksi"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Izinkan mikrofon untuk perintah suara"
                            else -> "Ketuk mikrofon untuk mencoba lagi"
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
                        statusLabel = "Ketuk mikrofon untuk mencoba lagi"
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
        sheetVisible = true
        delay(120L)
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

    val infinite = rememberInfiniteTransition(label = "assistantMicPulse")
    val micPulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "micPulseScale"
    )

    val quickChips = remember {
        listOf(
            "Buka YouTube",
            "Buka Mobile Legends",
            "Alarm 06:00",
            "Bikin caption IG singkat"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (colors.isDark) 0.42f else 0.24f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = sheetVisible,
            enter = fadeIn(tween(180)) + slideInVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialOffsetY = { it / 2 }
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {} // consume tap inside sheet
                    )
            ) {
                FluidGlassCard(
                    cornerRadius = 30.dp,
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mel_assistant_overlay_sheet")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = if (colors.isDark) {
                                        listOf(
                                            Color(0xFF1A1D28).copy(alpha = 0.88f),
                                            Color(0xFF11131B).copy(alpha = 0.94f)
                                        )
                                    } else {
                                        listOf(
                                            Color.White.copy(alpha = 0.86f),
                                            Color(0xFFF3F6FC).copy(alpha = 0.92f)
                                        )
                                    }
                                )
                            )
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top Ambient Accent Handle
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(38.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(MelCyan, MelViolet, MelPink)
                                    )
                                )
                        )

                        // Header with animated MelBlob + status + close
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MelBlobCanvas(
                                mood = blobMood,
                                isAgentMode = stage == AssistantStage.THINKING,
                                isDarkMode = colors.isDark,
                                size = 56.dp,
                                onClick = {
                                    if (MelAssistantHelper.hasRecordAudioPermission(context)) {
                                        startVoiceListening()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Asisten MelAI",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = statusLabel,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.5.sp,
                                    color = when (stage) {
                                        AssistantStage.LISTENING -> AgentCyan
                                        AssistantStage.THINKING -> MelViolet
                                        AssistantStage.ERROR -> colors.danger
                                        else -> colors.textSecondary
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FluidGlassCircleButton(
                                onClick = onDismiss,
                                visualSize = 36.dp,
                                modifier = Modifier.testTag("assistant_close_button")
                            ) {
                                Icon(
                                    imageVector = MelIcons.Close,
                                    contentDescription = "Tutup Asisten MelAI",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Last query bubble
                        if (lastUserQuery.isNotBlank()) {
                            FluidGlassPill(modifier = Modifier.align(Alignment.End)) {
                                Text(
                                    text = lastUserQuery,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }

                        // Action badge or AI response area
                        if (responseText.isNotBlank() || errorMessage.isNotBlank() || actionSuccessBadge != null) {
                            FluidGlassCard(
                                cornerRadius = 20.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                            fontSize = 12.5.sp,
                                            color = colors.textPrimary,
                                            modifier = Modifier.padding(vertical = 9.dp)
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
                                            fontSize = 12.5.sp,
                                            color = colors.textPrimary,
                                            modifier = Modifier.padding(vertical = 9.dp)
                                        )
                                    }
                                    FluidGlassPill(
                                        selected = true,
                                        onClick = onOpenMainApp,
                                        modifier = Modifier.weight(1.1f)
                                    ) {
                                        Text(
                                            text = "Buka Mel AI",
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = colors.textPrimary,
                                            modifier = Modifier.padding(vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            // Quick command chips when idle/listening
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                quickChips.forEach { chip ->
                                    FluidGlassPill(
                                        onClick = { executeCommand(chip) }
                                    ) {
                                        Text(
                                            text = chip,
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.sp,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 3D Top-Arch Input Bar + Pulsing Mic / Send Button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fluidGlassInputBar(
                                    cornerRadiusDp = 28.dp,
                                    focused = inputText.isNotEmpty() || stage == AssistantStage.LISTENING
                                )
                                .padding(start = 16.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 10.dp)
                            ) {
                                if (inputText.isEmpty()) {
                                    Text(
                                        text = if (stage == AssistantStage.LISTENING) {
                                            "Ucapkan \"Buka Mobile Legends\"…"
                                        } else {
                                            "Tanya atau perintah MelAI…"
                                        },
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 13.5.sp,
                                        color = colors.textMuted,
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
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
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

                            if (inputText.isNotBlank()) {
                                FluidGlassCircleButton(
                                    onClick = { executeCommand(inputText) },
                                    visualSize = 38.dp,
                                    selected = true,
                                    modifier = Modifier.testTag("assistant_send_button")
                                ) {
                                    Icon(
                                        imageVector = MelIcons.SendPlane,
                                        contentDescription = "Kirim perintah",
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                FluidGlassCircleButton(
                                    onClick = {
                                        if (stage == AssistantStage.LISTENING) {
                                            runCatching { recognizer?.stopListening() }
                                            stage = AssistantStage.IDLE
                                            statusLabel = "Ketuk mikrofon untuk bicara"
                                        } else if (MelAssistantHelper.hasRecordAudioPermission(context)) {
                                            startVoiceListening()
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    visualSize = 40.dp,
                                    selected = stage == AssistantStage.LISTENING,
                                    modifier = Modifier
                                        .scale(if (stage == AssistantStage.LISTENING) micPulse else 1f)
                                        .testTag("assistant_mic_button")
                                ) {
                                    Icon(
                                        imageVector = MelIcons.Mic,
                                        contentDescription = "Perintah suara Asisten MelAI",
                                        tint = if (stage == AssistantStage.LISTENING) AgentCyan else colors.textPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(1.dp))
                    }
                }
            }
        }
    }
}
