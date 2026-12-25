package com.adesk.app.shared.data.terminal

import com.adesk.app.shared.domain.model.TerminalCommandResult
import com.adesk.app.shared.domain.model.TerminalEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.atomic.AtomicLong

/**
 * Журнал терминала: ручные команды, команды агента ИИ и заблокированные команды.
 * Хранится в памяти и на диске (filesDir/terminal/journal.json), чтобы журнал
 * переживал перезапуск и по нему можно было проверить, что запускал ИИ.
 */
class TerminalHistoryStore(private val file: File) {
    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val saveMutex = Mutex()
    private val nextId = AtomicLong(1)
    private val _entries = MutableStateFlow<List<TerminalEntry>>(emptyList())
    val entries: StateFlow<List<TerminalEntry>> = _entries

    init {
        scope.launch {
            val loaded = runCatching {
                if (!file.exists()) {
                    emptyList()
                } else {
                    json.decodeFromString(ListSerializer(TerminalEntry.serializer()), file.readText())
                }
            }.getOrDefault(emptyList())
            if (loaded.isNotEmpty()) {
                _entries.update { current ->
                    val currentIds = current.mapTo(HashSet()) { it.id }
                    (loaded.filter { it.id !in currentIds } + current).takeLast(MAX_ENTRIES)
                }
                val maxId = _entries.value.maxOfOrNull { it.id } ?: 0
                nextId.updateAndGet { maxOf(it, maxId + 1) }
            }
        }
    }

    fun append(
        command: String,
        result: TerminalCommandResult,
        source: String,
        approval: String = "manual"
    ): TerminalEntry {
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
            timestamp = System.currentTimeMillis(),
            approval = approval,
            workingDir = result.workingDir
        )
        _entries.update { (it + entry).takeLast(MAX_ENTRIES) }
        persist()
        return entry
    }

    fun clear() {
        _entries.value = emptyList()
        persist()
    }

    private fun persist() {
        scope.launch {
            saveMutex.withLock {
                val snapshot = _entries.value.map {
                    it.copy(
                        stdout = it.stdout.take(MAX_PERSIST_OUTPUT),
                        stderr = it.stderr.take(MAX_PERSIST_OUTPUT)
                    )
                }
                withContext(Dispatchers.IO) {
                    runCatching {
                        file.parentFile?.mkdirs()
                        file.writeText(json.encodeToString(ListSerializer(TerminalEntry.serializer()), snapshot))
                    }
                }
            }
        }
    }

    companion object {
        private const val MAX_ENTRIES = 300
        private const val MAX_PERSIST_OUTPUT = 16_000
    }
}
