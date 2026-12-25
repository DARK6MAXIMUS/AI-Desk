package com.adesk.app.feature.home.component

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.feature.home.HomeUiMapper

@Composable
internal fun HomeSearchPanel(
    query: String,
    onQueryChange: (String) -> Unit,
    chatsCount: Int,
    onOpenTerminal: () -> Unit,
    onOpenProviders: () -> Unit,
    onOpenPrompts: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenThemes: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Поиск по названию и сообщениям") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = if (query.isNotBlank()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Очистить поиск")
                    }
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(DesignTokens.radiusM),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DesignTokens.spaceL, vertical = DesignTokens.spaceS)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = DesignTokens.spaceL),
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)
        ) {
            AssistChip(
                onClick = onOpenTerminal,
                label = { Text("Терминал") },
                leadingIcon = { Icon(Icons.Outlined.Terminal, contentDescription = null) }
            )
            AssistChip(
                onClick = onOpenProviders,
                label = { Text("Сервисы ИИ") },
                leadingIcon = { Icon(Icons.Outlined.Hub, contentDescription = null) }
            )
            AssistChip(
                onClick = onOpenPrompts,
                label = { Text("Инструкции") },
                leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) }
            )
            AssistChip(
                onClick = onOpenArchive,
                label = { Text("Архив") },
                leadingIcon = { Icon(Icons.Outlined.Inventory2, contentDescription = null) }
            )
            AssistChip(
                onClick = onOpenThemes,
                label = { Text("Темы") },
                leadingIcon = { Icon(Icons.Outlined.Palette, contentDescription = null) }
            )
        }
        if (chatsCount > 0) {
            Text(
                HomeUiMapper.chatCountLabel(chatsCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = DesignTokens.spaceL, vertical = DesignTokens.spaceXs)
            )
        }
    }
}
