package com.adesk.app.feature.chat.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import com.adesk.app.core.design.component.MessageContextMenu
import com.adesk.app.shared.domain.model.MessageEntity

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageBubble(
    message: MessageEntity,
    onRetry: () -> Unit,
    menuExpanded: Boolean,
    menuAnchor: Offset,
    onLongClick: (Offset) -> Unit,
    onTap: () -> Unit,
    onMenuDismiss: () -> Unit,
    highlightQuery: String = "",
    canEdit: Boolean = false,
    onEdit: () -> Unit = {},
    selecting: Boolean = false,
    onCopy: () -> Unit = {},
    onSelectText: () -> Unit = {}
) {
    val isUser = message.role == "user"
    val haptic = LocalHapticFeedback.current
    val markColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)
    val pointer = remember { PointerHolder() }
    val longClick = if (selecting) {
        null
    } else {
        {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onLongClick(pointer.origin + pointer.down)
        }
    }
    val clickModifier = Modifier
        .onGloballyPositioned { coordinates -> pointer.origin = coordinates.localToWindow(Offset.Zero) }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                pointer.down = down.position
            }
        }
        .combinedClickable(onClick = onTap, onLongClick = longClick)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        when {
            message.role == "terminal" -> TerminalResultCard(
                message = message,
                selecting = selecting,
                modifier = Modifier.fillMaxWidth().then(clickModifier)
            )
            isUser -> UserBubble(
                message = message,
                selecting = selecting,
                highlightQuery = highlightQuery,
                markColor = markColor,
                modifier = Modifier.then(clickModifier)
            )
            else -> AssistantMessage(
                message = message,
                selecting = selecting,
                highlightQuery = highlightQuery,
                markColor = markColor,
                onRetry = onRetry,
                modifier = Modifier.fillMaxWidth().then(clickModifier)
            )
        }
        MessageContextMenu(
            expanded = menuExpanded,
            anchor = menuAnchor,
            onDismiss = onMenuDismiss,
            canEdit = canEdit,
            canCopy = true,
            canSelect = true,
            onEdit = onEdit,
            onCopy = onCopy,
            onSelectText = onSelectText
        )
    }
}

private class PointerHolder {
    var down: Offset = Offset.Zero
    var origin: Offset = Offset.Zero
}
