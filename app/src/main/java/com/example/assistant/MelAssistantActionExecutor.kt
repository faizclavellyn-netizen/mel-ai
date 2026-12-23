package com.example.assistant

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import java.util.Locale

data class InstalledAppMatch(
    val label: String,
    val packageName: String,
    val launchIntent: Intent
)

sealed interface AssistantActionResult {
    data class AppLaunched(val appName: String, val packageName: String) : AssistantActionResult
    data class AppNotFound(val requestedName: String) : AssistantActionResult
    data class AlarmScheduled(val label: String) : AssistantActionResult
    data class TimerScheduled(val label: String) : AssistantActionResult
    data class WebSearchOpened(val query: String) : AssistantActionResult
    data class YouTubeSearchOpened(val query: String) : AssistantActionResult
    data class WhatsAppDraftOpened(val message: String) : AssistantActionResult
    data class NeedsAi(val prompt: String) : AssistantActionResult
}

object MelAssistantActionExecutor {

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
        pattern = """^(?:tolong\s+)?(?:hey\s+mel[,\s]+|hai\s+mel[,\s]+|mel[,\s]+)?(?:buka(?:in|kan)?|open|launch|jalankan|masuk\s+ke)\s+(?:aplikasi|apk|app|apps|game)?\s*(.+?)$""",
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

    fun stripWakePhrase(raw: String): String {
        return raw.trim()
            .replace(Regex("^(?:hey|hai|halo|hi|oke|ok)\\s+mel[,\\s]*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^mel[,\\s]+", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    fun tryExecute(context: Context, rawInput: String): AssistantActionResult {
        val cleaned = stripWakePhrase(rawInput)
        if (cleaned.isBlank()) return AssistantActionResult.NeedsAi(rawInput)

        // 1. Alarm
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

        // 2. Timer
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

        // 3. YouTube search
        YOUTUBE_SEARCH_REGEX.find(cleaned)?.let { match ->
            val query = match.groupValues[1].trim()
            if (query.isNotEmpty()) {
                val url = "https://www.youtube.com/results?search_query=" + Uri.encode(query)
                val ytIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val started = runCatching { context.startActivity(ytIntent) }.isSuccess
                if (started) {
                    return AssistantActionResult.YouTubeSearchOpened(query)
                }
            }
        }

        // 4. WhatsApp draft
        WA_DRAFT_REGEX.find(cleaned)?.let { match ->
            val message = match.groupValues[1].trim()
            if (message.isNotEmpty()) {
                openWhatsAppDraft(context, message)
                return AssistantActionResult.WhatsAppDraftOpened(message)
            }
        }

        // 5. Open installed app (e.g., "buka Mobile Legends", "open app YouTube")
        OPEN_APP_REGEX.find(cleaned)?.let { match ->
            val targetRaw = match.groupValues[1]
                .replace(Regex("""\b(?:dong|ya|sekarang|please|pls|nya)\b""", RegexOption.IGNORE_CASE), "")
                .trim()
                .trimEnd('.', '!', '?')
            if (targetRaw.length in 1..48) {
                // Direct shortcut for Settings
                val lowered = targetRaw.lowercase(Locale.ROOT)
                if (lowered == "pengaturan" || lowered == "settings" || lowered == "setelan" || lowered == "pengaturan hp") {
                    val settingsIntent = Intent(Settings.ACTION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    if (runCatching { context.startActivity(settingsIntent) }.isSuccess) {
                        return AssistantActionResult.AppLaunched("Pengaturan", "com.android.settings")
                    }
                }

                val appMatch = findInstalledApp(context, targetRaw)
                if (appMatch != null) {
                    val ok = runCatching { context.startActivity(appMatch.launchIntent) }.isSuccess
                    if (ok) {
                        return AssistantActionResult.AppLaunched(appMatch.label, appMatch.packageName)
                    }
                }
                // Only return AppNotFound if it genuinely looks like an app command
                val wordCount = targetRaw.split(Regex("\\s+")).size
                if (wordCount <= 4) {
                    return AssistantActionResult.AppNotFound(targetRaw)
                }
            }
        }

        // 6. Explicit Google/web search
        if (cleaned.lowercase(Locale.ROOT).startsWith("cari di google ") ||
            cleaned.lowercase(Locale.ROOT).startsWith("googling ")
        ) {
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

        return AssistantActionResult.NeedsAi(cleaned)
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
