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

/**
 * Подробная памятка для новичка: каждый раздел — отдельный шаг с пояснением,
 * что нажать и что произойдёт.
 */
@Composable
fun HelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Как пользоваться AI Desk") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    AnimatedAppLogo(Modifier.size(64.dp))
                }
                Spacer(Modifier.height(DesignTokens.spaceS))
                Text(
                    "AI Desk — чат с искусственным интеллектом и встроенный терминал. Ниже — короткие шаги для первого запуска.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HelpSection("1. Первый запуск")
                HelpStep(
                    "Подключите сервис ИИ",
                    "Свайпните влево от чата в раздел «Настройки» → «ИИ и сервисы» → «Сервисы ИИ» → «Добавить». Укажите название, адрес (обычно заканчивается на /v1) и ключ доступа из личного кабинета сервиса. Нажмите «Проверить связь»: появятся доступные модели."
                )
                HelpStep(
                    "Создайте чат",
                    "Свайпните вправо от чата — откроется список чатов. Нажмите «Новый чат», выберите сервис, модель и напишите название. Чат откроется в центре."
                )
                HelpStep(
                    "Напишите сообщение",
                    "Внизу чата введите вопрос и нажмите кнопку отправки. Во время ответа кнопка отправки становится кнопкой остановки."
                )

                HelpSection("2. Рабочее пространство")
                HelpTerm(
                    "Три панели",
                    "В центре — выбранный чат, слева — список чатов, справа — настройки. Потяните вправо — список чатов, потяните влево — настройки. Короткий свайп сам доводит панель до конца. В верхних панелях есть кнопки этих переходов. Системная кнопка «Назад» с боковой панели возвращает к чату."
                )
                HelpTerm(
                    "Заметки",
                    "Чат можно пометить как заметку: в списке чатов откройте меню чата (три точки) → «Пометить как заметку» или в верхнем меню чата. Заметки показываются сверху и отмечены значком."
                )

                HelpSection("3. Сообщения и копирование")
                HelpTerm(
                    "Копирование и выделение",
                    "Долгое нажатие на сообщение открывает меню: «Копировать текст», «Выделить часть текста», «Изменить сообщение» (для своих). В режиме выделения тяните маркеры, затем скопируйте через системное меню; «Назад» выходит из режима. В блоках кода есть кнопка копирования, а сам код можно выделять."
                )
                HelpTerm(
                    "Вложения",
                    "Скрепка внизу чата добавляет текст, PDF, DOCX или изображение. Документы до 20 МБ, изображения до 8 МБ. В запрос к ИИ попадает до 12 000 символов текста документов."
                )
                HelpTerm(
                    "Правка и повтор",
                    "Своё сообщение можно изменить — ИИ ответит заново. У ошибки ответа есть кнопка «Попробовать снова»."
                )

                HelpSection("4. Инструкции и лимиты")
                HelpTerm(
                    "Инструкция для ИИ",
                    "В настройках → «ИИ и сервисы» → «Инструкции для ИИ». Встроенная инструкция написана на английском и требует отвечать по-русски. Свои инструкции можно создавать, редактировать, удалять, дублировать и двигать стрелками вверх/вниз."
                )
                HelpTerm(
                    "Токены и контекст",
                    "Токен — единица текста. Общий лимит чата по умолчанию 400 000, его можно изменить в настройках, а свой лимит чата — в окне «О чате». Окно контекста модели (по умолчанию 32 000 токенов) ограничивает, сколько последних сообщений уходит в ИИ за один запрос; длинный вывод терминала обрезается."
                )

                HelpSection("5. Терминал")
                HelpStep(
                    "Как писать в терминале",
                    "Откройте «Настройки» → «Терминал и агент» → «Открыть терминал». Нажмите на область терминала — появится клавиатура. Работает настоящая PTY-сессия Termux: полноэкранные программы, цвета, прокрутка. Снизу — Esc, Tab, Ctrl, стрелки, Home, End; сверху — «Расширения», «Журнал», «Перезапустить»."
                )
                HelpStep(
                    "Расширения (пакеты)",
                    "Кнопка «Расширения» открывает каталог: «Система», «Сеть», «Диск», «Заметки», «Калькулятор». После установки команда сразу работает в терминале, например sysinfo или notes add текст. В терминале можно набрать pkg list, pkg search слово, pkg install id, pkg remove id, pkg update — результат появится в окне AI Desk."
                )
                HelpStep(
                    "Установка из файла",
                    "В окне «Расширения» нажмите «Установить из файла» и выберите .zip (внутри manifest.json и скрипт) или .sh. Файл обязательно проверяется: размер, кодировка UTF-8, отсутствие двоичных символов, безопасные пути, имена команд и синтаксис оболочкой sh -n без выполнения."
                )
                HelpStep(
                    "Режимы ИИ с терминалом",
                    "В док-баре чата чип «Режим». «Терминал»: безопасные чтения ИИ выполняет сам, остальные команды — после подтверждения, опасные (сеть, системное управление, данные приложения, рекурсивное удаление) запрещены. «Безопасно»: ИИ предлагает команды, вы подтверждаете. «Чтение»: команды не выполняются. Все команды ИИ видны в «Журнале»."
                )

                HelpSection("6. Обновления и приватность")
                HelpTerm(
                    "Обновления",
                    "«Настройки» → «Приложение» → «Обновления»: проверка и установка новой версии по воздуху. Если доступно обновление, в списке чатов появится плашка."
                )
                HelpTerm(
                    "Приватность",
                    "Ключи доступа шифруются Android Keystore и не пишутся в логи. Текст переписки в лог не попадает. Данные отправляются только выбранному вами сервису ИИ; разрешения интернета в проекте используются для запросов к нему, OTA и каталога расширений."
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Понятно") } }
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
