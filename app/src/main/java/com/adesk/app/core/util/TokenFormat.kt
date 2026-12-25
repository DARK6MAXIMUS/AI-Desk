package com.adesk.app.core.util

fun formatTokens(value: Long): String =
    value.toString().reversed().chunked(3).joinToString(" ").reversed()
