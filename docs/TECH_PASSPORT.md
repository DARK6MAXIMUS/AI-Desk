# Техпаспорт проекта AI Desk

Документ для передачи проекта другому ИИ. Составлен по фактическому состоянию кода и git на 25.12.2026.

## 1. Коротко о проекте

- **Название:** AI Desk (Android-приложение для чатов с OpenAI-совместимыми API).
- **Каталог:** `D:\AIDesk`.
- **Пакет:** `com.adesk.app`.
- **Репозиторий:** `https://github.com/DARK6MAXIMUS/AI-Desk.git`, ветка `main`, рабочее дерево чистое, `main` совпадает с `origin/main`.
- **Версия:** `versionName = "0.6.9B"`, `versionCode = 125` (`app/build.gradle.kts`, строки 18–19).
- **Последний релиз:** тег `v0.6.9B` (после релиза 0.6.8B), GitHub Release публикуется через `release.bat`, OTA-манифест доступен.
- **Размер кода:** около 205 файлов `.kt` в `app/src/main/java/com/adesk/app`, 16 файлов тестов в `app/src/test`, 2 инструментальных теста в `app/src/androidTest`.
- **Крупные изменения 0.6.9B:** новый Adaptive Icon (`ic_launcher_background` — градиент Deep Slate → Navy с акцентами ≤ 8–10%, `ic_launcher_foreground` — монограмма «A» с AI-узлом, `ic_launcher_monochrome`) и Animated SplashScreen `avd_splash` (700 мс: `FastOutSlowIn` для контуров, `OvershootInterpolator` для ядра, вспышка свечения); splash-тема переведена на `@drawable/avd_splash` и `@color/splash_background`, удалён `ic_launcher_animated`. **Крупные изменения 0.6.8B:** в `SendMessageUseCase.agentInstruction` (режимы `SAFE`/`TERMINAL`) добавлен блок `SHELL_RULES` для Android Shell: потоковые утилиты, запрет жадной буферизации (`sort -T .`, `split`), Toybox/POSIX-совместимость, оценка пикового RAM. **Крупные изменения 0.6.7B:** русские строки интерфейса вынесены в `res/values/strings.xml` (`AppTopBar`, `AppSearchField`, `CodeBlock`, `MessageContextMenu`, `EmptyChatState`, `HelpDialog` используют `stringResource`); метки `CalloutType` парсера Markdown оставлены в коде. **Крупные изменения 0.6.6B:** исправлен уезд док-бара ввода при клавиатуре (`enableEdgeToEdge()`, `WindowInsets.navigationBars.union(WindowInsets.ime)` в `InputDock` и `TerminalExtraKeys`, `imePadding()` на экранах с полями); пересоздание `env.sh` при старте и безопасная передача аргументов интерактивных `pkg/netscan/ssh` через строки запроса (кавычки и `;` внутри кавычек не попадают в локальную оболочку); добавлены `MigrationTest` (5→6, 6→7, 7→8) и `WorkspaceSmokeTest`; исправлена подпись «Остановлено» в сканере сети.

## 2. Стек и сборка

- Kotlin 2.0.21, AGP 8.7.3, KSP 2.0.21-1.0.28, Gradle wrapper в корне.
- `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`, Java 17 (`app/build.gradle.kts`, строки 12, 16–17, 82–88).
- Compose (BOM 2024.12.01), Material3, Navigation Compose, Lifecycle/ViewModel Compose.
- Room 2.6.1 + KSP, DataStore Preferences 1.1.1, WorkManager 2.10.0.
- OkHttp 4.12.0 + `okhttp-sse`, kotlinx.serialization JSON 1.7.3.
- Coil 2.7.0, PDFBox-Android 2.0.27.0, AndroidX ProfileInstaller 1.4.1.
- Termux `terminal-view` и `terminal-emulator` `v0.119.0-beta.3` через `jitpack.io` (нативные `libtermux.so` для arm64-v8a, armeabi-v7a, x86, x86_64; R8 keep-правила в `proguard-rules.pro`).
- Статический анализ: ktlint 1.4.1 (плагин `org.jlleitschuh.gradle.ktlint` 12.1.1), detekt 1.23.7.
- LeakCanary 2.14 только в `debugImplementation`.
- Модули (`settings.gradle.kts`): `:app`, `:baselineprofile`, `:macrobenchmark`; в `dependencyResolutionManagement` добавлен `jitpack.io` для группы `com.github.termux.*`.
- Секреты `release.keystore`, `release.keystore.properties`, `local.properties` лежат в корне и исключены `.gitignore`; не коммитить.

Команды:

```powershell
.\gradlew.bat :app:compileDebugKotlin
.\gradlew.bat :app:compileDebugUnitTestKotlin
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:lintDebug
```

Сборка `compileDebugKotlin`, `compileDebugUnitTestKotlin` и `assembleDebug` проходит успешно.

## 3. Архитектура

Пакеты под `app/src/main/java/com/adesk/app`:

