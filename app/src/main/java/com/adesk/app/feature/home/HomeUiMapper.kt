package com.adesk.app.feature.home

internal object HomeUiMapper {
    fun chatCountLabel(count: Int): String = "Активных чатов: $count"
    fun chatsSubtitle(): String = "Чаты · потяните влево — настройки"
}
