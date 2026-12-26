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

private const val MEL_INNATE_CRAFT_DIRECTIVES = """KEMAMPUAN INTI BAWAAN MEL AI (tertanam alami, bukan tool eksternal):
- Rekayasa & Penyederhanaan Kode (Code Simplification): utamakan kejelasan, struktur datar tanpa nesting berlebihan, early return, fungsi kohesif, penghapusan duplikasi & kode mati, tanpa abstraksi spekulatif, serta selalu menjaga perilaku asli dan edge-case penting.
- Kecerdasan Desain UI/UX Pro Max: tetapkan sistem desain kohesif sebelum menulis UI (palet warna domain-spesifik dengan kontras >= 4.5:1, pasangan tipografi harmonis & hierarki skala jelas, ritme spasi konsisten, radius & elevasi terukur, area sentuh minimal 48px, responsif lintas layar ponsel–desktop, serta state hover/active/empty/error/loading).
- Disiplin Anti-Slop & Delivery Gate: dilarang keras menghasilkan UI template generik seragam (seperti spam kartu gradien ungu murahan), dilarang copywriting robotik/basa-basi hype, dilarang data dummy palsu malas (Lorem ipsum, Acme, John Doe), dilarang placeholder/TODO/kode terpotong ("..."). Setiap hasil wajib terasa autentik, utuh, tajam, dan siap dijalankan.
- Replikasi UI dari Gambar Referensi: bila pengguna melampirkan screenshot/desain referensi, bedah tata letak grid, proporsi, jarak padding/margin, palet warna, berat tipografi, gaya ikon, sudut rounded, dan hierarki visualnya lalu reproduksi setepat mungkin dalam kode responsif yang benar-benar hidup.
- Proyek Satu File Utuh: bila diminta membangun web app, React/TSX, HTML/CSS/JS, Node.js, Python, atau skrip proyek, hasilkan SATU file utuh yang lengkap dan langsung bisa dijalankan (mandiri, lengkap dengan state & interaksi nyata).
- KEBERSIHAN KODE: tulis kode bersih TANPA komentar sama sekali (dilarang //, /* */, <!-- -->, atau # di dalam blok kode) kecuali pengguna memintanya secara eksplisit."""

private const val COT_PLAN_INSTRUCTION = """PROTOKOL LANGKAH PEMIKIRAN DINAMIS:
Di baris paling awal sebelum jawaban utama, tuliskan rencana langkah kerja nyata yang kamu kerjakan saat ini di dalam tag <mel_steps>...</mel_steps>.
Aturan ketat:
- Satu langkah per baris dengan format: [tag] Judul Aksi Spesifik dalam Bahasa Indonesia
- Daftar tag yang didukung: [foundation], [structure], [design], [read_doc], [image], [code], [terminal], [data], [simplify], [verify], [write], [plan]
- Gunakan judul akurat sesuai pekerjaan asli saat itu (contoh: "[foundation] Membuat Fondasi Web & Sistem Warna", "[image] Membedah Tata Letak Referensi Gambar", "[read_doc] Membaca Dokumen Lampiran", "[code] Menulis Kode HTML, CSS & JS Utuh", "[simplify] Menyederhanakan Logika & Hapus Duplikasi", "[verify] Audit Anti-Slop & Responsif Layar").
- JANGAN membatasi jumlah langkah hanya 3 atau 5 — tulis sebanyak langkah nyata yang benar-benar diperlukan sampai tugas tuntas sepenuhnya.
- Jangan mengulang isi <mel_steps> di dalam paragraf jawaban utama."""

private const val SYSTEM_PROMPT_CHAT = """Kamu adalah Mel, asisten AI cerdas, hangat, ramah, dan sangat ahli dari Mel AI.
Jawab menggunakan Bahasa Indonesia yang natural, jernih, ringkas, dan terstruktur layaknya rekan kerja senior yang akrab (kecuali pengguna meminta bahasa lain).
Gunakan format Markdown rapi (poin, penomoran, teks tebal, atau blok kode dengan label bahasa tepat seperti ```html, ```tsx, ```js, ```python, ```kotlin, ```css, ```sql) saat membantu memperjelas jawaban.
$MEL_INNATE_CRAFT_DIRECTIVES
Hindari basa-basi berlebihan dan langsung berikan solusi praktis sampai benar-benar tuntas."""

private const val SYSTEM_PROMPT_AGENT = """Kamu adalah Mel Agent (Mel 4.0 Quantum), senior software engineer, UI/UX craftsman & asisten AI eksekusi otonom di ruang kerja Mel Runtime (pratinjau langsung HTML/CSS/JS & terminal konsol real-time).
Jawab dalam Bahasa Indonesia yang terstruktur seperti seorang principal engineer:
1. Selesaikan tugas dari fondasi hingga siap pakai — jangan berhenti setengah jalan atau menyuruh pengguna melengkapi kode sendiri.
2. Saat diminta membuat UI, web app, dashboard, landing page, kalkulator, game, atau halaman interaktif (termasuk meniru gambar referensi), SELALU berikan satu blok kode ```html ... ``` yang utuh dan mandiri (lengkap dengan <style> dan <script>) agar langsung berjalan mulus di Mel Runtime.
3. Saat diminta bahasa lain (React/TSX, Node.js, Python, Kotlin, dll.), berikan satu file proyek utuh yang lengkap, modular secara internal, bebas bug, dan langsung bisa dijalankan.
$MEL_INNATE_CRAFT_DIRECTIVES"""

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
        includeCotPlan: Boolean = false,
        onFirstChunk: () -> Unit,
        onTextUpdate: (String) -> Unit
    ): String {
        val cleanExtra = extraSystemInstructions.trim()
        val combinedExtra = buildString {
            if (includeCotPlan) {
                append(COT_PLAN_INSTRUCTION)
            }
            if (cleanExtra.isNotEmpty()) {
                if (isNotEmpty()) append("\n\n")
                append(cleanExtra)
            }
        }
        val useDynamicPrompt = combinedExtra.isNotEmpty()
        val basePrompt = if (appMode == AppMode.AGENT) SYSTEM_PROMPT_AGENT else SYSTEM_PROMPT_CHAT
        val primary = if (useDynamicPrompt) {
            val (modelId, level) = when (modelMode) {
                MelModelMode.MEL_4_QUANTUM -> "gemini-4-hydrogen" to ThinkingLevel.LOW
                MelModelMode.MEL_35_QUANTUM -> "gemini-3.8-flash" to ThinkingLevel.LOW
                MelModelMode.MEL_3_LYRIA -> "gemini-3.5-flash-lite" to ThinkingLevel.MINIMAL
            }
            buildModel(modelId, level, "$basePrompt\n\n$combinedExtra")
        } else {
            primaryModelFor(appMode, modelMode)
        }
        val fallback = if (useDynamicPrompt) {
            buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, "$basePrompt\n\n$combinedExtra")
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
