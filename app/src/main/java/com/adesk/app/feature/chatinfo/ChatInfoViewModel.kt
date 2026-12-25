package com.adesk.app.feature.chatinfo

import androidx.compose.runtime.Immutable

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.adesk.app.di.AppGraph
import com.adesk.app.feature.chatinfo.data.ChatInfoRepositoryImpl
import com.adesk.app.feature.chatinfo.domain.ChatInfoRepository
import com.adesk.app.shared.domain.usecase.ExportChatUseCase
import com.adesk.app.shared.domain.usecase.ExportFile
import com.adesk.app.shared.domain.usecase.ExportFormat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ChatInfoViewModel(private val chatId: Long, private val repo: ChatInfoRepository) : ViewModel() {

    private val _ui = MutableStateFlow(ChatInfoUiState())
    val ui: StateFlow<ChatInfoUiState> = _ui

    init {
        viewModelScope.launch {
            val c = repo.getChat(chatId)
            if (c == null) {
                _ui.update { it.copy(isLoading = false) }
                return@launch
            }
            val provider = c.providerId?.let { repo.provider(it) }
            val prompt = repo.promptForChat(c.promptId)
            val counts = repo.messageCounts(chatId)
            _ui.update {
                it.copy(
                    isLoading = false,
                    nameDraft = c.title,
                    providerName = provider?.name ?: "Сервис ИИ недоступен",
                    model = c.model,
                    promptTitle = prompt?.title ?: "—",
                    tokensTotal = c.tokensTotal,
                    userCount = counts.first,
                    assistantCount = counts.second,
                    createdAt = c.createdAt
                )
            }
        }
        viewModelScope.launch {
            repo.observeChat(chatId).collect { c ->
                if (c != null) _ui.update { it.copy(tokensTotal = c.tokensTotal) }
            }
        }
        viewModelScope.launch {
            repo.observeTokenLimit().collect { limit ->
                _ui.update { it.copy(tokenLimit = limit) }
            }
        }
    }

    fun editName(v: String) {
        if (v.length > MAX_NAME) return
        _ui.update { it.copy(nameDraft = v, nameError = null) }
    }

    fun saveName() {
        val t = _ui.value.nameDraft.trim()
        if (t.isBlank()) {
            _ui.update { it.copy(nameError = "Название не может быть пустым") }
            return
        }
        viewModelScope.launch {
            repo.rename(chatId, t)
            _ui.update { it.copy(message = "Название сохранено") }
        }
    }

    fun duplicate(onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            repo.duplicate(chatId).fold(
                onSuccess = { onCreated(it) },
                onFailure = { e -> _ui.update { it.copy(message = e.message ?: "Ошибка") } }
            )
        }
    }

    fun export(format: ExportFormat, onReady: (ExportFile) -> Unit) {
        viewModelScope.launch {
            repo.export(chatId, format).fold(
                onSuccess = onReady,
                onFailure = { e -> _ui.update { it.copy(message = e.message ?: "Ошибка экспорта") } }
            )
        }
    }

    fun notifyExported() = _ui.update { it.copy(message = "Чат сохранён") }
    fun notifyExportFailed() = _ui.update { it.copy(message = "Не удалось записать файл") }

    fun archive() {
        viewModelScope.launch {
            repo.archive(chatId)
            _ui.update { it.copy(finished = true) }
        }
    }

    fun askDelete() = _ui.update { it.copy(confirmDelete = true) }
    fun cancelDelete() = _ui.update { it.copy(confirmDelete = false) }

    fun confirmDelete() {
        viewModelScope.launch {
            repo.delete(chatId)
            _ui.update { it.copy(confirmDelete = false, finished = true) }
        }
    }

    fun clearMessage() = _ui.update { it.copy(message = null) }

    companion object {
        const val MAX_NAME = 60

        fun factory(chatId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val c = AppGraph.container
                ChatInfoViewModel(
                    chatId,
                    ChatInfoRepositoryImpl(
                        c.chatRepository, c.providerRepository, c.promptRepository,
                        c.exportChatUseCase, c.settingsDataStore
                    )
                )
            }
        }
    }
}