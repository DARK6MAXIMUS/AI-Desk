package com.adesk.app.feature.terminal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.adesk.app.di.AppGraph
import com.adesk.app.feature.terminal.data.TerminalRepositoryImpl
import com.adesk.app.feature.terminal.domain.TerminalRepository
import com.adesk.app.shared.data.terminal.TerminalExtensionManager
import com.adesk.app.shared.domain.model.TerminalEntry
import com.adesk.app.shared.domain.model.TerminalExtensionInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TerminalViewModel(
    private val repo: TerminalRepository,
    private val extensions: TerminalExtensionManager,
    val session: TerminalSessionController
) : ViewModel() {
    val history: StateFlow<List<TerminalEntry>> = repo.history

    private val _ui = MutableStateFlow(TerminalUiState(homePath = repo.homePath, workingDir = repo.currentDir))
    val ui: StateFlow<TerminalUiState> = _ui

    init {
        session.onCtrlChanged = { pressed -> _ui.update { it.copy(ctrlPressed = pressed) } }
        session.onSessionFinished = {
            _ui.update { it.copy(sessionFinished = true, message = "Сессия терминала завершена. Нажмите «Перезапустить».") }
        }
    }

    fun clearMessage() = _ui.update { it.copy(message = null) }

    fun clearJournal() = repo.clear()

    fun openJournal() = _ui.update { it.copy(showJournal = true) }
    fun closeJournal() = _ui.update { it.copy(showJournal = false) }

    fun openExtensions() {
        _ui.update { it.copy(showExtensions = true) }
        refreshExtensions()
    }

    fun closeExtensions() = _ui.update { it.copy(showExtensions = false) }

    fun refreshExtensions() {
        if (_ui.value.extensionsLoading) return
        _ui.update { it.copy(extensionsLoading = true, extensionsError = null) }
        viewModelScope.launch {
            val result = extensions.catalog()
            result.fold(
                onSuccess = { list ->
                    _ui.update {
                        it.copy(
                            extensions = list.map(::toUi),
                            extensionsLoading = false,
                            extensionsError = null
                        )
                    }
                },
                onFailure = { e ->
                    val installed = extensions.installed()
                    _ui.update {
                        it.copy(
                            extensions = installed.map(::toUi),
                            extensionsLoading = false,
                            extensionsError = "Не удалось загрузить каталог: ${e.message}. Проверьте подключение к интернету."
                        )
                    }
                }
            )
        }
    }

    fun installExtension(id: String) {
        if (_ui.value.extensionsBusyId != null) return
        _ui.update { it.copy(extensionsBusyId = id, extensionsError = null) }
        viewModelScope.launch {
            val result = extensions.install(id)
            result.fold(
                onSuccess = { info ->
                    _ui.update {
                        it.copy(
                            extensionsBusyId = null,
                            message = "Расширение «${info.name}» установлено: ${info.commands.joinToString(", ")}"
                        )
                    }
                    session.sendText(". \"\$HOME/env.sh\" 2>/dev/null\n")
                    refreshExtensions()
                },
                onFailure = { e ->
                    _ui.update {
                        it.copy(extensionsBusyId = null, extensionsError = "Ошибка установки: ${e.message}")
                    }
                }
            )
        }
    }

    fun removeExtension(id: String) {
        if (_ui.value.extensionsBusyId != null) return
        _ui.update { it.copy(extensionsBusyId = id, extensionsError = null) }
        viewModelScope.launch {
            extensions.remove(id).fold(
                onSuccess = {
                    _ui.update { it.copy(extensionsBusyId = null, message = "Расширение «$id» удалено") }
                    session.sendText(". \"\$HOME/env.sh\" 2>/dev/null\n")
                    refreshExtensions()
                },
                onFailure = { e ->
                    _ui.update {
                        it.copy(extensionsBusyId = null, extensionsError = "Ошибка удаления: ${e.message}")
                    }
                }
            )
        }
    }

    fun restartSession() {
        session.restart()
        _ui.update { it.copy(sessionFinished = false, message = null) }
    }

    fun toggleCtrl() {
        session.toggleCtrl()
    }

    fun sendText(text: String) = session.sendText(text)

    private fun toUi(info: TerminalExtensionInfo) = TerminalExtensionUi(
        id = info.id,
        name = info.name,
        version = info.version,
        description = info.description,
        commands = info.commands,
        installed = info.installed
    )

    override fun onCleared() {
        session.finish()
        super.onCleared()
    }

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val c = AppGraph.container
                TerminalViewModel(
                    repo = TerminalRepositoryImpl(c.terminalExecutor, c.terminalHistory),
                    extensions = c.terminalExtensions,
                    session = TerminalSessionController(c.appContext) { c.terminalExtensions.envPath() }
                )
            }
        }
    }
}
