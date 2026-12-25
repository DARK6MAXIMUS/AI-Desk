package com.adesk.app.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.adesk.app.core.design.component.AppSearchField
import com.adesk.app.core.design.component.pressPhysics
import com.adesk.app.core.design.component.rememberSmoothFlingBehavior
import com.adesk.app.core.design.component.screenContentPadding
import com.adesk.app.core.design.theme.DesignTokens

@Composable
internal fun SettingsCategoryList(onSelect: (SettingsCategory) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val normalized = query.trim().lowercase()
    val categories = SettingsCategory.values().filter { category ->
        normalized.isBlank() || category.title.lowercase().contains(normalized) ||
            category.subtitle.lowercase().contains(normalized) || category.keywords.contains(normalized)
    }
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceM),
        flingBehavior = rememberSmoothFlingBehavior()
    ) {
        item(key = "search") {
            AppSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Поиск по настройкам",
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (categories.isEmpty()) {
            item(key = "empty") {
                Text(
                    "Ничего не найдено. Попробуйте другое слово: тема, токены, терминал, ssh, архив.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(categories, key = { it.id }, contentType = { "settings_category" }) { category ->
                SettingsCategoryCard(category = category, onClick = { onSelect(category) }, modifier = Modifier.animateItem())
            }
        }
    }
}

@Composable
private fun SettingsCategoryCard(
    category: SettingsCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Card(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier.fillMaxWidth().pressPhysics(interaction),
        shape = RoundedCornerShape(DesignTokens.radiusM),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(DesignTokens.spaceL),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsCategoryIcon(category.icon)
            Spacer(Modifier.width(DesignTokens.spaceM))
            Column(Modifier.weight(1f)) {
                Text(category.title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.size(2.dp))
                Text(
                    category.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsCategoryIcon(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
    }
}
