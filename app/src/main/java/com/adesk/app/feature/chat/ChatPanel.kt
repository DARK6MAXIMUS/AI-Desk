package com.adesk.app.feature.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.App
import com.adesk.app.core.design.component.EmptyChatState
import com.adesk.app.feature.chat.component.rememberChatPickers
import com.adesk.app.shared.domain.model.MessageEntity

@Composable
internal fun ChatPanelContent(
    chatId: Long,
    onOpenChatList: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInfo: (Long) -> Unit,
    onOpenTerminal: () -> Unit
) {
    val app = LocalContext.current.applicationContext as App
    val context = LocalContext.current
    val c = app.container
    val vm: ChatViewModel = viewModel(key = "chat_$chatId", factory = chatViewModelFactory(chatId))
    val chat by vm.chat.collectAsStateWithLifecycle()
    val messages by vm.messages.collectAsStateWithLifecycle()
    val totalMessages by vm.totalMessages.collectAsStateWithLifecycle()
    val attachments by vm.attachments.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val tokenLimit by vm.tokenLimit.collectAsStateWithLifecycle()
    val agentMode by vm.agentMode.collectAsStateWithLifecycle()
    val msgs = messages ?: emptyList()
    val windowStart = (totalMessages - msgs.size).coerceAtLeast(0)
    val hasOlder = messages != null && msgs.size < totalMessages
    val windowReady = !ui.isRestoring && messages != null &&
        (totalMessages == 0 || (msgs.isNotEmpty() && ui.initialScroll >= windowStart))
    val restoring = !windowReady
    if (!restoring && chat == null) {
        EmptyChatState(onOpenChats = onOpenChatList, onOpenSettings = onOpenSettings)
        return
    }
    val initialIndex = if (windowReady && msgs.isNotEmpty()) {
        (ui.initialScroll - windowStart).coerceIn(0, msgs.size - 1)
    } else {
        0
    }
    val listState = remember(windowReady) { LazyListState(firstVisibleItemIndex = initialIndex) }
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val tokens = chat?.tokensTotal ?: 0L
    val limitReached = tokens >= tokenLimit
    val modelCaption = ChatUiMapper.modelCaption(ui.providerAvailable, chat?.model)
    val currentMatchPosition = ui.searchMatches.getOrNull(ui.searchIndex)?.position
    val pickers = rememberChatPickers(vm, context, c.deviceProfile)

    ChatPanelBackHandler(ui = ui, vm = vm)

    ChatPanelEffects(
        vm = vm,
        ui = ui,
        msgs = msgs,
        totalMessages = totalMessages,
        listState = listState,
        windowStart = windowStart,
        windowReady = windowReady,
        hasOlder = hasOlder,
        currentMatchPosition = currentMatchPosition,
        snackbarHostState = snackbarHostState
    )

    var editingMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var menuAnchor by remember { mutableStateOf(Offset.Zero) }
    val messageActions = rememberChatMessageActions(
        vm = vm,
        clipboard = clipboard,
        setMenuAnchor = { menuAnchor = it },
        setEditingMessage = { editingMessage = it }
    )
    ChatPanelPopupFlushers(ui)

    Scaffold(
        topBar = {
            ChatPanelTopBarSection(
                vm = vm,
                chatId = chatId,
                chat = chat,
                ui = ui,
                tokens = tokens,
                tokenLimit = tokenLimit,
                onOpenChatList = onOpenChatList,
                onOpenSettings = onOpenSettings,
                onOpenInfo = onOpenInfo,
                onOpenTerminal = onOpenTerminal
            )
        },
        bottomBar = {
            ChatPanelBottomBar(
                vm = vm,
                ui = ui,
                chat = chat,
                attachments = attachments,
                modelCaption = modelCaption,
                limitReached = limitReached,
                agentMode = agentMode,
                restoring = restoring,
                onAttachClick = pickers.pickDocument
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        ChatPanelBody(
            modifier = Modifier.fillMaxSize().padding(padding),
            ui = ui,
            chat = chat,
            tokenLimit = tokenLimit,
            msgs = msgs,
            totalMessages = totalMessages,
            listState = listState,
            menuAnchor = menuAnchor,
            messageActions = messageActions,
            restoring = restoring,
            animateItems = c.deviceProfile.animationsEnabled && !ui.isGenerating
        )
    }

    ChatPanelDialogs(
        vm = vm,
        ui = ui,
        chat = chat,
        pickBackground = pickers.pickBackground,
        editingMessage = editingMessage,
        onDismissEdit = { editingMessage = null },
        onSaveEdit = { message, newText ->
            editingMessage = null
            vm.editUserMessage(message, newText)
        }
    )
}
