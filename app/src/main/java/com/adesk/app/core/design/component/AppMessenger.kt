package com.adesk.app.core.design.component

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Общий канал коротких уведомлений приложения («Код скопирован», «Файл сохранён»).
 * Реализуется глобальным SnackbarHost в AppNavHost, поэтому уведомление видно
 * на любом экране, включая вложенные блоки кода.
 */
val LocalAppMessenger = staticCompositionLocalOf<(String) -> Unit> { {} }
