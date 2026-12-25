package com.adesk.app.shared.domain.usecase

import com.adesk.app.shared.domain.model.TerminalCommandResult

/**
 * Извлекает команды терминала из ответа ИИ.
 * Командой считается только блок кода с языком term или terminal:
 * ```term
 * ls -la
 * ```
 */
object TerminalCommandParser {
    const val MAX_COMMANDS = 8
    private const val MAX_COMMAND_CHARS = 4_000
    private val blockRegex = Regex(
        "```(?:term|terminal)[ \\t]*\\r?\\n([\\s\\S]*?)```",
        RegexOption.IGNORE_CASE
    )

    fun extract(text: String): List<String> =
        blockRegex.findAll(text)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotBlank() }
            .take(MAX_COMMANDS)
            .map { it.take(MAX_COMMAND_CHARS) }
            .toList()

    fun formatResults(results: List<TerminalCommandResult>): String = buildString {
        append("[Терминал]\n")
        results.forEach { r ->
            append("$ ").append(r.command).append('\n')
            if (r.stdout.isNotBlank()) append(r.stdout).append('\n')
            if (r.stderr.isNotBlank()) append("Ошибки:\n").append(r.stderr).append('\n')
            append("[код возврата: ").append(r.exitCode)
            append(", ").append(r.durationMs).append(" мс")
            if (r.timedOut) append(", остановлено по таймауту")
            if (r.truncated) append(", вывод обрезан")
            append("]\n\n")
        }
    }.trimEnd()
}
