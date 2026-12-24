package com.adesk.app.core.design.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adesk.app.core.design.theme.DesignTokens

@Composable
fun screenHorizontalPadding(): Dp {
    val width = LocalConfiguration.current.screenWidthDp
    return when {
        width >= 840 -> 48.dp
        width >= 600 -> 32.dp
        else -> DesignTokens.spaceL
    }
}

@Composable
fun screenContentPadding(): PaddingValues {
    val horizontal = screenHorizontalPadding()
    return PaddingValues(horizontal = horizontal, vertical = DesignTokens.spaceL)
}
