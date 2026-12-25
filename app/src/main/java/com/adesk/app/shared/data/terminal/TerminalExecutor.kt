package com.adesk.app.shared.data.terminal

import com.adesk.app.shared.domain.model.TerminalCommandResult

/**
 * Единая точка выполнения команд терминала: сначала менеджер расширений
 * перехватывает `pkg ...`, всё остальное уходит в постоянную оболочку.
 */
class TerminalExecutor(
    private val engine: TerminalEngine,
    private val extensions: TerminalExtensionManager
) {
    val homePath: String get() = engine.homePath
    val currentDir: String get() = engine.currentDir

    fun cancel() = engine.cancel()

    suspend fun execute(command: String, timeoutMs: Long = TerminalEngine.DEFAULT_TIMEOUT_MS): TerminalCommandResult {
        extensions.executePkgCommand(command, engine.currentDir)?.let { return it }
        return engine.execute(command, timeoutMs)
    }
}
