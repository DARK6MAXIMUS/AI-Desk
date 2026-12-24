package com.adesk.app.core.design.component

private val HEADING = Regex("""^(#{1,6})\s+(.+)$""")
private val DIVIDER = Regex("""^\s*(-{3,}|\*{3,}|_{3,})\s*$""")
private val QUOTE = Regex("""^\s*>\s?(.*)$""")
private val CALLOUT = Regex("""^\[!([A-Za-z]+)\]\s*(.*)$""")
private val LIST_ITEM = Regex("""^(\s*)([-*+]|\d+[.)])\s+(.*)$""")
private val TASK = Regex("""^\[([ xX])\]\s+(.*)$""")
private val FOOTNOTE_DEF = Regex("""^\[\^([^\]]+)\]:\s+(.*)$""")

internal fun parseMarkdown(text: String): List<MdBlock> {
    val blocks = mutableListOf<MdBlock>()
    val lines = text.replace("\r\n", "\n").split('\n')
    val paragraph = mutableListOf<String>()
    fun flushParagraph() {
        if (paragraph.isNotEmpty()) {
            blocks += MdBlock.Paragraph(paragraph.joinToString("\n"))
            paragraph.clear()
        }
    }

    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trimStart()
        if (trimmed.startsWith("```")) {
            flushParagraph()
            val lang = trimmed.removePrefix("```").trim().ifBlank { "code" }
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trimStart().startsWith("```")) {
                codeLines += lines[i]
                i++
            }
            if (i < lines.size) i++
            blocks += MdBlock.Code(lang, codeLines.joinToString("\n").trimEnd())
            continue
        }
        if (line.isBlank()) {
            flushParagraph()
            i++
            continue
        }
        val footnoteMatch = FOOTNOTE_DEF.matchEntire(line)
        if (footnoteMatch != null) {
            flushParagraph()
            blocks += MdBlock.Footnote(footnoteMatch.groupValues[1], footnoteMatch.groupValues[2].trim())
            i++
            continue
        }
        val headingMatch = HEADING.matchEntire(line)
        if (headingMatch != null) {
            flushParagraph()
            blocks += MdBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2].trim())
            i++
            continue
        }
        if (DIVIDER.matches(line)) {
            flushParagraph()
            blocks += MdBlock.Divider
            i++
            continue
        }
        if (QUOTE.matches(line)) {
            flushParagraph()
            val quoteLines = mutableListOf<String>()
            while (i < lines.size) {
                val m = QUOTE.matchEntire(lines[i]) ?: break
                quoteLines += m.groupValues[1]
                i++
            }
            val first = quoteLines.firstOrNull().orEmpty()
            val calloutMatch = CALLOUT.matchEntire(first.trim())
            if (calloutMatch != null) {
                val type = when (calloutMatch.groupValues[1].uppercase()) {
                    "TIP" -> CalloutType.TIP
                    "IMPORTANT" -> CalloutType.IMPORTANT
                    "WARNING" -> CalloutType.WARNING
                    "DANGER", "CAUTION", "BUG" -> CalloutType.DANGER
                    "QUOTE" -> CalloutType.QUOTE
                    else -> CalloutType.NOTE
                }
                val title = calloutMatch.groupValues[2].trim().ifBlank { type.label }
                blocks += MdBlock.Quote(quoteLines.drop(1), type, title)
            } else {
                blocks += MdBlock.Quote(quoteLines, null, null)
            }
            continue
        }
        val listMatch = LIST_ITEM.matchEntire(line)
        if (listMatch != null) {
            flushParagraph()
            val indent = listMatch.groupValues[1].length / 2
            val rawMarker = listMatch.groupValues[2]
            val content = listMatch.groupValues[3]
            val taskMatch = TASK.matchEntire(content)
            if (taskMatch != null && rawMarker in listOf("-", "*", "+")) {
                val checked = taskMatch.groupValues[1].lowercase() == "x"
                blocks += MdBlock.ListItem(
                    marker = if (checked) "☑" else "☐",
                    text = taskMatch.groupValues[2],
                    indent = indent,
                    isTask = true
                )
            } else {
                val marker = if (rawMarker in listOf("-", "*", "+")) "•" else rawMarker
                blocks += MdBlock.ListItem(marker, content, indent)
            }
            i++
            continue
        }
        paragraph += line
        i++
    }
    flushParagraph()
    return blocks
}
