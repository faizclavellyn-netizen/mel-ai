package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.delay
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelTheme
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily

private sealed interface MdBlock {
    data class Paragraph(val text: String) : MdBlock
    data class Heading(val level: Int, val text: String) : MdBlock
    data class BulletItem(val text: String) : MdBlock
    data class NumberedItem(val number: String, val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class CodeBlock(val language: String, val code: String) : MdBlock
}

private val CODE_FENCE_REGEX = Regex("```([a-zA-Z0-9_+#.-]*)\\s*\\n?([\\s\\S]*?)(?:```|$)")
private val NUMBERED_REGEX = Regex("^(\\d+)\\.\\s+(.*)$")
private val BULLET_REGEX = Regex("^[-•*]\\s+(.*)$")
private val HEADING_REGEX = Regex("^(#{1,3})\\s+(.*)$")

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
    if (raw.isEmpty()) return emptyList()
    val result = mutableListOf<MdBlock>()
    var lastIndex = 0

    for (match in CODE_FENCE_REGEX.findAll(raw)) {
        if (match.range.first > lastIndex) {
            parseTextBlocks(raw.substring(lastIndex, match.range.first), result)
        }
        val lang = match.groupValues[1].trim().ifEmpty { "kode" }
        val code = match.groupValues[2].trimEnd('\n')
        result.add(MdBlock.CodeBlock(language = lang, code = code))
        lastIndex = match.range.last + 1
    }
    if (lastIndex < raw.length) {
        parseTextBlocks(raw.substring(lastIndex), result)
    }
    return result
}

private fun parseTextBlocks(chunk: String, out: MutableList<MdBlock>) {
    val paragraphBuffer = StringBuilder()
    fun flushParagraph() {
        val text = paragraphBuffer.toString().trim()
        if (text.isNotEmpty()) {
            out.add(MdBlock.Paragraph(text))
        }
        paragraphBuffer.clear()
    }

    for (line in chunk.lines()) {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) {
            flushParagraph()
            continue
        }
        val heading = HEADING_REGEX.matchEntire(trimmed)
        if (heading != null) {
            flushParagraph()
            out.add(MdBlock.Heading(heading.groupValues[1].length, heading.groupValues[2]))
            continue
        }
        if (trimmed.startsWith("> ")) {
            flushParagraph()
            out.add(MdBlock.Quote(trimmed.removePrefix("> ").trim()))
            continue
        }
        val bullet = BULLET_REGEX.matchEntire(trimmed)
        if (bullet != null) {
            flushParagraph()
            out.add(MdBlock.BulletItem(bullet.groupValues[1]))
            continue
        }
        val numbered = NUMBERED_REGEX.matchEntire(trimmed)
        if (numbered != null) {
            flushParagraph()
            out.add(MdBlock.NumberedItem(numbered.groupValues[1], numbered.groupValues[2]))
            continue
        }
        if (paragraphBuffer.isNotEmpty()) paragraphBuffer.append("\n")
        paragraphBuffer.append(line.trimEnd())
    }
    flushParagraph()
}

