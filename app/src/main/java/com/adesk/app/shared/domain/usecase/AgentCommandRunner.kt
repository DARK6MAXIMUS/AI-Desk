package com.adesk.app.shared.domain.usecase

import com.adesk.app.core.util.AppLogger
import com.adesk.app.shared.data.terminal.TerminalEngine
import com.adesk.app.shared.data.terminal.TerminalHistoryStore
import com.adesk.app.shared.domain.model.TerminalCommandResult

/**
 * Выполнение команд, которые предложил ИИ. Каждый шаг пишется в общий журнал
 * терминала и в aidesk.log, чтобы было видно, что именно запустил агент.
 */
class AgentCommandRunner(
    private val engine: TerminalEngine,
    private val history: TerminalHistoryStore
) {
    fun cancel() = engine.cancel()

    suspend fun run(commands: List<String>, source: String = "agent"): List<TerminalCommandResult> {
        val results = mutableListOf<TerminalCommandResult>()
        for (command in commands) {
            if (command.isBlank()) continue
            val result = engine.execute(command)
            history.append(command, result, source)
            AppLogger.info(
                "Terminal",
                "Команда ($source): ${command.take(200)} | код=${result.exitCode} | ${result.durationMs} мс"
            )
            val preview = (result.stdout.ifBlank { result.stderr }).take(300).replace('\n', ' ')
            if (preview.isNotBlank()) AppLogger.info("Terminal", "Вывод: $preview")
            results += result
        }
        return results
    }
}
