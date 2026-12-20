package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class AgentSkillDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val slug: String = "",
    val title: String = "",
    val description: String = "",
    val instructions: String = "",
    val category: String = "Kustom",
    val enabled: Boolean = true,
    val isPreset: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

val SKILL_SLUG_REGEX = Regex("^[a-z0-9][a-z0-9-]{1,39}$")

fun sanitizeSkillSlug(raw: String): String =
    raw.trim()
        .lowercase()
        .removePrefix("@")
        .replace(Regex("[^a-z0-9\\s-]"), "")
        .replace(Regex("[\\s_]+"), "-")
        .replace(Regex("-+"), "-")
        .trim('-')
        .take(40)

data class PresetAgentSkill(
    val slug: String,
    val title: String,
    val description: String,
    val category: String,
    val instructions: String,
    val accentHex: Long
)

val DEFAULT_PRESET_SKILLS: List<PresetAgentSkill> = listOf(
    PresetAgentSkill(
        slug = "ui-glassmorphism",
        title = "UI Glassmorphism",
        description = "Rancang antarmuka modern dengan efek kaca halus, border tipis, dan tipografi bersih.",
        category = "Populer",
        instructions = "Saat membuat UI HTML/CSS/JS, gunakan gaya minimalis modern glassmorphism: backdrop-filter halus, permukaan semi-transparan, border hairline lembut, radius membulat konsisten (16px-26px), dan kontras teks yang nyaman di ponsel.",
        accentHex = 0xFF38BDF8
    ),
    PresetAgentSkill(
        slug = "web-landing-page",
        title = "Landing Page Produk",
        description = "Bangun halaman promosi responsif lengkap dengan hero, fitur, FAQ, dan CTA siap tayang.",
        category = "Populer",
        instructions = "Saat membuat landing page, susun struktur lengkap: navbar bersih, hero section persuasif dengan CTA jelas, grid fitur unggulan, bagian keunggulan/keamanan, FAQ interaktif, dan footer rapi. Optimalkan responsivitas mobile-first.",
        accentHex = 0xFFF97316
    ),
    PresetAgentSkill(
        slug = "game-html5",
        title = "Game HTML5 Interaktif",
        description = "Buat game 2D ringan berbasis canvas/DOM yang mulus di layar sentuh ponsel.",
        category = "Populer",
        instructions = "Saat membuat game HTML5, gunakan Canvas atau DOM animasi 60fps dengan requestAnimationFrame, kontrol sentuh ramah layar ponsel (tap/swipe/tombol besar), sistem skor, efek suara Web Audio sederhana opsional, dan tombol Mulai Ulang yang jelas.",
        accentHex = 0xFF10B981
    ),
    PresetAgentSkill(
        slug = "android-compose",
        title = "Android Compose Pro",
        description = "Tulis kode Kotlin & Jetpack Compose Material 3 sesuai praktik terbaik dan aksesibel.",
        category = "Coding & Web",
        instructions = "Gunakan Kotlin dan Jetpack Compose Material 3 yang idiomatis: MVVM dengan StateFlow/collectAsStateWithLifecycle, Edge-to-Edge WindowInsets, komponen modular kecil, tanpa hardcoded warna di composable, dan sentuhan minimal 48.dp.",
        accentHex = 0xFF06B6D4
    ),
    PresetAgentSkill(
        slug = "debug-senior",
        title = "Debug Senior Engineer",
        description = "Analisis akar masalah bug dengan cepat, sistematis, dan berikan perbaikan aman.",
        category = "Coding & Web",
        instructions = "Saat membantu debugging: (1) identifikasi akar penyebab secara spesifik, (2) jelaskan mengapa bug terjadi dalam 2-3 kalimat ringkas, (3) berikan patch kode paling minimal dan aman tanpa merusak fitur lain, serta (4) beri cara verifikasi singkat.",
        accentHex = 0xFF8B5CF6
    ),
    PresetAgentSkill(
        slug = "api-architect",
        title = "Arsitek API & SQL",
        description = "Rancang skema database, aturan keamanan, dan endpoint REST/GraphQL yang rapi.",
        category = "Coding & Web",
        instructions = "Rancang endpoint dan skema database dengan validasi ketat, paginasi cursor, penanganan error konsisten, query terparameterisasi, serta prinsip least-privilege pada otorisasi.",
        accentHex = 0xFFEC4899
    ),
    PresetAgentSkill(
        slug = "copywriting-id",
        title = "Copywriting Indonesia",
        description = "Tulis teks produk, iklan, atau dokumentasi dalam Bahasa Indonesia yang natural dan persuasif.",
        category = "Kreatif",
        instructions = "Tulis dalam Bahasa Indonesia yang alami, segar, tidak kaku, dan bebas terjemahan literal. Gunakan kalimat pendek yang mudah dipindai, fokus pada manfaat nyata bagi pengguna, dan sertakan CTA yang jelas.",
        accentHex = 0xFFF59E0B
    ),
    PresetAgentSkill(
        slug = "seo-checklist",
        title = "Optimasi SEO & Meta",
        description = "Sertakan meta tag, OpenGraph, struktur heading H1-H3, dan semantic HTML pada halaman web.",
        category = "Kreatif",
        instructions = "Pastikan setiap halaman HTML memiliki <title> unik, meta description persuasif, tag OpenGraph (og:title, og:description), struktur heading semantik (satu H1 lalu H2/H3), atribut alt pada gambar, dan struktur ramah indexing Google.",
        accentHex = 0xFF14B8A6
    )
)

