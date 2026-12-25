package com.adesk.app.shared.data.network

import android.content.Context
import android.net.ConnectivityManager
import com.adesk.app.shared.domain.model.LocalNetworkInfo
import com.adesk.app.shared.domain.model.ScanProgress
import com.adesk.app.shared.domain.model.ScanRequest
import com.adesk.app.shared.domain.model.ScanResult
import com.adesk.app.shared.domain.usecase.NetworkScanParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger

fun interface SocketConnector {
    fun connect(ip: String, port: Int, timeoutMs: Int): Boolean
}

class DefaultSocketConnector : SocketConnector {
    override fun connect(ip: String, port: Int, timeoutMs: Int): Boolean =
        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(InetAddress.getByName(ip), port), timeoutMs)
                true
            }
        } catch (_: IOException) {
            false
        } catch (_: SecurityException) {
            false
        }
}

/**
 * TCP connect-скан локальной сети с правами приложения (без root).
 * ICMP и ARP без root недоступны, поэтому хосты ищутся по открытым TCP-портам.
 * Все проверки идут на Dispatchers.IO ограниченным числом воркеров (64),
 * прогресс обновляется порциями, отмена корутины останавливает скан.
 */
class NetworkScanner(
    context: Context? = null,
    private val connector: SocketConnector = DefaultSocketConnector()
) {
    private val appContext = context?.applicationContext

    fun detectLocalNetwork(): LocalNetworkInfo? {
        detectFromConnectivity()?.let { return it }
        return detectFromInterfaces()
    }

    suspend fun scan(
        request: ScanRequest,
        progress: MutableStateFlow<ScanProgress>? = null,
        defaultNetwork: LocalNetworkInfo? = detectLocalNetwork()
    ): List<ScanResult> = withContext(Dispatchers.IO) {
        val parsed = NetworkScanParser.parse(request, defaultNetwork)
        val probes = parsed.targets.flatMap { ip -> parsed.ports.map { port -> ip to port } }
        val total = probes.size
        progress?.value = ScanProgress(done = 0, total = total, found = emptyList(), finished = total == 0)
        if (total == 0) return@withContext emptyList()

        val found = Collections.synchronizedList(mutableListOf<ScanResult>())
        val done = AtomicInteger(0)
        val next = AtomicInteger(0)
        val workers = minOf(MAX_CONCURRENCY, total)
        coroutineScope {
            repeat(workers) {
                launch {
                    while (isActive) {
                        val index = next.getAndIncrement()
                        if (index >= total) break
                        val (ip, port) = probes[index]
                        val open = connector.connect(ip, port, parsed.timeoutMs.toInt())
                        if (open) {
                            val hostname = if (request.resolveNames) resolveName(ip) else null
                            found += ScanResult(ip = ip, port = port, service = NetworkScanParser.serviceName(port), hostname = hostname)
                        }
                        val current = done.incrementAndGet()
                        if (progress != null && (current % PROGRESS_STEP == 0 || current == total)) {
                            val snapshot = sortedResults(found.toList())
                            progress.value = ScanProgress(
                                done = current,
                                total = total,
                                found = snapshot,
                                finished = current == total
                            )
                        }
                    }
                }
            }
        }
        val result = sortedResults(found.toList())
        progress?.value = ScanProgress(done = total, total = total, found = result, finished = true)
        result
    }

    private fun detectFromConnectivity(): LocalNetworkInfo? = runCatching {
        val ctx = appContext ?: return null
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return null
        val network = cm.activeNetwork ?: return null
        val lp = cm.getLinkProperties(network) ?: return null
        val address = lp.linkAddresses.firstOrNull { it.address is Inet4Address }?.address as? Inet4Address ?: return null
        val prefix = lp.linkAddresses.firstOrNull { it.address == address }?.prefixLength ?: 24
        val gateway = lp.routes.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }?.gateway?.hostAddress
        buildNetworkInfo(lp.interfaceName ?: "android", address.hostAddress.orEmpty(), prefix, gateway)
    }.getOrNull()

    private fun detectFromInterfaces(): LocalNetworkInfo? = runCatching {
        val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
        for (iface in Collections.list(interfaces)) {
            if (!iface.isUp || iface.isLoopback) continue
            for (address in Collections.list(iface.inetAddresses)) {
                if (address !is Inet4Address || address.isLoopbackAddress) continue
                val prefix = iface.interfaceAddresses
                    .firstOrNull { it.address == address }?.networkPrefixLength?.toInt() ?: 24
                return buildNetworkInfo(iface.name, address.hostAddress.orEmpty(), prefix, null)
            }
        }
        null
    }.getOrNull()

    private fun buildNetworkInfo(name: String, ip: String, prefixLength: Int, gateway: String?): LocalNetworkInfo {
        val effectivePrefix = prefixLength.coerceIn(24, 32)
        val ipValue = ipToLong(ip)
        val mask = if (effectivePrefix == 0) 0L else (0xFFFFFFFFL shl (32 - effectivePrefix)) and 0xFFFFFFFFL
        val network = ipValue and mask
        val cidr = if (effectivePrefix == 32) "$ip/32" else "${NetworkScanParser.formatIp(network)}/$effectivePrefix"
        return LocalNetworkInfo(
            interfaceName = name,
            ipAddress = ip,
            prefixLength = effectivePrefix,
            gateway = gateway,
            cidr = cidr
        )
    }

    private suspend fun resolveName(ip: String): String? = withTimeoutOrNull(400) {
        runCatching {
            val parts = ip.split('.').map { it.toInt().toByte() }.toByteArray()
            InetAddress.getByAddress(parts).canonicalHostName.takeIf { it != ip }
        }.getOrNull()
    }

    private fun sortedResults(list: List<ScanResult>): List<ScanResult> =
        list.sortedWith(compareBy<ScanResult> { ipToLong(it.ip) }.thenBy { it.port })

    private fun ipToLong(ip: String): Long {
        val parts = ip.split('.')
        if (parts.size != 4) return 0L
        var value = 0L
        for (part in parts) {
            value = (value shl 8) or (part.toLongOrNull()?.coerceIn(0, 255) ?: 0L)
        }
        return value
    }

    companion object {
        private const val MAX_CONCURRENCY = 64
        private const val PROGRESS_STEP = 16
    }
}
