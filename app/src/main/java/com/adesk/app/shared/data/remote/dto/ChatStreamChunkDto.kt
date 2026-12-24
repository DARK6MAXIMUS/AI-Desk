package com.adesk.app.shared.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class ChatStreamChunkDto(
    val model: String? = null,
    val choices: List<StreamChoiceDto> = emptyList(),
    val usage: UsageDto? = null
)
