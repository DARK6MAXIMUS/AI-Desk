package com.adesk.app.feature.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.App
import com.adesk.app.core.design.component.AppTopBar
import com.adesk.app.core.design.component.EmptyState
import com.adesk.app.core.design.component.HelpDialog
import com.adesk.app.core.design.component.pressPhysics
import com.adesk.app.core.design.component.rememberSmoothFlingBehavior
import com.adesk.app.core.design.component.screenContentPadding
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.feature.home.component.HomeChatMenuDialog
import com.adesk.app.feature.home.component.HomeCreateChatDialog
import com.adesk.app.feature.home.component.HomeDeleteDialog
import com.adesk.app.feature.home.component.HomeRenameDialog
import com.adesk.app.feature.home.component.HomeSearchPanel
import com.adesk.app.feature.home.component.SwipeableChatCard

/**
 * Левая панель рабочего пространства: список чатов, поиск и создание чата.
 * Настройки и остальные разделы живут в правой панели, поэтому дублирующего меню здесь нет.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatListPanel(
    selectedChatId: Long?,
    onOpenChat: (Long) -> Unit,
    onOpenProviders: () -> Unit,
    onOpenUpdate: () -> Unit
) {
    val app = LocalContext.current.applicationContext as App
    val vm: HomeViewModel = viewModel(factory = HomeViewModel.factory())
    val chats by vm.chats.collectAsStateWithLifecycle()
    val providers by vm.providers.collectAsStateWithLifecycle()
    val query by vm.searchQuery.collectAsStateWithLifecycle()
    val notesOnly by vm.notesFilter.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val updateState by vm.updateState.collectAsStateWithLifecycle()
    val tokenLimit by vm.tokenLimit.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showHelp by remember { mutableStateOf(false) }

    LaunchedEffect(ui.message) {
        ui.message?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMessage()
        }
    }

    val fabInteraction = remember { MutableInteractionSource() }
    val animateItems = app.container.deviceProfile.animationsEnabled

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = {
            AppTopBar(
                title = "AI Desk",
                subtitle = HomeUiMapper.chatsSubtitle()
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = vm::openCreation,
                interactionSource = fabInteraction,
                modifier = Modifier.pressPhysics(fabInteraction),
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("Новый чат") }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            HomeSearchPanel(
                query = query,
                onQueryChange = vm::editQuery,
                chatsCount = chats.size,
                notesOnly = notesOnly,
                onToggleNotes = vm::toggleNotesFilter
            )
            updateState.available?.let { update ->
                Card(
                    onClick = onOpenUpdate,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(DesignTokens.radiusM),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = DesignTokens.spaceL, vertical = DesignTokens.spaceXs)
                ) {
                    Row(
                        modifier = Modifier.padding(DesignTokens.spaceM),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Доступно обновление ${update.versionName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Нажмите, чтобы открыть окно обновления",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "Открыть",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = DesignTokens.spaceS)
                        )
                    }
                }
            }
            if (chats.isEmpty()) {
                val emptyTitle = when {
                    query.isNotBlank() -> "Ничего не найдено"
                    providers.isEmpty() -> "Сначала подключите сервис ИИ"
                    else -> "Здесь будут ваши чаты"
                }
                val emptySubtitle = when {
                    query.isNotBlank() -> "Попробуйте изменить запрос или проверьте раскладку клавиатуры."
                    providers.isEmpty() -> "Справа в настройках откройте «Сервисы ИИ» и добавьте подключение. Это займёт около минуты."
                    else -> "Нажмите «Новый чат», выберите сервис ИИ и модель — и напишите сообщение, как в мессенджере."
                }
                EmptyState(
                    icon = Icons.Outlined.Forum,
                    title = emptyTitle,
                    subtitle = emptySubtitle,
                    actionLabel = when {
                        query.isNotBlank() -> null
                        providers.isEmpty() -> "Открыть сервисы ИИ"
                        else -> "Как пользоваться"
                    },
                    onAction = when {
                        query.isNotBlank() -> null
                        providers.isEmpty() -> onOpenProviders
                        else -> ({ showHelp = true })
                    }
                )
            } else {
                LazyColumn(
                    flingBehavior = rememberSmoothFlingBehavior(),
                    contentPadding = screenContentPadding(),
                    verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceM)
                ) {
                    items(chats, key = { it.id }, contentType = { "chat" }) { chat ->
                        val itemModifier = if (animateItems) {
                            Modifier.fillMaxWidth().animateItem()
                        } else {
                            Modifier.fillMaxWidth()
                        }
                        SwipeableChatCard(
                            chat = chat,
                            tokenLimit = tokenLimit,
                            selected = chat.id == selectedChatId,
                            onOpen = { onOpenChat(chat.id) },
                            onMenu = { vm.openMenu(chat) },
                            onToggleNote = { vm.toggleNote(chat) },
                            onArchive = { vm.archive(chat) },
                            modifier = itemModifier
                        )
                    }
                }
            }
        }
    }

    ui.menuTarget?.let { chat ->
        HomeChatMenuDialog(
            chat = chat,
            onDismiss = vm::closeMenu,
            onRename = { vm.askRename(chat) },
            onDuplicate = { vm.duplicate(chat) },
            onArchive = { vm.archive(chat) },
            onToggleNote = { vm.toggleNote(chat) },
            onDelete = { vm.askDelete(chat) }
        )
    }
    ui.renameTarget?.let {
        HomeRenameDialog(
            text = ui.renameText,
            onTextChange = vm::editRenameText,
            onDismiss = vm::closeRename,
            onConfirm = vm::confirmRename
        )
    }
    ui.deleteTarget?.let { target ->
        HomeDeleteDialog(
            title = target.title,
            onDismiss = vm::cancelDelete,
            onConfirm = vm::confirmDelete
        )
    }
    ui.creation?.let { creation ->
        HomeCreateChatDialog(
            creation = creation,
            providers = providers,
            models = vm.modelsFor(creation.providerId),
            onTitleChange = vm::editTitle,
            onProviderChange = vm::editProvider,
            onModelQueryChange = vm::editModelQuery,
            onDismiss = vm::closeCreation,
            onCreate = { vm.create(onOpenChat) }
        )
    }
    if (showHelp) {
        HelpDialog(onDismiss = { showHelp = false })
    }
}
