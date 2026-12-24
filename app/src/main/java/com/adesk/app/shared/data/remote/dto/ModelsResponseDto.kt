package com.adesk.app.shared.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class ModelsResponseDto(val data: List<ModelDto> = emptyList())
