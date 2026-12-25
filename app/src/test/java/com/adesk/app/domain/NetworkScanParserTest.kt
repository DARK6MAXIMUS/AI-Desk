package com.adesk.app.domain

import com.adesk.app.shared.domain.model.LocalNetworkInfo
import com.adesk.app.shared.domain.model.ScanRequest
import com.adesk.app.shared.domain.usecase.NetworkScanParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkScanParserTest {
    @Test
    fun cidr24Produces254HostsWithoutNetworkAndBroadcast() {
        val targets = NetworkScanParser.parseTargets("192.168.1.0/24", null)
        assertEquals(254, targets.size)
        assertEquals("192.168.1.1", targets.first())
        assertEquals("192.168.1.254", targets.last())
        assertFalse(targets.contains("192.168.1.0"))
        assertFalse(targets.contains("192.168.1.255"))
    }

    @Test
    fun rangeAndSingleIp() {
        assertEquals(
            listOf("192.168.1.10", "192.168.1.11", "192.168.1.12"),
            NetworkScanParser.parseTargets("192.168.1.10-12", null)
        )
        assertEquals(listOf("10.0.0.5"), NetworkScanParser.parseTargets("10.0.0.5", null))
    }

    @Test
    fun emptyTargetUsesDetectedNetwork() {
        val network = LocalNetworkInfo("wlan0", "192.168.0.7", 24, "192.168.0.1", "192.168.0.0/24")
        val targets = NetworkScanParser.parseTargets(null, network)
        assertEquals(254, targets.size)
        assertEquals("192.168.0.1", targets.first())
    }

    @Test
    fun portsAreParsedAndValidated() {
        assertEquals(listOf(22, 80, 443), NetworkScanParser.parsePorts("22,80,443"))
        assertEquals(listOf(1, 2, 3), NetworkScanParser.parsePorts("1-3"))
        assertEquals(NetworkScanParser.DEFAULT_PORTS, NetworkScanParser.parsePorts(null))
    }

    @Test(expected = IllegalArgumentException::class)
    fun publicNetworkRejectedByDefault() {
        NetworkScanParser.parse(ScanRequest(targetSpec = "8.8.8.0/24"), null)
    }

    @Test
    fun publicNetworkAllowedExplicitly() {
        val parsed = NetworkScanParser.parse(
            ScanRequest(targetSpec = "8.8.8.8", portSpec = "53", allowPublic = true),
            null
        )
        assertEquals(1, parsed.totalProbes)
    }

    @Test(expected = IllegalArgumentException::class)
    fun tooWideCidrRejected() {
        NetworkScanParser.parseTargets("192.168.0.0/16", null)
    }

    @Test
    fun commandLineParsesFlagsAndPositionals() {
        val request = NetworkScanParser.parseCommand(
            listOf("--ports", "22,80", "--timeout", "300", "192.168.1.0/24")
        )
        assertEquals("192.168.1.0/24", request.targetSpec)
        assertEquals("22,80", request.portSpec)
        assertEquals(300L, request.timeoutMs)
        assertFalse(request.allowPublic)
    }

    @Test
    fun commandLineSecondPositionalIsPorts() {
        val request = NetworkScanParser.parseCommand(listOf("--timeout", "300", "192.168.1.10", "1-1024"))
        assertEquals("192.168.1.10", request.targetSpec)
        assertEquals("1-1024", request.portSpec)
        assertTrue(request.allowPublic.not())
    }

    @Test
    fun privateAddressesRecognized() {
        assertTrue(NetworkScanParser.isPrivateIp("192.168.1.5"))
        assertTrue(NetworkScanParser.isPrivateIp("10.1.2.3"))
        assertTrue(NetworkScanParser.isPrivateIp("172.20.1.1"))
        assertFalse(NetworkScanParser.isPrivateIp("172.32.1.1"))
        assertFalse(NetworkScanParser.isPrivateIp("8.8.8.8"))
    }

    @Test
    fun serviceNamesKnown() {
        assertEquals("SSH", NetworkScanParser.serviceName(22))
        assertEquals("порт 12345", NetworkScanParser.serviceName(12345))
    }
}
