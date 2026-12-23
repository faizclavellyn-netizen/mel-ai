package com.example.assistant

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import org.json.JSONObject
import java.util.Locale

data class InstalledAppMatch(
    val label: String,
    val packageName: String,
    val launchIntent: Intent
)

sealed interface AssistantActionResult {
    data class AppLaunched(val appName: String, val packageName: String) : AssistantActionResult
    data class AppNotFound(val requestedName: String) : AssistantActionResult
    data class SettingsOpened(val pageName: String) : AssistantActionResult
    data class AgentTaskDispatched(val summary: String) : AssistantActionResult
    data class AccessibilityRequired(val actionLabel: String) : AssistantActionResult
    data class AlarmScheduled(val label: String) : AssistantActionResult
    data class TimerScheduled(val label: String) : AssistantActionResult
    data class WebSearchOpened(val query: String) : AssistantActionResult
    data class YouTubeSearchOpened(val query: String) : AssistantActionResult
    data class WhatsAppDraftOpened(val message: String) : AssistantActionResult
    data class NeedsAi(val prompt: String) : AssistantActionResult
}

object MelAssistantActionExecutor {

    private data class SettingsShortcut(
        val label: String,
        val keywords: List<String>,
        val action: String
    )

    // Works identically across Samsung One UI, Xiaomi HyperOS, Oppo ColorOS, Vivo, and Stock Android
    private val SETTINGS_SHORTCUTS = listOf(
        SettingsShortcut(
            label = "Pengaturan Tampilan",
            keywords = listOf("tampilan", "display", "layar", "kecerahan", "brightness", "dark mode", "mode gelap"),
            action = Settings.ACTION_DISPLAY_SETTINGS
        ),
        SettingsShortcut(
            label = "Pengaturan Wi-Fi",
            keywords = listOf("wifi", "wi-fi", "jaringan wifi"),
            action = Settings.ACTION_WIFI_SETTINGS
        ),
        SettingsShortcut(
            label = "Pengaturan Bluetooth",
            keywords = listOf("bluetooth"),
            action = Settings.ACTION_BLUETOOTH_SETTINGS
        ),
        SettingsShortcut(
            label = "Pengaturan Suara",
            keywords = listOf("suara", "volume", "sound", "getar", "dering"),
            action = Settings.ACTION_SOUND_SETTINGS
        ),
        SettingsShortcut(
            label = "Pengaturan Baterai",
            keywords = listOf("baterai", "battery", "hemat daya"),
            action = Settings.ACTION_BATTERY_SAVER_SETTINGS
        ),
        SettingsShortcut(
            label = "Pengaturan Lokasi",
            keywords = listOf("lokasi", "gps", "location"),
            action = Settings.ACTION_LOCATION_SOURCE_SETTINGS
        ),
        SettingsShortcut(
            label = "Pengaturan Penyimpanan",
            keywords = listOf("penyimpanan", "storage", "memori"),
            action = Settings.ACTION_INTERNAL_STORAGE_SETTINGS
        ),
        SettingsShortcut(
            label = "Pengaturan Aplikasi",
            keywords = listOf("daftar aplikasi", "kelola aplikasi", "pengaturan aplikasi", "apps settings"),
            action = Settings.ACTION_APPLICATION_SETTINGS
        ),
        SettingsShortcut(
            label = "Pengaturan Notifikasi",
            keywords = listOf("notifikasi", "pemberitahuan", "notification"),
            action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
        ),
        SettingsShortcut(
            label = "Pengaturan Jaringan & Hotspot",
            keywords = listOf("hotspot", "tethering", "penambatan", "jaringan", "data seluler", "internet"),
            action = Settings.ACTION_WIRELESS_SETTINGS
        ),
        SettingsShortcut(
            label = "Opsi Pengembang",
            keywords = listOf("pengembang", "opsi pengembang", "developer", "developer options", "usb debugging"),
            action = Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
        ),
        SettingsShortcut(
            label = "Tentang Ponsel",
            keywords = listOf("tentang ponsel", "tentang hp", "info hp", "about phone"),
            action = Settings.ACTION_DEVICE_INFO_SETTINGS
        )
    )

