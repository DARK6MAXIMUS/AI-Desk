package com.adesk.app.shared.domain.model

data class ChatMessage(val role: String, val content: String)

data class TokenUsage(
    val promptTokens: Int = 0,
    val completionTokens: Int = 0,
    val totalTokens: Int = 0
)

data class ChatCompletion(
    val model: String?,
    val content: String,
    val usage: TokenUsage?
)
