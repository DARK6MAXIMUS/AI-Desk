package com.adesk.app.core.design.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.adesk.app.R
import com.adesk.app.core.design.theme.DesignTokens
import kotlin.math.roundToInt

/**
 * Меню сообщения открывается в точке нажатия и не выходит за границы экрана.
 * Доступны копирование всего текста, режим выделения фрагмента и изменение
 * своего сообщения в редакторе.
 */
@Composable
fun MessageContextMenu(
    expanded: Boolean,
    anchor: Offset,
    onDismiss: () -> Unit,
    canEdit: Boolean = false,
    canCopy: Boolean = true,
    canSelect: Boolean = true,
    onEdit: () -> Unit = {},
    onCopy: () -> Unit = {},
    onSelectText: () -> Unit = {}
) {
    if (!expanded) return
    FlushLayoutOnPopupDismiss(true)
    val marginPx = with(LocalDensity.current) { 8.dp.toPx() }
    val mcmCopyText = stringResource(R.string.mcm_copy_text)
    val mcmSelectText = stringResource(R.string.mcm_select_text)
    val mcmEditMessage = stringResource(R.string.mcm_edit_message)
    Popup(
        popupPositionProvider = object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                val margin = marginPx.roundToInt()
                val maxX = (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin)
                val maxY = (windowSize.height - popupContentSize.height - margin).coerceAtLeast(margin)
                val x = anchor.x.roundToInt().coerceIn(margin, maxX)
                val y = anchor.y.roundToInt().coerceIn(margin, maxY)
                return IntOffset(x, y)
            }
        },
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            shape = RoundedCornerShape(DesignTokens.radiusM),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 3.dp,
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .widthIn(min = 220.dp, max = 300.dp)
                    .padding(vertical = 4.dp)
            ) {
                if (canCopy) {
                    DropdownMenuItem(
                        text = { Text(mcmCopyText) },
                        onClick = {
                            onDismiss()
                            onCopy()
                        }
                    )
                }
                if (canSelect) {
                    DropdownMenuItem(
                        text = { Text(mcmSelectText) },
                        onClick = {
                            onDismiss()
                            onSelectText()
                        }
                    )
                }
                if (canEdit) {
                    DropdownMenuItem(
                        text = { Text(mcmEditMessage) },
                        onClick = {
                            onDismiss()
                            onEdit()
                        }
                    )
                }
            }
        }
    }
}
