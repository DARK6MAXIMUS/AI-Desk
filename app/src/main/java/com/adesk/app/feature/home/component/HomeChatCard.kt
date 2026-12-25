package com.adesk.app.feature.home.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adesk.app.core.design.component.Monogram
import com.adesk.app.core.design.component.pressPhysics
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.core.util.formatTokens
import com.adesk.app.shared.domain.model.ChatEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
internal fun HomeChatCard(
    chat: ChatEntity,
    tokenLimit: Long,
    selected: Boolean,
    onOpen: () -> Unit,
    onMenu: () -> Unit
) {
    val cardInteraction = remember(chat.id) { MutableInteractionSource() }
    val limit = (chat.tokenLimit?.toLong() ?: tokenLimit).coerceAtLeast(1L)
    val ratio = (chat.tokensTotal.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
    val nearLimit = ratio >= 0.9f
    Card(
        onClick = onOpen,
        interactionSource = cardInteraction,
        modifier = Modifier.pressPhysics(cardInteraction).testTag("chat_card"),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(DesignTokens.radiusM)
    ) {
        Column(Modifier.fillMaxWidth().padding(DesignTokens.spaceL)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Monogram(text = chat.title, fallback = "Ч")
                Spacer(Modifier.width(DesignTokens.spaceM))
                Column(Modifier.weight(1f)) {
                    Text(
                        chat.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (chat.isNote) {
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Bookmark,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "Заметка",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Модель: ${chat.model.ifBlank { "не выбрана" }} · ${formatActivity(chat.lastActivity)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onMenu) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "Меню чата")
                }
            }
            Spacer(Modifier.height(DesignTokens.spaceM))
            LinearProgressIndicator(
                progress = { ratio },
                strokeCap = StrokeCap.Round,
                color = if (nearLimit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(DesignTokens.spaceXs))
            Text(
                "Токенов: ${formatTokens(chat.tokensTotal)} из ${formatTokens(limit)}",
                style = MaterialTheme.typography.labelSmall,
                color = if (nearLimit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatActivity(timestamp: Long): String {
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = timestamp }
    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    return if (sameDay) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
    } else {
        SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(timestamp))
    }
}
