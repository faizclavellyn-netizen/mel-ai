package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.SandboxState
import com.example.data.SandboxTab
import com.example.data.TerminalEntry
import com.example.data.TerminalLineKind
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelTheme
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.TerminalBg
import com.example.ui.theme.TerminalCmd
import com.example.ui.theme.TerminalMuted
import com.example.ui.theme.TerminalOk
import com.example.ui.theme.TerminalText
import kotlinx.coroutines.delay
import java.util.Locale

private val TERMINAL_QUICK_COMMANDS = listOf("help", "ls", "status", "inspect", "preview", "clear")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandboxBottomSheet(
    state: SandboxState,
    onSelectTab: (SandboxTab) -> Unit,
    onToggleFullscreen: () -> Unit,
    onRunCommand: (String) -> Unit,
    onClearTerminal: () -> Unit,
    onCopyLogs: (String) -> Unit,
    onConsoleMessage: (String, String) -> Unit,
    onCopyCode: () -> Unit,
    onExportCode: (fileName: String, code: String) -> Unit,
    onShareCode: (fileName: String, code: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MelTheme.colors

    if (state.isFullscreen) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.glassMenu)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding(),
                color = colors.glassMenu
            ) {
                SandboxWorkspaceBody(
                    state = state,
                    isFullscreen = true,
                    onSelectTab = onSelectTab,
                    onToggleFullscreen = onToggleFullscreen,
                    onRunCommand = onRunCommand,
                    onClearTerminal = onClearTerminal,
                    onCopyLogs = onCopyLogs,
                    onConsoleMessage = onConsoleMessage,
                    onCopyCode = onCopyCode,
                    onExportCode = onExportCode,
                    onShareCode = onShareCode,
                    onDismiss = onDismiss,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            containerColor = colors.glassMenu,
            scrimColor = Color.Black.copy(alpha = 0.50f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            SandboxWorkspaceBody(
                state = state,
                isFullscreen = false,
                onSelectTab = onSelectTab,
                onToggleFullscreen = onToggleFullscreen,
                onRunCommand = onRunCommand,
                onClearTerminal = onClearTerminal,
                onCopyLogs = onCopyLogs,
                onConsoleMessage = onConsoleMessage,
                onCopyCode = onCopyCode,
                onExportCode = onExportCode,
                onShareCode = onShareCode,
                onDismiss = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(580.dp)
                    .navigationBarsPadding()
            )
        }
    }
}

