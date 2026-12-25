package com.adesk.app.feature.chat.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.shared.domain.model.AttachmentMeta

/**
 * Плашка вложения внутри InputDock: reading | ready | sending | error.
 * Имя — одна строка с ellipsis, ширина ограничена родителем, крестик 48 dp.
 */
@Composable
fun AttachmentChip(
    attachment: AttachmentMeta,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(DesignTokens.radiusM),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = DesignTokens.spaceXs)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = DesignTokens.chipHeight)
                .padding(horizontal = DesignTokens.spaceM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (attachment.status) {
                "reading" -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                "error" -> Icon(
                    Icons.Outlined.ErrorOutline,
                    contentDescription = "Ошибка при чтении файла",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(DesignTokens.iconSizeM)
                )
                else -> Icon(
                    when {
                        attachment.name.endsWith(".md", true) || attachment.name.endsWith(".markdown", true) ->
                            Icons.AutoMirrored.Outlined.Article
                        attachment.name.endsWith(".png", true) || attachment.name.endsWith(".jpg", true) ||
                            attachment.name.endsWith(".jpeg", true) || attachment.name.endsWith(".webp", true) ->
                            Icons.Outlined.Image
                        else -> Icons.Outlined.Description
                    },
                    contentDescription = "Файл вложения",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(DesignTokens.iconSizeM)
                )
            }
            Spacer(Modifier.width(DesignTokens.spaceM))
            Column(Modifier.weight(1f)) {
                Text(
                    text = attachment.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val caption = when (attachment.status) {
                    "reading" -> "Читаем файл…"
                    "sending" -> "Отправляем…"
                    "error" -> attachment.errorText ?: "Не удалось прочитать"
                    else -> if (attachment.tokensEst > 0) {
                        "≈${attachment.tokensEst} токенов, ${formatSize(attachment.sizeBytes)}"
                    } else {
                        formatSize(attachment.sizeBytes)
                    }
                }
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (attachment.status == "error") {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            when (attachment.status) {
                "error" -> {
                    TextButton(onClick = onRetry) { Text("Попробовать снова") }
                    TextButton(onClick = onRemove) { Text("Убрать файл", color = MaterialTheme.colorScheme.error) }
                }
                "reading" -> IconButton(
                    onClick = onCancel,
                    modifier = Modifier.size(DesignTokens.buttonHeight)
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Отменить чтение", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(DesignTokens.buttonHeight)
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Убрать файл", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes <= 0 -> "—"
    bytes < 1024 -> "$bytes Б"
    bytes < 1024 * 1024 -> "${bytes / 1024} КБ"
    else -> "${bytes / (1024 * 1024)} МБ"
}