private fun formatInlineMarkdown(
    text: String,
    inlineCodeBg: androidx.compose.ui.graphics.Color,
    primaryColor: androidx.compose.ui.graphics.Color
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end != -1) {
                    val startLen = length
                    append(text.substring(i + 1, end))
                    addStyle(
                        SpanStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            background = inlineCodeBg,
                            color = primaryColor
                        ),
                        startLen,
                        length
                    )
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            i + 1 < text.length && text[i] == '*' && text[i + 1] == '*' -> {
                val end = text.indexOf("**", i + 2)
                if (end != -1) {
                    val startLen = length
                    append(text.substring(i + 2, end))
                    addStyle(SpanStyle(fontWeight = FontWeight.SemiBold), startLen, length)
                    i = end + 2
                } else {
                    append(text[i])
                    i++
                }
            }
            text[i] == '*' && (i + 1 < text.length && text[i + 1] != ' ') -> {
                val end = text.indexOf('*', i + 1)
                if (end != -1 && end > i + 1) {
                    val startLen = length
                    append(text.substring(i + 1, end))
                    addStyle(SpanStyle(fontStyle = FontStyle.Italic), startLen, length)
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}

@Composable
fun MarkdownText(
    markdown: String,
    isStreaming: Boolean,
    onCopyCode: (String) -> Unit,
    onPreviewCode: (language: String, code: String) -> Unit,
    onFullscreenCode: (language: String, code: String) -> Unit = { lang, code -> onPreviewCode(lang, code) },
    onDownloadCode: ((language: String, code: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }

    val infinite = rememberInfiniteTransition(label = "caret")
    val caretAlpha by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(tween(460), RepeatMode.Reverse),
        label = "caretAlpha"
    )

    val content: @Composable () -> Unit = {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            blocks.forEach { block ->
                when (block) {
                    is MdBlock.Heading -> {
                        val sizeSp = when (block.level) {
                            1 -> 20.sp
                            2 -> 17.5.sp
                            else -> 15.5.sp
                        }
                        Text(
                            text = formatInlineMarkdown(block.text, colors.codeBg, colors.textPrimary),
                            style = TextStyle(
                                fontFamily = if (block.level == 1) NewsreaderFontFamily else PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = sizeSp,
                                lineHeight = sizeSp * 1.32f,
                                color = colors.textPrimary
                            )
                        )
                    }
                    is MdBlock.Paragraph -> {
                        Text(
                            text = formatInlineMarkdown(block.text, colors.codeBg, colors.textPrimary),
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 15.sp,
                                lineHeight = 23.5.sp,
                                color = colors.textPrimary
                            )
                        )
                    }
                    is MdBlock.Quote -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(colors.textMuted.copy(alpha = 0.5f))
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = formatInlineMarkdown(block.text, colors.codeBg, colors.textSecondary),
                                style = TextStyle(
                                    fontFamily = NewsreaderFontFamily,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    color = colors.textSecondary
                                )
                            )
                        }
                    }
                    is MdBlock.BulletItem -> {
                        Row(modifier = Modifier.fillMaxWidth().padding(start = 4.dp)) {
                            Text(
                                text = "•",
                                color = colors.textMuted,
                                fontSize = 15.sp,
                                modifier = Modifier.padding(end = 9.dp)
                            )
                            Text(
                                text = formatInlineMarkdown(block.text, colors.codeBg, colors.textPrimary),
                                style = TextStyle(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 15.sp,
                                    lineHeight = 23.sp,
                                    color = colors.textPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    is MdBlock.NumberedItem -> {
                        Row(modifier = Modifier.fillMaxWidth().padding(start = 2.dp)) {
                            Text(
                                text = "${block.number}.",
                                color = colors.textSecondary,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.5.sp,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text(
                                text = formatInlineMarkdown(block.text, colors.codeBg, colors.textPrimary),
                                style = TextStyle(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 15.sp,
                                    lineHeight = 23.sp,
                                    color = colors.textPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    is MdBlock.CodeBlock -> {
                        CodeBlockCard(
                            language = block.language,
                            code = block.code,
                            onCopy = { onCopyCode(block.code) },
                            onPreview = { onPreviewCode(block.language, block.code) },
                            onFullscreen = { onFullscreenCode(block.language, block.code) },
                            onDownload = onDownloadCode?.let { cb -> { cb(block.language, block.code) } }
                        )
                    }
                }
            }

            if (isStreaming) {
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .height(15.dp)
                        .alpha(caretAlpha)
                        .clip(RoundedCornerShape(1.dp))
                        .background(colors.textPrimary)
                )
            }
        }
    }

    if (isStreaming) {
        content()
    } else {
        SelectionContainer {
            content()
        }
    }
}

@Composable
private fun CodeBlockCard(
    language: String,
    code: String,
    onCopy: () -> Unit,
    onPreview: () -> Unit,
    onFullscreen: () -> Unit,
    onDownload: (() -> Unit)? = null
) {
    val colors = MelTheme.colors
    var copied by remember(code) { mutableStateOf(false) }
    val lineCount = remember(code) {
        if (code.isEmpty()) 0 else code.count { it == '\n' } + 1
    }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800L)
            copied = false
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.borderHairline, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = colors.codeBg
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.bgHover.copy(alpha = 0.5f))
                    .padding(start = 14.dp, end = 2.dp, top = 0.dp, bottom = 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = language,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textMuted
                        )
                    )
                    if (lineCount > 1) {
                        Text(
                            text = "$lineCount baris",
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = colors.textMuted.copy(alpha = 0.72f)
                            )
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onPreview,
                        modifier = Modifier.testTag("code_preview_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Pratinjau kode",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onFullscreen,
                        modifier = Modifier.testTag("code_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = "Layar penuh kode",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    if (onDownload != null) {
                        IconButton(
                            onClick = onDownload,
                            modifier = Modifier.testTag("code_download_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "Unduh kode",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            onCopy()
                            copied = true
                        },
                        modifier = Modifier.testTag("code_copy_button")
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = if (copied) "Kode tersalin" else "Salin kode",
                            tint = if (copied) colors.textPrimary else colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            val highlightedCode = remember(code, language, colors.isDark, colors.textPrimary) {
                highlightCode(
                    code = code,
                    language = language,
                    isDark = colors.isDark,
                    defaultTextColor = colors.textPrimary
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                Text(
                    text = highlightedCode,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 19.5.sp
                    )
                )
            }
        }
    }
}