@Composable
private fun SandboxWorkspaceBody(
    state: SandboxState,
    isFullscreen: Boolean,
    onSelectTab: (SandboxTab) -> Unit,
    onToggleFullscreen: () -> Unit,
    onRunCommand: (String) -> Unit,
    onClearTerminal: () -> Unit,
    onCopyLogs: (String) -> Unit,
    onConsoleMessage: (String, String) -> Unit,
    onCopyCode: () -> Unit,
    onExportCode: (String, String) -> Unit,
    onShareCode: (String, String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    var previewReloadKey by remember { mutableIntStateOf(0) }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(MelCyan.copy(alpha = if (colors.isDark) 0.14f else 0.12f))
                        .border(1.dp, MelCyan.copy(alpha = 0.28f), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = MelIcons.Terminal,
                        contentDescription = null,
                        tint = if (colors.isDark) MelCyan else colors.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "mel-runtime",
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            ),
                            maxLines = 1
                        )
                        if (state.isRunning) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MelCyan.copy(alpha = 0.12f))
                                    .border(1.dp, MelCyan.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 1.5.dp,
                                    color = MelCyan,
                                    modifier = Modifier.size(9.dp)
                                )
                                Text(
                                    text = "Proses",
                                    fontSize = 10.sp,
                                    color = colors.textSecondary,
                                    fontFamily = PlusJakartaSansFontFamily
                                )
                            }
                        }
                    }
                    Text(
                        text = state.fileName,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier.testTag("sandbox_fullscreen_button")
                ) {
                    Icon(
                        imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = if (isFullscreen) "Keluar layar penuh" else "Layar penuh",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("sandbox_close_button")
                ) {
                    Icon(
                        imageVector = MelIcons.Close,
                        contentDescription = "Tutup workspace",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // Sleek segmented pill tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (colors.isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.045f))
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SandboxTabChip(
                label = "Pratinjau",
                icon = Icons.Rounded.PlayArrow,
                selected = state.activeTab == SandboxTab.PREVIEW,
                onClick = { onSelectTab(SandboxTab.PREVIEW) },
                modifier = Modifier.weight(1f).testTag("sandbox_tab_preview")
            )
            SandboxTabChip(
                label = "Kode",
                icon = Icons.Rounded.Code,
                selected = state.activeTab == SandboxTab.CODE,
                onClick = { onSelectTab(SandboxTab.CODE) },
                modifier = Modifier.weight(1f).testTag("sandbox_tab_code")
            )
            SandboxTabChip(
                label = "Terminal",
                icon = MelIcons.Terminal,
                selected = state.activeTab == SandboxTab.TERMINAL,
                onClick = { onSelectTab(SandboxTab.TERMINAL) },
                modifier = Modifier.weight(1f).testTag("sandbox_tab_terminal")
            )
        }

        HorizontalDivider(color = colors.borderSubtle)

        when (state.activeTab) {
            SandboxTab.PREVIEW -> {
                val isLiveWeb = remember(state.code, state.language) {
                    val lower = state.language.lowercase(Locale.ROOT)
                    lower == "html" || state.code.contains("<html", true) || state.code.contains("<body", true) || state.code.contains("<div", true)
                }
                val htmlDoc = remember(state.code, state.language) {
                    buildSandboxPreviewHtml(state.code, state.language)
                }
                Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.bgHover.copy(alpha = 0.45f))
                            .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (isLiveWeb) TerminalOk.copy(alpha = 0.16f)
                                        else MelCyan.copy(alpha = 0.14f)
                                    )
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (isLiveWeb) "LIVE WEB" else "SNAPSHOT",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isLiveWeb) {
                                        if (colors.isDark) TerminalOk else Color(0xFF15803D)
                                    } else {
                                        if (colors.isDark) MelCyan else Color(0xFF0E7490)
                                    }
                                )
                            }
                            Text(
                                text = state.fileName,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.5.sp,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { previewReloadKey++ },
                                modifier = Modifier.testTag("sandbox_reload_preview_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Muat ulang pratinjau",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onExportCode(state.fileName, state.code) },
                                modifier = Modifier.testTag("sandbox_preview_export_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Unduh file kode",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = colors.borderSubtle)
                    SandboxWebPreview(
                        html = htmlDoc,
                        reloadKey = previewReloadKey,
                        onConsoleMessage = onConsoleMessage,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(if (isFullscreen) 0.dp else 10.dp)
                            .clip(RoundedCornerShape(if (isFullscreen) 0.dp else 16.dp))
                            .border(
                                width = if (isFullscreen) 0.dp else 1.dp,
                                color = colors.borderSubtle,
                                shape = RoundedCornerShape(if (isFullscreen) 0.dp else 16.dp)
                            )
                    )
                }
            }

            SandboxTab.CODE -> {
                SandboxCodePane(
                    fileName = state.fileName,
                    language = state.language,
                    code = state.code,
                    onCopyCode = onCopyCode,
                    onExportCode = { onExportCode(state.fileName, state.code) },
                    onShareCode = { onShareCode(state.fileName, state.code) },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            }

            SandboxTab.TERMINAL -> {
                SandboxTerminalPane(
                    logs = state.terminalLogs,
                    onRunCommand = onRunCommand,
                    onClearTerminal = onClearTerminal,
                    onCopyLogs = {
                        val allLogs = state.terminalLogs.joinToString("\n") { it.text }
                        onCopyLogs(allLogs)
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SandboxCodePane(
    fileName: String,
    language: String,
    code: String,
    onCopyCode: () -> Unit,
    onExportCode: () -> Unit,
    onShareCode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    var copied by remember(code) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800L)
            copied = false
        }
    }

    val lines = remember(code) { if (code.isEmpty()) listOf("") else code.split("\n") }
    val sizeLabel = remember(code) {
        val bytes = code.toByteArray(Charsets.UTF_8).size
        if (bytes >= 1024) String.format(Locale.US, "%.1f KB", bytes / 1024f) else "$bytes B"
    }
    val gutterNumbers = remember(lines.size) {
        (1..lines.size).joinToString("\n")
    }
    val highlighted = remember(code, language, colors.isDark, colors.textPrimary) {
        highlightCode(
            code = code,
            language = language,
            isDark = colors.isDark,
            defaultTextColor = colors.textPrimary
        )
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.bgHover.copy(alpha = 0.45f))
                .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = fileName,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${language.uppercase(Locale.ROOT)} · ${lines.size} baris · $sizeLabel",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = colors.textMuted,
                    maxLines = 1
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        onCopyCode()
                        copied = true
                    },
                    modifier = Modifier.testTag("sandbox_copy_code_button")
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = if (copied) "Kode tersalin" else "Salin kode",
                        tint = if (copied) (if (colors.isDark) TerminalOk else Color(0xFF15803D)) else colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onShareCode,
                    modifier = Modifier.testTag("sandbox_share_code_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Bagikan kode",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onExportCode,
                    modifier = Modifier.testTag("sandbox_export_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Unduh atau ekspor kode",
                        tint = if (colors.isDark) MelCyan else colors.textPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = colors.borderSubtle)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(colors.codeBg)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 18.dp)
            ) {
                Text(
                    text = gutterNumbers,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.5.sp,
                        lineHeight = 19.5.sp,
                        color = colors.textMuted.copy(alpha = 0.55f),
                        textAlign = TextAlign.End
                    ),
                    modifier = Modifier
                        .padding(start = 10.dp, end = 10.dp)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .background(colors.borderSubtle)
                )
                SelectionContainer(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 10.dp, end = 16.dp)
                ) {
                    Text(
                        text = highlighted,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 19.5.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SandboxTabChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) {
            if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color.White
        } else {
            Color.Transparent
        },
        animationSpec = tween(180),
        label = "sandboxTabBg"
    )
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(10.dp),
        color = bg,
        shadowElevation = if (selected && !colors.isDark) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.textPrimary else colors.textMuted,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) colors.textPrimary else colors.textSecondary,
                fontFamily = PlusJakartaSansFontFamily,
                maxLines = 1
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SandboxWebPreview(
    html: String,
    reloadKey: Int,
    onConsoleMessage: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val compositeKey = "$reloadKey::$html"
    AndroidView(
        modifier = modifier.background(Color.White),
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.domStorageEnabled = false
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                        if (consoleMessage != null) {
                            onConsoleMessage(
                                consoleMessage.messageLevel().name,
                                consoleMessage.message()
                            )
                        }
                        return true
                    }
                }
                tag = compositeKey
                loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            }
        },
        update = { webView ->
            if (webView.tag != compositeKey) {
                webView.tag = compositeKey
                webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            }
        }
    )
}

