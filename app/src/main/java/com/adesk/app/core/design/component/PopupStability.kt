package com.adesk.app.core.design.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView

/**
 * После закрытия Popup/DropdownMenu просит Compose выполнить ещё один проход
 * разметки, чтобы он сбросил очередь onPositioned и не удерживал PopupLayout.
 */
@Composable
fun FlushLayoutOnPopupDismiss(expanded: Boolean) {
    val view = LocalView.current
    DisposableEffect(expanded) {
        onDispose {
            if (expanded) {
                view.post { view.requestLayout() }
            }
        }
    }
}
