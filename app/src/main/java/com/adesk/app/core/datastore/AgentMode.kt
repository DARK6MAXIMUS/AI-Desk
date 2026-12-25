package com.adesk.app.core.datastore

/**
 * Режим работы ИИ с терминалом.
 * READ — команды не выполняются; SAFE — команда выполняется только после подтверждения;
 * TERMINAL — ИИ выполняет команды сам и получает их вывод.
 */
enum class AgentMode(
    val id: String,
    val title: String,
    val shortTitle: String,
    val description: String
) {
    TERMINAL(
        id = "terminal",
        title = "Управление терминалом",
        shortTitle = "Терминал",
        description = "ИИ сам выполняет команды в терминале и видит их вывод."
    ),
    SAFE(
        id = "safe",
        title = "Безопасный режим",
        shortTitle = "Безопасно",
        description = "ИИ предлагает команду, но выполняет её только после вашего подтверждения."
    ),
    READ(
        id = "read",
        title = "Режим чтения",
        shortTitle = "Чтение",
        description = "ИИ только отвечает текстом. Команды терминала не выполняются."
    );

    companion object {
        fun fromId(id: String?): AgentMode = values().firstOrNull { it.id == id } ?: SAFE
    }
}
