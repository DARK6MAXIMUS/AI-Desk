package com.adesk.app.shared.domain.model

/**
 * Результат выполнения одной команды в оболочке Android.
 * Терминал работает с правами приложения (без root).
 */
data class TerminalCommandResult(
    val command: String,
    val stdout: String,
    val stderr: String,
    val exitCode: Int,
    val durationMs: Long,
    val timedOut: Boolean = false,
    val truncated: Boolean = false
)

data class TerminalEntry(
    val id: Long,
    val command: String,
    val stdout: String,
    val stderr: String,
    val exitCode: Int,
    val durationMs: Long,
    val timedOut: Boolean,
    val truncated: Boolean,
    val source: String,
    val timestamp: Long
)
