package com.adesk.app.feature.chatinfo

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.App
import com.adesk.app.core.design.component.rememberSmoothFlingBehavior
import com.adesk.app.core.design.component.screenHorizontalPadding
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.feature.chatinfo.component.ChatActionsCard
import com.adesk.app.feature.chatinfo.component.ChatFactsCard
import com.adesk.app.feature.chatinfo.component.ChatHeroCard
import com.adesk.app.feature.chatinfo.component.TokenUsageCard
import com.adesk.app.shared.domain.usecase.ExportFile
import com.adesk.app.shared.domain.usecase.ExportFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatInfoScreen(
    chatId: Long,
    onBack: () -> Unit,
    onOpenChat: (Long) -> Unit
) {
    val app = LocalContext.current.applicationContext as App
    val context = LocalContext.current
    val vm: ChatInfoViewModel = viewModel(
        key = "chatinfo_$chatId",
        factory = ChatInfoViewModel.factory(chatId)
    )
    val ui by vm.ui.collectAsStateWithLifecycle()
    val horizontalPadding = screenHorizontalPadding()
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingExport by remember { mutableStateOf<ExportFile?>(null) }
    val exportScope = rememberCoroutineScope()
    fun writeExport(uri: Uri?, file: ExportFile?) {
        if (uri == null || file == null) return
        exportScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = context.contentResolver.openOutputStream(uri) ?: error("Нет потока")
                    stream.use { it.write(file.content.toByteArray(Charsets.UTF_8)) }
                }.isSuccess
            }
            if (ok) vm.notifyExported() else vm.notifyExportFailed()
        }
    }
    val mdLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        val file = pendingExport
        pendingExport = null
        writeExport(uri, file)
    }
    val txtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val file = pendingExport
        pendingExport = null
        writeExport(uri, file)
    }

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
                TokenUsageCard(ui = ui)
                ChatFactsCard(ui = ui)
                ChatActionsCard(
                    onDuplicate = { vm.duplicate(onOpenChat) },
                    onExportMd = {
                        vm.export(ExportFormat.MD) { file ->
                            pendingExport = file
                            mdLauncher.launch(file.fileName)
                        }
                    },
                    onExportTxt = {
                        vm.export(ExportFormat.TXT) { file ->
                            pendingExport = file
                            txtLauncher.launch(file.fileName)
                        }
                    },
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
