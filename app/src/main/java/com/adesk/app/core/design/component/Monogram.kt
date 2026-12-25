package com.adesk.app.core.design.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Круглый знак с первой буквой названия чата, сервиса или модели.
 * Используется в списке чатов, «Сервисах ИИ» и «О чате», чтобы вид был единым.
 */
@Composable
fun Monogram(
    text: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    fallback: String = "?",
    color: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = color.copy(alpha = 0.14f),
    textStyle: TextStyle = MaterialTheme.typography.titleMedium
) {
    Box(
        modifier = modifier
            .size(size)
            .background(containerColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.trim().take(1).uppercase().ifBlank { fallback },
            style = textStyle,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}
