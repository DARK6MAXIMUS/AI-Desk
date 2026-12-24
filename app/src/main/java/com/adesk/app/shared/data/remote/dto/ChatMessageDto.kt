package com.adesk.app.shared.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class ChatMessageDto(val role: String, val content: String)
