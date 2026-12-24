package com.adesk.app.feature.chat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.App
import com.adesk.app.shared.domain.model.MessageEntity
import com.adesk.app.shared.domain.usecase.SendMessageUseCase
import com.adesk.app.core.design.component.FlushLayoutOnPopupDismiss
import com.adesk.app.feature.chat.component.ChatInputBar
import com.adesk.app.feature.chat.component.ChatBackgroundDialog
import com.adesk.app.feature.chat.component.ChatMessagesPane
import com.adesk.app.feature.chat.component.ChatTopBar
import com.adesk.app.feature.chat.component.EditMessageDialog
import com.adesk.app.feature.chat.component.rememberChatPickers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun ChatScreen(chatId: Long, onBack: () -> Unit, onOpenInfo: (Long) -> Unit) {
    val app = LocalContext.current.applicationContext as App
    val context = LocalContext.current
    val c = app.container
    val vm: ChatViewModel = viewModel(
        key = "chat_$chatId",
        factory = chatViewModelFactory(chatId)
    )
    val chat by vm.chat.collectAsStateWithLifecycle()
    val messages by vm.messages.collectAsStateWithLifecycle()
    val totalMessages by vm.totalMessages.collectAsStateWithLifecycle()
    val attachments by vm.attachments.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val msgs = messages ?: emptyList()
    val windowStart = (totalMessages - msgs.size).coerceAtLeast(0)
    val hasOlder = messages != null && msgs.size < totalMessages

    val listState = remember(ui.initialScroll) { LazyListState(firstVisibleItemIndex = 0) }
    val snackbarHostState = remember { SnackbarHostState() }

    val systemClipboard = LocalClipboardManager.current
    val clipboard = remember(systemClipboard) {
        object : ClipboardManager by systemClipboard {
            override fun setText(annotatedString: AnnotatedString) {
                systemClipboard.setText(annotatedString)
                vm.notifyCopied()
            }
        }
    }

    val tokens = chat?.tokensTotal ?: 0L
    val limitReached = tokens >= SendMessageUseCase.TOKEN_LIMIT
    val restoring = ui.isRestoring || messages == null
    val modelCaption = ChatUiMapper.modelCaption(ui.providerAvailable, chat?.model)
    val highlightQuery = if (ui.searchActive) ui.searchQuery else ""
    val currentMatchPosition = ui.searchMatches.getOrNull(ui.searchIndex)?.position
    val pickers = rememberChatPickers(vm, context, c.deviceProfile)

    BackHandler(enabled = ui.selectionMessageId != null || ui.menuMessageId != null || ui.searchActive || ui.showTopMenu) {
        vm.closeMessageMenu()
        vm.exitSelection()
        vm.closeTopMenu()
        if (ui.searchActive) vm.closeSearch()
    }

    LaunchedEffect(ui.message) {
        ui.message?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMessage()
        }
    }

    LaunchedEffect(listState, windowStart) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .debounce(400.milliseconds)
            .collect { vm.saveScroll(windowStart + it) }
    }

    val restored = remember { mutableStateOf(false) }
    var editingMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var menuAnchor by remember { mutableStateOf(Offset.Zero) }
    FlushLayoutOnPopupDismiss(ui.showTopMenu)
    FlushLayoutOnPopupDismiss(ui.menuMessageId != null)
    FlushLayoutOnPopupDismiss(ui.showModelPicker)
    FlushLayoutOnPopupDismiss(ui.showBackgroundMenu)

    LaunchedEffect(ui.isRestoring, messages, totalMessages, ui.initialScroll) {
        if (restored.value || ui.isRestoring || messages == null) return@LaunchedEffect
        if (totalMessages == 0) {
            if (msgs.isEmpty()) restored.value = true
            return@LaunchedEffect
        }
        if (msgs.isEmpty()) return@LaunchedEffect
        val start = (totalMessages - msgs.size).coerceAtLeast(0)
        val saved = ui.initialScroll
        if (saved >= start) {
            val target = (saved - start).coerceIn(0, msgs.size - 1)
            listState.scrollToItem(target)
            restored.value = true
        }
    }

    val prefetchOlder by rememberUpdatedState(hasOlder)
    LaunchedEffect(listState, restored.value) {
        if (!restored.value) return@LaunchedEffect
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { index ->
                if (index <= vm.prefetchOlderThreshold && prefetchOlder) vm.loadOlder()
            }
    }

    var autoScrollInitialized by remember { mutableStateOf(false) }
    var lastAutoScrolledId by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(msgs.lastOrNull()?.id, restored.value) {
        if (!restored.value) return@LaunchedEffect
        val last = msgs.lastOrNull()
        if (!autoScrollInitialized) {
            autoScrollInitialized = true
            lastAutoScrolledId = last?.id
            return@LaunchedEffect
        }
        if (last != null && last.id != lastAutoScrolledId && (ui.isGenerating || last.role == "user")) {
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

    CompositionLocalProvider(LocalClipboardManager provides clipboard) {
        Scaffold(
            topBar = {
                ChatTopBar(
                    ui = ui,
                    title = chat?.title ?: "Чат",
                    tokens = tokens,
                    onBack = onBack,
                    onOpenInfo = { onOpenInfo(chatId) },
                    vm = vm
                )
            },
            bottomBar = {
                if (!restoring) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        ChatInputBar(
                            modifier = Modifier.widthIn(max = 760.dp),
                            vm = vm,
                            ui = ui,
                            attachments = attachments,
                            modelCaption = modelCaption,
                            limitReached = limitReached,
                            currentModel = chat?.model ?: "",
                            onAttachClick = pickers.pickDocument
                        )
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background
        ) { padding ->
            if (restoring) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
            } else {
                ChatMessagesPane(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    vm = vm,
                    searchActive = ui.searchActive,
                    searchQuery = ui.searchQuery,
                    searchMatchesEmpty = ui.searchMatches.isEmpty(),
                    selectionMessageId = ui.selectionMessageId,
                    menuMessageId = ui.menuMessageId,
                    isGenerating = ui.isGenerating,
                    backgroundUri = chat?.backgroundUri,
                    tokensTotal = tokens,
                    msgs = msgs,
                    listState = listState,
                    hasOlder = hasOlder,
                    onLoadOlder = vm::loadOlder,
                    clipboard = clipboard,
                    highlightQuery = highlightQuery,
                    limitReached = limitReached,
                    menuAnchor = menuAnchor,
                    onMenuAnchor = { menuAnchor = it },
                    animateItems = c.deviceProfile.animationsEnabled,
                    onEditMessage = { editingMessage = it }
                )
            }
        }
    }

    if (ui.showBackgroundMenu) {
        ChatBackgroundDialog(vm = vm, chat = chat, pickBackground = pickers.pickBackground)
    }

    editingMessage?.let { message ->
        EditMessageDialog(
            initialText = message.content,
            onDismiss = { editingMessage = null },
            onSave = { newText ->
                editingMessage = null
                vm.editUserMessage(message, newText)
            }
        )
    }
}
