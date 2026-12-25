package com.adesk.app.feature.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import com.adesk.app.core.datastore.AgentMode
import com.adesk.app.core.datastore.AppSettings
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.feature.settings.component.ChoiceChips
import com.adesk.app.feature.settings.component.SectionCard

internal fun LazyListScope.terminalItems(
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
    item(key = "netscan") {
        Box(Modifier.animateItem()) {
            SectionCard(
                "Сканер сети",
                "TCP-порт-скан локальной сети с правами приложения: список устройств и открытых портов. " +
                    "Команда netscan доступна в терминале и агенту ИИ (всегда с подтверждением)."
            ) {
                TextButton(onClick = nav.openNetScan) { Text("Открыть сканер сети") }
            }
        }
    }
    item(key = "ssh") {
        Box(Modifier.animateItem()) {
            SectionCard(
                "SSH-клиент",
                "Подключение к серверам по SSH (JSch, без root): пароль или импортированный ключ, проверка ключа хоста, " +
                    "выполнение команд. Агенту доступна команда ssh user@host \"команда\" только с импортированным ключом."
            ) {
                TextButton(onClick = nav.openSsh) { Text("Открыть SSH-клиент") }
            }
        }
    }
    item(key = "terminal_font") {
        Box(Modifier.animateItem()) {
            SectionCard("Размер шрифта терминала", "Размер можно менять и щипком двумя пальцами прямо в терминале.") {
                ChoiceChips(
                    options = listOf("Мелкий" to 12f, "Обычный" to 14f, "Крупный" to 17f, "Очень крупный" to 20f),
                    selected = settings.terminalFontSize,
                    onSelect = vm::setTerminalFontSize
                )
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
