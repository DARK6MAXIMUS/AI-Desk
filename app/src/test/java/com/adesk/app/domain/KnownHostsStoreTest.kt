package com.adesk.app.domain

import com.adesk.app.shared.data.ssh.KnownHostsStore
import com.adesk.app.shared.domain.model.SshHostKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class KnownHostsStoreTest {
    @Test
    fun addsFindsAndRemovesKnownHost() {
        val file = File.createTempFile("known_hosts_test", ".txt").apply { delete() }
        try {
            val store = KnownHostsStore(file)
            val key = SshHostKey("192.168.1.10", 22, "ssh-ed25519", "AAAA", "SHA256:abc")
            store.add(key)
            assertEquals(1, store.count())
            assertEquals(1, store.find("192.168.1.10", 22).size)
            assertEquals("ssh-ed25519", store.find("192.168.1.10", 22).first().keyType)
            store.remove("192.168.1.10", 22)
            assertFalse(file.readText().contains("192.168.1.10"))
        } finally {
            file.delete()
        }
    }

    @Test
    fun nonStandardPortUsesBracketToken() {
        val file = File.createTempFile("known_hosts_test", ".txt").apply { delete() }
        try {
            val store = KnownHostsStore(file)
            store.add(SshHostKey("server.local", 2222, "ssh-rsa", "BBBB", "SHA256:def"))
            assertEquals(1, store.find("server.local", 2222).size)
            assertEquals(0, store.find("server.local", 22).size)
            assertTrue(file.readText().startsWith("[server.local]:2222 "))
        } finally {
            file.delete()
        }
    }

    @Test
    fun fingerprintIsDeterministicSha256() {
        val first = KnownHostsStore.fingerprint("test-key".toByteArray())
        val second = KnownHostsStore.fingerprint("test-key".toByteArray())
        assertEquals(first, second)
        assertTrue(first.startsWith("SHA256:"))
    }
}
