package com.adesk.app.shared.data.network

import com.adesk.app.shared.domain.model.ScanRequest
import com.adesk.app.shared.domain.model.TerminalCommandResult
import com.adesk.app.shared.domain.usecase.NetworkScanParser

/**
 * Текстовый интерфейс сканера сети для терминала и агента ИИ:
 * перехватывает команду `netscan ...` и возвращает таблицу найденных портов.
 */
class NetworkTools(private val scanner: NetworkScanner) {
    suspend fun executeNetscanCommand(command: String, workingDir: String): TerminalCommandResult? {
        val trimmed = command.trim()
        if (!COMMAND_REGEX.matches(trimmed)) return null
        val start = System.currentTimeMillis()
        return try {
            val args = splitArgs(trimmed).drop(1)
            val request: ScanRequest = NetworkScanParser.parseCommand(args)
            val results = scanner.scan(request)
            val elapsed = System.currentTimeMillis() - start
            val parsed = NetworkScanParser.parse(request, scanner.detectLocalNetwork())
            TerminalCommandResult(
                command = trimmed,
                stdout = formatResults(results, parsed.targets.size, parsed.ports.size, elapsed),
                stderr = "",
                exitCode = 0,
                durationMs = elapsed,
                workingDir = workingDir
            )
        } catch (e: IllegalArgumentException) {
            TerminalCommandResult(
                command = trimmed,
                stdout = "",
                stderr = e.message ?: "Ошибка сканирования",
                exitCode = 1,
                durationMs = System.currentTimeMillis() - start,
                workingDir = workingDir
            )
        } catch (e: Exception) {
            TerminalCommandResult(
                command = trimmed,
                stdout = "",
                stderr = "Ошибка сканирования: ${e.message ?: e.javaClass.simpleName}",
                exitCode = 1,
                durationMs = System.currentTimeMillis() - start,
                workingDir = workingDir
            )
        }
    }

    private fun formatResults(
        results: List<com.adesk.app.shared.domain.model.ScanResult>,
        hostCount: Int,
        portCount: Int,
        elapsedMs: Long
    ): String {
        if (results.isEmpty()) {
            return "Проверено адресов: $hostCount, портов: $portCount, время: $elapsedMs мс.\n" +
                "Открытых портов не найдено."
        }
        val hosts = results.map { it.ip }.distinct().size
        return buildString {
            append("Проверено адресов: $hostCount, портов: $portCount, время: $elapsedMs мс.\n")
            append("Найдено хостов: $hosts, открытых портов: ${results.size}.\n")
            results.forEach { item ->
                val name = item.hostname?.let { " ($it)" }.orEmpty()
                append(item.ip).append(name).append(':').append(item.port).append(' ').append(item.service).append('\n')
            }
        }.trimEnd()
    }

    private fun splitArgs(command: String): List<String> =
        Regex("\"[^\"]*\"|'[^']*'|\\S+").findAll(command)
            .map { it.value.trim('"', '\'') }
            .toList()

    companion object {
        private val COMMAND_REGEX = Regex("^netscan(?:\\s+[^\\s;&|`<>]+)*\\s*$")
    }
}
