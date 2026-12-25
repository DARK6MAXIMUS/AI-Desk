package com.adesk.app.shared.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class TerminalExtensionInfo(
    val id: String,
    val name: String,
    val version: String = "1.0",
    val description: String = "",
    val script: String = "",
    val commands: List<String> = emptyList(),
    val installed: Boolean = false
)

@Serializable
data class TerminalExtensionIndex(
    val version: Int = 1,
    val packages: List<TerminalExtensionInfo> = emptyList()
)
