package com.adesk.app.feature.providers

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
fun ProvidersScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as App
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
        topBar = {
            TopAppBar(
                title = { Text("Сервисы ИИ") },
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
                items(providers, key = { it.id }) { p ->
                    ProviderCard(
                        provider = p,
                        testing = ui.testingId == p.id,
                        onTest = { vm.test(p.id) },
                        onEdit = { vm.openEditor(p.id) },
                        onDelete = { vm.askDelete(p) }
                    )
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

@Composable
private fun ProviderCard(
    provider: ProviderUi,
    testing: Boolean,
    onTest: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(DesignTokens.radiusM)
    ) {
        Column(Modifier.padding(DesignTokens.spaceL)) {
            Text(provider.name, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(DesignTokens.spaceXs))
            Text(
                "Адрес: ${provider.baseUrl}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(DesignTokens.spaceS))
            Text(
                text = if (provider.hasKey) "Ключ доступа сохранён" else "Ключ доступа не указан",
                style = MaterialTheme.typography.labelLarge,
                color = if (provider.hasKey) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(DesignTokens.spaceXs))
            Text(
                text = if (provider.models.isEmpty()) "Модели: не загружены. Нажмите «Проверить связь»."
                else "Доступные модели (${provider.models.size}): " + provider.models.take(3).joinToString(", ") +
                        if (provider.models.size > 3) " и ещё ${provider.models.size - 3}" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(DesignTokens.spaceS))
            Row(
                modifier = Modifier.horizontalScroll(
                    rememberScrollState(),
                    flingBehavior = rememberSmoothFlingBehavior()
                ),
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)
            ) {
                TextButton(onClick = onTest, enabled = !testing) {
                    if (testing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Проверить связь")
                    }
                }
                TextButton(onClick = onEdit) { Text("Изменить") }
                TextButton(onClick = onDelete) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

@Composable
private fun ProviderEditorDialog(
    editor: ProviderEditor,
    onName: (String) -> Unit,
    onUrl: (String) -> Unit,
    onKey: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editor.id == null) "Новый сервис ИИ" else "Изменить сервис ИИ") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = editor.name,
                    onValueChange = onName,
                    label = { Text("Название (как вам удобно)") },
                    placeholder = { Text("Например: OpenAI") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(DesignTokens.spaceS))
                OutlinedTextField(
                    value = editor.baseUrl,
                    onValueChange = onUrl,
                    label = { Text("Адрес сервиса") },
                    placeholder = { Text("https://api.example.com/v1") },
                    supportingText = { Text("Обычно адрес заканчивается на /v1. Посмотрите его в личном кабинете сервиса.") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(DesignTokens.spaceS))
                OutlinedTextField(
                    value = editor.key,
                    onValueChange = onKey,
                    label = { Text(if (editor.id == null) "Ключ доступа (API-ключ)" else "Новый ключ доступа") },
                    supportingText = {
                        Text(
                            if (editor.id == null) "Ключ хранится только на этом устройстве."
                            else "Оставьте поле пустым, чтобы не менять сохранённый ключ."
                        )
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                editor.error?.let {
                    Spacer(Modifier.height(DesignTokens.spaceS))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}