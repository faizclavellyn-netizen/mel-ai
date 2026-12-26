package com.example.core

import androidx.compose.ui.graphics.Color

enum class CotStepKind(val tag: String) {
    FOUNDATION("foundation"),
    STRUCTURE("structure"),
    DESIGN("design"),
    READ_DOC("read_doc"),
    IMAGE("image"),
    CODE("code"),
    TERMINAL("terminal"),
    DATA("data"),
    SIMPLIFY("simplify"),
    VERIFY("verify"),
    WRITE("write"),
    PLAN("plan");

    companion object {
        fun fromTagOrTitle(tag: String?, title: String): CotStepKind {
            val normalizedTag = tag.orEmpty().trim().lowercase()
            if (normalizedTag.isNotEmpty()) {
                entries.firstOrNull { it.tag == normalizedTag }?.let { return it }
                when {
                    normalizedTag.contains("found") || normalizedTag.contains("fondasi") || normalizedTag.contains("init") -> return FOUNDATION
                    normalizedTag.contains("struct") || normalizedTag.contains("arsitek") || normalizedTag.contains("layout") -> return STRUCTURE
                    normalizedTag.contains("design") || normalizedTag.contains("ui") || normalizedTag.contains("ux") || normalizedTag.contains("style") -> return DESIGN
                    normalizedTag.contains("doc") || normalizedTag.contains("file") || normalizedTag.contains("read") || normalizedTag.contains("baca") -> return READ_DOC
                    normalizedTag.contains("img") || normalizedTag.contains("image") || normalizedTag.contains("gambar") || normalizedTag.contains("vision") -> return IMAGE
                    normalizedTag.contains("code") || normalizedTag.contains("kode") || normalizedTag.contains("script") || normalizedTag.contains("html") || normalizedTag.contains("python") || normalizedTag.contains("react") -> return CODE
                    normalizedTag.contains("term") || normalizedTag.contains("run") || normalizedTag.contains("exec") || normalizedTag.contains("shell") -> return TERMINAL
                    normalizedTag.contains("data") || normalizedTag.contains("api") || normalizedTag.contains("db") || normalizedTag.contains("json") -> return DATA
                    normalizedTag.contains("simp") || normalizedTag.contains("refact") || normalizedTag.contains("clean") -> return SIMPLIFY
                    normalizedTag.contains("verif") || normalizedTag.contains("audit") || normalizedTag.contains("test") || normalizedTag.contains("check") || normalizedTag.contains("slop") -> return VERIFY
                    normalizedTag.contains("write") || normalizedTag.contains("tulis") || normalizedTag.contains("copy") || normalizedTag.contains("draft") -> return WRITE
                    normalizedTag.contains("plan") || normalizedTag.contains("rencana") || normalizedTag.contains("think") || normalizedTag.contains("analis") -> return PLAN
                }
            }

            val q = title.lowercase()
            return when {
                q.contains("gambar") || q.contains("foto") || q.contains("screenshot") || q.contains("referensi visual") || q.contains("tampilan referensi") -> IMAGE
                q.contains("dokumen") || q.contains("pdf") || q.contains("lampiran") || q.contains("membaca file") || q.contains("baca file") || q.contains("membaca konteks") -> READ_DOC
                q.contains("fondasi") || q.contains("setup") || q.contains("menginisialisasi") || q.contains("menyiapkan proyek") || q.contains("basis web") -> FOUNDATION
                q.contains("struktur") || q.contains("arsitektur") || q.contains("komponen") || q.contains("kerangka") || q.contains("hirarki") -> STRUCTURE
                q.contains("desain") || q.contains("palet") || q.contains("tipografi") || q.contains("ui/ux") || q.contains("tema") || q.contains("css") || q.contains("visual") || q.contains("responsif") -> DESIGN
                q.contains("terminal") || q.contains("runtime") || q.contains("menjalankan") || q.contains("eksekusi") || q.contains("simulasi") -> TERMINAL
                q.contains("database") || q.contains("api") || q.contains("json") || q.contains("sql") || q.contains("state") || q.contains("data") || q.contains("firestore") -> DATA
                q.contains("menyederhanakan") || q.contains("refactor") || q.contains("membersihkan") || q.contains("merapikan kode") || q.contains("optimasi kode") -> SIMPLIFY
                q.contains("verifikasi") || q.contains("audit") || q.contains("anti-slop") || q.contains("uji") || q.contains("cek") || q.contains("bug") || q.contains("validasi") || q.contains("edge-case") -> VERIFY
                q.contains("html") || q.contains("python") || q.contains("react") || q.contains("tsx") || q.contains("javascript") || q.contains("kotlin") || q.contains("node") || q.contains("kode") || q.contains("fungsi") || q.contains("script") -> CODE
                q.contains("menulis") || q.contains("menyusun") || q.contains("merangkai") || q.contains("ringkasan") || q.contains("jadwal") || q.contains("copy") -> WRITE
                else -> PLAN
            }
        }
    }
}

