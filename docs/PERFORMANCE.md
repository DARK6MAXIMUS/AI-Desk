# Проверка и поддержка скорости

## 1. Baseline Profile

Baseline Profile ускоряет холодный старт и первую прокрутку чата за счёт
предварительной компиляции горячих классов.

Нужен подключённый аппарат или эмулятор с API 28+ и включённой отладкой по USB.

```powershell
.\gradlew.bat :app:generateBaselineProfile
```

После генерации профиль попадает в `app/src/main/baselineProfiles/`.
Пересобери приложение:

```powershell
.\gradlew.bat :app:assembleRelease
```

Профиль также используется при сборке варианта `benchmark` для Macrobenchmark.

## 2. Macrobenchmark

Модуль `:macrobenchmark` содержит замеры кадров и запуска:

- `StartupBenchmark` — холодный старт с Baseline Profile и без компиляции.
- `ChatBenchmark` — вход в первый чат и прокрутка переписки вверх и вниз.
- `SettingsBenchmark` — открытие настроек и прокрутка списка.
- `GenerationBenchmark` — отправка сообщения и кадры во время ответа ИИ.
  Требует настроенный сервис ИИ и хотя бы один чат; без чата сценарий
  завершается без запроса.

Запуск на подключённом устройстве или эмуляторе:

```powershell
.\gradlew.bat :macrobenchmark:connectedBenchmarkAndroidTest
```

Отчёт с `FrameTimingMetric` и `StartupTimingMetric` печатается в консоль,
трассы складываются в `macrobenchmark/build/outputs/`.

## 3. Perfetto и Android Studio Profiler

Быстрый след с устройства:

```powershell
adb shell perfetto -o /data/misc/perfetto-traces/trace.perfetto-trace -t 10s -b 64mb sched freq idle am wm gfx view binder_driver hal dalvik camera input res memory
adb pull /data/misc/perfetto-traces/trace.perfetto-trace
```

Файл открывается на https://ui.perfetto.dev. Вкладка Frame Timeline показывает
кадры дольше 16,6 мс.

В Android Studio: запусти debug-сборку, открой Profiler, выбери CPU System Trace
и запиши сценарий «вход в чат, прокрутка, набор текста, открытие настроек».
Для памяти используй Heap Dump и сравнивай с отчётами LeakCanary.

В debug-сборке включён `StrictMode`: ищи в logcat строки
`StrictMode policy violation` — они укажут на дисковые или сетевые операции
в главном потоке.

## 4. CI

Workflow `.github/workflows/android.yml` на каждый push и pull request:
компилирует приложение, тесты и benchmark-модули, запускает
`:app:testDebugUnitTest`, `:app:lintDebug` и `:app:assembleDebug`.
