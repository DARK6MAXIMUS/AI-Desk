package com.adesk.app.shared.data.terminal

import com.adesk.app.shared.domain.model.TerminalCommandResult
import com.adesk.app.shared.domain.model.TerminalEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

/**
 * Общая история терминала: ручные команды и команды, выполненные агентом ИИ.
 * Хранится в памяти процесса, чтобы экран терминала и чат видели один журнал.
 */
class TerminalHistoryStore {
    private val nextId = AtomicLong(1)
    private val _entries = MutableStateFlow<List<TerminalEntry>>(emptyList())
    val entries: StateFlow<List<TerminalEntry>> = _entries

    fun append(command: String, result: TerminalCommandResult, source: String): TerminalEntry {
        val entry = TerminalEntry(
            id = nextId.getAndIncrement(),
            command = command,
            stdout = result.stdout,
            stderr = result.stderr,
            exitCode = result.exitCode,
            durationMs = result.durationMs,
            timedOut = result.timedOut,
            truncated = result.truncated,
            source = source,
            timestamp = System.currentTimeMillis()
        )
        _entries.update { (it + entry).takeLast(MAX_ENTRIES) }
        return entry
    }

    fun clear() {
        _entries.value = emptyList()
    }

    companion object {
        private const val MAX_ENTRIES = 200
    }
}
