package com.adesk.app.feature.chatinfo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.core.design.component.rememberSmoothFlingBehavior
import com.adesk.app.core.design.component.screenHorizontalPadding
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.feature.chatinfo.component.ChatActionsCard
import com.adesk.app.feature.chatinfo.component.ChatFactsCard
import com.adesk.app.feature.chatinfo.component.ChatHeroCard
import com.adesk.app.feature.chatinfo.component.TokenUsageCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatInfoScreen(
    chatId: Long,
    onBack: () -> Unit,
    onOpenChat: (Long) -> Unit
) {
    val vm: ChatInfoViewModel = viewModel(
        key = "chatinfo_$chatId",
        factory = ChatInfoViewModel.factory(chatId)
    )
    val ui by vm.ui.collectAsStateWithLifecycle()
    val horizontalPadding = screenHorizontalPadding()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(ui.message) {
        ui.message?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMessage()
        }
    }
    LaunchedEffect(ui.finished) {
        if (ui.finished) onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("О чате", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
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
        if (ui.isLoading) {
            Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState(), flingBehavior = rememberSmoothFlingBehavior())
                    .padding(horizontal = horizontalPadding, vertical = DesignTokens.spaceL),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceM)
            ) {
                ChatHeroCard(ui = ui, onEditName = vm::editName, onSaveName = vm::saveName)
                TokenUsageCard(
                    ui = ui,
                    onLimitChange = vm::editLimit,
                    onSaveLimit = vm::saveLimit,
                    onResetLimit = vm::resetLimit
                )
                ChatFactsCard(ui = ui)
                ChatActionsCard(
                    onDuplicate = { vm.duplicate(onOpenChat) },
                    onArchive = vm::archive,
                    onDelete = vm::askDelete
                )
            }
        }
    }

    if (ui.confirmDelete) {
        AlertDialog(
            onDismissRequest = vm::cancelDelete,
            title = { Text("Удалить чат навсегда?") },
            text = { Text("Чат «${ui.nameDraft}» и вся переписка будут удалены. Вернуть их будет нельзя.") },
            confirmButton = {
                TextButton(onClick = vm::confirmDelete) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = vm::cancelDelete) { Text("Отмена") } }
        )
    }
}
