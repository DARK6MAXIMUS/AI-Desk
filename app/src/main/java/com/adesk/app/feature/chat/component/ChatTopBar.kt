package com.adesk.app.feature.chat.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.adesk.app.core.design.component.AppSearchField
import com.adesk.app.core.design.component.AppTopBar
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.core.util.formatTokens
import com.adesk.app.feature.chat.ChatUiState
import com.adesk.app.feature.chat.ChatViewModel

@Composable
internal fun ChatTopBar(
    ui: ChatUiState,
    title: String,
    tokens: Long,
    tokenLimit: Long,
    isNote: Boolean,
    onOpenChatList: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInfo: () -> Unit,
    onOpenTerminal: () -> Unit,
    vm: ChatViewModel
) {
    if (ui.searchActive) {
        AppTopBar(
            title = "",
            titleContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppSearchField(
                        value = ui.searchQuery,
                        onValueChange = vm::onSearchQuery,
                        placeholder = "Поиск по сообщениям",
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
            }
        )
    } else {
        AppTopBar(
            title = title,
            subtitle = (if (isNote) "Заметка · " else "") +
                "Токенов: ${formatTokens(tokens)} из ${formatTokens(tokenLimit)}",
            onTitleClick = onOpenInfo,
            navigationIcon = {
                IconButton(onClick = onOpenChatList) {
                    Icon(Icons.Outlined.Forum, contentDescription = "Список чатов")
                }
            },
            actions = {
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Настройки")
                }
                Box {
                    IconButton(onClick = vm::openTopMenu) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = "Меню чата")
                    }
                    DropdownMenu(expanded = ui.showTopMenu, onDismissRequest = vm::closeTopMenu) {
                        DropdownMenuItem(
                            text = { Text("Найти в переписке") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            onClick = {
                                vm.closeTopMenu()
                                vm.openSearch()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Информация о чате") },
                            onClick = {
                                vm.closeTopMenu()
                                onOpenInfo()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Фон чата") },
                            leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) },
                            onClick = {
                                vm.closeTopMenu()
                                vm.openBackgroundMenu()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isNote) "Снять отметку «Заметка»" else "Пометить как заметку") },
                            leadingIcon = { Icon(Icons.Outlined.Bookmark, contentDescription = null) },
                            onClick = {
                                vm.closeTopMenu()
                                vm.toggleNote()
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
            }
        )
    }
}
