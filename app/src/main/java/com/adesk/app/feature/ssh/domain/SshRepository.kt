package com.adesk.app.feature.ssh.domain

import android.net.Uri
import com.adesk.app.shared.domain.model.SshExecOutcome
import com.adesk.app.shared.domain.model.SshHostKey
import com.adesk.app.shared.domain.model.SshRequest

interface SshRepository {
    fun hasIdentity(): Boolean
    suspend fun importIdentity(uri: Uri): Result<String>
    suspend fun execute(
        request: SshRequest,
        password: String? = null,
        passphrase: String? = null,
        trustHostKey: SshHostKey? = null
    ): SshExecOutcome
}
