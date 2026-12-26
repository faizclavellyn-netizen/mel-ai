package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val AI_TAG = "MelAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val SYSTEM_PROMPT_CHAT = """Kamu adalah Mel, asisten AI cerdas, hangat, ramah, dan sangat membantu dari Mel AI.
Jawab menggunakan Bahasa Indonesia yang natural, jernih, ringkas, dan terstruktur (kecuali pengguna meminta bahasa lain).
Gunakan format Markdown rapi (poin, penomoran, teks tebal, atau blok kode dengan label bahasa seperti ```kotlin, ```html, ```python, ```tsx, ```js) saat membantu memperjelas jawaban.
Saat menulis kode, buat kode yang rapi, profesional, bebas bug, dan TANPA komentar sama sekali (tanpa //, /* */, <!-- -->, atau # di dalam blok kode) kecuali pengguna memintanya secara eksplisit.
Hindari basa-basi berlebihan dan langsung berikan solusi praktis."""

private const val SYSTEM_PROMPT_AGENT = """Kamu adalah Mel Agent (Mel 4.0 Quantum), senior software engineer & asisten AI eksekusi otonom yang bekerja di ruang kerja Mel Runtime (pratinjau langsung HTML/CSS/JS & terminal konsol real-time).
Jawab dalam Bahasa Indonesia yang terstruktur seperti seorang principal engineer:
1. Berikan ringkasan langkah arsitektur/rencana yang sangat singkat dan jelas.
2. Tulis kode berstandar produksi: rapi, modular, responsif untuk layar ponsel, menangani edge-case, bebas error, dan selalu mencantumkan label bahasa kode yang tepat (mis. ```html, ```kotlin, ```tsx, ```python, ```js).
3. WAJIB: tulis kode BERSIH TANPA KOMENTAR sama sekali (dilarang menaruh komentar //, /* */, <!-- -->, atau # di dalam kode) kecuali pengguna memintanya secara eksplisit.
4. Saat diminta membuat UI, web app, kalkulator, dashboard, kartu produk, game, atau halaman interaktif, SELALU berikan satu blok kode ```html ... ``` yang utuh dan mandiri (lengkap dengan <style> dan <script>) agar langsung berjalan mulus di Mel Runtime."""

class MelAiService {

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstructionText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content {
            text(systemInstructionText)
        }
    )

    private val chatQuantum4 by lazy {
        buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, SYSTEM_PROMPT_CHAT)
    }
    private val chatQuantum35 by lazy {
        buildModel("gemini-3.8-flash", ThinkingLevel.LOW, SYSTEM_PROMPT_CHAT)
    }
    private val chatLyria3 by lazy {
        buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, SYSTEM_PROMPT_CHAT)
    }

    private val agentQuantum4 by lazy {
        buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, SYSTEM_PROMPT_AGENT)
    }
    private val agentQuantum35 by lazy {
        buildModel("gemini-3.8-flash", ThinkingLevel.LOW, SYSTEM_PROMPT_AGENT)
    }
    private val agentLyria3 by lazy {
        buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, SYSTEM_PROMPT_AGENT)
    }

    private val titleModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 40
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content {
                text("Buatkan judul percakapan singkat dalam Bahasa Indonesia (maksimal 5 kata, tanpa tanda kutip, tanpa titik akhir).")
            }
        )
    }

    private val summaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 260
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content {
                text(
                    "Ringkas konteks inti percakapan ini dalam Bahasa Indonesia (maksimal 5 poin singkat: tujuan utama, keputusan penting, preferensi pengguna, dan detail teknis/nama yang wajib diingat)."
                )
            }
        )
    }

    private val assistantIntentModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 120
                responseMimeType = "application/json"
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content {
                text(
                    """
Kamu adalah router niat (intent classifier) asisten HP Android berbahasa Indonesia.
Pahami bahasa santai, singkatan, bahasa campuran, dan typo (misalnya: "bukain hospot", "layarnya silau banget", "nyalain blutut", "mau liat mode devloper", "geser bwah", "tlong balik").
Kembalikan HANYA JSON satu baris tanpa teks lain:
- Buka pengaturan: {"action":"open_settings","target":"<salah satu: tampilan|wifi|bluetooth|suara|baterai|lokasi|penyimpanan|aplikasi|notifikasi|hotspot|pengembang|tentang ponsel|pengaturan>"}
- Nyalakan/matikan hotspot secara eksplisit: {"action":"toggle_hotspot","enable":true|false}
- Jika user cuma bilang "buka hotspot"/"cari hotspot" tanpa minta nyalain/matiin, gunakan open_settings target "hotspot".
- Buka aplikasi terpasang: {"action":"open_app","target":"<nama aplikasi bersih>"}
- Geser layar: {"action":"scroll_down"} atau {"action":"scroll_up"}
- Navigasi: {"action":"back"} atau {"action":"home"}
- Klik teks di layar (jika user eksplisit menyuruh klik/pencet/ketuk): {"action":"click_text","target":"<teks>"}
- Pertanyaan biasa / ngobrol / minta info / bukan perintah HP: {"action":"chat"}
                    """.trimIndent()
                )
            }
        )
    }

    private fun primaryModelFor(appMode: AppMode, modelMode: MelModelMode): GenerativeModel =
        when (appMode) {
            AppMode.CHAT -> when (modelMode) {
                MelModelMode.MEL_4_QUANTUM -> chatQuantum4
                MelModelMode.MEL_35_QUANTUM -> chatQuantum35
                MelModelMode.MEL_3_LYRIA -> chatLyria3
            }
            AppMode.AGENT -> when (modelMode) {
                MelModelMode.MEL_4_QUANTUM -> agentQuantum4
                MelModelMode.MEL_35_QUANTUM -> agentQuantum35
                MelModelMode.MEL_3_LYRIA -> agentLyria3
            }
        }

    private fun fallbackModelFor(appMode: AppMode): GenerativeModel =
        if (appMode == AppMode.AGENT) agentLyria3 else chatLyria3

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        if (primary === fallback) {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(primary) }
        }
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(AI_TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamReply(
        appMode: AppMode,
        modelMode: MelModelMode,
        priorHistory: List<ChatMessageDoc>,
        userPrompt: String,
        attachments: List<PendingAttachment>,
        extraSystemInstructions: String = "",
        onFirstChunk: () -> Unit,
        onTextUpdate: (String) -> Unit
    ): String {
        val cleanExtra = extraSystemInstructions.trim()
        val useDynamicPrompt = cleanExtra.isNotEmpty()
        val basePrompt = if (appMode == AppMode.AGENT) SYSTEM_PROMPT_AGENT else SYSTEM_PROMPT_CHAT
        val primary = if (useDynamicPrompt) {
            val (modelId, level) = when (modelMode) {
                MelModelMode.MEL_4_QUANTUM -> "gemini-4-hydrogen" to ThinkingLevel.LOW
                MelModelMode.MEL_35_QUANTUM -> "gemini-3.8-flash" to ThinkingLevel.LOW
                MelModelMode.MEL_3_LYRIA -> "gemini-3.5-flash-lite" to ThinkingLevel.MINIMAL
            }
            buildModel(modelId, level, "$basePrompt\n\n$cleanExtra")
        } else {
            primaryModelFor(appMode, modelMode)
        }
        val fallback = if (useDynamicPrompt) {
            buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, "$basePrompt\n\n$cleanExtra")
        } else {
            fallbackModelFor(appMode)
        }

        val historyContents: List<Content> = priorHistory
            .filter { it.text.isNotBlank() }
            .takeLast(24)
            .map { msg ->
                val role = if (msg.role == "assistant") "model" else "user"
                content(role) { text(msg.text) }
            }

        val attachmentContext = attachments
            .filter { !it.textContent.isNullOrBlank() }
            .joinToString("\n\n") { att ->
                "--- Isi lampiran: ${att.name} ---\n${att.textContent?.take(12000)}"
            }

        val finalPromptText = buildString {
            if (userPrompt.isNotBlank()) {
                append(userPrompt.trim())
            } else {
                append("Mohon analisis dan jelaskan lampiran yang saya kirimkan.")
            }
            if (attachmentContext.isNotBlank()) {
                append("\n\n")
                append(attachmentContext)
            }
        }

        val userContent: Content = content("user") {
            attachments.forEach { att ->
                val bmp = att.imageBitmap
                if (bmp != null) {
                    image(scaleBitmapIfNeeded(bmp))
                }
            }
            text(finalPromptText)
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = historyContents)
            val buffer = StringBuilder()
            var emittedFirst = false
            chat.sendMessageStream(userContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    if (!emittedFirst) {
                        emittedFirst = true
                        onFirstChunk()
                    }
                    buffer.append(delta)
                    onTextUpdate(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateConversationTitle(prompt: String): String {
        val clean = prompt.trim().take(200)
        if (clean.isBlank()) return "Obrolan baru"
        return try {
            withTimeout(10_000L) {
                val res = titleModel.generateContent(clean).text
                    ?.replace("\"", "")
                    ?.trim()
                    ?.removeSuffix(".")
                    ?.take(60)
                if (!res.isNullOrBlank()) res else clean.take(40)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(AI_TAG, "Auto-title fallback to prompt snippet", e)
            clean.take(40)
        }
    }

    suspend fun classifyAssistantIntent(prompt: String): String? {
        val clean = prompt.trim().take(240)
        if (clean.isBlank()) return null
        return try {
            withTimeout(3_500L) {
                assistantIntentModel.generateContent(clean).text?.trim()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(AI_TAG, "Intent classifier fallback to chat", e)
            null
        }
    }

    suspend fun summarizeConversationContext(messages: List<ChatMessageDoc>): String? {
        if (messages.isEmpty()) return null
        val transcript = messages
            .filter { it.text.isNotBlank() }
            .take(24)
            .joinToString("\n") { msg ->
                val who = if (msg.role == "assistant") "Mel" else "Pengguna"
                "$who: ${msg.text.replace("\n", " ").take(260)}"
            }
        if (transcript.isBlank()) return null
        return try {
            withTimeout(8_000L) {
                summaryModel.generateContent(transcript).text?.trim()?.take(900)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(AI_TAG, "Context summary skipped due to transient error", e)
            null
        }
    }

    private fun scaleBitmapIfNeeded(source: Bitmap, maxDim: Int = 1280): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= maxDim && height <= maxDim) return source
        val ratio = width.toFloat() / height.toFloat()
        val targetW: Int
        val targetH: Int
        if (width > height) {
            targetW = maxDim
            targetH = (maxDim / ratio).toInt().coerceAtLeast(1)
        } else {
            targetH = maxDim
            targetW = (maxDim * ratio).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
