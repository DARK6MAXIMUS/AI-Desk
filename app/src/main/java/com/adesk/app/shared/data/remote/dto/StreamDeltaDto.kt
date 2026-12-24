package com.adesk.app.shared.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class StreamDeltaDto(
    val role: String? = null,
    val content: String? = null
)
