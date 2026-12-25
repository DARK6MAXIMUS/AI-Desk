package com.adesk.app.feature.chat.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adesk.app.core.datastore.AgentMode
import com.adesk.app.core.design.component.FlushLayoutOnPopupDismiss
import com.adesk.app.core.design.component.pressPhysics
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.core.design.theme.LocalAppSettings
import com.adesk.app.shared.domain.model.AttachmentMeta

/**
 * Единый блок ввода: контейнер со скруглением, скрепка слева,
 * поле без рамки с авто-ростом, отправка справа, плашки вложений внутри,
 * подпись модели под контейнером (тап → мини-карточка пикера).
 */
@Composable
fun InputDock(
    draft: String,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    isGenerating: Boolean,
    sendEnabled: Boolean,
    inputEnabled: Boolean,
    attachments: List<AttachmentMeta>,
    onAttachClick: () -> Unit,
    onAttachmentRetry: (AttachmentMeta) -> Unit,
    onAttachmentRemove: (AttachmentMeta) -> Unit,
    onAttachmentCancel: (AttachmentMeta) -> Unit,
    modelCaption: String,
    modelSwitchEnabled: Boolean,
    showModelPicker: Boolean,
    modelFilter: String,
    models: List<String>,
    currentModel: String,
    onModelOpen: () -> Unit,
    onModelDismiss: () -> Unit,
    onModelFilter: (String) -> Unit,
    onModelSelect: (String) -> Unit,
    agentMode: AgentMode,
    showAgentModeMenu: Boolean,
    onAgentModeOpen: () -> Unit,
    onAgentModeDismiss: () -> Unit,
    onAgentModeSelect: (AgentMode) -> Unit,
    modifier: Modifier = Modifier
) {
    FlushLayoutOnPopupDismiss(showModelPicker)
    FlushLayoutOnPopupDismiss(showAgentModeMenu)
    val textScale = LocalAppSettings.current.chatTextScale.coerceIn(0.8f, 1.5f)
    val inputStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = MaterialTheme.typography.bodyLarge.fontSize * textScale,
        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * textScale
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_input")
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            .padding(horizontal = DesignTokens.spaceM, vertical = DesignTokens.spaceS)
    ) {
        Surface(
            shape = RoundedCornerShape(DesignTokens.radiusDock),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = DesignTokens.dockElevation,
            shadowElevation = 8.dp
        ) {
            Column(Modifier.padding(DesignTokens.dockPadding)) {
                AgentModeChip(
                    agentMode = agentMode,
                    expanded = showAgentModeMenu,
                    onOpen = onAgentModeOpen,
                    onDismiss = onAgentModeDismiss,
                    onSelect = onAgentModeSelect
                )
                attachments.forEach { att ->
                    AttachmentChip(
                        attachment = att,
                        onRetry = { onAttachmentRetry(att) },
                        onRemove = { onAttachmentRemove(att) },
                        onCancel = { onAttachmentCancel(att) }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onAttachClick,
                        enabled = inputEnabled,
                        modifier = Modifier.size(DesignTokens.buttonHeight)
                    ) {
                        Icon(
                            Icons.Outlined.AttachFile,
                            contentDescription = "Прикрепить файл",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = onDraftChange,
                        enabled = inputEnabled,
                        minLines = 1,
                        maxLines = 5,
                        textStyle = inputStyle.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_text_field")
                            .padding(horizontal = DesignTokens.spaceS),
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxWidth()) {
                                if (draft.isEmpty()) {
                                    Text(
                                        if (!inputEnabled) {
                                            "Чат заполнен. Создайте новый чат."
                                        } else {
                                            "Напишите сообщение…"
                                        },
                                        style = inputStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                inner()
                            }
                        }
                    )
                    if (isGenerating) {
                        val stopInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = onStop,
                            interactionSource = stopInteraction,
                            modifier = Modifier
                                .size(DesignTokens.buttonHeight)
                                .pressPhysics(stopInteraction)
                        ) {
                            Icon(
                                Icons.Outlined.StopCircle,
                                contentDescription = "Остановить ответ",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    } else {
                        val sendInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = onSend,
                            enabled = sendEnabled,
                            interactionSource = sendInteraction,
                            modifier = Modifier
                                .size(DesignTokens.buttonHeight)
                                .pressPhysics(sendInteraction)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Send,
                                contentDescription = "Отправить сообщение",
                                tint = if (sendEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                }
                            )
                        }
                    }
                }
            }
        }
        Box {
            TextButton(
                onClick = onModelOpen,
                enabled = modelSwitchEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = modelCaption,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            DropdownMenu(
                expanded = showModelPicker,
                onDismissRequest = onModelDismiss,
                modifier = Modifier
                    .heightIn(max = 340.dp)
                    .widthIn(max = 340.dp)
            ) {
                Column(Modifier.padding(DesignTokens.spaceS)) {
                    OutlinedTextField(
                        value = modelFilter,
                        onValueChange = onModelFilter,
                        label = { Text("Поиск модели или ввод вручную") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(DesignTokens.spaceS))
                    val filtered = if (modelFilter.isBlank()) {
                        models
                    } else {
                        models.filter { it.contains(modelFilter, ignoreCase = true) }
                    }
                    Text(
                        "Найдено моделей: ${filtered.size}" + if (filtered.size > 50) " (показаны первые 50)" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column {
                        filtered.take(50).forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                onClick = { onModelSelect(m) },
                                trailingIcon = if (m == currentModel) {
                                    { Icon(Icons.Outlined.Check, contentDescription = "Текущая модель") }
                                } else {
                                    null
                                }
                            )
                        }
                    }
                    if (modelFilter.isNotBlank()) {
                        DropdownMenuItem(
                            text = { Text("Использовать модель «$modelFilter» вручную") },
                            onClick = { onModelSelect(modelFilter) }
                        )
                    }
                }
            }
        }
    }
}
