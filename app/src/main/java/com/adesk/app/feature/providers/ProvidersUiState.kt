package com.adesk.app.feature.providers

import androidx.compose.runtime.Immutable

@Immutable
data class ProviderUi(
    val id: Long,
    val name: String,
    val baseUrl: String,
    val models: List<String>,
    val hasKey: Boolean
)

@Immutable
data class ProviderEditor(
    val id: Long?,
    val name: String,
    val baseUrl: String,
    val key: String,
    val keyVisible: Boolean = false,
    val error: String?
)

@Immutable
data class ProvidersUiState(
    val editor: ProviderEditor? = null,
    val testingId: Long? = null,
    val testingAll: Boolean = false,
    val deleteTarget: ProviderUi? = null,
    val message: String? = null
)

sealed interface ProvidersEvent {
    data class OpenEditor(val id: Long?) : ProvidersEvent
    data class EditName(val value: String) : ProvidersEvent
    data class EditUrl(val value: String) : ProvidersEvent
    data class EditKey(val value: String) : ProvidersEvent
    data object ToggleKeyVisible : ProvidersEvent
    data object CloseEditor : ProvidersEvent
    data object Save : ProvidersEvent
    data class AskDelete(val provider: ProviderUi) : ProvidersEvent
    data object CancelDelete : ProvidersEvent
    data object ConfirmDelete : ProvidersEvent
    data class Test(val id: Long) : ProvidersEvent
    data object TestAll : ProvidersEvent
    data object ClearMessage : ProvidersEvent
}
