package com.adesk.app.feature.chatinfo

import com.adesk.app.shared.domain.model.ChatEntity
import com.adesk.app.shared.domain.model.PromptEntity
import com.adesk.app.shared.domain.model.ProviderEntity

internal object ChatInfoUiMapper {
    fun providerName(provider: ProviderEntity?): String = provider?.name ?: "Сервис ИИ недоступен"
    fun promptTitle(prompt: PromptEntity?): String = prompt?.title ?: "—"
    fun stateFrom(
        chat: ChatEntity,
        provider: ProviderEntity?,
        prompt: PromptEntity?,
        counts: Pair<Int, Int>
    ) = ChatInfoUiState(
        isLoading = false,
        nameDraft = chat.title,
        providerName = providerName(provider),
        model = chat.model,
        promptTitle = promptTitle(prompt),
        tokensTotal = chat.tokensTotal,
        userCount = counts.first,
        assistantCount = counts.second,
        createdAt = chat.createdAt,
        isNote = chat.isNote
    )
}
