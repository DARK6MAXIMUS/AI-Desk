package com.adesk.app.feature.workspace

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.feature.chat.ChatPanel
import com.adesk.app.feature.home.ChatListPanel
import com.adesk.app.feature.settings.SettingsPanel
import kotlinx.coroutines.launch

/**
 * Главное рабочее пространство: три панели в одном экране.
 * Слева — список чатов, в центре — выбранный чат, справа — настройки.
 * Потянуть вправо от чата — список чатов, потянуть влево — настройки.
 * Весь экран закрыт от снимков и записи (FLAG_SECURE), чтобы текст чата
 * нельзя было вытащить через скриншот.
 */
@Composable
fun WorkspaceScreen(
    initialChatId: Long?,
    onOpenChatInfo: (Long) -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenProviders: () -> Unit,
    onOpenPrompts: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenUpdate: () -> Unit
) {
    val vm: WorkspaceViewModel = viewModel(factory = WorkspaceViewModel.factory(initialChatId))
    val ui by vm.ui.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(initialPage = WorkspaceUiState.PAGE_CHAT) {
        WorkspaceUiState.PAGE_COUNT
    }
    val scope = rememberCoroutineScope()
    val goTo: (Int) -> Unit = { page -> scope.launch { pagerState.animateScrollToPage(page) } }

    val activity = LocalContext.current as? Activity
    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }

    BackHandler(enabled = pagerState.currentPage != WorkspaceUiState.PAGE_CHAT) {
        goTo(WorkspaceUiState.PAGE_CHAT)
    }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        beyondViewportPageCount = 1,
        key = { page -> page }
    ) { page ->
        when (page) {
            WorkspaceUiState.PAGE_CHATS -> ChatListPanel(
                selectedChatId = ui.selectedChatId,
                onOpenChat = { id ->
                    vm.selectChat(id)
                    goTo(WorkspaceUiState.PAGE_CHAT)
                },
                onOpenProviders = onOpenProviders,
                onOpenUpdate = onOpenUpdate
            )
            WorkspaceUiState.PAGE_CHAT -> ChatPanel(
                chatId = ui.selectedChatId,
                onOpenChatList = { goTo(WorkspaceUiState.PAGE_CHATS) },
                onOpenSettings = { goTo(WorkspaceUiState.PAGE_SETTINGS) },
                onOpenInfo = onOpenChatInfo,
                onOpenTerminal = onOpenTerminal
            )
            else -> SettingsPanel(
                onOpenChatList = { goTo(WorkspaceUiState.PAGE_CHATS) },
                onOpenProviders = onOpenProviders,
                onOpenPrompts = onOpenPrompts,
                onOpenArchive = onOpenArchive,
                onOpenThemes = onOpenThemes,
                onOpenUpdate = onOpenUpdate,
                onOpenTerminal = onOpenTerminal
            )
        }
    }
}
