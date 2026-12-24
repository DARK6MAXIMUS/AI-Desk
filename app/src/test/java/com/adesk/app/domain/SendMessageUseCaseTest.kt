package com.adesk.app.shared.domain.usecase

import com.adesk.app.shared.domain.model.AttachmentEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SendMessageUseCaseTest {

    private fun attachment(name: String, text: String) =
        AttachmentEntity(chatId = 1, name = name, text = text, tokensEst = 1)

    @Test
    fun emptyListGivesEmptyContext() {
        assertEquals("", SendMessageUseCase.buildDocumentContext(emptyList(), 100))
    }

    @Test
    fun contextRespectsLimit() {
        val result = SendMessageUseCase.buildDocumentContext(
            listOf(attachment("a", "x".repeat(100)), attachment("b", "y".repeat(100))),
            50
        )
        assertEquals(50, result.length)
        assertTrue(result.startsWith("### a\n"))
    }

    @Test
    fun contextStopsBeforeSecondAttachmentWhenFull() {
        val result = SendMessageUseCase.buildDocumentContext(
            listOf(attachment("a", "x".repeat(200)), attachment("b", "y")),
            30
        )
        assertTrue(result.length <= 30)
        assertFalse(result.contains("### b"))
    }
}
