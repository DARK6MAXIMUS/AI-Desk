package com.adesk.app.feature.settings

import androidx.compose.runtime.Immutable
import com.adesk.app.core.datastore.AppSettings

@Immutable
data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val totalTokens: Long = 0,
    val message: String? = null
)

sealed interface SettingsEvent {
    data object CleanupArchive : SettingsEvent
    data object ClearMessage : SettingsEvent
}
