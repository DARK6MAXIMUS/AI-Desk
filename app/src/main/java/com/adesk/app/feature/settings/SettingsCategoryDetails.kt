package com.adesk.app.feature.settings

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.adesk.app.BuildConfig
import com.adesk.app.core.datastore.AgentMode
import com.adesk.app.core.datastore.AppSettings
import com.adesk.app.core.design.component.AnimatedAppLogo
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

@Composable
internal fun SettingsCategoryDetails(
    category: SettingsCategory,
    settings: AppSettings,
    totalTokens: Long,
    vm: SettingsViewModel,
    nav: SettingsNavigation,
    onShowHelp: () -> Unit
) {
    val context = LocalContext.current
    val horizontalPadding = screenHorizontalPadding()
    LazyColumn(
        modifier = Modifier.fillMaxWidth().testTag("settings_details"),
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = DesignTokens.spaceL),
        verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceM),
        flingBehavior = rememberSmoothFlingBehavior()
    ) {
        when (category) {
            SettingsCategory.APPEARANCE -> appearanceItems(settings, vm, nav)
            SettingsCategory.AI -> aiItems(settings, totalTokens, vm, nav)
            SettingsCategory.TERMINAL -> terminalItems(settings, vm, nav)
            SettingsCategory.CHATS -> chatsItems(settings, vm, nav, context)
            SettingsCategory.APP -> appItems(nav, onShowHelp, context)
        }
    }
}

private fun LazyListScope.appearanceItems(
    settings: AppSettings,
    vm: SettingsViewModel,
    nav: SettingsNavigation
) {
    item(key = "theme") {
        Box(Modifier.animateItem()) {
            SectionCard(
                "Тема",
                "Спокойные базовые и премиальные бизнес-темы. Выбор применяется сразу ко всему приложению."
            ) {
                TextButton(onClick = nav.openThemes) { Text("Открыть темы") }
            }
        }
    }
    item(key = "text") {
        Box(Modifier.animateItem()) {
            TextScaleSection(settings = settings, onSetChatTextScale = vm::setChatTextScale)
        }
    }
    item(key = "bubbles") {
        Box(Modifier.animateItem()) {
            BubbleSection(
                settings = settings,
                onSetBubbleWidth = vm::setBubbleWidth,
                onSetBubbleRadius = vm::setBubbleRadius,
                onSetBubbleStyle = vm::setBubbleStyle
            )
        }
    }
}

private fun LazyListScope.aiItems(
    settings: AppSettings,
    totalTokens: Long,
    vm: SettingsViewModel,
    nav: SettingsNavigation
) {
    item(key = "providers") {
        Box(Modifier.animateItem()) {
            SectionCard("Сервисы ИИ", "Подключения к сервисам, ключи доступа и список моделей.") {
                TextButton(onClick = nav.openProviders) { Text("Открыть сервисы ИИ") }
            }
        }
    }
    item(key = "prompts") {
        Box(Modifier.animateItem()) {
            SectionCard(
                "Инструкции для ИИ",
                "Правила, которые ИИ получает перед каждым ответом. Встроенная инструкция просит отвечать по-русски."
            ) {
                TextButton(onClick = nav.openPrompts) { Text("Открыть инструкции для ИИ") }
            }
        }
    }
    item(key = "generation") {
        Box(Modifier.animateItem()) {
            GenerationSection(
                settings = settings,
                onSetStreaming = vm::setStreaming,
                onSetTemperature = vm::setTemperature,
                onSetMaxTokens = vm::setMaxTokens
            )
        }
    }
    item(key = "tokens") {
        Box(Modifier.animateItem()) {
            TokenLimitSection(
                settings = settings,
                totalTokens = totalTokens,
                onSetLimit = vm::setChatTokenLimit,
                onSetContext = vm::setContextTokens
            )
        }
    }
}

private fun LazyListScope.terminalItems(
    settings: AppSettings,
    vm: SettingsViewModel,
    nav: SettingsNavigation
) {
    item(key = "terminal") {
        Box(Modifier.animateItem()) {
            SectionCard(
                "Терминал",
                "Интерактивный PTY-терминал на движке Termux: полноэкранные программы, цвета, прокрутка и дополнительные клавиши. " +
                    "Внутри терминала кнопка «Расширения» ставит пакеты из каталога или из файла .zip/.sh с проверкой. " +
                    "Агент ИИ тоже может управлять расширениями командами pkg."
            ) {
                TextButton(onClick = nav.openTerminal) { Text("Открыть терминал") }
            }
        }
    }
    item(key = "agent_mode") {
        Box(Modifier.animateItem()) {
            SectionCard(
                "Режим работы ИИ с терминалом",
                "Режим можно быстро переключить в док-баре прямо в чате."
            ) {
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
    }
}

private fun LazyListScope.chatsItems(
    settings: AppSettings,
    vm: SettingsViewModel,
    nav: SettingsNavigation,
    context: Context
) {
    item(key = "archive") {
        Box(Modifier.animateItem()) {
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
                TextButton(onClick = nav.openArchive) { Text("Открыть архив чатов") }
                TextButton(onClick = vm::cleanupNow) { Text("Удалить просроченные чаты из архива сейчас") }
            }
        }
    }
    item(key = "logs") {
        Box(Modifier.animateItem()) {
            SectionCard(
                "Логи",
                "Журнал событий и ошибок хранится в файле aidesk.log. Ключи доступа и текст переписки в лог не записываются."
            ) {
                TextButton(onClick = { shareLog(context) }) { Text("Поделиться логом") }
                TextButton(
                    onClick = {
                        AppLogger.clear(context)
                        Toast.makeText(context, "Лог очищен", Toast.LENGTH_SHORT).show()
                    }
                ) { Text("Очистить лог") }
            }
        }
    }
}

private fun LazyListScope.appItems(
    nav: SettingsNavigation,
    onShowHelp: () -> Unit,
    context: Context
) {
    item(key = "update") {
        Box(Modifier.animateItem()) {
            SectionCard("Обновления", "Проверка обновлений по воздуху и установка новой версии.") {
                TextButton(onClick = nav.openUpdate) { Text("Открыть обновления") }
            }
        }
    }
    item(key = "help") {
        Box(Modifier.animateItem()) {
            SectionCard(
                "Как пользоваться",
                "Пошаговая памятка для новичка: чаты, вложения, инструкции, терминал, расширения, режимы ИИ, обновления."
            ) {
                TextButton(onClick = onShowHelp) { Text("Открыть памятку") }
            }
        }
    }
    item(key = "about") {
        Box(Modifier.animateItem()) {
            SectionCard("О приложении") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    AnimatedAppLogo(Modifier.size(64.dp))
                }
                Spacer(Modifier.height(DesignTokens.spaceS))
                Text("AI Desk, версия ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Ключи доступа хранятся только на этом устройстве в защищённом хранилище Android. " +
                        "Приложение отправляет данные только выбранному вами сервису ИИ.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    if (BuildConfig.DEBUG) {
        item(key = "debug") {
            Box(Modifier.animateItem()) {
                SectionCard(
                    "Утечки памяти",
                    "Встроенная проверка LeakCanary ищет утечки памяти и показывает отчёт. Раздел работает только в debug-сборке."
                ) {
                    TextButton(
                        onClick = {
                            val intent = Intent().setClassName(context, "leakcanary.internal.activity.LeakActivity")
                            try {
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                Toast.makeText(context, "LeakCanary доступен только в debug-сборке", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) { Text("Открыть отчёт об утечках") }
                }
            }
        }
    }
}
