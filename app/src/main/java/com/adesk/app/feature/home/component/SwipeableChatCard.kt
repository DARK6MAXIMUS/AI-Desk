package com.adesk.app.feature.home.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.shared.domain.model.ChatEntity

/**
 * Карточка чата со свайпами: вправо — пометить заметкой, влево — убрать в архив.
 * После действия карточка возвращается на место (пружинная доводка).
 */
@Composable
internal fun SwipeableChatCard(
    chat: ChatEntity,
    tokenLimit: Long,
    selected: Boolean,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
    onToggleNote: () -> Unit,
    onArchive: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> onToggleNote()
                SwipeToDismissBoxValue.EndToStart -> onArchive()
                else -> Unit
            }
            false
        }
    )
    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val toNote = dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(DesignTokens.radiusM))
                    .background(
                        if (toNote) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        } else {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.18f)
                        }
                    )
                    .padding(horizontal = DesignTokens.spaceL),
                contentAlignment = if (toNote) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Icon(
                    if (toNote) Icons.Outlined.Bookmark else Icons.Outlined.Archive,
                    contentDescription = if (toNote) "Пометить заметкой" else "В архив",
                    tint = if (toNote) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
        }
    ) {
        HomeChatCard(
            chat = chat,
            tokenLimit = tokenLimit,
            selected = selected,
            onOpen = onOpen,
            onMenu = onMenu
        )
    }
}
