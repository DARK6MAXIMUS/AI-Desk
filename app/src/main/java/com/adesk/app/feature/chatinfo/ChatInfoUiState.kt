package com.adesk.app.feature.chatinfo

import androidx.compose.runtime.Immutable

@Immutable
data class ChatInfoUiState(
    val isLoading: Boolean = true,
    val nameDraft: String = "",
    val nameError: String? = null,
    val providerName: String = "",
    val model: String = "",
    val promptTitle: String = "",
    val tokensTotal: Long = 0,
    val tokenLimit: Long = 400_000,
    val tokenLimitOverride: Int? = null,
    val limitDraft: String = "",
    val limitError: String? = null,
    val userCount: Int = 0,
    val assistantCount: Int = 0,
    val createdAt: Long = 0,
    val isNote: Boolean = false,
    val message: String? = null,
    val confirmDelete: Boolean = false,
    val finished: Boolean = false
)

sealed interface ChatInfoEvent {
    data class EditName(val value: String) : ChatInfoEvent
    data object SaveName : ChatInfoEvent
    data class EditLimit(val value: String) : ChatInfoEvent
    data object SaveLimit : ChatInfoEvent
    data object ResetLimit : ChatInfoEvent
    data class Duplicate(val onCreated: (Long) -> Unit) : ChatInfoEvent
    data object Archive : ChatInfoEvent
    data object AskDelete : ChatInfoEvent
    data object CancelDelete : ChatInfoEvent
    data object ConfirmDelete : ChatInfoEvent
    data object ClearMessage : ChatInfoEvent
}
