package com.adesk.app.feature.update

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.BuildConfig
import com.adesk.app.shared.data.update.UpdateState
import com.adesk.app.core.design.component.MarkdownContent
import com.adesk.app.core.design.component.rememberSmoothFlingBehavior
import com.adesk.app.core.design.component.screenContentPadding
import com.adesk.app.core.design.theme.DesignTokens
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val vm: UpdateViewModel = viewModel(factory = UpdateViewModel.factory())
    val ui by vm.ui.collectAsStateWithLifecycle()
    val state = ui.state

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Обновления") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = screenContentPadding(),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceM),
            flingBehavior = rememberSmoothFlingBehavior()
        ) {
            item(key = "current") {
                UpdateCard(title = "Текущая версия") {
                    Text(
                        "AI Desk ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(DesignTokens.spaceXs))
                    Text(
                        "Проверка обновлений выполняется автоматически только один раз — при первом запуске приложения. Здесь её можно запустить вручную.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item(key = "update") {
                UpdateCard(title = "Обновление") {
                    UpdateBody(state = state)
                    Spacer(Modifier.height(DesignTokens.spaceM))
                    if (state.available != null && state.downloadedFile == null) {
                        Button(
                            onClick = { vm.onEvent(UpdateEvent.Download) },
                            enabled = !state.downloading && !state.checking,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (state.downloading) "Скачиваем…" else "Скачать обновление")
                        }
                        Spacer(Modifier.height(DesignTokens.spaceS))
                    }
                    if (state.downloadedFile != null) {
                        Button(
                            onClick = {
                                vm.install().onFailure { error ->
                                    Toast.makeText(context, error.message ?: "Не удалось установить обновление", Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Установить обновление") }
                        Spacer(Modifier.height(DesignTokens.spaceS))
                    }
                    TextButton(
                        onClick = { vm.onEvent(UpdateEvent.Check) },
                        enabled = !state.checking && !state.downloading,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (state.checking) "Проверяем…" else "Проверить обновление") }
                }
            }
        }
    }
}

@Composable
private fun UpdateCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(DesignTokens.spaceL)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(DesignTokens.spaceS))
            content()
        }
    }
}

@Composable
private fun UpdateBody(state: UpdateState) {
    val info = state.available
    when {
        state.checking -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)
            ) {
                LinearProgressIndicator(
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Проверяем обновления…", style = MaterialTheme.typography.bodyMedium)
            }
        }
        info != null -> {
            Text(
                "Доступно обновление ${info.versionName}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (info.publishedAt.isNotBlank()) {
                Spacer(Modifier.height(DesignTokens.spaceXs))
                Text(
                    "Опубликовано: ${info.publishedAt}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (info.releaseNotes.isNotBlank()) {
                Spacer(Modifier.height(DesignTokens.spaceS))
                MarkdownContent(
                    text = info.releaseNotes,
                    textColor = MaterialTheme.colorScheme.onSurface,
                    query = "",
                    markColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                    selecting = false
                )
            }
            if (state.downloading) {
                Spacer(Modifier.height(DesignTokens.spaceM))
                LinearProgressIndicator(
                    progress = { state.downloadProgress },
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(DesignTokens.spaceXs))
                Text(
                    "Скачано ${(state.downloadProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            state.error?.let { error ->
                Spacer(Modifier.height(DesignTokens.spaceS))
                Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
        }
        state.error != null -> {
            Text(state.error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        state.lastCheckedAt != null -> {
            Text(
                "У вас последняя версия",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(DesignTokens.spaceXs))
            Text(
                "Проверено: ${formatTime(state.lastCheckedAt)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        else -> {
            Text(
                "Проверка ещё не выполнялась.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatTime(timestamp: Long): String =
    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
