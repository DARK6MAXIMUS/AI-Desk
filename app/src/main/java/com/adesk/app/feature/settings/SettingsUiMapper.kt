package com.adesk.app.feature.settings

import com.adesk.app.core.datastore.AppSettings

internal object SettingsUiMapper {
    fun toUi(settings: AppSettings, totalTokens: Long, message: String?): SettingsUiState =
        SettingsUiState(settings = settings, totalTokens = totalTokens, message = message)

    fun cleanupMessage(count: Int): String = "Удалено просроченных чатов: $count"

    fun settingsSubtitle(): String = "Потяните вправо — к чату"
}
