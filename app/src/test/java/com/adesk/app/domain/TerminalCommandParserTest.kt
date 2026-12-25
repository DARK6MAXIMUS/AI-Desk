package com.adesk.app.domain

import com.adesk.app.shared.domain.model.TerminalCommandResult
import com.adesk.app.shared.domain.usecase.TerminalCommandParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalCommandParserTest {

    @Test
    fun extractsTermAndTerminalBlocks() {
        val text = """
            Сейчас проверю файлы.
            ```term
            ls -la
            ```
            Потом ещё:
            ```terminal
            pwd
            ```
            ```sh
            echo "это обычный пример, не выполнять"
            ```
        """.trimIndent()
        assertEquals(listOf("ls -la", "pwd"), TerminalCommandParser.extract(text))
    }

    @Test
    fun ignoresPlainCodeBlocksAndEmptyTermBlocks() {
        val text = """
            ```kotlin
            println("hi")
            ```
            ```term

            ```
        """.trimIndent()
        assertTrue(TerminalCommandParser.extract(text).isEmpty())
    }

    @Test
    fun limitsCommandsCount() {
        val text = (1..12).joinToString("\n") { "```term\necho $it\n```" }
        assertEquals(TerminalCommandParser.MAX_COMMANDS, TerminalCommandParser.extract(text).size)
    }

    @Test
    fun formatsOutputWithExitCodeAndStderr() {
        val results = listOf(
            TerminalCommandResult(
                command = "ls",
                stdout = "a.txt",
                stderr = "",
                exitCode = 0,
                durationMs = 12
            ),
            TerminalCommandResult(
                command = "cat missing",
                stdout = "",
                stderr = "No such file",
                exitCode = 1,
                durationMs = 5,
                truncated = true
            )
        )
        val formatted = TerminalCommandParser.formatResults(results)
        assertTrue(formatted.contains("$ ls"))
        assertTrue(formatted.contains("a.txt"))
        assertTrue(formatted.contains("[код возврата: 0"))
        assertTrue(formatted.contains("No such file"))
        assertTrue(formatted.contains("[код возврата: 1"))
        assertTrue(formatted.contains("вывод обрезан"))
    }
}