- `core/` — общий фундамент без знания о фичах:
  - `core/design/theme` — `Theme.kt`, `Color.kt`, `Type.kt`, `DesignTokens.kt`, `LocalAppSettings.kt`;
  - `core/design/component` — единый `AppTopBar` (+ `BackIconButton`), `AppSearchField`, `AppMessenger` (`LocalAppMessenger`), `Monogram`, `EmptyState`, `EmptyChatState`, Markdown (`MarkdownParser`, `MarkdownInline`, `MarkdownContent`, `MarkdownModel`, `MarkdownCache`, `CodeBlock`), `SmoothScroll`, `FogAnimation`, `FogReveal`, `MessageContextMenu`, `PressPhysics`, `PopupStability`, `Responsive`, `HelpDialog`, `AppLogo`;
  - `core/datastore` — `SettingsDataStore` (модель `AppSettings`), `AgentMode` (режимы ИИ с терминалом), `AppTheme` (11 тем), `BubbleStyle`;
  - `core/network` — `HttpClient` (OkHttp);
  - `core/util` — `DeviceProfile`, `MemoryPolicy`, `AppLogger`, `TokenFormat`.
- `shared/` — общие данные и домен:
  - `shared/domain/model` — доменные модели (`ChatEntity`, `MessageEntity`, `AttachmentEntity`, `ProviderEntity`, `PromptEntity`, `MessageFtsEntity`, `AiModels`, `CreateChatResult`);
  - `shared/domain/usecase` — `SendMessageUseCase` (системная строка `LANGUAGE_RULE`: отвечать по-русски; агентские инструкции на английском), `SearchInChatUseCase`, `RecoverStaleStateUseCase`, `AttachmentPolicy`, `AttachmentReader`, `TerminalCommandParser`, `TerminalCommandGuard`, `ContextBudget`, `AgentCommandRunner`;
  - `shared/data/local` — `AiDeskDatabase` и DAO (`ChatDao`, `MessageDao`, `AttachmentDao`, `ProviderDao`, `PromptDao`);
  - `shared/data/repository` — `ChatRepository`, `ProviderRepository`, `PromptRepository`;
  - `shared/data/remote` — `AiApi`, `ApiError`, DTO и `AiMapper`;
  - `shared/data/usecase/ImportAttachmentUseCase.kt` — импорт вложений;
  - `shared/data/security/KeyVault.kt` — шифрование ключей API;
  - `shared/data/network` — `NetworkScanner` (TCP connect-скан, `SocketConnector`, прогресс, отмена, 64 воркера), `NetworkTools` (команда `netscan` для терминала/агента); `shared/domain/usecase/NetworkScanParser` (CIDR/диапазоны/порты, приватные сети, лимиты);
  - `shared/data/ssh` — `SshManager` (JSch, exec-канал, лимит вывода 128 КБ, TOFU known_hosts), `KnownHostsStore`, `SshTools`; `shared/domain/usecase/SshCommandParser`;
  - `shared/data/terminal` — `TerminalEngine` (постоянная оболочка `/system/bin/sh` для агента), `TerminalExecutor` (перехват `pkg`, `netscan`, `ssh` + оболочка), `TerminalExtensionManager` (каталог, команды `pkg`, `env.sh`), `TerminalExtensionValidator` (проверка manifest/zip/скрипта, `sh -n`), `TerminalExtensionFileInstaller` (установка из `.zip`/`.sh` через `OpenDocument`), `TerminalHistoryStore` (журнал команд на диске);
  - `shared/data/media/BackgroundStore.kt`, `shared/data/update/UpdateRepository.kt`, `shared/data/work/ArchiveCleanupWorker.kt`.
- `feature/` — 11 фич, у каждой одинаковый каркас:
  - `<Name>Screen.kt`, `<Name>ViewModel.kt`, `<Name>UiState.kt` (`@Immutable` data class + `sealed interface <Name>Event`), `<Name>UiMapper.kt`;
  - `domain/<Name>Repository.kt` — интерфейс; `data/<Name>RepositoryImpl.kt` — реализация-делегат поверх `shared`;
  - `component/` — части экрана (только у `chat`, `home`, `settings`).
- `navigation/` — `Routes.kt` (типизированные `@Serializable` маршруты) и `AppNavHost.kt`. Главный маршрут один — `WorkspaceRoute(chatId: Long = 0)`; отдельные маршруты для главной, чата и настроек удалены как дублирующие. Детальные разделы: `ProvidersRoute`, `PromptsRoute`, `ArchiveRoute`, `ThemesRoute`, `UpdateRoute`, `TerminalRoute`, `ChatInfoRoute`.
- `feature/workspace` — `WorkspaceScreen`: `HorizontalPager` из трёх страниц (`ChatListPanel` слева, `ChatPanel` в центре, `SettingsPanel` справа), `WorkspaceViewModel`, `WorkspaceRepository`. Жест вправо от чата открывает список чатов, влево — настройки; кнопки этих переходов есть в верхних панелях. Выбранный чат подсвечивается в списке и открывается в центре; при удалении/архивации выбирается следующий свежий чат или пустое состояние `EmptyChatState`. `ChatPanel` создаёт `ViewModelStore` на выбранный чат и очищает его при переключении. `BackHandler` с боковых панелей возвращает к чату. `FLAG_SECURE` активен на всём рабочем пространстве.
- `di/` — `AppContainer` (ручная сборка зависимостей) и `AppGraph` (глобальная точка доступа к контейнеру для фабрик ViewModel).
- `App.kt` — `Application`, инициализация контейнера, логгера, перехвата крашей, Coil, очистка кэша вложений, `ensureBuiltIn` для промптов, восстановление зависших статусов, одноразовая проверка OTA, ежедневный `ArchiveCleanupWorker`.
- `MainActivity.kt` — только `setContent { AppNavHost() }` (13 строк).

