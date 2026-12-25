package com.adesk.app.core.design.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.adesk.app.R
import com.adesk.app.core.design.theme.DesignTokens

/**
 * Подробная памятка для новичка: каждый раздел — отдельный шаг с пояснением,
 * что нажать и что произойдёт.
 */
@Composable
fun HelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.hd_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    AnimatedAppLogo(Modifier.size(64.dp))
                }
                Spacer(Modifier.height(DesignTokens.spaceS))
                Text(
                    stringResource(R.string.hd_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HelpSection(stringResource(R.string.hd_section_1))
                HelpStep(
                    stringResource(R.string.hd_step_1_title),
                    stringResource(R.string.hd_step_1_body)
                )
                HelpStep(
                    stringResource(R.string.hd_step_2_title),
                    stringResource(R.string.hd_step_2_body)
                )
                HelpStep(
                    stringResource(R.string.hd_step_3_title),
                    stringResource(R.string.hd_step_3_body)
                )

                HelpSection(stringResource(R.string.hd_section_2))
                HelpTerm(
                    stringResource(R.string.hd_term_3panels_title),
                    stringResource(R.string.hd_term_3panels_body)
                )
                HelpTerm(
                    stringResource(R.string.hd_term_notes_title),
                    stringResource(R.string.hd_term_notes_body)
                )

                HelpSection(stringResource(R.string.hd_section_3))
                HelpTerm(
                    stringResource(R.string.hd_term_copy_title),
                    stringResource(R.string.hd_term_copy_body)
                )
                HelpTerm(
                    stringResource(R.string.hd_term_attachments_title),
                    stringResource(R.string.hd_term_attachments_body)
                )
                HelpTerm(
                    stringResource(R.string.hd_term_edit_title),
                    stringResource(R.string.hd_term_edit_body)
                )

                HelpSection(stringResource(R.string.hd_section_4))
                HelpTerm(
                    stringResource(R.string.hd_term_instruction_title),
                    stringResource(R.string.hd_term_instruction_body)
                )
                HelpTerm(
                    stringResource(R.string.hd_term_tokens_title),
                    stringResource(R.string.hd_term_tokens_body)
                )

                HelpSection(stringResource(R.string.hd_section_5))
                HelpStep(
                    stringResource(R.string.hd_step_terminal_title),
                    stringResource(R.string.hd_step_terminal_body)
                )
                HelpStep(
                    stringResource(R.string.hd_step_extensions_title),
                    stringResource(R.string.hd_step_extensions_body)
                )
                HelpStep(
                    stringResource(R.string.hd_step_install_file_title),
                    stringResource(R.string.hd_step_install_file_body)
                )
                HelpStep(
                    stringResource(R.string.hd_step_modes_title),
                    stringResource(R.string.hd_step_modes_body)
                )

                HelpSection(stringResource(R.string.hd_section_6))
                HelpTerm(
                    stringResource(R.string.hd_term_update_title),
                    stringResource(R.string.hd_term_update_body)
                )
                HelpTerm(
                    stringResource(R.string.hd_term_privacy_title),
                    stringResource(R.string.hd_term_privacy_body)
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.hd_confirm)) } }
    )
}

@Composable
private fun HelpSection(title: String) {
    Spacer(Modifier.height(DesignTokens.spaceM))
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
    )
    Spacer(Modifier.height(DesignTokens.spaceXs))
}

@Composable
private fun HelpStep(title: String, body: String) {
    Column(Modifier.padding(vertical = DesignTokens.spaceXs)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HelpTerm(term: String, meaning: String) {
    Column(Modifier.padding(vertical = DesignTokens.spaceXs)) {
        Text(term, style = MaterialTheme.typography.labelLarge)
        Text(meaning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