data class CotStepItem(
    val kind: CotStepKind,
    val title: String
) {
    fun toPersistedLine(): String = "[${kind.tag}] $title"
}

data class StreamingCotParseResult(
    val steps: List<CotStepItem>,
    val cleanText: String,
    val isWaitingForStepsClose: Boolean
)

object CotStepParser {
    private val OPEN_TAG = "<mel_steps>"
    private val CLOSE_TAG = "</mel_steps>"
    private val STEP_LINE_REGEX = Regex("^\\s*(?:[-*]\\s*)?\\[([a-zA-Z0-9_-]+)]\\s*(.+?)\\s*$")

    fun parseSingleLine(raw: String): CotStepItem? {
        val trimmed = raw.trim().removePrefix("-").removePrefix("*").trim()
        if (trimmed.isEmpty()) return null
        val match = STEP_LINE_REGEX.matchEntire(trimmed)
        if (match != null) {
            val tag = match.groupValues[1]
            val title = match.groupValues[2].trim()
            if (title.isNotEmpty()) {
                return CotStepItem(
                    kind = CotStepKind.fromTagOrTitle(tag, title),
                    title = title
                )
            }
        }
        return CotStepItem(
            kind = CotStepKind.fromTagOrTitle(null, trimmed),
            title = trimmed
        )
    }

    fun parsePersistedSummary(summary: String): List<CotStepItem> =
        summary.lines().mapNotNull { parseSingleLine(it) }

    fun extractFromStreamingBuffer(raw: String): StreamingCotParseResult {
        val lower = raw.lowercase()
        val openIdx = lower.indexOf(OPEN_TAG)
        if (openIdx == -1) {
            val trimmedStart = raw.trimStart()
            val couldBeOpeningTag = trimmedStart.isNotEmpty() &&
                trimmedStart.length < OPEN_TAG.length &&
                OPEN_TAG.startsWith(trimmedStart.lowercase())
            return if (couldBeOpeningTag) {
                StreamingCotParseResult(
                    steps = emptyList(),
                    cleanText = "",
                    isWaitingForStepsClose = true
                )
            } else {
                StreamingCotParseResult(
                    steps = emptyList(),
                    cleanText = raw,
                    isWaitingForStepsClose = false
                )
            }
        }

        val closeIdx = lower.indexOf(CLOSE_TAG, openIdx + OPEN_TAG.length)
        if (closeIdx == -1) {
            val partialBlock = raw.substring(openIdx + OPEN_TAG.length)
            val parsedSoFar = partialBlock.lines()
                .dropLast(1)
                .mapNotNull { parseSingleLine(it) }
            val prefixText = raw.substring(0, openIdx).trimEnd()
            return StreamingCotParseResult(
                steps = parsedSoFar,
                cleanText = prefixText,
                isWaitingForStepsClose = true
            )
        }

        val blockContent = raw.substring(openIdx + OPEN_TAG.length, closeIdx)
        val parsedSteps = blockContent.lines().mapNotNull { parseSingleLine(it) }
        val before = raw.substring(0, openIdx)
        val after = raw.substring(closeIdx + CLOSE_TAG.length)
        val mergedClean = (before + after).trimStart('\n', '\r')
        return StreamingCotParseResult(
            steps = parsedSteps,
            cleanText = mergedClean,
            isWaitingForStepsClose = false
        )
    }

    fun accentTintFor(kind: CotStepKind, isDark: Boolean): Color = when (kind) {
        CotStepKind.FOUNDATION -> if (isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7)
        CotStepKind.STRUCTURE -> if (isDark) Color(0xFFA5B4FC) else Color(0xFF4F46E5)
        CotStepKind.DESIGN -> if (isDark) Color(0xFFF9A8D4) else Color(0xFFDB2777)
        CotStepKind.READ_DOC -> if (isDark) Color(0xFFFCD34D) else Color(0xFFD97706)
        CotStepKind.IMAGE -> if (isDark) Color(0xFF67E8F9) else Color(0xFF0891B2)
        CotStepKind.CODE -> if (isDark) Color(0xFFC4B5FD) else Color(0xFF7C3AED)
        CotStepKind.TERMINAL -> if (isDark) Color(0xFF6EE7B7) else Color(0xFF059669)
        CotStepKind.DATA -> if (isDark) Color(0xFF93C5FD) else Color(0xFF2563EB)
        CotStepKind.SIMPLIFY -> if (isDark) Color(0xFFFDBA74) else Color(0xFFEA580C)
        CotStepKind.VERIFY -> if (isDark) Color(0xFF86EFAC) else Color(0xFF16A34A)
        CotStepKind.WRITE -> if (isDark) Color(0xFFE9D5FF) else Color(0xFF9333EA)
        CotStepKind.PLAN -> if (isDark) Color(0xFFD8B4FE) else Color(0xFF6D28D9)
    }
}
