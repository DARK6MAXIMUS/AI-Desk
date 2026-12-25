package com.adesk.app.shared.domain.usecase

import com.adesk.app.shared.domain.model.LocalNetworkInfo
import com.adesk.app.shared.domain.model.ParsedScan
import com.adesk.app.shared.domain.model.ScanRequest

/**
 * Разбор целей и портов для сканера сети. Поддерживаются IPv4, CIDR,
 * диапазон последнего октета, список портов и диапазоны портов.
 * По умолчанию разрешены только частные сети и не больше 254 хостов.
 */
object NetworkScanParser {
    val DEFAULT_PORTS = listOf(22, 53, 80, 443, 445, 3389, 5555, 8080, 9100, 8000, 8443, 23)
    private const val MAX_HOSTS = 254
    private const val MAX_PORTS = 2048
    private const val MAX_PROBES = 30_000
    private const val MIN_TIMEOUT_MS = 100L
    private const val MAX_TIMEOUT_MS = 5_000L

    private val services = mapOf(
        21 to "FTP", 22 to "SSH", 23 to "Telnet", 25 to "SMTP", 53 to "DNS", 80 to "HTTP",
        110 to "POP3", 143 to "IMAP", 443 to "HTTPS", 445 to "SMB", 554 to "RTSP",
        631 to "IPP", 1883 to "MQTT", 3306 to "MySQL", 3389 to "RDP", 5000 to "UPnP",
        5432 to "PostgreSQL", 5555 to "ADB", 6379 to "Redis", 8000 to "HTTP-alt",
        8080 to "HTTP-alt", 8443 to "HTTPS-alt", 9100 to "Printer"
    )

    fun parse(request: ScanRequest, defaultNetwork: LocalNetworkInfo?): ParsedScan {
        val timeout = request.timeoutMs
        if (timeout < MIN_TIMEOUT_MS || timeout > MAX_TIMEOUT_MS) {
            throw IllegalArgumentException("Таймаут должен быть от $MIN_TIMEOUT_MS до $MAX_TIMEOUT_MS мс")
        }
        val targets = parseTargets(request.targetSpec, defaultNetwork)
        if (!request.allowPublic && targets.any { !isPrivateIp(it) }) {
            throw IllegalArgumentException(
                "Сканирование публичных адресов запрещено. Используйте --public или укажите адрес локальной сети"
            )
        }
        val ports = parsePorts(request.portSpec)
        val total = targets.size * ports.size
        if (total > MAX_PROBES) {
            throw IllegalArgumentException("Слишком много проверок ($total). Уменьшите диапазон или список портов")
        }
        return ParsedScan(targets = targets, ports = ports, timeoutMs = timeout, totalProbes = total)
    }

    fun parseCommand(args: List<String>): ScanRequest {
        var portSpec: String? = null
        var timeoutMs = 250L
        var allowPublic = false
        var resolveNames = false
        val positional = mutableListOf<String>()
        var index = 0
        while (index < args.size) {
            val arg = args[index]
            when {
                arg == "--ports" -> {
                    portSpec = args.getOrNull(index + 1)
                        ?: throw IllegalArgumentException("После --ports укажите список портов, например 22,80,443")
                    index++
                }
                arg == "--timeout" -> {
                    val raw = args.getOrNull(index + 1)
                        ?: throw IllegalArgumentException("После --timeout укажите значение в миллисекундах")
                    timeoutMs = raw.toLongOrNull()
                        ?: throw IllegalArgumentException("Таймаут должен быть числом")
                    index++
                }
                arg == "--public" -> allowPublic = true
                arg == "--names" -> resolveNames = true
                arg.startsWith("--") -> throw IllegalArgumentException("Неизвестный параметр: $arg")
                else -> positional += arg
            }
            index++
        }
        if (positional.size > 2) {
            throw IllegalArgumentException("Слишком много аргументов. Пример: netscan --ports 22,80 192.168.1.0/24")
        }
        val targetSpec = positional.getOrNull(0)
        if (positional.size == 2 && portSpec == null) portSpec = positional[1]
        return ScanRequest(
            targetSpec = targetSpec,
            portSpec = portSpec,
            timeoutMs = timeoutMs,
            allowPublic = allowPublic,
            resolveNames = resolveNames
        )
    }

    fun parseTargets(spec: String?, defaultNetwork: LocalNetworkInfo?): List<String> {
        val trimmed = spec?.trim().orEmpty()
        if (trimmed.isBlank()) {
            val cidr = defaultNetwork?.cidr
                ?: throw IllegalArgumentException(
                    "Не удалось определить локальную сеть. Укажите адрес вручную, например 192.168.1.0/24"
                )
            return parseCidr(cidr)
        }
        return when {
            trimmed.contains('/') -> parseCidr(trimmed)
            trimmed.contains('-') -> parseRange(trimmed)
            else -> listOf(formatIp(parseIpv4(trimmed) ?: throw IllegalArgumentException("Некорректный IP-адрес: $trimmed")))
        }
    }

