package com.adesk.app.feature.archive

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.App
import com.adesk.app.core.design.component.EmptyState
import com.adesk.app.core.design.component.rememberSmoothFlingBehavior
import com.adesk.app.core.design.component.screenContentPadding
import com.adesk.app.core.design.theme.DesignTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as App
    val vm: ArchiveViewModel = viewModel(factory = ArchiveViewModel.factory())
    val chats by vm.chats.collectAsStateWithLifecycle()
    val query by vm.searchQuery.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(ui.message) {
        ui.message?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Архив чатов") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = vm::editQuery,
                placeholder = { Text("Поиск по названию чата") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(DesignTokens.spaceL)
            )
            if (chats.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.Inventory2,
                    title = "В архиве пока пусто",
                    subtitle = "Сюда автоматически попадают самые старые чаты, когда активных становится больше 20. Через 180 дней они удаляются навсегда."
                )
            } else {
                LazyColumn(
                    flingBehavior = rememberSmoothFlingBehavior(),
                    contentPadding = screenContentPadding(),
                    verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceM)
                ) {
                    items(chats, key = { it.id }) { chat ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            shape = RoundedCornerShape(DesignTokens.radiusM)
                        ) {
                            Column(Modifier.padding(DesignTokens.spaceL)) {
                                Text(chat.title, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(DesignTokens.spaceXs))
                                Text(
                                    "Модель ИИ: ${chat.model}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(
                                        rememberScrollState(),
                                        flingBehavior = rememberSmoothFlingBehavior()
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)
                                ) {
                                    TextButton(onClick = { vm.restore(chat.id) }) { Text("Вернуть в чаты") }
                                    TextButton(onClick = { vm.askDelete(chat) }) { Text("Удалить навсегда", color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    ui.deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = vm::cancelDelete,
            title = { Text("Удалить чат из архива навсегда?") },
            text = { Text("Чат «${target.title}» и вся переписка будут удалены. Вернуть их будет нельзя.") },
            confirmButton = { TextButton(onClick = vm::confirmDelete) { Text("Удалить", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = vm::cancelDelete) { Text("Отмена") } }
        )
    }
}