package com.adesk.app.core.design.theme

import androidx.compose.runtime.compositionLocalOf
import com.adesk.app.core.datastore.AppSettings

val LocalAppSettings = compositionLocalOf { AppSettings() }
