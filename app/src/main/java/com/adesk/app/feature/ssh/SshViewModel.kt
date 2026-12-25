package com.adesk.app.feature.ssh

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.adesk.app.di.AppGraph
import com.adesk.app.feature.ssh.data.SshRepositoryImpl
import com.adesk.app.feature.ssh.domain.SshRepository
import com.adesk.app.shared.domain.model.SshExecOutcome
import com.adesk.app.shared.domain.model.SshHostKey
import com.adesk.app.shared.domain.model.SshRequest
import com.adesk.app.shared.domain.usecase.SshCommandParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SshViewModel(private val repo: SshRepository) : ViewModel() {
    private val _ui = MutableStateFlow(SshUiState(hasIdentity = repo.hasIdentity()))
    val ui: StateFlow<SshUiState> = _ui

    fun editHost(v: String) = _ui.update { it.copy(host = v, error = null) }
    fun editPort(v: String) = _ui.update { it.copy(port = v.filter(Char::isDigit).take(5), error = null) }
    fun editUser(v: String) = _ui.update { it.copy(user = v, error = null) }
    fun editCommand(v: String) = _ui.update { it.copy(command = v, error = null) }
    fun editPassword(v: String) = _ui.update { it.copy(password = v, error = null) }
    fun editPassphrase(v: String) = _ui.update { it.copy(passphrase = v, error = null) }
    fun togglePasswordVisible() = _ui.update { it.copy(passwordVisible = !it.passwordVisible) }
    fun setAuthMode(mode: SshAuthMode) = _ui.update { it.copy(authMode = mode, error = null) }

    fun importIdentity(uri: Uri) {
        viewModelScope.launch {
            repo.importIdentity(uri).fold(
                onSuccess = { name ->
                    _ui.update {
                        it.copy(
                            hasIdentity = true,
                            importedIdentity = name,
                            error = null,
                            output = "Ключ импортирован: $name"
                        )
                    }
                },
                onFailure = { e -> _ui.update { it.copy(error = e.message ?: "Не удалось импортировать ключ") } }
            )
        }
    }

    fun run() {
        if (_ui.value.isRunning) return
        executeWith(trustHostKey = null)
    }

    fun trustAndRetry() {
        val key = _ui.value.pendingHostKey ?: return
        _ui.update { it.copy(pendingHostKey = null) }
        executeWith(trustHostKey = key)
    }

    fun cancelHostKey() = _ui.update { it.copy(pendingHostKey = null) }

    private fun executeWith(trustHostKey: SshHostKey?) {
        val state = _ui.value
        val port = state.port.toIntOrNull() ?: 22
        val request: SshRequest = try {
            SshCommandParser.buildRequest(state.user.trim(), state.host.trim(), port, state.command.trim())
        } catch (e: IllegalArgumentException) {
            _ui.update { it.copy(error = e.message ?: "Проверьте поля SSH") }
            return
        }
        if (state.authMode == SshAuthMode.PASSWORD && state.password.isEmpty()) {
            _ui.update { it.copy(error = "Введите пароль SSH") }
            return
        }
        if (state.authMode == SshAuthMode.KEY && !repo.hasIdentity()) {
            _ui.update { it.copy(error = "Импортируйте приватный ключ SSH") }
            return
        }
        _ui.update { it.copy(isRunning = true, error = null) }
        viewModelScope.launch {
            val password = if (state.authMode == SshAuthMode.PASSWORD) state.password else null
            val passphrase = if (state.authMode == SshAuthMode.KEY) state.passphrase else null
            when (val outcome = repo.execute(request, password, passphrase, trustHostKey)) {
                is SshExecOutcome.Success -> _ui.update {
                    it.copy(
                        isRunning = false,
                        output = SshUiMapper.formatSuccess(outcome),
                        error = null,
                        password = if (it.authMode == SshAuthMode.PASSWORD) "" else it.password
                    )
                }
                is SshExecOutcome.HostKeyUnknown -> _ui.update {
                    it.copy(isRunning = false, pendingHostKey = outcome.key)
                }
                is SshExecOutcome.Error -> _ui.update {
                    it.copy(isRunning = false, error = outcome.message)
                }
            }
        }
    }

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SshViewModel(SshRepositoryImpl(AppGraph.container.sshManager))
            }
        }
    }
}
