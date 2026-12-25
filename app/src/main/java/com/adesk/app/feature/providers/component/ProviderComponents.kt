package com.adesk.app.feature.providers.component

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adesk.app.core.design.component.rememberSmoothFlingBehavior
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.feature.providers.ProviderEditor
import com.adesk.app.feature.providers.ProviderUi

@Composable
internal fun ProviderCard(
    provider: ProviderUi,
    testing: Boolean,
    onTest: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(DesignTokens.radiusM)
    ) {
        Column(Modifier.fillMaxWidth().padding(DesignTokens.spaceL)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        provider.name.trim().take(1).uppercase().ifBlank { "И" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(DesignTokens.spaceM))
                Column(Modifier.weight(1f)) {
                    Text(
                        provider.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        provider.baseUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(DesignTokens.spaceS))
                Text(
                    text = if (provider.hasKey) "ключ есть" else "нет ключа",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (provider.hasKey) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(DesignTokens.spaceM))
            Text(
                text = if (provider.models.isEmpty()) "Модели ещё не загружены — нажмите «Проверить связь»."
                else "Моделей: ${provider.models.size}. " + provider.models.take(3).joinToString(", ") +
                        if (provider.models.size > 3) " и ещё ${provider.models.size - 3}" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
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
internal fun ProviderEditorDialog(
    editor: ProviderEditor,
    onName: (String) -> Unit,
    onUrl: (String) -> Unit,
    onKey: (String) -> Unit,
    onToggleKey: () -> Unit,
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
                    visualTransformation = if (editor.keyVisible) VisualTransformation.None
                    else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = onToggleKey) {
                            Icon(
                                if (editor.keyVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (editor.keyVisible) "Скрыть ключ" else "Показать ключ"
                            )
                        }
                    },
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
