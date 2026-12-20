package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.SandboxState
import com.example.data.SandboxTab
import com.example.data.TerminalLineKind
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelTheme
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.TerminalBg
import com.example.ui.theme.TerminalCmd
import com.example.ui.theme.TerminalMuted
import com.example.ui.theme.TerminalOk
import com.example.ui.theme.TerminalText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandboxBottomSheet(
    state: SandboxState,
    onSelectTab: (SandboxTab) -> Unit,
    onRunCommand: (String) -> Unit,
    onConsoleMessage: (String, String) -> Unit,
    onCopyCode: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MelTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.glassMenu,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(540.dp)
                .navigationBarsPadding()
        ) {
            // Header (clean production terminal header, no generic green dot or Simulasi badge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "mel-runtime",
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    )
                    if (state.isRunning) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.bgHover)
                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(999.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 1.5.dp,
                                color = colors.textPrimary,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = "Menjalankan",
                                fontSize = 10.5.sp,
                                color = colors.textSecondary,
                                fontFamily = PlusJakartaSansFontFamily
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("sandbox_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup Terminal",
                        tint = colors.textSecondary
                    )
                }
            }

            // Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SandboxTabChip(
                    label = "Pratinjau",
                    icon = Icons.Rounded.PlayArrow,
                    selected = state.activeTab == SandboxTab.PREVIEW,
                    onClick = { onSelectTab(SandboxTab.PREVIEW) },
                    modifier = Modifier.testTag("sandbox_tab_preview")
                )
                SandboxTabChip(
                    label = "Kode",
                    icon = Icons.Rounded.Code,
                    selected = state.activeTab == SandboxTab.CODE,
                    onClick = { onSelectTab(SandboxTab.CODE) },
                    modifier = Modifier.testTag("sandbox_tab_code")
                )
                SandboxTabChip(
                    label = "Terminal",
                    icon = Icons.Rounded.Terminal,
                    selected = state.activeTab == SandboxTab.TERMINAL,
                    onClick = { onSelectTab(SandboxTab.TERMINAL) },
                    modifier = Modifier.testTag("sandbox_tab_terminal")
                )
            }

            HorizontalDivider(color = colors.borderSubtle)

            when (state.activeTab) {
                SandboxTab.PREVIEW -> {
                    val htmlDoc = remember(state.code, state.language) {
                        buildSandboxPreviewHtml(state.code, state.language)
                    }
                    SandboxWebPreview(
                        html = htmlDoc,
                        onConsoleMessage = onConsoleMessage,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
                SandboxTab.CODE -> {
                    Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = state.fileName,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                color = colors.textMuted
                            )
                            TextButton(onClick = onCopyCode) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = "Salin kode",
                                    modifier = Modifier.size(15.dp),
                                    tint = colors.textSecondary
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Salin kode", fontSize = 12.sp, color = colors.textSecondary)
                            }
                        }
                        HorizontalDivider(color = colors.borderSubtle)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .background(colors.codeBg)
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(14.dp)
                        ) {
                            Text(
                                text = state.code,
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 19.sp,
                                    color = colors.textPrimary
                                )
                            )
                        }
                    }
                }
                SandboxTab.TERMINAL -> {
                    SandboxTerminalPane(
                        logs = state.terminalLogs,
                        onRunCommand = onRunCommand,
                        modifier = Modifier.weight(1f).fillMaxWidth()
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
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) colors.glassSurfaceHover else Color.Transparent
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.textPrimary else colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) colors.textPrimary else colors.textSecondary,
                fontFamily = PlusJakartaSansFontFamily
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SandboxWebPreview(
    html: String,
    onConsoleMessage: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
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
                tag = html
                loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            }
        },
        update = { webView ->
            if (webView.tag != html) {
                webView.tag = html
                webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            }
        }
    )
}

@Composable
private fun SandboxTerminalPane(
    logs: List<com.example.data.TerminalEntry>,
    onRunCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) listState.animateScrollToItem(logs.lastIndex)
    }

    Column(modifier = modifier.background(TerminalBg)) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                        lineHeight = 18.sp,
                        color = color
                    )
                )
            }
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 13.sp,
                color = TerminalCmd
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
                            text = "ketik help, ls, status, inspect, clear…",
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
        }
    }
}

private fun buildSandboxPreviewHtml(code: String, lang: String): String {
    val lower = lang.lowercase()
    if (lower == "html" || code.contains("<html", true) || code.contains("<body", true) || code.contains("<div", true)) {
        return code
    }
    val escaped = code
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
    return """<!DOCTYPE html><html><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1"><style>body{margin:0;padding:18px;font-family:ui-monospace,monospace;background:#0f1117;color:#eef2ff;font-size:12.5px;line-height:1.6}h4{margin:0 0 10px;font-family:system-ui,sans-serif;color:#7dd3fc;font-size:11.5px;letter-spacing:.05em;text-transform:uppercase}pre{margin:0;white-space:pre-wrap;word-break:break-word;background:#171a24;border:1px solid rgba(255,255,255,.08);padding:14px;border-radius:12px}</style></head><body><h4>Snapshot · $lower</h4><pre>$escaped</pre></body></html>"""
}
