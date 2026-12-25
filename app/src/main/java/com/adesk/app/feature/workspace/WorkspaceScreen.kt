package com.adesk.app.feature.workspace

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.core.design.component.AnimatedAppLogo
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.feature.chat.ChatPanel
import com.adesk.app.feature.home.ChatListPanel
import com.adesk.app.feature.settings.SettingsPanel
import kotlinx.coroutines.launch

/**
 * Главное рабочее пространство: три панели в одной горизонтальной ленте.
 * Слева — список чатов, в центре — выбранный чат, справа — настройки.
 * Свайп доводится до соседней панели пружинной физикой уже после небольшого
 * протягивания (15% ширины), поэтому не приходится доводить пальцем.
 */
@Composable
fun WorkspaceScreen(
    initialChatId: Long?,
    onOpenChatInfo: (Long) -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenNetScan: () -> Unit,
    onOpenSsh: () -> Unit,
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
    val flingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        pagerSnapDistance = PagerSnapDistance.atMost(1),
        decayAnimationSpec = exponentialDecay(frictionMultiplier = 0.65f),
        snapAnimationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        ),
        snapPositionalThreshold = 0.15f
    )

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
        beyondViewportPageCount = 0,
        flingBehavior = flingBehavior,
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
            WorkspaceUiState.PAGE_CHAT -> if (ui.isRestoring) {
                WorkspaceLoading()
            } else {
                ChatPanel(
                    chatId = ui.selectedChatId,
                    onOpenChatList = { goTo(WorkspaceUiState.PAGE_CHATS) },
                    onOpenSettings = { goTo(WorkspaceUiState.PAGE_SETTINGS) },
                    onOpenInfo = onOpenChatInfo,
                    onOpenTerminal = onOpenTerminal
                )
            }
            else -> SettingsPanel(
                onOpenChatList = { goTo(WorkspaceUiState.PAGE_CHATS) },
                onOpenProviders = onOpenProviders,
                onOpenPrompts = onOpenPrompts,
                onOpenArchive = onOpenArchive,
                onOpenThemes = onOpenThemes,
                onOpenUpdate = onOpenUpdate,
                onOpenTerminal = onOpenTerminal,
                onOpenNetScan = onOpenNetScan,
                onOpenSsh = onOpenSsh
            )
        }
    }
}

@Composable
private fun WorkspaceLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AnimatedAppLogo(Modifier.size(64.dp))
            Spacer(Modifier.height(DesignTokens.spaceL))
            CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
        }
    }
}
