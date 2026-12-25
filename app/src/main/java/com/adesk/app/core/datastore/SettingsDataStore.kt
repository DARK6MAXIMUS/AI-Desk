package com.adesk.app.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class AppSettings(
    val autoArchive: Boolean = true,
    val autoCleanup: Boolean = true,
    val temperature: Double = 0.3,
    val maxTokens: Int = 0,
    val streaming: Boolean = false,
    val theme: AppTheme = AppTheme.SYSTEM,
    val chatTextScale: Float = 1f,
    val bubbleWidth: Float = 0.98f,
    val bubbleRadiusDp: Float = 16f,
    val bubbleStyle: BubbleStyle = BubbleStyle.FILLED,
    val chatTokenLimit: Int = DEFAULT_CHAT_TOKEN_LIMIT,
    val contextTokens: Int = DEFAULT_CONTEXT_TOKENS,
    val terminalFontSize: Float = DEFAULT_TERMINAL_FONT_SIZE,
    val agentMode: AgentMode = AgentMode.SAFE
) {
    companion object {
        const val DEFAULT_CHAT_TOKEN_LIMIT = 400_000
        const val MIN_CHAT_TOKEN_LIMIT = 10_000
        const val MAX_CHAT_TOKEN_LIMIT = 2_000_000
        const val DEFAULT_CONTEXT_TOKENS = 32_000
        const val MIN_CONTEXT_TOKENS = 4_000
        const val MAX_CONTEXT_TOKENS = 200_000
        const val DEFAULT_TERMINAL_FONT_SIZE = 14f
        const val MIN_TERMINAL_FONT_SIZE = 10f
        const val MAX_TERMINAL_FONT_SIZE = 22f
    }
}

private val Context.dataStore by preferencesDataStore(name = "aidesk_settings")

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val AUTO_ARCHIVE = booleanPreferencesKey("auto_archive")
        val AUTO_CLEANUP = booleanPreferencesKey("auto_cleanup")
        val TEMPERATURE = doublePreferencesKey("temperature")
        val MAX_TOKENS = intPreferencesKey("max_tokens")
        val STREAMING = booleanPreferencesKey("streaming")
        val THEME = stringPreferencesKey("theme")
        val CHAT_TEXT_SCALE = floatPreferencesKey("chat_text_scale")
        val BUBBLE_WIDTH = floatPreferencesKey("bubble_width")
        val BUBBLE_RADIUS = floatPreferencesKey("bubble_radius_dp")
        val BUBBLE_STYLE = stringPreferencesKey("bubble_style")
        val CHAT_TOKEN_LIMIT = intPreferencesKey("chat_token_limit")
        val CONTEXT_TOKENS = intPreferencesKey("context_tokens")
        val TERMINAL_FONT_SIZE = floatPreferencesKey("terminal_font_size")
        val AGENT_MODE = stringPreferencesKey("agent_mode")
        val UPDATE_CHECKED = booleanPreferencesKey("update_checked")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            autoArchive = p[Keys.AUTO_ARCHIVE] ?: true,
            autoCleanup = p[Keys.AUTO_CLEANUP] ?: true,
            temperature = p[Keys.TEMPERATURE] ?: 0.3,
            maxTokens = p[Keys.MAX_TOKENS] ?: 0,
            streaming = p[Keys.STREAMING] ?: false,
            theme = AppTheme.fromId(p[Keys.THEME]),
            chatTextScale = (p[Keys.CHAT_TEXT_SCALE] ?: 1f).coerceIn(0.8f, 1.5f),
            bubbleWidth = (p[Keys.BUBBLE_WIDTH] ?: 0.98f).coerceIn(0.6f, 1f),
            bubbleRadiusDp = (p[Keys.BUBBLE_RADIUS] ?: 16f).coerceIn(4f, 28f),
            bubbleStyle = BubbleStyle.fromId(p[Keys.BUBBLE_STYLE]),
            chatTokenLimit = (p[Keys.CHAT_TOKEN_LIMIT] ?: AppSettings.DEFAULT_CHAT_TOKEN_LIMIT)
                .coerceIn(AppSettings.MIN_CHAT_TOKEN_LIMIT, AppSettings.MAX_CHAT_TOKEN_LIMIT),
            contextTokens = (p[Keys.CONTEXT_TOKENS] ?: AppSettings.DEFAULT_CONTEXT_TOKENS)
                .coerceIn(AppSettings.MIN_CONTEXT_TOKENS, AppSettings.MAX_CONTEXT_TOKENS),
            terminalFontSize = (p[Keys.TERMINAL_FONT_SIZE] ?: AppSettings.DEFAULT_TERMINAL_FONT_SIZE)
                .coerceIn(AppSettings.MIN_TERMINAL_FONT_SIZE, AppSettings.MAX_TERMINAL_FONT_SIZE),
            agentMode = AgentMode.fromId(p[Keys.AGENT_MODE])
        )
    }

    suspend fun setAutoArchive(v: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_ARCHIVE] = v }
    }
    suspend fun setAutoCleanup(v: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_CLEANUP] = v }
    }
    suspend fun setTemperature(v: Double) {
        context.dataStore.edit { it[Keys.TEMPERATURE] = v }
    }
    suspend fun setMaxTokens(v: Int) {
        context.dataStore.edit { it[Keys.MAX_TOKENS] = v }
    }
    suspend fun setStreaming(v: Boolean) {
        context.dataStore.edit { it[Keys.STREAMING] = v }
    }
    suspend fun setTheme(theme: AppTheme) {
        context.dataStore.edit { it[Keys.THEME] = theme.id }
    }
    suspend fun setChatTextScale(v: Float) {
        context.dataStore.edit { it[Keys.CHAT_TEXT_SCALE] = v }
    }
    suspend fun setBubbleWidth(v: Float) {
        context.dataStore.edit { it[Keys.BUBBLE_WIDTH] = v }
    }
    suspend fun setBubbleRadiusDp(v: Float) {
        context.dataStore.edit { it[Keys.BUBBLE_RADIUS] = v }
    }
    suspend fun setBubbleStyle(v: BubbleStyle) {
        context.dataStore.edit { it[Keys.BUBBLE_STYLE] = v.id }
    }

    suspend fun setChatTokenLimit(v: Int) {
        val safe = v.coerceIn(AppSettings.MIN_CHAT_TOKEN_LIMIT, AppSettings.MAX_CHAT_TOKEN_LIMIT)
        context.dataStore.edit { it[Keys.CHAT_TOKEN_LIMIT] = safe }
    }

    suspend fun setContextTokens(v: Int) {
        val safe = v.coerceIn(AppSettings.MIN_CONTEXT_TOKENS, AppSettings.MAX_CONTEXT_TOKENS)
        context.dataStore.edit { it[Keys.CONTEXT_TOKENS] = safe }
    }

    suspend fun setTerminalFontSize(v: Float) {
        val safe = v.coerceIn(AppSettings.MIN_TERMINAL_FONT_SIZE, AppSettings.MAX_TERMINAL_FONT_SIZE)
        context.dataStore.edit { it[Keys.TERMINAL_FONT_SIZE] = safe }
    }

    suspend fun setAgentMode(mode: AgentMode) {
        context.dataStore.edit { it[Keys.AGENT_MODE] = mode.id }
    }

    suspend fun reset() {
        context.dataStore.edit { it.clear() }
    }

    suspend fun wasUpdateChecked(): Boolean = context.dataStore.data.first()[Keys.UPDATE_CHECKED] ?: false
    suspend fun markUpdateChecked() {
        context.dataStore.edit { it[Keys.UPDATE_CHECKED] = true }
    }
}
