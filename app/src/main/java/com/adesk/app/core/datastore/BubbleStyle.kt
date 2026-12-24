package com.adesk.app.core.datastore

enum class BubbleStyle(val id: String, val title: String) {
    FILLED("filled", "Заливка"),
    OUTLINED("outlined", "С обводкой");

    companion object {
        fun fromId(id: String?): BubbleStyle = values().firstOrNull { it.id == id } ?: FILLED
    }
}
