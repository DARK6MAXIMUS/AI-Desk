package com.adesk.app.feature.archive

import androidx.compose.runtime.Immutable
import com.adesk.app.shared.domain.model.ChatEntity

@Immutable
data class ArchiveUiState(
    val deleteTarget: ChatEntity? = null,
    val message: String? = null
)
