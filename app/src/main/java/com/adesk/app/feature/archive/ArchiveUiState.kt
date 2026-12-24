package com.adesk.app.feature.archive

import androidx.compose.runtime.Immutable
import com.adesk.app.shared.domain.model.ChatEntity

@Immutable
data class ArchiveUiState(
    val deleteTarget: ChatEntity? = null,
    val message: String? = null
)

sealed interface ArchiveEvent {
    data class Restore(val id: Long) : ArchiveEvent
    data class AskDelete(val chat: ChatEntity) : ArchiveEvent
    data object CancelDelete : ArchiveEvent
    data object ConfirmDelete : ArchiveEvent
    data object ClearMessage : ArchiveEvent
}
