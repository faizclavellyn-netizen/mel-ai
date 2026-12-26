package com.example.data

import android.graphics.Bitmap
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppMode(val wireValue: String, val label: String) {
    CHAT("chat", "Percakapan"),
    AGENT("agent", "Agent");

    companion object {
        fun fromWire(raw: String?): AppMode =
            entries.firstOrNull { it.wireValue == raw } ?: CHAT
    }
}

enum class MelModelMode(
    val wireValue: String,
    val displayName: String,
    val shortName: String,
    val description: String,
    val creditCost: Long,
    val primaryGeminiModel: String,
    val fallbackGeminiModel: String
) {
    MEL_4_QUANTUM(
        wireValue = "mel-4-quantum",
        displayName = "Mel 4.0 Quantum",
        shortName = "4.0 Quantum",
        description = "Coding & Thinking",
        creditCost = 25L,
        primaryGeminiModel = "gemini-4-hydrogen",
        fallbackGeminiModel = "gemini-3.5-flash-lite"
    ),
    MEL_35_QUANTUM(
        wireValue = "mel-35-quantum",
        displayName = "Mel 3.5 Quantum",
        shortName = "3.5 Quantum",
        description = "Coding",
        creditCost = 15L,
        primaryGeminiModel = "gemini-3.8-flash",
        fallbackGeminiModel = "gemini-3.5-flash-lite"
    ),
    MEL_3_LYRIA(
        wireValue = "mel-3-lyria",
        displayName = "Mel 3.0 Lyria",
        shortName = "3.0 Lyria",
        description = "Fast Low Latency",
        creditCost = 5L,
        primaryGeminiModel = "gemini-3.5-flash-lite",
        fallbackGeminiModel = "gemini-3.5-flash-lite"
    );

    companion object {
        fun fromWire(raw: String?): MelModelMode =
            entries.firstOrNull { it.wireValue == raw } ?: MEL_4_QUANTUM
    }
}

enum class BlobMood {
    IDLE,
    THINKING,
    SPEAKING,
    HAPPY
}

const val MAX_MEL_CREDITS = 5000L
const val CREDIT_RESET_INTERVAL_MS = 24L * 60L * 60L * 1000L
const val DEV_ACCOUNT_EMAIL = "hezelltech@gmail.com"

val RESERVED_USERNAMES = setOf(
    "mel", "melai", "admin", "dev", "official", "support",
    "hezelltech", "hezell", "system", "root"
)

fun isDevAccountEmail(email: String?, isVerified: Boolean): Boolean =
    isVerified && email?.trim()?.equals(DEV_ACCOUNT_EMAIL, ignoreCase = true) == true

fun normalizeUsername(raw: String): String =
    raw.trim()
        .lowercase()
        .removePrefix("@")
        .replace(Regex("[^a-z0-9._]"), "")
        .trim('.', '_')
        .take(32)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Pengguna",
    val username: String = "",
    val bio: String = "",
    val email: String = "",
    val credits: Long = MAX_MEL_CREDITS,
    val lastCreditResetAt: Long = 0L,
    val birthDay: Int = 0,
    val birthMonth: Int = 0,
    val birthYear: Int = 0,
    val onboardingCompleted: Boolean = false,
    val termsAcceptedAt: Long = 0L,
    val updatesOptIn: Boolean = false,
    val preferredModel: String = MelModelMode.MEL_4_QUANTUM.wireValue,
    val darkMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

val INDONESIAN_MONTHS = listOf(
    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember"
)

fun daysInMonth(month: Int, year: Int): Int = when (month) {
    2 -> if ((year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)) 29 else 28
    4, 6, 9, 11 -> 30
    else -> 31
}

fun formatBirthDate(day: Int, month: Int, year: Int): String {
    if (day !in 1..31 || month !in 1..12 || year !in 1900..2026) return ""
    return "$day ${INDONESIAN_MONTHS[month - 1]} $year"
}

fun defaultUsernameFrom(displayName: String, email: String): String {
    val seed = email.substringBefore('@').ifBlank { displayName }
    val sanitized = normalizeUsername(seed).take(24)
    return if (sanitized.length >= 3) sanitized else "meluser"
}

@Keep
@IgnoreExtraProperties
data class ConversationDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Obrolan baru",
    val mode: String = AppMode.CHAT.wireValue,
    val modelMode: String = MelModelMode.MEL_4_QUANTUM.wireValue,
    val lastMessagePreview: String = "",
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessageDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val modelName: String = MelModelMode.MEL_4_QUANTUM.displayName,
    val liked: Int = 0,
    val attachmentLabels: List<String> = emptyList(),
    val cotSummary: String = "",
    val cotDurationText: String = "",
    val seq: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PendingAttachment(
    val id: String,
    val name: String,
    val mimeType: String,
    val imageBitmap: Bitmap? = null,
    val textContent: String? = null
)

data class StarterPrompt(
    val title: String,
    val subtitle: String,
    val prompt: String
)

enum class SandboxTab {
    PREVIEW,
    CODE,
    TERMINAL
}