    fun parsePorts(spec: String?): List<Int> {
        val trimmed = spec?.trim().orEmpty()
        if (trimmed.isBlank()) return DEFAULT_PORTS
        val result = sortedSetOf<Int>()
        trimmed.split(',').forEach { raw ->
            val part = raw.trim()
            if (part.isEmpty()) throw IllegalArgumentException("Пустой элемент в списке портов")
            if (part.contains('-')) {
                val bounds = part.split('-')
                if (bounds.size != 2) throw IllegalArgumentException("Некорректный диапазон портов: $part")
                val start = parsePort(bounds[0].trim())
                val end = parsePort(bounds[1].trim())
                if (start > end) throw IllegalArgumentException("Диапазон портов задан наоборот: $part")
                for (port in start..end) {
                    result += port
                    if (result.size > MAX_PORTS) throw IllegalArgumentException("Слишком много портов (максимум $MAX_PORTS)")
                }
            } else {
                result += parsePort(part)
                if (result.size > MAX_PORTS) throw IllegalArgumentException("Слишком много портов (максимум $MAX_PORTS)")
            }
        }
        if (result.isEmpty()) throw IllegalArgumentException("Не указаны порты")
        return result.toList()
    }

    fun isPrivateIp(ip: String): Boolean {
        val value = parseIpv4(ip) ?: return false
        val a = ((value shr 24) and 0xFF).toInt()
        val b = ((value shr 16) and 0xFF).toInt()
        return a == 10 || (a == 172 && b in 16..31) || (a == 192 && b == 168) ||
            (a == 169 && b == 254) || a == 127
    }

    fun serviceName(port: Int): String = services[port] ?: "порт $port"

    fun formatIp(value: Long): String {
        val a = (value shr 24) and 0xFF
        val b = (value shr 16) and 0xFF
        val c = (value shr 8) and 0xFF
        val d = value and 0xFF
        return "$a.$b.$c.$d"
    }

    private fun parseCidr(spec: String): List<String> {
        val parts = spec.split('/')
        if (parts.size != 2) throw IllegalArgumentException("Некорректный формат CIDR: $spec")
        val base = parseIpv4(parts[0].trim()) ?: throw IllegalArgumentException("Некорректный IP в CIDR: $spec")
        val prefix = parts[1].trim().toIntOrNull() ?: throw IllegalArgumentException("Некорректная маска CIDR: $spec")
        if (prefix !in 0..32) throw IllegalArgumentException("Маска CIDR должна быть от 0 до 32")
        if (prefix < 24) throw IllegalArgumentException("Слишком большой диапазон: максимум 254 адреса (/24)")
        val mask = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
        val network = base and mask
        val hostCount = 1L shl (32 - prefix)
        val includeAll = prefix >= 31
        val first = if (includeAll) 0L else 1L
        val last = if (includeAll) hostCount - 1 else hostCount - 2
        if (last - first + 1 > MAX_HOSTS) throw IllegalArgumentException("Слишком много адресов: максимум $MAX_HOSTS")
        return (first..last).map { offset -> formatIp(network + offset) }
    }

    private fun parseRange(spec: String): List<String> {
        val dash = spec.indexOf('-')
        val basePart = spec.substring(0, dash).trim()
        val endPart = spec.substring(dash + 1).trim()
        val base = parseIpv4(basePart) ?: throw IllegalArgumentException("Некорректный IP в диапазоне: $spec")
        val lastOctet = (base and 0xFF).toInt()
        val endOctet = endPart.toIntOrNull() ?: throw IllegalArgumentException("Некорректный конец диапазона: $spec")
        if (endOctet !in 0..255) throw IllegalArgumentException("Последний октет должен быть от 0 до 255")
        if (lastOctet > endOctet) throw IllegalArgumentException("Диапазон задан наоборот: $spec")
        val count = endOctet - lastOctet + 1
        if (count > MAX_HOSTS) throw IllegalArgumentException("Слишком много адресов: максимум $MAX_HOSTS")
        val networkBase = base and 0xFFFFFF00L
        return (lastOctet..endOctet).map { octet -> formatIp(networkBase or octet.toLong()) }
    }

    private fun parsePort(raw: String): Int {
        val port = raw.toIntOrNull() ?: throw IllegalArgumentException("Некорректный порт: $raw")
        if (port !in 1..65535) throw IllegalArgumentException("Порт должен быть от 1 до 65535: $raw")
        return port
    }

    private fun parseIpv4(ip: String): Long? {
        val parts = ip.trim().split('.')
        if (parts.size != 4) return null
        var value = 0L
        for (part in parts) {
            if (part.isEmpty() || part.length > 3) return null
            val octet = part.toIntOrNull() ?: return null
            if (octet !in 0..255) return null
            value = (value shl 8) or octet.toLong()
        }
        return value
    }
}
