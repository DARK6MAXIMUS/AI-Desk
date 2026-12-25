package com.adesk.app.feature.home.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.adesk.app.core.design.component.FlushLayoutOnPopupDismiss
import com.adesk.app.core.design.component.rememberSmoothFlingBehavior
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.feature.home.ChatCreation
import com.adesk.app.shared.domain.model.ChatEntity
import com.adesk.app.shared.domain.model.ProviderEntity

@Composable
internal fun HomeChatMenuDialog(
    chat: ChatEntity,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onArchive: () -> Unit,
    onToggleNote: () -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(chat.title) },
        text = {
            Column {
                MenuAction("Переименовать", onRename)
                MenuAction(
                    if (chat.isNote) "Снять отметку «Заметка»" else "Пометить как заметку",
                    onToggleNote
                )
                MenuAction("Сделать копию", onDuplicate)
                MenuAction("Убрать в архив (скрыть из списка)", onArchive)
                TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Удалить навсегда",
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )
}

@Composable
private fun MenuAction(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
internal fun HomeRenameDialog(
    text: String,
    onTextChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Переименовать чат") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                label = { Text("Новое название") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
internal fun HomeDeleteDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Удалить чат навсегда?") },
        text = { Text("Чат «$title» и вся переписка будут удалены. Вернуть их будет нельзя.") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Удалить", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeCreateChatDialog(
    creation: ChatCreation,
    providers: List<ProviderEntity>,
    models: List<String>,
    onTitleChange: (String) -> Unit,
    onProviderChange: (Long) -> Unit,
    onModelQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onCreate: () -> Unit
) {
    var providerExpanded by remember { mutableStateOf(false) }
    FlushLayoutOnPopupDismiss(providerExpanded)
    val selectedProvider = providers.find { it.id == creation.providerId }
    val filtered = if (creation.modelQuery.isBlank()) {
        models
    } else {
        models.filter { it.contains(creation.modelQuery, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новый чат") },
        text = {
            Column {
                OutlinedTextField(
                    value = creation.title,
                    onValueChange = onTitleChange,
                    label = { Text("Название чата (необязательно)") },
                    placeholder = { Text("Например: Мои вопросы") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(DesignTokens.spaceS))
                ExposedDropdownMenuBox(
                    expanded = providerExpanded,
                    onExpandedChange = { providerExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedProvider?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Сервис ИИ") },
                        supportingText = {
                            Text(
                                if (providers.isEmpty()) {
                                    "Сервисов пока нет. Закройте окно и добавьте сервис в меню «Сервисы ИИ»."
                                } else {
                                    "Сервис, который будет отвечать на ваши вопросы."
                                }
                            )
                        },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = providerExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = providerExpanded,
                        onDismissRequest = { providerExpanded = false }
                    ) {
                        providers.forEach { provider ->
                            DropdownMenuItem(
                                text = { Text(provider.name) },
                                onClick = {
                                    onProviderChange(provider.id)
                                    providerExpanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(DesignTokens.spaceS))
                OutlinedTextField(
                    value = creation.modelQuery,
                    onValueChange = onModelQueryChange,
                    label = { Text("Модель ИИ") },
                    placeholder = { Text("Начните вводить название") },
                    supportingText = { Text("Выберите модель из списка ниже или введите название вручную.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(DesignTokens.spaceS))
                val modelsHint = when {
                    filtered.isEmpty() && creation.modelQuery.isBlank() ->
                        "Список моделей пуст. Нажмите «Проверить связь» в разделе «Сервисы ИИ» или введите название модели вручную."
                    filtered.isEmpty() ->
                        "Модель не найдена. Можно ввести название вручную и нажать «Создать чат»."
                    filtered.size > 50 ->
                        "Найдено ${filtered.size}, показаны первые 50. Уточните запрос."
                    else -> "Найдено моделей: ${filtered.size}"
                }
                Text(
                    modelsHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumn(
                    modifier = Modifier.height(200.dp),
                    flingBehavior = rememberSmoothFlingBehavior()
                ) {
                    items(filtered.take(50), key = { it }) { model ->
                        TextButton(
                            onClick = { onModelQueryChange(model) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                model,
                                modifier = Modifier.fillMaxWidth(),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                creation.error?.let {
                    Spacer(Modifier.height(DesignTokens.spaceS))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = { TextButton(onClick = onCreate) { Text("Создать чат") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}
