package com.adesk.app.feature.chat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.adesk.app.core.datastore.AgentMode
import com.adesk.app.core.design.component.FlushLayoutOnPopupDismiss
import com.adesk.app.feature.chat.component.AgentCommandsDialog
import com.adesk.app.feature.chat.component.ChatBackgroundDialog
import com.adesk.app.feature.chat.component.ChatInputBar
import com.adesk.app.feature.chat.component.ChatMessageActions
import com.adesk.app.feature.chat.component.ChatMessagesPane
import com.adesk.app.feature.chat.component.ChatTopBar
import com.adesk.app.feature.chat.component.EditMessageDialog
import com.adesk.app.shared.domain.model.AttachmentMeta
import com.adesk.app.shared.domain.model.ChatEntity
import com.adesk.app.shared.domain.model.MessageEntity
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun ChatPanelBackHandler(ui: ChatUiState, vm: ChatViewModel) {
    BackHandler(
        enabled = ui.menuMessageId != null || ui.selectionMessageId != null ||
            ui.searchActive || ui.showTopMenu
    ) {
        when {
            ui.selectionMessageId != null -> vm.exitSelection()
            ui.searchActive -> vm.closeSearch()
            else -> {
                vm.closeMessageMenu()
                vm.closeTopMenu()
            }
        }
    }
}

@Composable
internal fun ChatPanelPopupFlushers(ui: ChatUiState) {
    FlushLayoutOnPopupDismiss(ui.showTopMenu)
    FlushLayoutOnPopupDismiss(ui.menuMessageId != null)
    FlushLayoutOnPopupDismiss(ui.showModelPicker)
    FlushLayoutOnPopupDismiss(ui.showBackgroundMenu)
    FlushLayoutOnPopupDismiss(ui.showAgentModeMenu)
}

@Composable
internal fun rememberChatMessageActions(
    vm: ChatViewModel,
    clipboard: ClipboardManager,
    setMenuAnchor: (Offset) -> Unit,
    setEditingMessage: (MessageEntity?) -> Unit
): ChatMessageActions = remember(vm, clipboard) {
    ChatMessageActions(
        onRetry = vm::regenerate,
        onOpenMenu = { id, position ->
            setMenuAnchor(position)
            vm.openMessageMenu(id)
        },
        onCloseMenu = vm::closeMessageMenu,
        onLoadOlder = vm::loadOlder,
        onEditMessage = { setEditingMessage(it) },
        onCopyMessage = { text ->
            clipboard.setText(AnnotatedString(text))
            vm.showMessage("Текст скопирован")
        },
        onSelectText = vm::enterSelection,
        onExitSelection = vm::exitSelection
    )
}

@OptIn(FlowPreview::class)
@Composable
internal fun ChatPanelEffects(
    vm: ChatViewModel,
    ui: ChatUiState,
    msgs: List<MessageEntity>,
    totalMessages: Int,
    listState: LazyListState,
    windowStart: Int,
    windowReady: Boolean,
    hasOlder: Boolean,
    currentMatchPosition: Int?,
    snackbarHostState: SnackbarHostState
) {
    LaunchedEffect(ui.message) {
        ui.message?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMessage()
        }
    }
    LaunchedEffect(listState, windowStart, windowReady) {
        if (!windowReady) return@LaunchedEffect
        snapshotFlow { listState.firstVisibleItemIndex }
            .debounce(400.milliseconds)
            .collect { vm.saveScroll(windowStart + it) }
    }
    val prefetchOlder by rememberUpdatedState(hasOlder)
    LaunchedEffect(listState, windowReady) {
        if (!windowReady) return@LaunchedEffect
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { index ->
                if (index <= vm.prefetchOlderThreshold && prefetchOlder) vm.loadOlder()
            }
    }
    var autoScrollInitialized by remember { mutableStateOf(false) }
    var lastAutoScrolledId by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(msgs.lastOrNull()?.id, windowReady) {
        if (!windowReady) return@LaunchedEffect
        val last = msgs.lastOrNull()
        if (!autoScrollInitialized) {
            autoScrollInitialized = true
            lastAutoScrolledId = last?.id
            return@LaunchedEffect
        }
        if (shouldAutoScroll(last, lastAutoScrolledId, ui.isGenerating)) {
            listState.animateScrollToItem(msgs.size - 1)
        }
        lastAutoScrolledId = last?.id
    }
    LaunchedEffect(ui.searchIndex, ui.searchMatches, msgs.size, totalMessages) {
        currentMatchPosition?.let { pos ->
            val start = (totalMessages - msgs.size).coerceAtLeast(0)
            val target = pos - start
            if (target in msgs.indices) {
                listState.animateScrollToItem(target)
            } else if (pos < start) {
                vm.ensureWindowIncludes(pos)
            }
        }
    }
}

