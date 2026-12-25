package com.adesk.app.feature.terminal.data

import com.adesk.app.feature.terminal.domain.TerminalRepository
import com.adesk.app.shared.data.terminal.TerminalExecutor
import com.adesk.app.shared.data.terminal.TerminalHistoryStore
import com.adesk.app.shared.domain.model.TerminalCommandResult
import com.adesk.app.shared.domain.model.TerminalEntry
import kotlinx.coroutines.flow.StateFlow

class TerminalRepositoryImpl(
    private val executor: TerminalExecutor,
    private val historyStore: TerminalHistoryStore
) : TerminalRepository {
    override val history: StateFlow<List<TerminalEntry>> = historyStore.entries
    override val homePath: String = executor.homePath
    override val currentDir: String get() = executor.currentDir

    override suspend fun run(command: String): TerminalCommandResult {
        val result = executor.execute(command)
        historyStore.append(command.trim(), result, "user", "manual")
        return result
    }

    override fun cancel() = executor.cancel()

    override fun clear() = historyStore.clear()
}
