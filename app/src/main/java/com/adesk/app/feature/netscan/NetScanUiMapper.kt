package com.adesk.app.feature.netscan

import com.adesk.app.shared.domain.model.ScanResult

internal object NetScanUiMapper {
    fun groupHosts(results: List<ScanResult>): List<HostScanUi> =
        results.groupBy { it.ip }.map { (ip, list) ->
            HostScanUi(
                ip = ip,
                hostname = list.firstNotNullOfOrNull { it.hostname },
                ports = list.sortedBy { it.port }.map { PortScanUi(it.port, it.service) }
            )
        }

    fun formatText(hosts: List<HostScanUi>): String = buildString {
        hosts.forEach { host ->
            append(host.ip)
            if (!host.hostname.isNullOrBlank()) append(" (").append(host.hostname).append(')')
            host.ports.forEach { port ->
                append('\n').append("  ").append(port.port).append(' ').append(port.service)
            }
            append('\n')
        }
    }.trimEnd()

    fun progressText(done: Int, total: Int, foundPorts: Int): String =
        "Проверено $done из $total, найдено портов: $foundPorts"
}
