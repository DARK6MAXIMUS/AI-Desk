package com.adesk.app.shared.data.terminal

import com.adesk.app.shared.data.network.NetworkTools
import com.adesk.app.shared.data.ssh.SshTools
import com.adesk.app.shared.domain.model.TerminalCommandResult

/**
 * Единая точка выполнения команд терминала: приложение перехватывает свои
 * команды (pkg, netscan, ssh), остальное уходит в постоянную оболочку.
 */
class TerminalExecutor(
    private val engine: TerminalEngine,
    private val extensions: TerminalExtensionManager,
    private val networkTools: NetworkTools,
    private val sshTools: SshTools
) {
    val homePath: String get() = engine.homePath
    val currentDir: String get() = engine.currentDir

    fun cancel() = engine.cancel()

    suspend fun execute(command: String, timeoutMs: Long = TerminalEngine.DEFAULT_TIMEOUT_MS): TerminalCommandResult {
        extensions.executePkgCommand(command, engine.currentDir)?.let { return it }
        networkTools.executeNetscanCommand(command, engine.currentDir)?.let { return it }
        sshTools.executeSshCommand(command, engine.currentDir)?.let { return it }
        return engine.execute(command, timeoutMs)
    }
}