    private val APP_ALIASES: Map<String, List<String>> = mapOf(
        "ml" to listOf("mobile legends", "mobile legends: bang bang"),
        "mlbb" to listOf("mobile legends", "mobile legends: bang bang"),
        "mobile legend" to listOf("mobile legends"),
        "em el" to listOf("mobile legends"),
        "wa" to listOf("whatsapp"),
        "watsap" to listOf("whatsapp"),
        "ig" to listOf("instagram"),
        "insta" to listOf("instagram"),
        "yt" to listOf("youtube"),
        "tt" to listOf("tiktok"),
        "fb" to listOf("facebook"),
        "ff" to listOf("free fire"),
        "pubg" to listOf("pubg mobile"),
        "tele" to listOf("telegram"),
        "maps" to listOf("google maps", "maps"),
        "peta" to listOf("google maps", "maps"),
        "calc" to listOf("calculator", "kalkulator"),
        "kalkulator" to listOf("calculator", "kalkulator"),
        "kamera" to listOf("camera", "kamera"),
        "galeri" to listOf("gallery", "photos", "foto", "galeri"),
        "pengaturan" to listOf("settings", "pengaturan", "setelan"),
        "setting" to listOf("settings", "pengaturan", "setelan"),
        "settings" to listOf("settings", "pengaturan", "setelan")
    )

    private val OPEN_APP_REGEX = Regex(
        pattern = """^(?:tolong\s+)?(?:hey\s+mel[,\s]+|hai\s+mel[,\s]+|mel[,\s]+)?(?:buka(?:in|kan)?|cari(?:kan)?|open|launch|jalankan|masuk\s+ke)\s+(?:aplikasi|apk|app|apps|game)?\s*(.+?)$""",
        option = RegexOption.IGNORE_CASE
    )

    private val ALARM_REGEX = Regex(
        pattern = """(?:pasang|set|atur|buat|bikin)\s+alarm(?:\s+(?:jam|pukul|at))?\s+(\d{1,2})[:.](\d{2})(?:\s*(pagi|siang|sore|malam|am|pm))?""",
        option = RegexOption.IGNORE_CASE
    )

    private val TIMER_REGEX = Regex(
        pattern = """(?:pasang|set|atur|buat|hitung\s+mundur)\s+timer\s+(\d+)\s*(detik|second|seconds|menit|minute|minutes|jam|hour|hours)""",
        option = RegexOption.IGNORE_CASE
    )

    private val YOUTUBE_SEARCH_REGEX = Regex(
        pattern = """(?:cari|putar|play|search)\s+(.+?)\s+(?:di|on|in)\s+youtube""",
        option = RegexOption.IGNORE_CASE
    )

    private val WA_DRAFT_REGEX = Regex(
        pattern = """^(?:kirim|chat|draft|tulis)\s+(?:pesan\s+)?(?:ke\s+)?(?:wa|whatsapp)\s+(.+)$""",
        option = RegexOption.IGNORE_CASE
    )

    private val WEB_SEARCH_REGEX = Regex(
        pattern = """^(?:cari(?:kan)?|search|googling|browse)\s+(?:di\s+google\s+)?(.+)$""",
        option = RegexOption.IGNORE_CASE
    )

    private val CLICK_TEXT_REGEX = Regex(
        pattern = """^(?:klik|ketuk|tap|pencet|tekan)\s+(.+)$""",
        option = RegexOption.IGNORE_CASE
    )

