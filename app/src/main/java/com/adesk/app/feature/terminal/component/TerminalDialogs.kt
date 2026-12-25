package com.adesk.app.feature.terminal.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.feature.terminal.TerminalExtensionUi
import com.adesk.app.feature.terminal.TerminalUiState
import com.adesk.app.shared.domain.model.TerminalEntry

private const val FILTER_ALL = "all"
private const val FILTER_USER = "user"
private const val FILTER_AI = "ai"
private const val FILE_BUSY_ID = "file"

@Composable
internal fun TerminalJournalDialog(
    history: List<TerminalEntry>,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    var filter by remember { mutableStateOf(FILTER_ALL) }
    val visible = remember(history, filter) {
        when (filter) {
            FILTER_USER -> history.filter { it.source != "agent" }
            FILTER_AI -> history.filter { it.source == "agent" }
            else -> history
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Журнал команд") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    "Здесь видны команды, выполненные из приложения и агентом ИИ, с пометкой, как они разрешены.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(DesignTokens.spaceS))
                Row(horizontalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)) {
                    FilterChip(
                        selected = filter == FILTER_ALL,
                        onClick = { filter = FILTER_ALL },
                        label = { Text("Все") }
                    )
                    FilterChip(
                        selected = filter == FILTER_USER,
                        onClick = { filter = FILTER_USER },
                        label = { Text("Мои") }
                    )
                    FilterChip(
                        selected = filter == FILTER_AI,
                        onClick = { filter = FILTER_AI },
                        label = { Text("ИИ") }
                    )
                }
                Spacer(Modifier.height(DesignTokens.spaceS))
                if (visible.isEmpty()) {
                    Text(
                        "Журнал пуст.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = DesignTokens.spaceL)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)
                    ) {
                        items(visible.asReversed(), key = { it.id }) { entry ->
                            TerminalEntryCard(entry)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } },
        dismissButton = {
            TextButton(onClick = onClear, enabled = history.isNotEmpty()) { Text("Очистить") }
        }
    )
}

@Composable
internal fun TerminalExtensionsDialog(
    ui: TerminalUiState,
    onRefresh: () -> Unit,
    onInstall: (String) -> Unit,
    onRemove: (String) -> Unit,
    onInstallFile: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Расширения терминала") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    "Каталог расширений AI Desk. Команды запускаются в терминале; агент ИИ тоже может ставить пакеты через pkg install. " +
                        "Свой файл (.zip с manifest.json или .sh) проверяется на размер, кодировку UTF-8, безопасные пути и синтаксис sh -n.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onInstallFile,
                        enabled = ui.extensionsBusyId == null
                    ) { Text("Установить из файла (.zip или .sh)") }
                    if (ui.extensionsBusyId == FILE_BUSY_ID) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                }
                ui.extensionsError?.let {
                    Spacer(Modifier.height(DesignTokens.spaceXs))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(DesignTokens.spaceS))
                when {
                    ui.extensionsLoading -> Box(
                        Modifier.fillMaxWidth().padding(DesignTokens.spaceXl),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator() }
                    ui.extensions.isEmpty() -> Text(
                        "Каталог пуст или недоступен. Нажмите «Обновить каталог».",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    else -> LazyColumn(
                        modifier = Modifier.heightIn(max = 400.dp),
                        verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceM)
                    ) {
                        items(ui.extensions, key = { it.id }) { ext ->
                            ExtensionRow(
                                ext = ext,
                                busy = ui.extensionsBusyId == ext.id,
                                enabled = ui.extensionsBusyId == null,
                                onInstall = { onInstall(ext.id) },
                                onRemove = { onRemove(ext.id) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onRefresh, enabled = !ui.extensionsLoading) { Text("Обновить каталог") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )
}

@Composable
private fun ExtensionRow(
    ext: TerminalExtensionUi,
    busy: Boolean,
    enabled: Boolean,
    onInstall: () -> Unit,
    onRemove: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${ext.name} · ${ext.version}",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f)
            )
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else if (ext.installed) {
                TextButton(onClick = onRemove, enabled = enabled) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            } else {
                TextButton(onClick = onInstall, enabled = enabled) { Text("Установить") }
            }
        }
        Text(
            "${ext.id} · команды: ${ext.commands.joinToString(", ")}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        if (ext.description.isNotBlank()) {
            Spacer(Modifier.height(DesignTokens.spaceXs))
            Text(
                ext.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
