package com.adesk.app.feature.archive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.adesk.app.di.AppGraph
import com.adesk.app.feature.archive.data.ArchiveRepositoryImpl
import com.adesk.app.feature.archive.domain.ArchiveRepository
import com.adesk.app.shared.domain.model.ChatEntity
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
class ArchiveViewModel(private val repo: ArchiveRepository) : ViewModel() {
    private val query = MutableStateFlow("")
    val searchQuery: StateFlow<String> = query

    val chats: StateFlow<List<ChatEntity>> = query
        .debounce(250)
        .flatMapLatest { q -> if (q.isBlank()) repo.observeArchived() else repo.searchArchived(q) }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _ui = MutableStateFlow(ArchiveUiState())
    val ui: StateFlow<ArchiveUiState> = _ui

    fun editQuery(v: String) {
        query.value = v
    }

    fun restore(id: Long) {
        viewModelScope.launch {
            repo.restore(id).fold(
                onSuccess = { rotated ->
                    _ui.update {
                        it.copy(message = ArchiveUiMapper.restoredMessage(rotated))
                    }
                },
                onFailure = { e -> _ui.update { it.copy(message = e.message ?: "Ошибка") } }
            )
        }
    }

    fun askDelete(chat: ChatEntity) = _ui.update { it.copy(deleteTarget = chat) }
    fun cancelDelete() = _ui.update { it.copy(deleteTarget = null) }

    fun confirmDelete() {
        val target = _ui.value.deleteTarget ?: return
        viewModelScope.launch {
            repo.delete(target.id)
            _ui.update { it.copy(deleteTarget = null, message = "Чат удалён из архива") }
        }
    }

    fun clearMessage() = _ui.update { it.copy(message = null) }

    companion object {
        fun factory(): ViewModelProvider.Factory =
            viewModelFactory { initializer { ArchiveViewModel(ArchiveRepositoryImpl(AppGraph.container.chatRepository)) } }
    }
}
