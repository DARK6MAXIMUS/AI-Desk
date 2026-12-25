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
import androidx.compose.ui.unit.dp
import com.adesk.app.core.design.theme.DesignTokens

@Composable
fun HelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Как пользоваться AI Desk") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    AnimatedAppLogo(Modifier.size(72.dp))
                }
                Spacer(Modifier.height(DesignTokens.spaceM))
                Text(
                    "AI Desk — это чат с искусственным интеллектом. Вы задаёте вопрос, а ИИ отвечает.",
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.height(DesignTokens.spaceM))
                HelpStep(
                    "Шаг 1. Подключите сервис ИИ",
                    "В меню нажмите «Сервисы ИИ» и выберите «Добавить». Укажите название, адрес сервиса и ключ доступа. Ключ выдаёт сам сервис в личном кабинете."
                )
                HelpStep(
                    "Шаг 2. Создайте чат",
                    "На главном экране нажмите «Новый чат», выберите сервис ИИ и модель. Модель — это «мозг», который будет отвечать."
                )
                HelpStep(
                    "Шаг 3. Напишите сообщение",
                    "Внизу чата напишите вопрос и нажмите кнопку отправки. Кнопка «Остановить ответ» прервёт генерацию."
                )
                Spacer(Modifier.height(DesignTokens.spaceM))
                Text("Что значат слова", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(DesignTokens.spaceS))
                HelpTerm("Сервис ИИ (провайдер)", "Компания или программа, которая отвечает на ваши вопросы.")
                HelpTerm("Модель ИИ", "Конкретный «мозг» сервиса. Разные модели отвечают по-разному.")
                HelpTerm("Ключ доступа (API-ключ)", "Пароль от вашего сервиса ИИ. Хранится только на этом устройстве.")
                HelpTerm("Рабочее пространство", "В центре открыт чат. Потяните вправо — откроется список чатов, потяните влево — настройки. В верхней панели чата есть кнопки списка чатов и настроек.")
                HelpTerm("Токены", "Единица измерения текста. По умолчанию один чат вмещает 400 000 токенов; общий лимит задаётся в настройках, а свой лимит чата — в окне «О чате».")
                HelpTerm("Инструкция для ИИ (промт)", "Правило, которое ИИ получает перед каждым ответом. Инструкции можно создавать, менять, удалять и двигать по порядку.")
                HelpTerm("Вложение", "Текст, PDF, DOCX или изображение, которое ИИ прочитает вместе с вашим вопросом.")
                HelpTerm("Терминал и режим ИИ", "Экран «Терминал» — настоящая интерактивная сессия (PTY) на движке Termux: работают полноэкранные программы, цвета, прокрутка, клавиши Esc, Tab, Ctrl и стрелки. В док-баре чата выберите режим. «Терминал»: безопасные команды чтения ИИ выполняет сам, остальные — только после подтверждения, опасные (сеть, системное управление, данные приложения, рекурсивное удаление) запрещены. «Безопасно»: ИИ предлагает команды, вы подтверждаете. «Чтение»: команды не выполняются. Журнал команд ИИ — в верхней панели терминала, кнопка «Журнал».")
                HelpTerm("Расширения терминала", "Кнопка «Расширения» в верхней панели терминала открывает каталог: «Система», «Сеть», «Диск», «Заметки», «Калькулятор». Установленные команды запускаются прямо в терминале, например sysinfo или notes add текст. Агент ИИ тоже может ставить и удалять расширения командами pkg install, pkg remove, pkg list.")
                HelpTerm("Копирование", "В чате копирование, экспорт и снимки экрана отключены. Чтобы изменить текст, нажмите на своё сообщение и выберите «Изменить сообщение» — в редакторе текст можно выделять, править и копировать.")
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Понятно") } }
    )
}

@Composable
private fun HelpStep(title: String, body: String) {
    Column(Modifier.padding(vertical = DesignTokens.spaceXs)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun HelpTerm(term: String, meaning: String) {
    Column(Modifier.padding(vertical = DesignTokens.spaceXs)) {
        Text(term, style = MaterialTheme.typography.labelLarge)
        Text(meaning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
