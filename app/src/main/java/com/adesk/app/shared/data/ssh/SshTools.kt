package com.adesk.app.shared.data.ssh

import com.adesk.app.shared.domain.model.SshExecOutcome
import com.adesk.app.shared.domain.model.TerminalCommandResult
import com.adesk.app.shared.domain.usecase.SshCommandParser

/**
 * Текстовый интерфейс SSH для терминала и агента ИИ: перехватывает
 * `ssh user@host "команда"` и выполняет команду через [SshManager].
 * Пароль в команду не передаётся — только импортированный ключ.
 */
class SshTools(private val manager: SshManager) {
    suspend fun executeSshCommand(command: String, workingDir: String): TerminalCommandResult? {
        val trimmed = command.trim()
        if (!SshCommandParser.isSshCommand(trimmed)) return null
        val start = System.currentTimeMillis()
        return try {
            val request = SshCommandParser.parseCommandLine(trimmed)
                ?: return null
            when (val outcome = manager.execute(request)) {
                is SshExecOutcome.Success -> {
                    val stdout = buildString {
                        if (outcome.stdout.isNotBlank()) append(outcome.stdout)
                        if (outcome.stderr.isNotBlank()) {
                            if (isNotEmpty()) append('\n')
                            append(outcome.stderr)
                        }
                        if (isNotEmpty()) append('\n')
                        append("[код возврата: ").append(outcome.exitCode).append(']')
                        if (outcome.fingerprint.isNotBlank()) {
                            append("\n[ключ хоста: ").append(outcome.fingerprint).append(']')
                        }
                    }
                    TerminalCommandResult(
                        command = trimmed,
                        stdout = stdout,
                        stderr = "",
                        exitCode = outcome.exitCode,
                        durationMs = System.currentTimeMillis() - start,
                        workingDir = workingDir
                    )
                }
                is SshExecOutcome.HostKeyUnknown -> TerminalCommandResult(
                    command = trimmed,
                    stdout = "",
                    stderr = "Неизвестный ключ хоста ${outcome.key.host}:${outcome.key.port} " +
                        "(${outcome.key.keyType}, ${outcome.key.fingerprint}). " +
                        "Откройте экран SSH и подтвердите ключ, затем повторите команду.",
                    exitCode = 1,
                    durationMs = System.currentTimeMillis() - start,
                    workingDir = workingDir
                )
                is SshExecOutcome.Error -> TerminalCommandResult(
                    command = trimmed,
                    stdout = "",
                    stderr = outcome.message,
                    exitCode = 1,
                    durationMs = System.currentTimeMillis() - start,
                    workingDir = workingDir
                )
            }
        } catch (e: IllegalArgumentException) {
            TerminalCommandResult(
                command = trimmed,
                stdout = "",
                stderr = e.message ?: "Некорректная команда SSH",
                exitCode = 1,
                durationMs = System.currentTimeMillis() - start,
                workingDir = workingDir
            )
        } catch (e: Exception) {
            TerminalCommandResult(
                command = trimmed,
                stdout = "",
                stderr = "Ошибка SSH: ${e.message ?: e.javaClass.simpleName}",
                exitCode = 1,
                durationMs = System.currentTimeMillis() - start,
                workingDir = workingDir
            )
        }
    }
}
