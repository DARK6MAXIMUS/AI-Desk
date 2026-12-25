# Техпаспорт проекта AI Desk

Документ для передачи проекта другому ИИ. Составлен по фактическому состоянию кода и git на 25.12.2026.

## 1. Коротко о проекте

- **Название:** AI Desk (Android-приложение для чатов с OpenAI-совместимыми API).
- **Каталог:** `D:\AIDesk`.
- **Пакет:** `com.adesk.app`.
- **Репозиторий:** `https://github.com/DARK6MAXIMUS/AI-Desk.git`, ветка `main`, рабочее дерево чистое, `main` совпадает с `origin/main`.
- **Версия:** `versionName = "0.2.0B"`, `versionCode = 110` (`app/build.gradle.kts`, строки 18–19).
- **Последний релиз:** тег `v0.2.0B` (после релиза 0.1.9B), GitHub Release публикуется через `release.bat`, OTA-манифест доступен.
- **Размер кода:** около 160 файлов `.kt` в `app/src/main/java/com/adesk/app`, 10 файлов тестов в `app/src/test`.
- **Последние крупные изменения 0.2.0B:** терминал и агент ИИ с режимами, лимит токенов 400 000 с настройкой, перестановка и удаление инструкций, запрет копирования в чате, обновлённые главный экран, «О чате» и «Сервисы ИИ».

## 2. Стек и сборка

- Kotlin 2.0.21, AGP 8.7.3, KSP 2.0.21-1.0.28, Gradle wrapper в корне.
- `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`, Java 17 (`app/build.gradle.kts`, строки 12, 16–17, 82–88).
- Compose (BOM 2024.12.01), Material3, Navigation Compose, Lifecycle/ViewModel Compose.
- Room 2.6.1 + KSP, DataStore Preferences 1.1.1, WorkManager 2.10.0.
- OkHttp 4.12.0 + `okhttp-sse`, kotlinx.serialization JSON 1.7.3.
- Coil 2.7.0, PDFBox-Android 2.0.27.0, AndroidX ProfileInstaller 1.4.1.
- LeakCanary 2.14 только в `debugImplementation`.
- Модули (`settings.gradle.kts`): `:app`, `:baselineprofile`, `:macrobenchmark`.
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
  - `core/design/component` — Markdown (`MarkdownParser`, `MarkdownInline`, `MarkdownContent`, `MarkdownModel`, `MarkdownCache`, `CodeBlock`), `SmoothScroll`, `FogAnimation`, `MessageContextMenu`, `PressPhysics`, `PopupStability`, `Responsive`, `EmptyState`, `HelpDialog`, `AppLogo`;
  - `core/datastore` — `SettingsDataStore` (модель `AppSettings`), `AgentMode` (режимы ИИ с терминалом), `AppTheme` (11 тем), `BubbleStyle`;
  - `core/network` — `HttpClient` (OkHttp);
  - `core/util` — `DeviceProfile`, `MemoryPolicy`, `AppLogger`, `TokenFormat`.
- `shared/` — общие данные и домен:
  - `shared/domain/model` — доменные модели (`ChatEntity`, `MessageEntity`, `AttachmentEntity`, `ProviderEntity`, `PromptEntity`, `MessageFtsEntity`, `AiModels`, `CreateChatResult`);
  - `shared/domain/usecase` — `SendMessageUseCase`, `SearchInChatUseCase`, `ExportChatUseCase`, `RecoverStaleStateUseCase`, `AttachmentPolicy`, `AttachmentReader`, `TerminalCommandParser`, `AgentCommandRunner`;
  - `shared/data/local` — `AiDeskDatabase` и DAO (`ChatDao`, `MessageDao`, `AttachmentDao`, `ProviderDao`, `PromptDao`);
  - `shared/data/repository` — `ChatRepository`, `ProviderRepository`, `PromptRepository`;
  - `shared/data/remote` — `AiApi`, `ApiError`, DTO и `AiMapper`;
  - `shared/data/usecase/ImportAttachmentUseCase.kt` — импорт вложений;
  - `shared/data/security/KeyVault.kt` — шифрование ключей API;
  - `shared/data/terminal` — `TerminalEngine` (shell `/system/bin/sh`), `TerminalHistoryStore` (общий журнал команд);
  - `shared/data/media/BackgroundStore.kt`, `shared/data/update/UpdateRepository.kt`, `shared/data/work/ArchiveCleanupWorker.kt`.
- `feature/` — 10 экранов, у каждого одинаковый каркас:
  - `<Name>Screen.kt`, `<Name>ViewModel.kt`, `<Name>UiState.kt` (`@Immutable` data class + `sealed interface <Name>Event`), `<Name>UiMapper.kt`;
  - `domain/<Name>Repository.kt` — интерфейс; `data/<Name>RepositoryImpl.kt` — реализация-делегат поверх `shared`;
  - `component/` — части экрана (только у `chat`, `home`, `settings`).
- `navigation/` — `Routes.kt` (типизированные `@Serializable` маршруты) и `AppNavHost.kt`.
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

