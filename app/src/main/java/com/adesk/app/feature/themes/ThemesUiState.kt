package com.adesk.app.feature.themes

import androidx.compose.runtime.Immutable
import com.adesk.app.core.datastore.AppTheme

@Immutable
data class ThemesUiState(
    val theme: AppTheme = AppTheme.SYSTEM
)

sealed interface ThemesEvent {
    data class SelectTheme(val theme: AppTheme) : ThemesEvent
}
