package com.adesk.app.feature.settings

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.BuildConfig
import com.adesk.app.core.datastore.AgentMode
import com.adesk.app.core.design.component.AnimatedAppLogo
import com.adesk.app.core.design.component.AppTopBar
import com.adesk.app.core.design.component.HelpDialog
import com.adesk.app.core.design.component.rememberSmoothFlingBehavior
import com.adesk.app.core.design.component.screenHorizontalPadding
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.core.util.AppLogger
import com.adesk.app.feature.settings.component.BubbleSection
import com.adesk.app.feature.settings.component.ChoiceChips
import com.adesk.app.feature.settings.component.GenerationSection
import com.adesk.app.feature.settings.component.SectionCard
import com.adesk.app.feature.settings.component.SwitchRow
import com.adesk.app.feature.settings.component.TextScaleSection
import com.adesk.app.feature.settings.component.TokenLimitSection
import com.adesk.app.feature.settings.component.shareLog

/**
 * Правая панель рабочего пространства: единый список настроек и переходов
 * во все разделы приложения. Дублирующих меню на других экранах нет.
 */
@Composable
fun SettingsPanel(
    onOpenChatList: () -> Unit,
    onOpenProviders: () -> Unit,
    onOpenPrompts: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenTerminal: () -> Unit
) {
    val context = LocalContext.current
    val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory())
    val ui by vm.ui.collectAsStateWithLifecycle()
    val settings = ui.settings
    val totalTokens = ui.totalTokens
    val message = ui.message
    val horizontalPadding = screenHorizontalPadding()
    val snackbarHostState = remember { SnackbarHostState() }
    var showHelp by remember { mutableStateOf(false) }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "Настройки",
                subtitle = SettingsUiMapper.settingsSubtitle(),
                navigationIcon = {
                    IconButton(onClick = onOpenChatList) {
                        Icon(Icons.Outlined.Forum, contentDescription = "К списку чатов")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("settings_list"),
            contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = DesignTokens.spaceL),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceM),
            flingBehavior = rememberSmoothFlingBehavior()
        ) {
            item(key = "theme") {
                SectionCard("Тема", "Спокойные базовые и премиальные бизнес-темы. Выбор применяется сразу ко всему приложению.") {
                    TextButton(onClick = onOpenThemes) { Text("Открыть темы") }
                }
            }
            item(key = "text") {
                TextScaleSection(settings = settings, onSetChatTextScale = vm::setChatTextScale)
            }
            item(key = "bubbles") {
                BubbleSection(
                    settings = settings,
                    onSetBubbleWidth = vm::setBubbleWidth,
                    onSetBubbleRadius = vm::setBubbleRadius,
                    onSetBubbleStyle = vm::setBubbleStyle
                )
            }
            item(key = "providers") {
                SectionCard("Сервисы ИИ", "Подключения к сервисам, ключи доступа и список моделей.") {
                    TextButton(onClick = onOpenProviders) { Text("Открыть сервисы ИИ") }
                }
            }
            item(key = "prompts") {
                SectionCard("Инструкции для ИИ", "Правила, которые ИИ получает перед каждым ответом.") {
                    TextButton(onClick = onOpenPrompts) { Text("Открыть инструкции для ИИ") }
                }
            }
            item(key = "terminal") {
                SectionCard("Терминал", "Оболочка Android с правами приложения: ручные команды и журнал команд ИИ.") {
                    TextButton(onClick = onOpenTerminal) { Text("Открыть терминал") }
                }
            }
            item(key = "agent_mode") {
                SectionCard("Режим работы ИИ с терминалом", "Режим можно быстро переключить в док-баре прямо в чате.") {
                    ChoiceChips(
                        options = AgentMode.values().map { it.title to it },
                        selected = settings.agentMode,
                        onSelect = vm::setAgentMode
                    )
                    Spacer(Modifier.height(DesignTokens.spaceXs))
                    Text(
                        settings.agentMode.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item(key = "generation") {
                GenerationSection(
                    settings = settings,
                    onSetStreaming = vm::setStreaming,
                    onSetTemperature = vm::setTemperature,
                    onSetMaxTokens = vm::setMaxTokens
                )
            }
            item(key = "tokens") {
                TokenLimitSection(
                    settings = settings,
                    totalTokens = totalTokens,
                    onSetLimit = vm::setChatTokenLimit,
                    onSetContext = vm::setContextTokens
                )
            }
            item(key = "archive") {
                SectionCard("Чаты и архив", "В архиве хранятся чаты, которые не поместились в 20 активных.") {
                    SwitchRow(
                        "Автоматически убирать старые чаты в архив, когда активных больше 20",
                        settings.autoArchive,
                        vm::setAutoArchive
                    )
                    SwitchRow(
                        "Автоматически удалять чаты из архива через 180 дней",
                        settings.autoCleanup,
                        vm::setAutoCleanup
                    )
                    TextButton(onClick = onOpenArchive) { Text("Открыть архив чатов") }
                    TextButton(onClick = vm::cleanupNow) { Text("Удалить просроченные чаты из архива сейчас") }
                }
            }
            item(key = "export") {
                SectionCard("Экспорт", "Что сохранять в файл вместе с перепиской.") {
                    SwitchRow(
                        "Добавлять служебные данные (модель, даты, токены)",
                        settings.exportMetadata,
                        vm::setExportMetadata
                    )
                }
            }
            item(key = "logs") {
                SectionCard("Логи", "Журнал событий и ошибок хранится в текстовом файле aidesk.log. Ключи доступа и текст переписки в лог не записываются.") {
                    TextButton(onClick = { shareLog(context) }) { Text("Поделиться логом") }
                    TextButton(
                        onClick = {
                            AppLogger.clear(context)
                            Toast.makeText(context, "Лог очищен", Toast.LENGTH_SHORT).show()
                        }
                    ) { Text("Очистить лог") }
                }
            }
            item(key = "update") {
                SectionCard("Обновления", "Проверка обновлений по воздуху и установка новой версии.") {
                    TextButton(onClick = onOpenUpdate) { Text("Открыть обновления") }
                }
            }
            item(key = "help") {
                SectionCard("Как пользоваться", "Краткая памятка по чатам, вложениям, терминалу, режимам ИИ и ограничениям.") {
                    TextButton(onClick = { showHelp = true }) { Text("Открыть памятку") }
                }
            }
            item(key = "about") {
                SectionCard("О приложении") {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        AnimatedAppLogo(Modifier.size(64.dp))
                    }
                    Spacer(Modifier.height(DesignTokens.spaceS))
                    Text("AI Desk, версия ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Ключи доступа хранятся только на этом устройстве в защищённом хранилище Android. Приложение отправляет данные только выбранному вами сервису ИИ.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (BuildConfig.DEBUG) {
                item(key = "debug") {
                    SectionCard("Утечки памяти", "Встроенная проверка LeakCanary ищет утечки памяти и показывает понятный отчёт на русском. Раздел работает только в debug-сборке и не создаёт отдельного приложения.") {
                        TextButton(
                            onClick = {
                                val intent = Intent().setClassName(
                                    context,
                                    "leakcanary.internal.activity.LeakActivity"
                                )
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    Toast.makeText(
                                        context,
                                        "LeakCanary доступен только в debug-сборке",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        ) { Text("Открыть отчёт об утечках") }
                    }
                }
            }
        }
    }

    if (showHelp) {
        HelpDialog(onDismiss = { showHelp = false })
    }
}