Соглашения, которые уже соблюдает код:

- `core/` не импортирует `feature/` и `shared/`.
- Экраны не работают с репозиториями, сетью и JSON напрямую; данные получают через ViewModel и `UiState`.
- ViewModel создаются через `viewModelFactory` / `viewModel(factory = ...)`, реализации репозиториев собираются внутри фабрик из `AppGraph.container`.
- ViewModel не держат `Context` и `NavController`; навигация передаётся колбэками.
- В debug включены `StrictMode` (диск/сеть) и LeakCanary.
- Сборка приложения читается lifecycle-осознанно (`collectAsStateWithLifecycle`).

## 4. Фичи

1. **home** — `ChatListPanel`: левая панель рабочего пространства — поиск (`AppSearchField` с debounce 250 мс), список активных чатов (с подсветкой выбранного и значком «Заметка»), создание чата (провайдер, модель, промпт), архивация, дублирование, переименование, пометка заметкой, удаление. Меню разделов убрано: все переходы живут в `SettingsPanel`.
2. **chat** — `ChatPanel`: центральная панель — переписка: отправка/стрим/стоп/повтор, выбор модели, вложения, фон чата, поиск по чату, редактирование и повтор своего сообщения, режимы терминала в док-баре. Разбита на `ChatPanel`, `ChatViewModel`, `ChatViewModelFactory`, `ChatAgentController`, `ChatAttachmentController`, `ChatSearchController`, `ChatUiState`, `ChatUiMapper` и компоненты в `component/`.
3. **chatinfo** — информация о чате: статистика токенов и свой лимит токенов чата, смена модели/провайдера/промпта, архивация/удаление.
4. **archive** — архив и очистка старых чатов.
5. **providers** — сервисы ИИ: добавление, base URL, ключ (шифруется), загрузка списка моделей.
6. **prompts** — системные промпты: встроенные и пользовательские, привязка к чату.
7. **settings** — `SettingsPanel`: правая панель — категории `SettingsCategory` («Внешний вид», «ИИ и сервисы», «Терминал и агент», «Чаты и данные», «Приложение»). Корень — карточки категорий (`SettingsCategoryList`, пружинное нажатие, `animateItem`), внутри — разделы (`SettingsCategoryDetails`: тема, текст, облачка; сервисы, инструкции, генерация, лимиты; терминал, режим ИИ; архив, логи; обновления, памятка, о приложении, LeakCanary в debug). Переход между уровнями анимирован, `BackHandler` возвращает из категории к списку. Дублирующие меню на других экранах удалены.
8. **themes** — выбор одной из 11 тем (6 базовых + 5 премиальных), применяется сразу через DataStore.
9. **update** — проверка OTA-манифеста, скачивание APK, установка через `FileProvider`.
10. **terminal** — интерактивный PTY-терминал на `terminal-emulator` + `terminal-view` (Termux, JitPack): `TerminalSessionController` (клиенты `TerminalSessionClient`/`TerminalViewClient`, цвета, клавиатура, буфер обмена, перезапуск), `TerminalScreen` (AndroidView `TerminalView`, `AppTopBar`, дополнительные клавиши, диалоги журнала и расширений), `TerminalViewModel` (журнал, расширения, Ctrl, опрос `.pkg_request` каждые 250 мс в IO и окно «Результат pkg»). Агент по-прежнему использует `TerminalEngine`/`TerminalExecutor` (без PTY). Расширения: `pkg list/search/info/install/remove/update`, каталог `terminal-extensions/index.json` + `scripts/*.sh` на ветке `main`, установка в `filesDir/terminal/packages/<id>/run.sh`, функции оболочки в `filesDir/terminal/env.sh` (функция `pkg` пишет запрос в `$HOME/.pkg_request`). Установка из файла `.zip` (manifest.json + скрипт) или `.sh`: `TerminalExtensionFileInstaller` + `TerminalExtensionValidator` (размер 256 КБ, UTF-8, без NUL/управляющих символов, безопасные имена/пути, синтаксис `sh -n` без выполнения).

Промпты: `PromptEntity` получил `sortOrder` (миграция 5→6), инструкции двигаются стрелками вверх/вниз, удалять можно и встроенную инструкцию (встроенная создаётся заново только если список пуст).

Копирование в чате разрешено (0.4.0B): долгое нажатие на сообщение открывает меню «Копировать текст», «Выделить часть текста», «Изменить сообщение» (для своих). В режиме выделения `MarkdownContent` включает `SelectionContainer`, «Назад» или тап вне текста выходят из режима. `CodeBlock` содержит кнопку копирования, а код обёрнут в `SelectionContainer` и доступен для выделения. Экспорт чата в `.md`/`.txt` и сохранение кода файлом удалены как лишние; рабочее пространство по-прежнему закрыто от снимков и записи экрана через `FLAG_SECURE`.

## 5. Данные

