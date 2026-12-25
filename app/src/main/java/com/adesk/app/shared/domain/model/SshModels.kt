package com.adesk.app.shared.domain.model

data class SshRequest(
    val user: String,
    val host: String,
    val port: Int = 22,
    val command: String,
    val identityName: String? = null
)

data class SshHostKey(
    val host: String,
    val port: Int,
    val keyType: String,
    val keyBase64: String,
    val fingerprint: String
)

sealed interface SshExecOutcome {
    data class Success(
        val exitCode: Int,
        val stdout: String,
        val stderr: String,
        val fingerprint: String
    ) : SshExecOutcome

    data class HostKeyUnknown(val key: SshHostKey) : SshExecOutcome

    data class Error(val message: String) : SshExecOutcome
}
