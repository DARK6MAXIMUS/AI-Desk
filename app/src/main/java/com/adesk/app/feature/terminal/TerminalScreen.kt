package com.adesk.app.feature.terminal

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.core.design.component.AppTopBar
import com.adesk.app.core.design.component.BackIconButton
import com.adesk.app.feature.terminal.component.TerminalExtensionsDialog
import com.adesk.app.feature.terminal.component.TerminalExtraKeys
import com.adesk.app.feature.terminal.component.TerminalJournalDialog
import com.termux.view.TerminalView

/**
 * Терминал на движке Termux: интерактивная PTY-сессия с полноэкранными
 * программами, цветами и прокруткой. Сверху — журнал команд ИИ и каталог
 * расширений, снизу — дополнительные клавиши (Esc, Tab, Ctrl, стрелки).
 */
@Composable
fun TerminalScreen(onBack: () -> Unit) {
    val vm: TerminalViewModel = viewModel(factory = TerminalViewModel.factory())
    val history by vm.history.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val background = MaterialTheme.colorScheme.surface.toArgb()
    val foreground = MaterialTheme.colorScheme.onSurface.toArgb()
    val cursor = MaterialTheme.colorScheme.primary.toArgb()
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.installExtensionFromUri(uri)
    }

    LaunchedEffect(ui.message) {
        ui.message?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMessage()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = {
            AppTopBar(
                title = "Терминал",
                subtitle = if (ui.sessionFinished) {
                    "Сессия завершена — нажмите «Перезапустить»"
                } else {
                    "Нажмите на терминал и печатайте · pkg list — расширения"
                },
                navigationIcon = { BackIconButton(onBack) },
                actions = {
                    IconButton(onClick = vm::openExtensions) {
                        Icon(Icons.Outlined.Extension, contentDescription = "Расширения терминала")
                    }
                    IconButton(onClick = vm::openJournal) {
                        Icon(Icons.Outlined.History, contentDescription = "Журнал команд")
                    }
                    IconButton(onClick = vm::restartSession) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Перезапустить сессию")
                    }
                }
            )
        },
        bottomBar = {
            TerminalExtraKeys(
                ctrlPressed = ui.ctrlPressed,
                onKeyboard = vm::showKeyboard,
                onEsc = { vm.sendText("\u001b") },
                onTab = { vm.sendText("\t") },
                onCtrl = vm::toggleCtrl,
                onLeft = { vm.sendText("\u001b[D") },
                onUp = { vm.sendText("\u001b[A") },
                onDown = { vm.sendText("\u001b[B") },
                onRight = { vm.sendText("\u001b[C") },
                onHome = { vm.sendText("\u001b[H") },
                onEnd = { vm.sendText("\u001b[F") }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.surface),
            factory = { ctx ->
                TerminalView(ctx, null).apply {
                    setBackgroundColor(background)
                    vm.session.applyColors(background, foreground, cursor)
                    vm.session.attach(this)
                    vm.session.applyColors(background, foreground, cursor)
                }
            },
            update = { view ->
                view.setBackgroundColor(background)
                vm.session.applyColors(background, foreground, cursor)
                if (view.currentSession == null && vm.session.session != null) {
                    vm.session.attach(view)
                }
            },
            onRelease = { view -> vm.session.detach(view) }
        )
    }

    if (ui.showJournal) {
        TerminalJournalDialog(
            history = history,
            onClear = vm::clearJournal,
            onDismiss = vm::closeJournal
        )
    }
    if (ui.showExtensions) {
        TerminalExtensionsDialog(
            ui = ui,
            onRefresh = vm::refreshExtensions,
            onInstall = vm::installExtension,
            onRemove = vm::removeExtension,
            onInstallFile = { filePicker.launch(arrayOf("*/*")) },
            onDismiss = vm::closeExtensions
        )
    }
    ui.pkgResult?.let { result ->
        AlertDialog(
            onDismissRequest = vm::clearPkgResult,
            title = { Text("Результат команды") },
            text = {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(result, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = vm::clearPkgResult) { Text("Закрыть") }
            }
        )
    }
}
