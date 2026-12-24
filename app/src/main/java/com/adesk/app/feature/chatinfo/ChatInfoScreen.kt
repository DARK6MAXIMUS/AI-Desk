package com.adesk.app.feature.chatinfo

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.App
import com.adesk.app.shared.domain.usecase.ExportFile
import com.adesk.app.shared.domain.usecase.ExportFormat
import com.adesk.app.shared.domain.usecase.SendMessageUseCase
import com.adesk.app.core.design.component.rememberSmoothFlingBehavior
import com.adesk.app.core.design.component.screenHorizontalPadding
import com.adesk.app.core.design.theme.DesignTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatInfoScreen(
    chatId: Long,
    onBack: () -> Unit,
    onOpenChat: (Long) -> Unit
) {
    val app = LocalContext.current.applicationContext as App
    val context = LocalContext.current
    val c = app.container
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
        if (ui.isLoading) {
            Column(
                Modifier.fillMaxSize().padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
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
                InfoCard("Название чата") {
                    OutlinedTextField(
                        value = ui.nameDraft,
                        onValueChange = vm::editName,
                        label = { Text("Название чата") },
                        singleLine = true,
                        isError = ui.nameError != null,
                        supportingText = {
                            Text(ui.nameError ?: "Символов: ${ui.nameDraft.length} из ${ChatInfoViewModel.MAX_NAME}")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(onClick = vm::saveName) { Text("Сохранить название") }
                }
                InfoCard("Сервис и модель") {
                    InfoRow("Сервис ИИ", ui.providerName.ifBlank { "не выбран" })
                    InfoRow("Модель ИИ", ui.model.ifBlank { "не выбрана" })
                    InfoRow("Инструкция для ИИ", ui.promptTitle.ifBlank { "не выбрана" })
                }
                InfoCard("Статистика чата") {
                    InfoRow("Использовано токенов", "${ui.tokensTotal} из ${SendMessageUseCase.TOKEN_LIMIT}")
                    LinearProgressIndicator(
                        progress = { (ui.tokensTotal.toFloat() / SendMessageUseCase.TOKEN_LIMIT).coerceIn(0f, 1f) },
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(DesignTokens.spaceXs))
                    Text(
                        "Токены — единица измерения текста. Когда лимит закончится, создайте новый чат.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(DesignTokens.spaceS))
                    InfoRow("Ваших сообщений", ui.userCount.toString())
                    InfoRow("Ответов ИИ", ui.assistantCount.toString())
                    InfoRow(
                        "Чат создан",
                        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(ui.createdAt))
                    )
                }
                InfoCard("Что можно сделать") {
                    TextButton(onClick = { vm.duplicate(onOpenChat) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Сделать копию чата", modifier = Modifier.fillMaxWidth())
                    }
                    TextButton(
                        onClick = {
                            vm.export(ExportFormat.MD) { file ->
                                pendingExport = file
                                mdLauncher.launch(file.fileName)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Сохранить как Markdown (.md)", modifier = Modifier.fillMaxWidth()) }
                    TextButton(
                        onClick = {
                            vm.export(ExportFormat.TXT) { file ->
                                pendingExport = file
                                txtLauncher.launch(file.fileName)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Сохранить как текст (.txt)", modifier = Modifier.fillMaxWidth()) }
                    TextButton(onClick = vm::archive, modifier = Modifier.fillMaxWidth()) {
                        Text("Убрать в архив (скрыть из списка)", modifier = Modifier.fillMaxWidth())
                    }
                    TextButton(onClick = vm::askDelete, modifier = Modifier.fillMaxWidth()) {
                        Text("Удалить чат навсегда", modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (ui.confirmDelete) {
        AlertDialog(
            onDismissRequest = vm::cancelDelete,
            title = { Text("Удалить чат навсегда?") },
            text = { Text("Чат «${ui.nameDraft}» и вся переписка будут удалены. Вернуть их будет нельзя.") },
            confirmButton = { TextButton(onClick = vm::confirmDelete) { Text("Удалить", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = vm::cancelDelete) { Text("Отмена") } }
        )
    }
}

@Composable
private fun InfoCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(DesignTokens.radiusM),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(DesignTokens.spaceL)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(DesignTokens.spaceS))
            content()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(Modifier.padding(vertical = DesignTokens.spaceXs)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}