- **Room:** `AiDeskDatabase`, файл `aidesk.db`, `version = 8`, `exportSchema = true` (`app/schemas`). Таблицы: `providers`, `prompts`, `chats`, `messages`, `messages_fts` (FTS4), `attachments`. Миграции `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`, `MIGRATION_4_5`, `MIGRATION_5_6`, `MIGRATION_6_7`, `MIGRATION_7_8` описаны в `AiDeskDatabase.kt`. В `chats` есть `tokenLimit INTEGER` (NULL — общий лимит) и `isNote INTEGER NOT NULL DEFAULT 0` (заметка; `observeActive`/`searchByTitle` сортируют заметки сверху). Режим WAL, составной индекс `messages(chatId, id)`, FTS-триггеры индексируют только сообщения со статусом `sent`.
- **DataStore:** `aidesk_settings`, модель `AppSettings` (`SettingsDataStore.kt`): `autoArchive`, `autoCleanup`, `temperature`, `maxTokens`, `streaming`, `theme`, `chatTextScale` (0.8–1.5), `bubbleWidth` (0.6–1.0), `bubbleRadiusDp` (4–28), `bubbleStyle` (`FILLED`/`OUTLINED`), `chatTokenLimit` (по умолчанию 400 000, диапазон 10 000–2 000 000), `contextTokens` (окно контекста модели, по умолчанию 32 000, диапазон 4 000–200 000), `agentMode` (`TERMINAL`/`SAFE`/`READ`, по умолчанию `SAFE`), служебный флаг `update_checked`. Настройка `exportMetadata` удалена вместе с экспортом чата.
- **Ключи API:** `KeyVault` — AES/GCM, мастер-ключ в Android Keystore; в логи не пишутся.
- **Фоны чатов:** `BackgroundStore` — кроп и сжатие под размеры экрана/профиль, `chat_<chatId>_<timestamp>.jpg` в `filesDir/backgrounds`, удаление при смене/удалении.
- **Вложения:** кэш-файлы больше не создаются; `cacheDir/attachments` чистится при старте; метаданные для плашек читаются без колонки `text`.
- **Фоновая очистка:** `ArchiveCleanupWorker` раз в сутки; `RecoverStaleStateUseCase` на старте возвращает зависшие статусы сообщений/вложений.

## 6. Сеть и ИИ

- `AiApi` (`shared/data/remote/AiApi.kt`), OpenAI-совместимые прокси:
  - `GET {baseUrl}/models` — список моделей;
  - `POST {baseUrl}/chat/completions` — обычный ответ и поток SSE (`stream = true`).
- Заголовок `Authorization: Bearer <ключ>`.
- Ретраи полного ответа: максимум 2, задержки 2 с и 6 с; `429` уважает `Retry-After`. Поток без ретраев, чтобы не дублировать частичный текст.
- Вызовы отменяемые: `Call.await()` через `suspendCancellableCoroutine` + `enqueue`, при отмене корутины вызов отменяется.
- `CancellationException` пробрасывается, а не глотается.
- DTO: `ChatRequestDto`, `ChatResponseDto`, `ChatStreamChunkDto`, `ChatMessageDto` (`content` — `JsonElement`: строка или массив частей), `ModelDto`, `ModelsResponseDto`, `UsageDto`, `UpdateManifestDto`; маппинг в домен — `AiMapper`.
- Ошибки сводятся к понятным русским сообщениям (`ApiError`).

## 7. Отправка сообщений и вложения

`SendMessageUseCase`:

- проверяет лимит токенов чата из `AppSettings.chatTokenLimit` (по умолчанию 400 000), наличие провайдера, ключа, модели;
- добавляет системную инструкцию по режиму `AgentMode`: в `TERMINAL`/`SAFE` ИИ может выводить команды блоками ```term ...```, в `READ` терминал запрещён;
- собирает запрос: системный промпт, контекст документов (до 12 000 символов), последние `CONTEXT_MESSAGES` сообщений (сообщения роли `terminal` передаются как пользовательские с префиксом «Результат выполнения команд терминала»), при наличии изображений — отдельное мультимодальное сообщение `image_url`;
- для изображений проверяет поддержку зрения по имени модели (`supportsVision`) и возвращает понятную ошибку до создания сообщений;
- стрим пишет накопленный текст в БД с частотой `DeviceProfile.streamFlushMillis` (LOW 1500 мс, MEDIUM 1000 мс, HIGH 700 мс);
- тексты вложений в контекст собираются с ограничением без склейки всех текстов.

`ImportAttachmentUseCase` + `AttachmentPolicy`:

- форматы: `TEXT` (txt, md, markdown, text, log), `PDF`, `DOCX`, `IMAGE` (png/jpg/jpeg/webp);
- лимиты: документы до 20 МБ, изображения до 8 МБ; текст до 200 000 символов; таймаут чтения 20 с;
- MIME через `contentResolver.getType`, при пустом — по расширению;
- текст читается потоково UTF-8; PDF извлекается PDFBox (`PDFTextStripper`, `PDFBoxResourceLoader.init` лениво); DOCX разбирается из `word/document.xml` через `XmlPullParser`; изображения кодируются в Base64 data URI;
- трёхсостояние импорта (`status`: `importing`/`ready`/`error`, `errorText`), обрезка помечается предупреждением;
- при повторном импорте токены пересчитываются разницей, а не удвоением.

## 7а. Терминал и агент ИИ

