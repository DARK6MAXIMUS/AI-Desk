package com.adesk.app.feature.home

import androidx.compose.runtime.Immutable

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.adesk.app.shared.domain.model.ChatEntity
import com.adesk.app.shared.domain.model.ProviderEntity
import com.adesk.app.di.AppGraph
import com.adesk.app.core.datastore.SettingsDataStore
import com.adesk.app.feature.home.data.HomeRepositoryImpl
import com.adesk.app.feature.home.domain.HomeRepository
import com.adesk.app.shared.domain.usecase.ExportFile
import com.adesk.app.shared.domain.usecase.ExportFormat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class HomeViewModel(private val repo: HomeRepository) : ViewModel() {

    val updateState = repo.updateState

    val tokenLimit: StateFlow<Long> = repo.observeTokenLimit()
        .catch { emit(400_000L) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 400_000L)

    private val query = MutableStateFlow("")
    val searchQuery: StateFlow<String> = query

    val chats: StateFlow<List<ChatEntity>> = query
        .debounce(250)
        .flatMapLatest { q -> if (q.isBlank()) repo.observeActiveChats() else repo.searchActiveChats(q) }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val providers: StateFlow<List<ProviderEntity>> = repo.observeProviders()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _ui = MutableStateFlow(HomeUiState())
    val ui: StateFlow<HomeUiState> = _ui

    fun editQuery(v: String) { query.value = v }

    fun openCreation() {
        _ui.update { it.copy(creation = ChatCreation("", providers.value.firstOrNull()?.id, "", null)) }
    }

    fun closeCreation() = _ui.update { it.copy(creation = null) }
    fun editTitle(v: String) = _ui.update { s -> s.copy(creation = s.creation?.copy(title = v, error = null)) }
    fun editProvider(id: Long) = _ui.update { s -> s.copy(creation = s.creation?.copy(providerId = id, modelQuery = "", error = null)) }
    fun editModelQuery(v: String) = _ui.update { s -> s.copy(creation = s.creation?.copy(modelQuery = v, error = null)) }

    fun modelsFor(providerId: Long?): List<String> {
        val provider = providers.value.find { it.id == providerId } ?: return emptyList()
        return repo.modelsOf(provider)
    }

    fun create(onCreated: (Long) -> Unit) {
        val c = _ui.value.creation ?: return
        if (c.providerId == null) {
            _ui.update { it.copy(creation = it.creation?.copy(error = "Выберите сервис ИИ")) }
            return
        }
        if (c.modelQuery.isBlank()) {
            _ui.update { it.copy(creation = it.creation?.copy(error = "Выберите модель ИИ из списка или введите название вручную")) }
            return
        }
        viewModelScope.launch {
            repo.create(c.title, c.providerId, c.modelQuery.trim()).fold(
                onSuccess = { result ->
                    _ui.update {
                        it.copy(
                            creation = null,
                            message = result.archivedChatTitle?.let { t -> "Чат «$t» перенесён в архив (лимит 20)" }
                        )
                    }
                    onCreated(result.chatId)
                },
                onFailure = { e ->
                    _ui.update { it.copy(creation = it.creation?.copy(error = e.message ?: "Ошибка")) }
                }
            )
        }
    }

    fun openMenu(chat: ChatEntity) = _ui.update { it.copy(menuTarget = chat) }
    fun closeMenu() = _ui.update { it.copy(menuTarget = null) }

    fun askRename(chat: ChatEntity) = _ui.update { it.copy(menuTarget = null, renameTarget = chat, renameText = chat.title) }
    fun editRenameText(v: String) = _ui.update { it.copy(renameText = v) }
    fun closeRename() = _ui.update { it.copy(renameTarget = null) }

    fun confirmRename() {
        val target = _ui.value.renameTarget ?: return
        val text = _ui.value.renameText.trim()
        if (text.isBlank()) return
        viewModelScope.launch {
            repo.rename(target.id, text)
            _ui.update { it.copy(renameTarget = null, message = "Переименовано") }
        }
    }

    fun askDelete(chat: ChatEntity) = _ui.update { it.copy(menuTarget = null, deleteTarget = chat) }
    fun cancelDelete() = _ui.update { it.copy(deleteTarget = null) }

    fun confirmDelete() {
        val target = _ui.value.deleteTarget ?: return
        viewModelScope.launch {
            repo.delete(target.id)
            _ui.update { it.copy(deleteTarget = null, message = "Чат удалён") }
        }
    }

    fun duplicate(chat: ChatEntity) {
        viewModelScope.launch {
            repo.duplicate(chat.id).fold(
                onSuccess = { _ui.update { it.copy(menuTarget = null, message = "Копия создана") } },
                onFailure = { e -> _ui.update { it.copy(menuTarget = null, message = e.message ?: "Ошибка") } }
            )
        }
    }

    fun archive(chat: ChatEntity) {
        viewModelScope.launch {
            repo.archive(chat.id)
            _ui.update { it.copy(menuTarget = null, message = "Чат перенесён в архив") }
        }
    }

    fun export(chatId: Long, format: ExportFormat, onReady: (ExportFile) -> Unit) {
        viewModelScope.launch {
            repo.export(chatId, format).fold(
                onSuccess = onReady,
                onFailure = { e ->
                    _ui.update { it.copy(menuTarget = null, message = e.message ?: "Ошибка экспорта") }
                }
            )
        }
    }

    fun notifyExported() = _ui.update { it.copy(menuTarget = null, message = HomeUiMapper.exportedMessage()) }
    fun notifyExportFailed() = _ui.update { it.copy(message = HomeUiMapper.exportFailedMessage()) }

    fun clearMessage() = _ui.update { it.copy(message = null) }

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val c = AppGraph.container
                HomeViewModel(
                    HomeRepositoryImpl(
                        c.chatRepository, c.providerRepository, c.exportChatUseCase,
                        c.updateRepository, c.settingsDataStore
                    )
                )
            }
        }
    }
}