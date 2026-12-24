package com.adesk.app.shared.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChatRequestDto(
    val model: String,
    val messages: List<ChatMessageDto>,
    val temperature: Double = 0.3,
    @SerialName("max_tokens") val maxTokens: Int? = null,
    val stream: Boolean = false
)