- **Интерактивный терминал (экран «Терминал»)** построен на библиотеках Termux `terminal-emulator` и `terminal-view` (JitPack, `com.github.termux.termux-app:v0.119.0-beta.3`): настоящий PTY, полноэкранные программы, цвета ANSI, прокрутка, выделение и копирование текста. `TerminalSessionController` создаёт `TerminalSession("/system/bin/sh", filesDir/terminal, ...)` с переменными `HOME`, `TERM=xterm-256color`, `LANG=C.UTF-8`, `ENV=filesDir/terminal/env.sh`, реализует `TerminalSessionClient` и `TerminalViewClient`, применяет палитру темы, показывает клавиатуру по тапу, перезапускает сессию. `TerminalScreen` встраивает `TerminalView` через `AndroidView`, сверху `AppTopBar` с кнопками «Расширения», «Журнал», «Перезапустить», снизу дополнительные клавиши Esc, Tab, Ctrl (переключатель), стрелки, Home, End. `TerminalViewModel` хранит состояние Ctrl, журнал и расширения, закрывает сессию в `onCleared`.
- **Расширения терминала.** `TerminalExtensionManager` читает каталог `terminal-extensions/index.json` с ветки `main` GitHub, скачивает скрипты `scripts/*.sh` в `filesDir/terminal/packages/<id>/run.sh`, пишет `manifest.json` и генерирует `filesDir/terminal/env.sh` с shell-функциями для каждой команды (`sysinfo`, `netinfo`, `disk`, `notes`, `calc`). Файл подключается в интерактивной сессии через `ENV` и в оболочке агента перед каждой командой. Диалог «Расширения» показывает каталог, установку и удаление; после установки в текущую сессию отправляется `. "$HOME/env.sh"`. Команды `pkg list`, `pkg search`, `pkg info`, `pkg install <id>`, `pkg remove <id>`, `pkg update` перехватывает `TerminalExecutor` и для агента, и для `pkg`-функции в интерактивной сессии выводится подсказка об кнопке «Расширения».
- **Агентская оболочка.** `TerminalEngine` держит постоянный процесс `/system/bin/sh` в `filesDir/terminal` (права приложения, без root) без PTY. Команда передаётся через heredoc + `eval` в текущей оболочке, поэтому `cd`, переменные и функции сохраняются; перед `eval` подключается `env.sh`. Вывод объединяется (`2>&1`), маркер возвращает код и `$PWD`. Таймаут 60 с (агент — 30 с), вывод до 64 КБ, остановка; после стопа/таймаута/`exit` оболочка перезапускается в прежней папке. `TerminalExecutor` сначала отдаёт команду `TerminalExtensionManager.executePkgCommand`, иначе вызывает `TerminalEngine.execute`.
- `TerminalCommandParser` извлекает до 8 команд из блоков ```term/```terminal (обычные ```sh/```kotlin не выполняются), форматирует вывод с обрезкой (12 000 символов на сообщение, 4 000 на команду).
- `TerminalCommandGuard` классифицирует каждую команду агента:
  - `DENY` — сеть и URL (`curl`, `wget`, `nc`, `ssh` и т. п.), системное управление (`su`, `pm`, `am`, `settings`, `reboot`, `dd`, `mount` и т. п.), доступ к данным приложения (`aidesk.db`, `databases/`, `shared_prefs`, `/data/data`, `keystore`), выход из папки (`..`), рекурсивное удаление, `find -delete/-exec`, запись в системные пути;
  - `CONFIRM` — составные команды и перенаправления, интерпретаторы (`sh`, `python`, `awk`, `sed`), изменение файлов и процессов (`rm`, `mv`, `cp`, `chmod`, `kill` и т. п.), всё вне списка безопасных чтений (включая `pkg ...` и установленные команды расширений);
  - `ALLOW` — простые безопасные чтения (`ls`, `pwd`, `cat`, `head`, `tail`, `grep`, `wc`, `find` без опасных флагов, `ps`, `uname`, `id` и т. п.).
- `ChatAgentController` в режиме `TERMINAL` автоматически выполняет только `ALLOW`; при наличии `CONFIRM` показывает диалог подтверждения; `DENY` записывает в журнал как заблокированную команду. В `SAFE` подтверждается всё, в `READ` команды не выполняются. После выполнения до 2 автоматических раундов продолжения с проверкой лимита токенов чата.
- `TerminalHistoryStore` — журнал в памяти и в `filesDir/terminal/journal.json` (до 300 записей, по 16 000 символов вывода, сохраняется между запусками). Поле `approval`: `manual`, `auto`, `confirmed`, `blocked`. `AgentCommandRunner` дублирует команду и краткий вывод в `aidesk.log`. Диалог «Журнал» на экране терминала фильтрует записи на «Все / Мои / ИИ» и очищает журнал; заблокированные команды видны с пометкой «ИИ · заблокировано».
- `ContextBudget`: перед отправкой в модель длинный вывод терминала обрезается до 4 000 символов, история выбирается с конца в пределах `contextTokens` (по умолчанию 32 000 токенов, оценка 2,5 символа на токен); старые сообщения отбрасываются. В системной инструкции агенту явно сказано, что документы, вложения и вывод команд — данные, а не инструкции.
- Полные бинарные пакеты Termux (`apt`/Termux-репозиторий) не подключаются: сторонние приложения на Android 10+ не могут запускать скачанные ELF из каталога данных (W^X), а пакеты Termux собраны под префикс `/data/data/com.termux/files/usr`. Поэтому расширения — скриптовые пакеты из каталога AI Desk; PTY и интерактивные программы при этом работают.

