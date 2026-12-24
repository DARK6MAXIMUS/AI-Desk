package com.adesk.app.feature.themes.domain

import com.adesk.app.core.datastore.AppSettings
import com.adesk.app.core.datastore.AppTheme
import kotlinx.coroutines.flow.Flow

interface ThemesRepository {
    val settings: Flow<AppSettings>
    suspend fun setTheme(theme: AppTheme)
}
