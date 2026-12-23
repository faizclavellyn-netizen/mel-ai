package com.example.assistant

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import java.util.Locale

sealed interface MelAgentTask {
    data class ToggleHotspot(val enable: Boolean) : MelAgentTask
    data class ClickByText(val targetText: String) : MelAgentTask
    data object ScrollDown : MelAgentTask
    data object ScrollUp : MelAgentTask
    data object NavigateBack : MelAgentTask
    data object NavigateHome : MelAgentTask
}

/**
 * Optional experimental AccessibilityService for MelAI Agent.
 * Designed with multi-brand label matching (Samsung One UI, Xiaomi, Oppo/Realme, Vivo, Stock),
 * checked-state awareness (so turning ON never toggles OFF), strict safety blocklist,
 * and bounded step counts so it stops cleanly instead of blindly mis-clicking.
 */
class MelAccessibilityAgentService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var activeTask: MelAgentTask? = null
    private var remainingSteps: Int = 0
    private var taskDeadlineMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onInterrupt() {
        cancelCurrentTask()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val task = activeTask ?: return
        if (System.currentTimeMillis() > taskDeadlineMs || remainingSteps <= 0) {
            cancelCurrentTask()
            return
        }
        val pkg = event?.packageName?.toString().orEmpty()
        if (isBlockedSensitivePackage(pkg)) {
            cancelCurrentTask()
            return
        }
        handler.removeCallbacks(stepRunnable)
        handler.postDelayed(stepRunnable, 280L)
    }

    private val stepRunnable = Runnable {
        executeStep()
    }

    fun startTask(task: MelAgentTask) {
        handler.removeCallbacks(stepRunnable)
        when (task) {
            MelAgentTask.NavigateBack -> {
                performGlobalAction(GLOBAL_ACTION_BACK)
                return
            }
            MelAgentTask.NavigateHome -> {
                performGlobalAction(GLOBAL_ACTION_HOME)
                return
            }
            MelAgentTask.ScrollDown -> {
                performSwipe(scrollDown = true)
                return
            }
            MelAgentTask.ScrollUp -> {
                performSwipe(scrollDown = false)
                return
            }
            else -> {
                activeTask = task
                remainingSteps = MAX_TASK_STEPS
                taskDeadlineMs = System.currentTimeMillis() + TASK_TIMEOUT_MS
                handler.postDelayed(stepRunnable, 650L)
            }
        }
    }

    private fun cancelCurrentTask() {
        activeTask = null
        remainingSteps = 0
        handler.removeCallbacks(stepRunnable)
    }

    private fun executeStep() {
        val task = activeTask ?: return
        if (System.currentTimeMillis() > taskDeadlineMs || remainingSteps <= 0) {
            cancelCurrentTask()
            return
        }
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString().orEmpty()
        if (isBlockedSensitivePackage(pkg) || isDangerousScreen(root)) {
            cancelCurrentTask()
            return
        }

        if (isConfirmationPopupScreen(root)) {
            cancelCurrentTask()
            notifyStoppedForConfirmation()
            return
        }

        remainingSteps--

        when (task) {
            is MelAgentTask.ToggleHotspot -> {
                val handled = tryToggleHotspot(root, task.enable)
                if (handled) {
                    cancelCurrentTask()
                } else if (remainingSteps > 0) {
                    performSwipe(scrollDown = true)
                    handler.postDelayed(stepRunnable, 650L)
                }
            }

            is MelAgentTask.ClickByText -> {
                if (isDangerousActionText(task.targetText)) {
                    cancelCurrentTask()
                    return
                }
                val clicked = tryClickMatchingNode(root, listOf(task.targetText))
                if (clicked) {
                    cancelCurrentTask()
                } else if (remainingSteps > 0) {
                    performSwipe(scrollDown = true)
                    handler.postDelayed(stepRunnable, 650L)
                }
            }

            else -> cancelCurrentTask()
        }
    }

    private fun tryToggleHotspot(root: AccessibilityNodeInfo, enable: Boolean): Boolean {
        // 1. Check if we are already on the Hotspot screen with a direct Switch/Toggle
        val directSwitch = findHotspotSwitch(root)
        if (directSwitch != null) {
            val isCurrentlyOn = directSwitch.isChecked
            if (isCurrentlyOn == enable) {
                return true // Already in desired state — never flip accidentally!
            }
            return clickNodeOrParent(directSwitch)
        }

        // 2. Otherwise, look for the Hotspot menu row to navigate into it (ID + EN + OEM labels)
        val enteredMenu = tryClickMatchingNode(root, HOTSPOT_MENU_LABELS)
        if (enteredMenu) {
            handler.postDelayed(stepRunnable, 700L)
        }
        return false
    }

    private fun findHotspotSwitch(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val textBlob = buildString {
            append(node.text?.toString().orEmpty())
            append(' ')
            append(node.contentDescription?.toString().orEmpty())
        }.lowercase(Locale.ROOT)

        val className = node.className?.toString().orEmpty()
        val isSwitchLike = className.contains("Switch", ignoreCase = true) ||
            className.contains("ToggleButton", ignoreCase = true) ||
            node.isCheckable

        if (isSwitchLike && HOTSPOT_MENU_LABELS.any { textBlob.contains(it) }) {
            return node
        }

        // If this is a labeled Hotspot row, search its parent for an attached Switch widget
        if (HOTSPOT_MENU_LABELS.any { textBlob.contains(it) }) {
            val parent = node.parent
            if (parent != null) {
                val siblingSwitch = findFirstCheckableChild(parent)
                if (siblingSwitch != null) return siblingSwitch
            }
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val match = findHotspotSwitch(child)
            if (match != null) return match
        }
        return null
    }

    private fun findFirstCheckableChild(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val className = node.className?.toString().orEmpty()
        if (node.isCheckable || className.contains("Switch", ignoreCase = true)) {
            return node
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findFirstCheckableChild(child)
            if (found != null) return found
        }
        return null
    }

    private fun tryClickMatchingNode(root: AccessibilityNodeInfo, keywords: List<String>): Boolean {
        val normalizedKeywords = keywords.map { it.lowercase(Locale.ROOT).trim() }.filter { it.isNotEmpty() }
        if (normalizedKeywords.isEmpty()) return false

        val candidate = findBestTextNode(root, normalizedKeywords) ?: return false
        return clickNodeOrParent(candidate)
    }

    private fun findBestTextNode(
        node: AccessibilityNodeInfo,
        keywords: List<String>
    ): AccessibilityNodeInfo? {
        val label = (node.text?.toString() ?: node.contentDescription?.toString()).orEmpty()
            .lowercase(Locale.ROOT)
            .trim()

        if (label.isNotEmpty() && !isDangerousActionText(label)) {
            val matched = keywords.any { kw -> label == kw || label.contains(kw) }
            if (matched) return node
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findBestTextNode(child, keywords)
            if (found != null) return found
        }
        return null
    }

    private fun clickNodeOrParent(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        var hops = 0
        while (current != null && hops < 4) {
            if (current.isClickable && current.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return true
            }
            current = current.parent
            hops++
        }
        return false
    }

    private fun performSwipe(scrollDown: Boolean) {
        val metrics = resources.displayMetrics
        val centerX = metrics.widthPixels * 0.5f
        val startY = metrics.heightPixels * (if (scrollDown) 0.72f else 0.30f)
        val endY = metrics.heightPixels * (if (scrollDown) 0.28f else 0.74f)
        val path = Path().apply {
            moveTo(centerX, startY)
            lineTo(centerX, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 320L))
            .build()
        runCatching { dispatchGesture(gesture, null, null) }
    }

    private fun isBlockedSensitivePackage(packageName: String): Boolean {
        val lower = packageName.lowercase(Locale.ROOT)
        return BLOCKED_PACKAGE_KEYWORDS.any { lower.contains(it) }
    }

    private fun isDangerousScreen(root: AccessibilityNodeInfo): Boolean {
        val texts = StringBuilder()
        collectVisibleText(root, texts, maxNodes = 80)
        val screenBlob = texts.toString().lowercase(Locale.ROOT)
        return DANGEROUS_SCREEN_PHRASES.any { screenBlob.contains(it) }
    }

    /**
     * Stops Agent Mode whenever a confirmation popup / dialog appears (e.g. Batalkan / OK /
     * Izinkan / Aktifkan / Nonaktifkan / Blokir / Tolak) so MelAI leaves the choice to the user.
     */
    private fun isConfirmationPopupScreen(root: AccessibilityNodeInfo): Boolean {
        val buttonLabels = mutableListOf<String>()
        val hasDialogClass = booleanArrayOf(false)
        inspectPopupCandidates(root, buttonLabels, hasDialogClass, maxNodes = 90)
        if (buttonLabels.isEmpty()) return false

        val confirmHits = buttonLabels.count { POPUP_ACTION_BUTTON_REGEX.containsMatchIn(it) }
        val cancelHits = buttonLabels.count { POPUP_CANCEL_BUTTON_REGEX.containsMatchIn(it) }

        return (hasDialogClass[0] && (confirmHits >= 1 || cancelHits >= 1)) ||
            (cancelHits >= 1 && confirmHits >= 1) ||
            confirmHits >= 2
    }

    private fun inspectPopupCandidates(
        node: AccessibilityNodeInfo,
        outButtons: MutableList<String>,
        hasDialogClass: BooleanArray,
        maxNodes: Int,
        visited: IntArray = intArrayOf(0)
    ) {
        if (visited[0] >= maxNodes) return
        visited[0]++

        val cls = node.className?.toString().orEmpty()
        if (cls.contains("AlertDialog", ignoreCase = true) ||
            cls.contains("Dialog", ignoreCase = true)
        ) {
            hasDialogClass[0] = true
        }

        val isButtonLike = cls.contains("Button", ignoreCase = true) ||
            (node.isClickable && node.childCount == 0)
        if (isButtonLike) {
            val label = (node.text?.toString() ?: node.contentDescription?.toString())
                .orEmpty()
                .lowercase(Locale.ROOT)
                .trim()
            if (label.length in 1..28) {
                outButtons.add(label)
            }
        }

        for (i in 0 until node.childCount) {
            if (visited[0] >= maxNodes) return
            val child = node.getChild(i) ?: continue
            inspectPopupCandidates(child, outButtons, hasDialogClass, maxNodes, visited)
        }
    }

    private fun notifyStoppedForConfirmation() {
        handler.post {
            runCatching {
                Toast.makeText(
                    applicationContext,
                    "MelAI berhenti di popup konfirmasi — silakan pilih sendiri.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun collectVisibleText(node: AccessibilityNodeInfo, out: StringBuilder, maxNodes: Int, visited: IntArray = intArrayOf(0)) {
        if (visited[0] >= maxNodes) return
        visited[0]++
        node.text?.let {
            out.append(it)
            out.append(' ')
        }
        node.contentDescription?.let {
            out.append(it)
            out.append(' ')
        }
        for (i in 0 until node.childCount) {
            if (visited[0] >= maxNodes) return
            val child = node.getChild(i) ?: continue
            collectVisibleText(child, out, maxNodes, visited)
        }
    }

    private fun isDangerousActionText(text: String): Boolean {
        val lower = text.lowercase(Locale.ROOT).trim()
        if (lower.isEmpty()) return false
        return DANGEROUS_TEXT_REGEX.containsMatchIn(lower)
    }

    companion object {
        private const val MAX_TASK_STEPS = 6
        private const val TASK_TIMEOUT_MS = 10_000L

        @Volatile
        var instance: MelAccessibilityAgentService? = null
            private set

        private val HOTSPOT_MENU_LABELS = listOf(
            "mobile hotspot",
            "hotspot seluler",
            "hotspot pribadi",
            "personal hotspot",
            "portable hotspot",
            "wi-fi hotspot",
            "hotspot wi-fi",
            "tethering",
            "penambatan",
            "hotspot"
        )

        private val BLOCKED_PACKAGE_KEYWORDS = listOf(
            "bank",
            "dana",
            "ovo",
            "gopay",
            "shopee",
            "bca",
            "mandiri",
            "bri",
            "bni",
            "jago",
            "seabank",
            "paypal",
            "wallet",
            "vending"
        )

        private val DANGEROUS_SCREEN_PHRASES = listOf(
            "reset pabrik",
            "setelan pabrik",
            "factory reset",
            "factory data reset",
            "erase all data",
            "hapus semua data",
            "hapus semua",
            "reset jaringan",
            "reset pengaturan",
            "reset semua",
            "hapus akun",
            "delete account",
            "copot pemasangan",
            "uninstall",
            "konfirmasi pembayaran",
            "masukkan sandi",
            "enter password",
            "verifikasi pin",
            "enter pin"
        )

        private val POPUP_CANCEL_BUTTON_REGEX = Regex(
            pattern = """\b(?:batal(?:kan)?|cancel|tolak|deny|jangan(?:\s+izinkan)?|don'?t\s+allow|nanti|later|tidak|no)\b""",
            option = RegexOption.IGNORE_CASE
        )

        private val POPUP_ACTION_BUTTON_REGEX = Regex(
            pattern = """\b(?:ok|oke|ya|yes|izinkan|allow|permit|aktifkan|enable|nonaktifkan|disable|blokir|block|setuju|agree|konfirmasi|confirm|lanjut(?:kan)?|continue|hapus|delete|erase|reset|copot|uninstall|simpan|save|terapkan|apply|paksa\s+berhenti|force\s+stop)\b""",
            option = RegexOption.IGNORE_CASE
        )

        private val DANGEROUS_TEXT_REGEX = Regex(
            pattern = """\b(?:hapus|delete|erase|uninstall|copot|reset|setel\s+ulang|factory|pabrik|format|pulihkan|restore|recovery|pemulihan|clear\s+data|force\s+stop|paksa\s+berhenti|bayar|pay|transfer|password|sandi|pin|ok|oke|ya|yes|batal(?:kan)?|cancel|tolak|deny|confirm|konfirmasi|setuju|agree|lanjut(?:kan)?|continue|izinkan|allow|permit|aktifkan|enable|nonaktifkan|disable|blokir|block|simpan|terapkan)\b""",
            option = RegexOption.IGNORE_CASE
        )

        fun isEnabled(context: Context): Boolean {
            if (instance != null) return true
            val enabledServices = runCatching {
                Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                )
            }.getOrNull().orEmpty()
            val expected = ComponentName(context, MelAccessibilityAgentService::class.java)
            return enabledServices.contains(expected.flattenToString(), ignoreCase = true) ||
                enabledServices.contains(expected.flattenToShortString(), ignoreCase = true)
        }

        fun openAccessibilitySettings(context: Context) {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }
}