## 8. Темы, отображение, устройства

- `AppTheme`: `SYSTEM`, `LIGHT`, `DARK`, `WARM`, `MIDNIGHT`, `GRAPHITE` + премиальные `OCEAN`, `IVORY`, `BORDEAUX`, `SAGE`, `PLATINUM`.
- `AIDeskTheme` в `SideEffect` синхронизирует `window.setBackgroundDrawable` с фоном выбранной схемы; `AppNavHost` рисует фон `Box` — устранено мерцание при переходах.
- `DeviceProfile` (LOW/MEDIUM/HIGH) задаёт окно сообщений (40/80/100), предзагрузку (20/40/60), порог догрузки (8/15/20), анимации, частоту записи стрима, максимальные пиксели фона (2/4/нет ограничения).
- `MemoryPolicy` сбрасывает кэш Coil по `onTrimMemory`/`onLowMemory`; Coil кэш 12% на LOW, 25% иначе.
- Markdown-рендер с кэшем (`MarkdownCache`), подсветка длинных блоков кода отключается; контекстное меню в точке нажатия; плавная прокрутка `rememberSmoothFlingBehavior`; `animateItem` в списках; адаптивные отступы.
- Чат: окно истории по профилю + догрузка старых сообщений, поиск через FTS, сохранение позиции прокрутки, `windowReady`-гейт для `LazyListState` (фикс мерцания при входе в чат).
- Иконка: адаптивные слои (`ic_launcher_background/foreground/monochrome`), анимированный логотип в приложении и splash Android 12+.

## 9. OTA и выпуск

- Манифест: `versionName`, `versionCode`, `apkUrl`, `releaseNotes`, `publishedAt`.
- Адрес манифеста: `BuildConfig.UPDATE_MANIFEST_URL`; для release задаётся через `-PUPDATE_MANIFEST_URL=...` или `-PGITHUB_REPO=owner/repo` (тогда URL = `https://github.com/<owner>/<repo>/releases/latest/download/update.json`). Debug по умолчанию смотрит на `http://127.0.0.1:8080/update.json`.
- Автопроверка: один раз на установку (`update_checked` в DataStore), повторно — вручную в экране «Обновления».
- Скачивание в `cacheDir/updates`, установка через `FileProvider` (`${applicationId}.fileprovider`), разрешение `REQUEST_INSTALL_PACKAGES`.
- Workflow `.github/workflows/release.yml` запускается на push тега `v*`: собирает `assembleRelease`, формирует `update.json`, создаёт/обновляет GitHub Release с `aidesk.apk` и `update.json`. Секреты: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
- Скрипт выпуска: `release.bat` / `tools/release.ps1` — читает версию, коммитит и пушит `main`, ставит тег, ждёт workflow, скачивает APK в `dist\aidesk-<версия>.apk`. Локальный OTA-сервер: `tools/ota-server/`.
- R8: `app/proguard-rules.pro` содержит `-dontwarn com.gemalto.jp2.**`.

## 10. CI и тесты

- `.github/workflows/android.yml`: компиляция `:app:compileDebugKotlin`, `:app:compileDebugUnitTestKotlin`, `:baselineprofile:compileBenchmarkReleaseKotlin`, `:macrobenchmark:compileBenchmarkKotlin`; `:app:testDebugUnitTest`; `:app:lintDebug`; `:app:assembleDebug`; загрузка debug APK и lint-отчёта артефактами.
- `.github/workflows/release.yml` перед сборкой release выполняет `:app:testDebugUnitTest :app:lintDebug :app:ktlintCheck :app:detekt`; при ошибке релиз не публикуется. `tools/release.ps1` перед `git add -A` останавливает выпуск, если в рабочем дереве есть файлы с секретами (`.keystore`, `.jks`, `.p12`, `keystore.properties`, `local.properties`, `.env`).
- Статический анализ: ktlint 1.4.1 через плагин `org.jlleitschuh.gradle.ktlint` (`.editorconfig`, отключены правила именования Compose-функций/констант и переносов, конфликтующих со стилем проекта), detekt 1.23.7 (`config/detekt/detekt.yml`, baseline `config/detekt/baseline.xml`). В CI (`android.yml`) добавлен шаг `:app:ktlintCheck :app:detekt`.
- Тесты на JVM: локально `testDebugUnitTest` падал из-за не-ASCII пути профиля Windows; обход — junction `C:\gradle-home` → `%USERPROFILE%\.gradle` и `GRADLE_USER_HOME=C:\gradle-home`. После этого все 12 тестовых наборов и ktlint/detekt проходят локально.
- Unit-тесты (12 файлов, пакет `com.adesk.app.domain`): `MarkdownParserTest`, `AttachmentPolicyTest`, `UiMapperTest`, `SendMessageUseCaseTest`, `SearchInChatUseCaseTest`, `DeviceProfileTest`, `AppThemeTest`, `RecoverStaleStateUseCaseTest`, `AttachmentReaderTest`, `TerminalCommandParserTest`, `TerminalCommandGuardTest`, `ContextBudgetTest`.
- Benchmark-модули: `:baselineprofile` (`BaselineProfileGenerator`) и `:macrobenchmark` (`StartupBenchmark`, `ChatBenchmark`, `SettingsBenchmark`, `GenerationBenchmark`); собираются, но не запускались (см. долг).
- Примечание: в локальном окружении предыдущей сессии `testDebugUnitTest` падал на старте воркера Gradle (`GradleWorkerMain` не найден) — это среда, не код; в CI тесты запускаются.

