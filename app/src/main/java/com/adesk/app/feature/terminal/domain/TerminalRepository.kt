package com.adesk.app.feature.terminal.domain

import com.adesk.app.shared.domain.model.TerminalCommandResult
import com.adesk.app.shared.domain.model.TerminalEntry
import kotlinx.coroutines.flow.StateFlow

interface TerminalRepository {
    val history: StateFlow<List<TerminalEntry>>
    val homePath: String
    val currentDir: String
    suspend fun run(command: String): TerminalCommandResult
    fun cancel()
    fun clear()
}
