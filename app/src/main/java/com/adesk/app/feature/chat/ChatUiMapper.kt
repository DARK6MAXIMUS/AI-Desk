package com.adesk.app.feature.chat

internal object ChatUiMapper {
    fun modelCaption(providerAvailable: Boolean, model: String?): String = if (!providerAvailable) {
        "Сервис ИИ недоступен. Нажмите, чтобы выбрать модель"
    } else {
        "Модель ИИ: ${model ?: "не выбрана"}. Нажмите, чтобы сменить."
    }

    fun sendErrorMessage(error: Throwable?): String = error?.message ?: "Не удалось получить ответ"
}
