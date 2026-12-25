package com.adesk.app.core.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.adesk.app.core.design.theme.DesignTokens

/**
 * Центральная панель, когда чат не выбран или удалён.
 * Подсказывает жесты панелей и даёт быстрые переходы.
 */
@Composable
fun EmptyChatState(
    onOpenChats: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(DesignTokens.spaceXl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedAppLogo(Modifier.size(72.dp))
        Spacer(Modifier.height(DesignTokens.spaceL))
        Text("AI Desk", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(DesignTokens.spaceS))
        Text(
            "Выберите чат слева или создайте новый. Потяните вправо — список чатов, потяните влево — настройки.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(DesignTokens.spaceXl))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.spaceM, Alignment.CenterHorizontally)
        ) {
            OutlinedButton(onClick = onOpenChats) { Text("К списку чатов") }
            OutlinedButton(onClick = onOpenSettings) { Text("Настройки") }
        }
    }
}
