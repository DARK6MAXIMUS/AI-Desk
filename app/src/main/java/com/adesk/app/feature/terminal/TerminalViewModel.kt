package com.adesk.app.feature.terminal

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.adesk.app.core.datastore.SettingsDataStore
import com.adesk.app.di.AppGraph
import com.adesk.app.feature.terminal.data.TerminalRepositoryImpl
import com.adesk.app.feature.terminal.domain.TerminalRepository
import com.adesk.app.shared.data.terminal.TerminalExtensionManager
import com.adesk.app.shared.domain.model.TerminalEntry
import com.adesk.app.shared.domain.model.TerminalExtensionInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class TerminalViewModel(
    private val repo: TerminalRepository,
    private val extensions: TerminalExtensionManager,
    val session: TerminalSessionController,
    private val pkgRequestFile: File,
    private val settings: SettingsDataStore,
    private val appContext: Context
) : ViewModel() {
    val history: StateFlow<List<TerminalEntry>> = repo.history

    private val _ui = MutableStateFlow(TerminalUiState(homePath = repo.homePath, workingDir = repo.currentDir))
    val ui: StateFlow<TerminalUiState> = _ui

    init {
        session.onCtrlChanged = { pressed -> _ui.update { it.copy(ctrlPressed = pressed) } }
        session.onSessionFinished = {
            _ui.update { it.copy(sessionFinished = true, message = "Сессия терминала завершена. Нажмите «Перезапустить».") }
        }
        session.onFontSizeChanged = { sp ->
            viewModelScope.launch { settings.setTerminalFontSize(sp) }
        }
        viewModelScope.launch {
            val saved = settings.settings.first().terminalFontSize
            session.setFontSize(saved)
        }
        TerminalSessionService.start(appContext)
        watchPkgRequests()
    }

    private fun watchPkgRequests() {
        viewModelScope.launch {
            while (isActive) {
                delay(PKG_POLL_MS)
                val request = withContext(Dispatchers.IO) {
                    if (!pkgRequestFile.exists()) return@withContext null
                    val lines = runCatching { pkgRequestFile.readLines() }.getOrDefault(emptyList())
                    runCatching { pkgRequestFile.delete() }
                    buildRequest(lines)
                } ?: continue
                val result = repo.run(request)
                val output = buildString {
                    if (result.stdout.isNotBlank()) append(result.stdout)
                    if (result.stderr.isNotBlank()) {
                        if (isNotEmpty()) append("\n")
                        append(result.stderr)
                    }
                    if (isEmpty()) append("Готово")
                }
                _ui.update { it.copy(pkgResult = output) }
                val parts = request.split(Regex("\\s+"))
                val sub = parts.getOrNull(1)?.lowercase()
                if (parts.firstOrNull()?.lowercase() == "pkg" &&
                    sub in setOf("install", "add", "remove", "uninstall", "delete", "update", "refresh")
                ) {
                    session.sendText(". \"\$HOME/env.sh\" 2>/dev/null\n")
                }
            }
        }
    }

    private fun buildRequest(lines: List<String>): String? {
        val cmd = lines.firstOrNull()?.trim().orEmpty()
        if (cmd.isBlank()) return null
        val args = lines.drop(1).filter { it.isNotEmpty() }
        if (cmd == "ssh") {
            val quoted = args.joinToString(" ") { arg ->
                if (arg.any { it.isWhitespace() || it in ";&|`<>\"'" }) {
                    "\"" + arg.replace("\"", "") + "\""
                } else {
                    arg
                }
            }
            return "ssh $quoted".trim()
        }
        return (listOf(cmd) + args).joinToString(" ")
    }

    fun clearPkgResult() = _ui.update { it.copy(pkgResult = null) }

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

    fun installExtensionFromUri(uri: Uri) {
        if (_ui.value.extensionsBusyId != null) return
        _ui.update { it.copy(extensionsBusyId = FILE_BUSY_ID, extensionsError = null) }
        viewModelScope.launch {
            extensions.installFromUri(uri).fold(
                onSuccess = { info ->
                    _ui.update {
                        it.copy(
                            extensionsBusyId = null,
                            message = "Расширение «${info.name}» установлено из файла: ${info.commands.joinToString(", ")}"
                        )
                    }
                    session.sendText(". \"\$HOME/env.sh\" 2>/dev/null\n")
                    refreshExtensions()
                },
                onFailure = { e ->
                    _ui.update {
                        it.copy(
                            extensionsBusyId = null,
                            extensionsError = "Файл не установлен: ${e.message ?: "ошибка проверки"}"
                        )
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

    fun showKeyboard() = session.showKeyboard()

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
        TerminalSessionService.stop(appContext)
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
                    session = TerminalSessionController(c.appContext, { c.terminalExtensions.envPath() }),
                    pkgRequestFile = File(c.appContext.filesDir, "terminal/.pkg_request"),
                    settings = c.settingsDataStore,
                    appContext = c.appContext
                )
            }
        }

        private const val PKG_POLL_MS = 250L
        private const val FILE_BUSY_ID = "file"
    }
}
