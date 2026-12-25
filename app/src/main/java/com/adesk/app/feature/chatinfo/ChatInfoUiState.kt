package com.adesk.app.feature.chatinfo

import androidx.compose.runtime.Immutable
import com.adesk.app.shared.domain.model.PromptEntity
import com.adesk.app.shared.domain.model.ProviderEntity

@Immutable
data class ChatInfoUiState(
    val isLoading: Boolean = true,
    val nameDraft: String = "",
    val nameError: String? = null,
    val providerId: Long? = null,
    val providerName: String = "",
    val model: String = "",
    val promptId: Long? = null,
    val promptTitle: String = "",
    val providers: List<ProviderEntity> = emptyList(),
    val prompts: List<PromptEntity> = emptyList(),
    val models: List<String> = emptyList(),
    val showProviderPicker: Boolean = false,
    val showModelPicker: Boolean = false,
    val showPromptPicker: Boolean = false,
    val modelDraft: String = "",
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
