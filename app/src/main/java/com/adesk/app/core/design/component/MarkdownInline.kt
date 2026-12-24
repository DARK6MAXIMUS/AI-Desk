package com.adesk.app.core.design.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle

internal data class MdColors(
    val text: Color,
    val secondary: Color,
    val primary: Color,
    val codeBackground: Color,
    val surface: Color,
    val outline: Color,
    val error: Color,
    val isDark: Boolean
) {
    val link: Color get() = primary
    val string: Color get() = if (isDark) Color(0xFF9CCC65) else Color(0xFF2E7D32)
    val number: Color get() = if (isDark) Color(0xFFFFB74D) else Color(0xFFB26A00)
    val warning: Color get() = if (isDark) Color(0xFFFFB74D) else Color(0xFFB26A00)
    val tip: Color get() = if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
}

private val INLINE_REGEX = Regex(
    """`([^`\n]+)`|\*\*\*(.+?)\*\*\*|\*\*(.+?)\*\*|__(.+?)__|\*(.+?)\*|(?<![A-Za-z0-9_])_([^_\n]+)_(?![A-Za-z0-9_])|~~(.+?)~~|\[([^\]]+)]\(([^)]+)\)|==(.+?)==|\[\^([^\]]+)\]"""
)

internal fun buildInlineMarkdown(
    text: String,
    color: Color,
    query: String,
    markColor: Color,
    colors: MdColors
): AnnotatedString {
    val builder = AnnotatedString.Builder()
    appendInline(builder, text, color, colors)
    val annotated = builder.toAnnotatedString()
    val q = query.trim()
    if (q.isEmpty()) return annotated
    val visible = annotated.text
    val lower = visible.lowercase()
    val needle = q.lowercase()
    val ranges = mutableListOf<Pair<Int, Int>>()
    var start = 0
    while (true) {
        val idx = lower.indexOf(needle, start)
        if (idx < 0) break
        ranges += idx to (idx + needle.length)
        start = idx + needle.length
    }
    if (ranges.isEmpty()) return annotated
    return buildAnnotatedString {
        append(annotated)
        ranges.forEach { (s, e) -> addStyle(SpanStyle(background = markColor), s, e) }
    }
}

private fun appendInline(
    builder: AnnotatedString.Builder,
    text: String,
    baseColor: Color,
    colors: MdColors
) {
    var index = 0
    for (match in INLINE_REGEX.findAll(text)) {
        if (match.range.first > index) {
            builder.append(text.substring(index, match.range.first))
        }
        val g = match.groups
        when {
            g[1] != null -> builder.withStyle(
                SpanStyle(
                    fontFamily = FontFamily.Monospace,
                    background = colors.codeBackground,
                    color = colors.primary
                )
            ) { append(g[1]!!.value) }

            g[2] != null -> builder.withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)) {
                appendInline(this, g[2]!!.value, baseColor, colors)
            }

            g[3] != null -> builder.withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                appendInline(this, g[3]!!.value, baseColor, colors)
            }

            g[4] != null -> builder.withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                appendInline(this, g[4]!!.value, baseColor, colors)
            }

            g[5] != null -> builder.withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                appendInline(this, g[5]!!.value, baseColor, colors)
            }

            g[6] != null -> builder.withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                appendInline(this, g[6]!!.value, baseColor, colors)
            }

            g[7] != null -> builder.withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                appendInline(this, g[7]!!.value, baseColor, colors)
            }

            g[8] != null && g[9] != null -> {
                val label = g[8]!!.value
                val url = g[9]!!.value
                val linkStyle = SpanStyle(color = colors.link, textDecoration = TextDecoration.Underline)
                builder.withLink(
                    LinkAnnotation.Url(url = url, styles = TextLinkStyles(style = linkStyle))
                ) {
                    appendInline(this, label, colors.link, colors)
                }
            }

            g[10] != null -> builder.withStyle(SpanStyle(background = Color(0x66FFC107))) {
                appendInline(this, g[10]!!.value, baseColor, colors)
            }

            g[11] != null -> builder.withStyle(
                SpanStyle(
                    color = colors.primary,
                    fontWeight = FontWeight.Bold,
                    baselineShift = BaselineShift.Superscript
                )
            ) { append("[${g[11]!!.value}]") }
        }
        index = match.range.last + 1
    }
    if (index < text.length) builder.append(text.substring(index))
}
