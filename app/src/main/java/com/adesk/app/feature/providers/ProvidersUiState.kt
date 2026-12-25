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
