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
