package com.adesk.app.shared.data.remote.dto

import com.adesk.app.shared.domain.model.ChatCompletion
import com.adesk.app.shared.domain.model.ChatMessage
import com.adesk.app.shared.domain.model.TokenUsage

fun ChatMessageDto.toDomain(): ChatMessage = ChatMessage(role = role, content = content)

fun ChatMessage.toDto(): ChatMessageDto = ChatMessageDto(role = role, content = content)

fun UsageDto.toDomain(): TokenUsage = TokenUsage(
    promptTokens = promptTokens,
    completionTokens = completionTokens,
    totalTokens = totalTokens
)

fun ChatResponseDto.toDomain(): ChatCompletion = ChatCompletion(
    model = model,
    content = choices.firstOrNull()?.message?.content.orEmpty(),
    usage = usage?.toDomain()
)