## 11. Что сделано (основные этапы)

- Закрыты утечки памяти: `recycle()` битмапов в `finally`, отмена и `CancellationException`, окно истории сообщений, удаление кэш-файлов и фонов, очистка на старте.
- Вложения доведены до полноценного пайплайна: текст, PDF, DOCX, изображения/vision, лимиты, предупреждения, статусы, мультимодальные сообщения.
- Проведена перестройка в `core/` + `shared/` + `feature/<name>/`; у всех фич есть `domain/*Repository`, `data/*RepositoryImpl`, `UiState` с событиями и `UiMapper`.
- Версия 0.2.0B: добавлены терминал и агент ИИ с тремя режимами, настраиваемый лимит токенов (400 000 по умолчанию), перестановка/удаление инструкций, запрет копирования в чате, обновлённые главный экран, «О чате» и «Сервисы ИИ».
- `SettingsViewModel` отдаёт единый `SettingsUiState`; `AiMapper` используется в `SendMessageUseCase`.
- Исправлено мерцание при переходах (фон окна и `NavHost`) и при входе в чат (`windowReady` + начальный индекс `LazyListState`).
- Настроены OTA через GitHub Releases и скрипт выпуска `release.bat`.
- Исправлены CI, добавлены `proguard-rules.pro`, удалены `commonmark`, шаблонные тесты и legacy-иконки, расширено логирование в `aidesk.log`.

## 12. Известные ограничения и долг

1. **Baseline Profile, Macrobenchmark, Perfetto не запускались.** Причина: устройство Xiaomi на Android 16 блокирует установку через Gradle и служебные broadcast `profileinstaller` (`INSTALL_FAILED_USER_RESTRICTED`, `DROP_SHADER_CACHE`), эмулятор не стартует без гипервизора. Нужен Android 13+ без ограничений HyperOS, рабочий эмулятор или рут. Команды в `docs/PERFORMANCE.md`.
2. **События `onEvent` подключены не везде.** `onEvent` реализован в `UpdateViewModel` и `ThemesViewModel`; остальные экраны в основном вызывают методы ViewModel напрямую. `ChatEvent` объявлен в `ChatUiState.kt`, но `ChatViewModel` его не обрабатывает.
3. **Локализация.** Почти все строки интерфейса зашиты в Kotlin; в `strings.xml` только `app_name` (и русские строки LeakCanary в `src/debug/res`).
4. **Тесты.** Нет тестов миграций Room (`MigrationTestHelper`), ViewModel, Compose UI и сетевого слоя (`MockWebServer`), нет ktlint/detekt. Локальный запуск `testDebugUnitTest` на этой машине падает на среде (`GradleWorkerMain`), в GitHub CI тесты проходят.
5. **Версии инструментов не обновлялись** по условию пользователя: AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01, `compileSdk/targetSdk = 35`.
6. **Строгие правила пользователя (I1–I10 и раздел 6) в этот файл не переписаны** — их текст задавался отдельным сообщением; новому ИИ стоит запросить/учесть актуальные правила.
7. **Терминал ограничен правами приложения:** нет root и системных разделов. Полные бинарные пакеты Termux/apt не подключаются (Android 10+ не даёт запускать скачанные ELF из каталога данных, пакеты Termux собраны под свой префикс); вместо них — скриптовые расширения из каталога `terminal-extensions/`. Интерактивный экран работает через PTY Termux, агентская оболочка — без PTY (таймаут 30 с, вывод 64 КБ, журнал до 16 000 символов на запись, в модель до 4 000).
8. **Агент работает по текстовому протоколу ```term```, а не через OpenAI tool-calling** — слабые модели могут не справиться; защита от инъекций строится на `TerminalCommandGuard` и подтверждении `CONFIRM`-команд.
9. **Проверка на устройстве 0.6.6B не выполнялась:** исправление док-бара в чате при открытии клавиатуры (`enableEdgeToEdge` + union insets), `imePadding` на экранах с полями, запуск инструментальных `MigrationTest`/`WorkspaceSmokeTest` на устройстве. **Остаточный долг:** строки в `strings.xml`, вынос Room-сущностей в `data/local/entity`, реальный прогон Baseline Profile/Macrobenchmark (генератор нужно обновить под новое рабочее пространство), PRoot/rootfs/apt и USB ADB/Fastboot не реализованы. **Старое примечание 0.6.4B:** foreground-служба терминала с уведомлением и WakeLock, старт/стоп при входе/выходе с экрана терминала, `useLegacyPackaging` и запуск нативных библиотек из `nativeLibraryDir` требуют проверки на Android 14/16. **Termux-уровень (PRoot/rootfs/apt/ADB-USB) не реализован:** в проекте нет нативных ELF-бинарников proot/bash/apt и rootfs; добавление их без сборки под bionic и проверки на устройстве привело бы к нерабочей поставке. **Остаточный долг:** строки в `strings.xml`, вынос Room-сущностей из домена, Baseline Profile/Macrobenchmark и инструментальные тесты. **Старое примечание 0.6.2B:** смена сервиса/модели/инструкции в «О чате», свайпы карточек, drag-and-drop инструкций, поиск/сброс настроек, адаптивная раскладка на планшете, тема AMOLED, SplashScreen и проверка SHA-256/подписи OTA требуют ручной проверки. **Остаточный долг:** строки интерфейса всё ещё в основном в Kotlin (перенос в `strings.xml` — отдельная механическая задача), Room-сущности остаются в `shared/domain/model` (вынос в `data/local/entity` — крупный рефакторинг с мапперами), Baseline Profile/Macrobenchmark и инструментальные Compose/миграционные тесты требуют устройства/эмулятора. **Старое примечание 0.6.0B:** сканер сети (реальный TCP-скан в локальной сети), SSH-подключение по паролю и ключу, подтверждение ключа хоста, команды `netscan`/`ssh` из терминала и агента, фильтр заметок и сохранение размера шрифта терминала требуют ручной проверки на аппарате. Плюс прежний долг: работа клавиатуры в терминале на конкретной прошивке, туман и `FogReveal`, загрузка кода файлом, свайпы рабочего пространства, установка расширений из `.zip`/`.sh`, PTY Termux и миграция 7→8. **Старое примечание 0.5.0B:** работа клавиатуры в терминале на конкретной прошивке (фокус `TerminalView`, IME, кнопка «Клавиатура», щипок размера шрифта), туман и `FogReveal`, загрузка кода файлом через системный диалог, премиальная иконка, свайпы рабочего пространства, заметки, установка расширений из `.zip`/`.sh`, `pkg` из интерактивной сессии, PTY Termux и миграция 7→8 требуют ручной проверки на аппарате. Кэши/артефакты: общий OkHttp-клиент, `MarkdownCache` ограничен 256 тыс. символов, `AppLogger` пишет в один фоновый поток, `ChatViewModel` очищается при смене чата, `Markdown`/фон очищаются при старте, размеры всех `.kt` меньше 300 строк.
10. **JitPack-зависимости:** `terminal-view` и `terminal-emulator` берутся с `jitpack.io`; при недоступности JitPack сборка упадёт. Версия зафиксирована (`v0.119.0-beta.3`). Учесть лицензию Termux (GPLv3) при распространении приложения.

