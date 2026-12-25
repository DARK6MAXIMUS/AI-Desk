package com.adesk.app.feature.chat.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.adesk.app.core.datastore.BubbleStyle
import com.adesk.app.core.design.component.FogAnimation
import com.adesk.app.core.design.component.MarkdownContent
import com.adesk.app.core.design.component.MessageContextMenu
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.core.design.theme.LocalAppSettings
import com.adesk.app.shared.domain.model.MessageEntity

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageBubble(
    message: MessageEntity,
    onRetry: () -> Unit,
    menuExpanded: Boolean,
    menuAnchor: Offset,
    onLongClick: (Offset) -> Unit,
    onTap: () -> Unit,
    onMenuDismiss: () -> Unit,
    highlightQuery: String = "",
    canEdit: Boolean = false,
    onEdit: () -> Unit = {}
) {
    val isUser = message.role == "user"
    val haptic = LocalHapticFeedback.current
    val appSettings = LocalAppSettings.current
    val markColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)
    val pointer = remember { PointerHolder() }

    if (message.role == "terminal") {
        TerminalResultCard(message)
        return
    }

    val clickModifier = Modifier
        .onGloballyPositioned { coordinates ->
            pointer.origin = coordinates.localToWindow(Offset.Zero)
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                pointer.down = down.position
            }
        }
        .combinedClickable(
            onClick = onTap,
            onLongClick = if (canEdit) {
                {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick(pointer.origin + pointer.down)
                }
            } else {
                null
            }
        )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        if (isUser) {
            val outlined = appSettings.bubbleStyle == BubbleStyle.OUTLINED
            val containerColor = if (outlined) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
            } else {
                MaterialTheme.colorScheme.primary
            }
            val border = if (outlined) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
            val textColor = if (outlined) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
            val radius = appSettings.bubbleRadiusDp.coerceIn(4f, 28f).dp
            val bubbleWidth = appSettings.bubbleWidth.coerceIn(0.6f, 1f)
            Surface(
                color = containerColor,
                border = border,
                shape = RoundedCornerShape(radius),
                tonalElevation = 1.dp,
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth(bubbleWidth)
                    .then(clickModifier)
            ) {
                Column(Modifier.padding(DesignTokens.spaceM)) {
                    MarkdownContent(
                        text = message.content,
                        textColor = textColor,
                        query = highlightQuery,
                        markColor = markColor,
                        selecting = false
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(clickModifier)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = DesignTokens.spaceXs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    )
                    Spacer(Modifier.width(DesignTokens.spaceS))
                    Text(
                        message.model ?: "ИИ",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    val total = message.tokensIn + message.tokensOut
                    if (total > 0) {
                        Text(
                            (if (message.isEstimated) "≈" else "") + "$total токенов",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                when (message.status) {
                    "sending" -> Column {
                        if (message.content.isNotBlank()) {
                            MarkdownContent(
                                text = message.content,
                                textColor = MaterialTheme.colorScheme.onSurface,
                                query = highlightQuery,
                                markColor = markColor,
                                selecting = false,
                                streaming = true
                            )
                            Spacer(Modifier.height(DesignTokens.spaceS))
                        }
                        FogAnimation(Modifier.fillMaxWidth())
                        Text(
                            if (message.content.isBlank()) "ИИ готовит ответ…" else "ИИ печатает…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    "error" -> Column {
                        if (message.content.isNotBlank()) {
                            MarkdownContent(
                                text = message.content,
                                textColor = MaterialTheme.colorScheme.onSurface,
                                query = highlightQuery,
                                markColor = markColor,
                                selecting = false
                            )
                            Spacer(Modifier.height(DesignTokens.spaceS))
                        }
                        Text(
                            message.errorText ?: "Не удалось получить ответ",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        TextButton(onClick = onRetry) { Text("Попробовать снова") }
                    }
                    "cancelled" -> Column {
                        if (message.content.isNotBlank()) {
                            MarkdownContent(
                                text = message.content,
                                textColor = MaterialTheme.colorScheme.onSurface,
                                query = highlightQuery,
                                markColor = markColor,
                                selecting = false
                            )
                            Spacer(Modifier.height(DesignTokens.spaceS))
                        }
                        Text(
                            "Ответ остановлен",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        TextButton(onClick = onRetry) { Text("Попробовать снова") }
                    }
                    else -> MarkdownContent(
                        text = message.content,
                        textColor = MaterialTheme.colorScheme.onSurface,
                        query = highlightQuery,
                        markColor = markColor,
                        selecting = false
                    )
                }
                Spacer(Modifier.height(DesignTokens.spaceXs))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            }
        }
        MessageContextMenu(
            expanded = menuExpanded,
            anchor = menuAnchor,
            onDismiss = onMenuDismiss,
            canEdit = canEdit,
            onEdit = onEdit
        )
    }
}

@Composable
private fun TerminalResultCard(message: MessageEntity) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(DesignTokens.radiusS),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(DesignTokens.spaceM)) {
            Text(
                "Терминал",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(DesignTokens.spaceXs))
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private class PointerHolder {
    var down: Offset = Offset.Zero
    var origin: Offset = Offset.Zero
}
