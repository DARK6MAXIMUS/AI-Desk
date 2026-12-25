package com.adesk.app.feature.chatinfo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.adesk.app.core.datastore.AppSettings
import com.adesk.app.di.AppGraph
import com.adesk.app.feature.chatinfo.data.ChatInfoRepositoryImpl
import com.adesk.app.feature.chatinfo.domain.ChatInfoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ChatInfoViewModel(private val chatId: Long, private val repo: ChatInfoRepository) : ViewModel() {
    private val _ui = MutableStateFlow(ChatInfoUiState())
    val ui: StateFlow<ChatInfoUiState> = _ui
    private var globalLimit: Int = AppSettings.DEFAULT_CHAT_TOKEN_LIMIT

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
            val providerList = repo.providers()
            val promptList = repo.prompts()
            val models = provider?.let { repo.modelsOf(it) } ?: emptyList()
            _ui.update {
                it.copy(
                    isLoading = false,
                    nameDraft = c.title,
                    providerId = c.providerId,
                    providerName = provider?.name ?: "Сервис ИИ недоступен",
                    model = c.model,
                    modelDraft = c.model,
                    promptId = c.promptId,
                    promptTitle = prompt?.title ?: "Активная по умолчанию",
                    providers = providerList,
                    prompts = promptList,
                    models = models,
                    tokensTotal = c.tokensTotal,
                    tokenLimitOverride = c.tokenLimit,
                    tokenLimit = effectiveLimit(c.tokenLimit),
                    limitDraft = c.tokenLimit?.toString().orEmpty(),
                    userCount = counts.first,
                    assistantCount = counts.second,
                    createdAt = c.createdAt,
                    isNote = c.isNote
                )
            }
        }
        viewModelScope.launch {
            repo.observeChat(chatId).collect { c ->
                if (c != null) {
                    _ui.update {
                        it.copy(
                            tokensTotal = c.tokensTotal,
                            tokenLimitOverride = c.tokenLimit,
                            tokenLimit = effectiveLimit(c.tokenLimit),
                            isNote = c.isNote
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            repo.observeTokenLimit().collect { limit ->
                globalLimit = limit.toInt()
                _ui.update { state ->
                    state.copy(tokenLimit = effectiveLimit(state.tokenLimitOverride))
                }
            }
        }
    }

    private fun effectiveLimit(override: Int?): Long =
        (override ?: globalLimit).toLong()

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

    fun editLimit(v: String) {
        _ui.update { it.copy(limitDraft = v.filter(Char::isDigit).take(7), limitError = null) }
    }

    fun saveLimit() {
        val draft = _ui.value.limitDraft.trim()
        if (draft.isEmpty()) {
            resetLimit()
            return
        }
        val value = draft.toIntOrNull()
        if (value == null || value !in AppSettings.MIN_CHAT_TOKEN_LIMIT..AppSettings.MAX_CHAT_TOKEN_LIMIT) {
            _ui.update {
                it.copy(
                    limitError = "Лимит от ${AppSettings.MIN_CHAT_TOKEN_LIMIT} до ${AppSettings.MAX_CHAT_TOKEN_LIMIT} токенов"
                )
            }
            return
        }
        viewModelScope.launch {
            repo.setTokenLimit(chatId, value)
            _ui.update {
                it.copy(
                    tokenLimitOverride = value,
                    tokenLimit = value.toLong(),
                    limitDraft = value.toString(),
                    limitError = null,
                    message = "Лимит чата: $value токенов"
                )
            }
        }
    }

    fun resetLimit() {
        viewModelScope.launch {
            repo.setTokenLimit(chatId, null)
            _ui.update {
                it.copy(
                    tokenLimitOverride = null,
                    tokenLimit = globalLimit.toLong(),
                    limitDraft = "",
                    limitError = null,
                    message = "Лимит чата сброшен к общему"
                )
            }
        }
    }

    fun openProviderPicker() = _ui.update { it.copy(showProviderPicker = true) }
    fun closeProviderPicker() = _ui.update { it.copy(showProviderPicker = false) }

    fun selectProvider(providerId: Long) {
        val provider = _ui.value.providers.firstOrNull { it.id == providerId } ?: return
        viewModelScope.launch {
            val models = repo.modelsOf(provider)
            val current = _ui.value
            val model = if (current.model in models) current.model else models.firstOrNull().orEmpty()
            repo.updateConfig(chatId, providerId, model, current.promptId)
            _ui.update {
                it.copy(
                    showProviderPicker = false,
                    providerId = providerId,
                    providerName = provider.name,
                    models = models,
                    model = model,
                    modelDraft = model,
                    message = "Сервис ИИ: ${provider.name}"
                )
            }
        }
    }

    fun openModelPicker() = _ui.update { it.copy(showModelPicker = true, modelDraft = it.model) }
    fun closeModelPicker() = _ui.update { it.copy(showModelPicker = false) }
    fun editModelDraft(v: String) = _ui.update { it.copy(modelDraft = v) }

    fun selectModel(model: String) {
        val trimmed = model.trim()
        if (trimmed.isEmpty()) {
            _ui.update { it.copy(message = "Укажите название модели") }
            return
        }
        viewModelScope.launch {
            val state = _ui.value
            repo.updateConfig(chatId, state.providerId, trimmed, state.promptId)
            _ui.update {
                it.copy(
                    showModelPicker = false,
                    model = trimmed,
                    modelDraft = trimmed,
                    message = "Модель изменена: $trimmed"
                )
            }
        }
    }

    fun openPromptPicker() = _ui.update { it.copy(showPromptPicker = true) }
    fun closePromptPicker() = _ui.update { it.copy(showPromptPicker = false) }

    fun selectPrompt(promptId: Long?) {
        viewModelScope.launch {
            val state = _ui.value
            repo.updateConfig(chatId, state.providerId, state.model, promptId)
            val title = promptId?.let { id -> state.prompts.firstOrNull { it.id == id }?.title }
                ?: "Активная по умолчанию"
            _ui.update {
                it.copy(
                    showPromptPicker = false,
                    promptId = promptId,
                    promptTitle = title,
                    message = "Инструкция: $title"
                )
            }
        }
    }

    fun toggleNote() {
        val next = !_ui.value.isNote
        viewModelScope.launch {
            repo.setNote(chatId, next)
            _ui.update {
                it.copy(
                    isNote = next,
                    message = if (next) "Чат помечен как заметка" else "Отметка «Заметка» снята"
                )
            }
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
                        c.settingsDataStore
                    )
                )
            }
        }
    }
}
