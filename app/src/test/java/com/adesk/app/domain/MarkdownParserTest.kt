package com.adesk.app.shared.domain.usecase

import com.adesk.app.core.design.component.CalloutType
import com.adesk.app.core.design.component.MdBlock
import com.adesk.app.core.design.component.parseMarkdown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest {

    @Test
    fun parsesHeadingAndParagraph() {
        val blocks = parseMarkdown("# Заголовок\n\nОбычный текст")
        assertEquals(MdBlock.Heading(1, "Заголовок"), blocks[0])
        assertEquals(MdBlock.Paragraph("Обычный текст"), blocks[1])
    }

    @Test
    fun parsesCodeFenceWithLanguage() {
        val blocks = parseMarkdown("До\n```kotlin\nval x = 1\n```\nПосле")
        assertEquals(MdBlock.Paragraph("До"), blocks[0])
        assertEquals(MdBlock.Code("kotlin", "val x = 1"), blocks[1])
        assertEquals(MdBlock.Paragraph("После"), blocks[2])
    }

    @Test
    fun parsesCalloutAndTaskList() {
        val blocks = parseMarkdown("- [x] Готово\n- [ ] Не готово\n\n> [!TIP] Совет\n> Так лучше")
        assertEquals(MdBlock.ListItem("☑", "Готово", 0, true), blocks[0])
        assertEquals(MdBlock.ListItem("☐", "Не готово", 0, true), blocks[1])
        val quote = blocks[2] as MdBlock.Quote
        assertEquals(CalloutType.TIP, quote.callout)
        assertEquals("Совет", quote.title)
        assertEquals(listOf("Так лучше"), quote.lines)
    }

    @Test
    fun parsesDivider() {
        val blocks = parseMarkdown("Текст\n---\nЕщё")
        assertEquals(MdBlock.Paragraph("Текст"), blocks[0])
        assertEquals(MdBlock.Divider, blocks[1])
        assertEquals(MdBlock.Paragraph("Ещё"), blocks[2])
    }

    @Test
    fun parsesFootnoteDefinition() {
        val blocks = parseMarkdown("Текст со сноской[^1]\n\n[^1]: Пояснение к тексту")
        assertEquals(MdBlock.Paragraph("Текст со сноской[^1]"), blocks[0])
        assertEquals(MdBlock.Footnote("1", "Пояснение к тексту"), blocks[1])
    }

    @Test
    fun parsesNestedIndentAndNumberedList() {
        val blocks = parseMarkdown("1. Первый\n  - Вложенный")
        assertEquals(MdBlock.ListItem("1.", "Первый", 0), blocks[0])
        assertEquals(MdBlock.ListItem("•", "Вложенный", 1), blocks[1])
        assertTrue(blocks.size == 2)
    }
}
