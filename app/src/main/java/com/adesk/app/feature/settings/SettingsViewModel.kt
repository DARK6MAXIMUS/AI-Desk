package com.adesk.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.adesk.app.core.datastore.AgentMode
import com.adesk.app.core.datastore.AppSettings
import com.adesk.app.core.datastore.AppTheme
import com.adesk.app.core.datastore.BubbleStyle
import com.adesk.app.di.AppGraph
import com.adesk.app.feature.settings.data.SettingsRepositoryImpl
import com.adesk.app.feature.settings.domain.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(private val repo: SettingsRepository) : ViewModel() {
    val settings: StateFlow<AppSettings> = repo.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val totalTokens: StateFlow<Long> = repo.totalTokens
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    val ui: StateFlow<SettingsUiState> = combine(
        settings,
        totalTokens,
        _message
    ) { current, tokens, message ->
        SettingsUiMapper.toUi(current, tokens, message)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

    fun setAutoArchive(v: Boolean) {
        viewModelScope.launch { repo.setAutoArchive(v) }
    }
    fun setAutoCleanup(v: Boolean) {
        viewModelScope.launch { repo.setAutoCleanup(v) }
    }
    fun setTemperature(v: Double) {
        viewModelScope.launch { repo.setTemperature(v) }
    }
    fun setMaxTokens(v: Int) {
        viewModelScope.launch { repo.setMaxTokens(v) }
    }
    fun setStreaming(v: Boolean) {
        viewModelScope.launch { repo.setStreaming(v) }
    }
    fun setTheme(theme: AppTheme) {
        viewModelScope.launch { repo.setTheme(theme) }
    }
    fun setChatTextScale(v: Float) {
        viewModelScope.launch { repo.setChatTextScale(v) }
    }
    fun setBubbleWidth(v: Float) {
        viewModelScope.launch { repo.setBubbleWidth(v) }
    }
    fun setBubbleRadius(v: Float) {
        viewModelScope.launch { repo.setBubbleRadiusDp(v) }
    }
    fun setBubbleStyle(v: BubbleStyle) {
        viewModelScope.launch { repo.setBubbleStyle(v) }
    }
    fun setChatTokenLimit(v: Int) {
        viewModelScope.launch { repo.setChatTokenLimit(v) }
    }
    fun setContextTokens(v: Int) {
        viewModelScope.launch { repo.setContextTokens(v) }
    }
    fun setTerminalFontSize(v: Float) {
        viewModelScope.launch { repo.setTerminalFontSize(v) }
    }
    fun setAgentMode(mode: AgentMode) {
        viewModelScope.launch { repo.setAgentMode(mode) }
    }

    fun resetSettings() {
        viewModelScope.launch {
            repo.resetSettings()
            _message.value = "Настройки сброшены к значениям по умолчанию"
        }
    }

    fun cleanupNow() {
        viewModelScope.launch {
            val n = repo.cleanupArchive()
            _message.update { SettingsUiMapper.cleanupMessage(n) }
        }
    }

    fun clearMessage() {
        _message.update { null }
    }

    companion object {
        fun factory(): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    SettingsViewModel(SettingsRepositoryImpl(AppGraph.container.settingsDataStore, AppGraph.container.chatRepository))
                }
            }
    }
}
