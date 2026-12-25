package com.adesk.app.feature.home.component

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeTopBar(
    onOpenProviders: () -> Unit,
    onOpenPrompts: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenTerminal: () -> Unit,
    onShowHelp: () -> Unit,
    menuExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit
) {
    TopAppBar(
        title = { Text("AI Desk", style = MaterialTheme.typography.titleLarge) },
        actions = {
            IconButton(onClick = onShowHelp) {
                Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = "Как пользоваться")
            }
            Box {
                IconButton(onClick = { onMenuExpandedChange(true) }) {
                    Icon(Icons.Outlined.Menu, contentDescription = "Меню")
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { onMenuExpandedChange(false) }
                ) {
                    MenuEntry("Сервисы ИИ", Icons.Outlined.Hub) {
                        onMenuExpandedChange(false)
                        onOpenProviders()
                    }
                    MenuEntry("Инструкции для ИИ", Icons.Outlined.Description) {
                        onMenuExpandedChange(false)
                        onOpenPrompts()
                    }
                    MenuEntry("Терминал", Icons.Outlined.Terminal) {
                        onMenuExpandedChange(false)
                        onOpenTerminal()
                    }
                    MenuEntry("Архив старых чатов", Icons.Outlined.Inventory2) {
                        onMenuExpandedChange(false)
                        onOpenArchive()
                    }
                    MenuEntry("Темы", Icons.Outlined.Palette) {
                        onMenuExpandedChange(false)
                        onOpenThemes()
                    }
                    MenuEntry("Настройки", Icons.Outlined.Settings) {
                        onMenuExpandedChange(false)
                        onOpenSettings()
                    }
                    MenuEntry("Обновления", Icons.Outlined.SystemUpdateAlt) {
                        onMenuExpandedChange(false)
                        onOpenUpdate()
                    }
                    HorizontalDivider()
                    MenuEntry("Как пользоваться", Icons.AutoMirrored.Outlined.HelpOutline) {
                        onMenuExpandedChange(false)
                        onShowHelp()
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

@Composable
private fun MenuEntry(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick
    )
}
