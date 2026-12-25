package com.adesk.app.shared.data.remote.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Serializable
data class ChatMessageDto(
    val role: String,
    val content: JsonElement
) {
    constructor(role: String, content: String) : this(role, JsonPrimitive(content))

    val text: String
        get() = (content as? JsonPrimitive)?.contentOrNull.orEmpty()
}
