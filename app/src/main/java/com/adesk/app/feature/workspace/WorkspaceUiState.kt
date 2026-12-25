package com.adesk.app.feature.workspace

import androidx.compose.runtime.Immutable

@Immutable
data class WorkspaceUiState(
    val isRestoring: Boolean = true,
    val selectedChatId: Long? = null
) {
    companion object {
        const val PAGE_CHATS = 0
        const val PAGE_CHAT = 1
        const val PAGE_SETTINGS = 2
        const val PAGE_COUNT = 3
    }
}

sealed interface WorkspaceEvent {
    data class SelectChat(val id: Long) : WorkspaceEvent
}
