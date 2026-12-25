package com.adesk.app.feature.chat.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.adesk.app.core.datastore.BubbleStyle
import com.adesk.app.core.design.component.FogAnimation
import com.adesk.app.core.design.component.FogReveal
import com.adesk.app.core.design.component.MarkdownContent
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.core.design.theme.LocalAppSettings
import com.adesk.app.shared.domain.model.MessageEntity

@Composable
internal fun UserBubble(
    message: MessageEntity,
    selecting: Boolean,
    highlightQuery: String,
    markColor: Color,
    modifier: Modifier = Modifier
) {
    val appSettings = LocalAppSettings.current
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
        modifier = modifier.fillMaxWidth(bubbleWidth)
    ) {
        Column(Modifier.padding(DesignTokens.spaceM)) {
            MarkdownContent(
                text = message.content,
                textColor = textColor,
                query = highlightQuery,
                markColor = markColor,
                selecting = selecting
            )
        }
    }
}

@Composable
internal fun AssistantMessage(
    message: MessageEntity,
    selecting: Boolean,
    highlightQuery: String,
    markColor: Color,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = DesignTokens.spaceXs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(7.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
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
        AssistantBody(
            message = message,
            selecting = selecting,
            highlightQuery = highlightQuery,
            markColor = markColor,
            onRetry = onRetry
        )
        Spacer(Modifier.height(DesignTokens.spaceXs))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    }
}

@Composable
private fun AssistantBody(
    message: MessageEntity,
    selecting: Boolean,
    highlightQuery: String,
    markColor: Color,
    onRetry: () -> Unit
) {
    when (message.status) {
        "sending" -> Column {
            if (message.content.isNotBlank()) {
                FogReveal(key = message.content) {
                    MarkdownContent(
                        text = message.content,
                        textColor = MaterialTheme.colorScheme.onSurface,
                        query = highlightQuery,
                        markColor = markColor,
                        selecting = selecting,
                        streaming = true
                    )
                }
                Spacer(Modifier.height(DesignTokens.spaceS))
                FogAnimation(modifier = Modifier.fillMaxWidth(), height = 34.dp, intensity = 0.75f)
            } else {
                FogAnimation(modifier = Modifier.fillMaxWidth(), height = 72.dp, intensity = 1f)
            }
            Spacer(Modifier.height(DesignTokens.spaceXs))
            Text(
                if (message.content.isBlank()) "ИИ готовит ответ…" else "ИИ печатает…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        "error" -> AssistantStatusBody(
            message = message,
            selecting = selecting,
            highlightQuery = highlightQuery,
            markColor = markColor,
            onRetry = onRetry,
            statusText = message.errorText ?: "Не удалось получить ответ",
            error = true
        )
        "cancelled" -> AssistantStatusBody(
            message = message,
            selecting = selecting,
            highlightQuery = highlightQuery,
            markColor = markColor,
            onRetry = onRetry,
            statusText = "Ответ остановлен",
            error = false
        )
        else -> MarkdownContent(
            text = message.content,
            textColor = MaterialTheme.colorScheme.onSurface,
            query = highlightQuery,
            markColor = markColor,
            selecting = selecting
        )
    }
}

@Composable
private fun AssistantStatusBody(
    message: MessageEntity,
    selecting: Boolean,
    highlightQuery: String,
    markColor: Color,
    onRetry: () -> Unit,
    statusText: String,
    error: Boolean
) {
    Column {
        if (message.content.isNotBlank()) {
            MarkdownContent(
                text = message.content,
                textColor = MaterialTheme.colorScheme.onSurface,
                query = highlightQuery,
                markColor = markColor,
                selecting = selecting
            )
            Spacer(Modifier.height(DesignTokens.spaceS))
        }
        Text(
            statusText,
            color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
        TextButton(onClick = onRetry) { Text("Попробовать снова") }
    }
}

@Composable
internal fun TerminalResultCard(
    message: MessageEntity,
    selecting: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(DesignTokens.radiusS),
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(Modifier.padding(DesignTokens.spaceM)) {
            Text(
                "Терминал",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(DesignTokens.spaceXs))
            val body: @Composable () -> Unit = {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (selecting) {
                SelectionContainer { body() }
            } else {
                body()
            }
        }
    }
}
