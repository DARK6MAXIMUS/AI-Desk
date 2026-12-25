package com.adesk.app.shared.domain.usecase

import com.adesk.app.core.util.AppLogger
import com.adesk.app.shared.data.terminal.TerminalExecutor
import com.adesk.app.shared.data.terminal.TerminalHistoryStore
import com.adesk.app.shared.domain.model.TerminalCommandResult

/**
 * Выполнение команд, которые предложил ИИ. Каждый шаг пишется в журнал
 * терминала (с пометкой, как команда разрешена) и в aidesk.log.
 */
class AgentCommandRunner(
    private val executor: TerminalExecutor,
    private val history: TerminalHistoryStore
) {
    fun cancel() = executor.cancel()

    suspend fun run(
        commands: List<String>,
        approval: String,
        source: String = "agent"
    ): List<TerminalCommandResult> {
        val results = mutableListOf<TerminalCommandResult>()
        for (command in commands) {
            if (command.isBlank()) continue
            val result = executor.execute(command, AGENT_TIMEOUT_MS)
            history.append(command, result, source, approval)
            AppLogger.info(
                "Terminal",
                "Команда ($source/$approval): ${command.take(200)} | код=${result.exitCode} | ${result.durationMs} мс"
            )
            val preview = (result.stdout.ifBlank { result.stderr }).take(500).replace('\n', ' ')
            if (preview.isNotBlank()) AppLogger.info("Terminal", "Вывод: $preview")
            results += result
        }
        return results
    }

    fun recordBlocked(command: String, reason: String): TerminalCommandResult {
        val result = TerminalCommandResult(
            command = command,
            stdout = "",
            stderr = "Заблокировано политикой безопасности: $reason",
            exitCode = BLOCKED_EXIT,
            durationMs = 0,
            workingDir = executor.currentDir
        )
        history.append(command, result, "agent", "blocked")
        AppLogger.info("Terminal", "Команда заблокирована (agent): ${command.take(200)} | причина: $reason")
        return result
    }

    companion object {
        const val AGENT_TIMEOUT_MS = 30_000L
        const val BLOCKED_EXIT = 126
    }
}
