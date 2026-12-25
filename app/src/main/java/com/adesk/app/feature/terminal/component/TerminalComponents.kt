package com.adesk.app.feature.terminal.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.feature.terminal.TerminalUiMapper
import com.adesk.app.shared.domain.model.TerminalEntry

@Composable
internal fun TerminalEntryCard(entry: TerminalEntry) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        shape = RoundedCornerShape(DesignTokens.radiusM),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(DesignTokens.spaceM)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "$ ${entry.command}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${TerminalUiMapper.approvalLabel(entry)} · ${TerminalUiMapper.duration(entry.durationMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (entry.approval == "blocked") MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(DesignTokens.spaceXs))
            if (entry.stdout.isNotBlank()) {
                Text(
                    entry.stdout,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (entry.stderr.isNotBlank()) {
                Spacer(Modifier.height(DesignTokens.spaceXs))
                Text(
                    entry.stderr,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (entry.stdout.isBlank() && entry.stderr.isBlank()) {
                Text(
                    "Нет вывода",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(DesignTokens.spaceXs))
            Text(
                TerminalUiMapper.exitLabel(entry) + if (entry.truncated) " · вывод обрезан" else "",
                style = MaterialTheme.typography.labelSmall,
                color = if (entry.exitCode == 0 && !entry.timedOut) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
internal fun TerminalInputBar(
    input: String,
    running: Boolean,
    onInput: (String) -> Unit,
    onRun: () -> Unit,
    onStop: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = DesignTokens.dockElevation,
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(DesignTokens.radiusDock),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = DesignTokens.spaceM, vertical = DesignTokens.spaceS)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = DesignTokens.spaceM, vertical = DesignTokens.spaceXs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "$",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary
            )
            BasicTextField(
                value = input,
                onValueChange = onInput,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = MaterialTheme.typography.bodyMedium.fontSize
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onRun() }),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = DesignTokens.spaceS)
                    .testTag("terminal_input"),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxWidth()) {
                        if (input.isEmpty()) {
                            Text(
                                "Введите команду…",
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        inner()
                    }
                }
            )
            if (running) {
                IconButton(onClick = onStop, modifier = Modifier.size(DesignTokens.buttonHeight)) {
                    Icon(
                        Icons.Outlined.StopCircle,
                        contentDescription = "Остановить команду",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                IconButton(
                    onClick = onRun,
                    enabled = input.isNotBlank(),
                    modifier = Modifier.size(DesignTokens.buttonHeight)
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.Send,
                        contentDescription = "Выполнить команду",
                        tint = if (input.isNotBlank()) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }
}
