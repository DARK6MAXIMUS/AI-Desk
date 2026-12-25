package com.adesk.app.feature.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.ui.graphics.vector.ImageVector

enum class SettingsCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val icon: ImageVector
) {
    APPEARANCE(
        id = "appearance",
        title = "Внешний вид",
        subtitle = "Тема, размер текста, облачка сообщений",
        keywords = "тема темы amoled цвет размер шрифта текст облачка скругление ширина",
        icon = Icons.Outlined.Palette
    ),
    AI(
        id = "ai",
        title = "ИИ и сервисы",
        subtitle = "Сервисы, инструкции, генерация, лимиты и контекст",
        keywords = "сервис ии провайдер ключ модель инструкция промт генерация температура токены лимит контекст стриминг",
        icon = Icons.Outlined.Hub
    ),
    TERMINAL(
        id = "terminal",
        title = "Терминал и агент",
        subtitle = "Терминал, режим ИИ, расширения",
        keywords = "терминал сканер сети netscan ssh агент режим шрифт расширения pkg",
        icon = Icons.Outlined.Terminal
    ),
    CHATS(
        id = "chats",
        title = "Чаты и данные",
        subtitle = "Архив, автоочистка, логи",
        keywords = "чаты архив очистка лог журнал удаление",
        icon = Icons.Outlined.Inventory2
    ),
    APP(
        id = "app",
        title = "Приложение",
        subtitle = "Обновления, памятка, о приложении, диагностика",
        keywords = "обновление памятка помощь о приложении сброс диагностика утечки",
        icon = Icons.Outlined.Info
    );

    companion object {
        fun fromId(id: String?): SettingsCategory? = values().firstOrNull { it.id == id }
    }
}

class SettingsNavigation(
    val openChatList: () -> Unit,
    val openProviders: () -> Unit,
    val openPrompts: () -> Unit,
    val openArchive: () -> Unit,
    val openThemes: () -> Unit,
    val openUpdate: () -> Unit,
    val openTerminal: () -> Unit,
    val openNetScan: () -> Unit,
    val openSsh: () -> Unit
)
