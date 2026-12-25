package com.adesk.app.feature.workspace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.adesk.app.di.AppGraph
import com.adesk.app.feature.workspace.data.WorkspaceRepositoryImpl
import com.adesk.app.feature.workspace.domain.WorkspaceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WorkspaceViewModel(
    private val initialChatId: Long?,
    private val repo: WorkspaceRepository
) : ViewModel() {

    private val _ui = MutableStateFlow(WorkspaceUiState())
    val ui: StateFlow<WorkspaceUiState> = _ui

    init {
        viewModelScope.launch {
            val initial = initialChatId ?: repo.latestActiveChatId()
            _ui.update { it.copy(selectedChatId = initial, isRestoring = false) }
        }
        viewModelScope.launch {
            repo.observeActiveChatIds().collect { ids ->
                val state = _ui.value
                if (state.isRestoring) return@collect
                val current = state.selectedChatId ?: return@collect
                if (current !in ids) {
                    val next = repo.latestActiveChatId()
                    _ui.update { it.copy(selectedChatId = next) }
                }
            }
        }
    }

    fun selectChat(id: Long) = _ui.update { it.copy(selectedChatId = id) }

    companion object {
        fun factory(initialChatId: Long?): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val c = AppGraph.container
                WorkspaceViewModel(initialChatId, WorkspaceRepositoryImpl(c.chatRepository))
            }
        }
    }
}
