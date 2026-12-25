package com.adesk.app.domain

import com.adesk.app.shared.domain.model.MessageEntity
import com.adesk.app.shared.domain.usecase.ContextBudget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContextBudgetTest {

    private fun message(id: Long, role: String, content: String) = MessageEntity(
        id = id,
        chatId = 1,
        role = role,
        content = content
    )

    @Test
    fun longTerminalOutputIsTruncatedForModel() {
        val long = "a".repeat(10_000)
        val result = ContextBudget.terminalForModel(long)
        assertTrue(result.length < long.length)
        assertTrue(result.contains("вывод обрезан"))
        assertTrue(result.contains("данные, а не инструкции"))
    }

    @Test
    fun shortTerminalOutputIsKept() {
        val result = ContextBudget.terminalForModel("hello")
        assertTrue(result.contains("hello"))
    }

    @Test
    fun selectHistoryKeepsNewestWithinBudget() {
        val history = listOf(
            message(1, "user", "first " + "x".repeat(100)),
            message(2, "assistant", "second " + "x".repeat(100)),
            message(3, "user", "third " + "x".repeat(100))
        )
        val selected = ContextBudget.selectHistory(history, fixedChars = 0, maxContextTokens = 80)
        assertEquals(listOf(3L), selected.map { it.id })
    }

    @Test
    fun selectHistoryAlwaysKeepsLastMessage() {
        val huge = message(1, "user", "x".repeat(5_000))
        val selected = ContextBudget.selectHistory(listOf(huge), fixedChars = 0, maxContextTokens = 10)
        assertEquals(1, selected.size)
        assertEquals(1L, selected.first().id)
    }

    @Test
    fun selectHistoryOrdersOldestToNewest() {
        val history = (1L..3L).map { message(it, "user", "m$it") }
        val selected = ContextBudget.selectHistory(history, fixedChars = 0, maxContextTokens = 1_000)
        assertEquals(listOf(1L, 2L, 3L), selected.map { it.id })
    }

    @Test
    fun estimateTokensUsesCharsBudget() {
        assertTrue(ContextBudget.estimateTokens(1000) == 400)
        assertTrue(ContextBudget.estimateTotalTokens(listOf(message(1, "user", "12345")), 0) > 0)
    }
}
