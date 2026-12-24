package com.adesk.app.shared.domain.usecase

import com.adesk.app.shared.domain.model.MessageEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchInChatUseCaseTest {

    private fun msg(id: Long, content: String) =
        MessageEntity(chatId = 1, role = "user", content = content, id = id)

    @Test
    fun emptyQueryReturnsNothing() {
        assertTrue(SearchInChatUseCase.findMatches(listOf(msg(1, "привет")), "").isEmpty())
        assertTrue(SearchInChatUseCase.findMatches(listOf(msg(1, "привет")), "   ").isEmpty())
    }

    @Test
    fun caseInsensitive() {
        val matches = SearchInChatUseCase.findMatches(listOf(msg(1, "Привет Мир"), msg(2, "пока")), "ПРИВЕТ")
        assertEquals(1, matches.size)
        assertEquals(1L, matches[0].messageId)
        assertEquals(0, matches[0].position)
    }

    @Test
    fun cyrillicAndPositions() {
        val list = listOf(msg(1, "кот"), msg(2, "собака"), msg(3, "Котик"))
        val matches = SearchInChatUseCase.findMatches(list, "кот")
        assertEquals(2, matches.size)
        assertEquals(0, matches[0].position)
        assertEquals(2, matches[1].position)
    }

    @Test
    fun noMatchReturnsEmpty() {
        assertTrue(SearchInChatUseCase.findMatches(listOf(msg(1, "привет")), "xyz").isEmpty())
    }
}