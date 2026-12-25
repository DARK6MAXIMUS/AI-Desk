package com.adesk.app.feature.chatinfo.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.shared.domain.model.PromptEntity
import com.adesk.app.shared.domain.model.ProviderEntity

@Composable
internal fun ProviderPickerDialog(
    providers: List<ProviderEntity>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Сервис ИИ для чата") },
        text = {
            if (providers.isEmpty()) {
                Text("Нет подключённых сервисов. Добавьте сервис в разделе «Сервисы ИИ».")
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
                    items(providers, key = { it.id }) { provider ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(provider.id) }
                                .padding(vertical = DesignTokens.spaceS)
                        ) {
                            Text(
                                provider.name + if (provider.id == selectedId) " · выбран" else "",
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (provider.id == selectedId) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Text(
                                provider.baseUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )
}

@Composable
internal fun ModelPickerDialog(
    models: List<String>,
    selectedModel: String,
    draft: String,
    onDraftChange: (String) -> Unit,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Модель ИИ для чата") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    label = { Text("Название модели") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = { onSelect(draft) }, enabled = draft.isNotBlank()) {
                    Text("Использовать эту модель")
                }
                if (models.isNotEmpty()) {
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 280.dp)) {
                        items(models, key = { it }) { model ->
                            Text(
                                text = model + if (model == selectedModel) " · выбрана" else "",
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (model == selectedModel) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(model) }
                                    .padding(vertical = DesignTokens.spaceS)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )
}

@Composable
internal fun PromptPickerDialog(
    prompts: List<PromptEntity>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Инструкция для ИИ") },
        text = {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
                item(key = "default") {
                    Text(
                        "Активная по умолчанию" + if (selectedId == null) " · выбрана" else "",
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (selectedId == null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(null) }
                            .padding(vertical = DesignTokens.spaceS)
                    )
                }
                items(prompts, key = { it.id }) { prompt ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(prompt.id) }
                            .padding(vertical = DesignTokens.spaceS)
                    ) {
                        Text(
                            prompt.title + if (prompt.id == selectedId) " · выбрана" else "",
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (prompt.id == selectedId) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        Text(
                            prompt.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )
}
