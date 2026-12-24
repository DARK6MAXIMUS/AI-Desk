package com.adesk.app.feature.home

import androidx.compose.runtime.Immutable
import com.adesk.app.shared.domain.model.ChatEntity

@Immutable
data class ChatCreation(
    val title: String,
    val providerId: Long?,
    val modelQuery: String,
    val error: String?
)

@Immutable
data class HomeUiState(
    val creation: ChatCreation? = null,
    val menuTarget: ChatEntity? = null,
    val renameTarget: ChatEntity? = null,
    val renameText: String = "",
    val deleteTarget: ChatEntity? = null,
    val message: String? = null
)

sealed interface HomeEvent {
    data class EditQuery(val value: String) : HomeEvent
    data object OpenCreation : HomeEvent
    data object CloseCreation : HomeEvent
    data class EditTitle(val value: String) : HomeEvent
    data class EditProvider(val id: Long) : HomeEvent
    data class EditModelQuery(val value: String) : HomeEvent
    data object Create : HomeEvent
    data class OpenMenu(val chat: ChatEntity) : HomeEvent
    data object CloseMenu : HomeEvent
    data class AskRename(val chat: ChatEntity) : HomeEvent
    data class EditRename(val value: String) : HomeEvent
    data object CloseRename : HomeEvent
    data object ConfirmRename : HomeEvent
    data class AskDelete(val chat: ChatEntity) : HomeEvent
    data object CancelDelete : HomeEvent
    data object ConfirmDelete : HomeEvent
    data object ClearMessage : HomeEvent
}
