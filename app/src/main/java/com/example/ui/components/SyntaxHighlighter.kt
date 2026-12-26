package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import java.util.Locale

private val CODE_KEYWORDS = setOf(
    "abstract", "as", "async", "await", "break", "case", "catch", "class", "companion",
    "const", "constructor", "continue", "data", "default", "def", "defer", "delete",
    "do", "elif", "else", "enum", "export", "extends", "false", "final", "finally",
    "fn", "for", "from", "fun", "func", "function", "get", "go", "if", "implements",
    "import", "in", "init", "inner", "interface", "internal", "is", "lambda", "lateinit",
    "let", "match", "mut", "namespace", "new", "nil", "none", "null", "object", "open",
    "operator", "override", "package", "pass", "private", "protected", "pub", "public",
    "raise", "readonly", "return", "sealed", "select", "self", "set", "static", "struct",
    "super", "suspend", "switch", "this", "throw", "throws", "true", "try", "type",
    "typealias", "typeof", "undefined", "use", "val", "var", "void", "when", "where",
    "while", "with", "yield", "and", "or", "not", "true", "false", "by", "out"
)

private val HTML_TAG_REGEX = Regex("""(</?[a-zA-Z][a-zA-Z0-9-]*|/?>)""")
private val TOKEN_REGEX = Regex(
    """(//[^\n]*|#[^\n]*|/\*[\s\S]*?\*/|<!--[\s\S]*?-->|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|`(?:\\.|[^`\\])*`|\b\d+(?:\.\d+)?[fFdDlL]?\b|@[a-zA-Z_][a-zA-Z0-9_]*|\b[A-Z][a-zA-Z0-9_]*\b|\b[a-z_][a-zA-Z0-9_]*(?=\s*\()|\b[a-zA-Z_][a-zA-Z0-9_]*\b)"""
)
private val CSS_PROP_REGEX = Regex("""([a-zA-Z-]+)(?=\s*:)""")
private val COLOR_HEX_REGEX = Regex("""#[0-9a-fA-F]{3,8}\b""")

fun highlightCode(
    code: String,
    language: String,
    isDark: Boolean,
    defaultTextColor: Color
): AnnotatedString {
    val keywordColor = if (isDark) Color(0xFFC678DD) else Color(0xFF8B2FC9)
    val stringColor = if (isDark) Color(0xFF98C379) else Color(0xFF1F7A3E)
    val numberColor = if (isDark) Color(0xFFD19A66) else Color(0xFFB45309)
    val typeColor = if (isDark) Color(0xFF56B6C2) else Color(0xFF0E7490)
    val functionColor = if (isDark) Color(0xFF61AFEF) else Color(0xFF1D4ED8)
    val annotationColor = if (isDark) Color(0xFFE5C07B) else Color(0xFFA16207)
    val tagColor = if (isDark) Color(0xFFE06C75) else Color(0xFFBE123C)
    val attrColor = if (isDark) Color(0xFFD19A66) else Color(0xFF9A3412)
    val commentColor = if (isDark) Color(0xFF6B7280) else Color(0xFF64748B)
    val cssPropColor = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1)

    val lang = language.trim().lowercase(Locale.ROOT)
    val isMarkup = lang in setOf("html", "xml", "svg", "htm", "jsx", "tsx")
    val isCss = lang in setOf("css", "scss", "sass", "less")
    val isHashComment = lang in setOf("python", "py", "bash", "sh", "shell", "yaml", "yml", "toml", "ruby")
    val isSlashComment = !isMarkup && !isHashComment && lang != "sql"

    return buildAnnotatedString {
        append(code)
        addStyle(SpanStyle(color = defaultTextColor), 0, code.length)

        if (isCss) {
            CSS_PROP_REGEX.findAll(code).forEach { m ->
                addStyle(SpanStyle(color = cssPropColor), m.range.first, m.range.last + 1)
            }
            COLOR_HEX_REGEX.findAll(code).forEach { m ->
                addStyle(SpanStyle(color = numberColor, fontWeight = FontWeight.Medium), m.range.first, m.range.last + 1)
            }
        }

        if (isMarkup) {
            HTML_TAG_REGEX.findAll(code).forEach { m ->
                addStyle(SpanStyle(color = tagColor, fontWeight = FontWeight.Medium), m.range.first, m.range.last + 1)
            }
            val attrRegex = Regex("""\s([a-zA-Z_:][a-zA-Z0-9_.:-]*)(?=\s*=)""")
            attrRegex.findAll(code).forEach { m ->
                val group = m.groups[1] ?: return@forEach
                addStyle(SpanStyle(color = attrColor), group.range.first, group.range.last + 1)
            }
        }

        TOKEN_REGEX.findAll(code).forEach { match ->
            val token = match.value
            val start = match.range.first
            val end = match.range.last + 1

            when {
                token.startsWith("/*") || token.startsWith("<!--") -> {
                    addStyle(SpanStyle(color = commentColor, fontStyle = FontStyle.Italic), start, end)
                }
                isSlashComment && token.startsWith("//") -> {
                    addStyle(SpanStyle(color = commentColor, fontStyle = FontStyle.Italic), start, end)
                }
                isHashComment && token.startsWith("#") -> {
                    addStyle(SpanStyle(color = commentColor, fontStyle = FontStyle.Italic), start, end)
                }
                token.startsWith("\"") || token.startsWith("'") || token.startsWith("`") -> {
                    addStyle(SpanStyle(color = stringColor), start, end)
                }
                token.startsWith("@") -> {
                    addStyle(SpanStyle(color = annotationColor, fontWeight = FontWeight.Medium), start, end)
                }
                token.first().isDigit() -> {
                    addStyle(SpanStyle(color = numberColor), start, end)
                }
                !isCss && token.lowercase(Locale.ROOT) in CODE_KEYWORDS -> {
                    addStyle(SpanStyle(color = keywordColor, fontWeight = FontWeight.Medium), start, end)
                }
                token.first().isUpperCase() -> {
                    addStyle(SpanStyle(color = typeColor), start, end)
                }
                end < code.length && code.substring(end).trimStart().startsWith("(") -> {
                    addStyle(SpanStyle(color = functionColor), start, end)
                }
            }
        }
    }
}

fun buildColoredCodeHtml(code: String, language: String): String {
    val lower = language.trim().lowercase(Locale.ROOT)
    val escaped = code
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
    val highlighted = escaped
        .replace(Regex("""("(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*')"""), "<span class=\"str\">$1</span>")
        .replace(
            Regex("""\b(fun|val|var|class|object|data|sealed|interface|return|if|else|when|for|while|import|package|const|let|function|async|await|export|default|def|try|catch|true|false|null)\b"""),
            "<span class=\"kw\">$1</span>"
        )
        .replace(Regex("""\b(\d+(?:\.\d+)?)\b"""), "<span class=\"num\">$1</span>")
    return """<!DOCTYPE html><html><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1"><style>body{margin:0;padding:18px;font-family:ui-monospace,monospace;background:#0d1017;color:#e5e7eb;font-size:12.5px;line-height:1.65}h4{margin:0 0 10px;font-family:system-ui,sans-serif;color:#56b6c2;font-size:11.5px;letter-spacing:.06em;text-transform:uppercase}pre{margin:0;white-space:pre-wrap;word-break:break-word;background:#151924;border:1px solid rgba(255,255,255,.08);padding:14px;border-radius:14px}.kw{color:#c678dd;font-weight:600}.str{color:#98c379}.num{color:#d19a66}</style></head><body><h4>Snapshot · $lower</h4><pre>$highlighted</pre></body></html>"""
}
