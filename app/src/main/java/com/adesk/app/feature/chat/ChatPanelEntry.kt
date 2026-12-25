package com.adesk.app.feature.chat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.adesk.app.core.design.component.EmptyChatState

/**
 * Центральная панель рабочего пространства: выбранный чат.
 * ViewModel живёт ровно столько, сколько выбран этот чат: при переключении
 * на другой чат хранилище очищается, черновик и позиция прокрутки сохраняются.
 */
@Composable
fun ChatPanel(
    chatId: Long?,
    onOpenChatList: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInfo: (Long) -> Unit,
    onOpenTerminal: () -> Unit
) {
    if (chatId == null) {
        EmptyChatState(onOpenChats = onOpenChatList, onOpenSettings = onOpenSettings)
        return
    }
    val store = remember(chatId) { ViewModelStore() }
    DisposableEffect(store) {
        onDispose { store.clear() }
    }
    val owner = remember(store) {
        object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = store
        }
    }
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
        ChatPanelContent(
            chatId = chatId,
            onOpenChatList = onOpenChatList,
            onOpenSettings = onOpenSettings,
            onOpenInfo = onOpenInfo,
            onOpenTerminal = onOpenTerminal
        )
    }
}
