package com.adesk.app.feature.ssh

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.core.design.component.AppTopBar
import com.adesk.app.core.design.component.BackIconButton
import com.adesk.app.core.design.component.LocalAppMessenger
import com.adesk.app.core.design.component.rememberSmoothFlingBehavior
import com.adesk.app.core.design.component.screenContentPadding
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.shared.domain.model.SshHostKey

@Composable
fun SshScreen(onBack: () -> Unit) {
    val vm: SshViewModel = viewModel(factory = SshViewModel.factory())
    val ui by vm.ui.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val messenger = LocalAppMessenger.current
    val keyPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importIdentity(uri)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = {
            AppTopBar(
                title = "SSH-клиент",
                subtitle = "Команды на удалённом хосте, JSch, без root",
                navigationIcon = { BackIconButton(onBack) },
                actions = {
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(ui.output))
                            messenger("Вывод SSH скопирован")
                        },
                        enabled = ui.output.isNotBlank()
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Скопировать вывод")
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(padding),
            contentPadding = screenContentPadding(),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceM),
            flingBehavior = rememberSmoothFlingBehavior()
        ) {
            item(key = "form") {
                SshForm(ui = ui, vm = vm, onPickKey = { keyPicker.launch(arrayOf("*/*")) })
            }
            ui.error?.let { error ->
                item(key = "error") {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (ui.output.isNotBlank()) {
                item(key = "output") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        shape = RoundedCornerShape(DesignTokens.radiusM)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(DesignTokens.spaceL)) {
                            Text("Вывод", style = MaterialTheme.typography.titleMedium)
                            SelectionContainer {
                                Text(
                                    text = ui.output,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(top = DesignTokens.spaceS)
                                )
                            }
                        }
                    }
                }
            }
            item(key = "info") {
                Text(
                    "Пароль SSH не сохраняется и не пишется в журнал. Приватный ключ хранится только на устройстве " +
                        "в filesDir/terminal/ssh/id_key. При первом подключении приложение покажет отпечаток ключа хоста — " +
                        "сверьте его с администратором сервера; изменившийся ключ блокируется. " +
                        "В терминале и агенту доступна команда ssh user@host \"команда\" только с импортированным ключом.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    ui.pendingHostKey?.let { key ->
        HostKeyDialog(key = key, onAccept = vm::trustAndRetry, onDismiss = vm::cancelHostKey)
    }
}

@Composable
private fun SshForm(ui: SshUiState, vm: SshViewModel, onPickKey: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(DesignTokens.radiusM)
    ) {
        Column(Modifier.fillMaxWidth().padding(DesignTokens.spaceL), verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)) {
            Row(horizontalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)) {
                OutlinedTextField(
                    value = ui.host,
                    onValueChange = vm::editHost,
                    label = { Text("Хост") },
                    placeholder = { Text("192.168.1.10") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ui.port,
                    onValueChange = vm::editPort,
                    label = { Text("Порт") },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(96.dp)
                )
            }
            OutlinedTextField(
                value = ui.user,
                onValueChange = vm::editUser,
                label = { Text("Пользователь") },
                placeholder = { Text("root") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)) {
                FilterChip(
                    selected = ui.authMode == SshAuthMode.PASSWORD,
                    onClick = { vm.setAuthMode(SshAuthMode.PASSWORD) },
                    label = { Text("Пароль") }
                )
                FilterChip(
                    selected = ui.authMode == SshAuthMode.KEY,
                    onClick = { vm.setAuthMode(SshAuthMode.KEY) },
                    label = { Text("Ключ") }
                )
            }
            if (ui.authMode == SshAuthMode.PASSWORD) {
                OutlinedTextField(
                    value = ui.password,
                    onValueChange = vm::editPassword,
                    label = { Text("Пароль SSH") },
                    singleLine = true,
                    visualTransformation = if (ui.passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = vm::togglePasswordVisible) {
                            Icon(
                                if (ui.passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (ui.passwordVisible) "Скрыть пароль" else "Показать пароль"
                            )
                        }
                    },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    if (ui.hasIdentity) {
                        "Ключ импортирован: ${ui.importedIdentity ?: "id_key"}"
                    } else {
                        "Ключ не импортирован"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (ui.hasIdentity) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = onPickKey) { Text("Импортировать ключ (.pem / OpenSSH)") }
                OutlinedTextField(
                    value = ui.passphrase,
                    onValueChange = vm::editPassphrase,
                    label = { Text("Парольная фраза ключа (если есть)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = ui.command,
                onValueChange = vm::editCommand,
                label = { Text("Команда на сервере") },
                placeholder = { Text("uname -a") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)) {
                Button(onClick = vm::run, enabled = !ui.isRunning) { Text("Выполнить") }
                if (ui.isRunning) CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            }
        }
    }
}

@Composable
private fun HostKeyDialog(key: SshHostKey, onAccept: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Подтвердите ключ хоста SSH") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceXs)) {
                Text("Хост: ${key.host}:${key.port}")
                Text("Тип ключа: ${key.keyType}")
                Text(
                    "Отпечаток SHA-256:\n${key.fingerprint}",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Сверьте отпечаток с администратором сервера. Принять ключ и выполнить команду?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { TextButton(onClick = onAccept) { Text("Принять и выполнить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}
