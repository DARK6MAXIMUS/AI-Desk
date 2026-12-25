package com.adesk.app.feature.terminal.component

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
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
                    color = if (entry.approval == "blocked") {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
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
                color = if (entry.exitCode == 0 && !entry.timedOut) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.error
                }
            )
        }
    }
}

@Composable
internal fun TerminalExtraKeys(
    ctrlPressed: Boolean,
    onKeyboard: () -> Unit,
    onEsc: () -> Unit,
    onTab: () -> Unit,
    onCtrl: () -> Unit,
    onLeft: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onRight: () -> Unit,
    onHome: () -> Unit,
    onEnd: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = DesignTokens.dockElevation,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = DesignTokens.spaceS, vertical = DesignTokens.spaceXs),
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.spaceXs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TerminalKey("Клавиатура", onKeyboard)
            TerminalKey("Esc", onEsc)
            TerminalKey("Tab", onTab)
            TerminalKey("Ctrl", onCtrl, active = ctrlPressed)
            TerminalKey("←", onLeft)
            TerminalKey("↑", onUp)
            TerminalKey("↓", onDown)
            TerminalKey("→", onRight)
            TerminalKey("Home", onHome)
            TerminalKey("End", onEnd)
        }
    }
}

@Composable
private fun TerminalKey(label: String, onClick: () -> Unit, active: Boolean = false) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.height(40.dp)
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.labelLarge,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
