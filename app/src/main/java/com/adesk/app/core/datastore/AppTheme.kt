package com.adesk.app.core.datastore

/**
 * Спокойные темы без ярких акцентов и быстрого утомления глаз.
 * premium = true — сдержанные бизнес-палитры.
 */
enum class AppTheme(
    val id: String,
    val title: String,
    val description: String,
    val premium: Boolean = false
) {
    SYSTEM(
        id = "system",
        title = "Как в системе",
        description = "Светлая днём, тёмная ночью"
    ),
    LIGHT(
        id = "light",
        title = "Светлая",
        description = "Чистый светлый фон, спокойный синий акцент"
    ),
    DARK(
        id = "dark",
        title = "Тёмная",
        description = "Мягкая тёмная тема для вечера"
    ),
    WARM(
        id = "warm",
        title = "Тёплая бумага",
        description = "Бежевый фон без синего света"
    ),
    MIDNIGHT(
        id = "midnight",
        title = "Ночной синий",
        description = "Глубокий сине-серый фон, не режет глаза"
    ),
    GRAPHITE(
        id = "graphite",
        title = "Графит",
        description = "Нейтральная тёмно-серая тема без лишних оттенков"
    ),
    AMOLED(
        id = "amoled",
        title = "AMOLED чёрная",
        description = "Чистый чёрный фон для OLED-экранов",
        premium = true
    ),
    OCEAN(
        id = "ocean",
        title = "Тихий океан",
        description = "Глубокий сине-зелёный фон и мягкий ледяной акцент",
        premium = true
    ),
    IVORY(
        id = "ivory",
        title = "Слоновая кость",
        description = "Тёплый светлый фон и строгий тёмно-синий акцент",
        premium = true
    ),
    BORDEAUX(
        id = "bordeaux",
        title = "Бордо",
        description = "Тёмный винный фон и приглушённое шампанское",
        premium = true
    ),
    SAGE(
        id = "sage",
        title = "Шалфей",
        description = "Спокойный светло-зелёный фон для долгой работы",
        premium = true
    ),
    PLATINUM(
        id = "platinum",
        title = "Платина",
        description = "Холодный светло-серый фон и графитовый акцент",
        premium = true
    );

    companion object {
        fun fromId(id: String?): AppTheme = values().firstOrNull { it.id == id } ?: SYSTEM
    }
}
