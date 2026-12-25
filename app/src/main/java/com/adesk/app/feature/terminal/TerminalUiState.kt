package com.adesk.app.feature.terminal

import androidx.compose.runtime.Immutable

@Immutable
data class TerminalExtensionUi(
    val id: String,
    val name: String,
    val version: String,
    val description: String,
    val commands: List<String>,
    val installed: Boolean
)

@Immutable
data class TerminalUiState(
    val homePath: String = "",
    val workingDir: String = "",
    val message: String? = null,
    val sessionFinished: Boolean = false,
    val ctrlPressed: Boolean = false,
    val showJournal: Boolean = false,
    val showExtensions: Boolean = false,
    val extensions: List<TerminalExtensionUi> = emptyList(),
    val extensionsLoading: Boolean = false,
    val extensionsBusyId: String? = null,
    val extensionsError: String? = null,
    val pkgResult: String? = null
)

sealed interface TerminalEvent {
    data object ToggleJournal : TerminalEvent
    data object ToggleExtensions : TerminalEvent
    data object RestartSession : TerminalEvent
}
