package com.adesk.app.feature.settings.domain

import com.adesk.app.core.datastore.AgentMode
import com.adesk.app.core.datastore.AppSettings
import com.adesk.app.core.datastore.AppTheme
import com.adesk.app.core.datastore.BubbleStyle
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppSettings>
    val totalTokens: Flow<Long>
    suspend fun setAutoArchive(v: Boolean)
    suspend fun setAutoCleanup(v: Boolean)
    suspend fun setTemperature(v: Double)
    suspend fun setMaxTokens(v: Int)
    suspend fun setStreaming(v: Boolean)
    suspend fun setTheme(theme: AppTheme)
    suspend fun setChatTextScale(v: Float)
    suspend fun setBubbleWidth(v: Float)
    suspend fun setBubbleRadiusDp(v: Float)
    suspend fun setBubbleStyle(v: BubbleStyle)
    suspend fun setChatTokenLimit(v: Int)
    suspend fun setContextTokens(v: Int)
    suspend fun setTerminalFontSize(v: Float)
    suspend fun setAgentMode(mode: AgentMode)
    suspend fun resetSettings()
    suspend fun cleanupArchive(): Int
}
