package com.adesk.app.feature.ssh

import androidx.compose.runtime.Immutable
import com.adesk.app.shared.domain.model.SshHostKey

enum class SshAuthMode { PASSWORD, KEY }

@Immutable
data class SshUiState(
    val host: String = "",
    val port: String = "22",
    val user: String = "",
    val command: String = "",
    val authMode: SshAuthMode = SshAuthMode.PASSWORD,
    val password: String = "",
    val passphrase: String = "",
    val passwordVisible: Boolean = false,
    val hasIdentity: Boolean = false,
    val importedIdentity: String? = null,
    val isRunning: Boolean = false,
    val output: String = "",
    val error: String? = null,
    val pendingHostKey: SshHostKey? = null
)
