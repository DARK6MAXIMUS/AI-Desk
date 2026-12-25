package com.adesk.app.feature.chat.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.feature.chat.ChatViewModel
import com.adesk.app.shared.domain.model.ChatEntity

@Composable
internal fun ChatBackgroundDialog(
    vm: ChatViewModel,
    chat: ChatEntity?,
    pickBackground: () -> Unit
) {
    AlertDialog(
        onDismissRequest = vm::closeBackgroundMenu,
        title = { Text("Фон чата") },
        text = {
            Column {
                Text(
                    "Можно выбрать картинку из галереи. Она сама обрежется под экран и не будет занимать много места.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(DesignTokens.spaceM))
                TextButton(
                    onClick = {
                        vm.closeBackgroundMenu()
                        pickBackground()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Выбрать картинку", modifier = Modifier.fillMaxWidth()) }
                if (chat?.backgroundUri != null) {
                    TextButton(onClick = vm::removeBackground, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Убрать картинку",
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = vm::closeBackgroundMenu) { Text("Закрыть") } }
    )
}

@Composable
internal fun EditMessageDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Изменить сообщение") },
        text = {
            Column {
                Text(
                    "После сохранения ИИ заново ответит на исправленный текст, а следующие сообщения будут удалены.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(DesignTokens.spaceS))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Текст сообщения") },
                    minLines = 3,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }, enabled = text.isNotBlank()) {
                Text("Сохранить и получить ответ")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
internal fun AgentCommandsDialog(
    commands: List<String>,
    onApprove: () -> Unit,
    onDeny: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDeny,
        title = { Text("ИИ предлагает выполнить команды") },
        text = {
            Column {
                Text(
                    "Безопасный режим: команды выполнятся в терминале приложения только после подтверждения. Права — обычные права приложения, без root.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(DesignTokens.spaceM))
                commands.forEach { command ->
                    Text(
                        text = "$ $command",
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(vertical = DesignTokens.spaceXs)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onApprove) { Text("Выполнить") }
        },
        dismissButton = {
            TextButton(onClick = onDeny) { Text("Отклонить", color = MaterialTheme.colorScheme.error) }
        }
    )
}