private fun shouldAutoScroll(last: MessageEntity?, lastScrolledId: Long?, generating: Boolean): Boolean {
    if (last == null) return false
    if (last.id == lastScrolledId) return false
    return generating || last.role == "user"
}

@Composable
internal fun ChatPanelTopBarSection(
    vm: ChatViewModel,
    chatId: Long,
    chat: ChatEntity?,
    ui: ChatUiState,
    tokens: Long,
    tokenLimit: Long,
    onOpenChatList: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInfo: (Long) -> Unit,
    onOpenTerminal: () -> Unit
) {
    ChatTopBar(
        ui = ui,
        title = chat?.title ?: "Чат",
        tokens = tokens,
        tokenLimit = tokenLimit,
        isNote = chat?.isNote == true,
        onOpenChatList = onOpenChatList,
        onOpenSettings = onOpenSettings,
        onOpenInfo = { onOpenInfo(chatId) },
        onOpenTerminal = onOpenTerminal,
        vm = vm
    )
}

@Composable
internal fun ChatPanelBottomBar(
    vm: ChatViewModel,
    ui: ChatUiState,
    chat: ChatEntity?,
    attachments: List<AttachmentMeta>,
    modelCaption: String,
    limitReached: Boolean,
    agentMode: AgentMode,
    restoring: Boolean,
    onAttachClick: () -> Unit
) {
    if (restoring) return
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        ChatInputBar(
            modifier = Modifier.widthIn(max = 760.dp),
            vm = vm,
            ui = ui,
            attachments = attachments,
            modelCaption = modelCaption,
            limitReached = limitReached,
            currentModel = chat?.model ?: "",
            agentMode = agentMode,
            onAttachClick = onAttachClick
        )
    }
}

@Composable
internal fun ChatPanelBody(
    ui: ChatUiState,
    chat: ChatEntity?,
    tokenLimit: Long,
    msgs: List<MessageEntity>,
    totalMessages: Int,
    listState: LazyListState,
    menuAnchor: Offset,
    messageActions: ChatMessageActions,
    restoring: Boolean,
    animateItems: Boolean,
    modifier: Modifier
) {
    if (restoring) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    } else {
        ChatMessagesPane(
            modifier = modifier,
            ui = ui,
            backgroundUri = chat?.backgroundUri,
            tokensTotal = chat?.tokensTotal ?: 0L,
            tokenLimit = tokenLimit,
            msgs = msgs,
            totalMessages = totalMessages,
            listState = listState,
            menuAnchor = menuAnchor,
            animateItems = animateItems,
            actions = messageActions
        )
    }
}

@Composable
internal fun ChatPanelDialogs(
    vm: ChatViewModel,
    ui: ChatUiState,
    chat: ChatEntity?,
    pickBackground: () -> Unit,
    editingMessage: MessageEntity?,
    onDismissEdit: () -> Unit,
    onSaveEdit: (MessageEntity, String) -> Unit
) {
    if (ui.showBackgroundMenu) {
        ChatBackgroundDialog(vm = vm, chat = chat, pickBackground = pickBackground)
    }
    if (ui.pendingCommands.isNotEmpty()) {
        AgentCommandsDialog(
            commands = ui.pendingCommands,
            onApprove = vm::approveCommands,
            onDeny = vm::denyCommands
        )
    }
    editingMessage?.let { message ->
        EditMessageDialog(
            initialText = message.content,
            onDismiss = onDismissEdit,
            onSave = { newText -> onSaveEdit(message, newText) }
        )
    }
}
