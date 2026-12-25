package com.adesk.app.feature.ssh.data

import android.net.Uri
import com.adesk.app.feature.ssh.domain.SshRepository
import com.adesk.app.shared.data.ssh.SshManager
import com.adesk.app.shared.domain.model.SshExecOutcome
import com.adesk.app.shared.domain.model.SshHostKey
import com.adesk.app.shared.domain.model.SshRequest

class SshRepositoryImpl(private val manager: SshManager) : SshRepository {
    override fun hasIdentity(): Boolean = manager.hasIdentity()

    override suspend fun importIdentity(uri: Uri): Result<String> = manager.importIdentity(uri)

    override suspend fun execute(
        request: SshRequest,
        password: String?,
        passphrase: String?,
        trustHostKey: SshHostKey?
    ): SshExecOutcome = manager.execute(request, password, passphrase, trustHostKey)
}
