package com.adesk.app.feature.chatinfo.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.core.util.formatTokens
import com.adesk.app.feature.chatinfo.ChatInfoUiState
import com.adesk.app.feature.chatinfo.ChatInfoViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun ChatHeroCard(ui: ChatInfoUiState, onEditName: (String) -> Unit, onSaveName: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(DesignTokens.radiusL)
    ) {
        Column(Modifier.fillMaxWidth().padding(DesignTokens.spaceL)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ui.nameDraft.trim().take(1).uppercase().ifBlank { "Ч" },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.size(DesignTokens.spaceM))
                Column(Modifier.weight(1f)) {
                    Text("Чат", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        ui.nameDraft.ifBlank { "Без названия" },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(DesignTokens.spaceM))
            OutlinedTextField(
                value = ui.nameDraft,
                onValueChange = onEditName,
                label = { Text("Название чата") },
                singleLine = true,
                isError = ui.nameError != null,
                supportingText = {
                    Text(ui.nameError ?: "Символов: ${ui.nameDraft.length} из ${ChatInfoViewModel.MAX_NAME}")
                },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onSaveName) { Text("Сохранить название") }
            }
        }
    }
}

@Composable
internal fun TokenUsageCard(
    ui: ChatInfoUiState,
    onLimitChange: (String) -> Unit,
    onSaveLimit: () -> Unit,
    onResetLimit: () -> Unit
) {
    val limit = ui.tokenLimit.coerceAtLeast(1L)
    val ratio = (ui.tokensTotal.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
    val percent = (ratio * 100f).roundToInt()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(DesignTokens.radiusM)
    ) {
        Column(Modifier.fillMaxWidth().padding(DesignTokens.spaceL)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    formatTokens(ui.tokensTotal),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    " / ${formatTokens(limit)} токенов",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
                Spacer(Modifier.weight(1f))
                Text("$percent%", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(DesignTokens.spaceS))
            LinearProgressIndicator(
                progress = { ratio },
                strokeCap = StrokeCap.Round,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(DesignTokens.spaceS))
            Text(
                if (ratio >= 0.9f) "Чат почти заполнен. Поднимите лимит ниже или создайте новый чат."
                else if (ui.tokenLimitOverride != null) "Действует свой лимит для этого чата."
                else "Действует общий лимит из настроек.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(DesignTokens.spaceM))
            OutlinedTextField(
                value = ui.limitDraft,
                onValueChange = onLimitChange,
                label = { Text("Свой лимит токенов для этого чата") },
                placeholder = { Text("Пусто — общий лимит") },
                supportingText = {
                    Text(ui.limitError ?: "От 10 000 до 2 000 000. Пустое поле — общий лимит из настроек.")
                },
                isError = ui.limitError != null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                if (ui.tokenLimitOverride != null) {
                    TextButton(onClick = onResetLimit) { Text("Сбросить к общему") }
                }
                TextButton(onClick = onSaveLimit) { Text("Применить") }
            }
        }
    }
}

@Composable
internal fun ChatFactsCard(ui: ChatInfoUiState) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(DesignTokens.radiusM)
    ) {
        Column(Modifier.fillMaxWidth().padding(DesignTokens.spaceL)) {
            FactRow("Сервис ИИ", ui.providerName.ifBlank { "не выбран" })
            FactRow("Модель ИИ", ui.model.ifBlank { "не выбрана" })
            FactRow("Инструкция для ИИ", ui.promptTitle.ifBlank { "не выбрана" })
            FactRow("Ваших сообщений", ui.userCount.toString())
            FactRow("Ответов ИИ", ui.assistantCount.toString())
            FactRow(
                "Чат создан",
                SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(ui.createdAt))
            )
        }
    }
}

@Composable
private fun FactRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = DesignTokens.spaceXs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.2f)
        )
    }
}

@Composable
internal fun ChatActionsCard(
    onDuplicate: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(DesignTokens.radiusM)
    ) {
        Column(Modifier.fillMaxWidth().padding(DesignTokens.spaceS)) {
            Text(
                "Действия с чатом",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(DesignTokens.spaceS)
            )
            ActionRow("Сделать копию чата", onDuplicate)
            ActionRow("Убрать в архив", onArchive)
            ActionRow("Удалить чат навсегда", onDelete, danger = true)
        }
    }
}

@Composable
private fun ActionRow(label: String, onClick: () -> Unit, danger: Boolean = false) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            label,
            color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
