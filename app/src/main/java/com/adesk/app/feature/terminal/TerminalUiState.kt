package com.adesk.app.feature.terminal

import androidx.compose.runtime.Immutable

@Immutable
data class TerminalUiState(
    val input: String = "",
    val running: Boolean = false,
    val homePath: String = "",
    val workingDir: String = "",
    val message: String? = null
)

sealed interface TerminalEvent {
    data class Input(val value: String) : TerminalEvent
    data object Run : TerminalEvent
    data object Stop : TerminalEvent
    data object Clear : TerminalEvent
    data class QuickRun(val command: String) : TerminalEvent
}
