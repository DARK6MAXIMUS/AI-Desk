package com.adesk.app.feature.chat.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.core.util.formatTokens
import com.adesk.app.feature.chat.ChatUiState
import com.adesk.app.feature.chat.ChatViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatTopBar(
    ui: ChatUiState,
    title: String,
    tokens: Long,
    tokenLimit: Long,
    onBack: () -> Unit,
    onOpenInfo: () -> Unit,
    onOpenTerminal: () -> Unit,
    vm: ChatViewModel
) {
    val colors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface
    )
    if (ui.searchActive) {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = ui.searchQuery,
                        onValueChange = vm::onSearchQuery,
                        placeholder = { Text("Поиск по сообщениям") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        if (ui.searchMatches.isEmpty()) "0/0" else "${ui.searchIndex + 1}/${ui.searchMatches.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = DesignTokens.spaceS)
                    )
                    IconButton(onClick = vm::prevMatch, enabled = ui.searchMatches.isNotEmpty()) {
                        Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Предыдущее совпадение")
                    }
                    IconButton(onClick = vm::nextMatch, enabled = ui.searchMatches.isNotEmpty()) {
                        Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Следующее совпадение")
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = vm::closeSearch) {
                    Icon(Icons.Outlined.Close, contentDescription = "Закрыть поиск")
                }
            },
            colors = colors
        )
    } else {
        TopAppBar(
            title = {
                Column {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        modifier = Modifier.clickable { onOpenInfo() }
                    )
                    Text(
                        "Токенов: ${formatTokens(tokens)} из ${formatTokens(tokenLimit)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                }
            },
            actions = {
                IconButton(onClick = vm::openBackgroundMenu) {
                    Icon(Icons.Outlined.Image, contentDescription = "Фон чата")
                }
                Box {
                    IconButton(onClick = vm::openTopMenu) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = "Меню чата")
                    }
                    DropdownMenu(expanded = ui.showTopMenu, onDismissRequest = vm::closeTopMenu) {
                        DropdownMenuItem(text = { Text("Найти в переписке") }, onClick = vm::openSearch)
                        DropdownMenuItem(
                            text = { Text("Информация о чате") },
                            onClick = {
                                vm.closeTopMenu()
                                onOpenInfo()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Терминал") },
                            leadingIcon = { Icon(Icons.Outlined.Terminal, contentDescription = null) },
                            onClick = {
                                vm.closeTopMenu()
                                onOpenTerminal()
                            }
                        )
                    }
                }
            },
            colors = colors
        )
    }
}
