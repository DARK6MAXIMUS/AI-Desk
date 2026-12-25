package com.adesk.app.shared.domain.model

import kotlinx.serialization.Serializable

/**
 * Результат выполнения одной команды в оболочке Android.
 * Терминал работает с правами приложения (без root).
 */
@Serializable
data class TerminalCommandResult(
    val command: String,
    val stdout: String,
    val stderr: String,
    val exitCode: Int,
    val durationMs: Long,
    val timedOut: Boolean = false,
    val truncated: Boolean = false,
    val workingDir: String = ""
)

@Serializable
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
    val timestamp: Long,
    val approval: String = "manual",
    val workingDir: String = ""
)