@Composable
private fun SandboxTerminalPane(
    logs: List<TerminalEntry>,
    onRunCommand: (String) -> Unit,
    onClearTerminal: () -> Unit,
    onCopyLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    var input by remember { mutableStateOf("") }
    var copiedLogs by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) listState.animateScrollToItem(logs.lastIndex)
    }
    LaunchedEffect(copiedLogs) {
        if (copiedLogs) {
            delay(1600L)
            copiedLogs = false
        }
    }

    Column(modifier = modifier.background(TerminalBg)) {
        // Modern terminal chrome bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF131620))
                .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFEF4444).copy(alpha = 0.78f)))
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFF59E0B).copy(alpha = 0.78f)))
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF22C55E).copy(alpha = 0.78f)))
                }
                Text(
                    text = "shell · mel-runtime",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = TerminalMuted
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        onCopyLogs()
                        copiedLogs = true
                    },
                    modifier = Modifier.testTag("terminal_copy_logs_button")
                ) {
                    Icon(
                        imageVector = if (copiedLogs) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = "Salin log terminal",
                        tint = if (copiedLogs) TerminalOk else TerminalMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onClearTerminal,
                    modifier = Modifier.testTag("terminal_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Bersihkan terminal",
                        tint = TerminalMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

        SelectionContainer(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(logs) { entry ->
                    val color = when (entry.kind) {
                        TerminalLineKind.CMD -> TerminalCmd
                        TerminalLineKind.OK -> TerminalOk
                        TerminalLineKind.MUTED -> TerminalMuted
                        TerminalLineKind.NORMAL -> TerminalText
                    }
                    Text(
                        text = entry.text,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 18.5.sp,
                            color = color
                        )
                    )
                }
            }
        }

        // One-tap quick command pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TERMINAL_QUICK_COMMANDS.forEach { cmd ->
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.11f), RoundedCornerShape(999.dp))
                        .clickable { onRunCommand(cmd) }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cmd,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = TerminalCmd
                    )
                }
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.09f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF10131B))
                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "mel ~$",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = TerminalOk
            )
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 13.sp,
                    color = Color.White
                ),
                cursorBrush = SolidColor(TerminalCmd),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    val trimmed = input.trim()
                    if (trimmed.isNotEmpty()) {
                        onRunCommand(trimmed)
                        input = ""
                    }
                }),
                decorationBox = { inner ->
                    if (input.isEmpty()) {
                        Text(
                            text = "ketik perintah…",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.5.sp,
                            color = TerminalMuted
                        )
                    }
                    inner()
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("sandbox_terminal_input")
            )
            IconButton(
                onClick = {
                    val trimmed = input.trim()
                    if (trimmed.isNotEmpty()) {
                        onRunCommand(trimmed)
                        input = ""
                    }
                },
                enabled = input.isNotBlank(),
                modifier = Modifier.testTag("sandbox_terminal_send_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(
                            if (input.isNotBlank()) TerminalCmd.copy(alpha = 0.22f)
                            else Color.White.copy(alpha = 0.06f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = "Jalankan perintah",
                        tint = if (input.isNotBlank()) TerminalCmd else TerminalMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

private fun buildSandboxPreviewHtml(code: String, lang: String): String {
    val lower = lang.lowercase(Locale.ROOT)
    if (lower == "html" || code.contains("<html", true) || code.contains("<body", true) || code.contains("<div", true)) {
        return code
    }
    return buildColoredCodeHtml(code, lower)
}