    fun stripWakePhrase(raw: String): String {
        return raw.trim()
            .replace(Regex("^(?:hey|hai|halo|hi|oke|ok)\\s+mel[,\\s]*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^mel[,\\s]+", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    fun tryExecute(context: Context, rawInput: String): AssistantActionResult {
        val cleaned = stripWakePhrase(rawInput)
        if (cleaned.isBlank()) return AssistantActionResult.NeedsAi(rawInput)
        val normalizedCasual = normalizeCasualAndTypos(cleaned)
        val lower = normalizedCasual.lowercase(Locale.ROOT)

        // 1. Hotspot commands (Intent-first; only flip switch if user explicitly asked on/off)
        val mentionsHotspot = lower.contains("hotspot") || lower.contains("tethering") || lower.contains("penambatan")
        val wantsHotspotOn = mentionsHotspot && (
            lower.contains("hidup") || lower.contains("nyala") || lower.contains("aktif") || lower.contains("turn on")
            )
        val wantsHotspotOff = mentionsHotspot && (
            lower.contains("mati") || lower.contains("nonaktif") || lower.contains("turn off")
            )
        if (wantsHotspotOn || wantsHotspotOff) {
            val enable = wantsHotspotOn
            openSettingsAction(context, Settings.ACTION_WIRELESS_SETTINGS)
            val agent = MelAccessibilityAgentService.instance
            if (agent != null && MelAccessibilityAgentService.isEnabled(context)) {
                agent.startTask(MelAgentTask.ToggleHotspot(enable = enable))
                return AssistantActionResult.AgentTaskDispatched(
                    if (enable) "Membuka & menyiapkan sakelar Hotspot (berhenti jika ada popup konfirmasi)…"
                    else "Membuka & menyiapkan Hotspot untuk dimatikan (berhenti jika ada popup konfirmasi)…"
                )
            }
            return AssistantActionResult.SettingsOpened("Pengaturan Jaringan & Hotspot")
        }
        if (mentionsHotspot && (lower.contains("buka") || lower.contains("cari") || lower.contains("lihat") || lower.contains("cek"))) {
            openSettingsAction(context, Settings.ACTION_WIRELESS_SETTINGS)
            return AssistantActionResult.SettingsOpened("Pengaturan Jaringan & Hotspot")
        }

        // 2. Direct scroll / navigation commands (optional AccessibilityService)
        if (lower == "scroll ke bawah" || lower == "geser ke bawah" || lower == "scroll bawah") {
            val agent = MelAccessibilityAgentService.instance
            return if (agent != null && MelAccessibilityAgentService.isEnabled(context)) {
                agent.startTask(MelAgentTask.ScrollDown)
                AssistantActionResult.AgentTaskDispatched("Menggeser layar ke bawah…")
            } else {
                AssistantActionResult.AccessibilityRequired("Geser layar otomatis")
            }
        }
        if (lower == "scroll ke atas" || lower == "geser ke atas" || lower == "scroll atas") {
            val agent = MelAccessibilityAgentService.instance
            return if (agent != null && MelAccessibilityAgentService.isEnabled(context)) {
                agent.startTask(MelAgentTask.ScrollUp)
                AssistantActionResult.AgentTaskDispatched("Menggeser layar ke atas…")
            } else {
                AssistantActionResult.AccessibilityRequired("Geser layar otomatis")
            }
        }
        if (lower == "kembali" || lower == "tombol kembali") {
            val agent = MelAccessibilityAgentService.instance
            return if (agent != null && MelAccessibilityAgentService.isEnabled(context)) {
                agent.startTask(MelAgentTask.NavigateBack)
                AssistantActionResult.AgentTaskDispatched("Menekan tombol Kembali…")
            } else {
                AssistantActionResult.AccessibilityRequired("Navigasi kembali otomatis")
            }
        }
        if (lower == "layar utama" || lower == "ke home" || lower == "kembali ke home") {
            val agent = MelAccessibilityAgentService.instance
            return if (agent != null && MelAccessibilityAgentService.isEnabled(context)) {
                agent.startTask(MelAgentTask.NavigateHome)
                AssistantActionResult.AgentTaskDispatched("Kembali ke layar utama…")
            } else {
                AssistantActionResult.AccessibilityRequired("Navigasi layar utama")
            }
        }

        // 3. Click element by visible text (optional AccessibilityService with strict safety filters)
        CLICK_TEXT_REGEX.find(cleaned)?.let { match ->
            val target = match.groupValues[1].trim()
            if (target.isNotEmpty() && target.length <= 40) {
                val agent = MelAccessibilityAgentService.instance
                return if (agent != null && MelAccessibilityAgentService.isEnabled(context)) {
                    agent.startTask(MelAgentTask.ClickByText(target))
                    AssistantActionResult.AgentTaskDispatched("Mencari & mengetuk \"$target\"…")
                } else {
                    AssistantActionResult.AccessibilityRequired("Mengetuk \"$target\"")
                }
            }
        }

        // 4. Smart Settings Shortcuts (works across ALL phone brands with zero wrong clicks!)
        val mentionsSettings = lower.contains("pengaturan") || lower.contains("setelan") ||
            lower.contains("setting") || lower.contains("buka ") || lower.contains("carikan ")
        if (mentionsSettings) {
            for (shortcut in SETTINGS_SHORTCUTS) {
                if (shortcut.keywords.any { kw -> lower.contains(kw) }) {
                    val opened = openSettingsAction(context, shortcut.action)
                    if (opened) {
                        return AssistantActionResult.SettingsOpened(shortcut.label)
                    }
                }
            }
        }

        // 5. Alarm
        ALARM_REGEX.find(cleaned)?.let { match ->
            var hour = match.groupValues[1].toIntOrNull() ?: 7
            val minute = (match.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59)
            val period = match.groupValues[3].lowercase(Locale.ROOT)
            if ((period == "pm" || period == "sore" || period == "malam") && hour in 1..11) {
                hour += 12
            } else if ((period == "am" || period == "pagi") && hour == 12) {
                hour = 0
            } else if (period == "siang" && hour in 1..5) {
                hour += 12
            }
            hour = hour.coerceIn(0, 23)
            val timeLabel = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, "Alarm Mel AI")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val started = runCatching { context.startActivity(intent) }.isSuccess
            return if (started) {
                AssistantActionResult.AlarmScheduled("Alarm jam $timeLabel dibuka")
            } else {
                AssistantActionResult.NeedsAi(cleaned)
            }
        }

        // 6. Timer
        TIMER_REGEX.find(cleaned)?.let { match ->
            val value = (match.groupValues[1].toIntOrNull() ?: 1).coerceAtLeast(1)
            val unitRaw = match.groupValues[2].lowercase(Locale.ROOT)
            val seconds = when {
                unitRaw.startsWith("jam") || unitRaw.startsWith("hour") -> value * 3600
                unitRaw.startsWith("menit") || unitRaw.startsWith("min") -> value * 60
                else -> value
            }
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                putExtra(AlarmClock.EXTRA_MESSAGE, "Timer Mel AI")
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val started = runCatching { context.startActivity(intent) }.isSuccess
            return if (started) {
                AssistantActionResult.TimerScheduled("Timer $value $unitRaw dimulai")
            } else {
                AssistantActionResult.NeedsAi(cleaned)
            }
        }

        // 7. YouTube search
        YOUTUBE_SEARCH_REGEX.find(cleaned)?.let { match ->
            val query = match.groupValues[1].trim()
            if (query.isNotEmpty()) {
                val url = "https://www.youtube.com/results?search_query=" + Uri.encode(query)
                val ytIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (runCatching { context.startActivity(ytIntent) }.isSuccess) {
                    return AssistantActionResult.YouTubeSearchOpened(query)
                }
            }
        }

        // 8. WhatsApp draft
        WA_DRAFT_REGEX.find(cleaned)?.let { match ->
            val message = match.groupValues[1].trim()
            if (message.isNotEmpty()) {
                openWhatsAppDraft(context, message)
                return AssistantActionResult.WhatsAppDraftOpened(message)
            }
        }

        // 9. Explicit Google/web search
        if (lower.startsWith("cari di google ") || lower.startsWith("googling ")) {
            WEB_SEARCH_REGEX.find(cleaned)?.let { match ->
                val query = match.groupValues[1].trim()
                if (query.isNotEmpty()) {
                    val searchIntent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://www.google.com/search?q=" + Uri.encode(query))
                    ).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    if (runCatching { context.startActivity(searchIntent) }.isSuccess) {
                        return AssistantActionResult.WebSearchOpened(query)
                    }
                }
            }
        }

        // 10. Open installed app (e.g., "buka Mobile Legends", "open app YouTube")
        OPEN_APP_REGEX.find(cleaned)?.let { match ->
            val targetRaw = match.groupValues[1]
                .replace(Regex("""\b(?:dong|ya|sekarang|please|pls|nya)\b""", RegexOption.IGNORE_CASE), "")
                .trim()
                .trimEnd('.', '!', '?')
            if (targetRaw.length in 1..48) {
                val lowered = targetRaw.lowercase(Locale.ROOT)
                if (lowered == "pengaturan" || lowered == "settings" || lowered == "setelan" || lowered == "pengaturan hp") {
                    if (openSettingsAction(context, Settings.ACTION_SETTINGS)) {
                        return AssistantActionResult.SettingsOpened("Pengaturan")
                    }
                }

                val appMatch = findInstalledApp(context, targetRaw)
                if (appMatch != null) {
                    if (runCatching { context.startActivity(appMatch.launchIntent) }.isSuccess) {
                        return AssistantActionResult.AppLaunched(appMatch.label, appMatch.packageName)
                    }
                }
                if (lower.startsWith("buka") || lower.startsWith("open") || lower.startsWith("launch")) {
                    val wordCount = targetRaw.split(Regex("\\s+")).size
                    if (wordCount <= 4) {
                        return AssistantActionResult.AppNotFound(targetRaw)
                    }
                }
            }
        }

        return AssistantActionResult.NeedsAi(cleaned)
    }

    /**
     * Safely maps a structured JSON intent returned by Gemini into predefined Android actions.
     * Any unrecognized action or "chat" returns null so the caller streams a normal AI reply.
     */
    fun tryExecuteAiIntent(context: Context, jsonText: String): AssistantActionResult? {
        val parsed = runCatching {
            val start = jsonText.indexOf('{')
            val end = jsonText.lastIndexOf('}')
            if (start < 0 || end <= start) return null
            JSONObject(jsonText.substring(start, end + 1))
        }.getOrNull() ?: return null

        val action = parsed.optString("action").trim().lowercase(Locale.ROOT)
        val target = parsed.optString("target").trim()

        return when (action) {
            "open_settings" -> {
                val normTarget = normalizeCasualAndTypos(target).lowercase(Locale.ROOT)
                val shortcut = SETTINGS_SHORTCUTS.firstOrNull { s ->
                    s.keywords.any { kw -> normTarget.contains(kw) || kw.contains(normTarget) && normTarget.length >= 3 }
                }
                if (shortcut != null && openSettingsAction(context, shortcut.action)) {
                    AssistantActionResult.SettingsOpened(shortcut.label)
                } else if (openSettingsAction(context, Settings.ACTION_SETTINGS)) {
                    AssistantActionResult.SettingsOpened("Pengaturan")
                } else {
                    null
                }
            }

            "toggle_hotspot" -> {
                val enable = parsed.optBoolean("enable", true)
                openSettingsAction(context, Settings.ACTION_WIRELESS_SETTINGS)
                val agent = MelAccessibilityAgentService.instance
                if (agent != null && MelAccessibilityAgentService.isEnabled(context)) {
                    agent.startTask(MelAgentTask.ToggleHotspot(enable = enable))
                    AssistantActionResult.AgentTaskDispatched(
                        if (enable) "Membuka & menyiapkan sakelar Hotspot (berhenti jika ada popup konfirmasi)…"
                        else "Membuka & menyiapkan Hotspot untuk dimatikan (berhenti jika ada popup konfirmasi)…"
                    )
                } else {
                    AssistantActionResult.SettingsOpened("Pengaturan Jaringan & Hotspot")
                }
            }

            "open_app" -> {
                if (target.isBlank()) return null
                val appMatch = findInstalledApp(context, target) ?: return AssistantActionResult.AppNotFound(target)
                if (runCatching { context.startActivity(appMatch.launchIntent) }.isSuccess) {
                    AssistantActionResult.AppLaunched(appMatch.label, appMatch.packageName)
                } else {
                    null
                }
            }

            "scroll_down" -> {
                val agent = MelAccessibilityAgentService.instance
                if (agent != null && MelAccessibilityAgentService.isEnabled(context)) {
                    agent.startTask(MelAgentTask.ScrollDown)
                    AssistantActionResult.AgentTaskDispatched("Menggeser layar ke bawah…")
                } else {
                    AssistantActionResult.AccessibilityRequired("Geser layar otomatis")
                }
            }

            "scroll_up" -> {
                val agent = MelAccessibilityAgentService.instance
                if (agent != null && MelAccessibilityAgentService.isEnabled(context)) {
                    agent.startTask(MelAgentTask.ScrollUp)
                    AssistantActionResult.AgentTaskDispatched("Menggeser layar ke atas…")
                } else {
                    AssistantActionResult.AccessibilityRequired("Geser layar otomatis")
                }
            }

            "back" -> {
                val agent = MelAccessibilityAgentService.instance
                if (agent != null && MelAccessibilityAgentService.isEnabled(context)) {
                    agent.startTask(MelAgentTask.NavigateBack)
                    AssistantActionResult.AgentTaskDispatched("Menekan tombol Kembali…")
                } else {
                    AssistantActionResult.AccessibilityRequired("Navigasi kembali otomatis")
                }
            }

            "home" -> {
                val agent = MelAccessibilityAgentService.instance
                if (agent != null && MelAccessibilityAgentService.isEnabled(context)) {
                    agent.startTask(MelAgentTask.NavigateHome)
                    AssistantActionResult.AgentTaskDispatched("Kembali ke layar utama…")
                } else {
                    AssistantActionResult.AccessibilityRequired("Navigasi layar utama")
                }
            }

            "click_text" -> {
                if (target.isBlank() || target.length > 40) return null
                val agent = MelAccessibilityAgentService.instance
                if (agent != null && MelAccessibilityAgentService.isEnabled(context)) {
                    agent.startTask(MelAgentTask.ClickByText(target))
                    AssistantActionResult.AgentTaskDispatched("Mencari \"$target\" (otomatis berhenti pada tombol/popup konfirmasi)…")
                } else {
                    AssistantActionResult.AccessibilityRequired("Mencari \"$target\"")
                }
            }

            else -> null
        }
    }

    private fun normalizeCasualAndTypos(raw: String): String {
        var text = raw.lowercase(Locale.ROOT)
        val replacements = listOf(
            Regex("""\b(?:hospot|hotspod|hotspt|hspot|hotpot|hotspost|hostpot)\b""") to "hotspot",
            Regex("""\b(?:wi\s+fi|wipi|waifi|wfi)\b""") to "wifi",
            Regex("""\b(?:blutut|bluetoth|blututh|bluethooth|bluth)\b""") to "bluetooth",
            Regex("""\b(?:pengambang|devloper|deploper|developr|opsidev|dev\s*option(?:s)?)\b""") to "pengembang",
            Regex("""\b(?:tampian|tmpilan|kcerahan|cerahan)\b""") to "tampilan",
            Regex("""\b(?:batrai|batre|batery|batrei)\b""") to "baterai",
            Regex("""\b(?:penyimpnan|pympanan|storag)\b""") to "penyimpanan",
            Regex("""\b(?:bukain|bukanin|bukak|bukakin|openin|tolong\s+buka)\b""") to "buka",
            Regex("""\b(?:nyalain|hidupin|aktifin|idupin|nyalakanlah)\b""") to "nyalakan",
            Regex("""\b(?:matiin|nonaktifin|matikanlah)\b""") to "matikan",
            Regex("""\b(?:carin|cariin|carikanlah)\b""") to "carikan",
            Regex("""\b(?:pengtran|pgaturan|seting(?:an)?|stelan)\b""") to "pengaturan"
        )
        for ((pattern, replacement) in replacements) {
            text = pattern.replace(text, replacement)
        }
        return text.trim()
    }

    private fun openSettingsAction(context: Context, action: String): Boolean {
        val intent = Intent(action).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (runCatching { context.startActivity(intent) }.isSuccess) {
            true
        } else {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }.isSuccess
        }
    }

