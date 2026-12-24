package com.adesk.app.feature.themes

import com.adesk.app.core.datastore.AppSettings

internal object ThemesUiMapper {
    fun toUi(settings: AppSettings): ThemesUiState = ThemesUiState(theme = settings.theme)
}
