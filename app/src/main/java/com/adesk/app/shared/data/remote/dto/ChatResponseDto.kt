package com.adesk.app.shared.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class ChatResponseDto(
    val model: String? = null,
    val choices: List<ChoiceDto> = emptyList(),
    val usage: UsageDto? = null
)
