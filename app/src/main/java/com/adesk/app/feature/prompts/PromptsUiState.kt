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
