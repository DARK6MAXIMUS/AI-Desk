package com.adesk.app.core.design.component

enum class CalloutType(val label: String) {
    NOTE("Заметка"),
    TIP("Совет"),
    IMPORTANT("Важно"),
    WARNING("Внимание"),
    DANGER("Осторожно"),
    QUOTE("Цитата")
}

sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Quote(val lines: List<String>, val callout: CalloutType?, val title: String?) : MdBlock
    data class ListItem(val marker: String, val text: String, val indent: Int, val isTask: Boolean = false) : MdBlock
    data class Code(val language: String, val code: String) : MdBlock
    data class Footnote(val id: String, val text: String) : MdBlock
    data object Divider : MdBlock
}
