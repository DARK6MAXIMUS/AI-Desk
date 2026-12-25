package com.adesk.app.navigation

import kotlinx.serialization.Serializable

/**
 * Единый главный экран-рабочее пространство: список чатов, чат и настройки
 * в одной горизонтальной ленте. Отдельных маршрутов для «Главной», «Чата»
 * и «Настроек» больше нет — дублирующие точки входа убраны.
 * chatId = 0 означает «открыть без выбранного чата».
 */
@Serializable
data class WorkspaceRoute(val chatId: Long = 0L)

@Serializable
data object ProvidersRoute

@Serializable
data object PromptsRoute

@Serializable
data object ArchiveRoute

@Serializable
data object ThemesRoute

@Serializable
data object UpdateRoute

@Serializable
data object TerminalRoute

@Serializable
data object NetScanRoute

@Serializable
data object SshRoute

@Serializable
data class ChatInfoRoute(val chatId: Long)
