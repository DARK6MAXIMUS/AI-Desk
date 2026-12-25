package com.adesk.app.feature.terminal

import com.adesk.app.shared.domain.model.TerminalEntry

internal object TerminalUiMapper {
    fun sourceLabel(source: String): String = if (source == "agent") "ИИ" else "вы"

    fun approvalLabel(entry: TerminalEntry): String = when (entry.approval) {
        "auto" -> "ИИ · авто"
        "confirmed" -> "ИИ · подтверждено"
        "blocked" -> "ИИ · заблокировано"
        else -> sourceLabel(entry.source)
    }

    fun exitLabel(entry: TerminalEntry): String = when {
        entry.approval == "blocked" -> "запрещено политикой"
        entry.timedOut -> "остановлено по таймауту"
        entry.exitCode == 0 -> "готово"
        else -> "код ${entry.exitCode}"
    }

    fun duration(ms: Long): String = if (ms < 1000) "$ms мс" else "%.1f с".format(ms / 1000.0)
}
