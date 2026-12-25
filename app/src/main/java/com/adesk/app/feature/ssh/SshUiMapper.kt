package com.adesk.app.feature.ssh

import com.adesk.app.shared.domain.model.SshExecOutcome

internal object SshUiMapper {
    fun formatSuccess(outcome: SshExecOutcome.Success): String = buildString {
        if (outcome.stdout.isNotBlank()) append(outcome.stdout).append('\n')
        if (outcome.stderr.isNotBlank()) append("Ошибки:\n").append(outcome.stderr).append('\n')
        append("[код возврата: ").append(outcome.exitCode).append("]\n")
        if (outcome.fingerprint.isNotBlank()) append("[ключ хоста: ").append(outcome.fingerprint).append(']')
    }.trimEnd()
}
