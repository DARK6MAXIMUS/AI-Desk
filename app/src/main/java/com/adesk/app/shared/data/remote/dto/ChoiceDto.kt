package com.adesk.app.shared.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChoiceDto(
    val message: ChatMessageDto? = null,
    @SerialName("finish_reason") val finishReason: String? = null
)
