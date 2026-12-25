package com.adesk.app.domain

import com.adesk.app.shared.data.network.NetworkScanner
import com.adesk.app.shared.data.network.SocketConnector
import com.adesk.app.shared.domain.model.ScanProgress
import com.adesk.app.shared.domain.model.ScanRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkScannerTest {
    @Test
    fun scansOnlyOpenPortsAndSortsResults() = runBlocking {
        val open = setOf("192.168.1.1:22", "192.168.1.2:80", "192.168.1.2:443")
        val connector = SocketConnector { ip, port, _ -> "$ip:$port" in open }
        val scanner = NetworkScanner(context = null, connector = connector)
        val progress = MutableStateFlow(ScanProgress())
        val results = scanner.scan(
            request = ScanRequest(targetSpec = "192.168.1.0/30", portSpec = "22,80,443", timeoutMs = 100),
            progress = progress
        )
        assertEquals(listOf("192.168.1.1:22", "192.168.1.2:80", "192.168.1.2:443"), results.map { "${it.ip}:${it.port}" })
        assertEquals("SSH", results.first().service)
        assertTrue(progress.value.finished)
        assertEquals(progress.value.total, progress.value.done)
    }

    @Test
    fun emptyResultFinishesProgress() = runBlocking {
        val scanner = NetworkScanner(context = null, connector = { _, _, _ -> false })
        val progress = MutableStateFlow(ScanProgress())
        val results = scanner.scan(
            request = ScanRequest(targetSpec = "192.168.1.10", portSpec = "22", timeoutMs = 100),
            progress = progress
        )
        assertTrue(results.isEmpty())
        assertTrue(progress.value.finished)
        assertEquals(1, progress.value.done)
    }
}
