package com.adesk.app.shared.domain.usecase

/**
 * Источник восстановления зависших состояний (реализует ChatRepository).
 */
interface StaleStateSource {
    suspend fun recoverStaleMessages(): Int
    suspend fun recoverStaleAttachments(): Int
}

data class RecoveryReport(val messages: Int, val attachments: Int)

/**
 * После смерти процесса всё «sending» и «reading» становится ошибкой с понятным текстом.
 * Запускается один раз при старте приложения.
 */
class RecoverStaleStateUseCase(private val source: StaleStateSource) {
    suspend operator fun invoke(): RecoveryReport =
        RecoveryReport(
            messages = source.recoverStaleMessages(),
            attachments = source.recoverStaleAttachments()
        )
}
