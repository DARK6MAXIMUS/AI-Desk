package com.adesk.app.feature.terminal.data

import com.adesk.app.feature.terminal.domain.TerminalRepository
import com.adesk.app.shared.data.terminal.TerminalEngine
import com.adesk.app.shared.data.terminal.TerminalHistoryStore
import com.adesk.app.shared.domain.model.TerminalCommandResult
import com.adesk.app.shared.domain.model.TerminalEntry
import kotlinx.coroutines.flow.StateFlow

class TerminalRepositoryImpl(
    private val engine: TerminalEngine,
    private val historyStore: TerminalHistoryStore
) : TerminalRepository {
    override val history: StateFlow<List<TerminalEntry>> = historyStore.entries
    override val homePath: String = engine.homePath
    override val currentDir: String get() = engine.currentDir

    override suspend fun run(command: String): TerminalCommandResult {
        val result = engine.execute(command)
        historyStore.append(command.trim(), result, "user", "manual")
        return result
    }

    override fun cancel() = engine.cancel()

    override fun clear() = historyStore.clear()
}