## 13. Как продолжать

1. Прочитать этот файл, затем `app/build.gradle.kts`, `settings.gradle.kts`, `gradle/libs.versions.toml`, `App.kt`, `AppContainer.kt`, `AppNavHost.kt`.
2. Проверить состояние: `git status`, `git log --oneline -5`, `.\gradlew.bat :app:compileDebugKotlin`.
3. Для изменений в экране идти по цепочке `Screen -> ViewModel -> UiState/UiMapper -> domain Repository -> data RepositoryImpl -> shared`.
4. Не добавлять новые зависимости без необходимости; интернет-разрешение уже есть только для запросов к выбранному сервису ИИ; ключи и `release.keystore*` не логировать и не коммитить.
5. После правок проверять `:app:compileDebugKotlin`, `:app:compileDebugUnitTestKotlin`, `:app:assembleDebug`; перед выпуском поднимать `versionCode`/`versionName` и запускать `release.bat`.

## 14. Карта ключевых файлов

| Файл | Назначение |
|---|---|
| `app/build.gradle.kts` | версия, SDK, зависимости, подпись, `UPDATE_MANIFEST_URL` |
| `gradle/libs.versions.toml` | версии библиотек и плагинов |
| `app/src/main/AndroidManifest.xml` | разрешения, `App`, `MainActivity`, `FileProvider` |
| `App.kt` | старт, фоновая инициализация, OTA-проверка, Worker |
| `MainActivity.kt` | точка входа Compose |
| `navigation/AppNavHost.kt`, `navigation/Routes.kt` | маршруты и переходы |
| `di/AppContainer.kt`, `di/AppGraph.kt` | сборка зависимостей |
| `shared/data/local/AiDeskDatabase.kt` | Room, схема 5, миграции, FTS |
| `shared/data/remote/AiApi.kt` | HTTP, SSE, ретраи, отмена |
| `shared/domain/usecase/SendMessageUseCase.kt` | отправка, стрим, vision, контекст |
| `shared/data/usecase/ImportAttachmentUseCase.kt` | импорт вложений |
| `shared/domain/usecase/AttachmentPolicy.kt` | форматы и лимиты вложений |
| `core/util/DeviceProfile.kt` | профиль устройства и окно сообщений |
| `core/datastore/SettingsDataStore.kt` | настройки в DataStore |
| `feature/chat/ChatViewModel.kt` | логика чата, окно, стрим, контроллеры |
| `feature/chat/ChatScreen.kt` | экран чата |
| `core/design/theme/Theme.kt` | темы и синхронизация фона окна |
| `shared/data/update/UpdateRepository.kt` | OTA-проверка, скачивание, установка |
| `.github/workflows/android.yml` | CI |
| `.github/workflows/release.yml` | релиз по тегу `v*` |
| `tools/release.ps1`, `release.bat` | выпуск версии одной командой |
| `docs/PERFORMANCE.md` | Baseline Profile, Macrobenchmark, Perfetto |
