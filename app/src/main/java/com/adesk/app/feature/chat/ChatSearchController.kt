package com.adesk.app.feature.chat

import com.adesk.app.feature.chat.domain.ChatRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal class ChatSearchController(
    private val chatId: Long,
    private val repo: ChatRepository,
    private val scope: CoroutineScope,
    private val updateUi: ((ChatUiState) -> ChatUiState) -> Unit
) {
    private var searchJob: Job? = null

    fun openSearch() = updateUi {
        it.copy(showTopMenu = false, searchActive = true, searchQuery = "", searchMatches = emptyList(), searchIndex = 0)
    }

    fun closeSearch() {
        searchJob?.cancel()
        updateUi { it.copy(searchActive = false, searchQuery = "", searchMatches = emptyList(), searchIndex = 0) }
    }

    fun onSearchQuery(value: String) {
        updateUi { it.copy(searchQuery = value, searchMatches = emptyList(), searchIndex = 0) }
        searchJob?.cancel()
        searchJob = scope.launch {
            delay(250)
            val matches = repo.searchInChat(chatId, value)
            updateUi { it.copy(searchMatches = matches, searchIndex = 0) }
        }
    }

    fun nextMatch() = updateUi { state ->
        if (state.searchMatches.isEmpty()) {
            state
        } else {
            state.copy(searchIndex = (state.searchIndex + 1) % state.searchMatches.size)
        }
    }

    fun prevMatch() = updateUi { state ->
        if (state.searchMatches.isEmpty()) {
            state
        } else {
            state.copy(searchIndex = (state.searchIndex - 1 + state.searchMatches.size) % state.searchMatches.size)
        }
    }
}
