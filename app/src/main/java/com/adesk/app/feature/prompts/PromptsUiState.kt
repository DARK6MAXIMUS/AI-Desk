package com.adesk.app.feature.prompts

import androidx.compose.runtime.Immutable
import com.adesk.app.shared.domain.model.PromptEntity

@Immutable
data class PromptEditor(
    val id: Long?,
    val title: String,
    val body: String,
    val error: String?
)

@Immutable
data class PromptsUiState(
    val editor: PromptEditor? = null,
    val deleteTarget: PromptEntity? = null,
    val message: String? = null
)

sealed interface PromptsEvent {
    data class OpenEditor(val id: Long?) : PromptsEvent
    data class EditTitle(val value: String) : PromptsEvent
    data class EditBody(val value: String) : PromptsEvent
    data object CloseEditor : PromptsEvent
    data object Save : PromptsEvent
    data class SetActive(val id: Long) : PromptsEvent
    data class Duplicate(val id: Long) : PromptsEvent
    data class MoveUp(val id: Long) : PromptsEvent
    data class MoveDown(val id: Long) : PromptsEvent
    data class AskDelete(val prompt: PromptEntity) : PromptsEvent
    data object CancelDelete : PromptsEvent
    data object ConfirmDelete : PromptsEvent
    data object ClearMessage : PromptsEvent
}
