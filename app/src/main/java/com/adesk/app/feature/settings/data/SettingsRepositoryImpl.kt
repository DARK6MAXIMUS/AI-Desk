package com.adesk.app.feature.settings.data

import com.adesk.app.core.datastore.AgentMode
import com.adesk.app.core.datastore.AppSettings
import com.adesk.app.core.datastore.AppTheme
import com.adesk.app.core.datastore.BubbleStyle
import com.adesk.app.core.datastore.SettingsDataStore
import com.adesk.app.feature.settings.domain.SettingsRepository
import com.adesk.app.shared.data.repository.ChatRepository
import kotlinx.coroutines.flow.Flow

class SettingsRepositoryImpl(
    private val store: SettingsDataStore,
    private val chats: ChatRepository
) : SettingsRepository {
    override val settings: Flow<AppSettings> = store.settings
    override val totalTokens: Flow<Long> = chats.observeTotalTokens()
    override suspend fun setAutoArchive(v: Boolean) = store.setAutoArchive(v)
    override suspend fun setAutoCleanup(v: Boolean) = store.setAutoCleanup(v)
    override suspend fun setTemperature(v: Double) = store.setTemperature(v)
    override suspend fun setMaxTokens(v: Int) = store.setMaxTokens(v)
    override suspend fun setStreaming(v: Boolean) = store.setStreaming(v)
    override suspend fun setTheme(theme: AppTheme) = store.setTheme(theme)
    override suspend fun setChatTextScale(v: Float) = store.setChatTextScale(v)
    override suspend fun setBubbleWidth(v: Float) = store.setBubbleWidth(v)
    override suspend fun setBubbleRadiusDp(v: Float) = store.setBubbleRadiusDp(v)
    override suspend fun setBubbleStyle(v: BubbleStyle) = store.setBubbleStyle(v)
    override suspend fun setChatTokenLimit(v: Int) = store.setChatTokenLimit(v)
    override suspend fun setContextTokens(v: Int) = store.setContextTokens(v)
    override suspend fun setTerminalFontSize(v: Float) = store.setTerminalFontSize(v)
    override suspend fun setAgentMode(mode: AgentMode) = store.setAgentMode(mode)
    override suspend fun resetSettings() = store.reset()
    override suspend fun cleanupArchive(): Int = chats.cleanupArchive()
}