    fun findInstalledApp(context: Context, requestedName: String): InstalledAppMatch? {
        val pm = context.packageManager
        val normalizedQuery = normalize(requestedName)
        if (normalizedQuery.isBlank()) return null

        val candidateTerms = buildList {
            add(normalizedQuery)
            APP_ALIASES[normalizedQuery]?.forEach { add(normalize(it)) }
        }.distinct()

        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = runCatching { pm.queryIntentActivities(mainIntent, 0) }.getOrNull().orEmpty()

        var bestMatch: InstalledAppMatch? = null
        var bestScore = 0

        for (info in resolveInfos) {
            val activityInfo = info.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            val label = runCatching { info.loadLabel(pm)?.toString().orEmpty() }.getOrDefault("").trim()
            if (label.isEmpty()) continue
            val normLabel = normalize(label)
            val normPkg = normalize(pkg.substringAfterLast('.'))

            var score = 0
            for (term in candidateTerms) {
                score = maxOf(
                    score,
                    when {
                        normLabel == term -> 100
                        normLabel.startsWith(term) -> 85
                        term.length >= 3 && normLabel.contains(term) -> 70
                        normPkg == term && term.length >= 3 -> 65
                        term.length >= 4 && normLabel.split(' ').any { it == term } -> 78
                        term.length >= 4 && term.contains(normLabel) && normLabel.length >= 4 -> 55
                        else -> 0
                    }
                )
            }

            if (score > bestScore) {
                val launch = pm.getLaunchIntentForPackage(pkg)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (launch != null) {
                    bestScore = score
                    bestMatch = InstalledAppMatch(
                        label = label,
                        packageName = pkg,
                        launchIntent = launch
                    )
                }
            }
        }
        return bestMatch
    }

    fun openWhatsAppDraft(context: Context, message: String) {
        val encoded = Uri.encode(message)
        val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=$encoded")).apply {
            setPackage("com.whatsapp")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(waIntent) }.isSuccess) return

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(sendIntent, "Kirim draft pesan").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    private fun normalize(text: String): String {
        return text.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
