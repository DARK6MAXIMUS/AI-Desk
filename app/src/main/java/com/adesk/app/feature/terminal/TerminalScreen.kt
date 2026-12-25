package com.adesk.app.feature.terminal

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.feature.terminal.component.TerminalEntryCard
import com.adesk.app.feature.terminal.component.TerminalInputBar

private val QUICK_COMMANDS = listOf("pwd", "ls -la", "whoami", "id", "uname -a", "df -h")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminalScreen(onBack: () -> Unit) {
    val vm: TerminalViewModel = viewModel(factory = TerminalViewModel.factory())
    val history by vm.history.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    LaunchedEffect(ui.message) {
        ui.message?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMessage()
        }
    }
    LaunchedEffect(history.size) {
        if (history.isNotEmpty()) listState.animateScrollToItem(history.lastIndex)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Терминал", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = vm::clear) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = "Очистить журнал")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(DesignTokens.radiusS),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DesignTokens.spaceM, vertical = DesignTokens.spaceXs)
            ) {
                Column(Modifier.padding(DesignTokens.spaceM)) {
                    Text(
                        "Оболочка Android с правами приложения, без root.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Рабочая папка: ${ui.homePath}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = DesignTokens.spaceM),
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)
            ) {
                QUICK_COMMANDS.forEach { command ->
                    AssistChip(
                        onClick = { vm.quickRun(command) },
                        enabled = !ui.running,
                        label = { Text(command, fontFamily = FontFamily.Monospace) }
                    )
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("terminal_history"),
                contentPadding = PaddingValues(
                    horizontal = DesignTokens.spaceM,
                    vertical = DesignTokens.spaceS
                ),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceM)
            ) {
                items(history, key = { it.id }) { entry ->
                    TerminalEntryCard(entry)
                }
            }
            TerminalInputBar(
                input = ui.input,
                running = ui.running,
                onInput = vm::onInput,
                onRun = vm::run,
                onStop = vm::stop
            )
        }
    }
}
