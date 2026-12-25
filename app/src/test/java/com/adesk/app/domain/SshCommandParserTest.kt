package com.adesk.app.domain

import com.adesk.app.shared.domain.usecase.SshCommandParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SshCommandParserTest {
    @Test
    fun parsesUserHostPortKeyAndCommand() {
        val request = SshCommandParser.parseCommandLine("ssh user@192.168.1.10 -p 2222 -i id_key \"uname -a\"")
        assertEquals("user", request?.user)
        assertEquals("192.168.1.10", request?.host)
        assertEquals(2222, request?.port)
        assertEquals("id_key", request?.identityName)
        assertEquals("uname -a", request?.command)
    }

    @Test
    fun defaultPortAndSimpleCommand() {
        val request = SshCommandParser.parseCommandLine("ssh root@server.local uptime")
        assertEquals(22, request?.port)
        assertEquals("uptime", request?.command)
    }

    @Test
    fun interactiveSshWithoutCommandRejected() {
        try {
            SshCommandParser.parseCommandLine("ssh user@host")
            throw AssertionError("Ожидалось исключение")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message.orEmpty().contains("команду"))
        }
    }

    @Test
    fun missingUserRejected() {
        try {
            SshCommandParser.buildRequest("", "host", 22, "ls")
            throw AssertionError("Ожидалось исключение")
        } catch (_: IllegalArgumentException) {
        }
    }

    @Test
    fun shellMetacharactersAreNotSshCommand() {
        assertFalse(SshCommandParser.isSshCommand("ssh user@host ls; rm -rf /"))
        assertFalse(SshCommandParser.isSshCommand("ssh user@host ls | cat"))
        assertTrue(SshCommandParser.isSshCommand("ssh user@host \"ls -la\""))
        assertTrue(SshCommandParser.isSshCommand("ssh user@host \"ls; uname -a\""))
        assertEquals("ls; uname -a", SshCommandParser.parseCommandLine("ssh user@host \"ls; uname -a\"")?.command)
    }

    @Test
    fun nonSshCommandIgnored() {
        assertNull(SshCommandParser.parseCommandLine("pkg list"))
    }
}