data class TerminalEntry(
    val text: String,
    val kind: TerminalLineKind = TerminalLineKind.NORMAL
)

enum class TerminalLineKind {
    CMD,
    OK,
    MUTED,
    NORMAL
}

data class SandboxState(
    val visible: Boolean = false,
    val isRunning: Boolean = false,
    val isFullscreen: Boolean = false,
    val activeTab: SandboxTab = SandboxTab.PREVIEW,
    val language: String = "html",
    val fileName: String = "index.html",
    val code: String = DEFAULT_SANDBOX_HTML,
    val terminalLogs: List<TerminalEntry> = defaultTerminalLogs()
)

fun defaultTerminalLogs(): List<TerminalEntry> = listOf(
    TerminalEntry("Mel Runtime Terminal v2.0", TerminalLineKind.MUTED),
    TerminalEntry("$ mel-runtime --attach workspace", TerminalLineKind.CMD),
    TerminalEntry("✓ Engine HTML/CSS/JS & konsol aktif siap dijalankan", TerminalLineKind.OK),
    TerminalEntry("Ketik \"help\" untuk melihat perintah yang tersedia.", TerminalLineKind.MUTED)
)

const val DEFAULT_SANDBOX_HTML = """<!DOCTYPE html>
<html lang="id">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<style>
  body { margin:0; font-family: system-ui, -apple-system, sans-serif; display:flex; align-items:center; justify-content:center; min-height:100vh; background:#f7f9fe; color:#181d2c; padding:16px; box-sizing:border-box; }
  .card { background:#fff; border:1px solid #e6eaf4; border-radius:22px; padding:26px 24px; max-width:320px; width:100%; text-align:center; box-shadow:0 12px 30px rgba(30,40,80,.08); }
  .dot { width:48px; height:48px; border-radius:50%; margin:0 auto 14px; background:linear-gradient(135deg,#38d9f5,#c4acff,#ff9ec6); }
  h3 { margin:0 0 8px; font-size:19px; }
  p { margin:0 0 18px; font-size:13.5px; color:#5b6478; line-height:1.5; }
  button { border:0; border-radius:999px; padding:10px 20px; background:#181d2c; color:#fff; font-weight:600; font-size:13px; cursor:pointer; }
</style>
</head>
<body>
  <div class="card">
    <div class="dot"></div>
    <h3>Mel Workspace Ready</h3>
    <p>Pratinjau langsung HTML, CSS, dan JavaScript berjalan dengan output konsol real-time di Terminal.</p>
    <button onclick="console.log('Interaksi dijalankan pada ' + new Date().toLocaleTimeString('id-ID')); this.textContent='Aktif ✓ (' + new Date().toLocaleTimeString('id-ID') + ')'">Uji Interaksi</button>
  </div>
</body>
</html>"""

val DEFAULT_STARTERS_CHAT = listOf(
    StarterPrompt(
        title = "Rencana harian",
        subtitle = "Bagi waktu fokus & jeda santai",
        prompt = "Bantu aku membagi jadwal kerja fokus dan istirahat harian supaya tidak gampang capek."
    ),
    StarterPrompt(
        title = "Tulis email",
        subtitle = "Follow up klien singkat & sopan",
        prompt = "Tolong buatkan draf email singkat dan profesional untuk follow up hasil rapat kemarin."
    ),
    StarterPrompt(
        title = "Jelaskan kode",
        subtitle = "StateFlow vs SharedFlow di Kotlin",
        prompt = "Jelaskan perbedaan StateFlow dan SharedFlow di Kotlin Coroutines lengkap dengan contoh kode ringkas."
    ),
    StarterPrompt(
        title = "Ide makan siang",
        subtitle = "Menu cepat di bawah 25 menit",
        prompt = "Berikan 3 ide menu makan siang rumahan praktis yang bisa siap di bawah 25 menit."
    )
)

val DEFAULT_STARTERS_AGENT = listOf(
    StarterPrompt(
        title = "Buat kalkulator HTML",
        subtitle = "UI glassmorphism siap pratinjau",
        prompt = "Buatkan halaman HTML lengkap kalkulator modern bergaya glassmorphism yang bisa langsung dijalankan di Mel Sandbox."
    ),
    StarterPrompt(
        title = "Rancang landing page",
        subtitle = "Kartu produk interaktif responsif",
        prompt = "Buatkan satu file HTML lengkap untuk kartu produk kopi lokal dengan tombol tambah ke keranjang."
    ),
    StarterPrompt(
        title = "Susun rencana proyek",
        subtitle = "Roadmap fitur & arsitektur MVP",
        prompt = "Susun roadmap pengembangan aplikasi catatan pintar dari MVP hingga rilis beserta arsitektur datanya."
    ),
    StarterPrompt(
        title = "Buat kuis interaktif",
        subtitle = "Game tebak kuis HTML/JS",
        prompt = "Buatkan aplikasi kuis singkat 5 pertanyaan pengetahuan umum dalam satu file HTML lengkap dengan skor."
    )
)