1. **home** — список активных чатов, поиск, создание чата (провайдер, модель, промпт), архивация, экспорт, вход в меню.
2. **chat** — переписка: отправка/стрим/стоп/повтор, выбор модели, вложения, фон чата, поиск по чату, редактирование и повтор своего сообщения, контекстное меню. Крупная фича разбита на `ChatScreen`, `ChatViewModel`, `ChatViewModelFactory`, `ChatAttachmentController`, `ChatSearchController`, `ChatUiState`, `ChatUiMapper` и компоненты в `component/`.
3. **chatinfo** — информация о чате: статистика токенов, смена модели/провайдера/промпта, экспорт, архивация/удаление.
4. **archive** — архив и очистка старых чатов.
5. **providers** — сервисы ИИ: добавление, base URL, ключ (шифруется), загрузка списка моделей.
6. **prompts** — системные промпты: встроенные и пользовательские, привязка к чату.
7. **settings** — настройки: автоархив, автоочистка, метаданные экспорта, температура, лимит токенов, стриминг, размер текста чата, ширина/скругление/стиль облачков, переходы к темам, обновлениям, провайдерам, промптам, LeakCanary.
8. **themes** — выбор одной из 11 тем (6 базовых + 5 премиальных), применяется сразу через DataStore.
9. **update** — проверка OTA-манифеста, скачивание APK, установка через `FileProvider`.
10. **terminal** — ручной терминал: оболочка Android с правами приложения, рабочая папка `filesDir/terminal`, быстрые команды, журнал с источником «вы»/«ИИ», остановка команды, очистка журнала.

Промпты: `PromptEntity` получил `sortOrder` (миграция 5→6), инструкции двигаются стрелками вверх/вниз, удалять можно и встроенную инструкцию (встроенная создаётся заново только если список пуст).

Копирование в чате отключено: в меню сообщения осталось только «Изменить сообщение» для своих сообщений, `CodeBlock` без кнопки копирования, выделение в чате выключено. В диалоге редактирования `OutlinedTextField` позволяет выделять, копировать и править текст.

## 5. Данные

- **Room:** `AiDeskDatabase`, файл `aidesk.db`, `version = 6`, `exportSchema = true` (`app/schemas`). Таблицы: `providers`, `prompts`, `chats`, `messages`, `messages_fts` (FTS4), `attachments`. Миграции `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`, `MIGRATION_4_5`, `MIGRATION_5_6` описаны в `AiDeskDatabase.kt`. Режим WAL, составной индекс `messages(chatId, id)`, FTS-триггеры индексируют только сообщения со статусом `sent`.
- **DataStore:** `aidesk_settings`, модель `AppSettings` (`SettingsDataStore.kt`): `autoArchive`, `autoCleanup`, `exportMetadata`, `temperature`, `maxTokens`, `streaming`, `theme`, `chatTextScale` (0.8–1.5), `bubbleWidth` (0.6–1.0), `bubbleRadiusDp` (4–28), `bubbleStyle` (`FILLED`/`OUTLINED`), `chatTokenLimit` (по умолчанию 400 000, диапазон 10 000–2 000 000), `agentMode` (`TERMINAL`/`SAFE`/`READ`, по умолчанию `SAFE`), служебный флаг `update_checked`.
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

- `TerminalEngine` выполняет `/system/bin/sh -c <команда>` в `filesDir/terminal` с правами приложения (без root), таймаут 30 с, вывод до 64 КБ на поток, отмена через `destroyForcibly`.
- `TerminalHistoryStore` — общий журнал в памяти процесса (до 200 записей) с полями команды, вывода, кода возврата, времени, источника (`user`/`agent`).
- `AgentCommandRunner` выполняет команды из блоков ```term/```terminal, пишет каждую команду и краткий вывод в `aidesk.log`.
- `TerminalCommandParser` извлекает до 8 команд из ответа ИИ; обычные блоки ```sh/```kotlin не выполняются.
- Режимы в док-баре чата (`AgentMode`):
  - `TERMINAL` — ИИ сам выполняет команды, вывод добавляется сообщением роли `terminal`, затем ИИ получает ответ (до 2 повторных раундов);
  - `SAFE` — команды показываются в диалоге подтверждения «Выполнить / Отклонить»;
  - `READ` — команды не выполняются, показывается уведомление.
- Экран «Терминал» (`feature/terminal`) показывает журнал, ручной ввод, быстрые команды, остановку и очистку. Команды агента видны там же с пометкой «ИИ».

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
- Unit-тесты (10 файлов, пакет `com.adesk.app.domain`): `MarkdownParserTest`, `AttachmentPolicyTest`, `UiMapperTest`, `SendMessageUseCaseTest`, `SearchInChatUseCaseTest`, `DeviceProfileTest`, `AppThemeTest`, `RecoverStaleStateUseCaseTest`, `AttachmentReaderTest`, `TerminalCommandParserTest`.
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
4. **README устарел в части структуры и ограничений** (там ещё написаны `ui/`, `domain/`, `data/` и «PDF и DOCX отклоняются»). Источник истины — этот паспорт и код.
5. **Тесты.** Нет тестов миграций Room (`MigrationTestHelper`), ViewModel, Compose UI и сетевого слоя (`MockWebServer`), нет ktlint/detekt.
6. **Версии инструментов не обновлялись** по условию пользователя: AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01, `compileSdk/targetSdk = 35`.
7. **Строгие правила пользователя (I1–I10 и раздел 6) в этот файл не переписаны** — их текст задавался отдельным сообщением; новому ИИ стоит запросить/учесть актуальные правила.
8. **Терминал ограничен правами приложения:** нет root, установки пакетов и полноценного PTY Termux; каждая команда — отдельный вызов `/system/bin/sh -c`, `cd` между вызовами не сохраняется, таймаут 30 с, вывод до 64 КБ.
9. **Копирование в чате отключено намеренно:** текст правится в диалоге «Изменить сообщение» (там доступны выделение и копирование); `CodeBlock` умеет только сохранить код файлом.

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
