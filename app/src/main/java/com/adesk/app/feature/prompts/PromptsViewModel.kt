package com.adesk.app.feature.prompts

import androidx.compose.runtime.Immutable

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.adesk.app.di.AppGraph
import com.adesk.app.shared.domain.model.PromptEntity
import com.adesk.app.feature.prompts.data.PromptsRepositoryImpl
import com.adesk.app.feature.prompts.domain.PromptsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PromptsViewModel(private val repo: PromptsRepository) : ViewModel() {

    val prompts: StateFlow<List<PromptEntity>> = repo.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _ui = MutableStateFlow(PromptsUiState())
    val ui: StateFlow<PromptsUiState> = _ui

    fun openEditor(id: Long?) {
        viewModelScope.launch {
            val existing = id?.let { repo.getById(it) }
            _ui.update {
                it.copy(
                    editor = PromptEditor(
                        id = existing?.id,
                        title = existing?.title.orEmpty(),
                        body = existing?.body.orEmpty(),
                        error = null
                    )
                )
            }
        }
    }

    fun editTitle(v: String) = _ui.update { s -> s.copy(editor = s.editor?.copy(title = v, error = null)) }
    fun editBody(v: String) = _ui.update { s -> s.copy(editor = s.editor?.copy(body = v, error = null)) }
    fun closeEditor() = _ui.update { it.copy(editor = null) }

    fun saveEditor() {
        val editor = _ui.value.editor ?: return
        viewModelScope.launch {
            val result = if (editor.id == null) {
                repo.add(editor.title, editor.body)
            } else {
                repo.update(editor.id, editor.title, editor.body)
            }
            result.fold(
                onSuccess = { _ui.update { it.copy(editor = null, message = PromptsUiMapper.savedMessage()) } },
                onFailure = { e -> _ui.update { it.copy(editor = it.editor?.copy(error = e.message ?: "Ошибка")) } }
            )
        }
    }

    fun setActive(id: Long) {
        viewModelScope.launch {
            repo.setActive(id)
            _ui.update { it.copy(message = PromptsUiMapper.activeMessage()) }
        }
    }

    fun duplicate(id: Long) {
        viewModelScope.launch {
            repo.duplicate(id).fold(
                onSuccess = { _ui.update { it.copy(message = "Копия создана") } },
                onFailure = { e -> _ui.update { it.copy(message = e.message ?: "Ошибка") } }
            )
        }
    }

    fun moveUp(id: Long) {
        viewModelScope.launch { repo.moveUp(id) }
    }

    fun moveDown(id: Long) {
        viewModelScope.launch { repo.moveDown(id) }
    }

    fun askDelete(p: PromptEntity) = _ui.update { it.copy(deleteTarget = p) }
    fun cancelDelete() = _ui.update { it.copy(deleteTarget = null) }

    fun confirmDelete() {
        val target = _ui.value.deleteTarget ?: return
        viewModelScope.launch {
            repo.delete(target.id).fold(
                onSuccess = { _ui.update { it.copy(deleteTarget = null, message = "Инструкция удалена") } },
                onFailure = { e -> _ui.update { it.copy(deleteTarget = null, message = e.message ?: "Ошибка") } }
            )
        }
    }

    fun clearMessage() = _ui.update { it.copy(message = null) }

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer { PromptsViewModel(PromptsRepositoryImpl(AppGraph.container.promptRepository)) }
        }
    }
}