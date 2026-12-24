package com.adesk.app.feature.archive

internal object ArchiveUiMapper {
    fun restoredMessage(archivedTitle: String?): String = archivedTitle
        ?.let { "Чат восстановлен. «$it» ушёл в архив (лимит 20)" }
        ?: "Чат восстановлен"
}