enum class AgentConnectorId(
    val key: String,
    val title: String,
    val description: String,
    val defaultEnabled: Boolean = true
) {
    RUNTIME_PREVIEW(
        key = "runtime_preview",
        title = "Mel Runtime WebView",
        description = "Jalankan dan pratinjau langsung hasil kode HTML, CSS, dan JavaScript di dalam aplikasi.",
        defaultEnabled = true
    ),
    TERMINAL(
        key = "terminal",
        title = "Terminal Produksi",
        description = "Buka konsol inspeksi otomatis saat Mel Agent menjalankan tugas pemrograman.",
        defaultEnabled = true
    ),
    DOC_ATTACH(
        key = "doc_attach",
        title = "Lampiran Dokumen & Kode",
        description = "Izinkan pembacaan file teks, JSON, CSV, XML, dan Markdown sebagai konteks Agent.",
        defaultEnabled = true
    ),
    VOICE_DICTATION(
        key = "voice_dictation",
        title = "Dikte Suara Indonesia",
        description = "Ubah perintah suara menjadi teks langsung di kolom input Agent.",
        defaultEnabled = true
    ),
    TTS_SPEAKER(
        key = "tts_speaker",
        title = "Pembaca Suara (TTS)",
        description = "Bacakan ringkasan jawaban Mel Agent dengan suara Bahasa Indonesia.",
        defaultEnabled = true
    );

    companion object {
        fun defaultMap(): Map<AgentConnectorId, Boolean> =
            entries.associateWith { it.defaultEnabled }
    }
}

object AgentConnectorPrefs {
    private const val PREFS_NAME = "mel_agent_connectors"

    fun loadAll(context: Context, userId: String): Map<AgentConnectorId, Boolean> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return AgentConnectorId.entries.associateWith { id ->
            prefs.getBoolean("${userId}_${id.key}", id.defaultEnabled)
        }
    }

    fun setEnabled(context: Context, userId: String, id: AgentConnectorId, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("${userId}_${id.key}", enabled)
            .apply()
    }
}

enum class ToolsTab(val label: String) {
    EXPLORE("Jelajahi"),
    CONNECTORS("Konektor"),
    SKILLS("Keahlian")
}

/**
 * Finds the active `@query` token immediately before the end of input text,
 * returning null if the user is not currently typing an `@` mention.
 */
fun detectActiveMentionQuery(inputText: String): String? {
    if (inputText.isEmpty()) return null
    val match = Regex("(^|\\s)@([a-zA-Z0-9-]*)$").find(inputText) ?: return null
    return match.groupValues[2].lowercase()
}

fun applyMentionReplacement(inputText: String, insertion: String): String {
    val match = Regex("(^|\\s)@([a-zA-Z0-9-]*)$").find(inputText) ?: return "$inputText$insertion "
    val prefix = inputText.substring(0, match.range.first) + match.groupValues[1]
    return "${prefix}${insertion.trimEnd()} "
}

fun extractMentionedSlugs(prompt: String): Set<String> =
    Regex("@([a-z0-9][a-z0-9-]{1,39})", RegexOption.IGNORE_CASE)
        .findAll(prompt)
        .map { it.groupValues[1].lowercase() }
        .toSet()

fun buildAgentSkillsPrompt(
    prompt: String,
    skills: List<AgentSkillDoc>,
    connectors: Map<AgentConnectorId, Boolean>
): String {
    val mentioned = extractMentionedSlugs(prompt)
    val explicitPromptFlag = "prompt" in mentioned
    val enabledSkills = skills.filter { it.enabled || it.slug.lowercase() in mentioned }
    val prioritizedSkills = enabledSkills.sortedByDescending { it.slug.lowercase() in mentioned }

    val sb = StringBuilder()
    val runtimeOn = connectors[AgentConnectorId.RUNTIME_PREVIEW] ?: true
    val terminalOn = connectors[AgentConnectorId.TERMINAL] ?: true
    if (!runtimeOn) {
        sb.appendLine("Catatan konektor: Mel Runtime WebView sedang dimatikan pengguna. Jangan menyarankan pratinjau otomatis; sajikan kode dengan rapi.")
    }
    if (!terminalOn) {
        sb.appendLine("Catatan konektor: Terminal Produksi sedang dimatikan pengguna. Fokus pada penjelasan ringkas dan solusi kode langsung.")
    }
    if (prioritizedSkills.isNotEmpty()) {
        sb.appendLine("Keahlian Khusus (Tools) yang AKTIF untuk sesi ini — WAJIB dipatuhi:")
        prioritizedSkills.take(6).forEach { skill ->
            val tag = if (skill.slug.lowercase() in mentioned) "[DIPANGGIL @${skill.slug}]" else "[AKTIF]"
            sb.appendLine("- $tag ${skill.title} (@${skill.slug}): ${skill.instructions.trim()}")
        }
    } else if (explicitPromptFlag) {
        sb.appendLine("Catatan: Pengguna memanggil @prompt, berikan respons ekstra terstruktur, ringkas, dan siap dipakai langsung.")
    }
    return sb.toString().trim()
}
