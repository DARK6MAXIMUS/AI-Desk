package com.adesk.app.feature.home.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.adesk.app.shared.domain.model.ChatEntity
import com.adesk.app.core.design.component.pressPhysics
import com.adesk.app.core.design.theme.DesignTokens

@Composable
internal fun HomeChatCard(
    chat: ChatEntity,
    onOpen: () -> Unit,
    onMenu: () -> Unit
) {
    val cardInteraction = remember(chat.id) { MutableInteractionSource() }
    Card(
        onClick = onOpen,
        interactionSource = cardInteraction,
        modifier = Modifier.pressPhysics(cardInteraction).testTag("chat_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(DesignTokens.radiusM)
    ) {
        Row(
            modifier = Modifier.padding(DesignTokens.spaceL),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(chat.title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(DesignTokens.spaceXs))
                Text(
                    "Модель ИИ: ${chat.model}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(DesignTokens.spaceXs))
                Text(
                    "Токенов: ${chat.tokensTotal} из 300 000",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onMenu) {
                Icon(Icons.Outlined.MoreVert, contentDescription = "Меню чата")
            }
        }
    }
}
