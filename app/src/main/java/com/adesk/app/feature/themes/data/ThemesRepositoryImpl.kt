package com.adesk.app.feature.themes.data

import com.adesk.app.core.datastore.AppSettings
import com.adesk.app.core.datastore.AppTheme
import com.adesk.app.core.datastore.SettingsDataStore
import com.adesk.app.feature.themes.domain.ThemesRepository
import kotlinx.coroutines.flow.Flow

class ThemesRepositoryImpl(private val store: SettingsDataStore) : ThemesRepository {
    override val settings: Flow<AppSettings> = store.settings
    override suspend fun setTheme(theme: AppTheme) = store.setTheme(theme)
}
