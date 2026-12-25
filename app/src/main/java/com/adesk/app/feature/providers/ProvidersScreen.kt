package com.adesk.app.feature.providers

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.core.design.component.AppTopBar
import com.adesk.app.core.design.component.BackIconButton
import com.adesk.app.core.design.component.EmptyState
import com.adesk.app.core.design.component.rememberSmoothFlingBehavior
import com.adesk.app.core.design.component.screenContentPadding
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.feature.providers.component.ProviderCard
import com.adesk.app.feature.providers.component.ProviderEditorDialog

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ProvidersScreen(onBack: () -> Unit) {
    val vm: ProvidersViewModel = viewModel(factory = ProvidersViewModel.factory())
    val providers by vm.providers.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(ui.message) {
        ui.message?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMessage()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = {
            AppTopBar(
                title = "Сервисы ИИ",
                subtitle = "Ключи хранятся только на этом устройстве",
                navigationIcon = { BackIconButton(onBack) },
                actions = {
                    IconButton(
                        onClick = vm::testAll,
                        enabled = providers.isNotEmpty() && !ui.testingAll && ui.testingId == null
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Проверить все сервисы")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { vm.openEditor(null) },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("Добавить") }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (providers.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.Hub,
                title = "Пока нет сервисов ИИ",
                subtitle = "Нажмите «Добавить» и укажите название, адрес сервиса и ключ доступа. Ключ выдаёт сам сервис в личном кабинете.",
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                flingBehavior = rememberSmoothFlingBehavior(),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = screenContentPadding(),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceM)
            ) {
                items(providers, key = { it.id }, contentType = { "provider" }) { p ->
                    Box(Modifier.fillMaxWidth().animateItem()) {
                        ProviderCard(
                            provider = p,
                            testing = ui.testingId == p.id || ui.testingAll,
                            onTest = { vm.test(p.id) },
                            onEdit = { vm.openEditor(p.id) },
                            onDelete = { vm.askDelete(p) }
                        )
                    }
                }
            }
        }
    }

    ui.editor?.let { editor ->
        ProviderEditorDialog(
            editor = editor,
            onName = vm::editName,
            onUrl = vm::editUrl,
            onKey = vm::editKey,
            onToggleKey = vm::toggleKeyVisible,
            onSave = vm::saveEditor,
            onDismiss = vm::closeEditor
        )
    }

    ui.deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = vm::cancelDelete,
            title = { Text("Удалить сервис ИИ?") },
            text = { Text("Сервис «${target.name}» будет удалён с этого устройства. Чаты останутся, но пока вы не добавите другой сервис, продолжить переписку не получится.") },
            confirmButton = { TextButton(onClick = vm::confirmDelete) { Text("Удалить", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = vm::cancelDelete) { Text("Отмена") } }
        )
    }
}
