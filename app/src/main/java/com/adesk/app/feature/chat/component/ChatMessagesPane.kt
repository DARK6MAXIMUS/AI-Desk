package com.adesk.app.feature.chat.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import coil.compose.AsyncImage
import com.adesk.app.core.design.component.rememberSmoothFlingBehavior
import com.adesk.app.core.design.component.screenHorizontalPadding
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.feature.chat.ChatViewModel
import com.adesk.app.shared.domain.model.MessageEntity
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChatMessagesPane(
    modifier: Modifier,
    vm: ChatViewModel,
    searchActive: Boolean,
    searchQuery: String,
    searchMatchesEmpty: Boolean,
    menuMessageId: Long?,
    isGenerating: Boolean,
    backgroundUri: String?,
    tokensTotal: Long,
    tokenLimit: Long,
    msgs: List<MessageEntity>,
    totalMessages: Int,
    listState: LazyListState,
    hasOlder: Boolean,
    onLoadOlder: () -> Unit,
    highlightQuery: String,
    limitReached: Boolean,
    menuAnchor: Offset,
    onMenuAnchor: (Offset) -> Unit,
    animateItems: Boolean,
    onEditMessage: (MessageEntity) -> Unit
) {
    val horizontalPadding = screenHorizontalPadding()
    val limitNear = tokenLimit > 0 && tokensTotal >= tokenLimit * 9 / 10

    Column(modifier = modifier) {
        if (searchActive && searchQuery.isNotBlank() && searchMatchesEmpty) {
            ChatNotice("Ничего не найдено. Попробуйте другое слово или проверьте раскладку клавиатуры.")
        }
        if (limitNear) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(DesignTokens.radiusS),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DesignTokens.spaceS, vertical = DesignTokens.spaceXs)
            ) {
                Text(
                    if (limitReached) {
                        "Чат заполнен. Создайте новый чат — эта переписка останется здесь."
                    } else {
                        "Чат почти заполнен: использовано больше 90% объёма. Лучше скоро создать новый чат."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (limitReached) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(DesignTokens.spaceM)
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val bgPath = backgroundUri
            if (bgPath != null) {
                val bgFile = remember(bgPath) { File(bgPath) }
                AsyncImage(
                    model = bgFile,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f))
                )
            }
            LazyColumn(
                state = listState,
                flingBehavior = rememberSmoothFlingBehavior(),
                modifier = Modifier.fillMaxSize().testTag("chat_list"),
                contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = DesignTokens.spaceS),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)
            ) {
                if (hasOlder) {
                    item(key = "load_older") {
                        TextButton(onClick = onLoadOlder, modifier = Modifier.fillMaxWidth()) {
                            Text("Показать более старые сообщения (${msgs.size} из $totalMessages)")
                        }
                    }
                }
                items(msgs, key = { it.id }, contentType = { "message" }) { message ->
                    val itemModifier = if (animateItems) {
                        Modifier.fillMaxWidth().animateItem()
                    } else {
                        Modifier.fillMaxWidth()
                    }
                    val canEdit = message.role == "user" && !isGenerating
                    Box(modifier = itemModifier) {
                        MessageBubble(
                            message = message,
                            onRetry = vm::regenerate,
                            menuExpanded = menuMessageId == message.id,
                            menuAnchor = menuAnchor,
                            onLongClick = { position ->
                                onMenuAnchor(position)
                                vm.openMessageMenu(message.id)
                            },
                            onTap = {},
                            onMenuDismiss = vm::closeMessageMenu,
                            highlightQuery = highlightQuery,
                            canEdit = canEdit,
                            onEdit = { onEditMessage(message) }
                        )
                    }
                }
            }
            ChatScrollArrows(
                listState = listState,
                msgs = msgs,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }
}

@Composable
private fun ChatNotice(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(DesignTokens.radiusS),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DesignTokens.spaceS, vertical = DesignTokens.spaceXs)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(DesignTokens.spaceM)
        )
    }
}
