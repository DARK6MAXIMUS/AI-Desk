package com.adesk.app.shared.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StreamChoiceDto(
    val delta: StreamDeltaDto? = null,
    @SerialName("finish_reason") val finishReason: String? = null
)
