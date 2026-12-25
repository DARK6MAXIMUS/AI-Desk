package com.adesk.app.shared.domain.usecase

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RecoverStaleStateUseCaseTest {
    private class FakeSource : StaleStateSource {
        var messagesCalls = 0
        var attachmentsCalls = 0
        override suspend fun recoverStaleMessages(): Int {
            messagesCalls++
            return 3
        }
        override suspend fun recoverStaleAttachments(): Int {
            attachmentsCalls++
            return 2
        }
    }

    @Test
    fun reportsBothCounters() = runTest {
        val fake = FakeSource()
        val report = RecoverStaleStateUseCase(fake)()
        assertEquals(3, report.messages)
        assertEquals(2, report.attachments)
        assertEquals(1, fake.messagesCalls)
        assertEquals(1, fake.attachmentsCalls)
    }

    @Test
    fun idempotentSecondRun() = runTest {
        val fake = FakeSource()
        val useCase = RecoverStaleStateUseCase(fake)
        useCase()
        useCase()
        assertEquals(2, fake.messagesCalls)
        assertEquals(2, fake.attachmentsCalls)
    }
}
