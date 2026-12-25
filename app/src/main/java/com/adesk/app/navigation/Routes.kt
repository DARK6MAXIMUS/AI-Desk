package com.adesk.app.navigation

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object ProvidersRoute

@Serializable
data object PromptsRoute

@Serializable
data object ArchiveRoute

@Serializable
data object SettingsRoute

@Serializable
data object ThemesRoute

@Serializable
data object UpdateRoute

@Serializable
data object TerminalRoute

@Serializable
data class ChatRoute(val chatId: Long)

@Serializable
data class ChatInfoRoute(val chatId: Long)