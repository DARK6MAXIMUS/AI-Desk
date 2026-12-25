package com.adesk.app.feature.terminal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.adesk.app.di.AppGraph
import com.adesk.app.feature.terminal.data.TerminalRepositoryImpl
import com.adesk.app.feature.terminal.domain.TerminalRepository
import com.adesk.app.shared.domain.model.TerminalEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TerminalViewModel(private val repo: TerminalRepository) : ViewModel() {

    val history: StateFlow<List<TerminalEntry>> = repo.history

    private val _ui = MutableStateFlow(
        TerminalUiState(homePath = repo.homePath, workingDir = repo.currentDir)
    )
    val ui: StateFlow<TerminalUiState> = _ui

    fun onInput(v: String) = _ui.update { it.copy(input = v.take(MAX_INPUT)) }

    fun run() {
        val command = _ui.value.input.trim()
        if (command.isBlank() || _ui.value.running) return
        execute(command, clearInput = true)
    }

    fun quickRun(command: String) = execute(command, clearInput = false)

    private fun execute(command: String, clearInput: Boolean) {
        if (_ui.value.running) return
        _ui.update {
            it.copy(
                input = if (clearInput) "" else it.input,
                running = true,
                message = null
            )
        }
        viewModelScope.launch {
            try {
                val result = repo.run(command)
                _ui.update { it.copy(workingDir = result.workingDir.ifBlank { it.workingDir }) }
                if (_ui.value.running && result.exitCode != 0 && !result.timedOut) {
                    _ui.update { it.copy(message = "Команда завершилась с кодом ${result.exitCode}") }
                }
            } finally {
                _ui.update { it.copy(running = false) }
            }
        }
    }

    fun stop() {
        repo.cancel()
        _ui.update { it.copy(running = false, message = "Команда остановлена") }
    }

    fun clear() {
        repo.clear()
        _ui.update { it.copy(message = null) }
    }

    fun clearMessage() = _ui.update { it.copy(message = null) }

    companion object {
        private const val MAX_INPUT = 4_000

        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val c = AppGraph.container
                TerminalViewModel(TerminalRepositoryImpl(c.terminalEngine, c.terminalHistory))
            }
        }
    }
}
