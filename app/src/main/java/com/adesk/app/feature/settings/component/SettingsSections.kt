package com.adesk.app.feature.settings.component

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.FileProvider
import com.adesk.app.core.datastore.AppSettings
import com.adesk.app.core.datastore.BubbleStyle
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.core.util.AppLogger
import com.adesk.app.core.util.formatTokens
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
internal fun TokenLimitSection(
    settings: AppSettings,
    totalTokens: Long,
    onSetLimit: (Int) -> Unit,
    onSetContext: (Int) -> Unit
) {
    var limitText by remember(settings.chatTokenLimit) {
        mutableStateOf(settings.chatTokenLimit.toString())
    }
    var contextText by remember(settings.contextTokens) {
        mutableStateOf(settings.contextTokens.toString())
    }
    LaunchedEffect(limitText) {
        val parsed = limitText.toIntOrNull() ?: return@LaunchedEffect
        if (parsed != settings.chatTokenLimit) {
            delay(400)
            onSetLimit(parsed.coerceIn(AppSettings.MIN_CHAT_TOKEN_LIMIT, AppSettings.MAX_CHAT_TOKEN_LIMIT))
        }
    }
    LaunchedEffect(contextText) {
        val parsed = contextText.toIntOrNull() ?: return@LaunchedEffect
        if (parsed != settings.contextTokens) {
            delay(400)
            onSetContext(parsed.coerceIn(AppSettings.MIN_CONTEXT_TOKENS, AppSettings.MAX_CONTEXT_TOKENS))
        }
    }
    SectionCard(
        "Трафик и лимиты",
        "Токен — единица измерения текста. Общий лимит действует для чатов без своего лимита. Окно контекста — сколько последних сообщений уходит в модель за один запрос."
    ) {
        Text("Всего использовано: $totalTokens токенов", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(DesignTokens.spaceS))
        OutlinedTextField(
            value = limitText,
            onValueChange = { limitText = it.filter(Char::isDigit).take(7) },
            label = { Text("Лимит токенов на один чат") },
            supportingText = {
                Text("От ${AppSettings.MIN_CHAT_TOKEN_LIMIT} до ${AppSettings.MAX_CHAT_TOKEN_LIMIT}. Для отдельного чата лимит задаётся в окне «О чате».")
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(DesignTokens.spaceXs))
        OutlinedTextField(
            value = contextText,
            onValueChange = { contextText = it.filter(Char::isDigit).take(7) },
            label = { Text("Окно контекста модели, токенов") },
            supportingText = {
                Text("От ${AppSettings.MIN_CONTEXT_TOKENS} до ${AppSettings.MAX_CONTEXT_TOKENS}. По умолчанию ${AppSettings.DEFAULT_CONTEXT_TOKENS}. Старые сообщения обрезаются, длинный вывод терминала укорачивается.")
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(DesignTokens.spaceXs))
        Text(
            "Сейчас: ${formatTokens(settings.chatTokenLimit.toLong())} токенов на чат, контекст ${formatTokens(settings.contextTokens.toLong())} токенов",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
internal fun GenerationSection(
    settings: AppSettings,
    onSetStreaming: (Boolean) -> Unit,
    onSetTemperature: (Double) -> Unit,
    onSetMaxTokens: (Int) -> Unit
) {
    var temperature by remember(settings.temperature) { mutableStateOf(settings.temperature.toFloat()) }
    var maxTokensText by remember(settings.maxTokens) { mutableStateOf(settings.maxTokens.toString()) }

    LaunchedEffect(maxTokensText) {
        val parsed = maxTokensText.toIntOrNull() ?: 0
        if (parsed != settings.maxTokens) {
            delay(350)
            onSetMaxTokens(parsed)
        }
    }

    SectionCard("Генерация", "Настройки ответов ИИ. Если не уверены, оставьте как есть.") {
        SwitchRow("Показывать ответ по мере появления (стриминг)", settings.streaming, onSetStreaming)
        Text(
            if (settings.streaming) {
                "Текст появляется постепенно. На медленном интернете можно выключить."
            } else {
                "Ответ приходит целиком — надёжнее на медленном интернете."
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(DesignTokens.spaceS))
        Text("Температура: ${"%.1f".format(temperature)}", style = MaterialTheme.typography.bodyLarge)
        Text(
            "0 — строго по фактам, 1 — больше творчества.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = temperature,
            onValueChange = { temperature = it },
            onValueChangeFinished = { onSetTemperature((temperature * 10).roundToInt() / 10.0) },
            valueRange = 0f..1f,
            steps = 9
        )
        OutlinedTextField(
            value = maxTokensText,
            onValueChange = { maxTokensText = it.filter(Char::isDigit).take(6) },
            label = { Text("Максимальная длина ответа (0 — без ограничения)") },
            supportingText = { Text("Измеряется в токенах. Оставьте 0, чтобы не ограничивать.") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
internal fun TextScaleSection(settings: AppSettings, onSetChatTextScale: (Float) -> Unit) {
    SectionCard("Текст в чате", "Размер текста сообщений. Меняется сразу, без перезапуска.") {
        ChoiceChips(
            options = listOf(
                "Мелкий" to 0.9f,
                "Обычный" to 1f,
                "Крупный" to 1.15f,
                "Очень крупный" to 1.3f
            ),
            selected = settings.chatTextScale,
            onSelect = onSetChatTextScale
        )
    }
}

@Composable
internal fun BubbleSection(
    settings: AppSettings,
    onSetBubbleWidth: (Float) -> Unit,
    onSetBubbleRadius: (Float) -> Unit,
    onSetBubbleStyle: (BubbleStyle) -> Unit
) {
    SectionCard(
        "Облачка сообщений",
        "Настройки облачков применяются к вашим сообщениям. Ответы ИИ показываются без облачка, во всю ширину. Меняется сразу."
    ) {
        Text("Ширина", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(DesignTokens.spaceXs))
        ChoiceChips(
            options = listOf("Узкие" to 0.8f, "Обычные" to 0.9f, "Почти вся ширина" to 0.98f),
            selected = settings.bubbleWidth,
            onSelect = onSetBubbleWidth
        )
        Spacer(Modifier.height(DesignTokens.spaceS))
        Text("Скругление", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(DesignTokens.spaceXs))
        ChoiceChips(
            options = listOf("Малые" to 8f, "Средние" to 16f, "Большие" to 24f),
            selected = settings.bubbleRadiusDp,
            onSelect = onSetBubbleRadius
        )
        Spacer(Modifier.height(DesignTokens.spaceS))
        Text("Вид", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(DesignTokens.spaceXs))
        ChoiceChips(
            options = listOf("Заливка" to BubbleStyle.FILLED, "С обводкой" to BubbleStyle.OUTLINED),
            selected = settings.bubbleStyle,
            onSelect = onSetBubbleStyle
        )
    }
}

internal fun shareLog(context: Context) {
    val file = AppLogger.file(context)
    if (!file.exists() || file.length() == 0L) {
        Toast.makeText(context, "Лог пока пуст", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Поделиться логом"))
    }.onFailure {
        Toast.makeText(context, "Не удалось открыть лог", Toast.LENGTH_SHORT).show()
    }
}
