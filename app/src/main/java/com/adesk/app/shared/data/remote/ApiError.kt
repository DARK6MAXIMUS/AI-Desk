package com.adesk.app.shared.data.remote

/**
 * Ошибка API с понятным текстом для пользователя.
 * httpCode = null — сетевая ошибка (офлайн, таймаут).
 */
class ApiError(
    val httpCode: Int?,
    message: String,
    val retryAfterSeconds: Int? = null
) : Exception(message)
