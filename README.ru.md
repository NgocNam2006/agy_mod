<div align="center">

  <p>
    <a href="README.md">Tiếng Việt</a> &nbsp;&bull;&nbsp; <a href="README.en.md">English</a> &nbsp;&bull;&nbsp; <b>Русский</b>
  </p>

  <br/>

  <img src="docs/assets/logo.png" alt="Antigravity Mod" width="88" height="88" style="border-radius: 20px;" />

  # Antigravity Mod for Android (`com.agy.mod`)

  **Автономная ИИ-среда разработки с нативным запуском на Android ARM64 — обновлена до ядра и веб-интерфейса Antigravity Desktop `2.43.1`.**

  [![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://android.com)
  [![Arch](https://img.shields.io/badge/ARM64-v8.0--A%2B-blue?style=flat-square)](https://arm.com)
  [![Version](https://img.shields.io/badge/Mod_Version-4.4-blueviolet?style=flat-square)](https://github.com/NgocNam2006/agy_mod/releases)
  [![Core](https://img.shields.io/badge/Core-2.43.1-0ea5e9?style=flat-square)](https://antigravity.google/download)
  [![Package](https://img.shields.io/badge/Package-com.agy.mod-22c55e?style=flat-square)](#5-идентификаторы-и-сетевые-порты)
  [![License](https://img.shields.io/badge/License-Apache_2.0-orange?style=flat-square)](LICENSE)

  <br/>

  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/hero_dark.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/assets/hero_light.png">
    <img alt="Antigravity Mod Interface" src="docs/assets/hero_dark.png" width="100%" style="border-radius: 12px; border: 1px solid rgba(128,128,128,0.2);" />
  </picture>

</div>

> [!IMPORTANT]
> **Авторство и источник (Attribution):**  
> - **Оригинальный автор (Original Author & Upstream Port):** [werdio325-png](https://github.com/werdio325-png) — исходный репозиторий [werdio325-png/antigravity-android](https://github.com/werdio325-png/antigravity-android) (v2.4.1, лицензия **Apache 2.0**).  
> - **Автор модификации (Mod Author & Maintainer):** [NgocNam2006](https://github.com/NgocNam2006) — репозиторий [NgocNam2006/agy_mod](https://github.com/NgocNam2006/agy_mod) (обновление ядра и UI до **2.43.1**, исправления TLS/HTTP2/i18n/UI и автоматизация сборки через GitHub Actions).

---

## 1. Обзор (Overview)

**Antigravity Mod for Android** — это продолжение и обновление проекта [antigravity-android](https://github.com/werdio325-png/antigravity-android), переносящее полный опыт автономного ИИ-кодинга из актуального **Antigravity Desktop (`2.43.1` ARM64)** прямо на устройства Android.

Без PRoot, chroot и виртуализации:
- **Локальный рантайм (100% на устройстве):** ядро `language_server` (ARM64 + glibc loader), локальный WebView UI (`https://127.0.0.1:45167`), файловая система проектов, терминал (`bash`, `git`, `python`, `pkg`...), `agy-daemon` и Shizuku работают **напрямую (bare-metal)** в нативном пространстве пользователя Android (Bionic).
- **Облачный ИИ:** только инференс моделей (Gemini, Orchestrator и экономичные модели, доступные вашему аккаунту) обращается к серверам Google — полностью аналогично официальной версии для ПК.

---

## 2. Что нового в Antigravity Mod v4.4 (Core `2.43.1`)

### Крупное обновление v4.4 (13 новых функций):
* **Плавающий счётчик изменений кода (`+added / -removed`):** перетаскиваемый виджет прямо на экране (как Quick Dot), показывающий общее число добавленных/удалённых строк, нажатие открывает **Git Diff Inspector** (включается/выключается в настройках и Quick Dot).
* **Git Diff & AI Code Review Inspector:** цветной просмотр `git status` и `git diff` + отправка ИИ на ревью или генерация Commit Message в 1 клик.
* **One-Tap Project Starter и Библиотека промптов:** создание 5 шаблонов проектов (*HTML, React+Vite, Express, FastAPI, Telegram Bot*) и 8 профессиональных промптов.
* **Менеджер приложений и извлечение APK:** поиск приложений, сохранение `.apk` в `Download/`, Force Stop и заморозка через Shizuku.
* **Wi-Fi File Share (+ QR-код), Менеджер Toolchain (`pkg`), Анализатор памяти, Live Logcat и пресеты `agy-daemon`.**
* **Бэкап/Восстановление настроек мода (`.json`), Ночной фильтр экрана (Night Shield + блокировка поворота) и Диагностика сети/LAN.**

### Новое в v4.3.3:
* **Оптимизация всего устройства (`Device Scanner & Optimizer` — обязательный Shizuku для Среднего и Глубокого режимов):**
  * **🟢 Базовый (без Shizuku):** очистка кэша приложения, `.gemini/tmp`, обрезка `core.log` и Java GC.
  * **🟡 Средний — Всё устройство (`🔒 Требуется Shizuku`):** очистка кэша всех приложений (`pm trim-caches 4096M`), освобождение фоновой ОЗУ всей системы (`am kill-all` + фоновые сторонние приложения) и очистка ART (`pm art cleanup`).
  * **🔴 Глубокий — Максимум для всего устройства (`🔒 Требуется Shizuku`):** Средний + кэш `pkg` + максимальная очистка кэша всех приложений + компиляция **ART `speed-profile` для ВСЕХ приложений (`-a`)** + обслуживание накопителя (`sm idle-maint run` / `fstrim`) с отчётом ОЗУ и памяти До → После. Если Shizuku выключен, запуск блокируется с кнопкой быстрого подключения Shizuku.

### Исправления и улучшения v4.3.2:
* **Исправлен запуск обязательного окна Правового уведомления и Политики безопасности после входа:** поддержка файла `jetski-standalone-oauth-token-unified` ядра `2.43.1+` и проверка в `onResume()`.
* **`Сканер и оптимизатор устройства` добавлен в меню `Quick Assistive Dot` по умолчанию.**

### Улучшения v4.2:
* **GitHub Repo Cloner (1 клик, публичные и приватные):** вставьте URL `owner/repo` или выберите из списка своих репозиториев через `$GITHUB_TOKEN` — автоматический `git clone` в `Documents/`.
* **Mini SQLite Viewer (`.db` / `.sqlite`):** просмотр таблиц, выполнение `SELECT`-запросов в режиме чтения и отправка схемы ИИ в 1 клик.
* **Чистый архив проекта `.zip` и отправка:** сжимает проект без `.git/`, `node_modules/`, `__pycache__/` и `.env` (без утечки ключей) и открывает Android Share.
* **Live System & Core Monitor:** обновление каждые 2 секунды (ОЗУ, свободная память, App RSS, статус ядра, кэш) + очистка кэша в 1 клик.
* **Quick Assistive Dot v2 и исправления:** запоминает позицию после перезапуска и поворота экрана, позволяет **настраивать список избранных инструментов**, а также корректно завершает дочерние процессы при остановке `Dev Server Hub`.

### Улучшения v4.1:
* **Отдельная вкладка `Отправить отзыв автору мода`:** расположена сразу под стандартной вкладкой отзывов Google в Настройках (не заменяя её), с выбором категории, подробным описанием, шагами воспроизведения, данными устройства и прямой отправкой в Telegram автору мода.
* **`GitHub Update (OTA)` вынесено в главное меню Настроек:** проверка и установка обновлений теперь доступна в 1 касание.

### Исправление в v4.0.1:
* **Исправлена плавающая кнопка (`Quick Assistive Dot`):** переписана как **нативный Android Overlay View** — мгновенно отображается в Mobile и Desktop Mode, свободно перетаскивается и прилипает к ближайшему краю экрана.

### Крупное обновление v4.0 — Полноценная мобильная IDE:
* **Mini File Explorer и быстрый редактор кода:** просмотр папок `Documents/` и `scratch/`, создание и редактирование файлов прямо в Bottom Sheet и отправка файла ИИ в 1 клик.
* **Dev Server Hub (Запуск сервера в 1 клик):** автоопределение `HTML`, `Node.js`, `Vite/React`, `Python FastAPI`, запуск/остановка с живыми логами и мгновенный переход в **Live Web Preview**.
* **Smart Project Context (Экономия квоты ИИ):** собирает дерево файлов + `package.json` / `requirements.txt` / `README.md` в один компактный промпт.
* **Быстрый блокнот (`Quick Scratchpad`):** локальные заметки для идей и багов с отправкой в чат в 1 касание.
* **QR-код для LAN (в Port Radar):** встроенный генератор QR-кода для `http://192.168.x.x:PORT` — отсканируйте с ПК или другого телефона в той же сети Wi-Fi.
* **Быстрая установка APK (Shizuku `pm install -r`) и Безопасный режим (`Safe Mode / Auto-Heal`):** установка `.apk` в 1 клик и безопасное восстановление интерфейса/кэша/ядра без потери данных.

### Улучшения v3.9 — Удобный интерфейс для новичков:
* **Пошаговый мастер быстрого старта (4 шага):** автоматически проверяет готовность устройства (`Git`, `Python`, `Node`, количество `Skills`, `Shizuku`), предлагает 3 стартовых сценария (*Создать проект*, *Открыть предпросмотр Web*, *Сохранить чекпоинт / Откат*) и встроенный **Словарь терминов простым языком**.
* **Режим Базовый ↔ Полный (Pro) в `Система → Mod app` и `Mod Tools`:** по умолчанию показывает только ~10 самых нужных инструментов с понятными описаниями, скрывая продвинутые утилиты до переключения в **Pro** в 1 клик.
* **Быстрый поиск и фильтры по категориям:** мгновенный поиск по всем модам (`web`, `git`, `backup`, `theme`, `skill`, `api`...) и вкладки `Базовый`, `Vibe Code`, `UI`, `Система`, `Все`.
* **Быстрые пресеты в 1 клик:** готовые имена ключей (`GEMINI_API_KEY`, `OPENAI_API_KEY`, `DATABASE_URL`) в **`.env` Vault** и тестовые URL (`:3000/api`, `:8000/api`, *Sample JSON*) в **Mini API Tester**.

### Улучшения v3.8 — Полный набор Vibe Coding & Dev Suite:
* **In-App Live Web Preview + Console Catcher:** предпросмотр локальных серверов (`localhost:3000`, `5173`, `8000`, `8080`) прямо в HyperOS Bottom Sheet с перехватом ошибок JS `console.error` / `console.warn` и отправкой **Send Errors to AI** в 1 клик.
* **Git Checkpoint & 1-Tap Rollback:** просмотр `git status` / `diff --stat` / коммитов, сохранение **Checkpoint**, мгновенный **Rollback** (`git reset --hard`) и **Push** с автоматическим `$GITHUB_TOKEN`.
* **1-Tap Project Scaffolder:** создание стартовых проектов в 1 клик (**HTML + Tailwind**, **React + Vite**, **Node.js Express API**, **Python FastAPI**, **Static Portfolio**) с `.gitignore`, `README.md`, `git init` и готовым промптом в чат.
* **`.env` & API Keys Vault:** защищённое хранилище ключей (`env_vault.json`, `chmod 600`) и вставка в `.env` любого проекта в 1 клик (с автодобавлением `.env` в `.gitignore`).
* **Mini API Tester (мини-Postman):** запросы `GET / POST / PUT / DELETE` с `Authorization` и JSON, замер задержки `ms`, форматирование JSON и отправка **Send to AI**.
* **Android Crash / Logcat Catcher (Shizuku `rish`):** фильтрация `FATAL EXCEPTION` / `AndroidRuntime` / `E/` по пакету и отправка **Send Crash to AI** в 1 клик.
* **Clipboard History (12 последних копирований):** автоматическое сохранение последних скопированных фрагментов кода/ошибок для вставки в чат в 1 касание.

### Улучшения v3.7 — Инструменты разработчика и ИИ-поток:
* **Localhost Port Radar & LAN Preview:** сканирование локальных портов, предпросмотр, копирование LAN URL (`http://192.168.x.x:PORT`) и завершение зависших портов.
* **Dev Package Store (`pkg` Store):** установка 12 инструментов в 1 клик (`nodejs`, `python`, `git`, `gh`, `clang`, `golang`, `php`, `rust`, `openssh`, `ffmpeg`, `jq`, `ripgrep`).
* **SSH Key Manager (`ed25519`):** генерация и копирование публичного SSH-ключа в 1 клик.
* **Quick Assistive Dot (опционально):** компактная плавающая кнопка для быстрого доступа к Snippets, Shell, Port Radar, Export `.md` и Mod Tools.
* **Редактор `AGENTS.md` и экспорт чата (`.md`):** настройка глобальных правил ИИ и сохранение диалогов в `/storage/emulated/0/Documents/agy_exports/`.
* **Язык интерфейса Mod (`Auto / VI / EN`) и экспорт диагностики (`.zip`):** переключение языка панелей и экспорт `core.log` с автоматическим скрытием токенов.

### Улучшения v3.6 — Инструменты Power-User:
* **Quick Shell (Мини-терминал):** выполнение команд `bash`, `git`, `pkg`, `rish` прямо в HyperOS Bottom Sheet с быстрыми кнопками и копированием вывода.
* **Prompt Snippets (Быстрые промпты):** сохранение и вставка часто используемых промптов в чат в 1 клик.
* **Импорт обоев и тем `.zip` (в UI Studio):** выбор фото из галереи для фона Home/Chat и распаковка `.zip`-тем прямо в `~/.gemini/config/plugins/`.
* **Менеджер MCP-серверов (`agy-mcp`):** быстрое включение `Filesystem`, `GitHub` (с `$GITHUB_TOKEN`), `Context7`, `Memory`, `Fetch`, `SQLite` в `mcp_config.json`.
* **Визуальный менеджер `agy-daemon`:** просмотр статуса и управление фоновыми задачами (**Run Now / Pause / Resume / Logs / Remove**).
* **Безопасность и батарея:** **App Lock (Отпечаток / PIN)**, **Eco Mode**, **Immersive Full-Screen** и **автобэкап `.tar.gz` перед OTA-обновлением**.

### Улучшения v3.5 — UI Studio (Гибкая настройка интерфейса):
* **UI Studio (`Система → Mod app → UI Studio` и `Mod Tools`):** живая настройка для **Mobile**, **Desktop Classic** и **Desktop Mod**:
  * **Пресеты в 1 клик:** `Cyber Glass`, `Compact Coder`, `Mobile Comfort`, `Reset Default`.
  * **Ширина экрана и боковой панели Desktop Mod:** `760px / 860px / 960px / 1024px / 1280px` и сайдбар `175px / 210px / 250px`.
  * **Стартовый экран Mobile:** список чатов или сразу **Full Home Wallpaper** с обоями и приветствием.
  * **Тонкая настройка стиля:** плотность (`Compact / Normal / Cozy`), размер шрифта чата и кода (`90%–124%`), размытие стекла (`Off / Subtle / Medium / Strong`), скругление углов (`6px–24px`), акцентный цвет и затемнение обоев (`0%–55%`).

### Исправления в v3.4.1 – v3.4.3:
* **Полноценный экран Home (как на ПК) при нажатии `+ Новый чат` на мобильном:** показывает фоновые обои темы (Home Wallpaper), приветствие и поле ввода с кнопкой возврата (`←`) к списку чатов.
* **Нативная кнопка `+ Новый чат` в мобильном меню:** включён нативный флаг `showNewConversation` в верхней части мобильной панели (прямо над Автоматизациями и Плагинами), как в Desktop Mode.
* **Исправлен пустой экран `Система → Mod app`:** добавлен рендер `AgyModAppScreen` напрямую в модальное окно Настроек (Settings Modal) для Mobile и Desktop Mode, а также автообновление карточки `GitHub Access Token` сразу после установки навыка GitHub.
* **Исправления клавиатуры и жизненного цикла `AgySheet`:** добавлены `SOFT_INPUT_ADJUST_RESIZE` и защита `isDestroyed()`.

### Новое в v3.4:
* **Единый интерфейс HyperOS Bottom Sheet (`AgySheet`):** все стандартные серые диалоги Android `AlertDialog` заменены на современные выдвижные нижние панели с закруглёнными карточками и кнопками для **Mod Tools**, **OTA**, **Quick Skills**, **Device Info**, **Shizuku** и **Backup/Restore**.
* **Отдельная вкладка `Система → Mod app` в Настройках:** все модифицированные функции (**Desktop Mode**, **Desktop Layout Modded/Classic**, **Mod Tools**, **Quick Skills + Очистка мусора**, **Shizuku**, **Device Info**, **GitHub OTA**) перенесены в одну вкладку под `Environments`.
* **Менеджер `GitHub Access Token` (по условию):** отображается только при установленном навыке/плагине GitHub; безопасно сохраняет токен в `~/.gemini/config/github_token` и экспортирует `$GITHUB_TOKEN` / `$GH_TOKEN` для всех проектов (с кнопкой **Test**).
* **Улучшенный парсер Markdown в OTA:** корректно отображает вложенный код внутри жирного текста при загрузке APK прямо в приложении.

### Улучшения v3.3:
* **Новый визуальный интерфейс Mod Tools (Card Dashboard):** современный карточный дизайн с группировкой по категориям (`Skills & Sync`, `Backup & Data`, `Display, Power & Shizuku`, `System, Core & OTA`), цветными значками, описаниями и живыми индикаторами (`ON/OFF`, `100%`, `Modded/Classic`, `v3.3`).
* **Улучшенный OTA-обновлятор с Markdown и загрузкой внутри приложения:** красиво отображает Markdown-примечания к релизу и скачивает APK напрямую в приложении с прогресс-баром, скоростью `МБ/с` и автозапуском установщика Android (без перехода в браузер).
* **Встроенные темы `neo-tokyo-cyber` и `wild-west-frontier`:** автоматически устанавливаются в `~/.gemini/config/plugins/` при первом запуске.
* **Расширенные общие настройки (`Settings → General`):**
  * Кнопка подключения **Shizuku (ADB Shell)** (проверка `uid=2000` и быстрый запуск Shizuku).
  * Карточка **Device Info** (процессор/ABI, ОЗУ, память, Android API, версия Core, порт, статус Shizuku + копирование).
  * Расширенный **Quick Skills**: поштучная установка навыков, выбор по категориям, установка по ссылке `SKILL.md`, управление установленными и **очистка мусора**.
* **Переключатель раскладки Desktop Mode (Modded ↔ Classic) и кнопка `+ New` на мобильном:**
  * Переключатель **Desktop Layout (Modded)** между оптимизированной раскладкой `860px` и оригинальной классической.
  * Добавлена быстрая кнопка **нового чата (`+ New`)** в мобильном режиме, как на ПК.

### Улучшения v3.1 – v3.2:
* **Быстрая установка навыков и очистка мусора (`Settings → General → Quick Skills`):**
  * Каталог из 17+ готовых навыков в один клик: **Код и Веб** (`Node.js`, `Python`, `HTML/CSS`, `PHP/Laravel`, `Rust`, `Java/Spring`, `TypeScript/React`, `Go`), **Базы данных и Облако** (`MySQL`, `PostgreSQL`, `MongoDB`, `Firebase`, `Docker`), **GitHub Actions**, **Google Gemini & DemoLab** (синхронизация с `google-gemini` на GitHub), **Android** и **Security Audit**.
  * **Очистка ненужных навыков (`Clean Junk`)**: находит повреждённые, пустые, дублирующиеся или чрезмерно тяжёлые навыки и запрашивает подтверждение перед удалением.
* **OTA-обновления прямо из GitHub (`Settings → General → GitHub Update (OTA)`):**
  * Автоматическая проверка релизов `NgocNam2006/agy_mod`, загрузка APK внутри приложения с индикатором прогресса и запуск системного установщика через `AppFileProvider`.
* **Оптимизированный Desktop Mode и Mobile UI (`mobile_polish.js`):**
  * Исправлена тесная боковая панель и обрезанные вкладки в **Desktop Mode** на смартфонах благодаря динамическому масштабированию десктопного холста `860px` и плавной прокрутке вкладок.
* **Инструменты Mod Tools (`Settings → Appearance → Mod Tools`):**
  * **Сжатое резервное копирование `.tar.gz` с выбором снимка** (`agy-backup`, опционально с историей чатов и автозаменой путей `/data/user/0/com.agy*`).
  * **Git-синхронизация в 1 клик** для `skills`, `rules` и `AGENTS.md`.
  * **Масштаб интерфейса (`85% – 125%`)**, **Keep Screen On** и быстрый переход к настройкам батареи без ограничений (для Xiaomi/HyperOS).
  * **System Health & Storage** (статус Core, память, размер данных, Shizuku `rish`, очистка временных файлов), **Proxy и переменные окружения**, **Restart Core**, **просмотр/копирование `core.log`**, **очистка кэша WebView**.
* **Нативная интеграция Android и стабильность:**
  * **App Shortcuts** (долгий тап по иконке приложения), быстрые кнопки в уведомлении (**Restart / Logs / Clear Cache**), **Android Share Sheet** (`ACTION_SEND` для текста и изображений), **Smart Doze Watchdog** (автовосстановление Core после сна) и **Git Auto-Fix** (`10-git-fix.sh`).
* **Постоянная подпись Release Keystore и расширенные тесты CI:**
  * Поддержка подписи своим Release Keystore через GitHub Secrets (`RELEASE_KEYSTORE_BASE64`, `RELEASE_KEY_ALIAS`, `RELEASE_KEYSTORE_PASS`, `RELEASE_KEY_PASS`) для бесшовных обновлений поверх старой версии, плюс полный набор тестов (`builder`, `patches`, `web`).

### База v3.0 (по сравнению с оригинальной `v2.4.1` / `Core 2.11.0`):

* **Обновление ядра `language_server` и Web UI с `2.11.0` → `2.43.1`:**
  * Синхронизация с актуальным релизом для ПК (Linux ARM64), включая новые и экономичные модели, Orchestrator, новую систему Plugins и полную мультиязычность (вьетнамский, английский, русский и др.).
* **Независимый пакет `com.agy.mod` (параллельная установка):**
  * Пакет переименован в **`com.agy.mod`**, имя приложения — **`Antigravity Mod`**, HTTPS-порт — **`45167`**, порт шлюза — **`45170`**, отдельные разрешения broadcast и FileProvider — можно устанавливать и запускать параллельно с оригинальным `com.agy`.
* **HTTP/2 (`h2`) мультиплексирование и Loopback TLS Warmup:**
  * `AppLoader.java`, `AgyWebViewClient.java` и `CoreReadyProbe.java` обновлены для работы с временными самоподписанными сертификатами `2.43.1` на `127.0.0.1:<port>`.
  * Полностью снято ограничение Chromium WebView на 6 одновременных HTTP/1.1-соединений: `% quota`, диалоги подтверждения команд, живой поток выполнения и фоновые задачи отображаются одновременно без зависаний.
* **Полная поддержка локализации (i18n):**
  * Удалён флаг `--web_bundle_path` в `RuntimeManager.java`, чтобы `language_server` сам отдавал встроенные каталоги `/i18n/*.json` (`LocalAssetServer` продолжает обслуживать пропатченные веб-файлы).
  * Добавлен рерайт `/generated/i18n/` → `/i18n/` в `web/src/core/fetch-rewrite.js` для устранения ошибок 404 и пропавших подписей интерфейса.
* **Обновление движка бинарных патчей (`modules/patches/groups/`) под `2.43.1`:**
  * `fchmodat.py`: совместимость с новым `syscall.fchmodat2` в Go (когда `MOVZ X0, #53` уже присутствует вместе с `MOVZ X0, #452`).
  * `sigill_handler.py` и `resolv_redirect.py`: гибкая поддержка 1 или 2 точек патча (в `2.43.1` один Go ELF вместо двух).
  * `crash_suppressor.py`: динамический поиск смещений `ADRP`/`LDR` и поддержка компактной разметки atomic preinit для процессоров ARMv8.0-A.
  * `enterprise_auth.py`: безопасный пропуск, если старая сигнатура gate отсутствует в `2.43.1+`.
* **Обновление патчера Web UI (`web/patch_main.py`):**
  * Внедрение переключателя **Desktop Mode** в обновлённый экран настроек **Appearance** (`2.43.1+`).
  * **Восстановление раздела `Customizations` (`Trình bổ trợ`) в Настройках (⚙️):** удалены 2 фильтра, скрывавшие `"Customizations"` при включённом флаге Plugins (`YGc()` и список меню Настроек), возвращая диаграмму **Token Usage** (Rules / Skills / Subagents / MCP Tools) и полный список Skills/Rules/MCP прямо в Настройках.
* **Ежедневная автосборка и публикация через GitHub Actions (`.github/workflows/build-and-release.yml`):**
  * Автоматически проверяет официальный ARM64 APT-репозиторий Google **каждый день (02:00 UTC)**: при выходе новой версии Core CI скачивает `.deb`, прогоняет все 3 набора тестов (`builder`, `patches`, `web` + `node --check`), подписывает APK постоянным Release Keystore, обновляет `CORE_VERSION` и публикует релиз напрямую в **GitHub Releases** (если обновлений нет — завершается за ~10 секунд).

---

## 3. Основные возможности (Key Features)

* **Автономный агент разработки:** планирует задачи, читает и редактирует файлы в репозитории, запускает команды shell, тесты и сам исправляет ошибки сборки прямо на устройстве.
* **Встроенный менеджер пакетов `pkg`:** быстрая установка инструментов разработки (`git`, `python`, `nodejs`, `clang` и др.) из репозиториев Termux.
* **Поддержка Shizuku (`rish`):** выполнение операций уровня ADB (`uid=2000`) без root (установка APK, `logcat`, `dumpsys`, доступ к защищённым каталогам).
* **Фоновый микро-демон (`agy-daemon`):** ультралёгкий (<10 МБ ОЗУ), с планировщиком cron, наблюдением за файлами, очередью ИИ-задач и уведомлениями Android (`agy-notify`).
* **Совместимость с ARMv8.0-A (`liblse_compat.so`):** прозрачная эмуляция атомарных инструкций LSE и SIMD для стабильной работы на старых процессорах.
* **Режим рабочего стола (Desktop Mode):** быстрое переключение в **Настройки → Оформление (Appearance)** для планшетов, внешних клавиатур и Samsung DeX.
* **Полноценный экран Customizations:** контроль бюджета токенов (Token Usage) и управление Rules, Skills, Subagents и MCP Tools прямо в **Настройках (⚙️)**.

---

## 4. Быстрый старт (Quick Start)

1. **Скачайте актуальный APK** на странице [NgocNam2006/agy_mod/releases](https://github.com/NgocNam2006/agy_mod/releases):
   * `antigravity-mod-4.4.apk` (`com.agy.mod`, порт `45167`).
   * *Устанавливается параллельно с оригинальным `com.agy` и поддерживает обновление поверх предыдущих версий `com.agy.mod` без потери данных.*
2. **Выдайте разрешение на доступ к памяти** (`All Files Access`). *(Опционально: включите **Shizuku** для доступа к `rish` уровня ADB).*
3. **Установите необходимые рантаймы** в терминале или попросите агента выполнить:
   ```bash
   pkg update && pkg install git python nodejs
   ```

> [!TIP]
> **Для пользователей, переходящих с оригинального `com.agy`:**  
> Проекты в `/storage/emulated/0/...` открываются в `com.agy.mod` напрямую. Если вы копируете файл `~/.gitconfig` из `com.agy`, обновите путь `http.sslcainfo` с `/data/user/0/com.agy/...` на `/data/user/0/com.agy.mod/...`.

---

## 5. Идентификаторы и сетевые порты

| Параметр | Release (`com.agy.mod`) | Dev (`com.agy.mod.dev`) |
| :--- | :--- | :--- |
| **Package Name** | `com.agy.mod` | `com.agy.mod.dev` |
| **App Name** | `Antigravity Mod` | `Antigravity Mod Dev` |
| **App Version** | `4.4` (`versionCode 51`) | `4.4` (`versionCode 51`) |
| **Upstream Core** | `2.43.1` (ARM64) | `2.43.1` (ARM64) |
| **HTTPS Port** | `45167` | `45168` |
| **Gateway Port** | `45170` | `45171` |
| **Min / Target SDK** | API `24` (Android 7.0) / API `28` | API `24` (Android 7.0) / API `28` |

*(Единый источник конфигурации: [`config/app.env`](config/app.env).)*

---

## 6. Структура репозитория (Repository Structure)

```text
agy_mod/
├── .github/workflows/
│   └── build-and-release.yml  # CI/CD: загрузка ядра ARM64, тесты, сборка и релиз
├── config/
│   ├── app.env                # Package name (com.agy.mod), версия (4.4), порты
│   └── AGENTS.md              # Правила окружения Android для ИИ-агента
├── modules/                   # 6 независимых подсистем (оригинальная архитектура v2.4+)
│   ├── core/                  # Распаковка ядра, glibc loader, шимы, SHA-256 манифест
│   ├── patches/               # Движок бинарных патчей (syscalls, resolv, SIGILL, failfast, PTY)
│   ├── io/                    # I/O Bus: брокер событий, FIFO-каналы, разделитель потоков
│   ├── env/                   # Резолвер путей, диагностика, Flight Recorder логи, CLI
│   ├── builder/               # Сборщик APK без Gradle (javac, D8, aapt, zipalign, apksigner)
│   └── runner/                # Автономный запуск ядра, проверка портов, E2E-тесты
├── app/                       # Android host-приложение (Splash, WebView, HTTP/2 TLS warmup, мосты)
├── web/                       # Фронтенд UI (2.43.1), patch_main.py, фрагменты touch/i18n/bridge
│   ├── src/                   # Модульные исходники boot, core (endpoints, fetch-rewrite) и patches
│   └── generated/             # Сгенерированные JS-бандлы после сборки и патчинга
├── env/                       # Оверлей Bionic userspace, менеджер pkg (Termux), liblse_compat
├── docs/assets/               # Логотип и скриншоты интерфейса
├── build.sh                   # Корневой скрипт сборки APK
└── test_all_modules.sh        # Запуск всех наборов тестов
```

---

## 7. Сборка и тестирование (Building & Testing)

### Способ 1: Автоматическая сборка через GitHub Actions *(рекомендуется)*
1. Сделайте fork или push репозитория на GitHub.
2. Откройте вкладку **Actions** → выберите **Build and Release Antigravity APKs** → **Run workflow**.
3. *(Опционально)* Укажите `core_version` (например, `2.43.1` или `latest`) и `tag_name` (например, `v4.4-core-2.43.1`).
4. Примерно через ~3 минуты скачайте APK и `SHA256SUMS.txt` на странице **Releases**.

### Способ 2: Локальная сборка (Linux / Android ARM64)
Требуются: `openjdk-17`, `python3`, `aapt`, `zipalign`, `apksigner` (и `nodejs` для проверки `node --check`). Поместите `language_server.tar.gz` в `modules/core/pristine/`, затем выполните:

```bash
# Пересборка веб-бандлов и selftest
bash web/build.sh
bash web/tests/selftest.sh

# Запуск тестов бинарных патчей
bash modules/patches/tests/run_all.sh

# Сборка релизного APK (dist/antigravity.apk)
bash build.sh

# Сборка dev APK для параллельной установки (dist/antigravity-dev.apk)
bash build.sh --dev
```

> [!TIP]
> Каждый модуль в `modules/`, `app/`, `web/` и `env/` содержит собственный `README.md` с подробной технической документацией (унаследовано из оригинального репозитория).

---

## 8. Авторы, благодарности и лицензия (Credits & License)

* **Оригинальный автор (Original Author):** [**werdio325-png**](https://github.com/werdio325-png)
  * Оригинальный репозиторий: [**werdio325-png/antigravity-android**](https://github.com/werdio325-png/antigravity-android) *(оригинальная версия v2.4.1 / Core 2.11.0)*
  * Вся базовая архитектура нативного Bionic/ARM64-запуска, 6 модулей ядра (`modules/*`), эмулятор `liblse_compat.so`, микро-демон `agy-daemon`, мост Shizuku (`rish`), менеджер пакетов `pkg` и сборщик APK без Gradle являются работой оригинального автора.
* **Автор модификации (Mod Author):** [**NgocNam2006**](https://github.com/NgocNam2006)
  * Репозиторий мода: [**NgocNam2006/agy_mod**](https://github.com/NgocNam2006/agy_mod) *(от v2.5.x → v4.4 / Core 2.43.1)*
  * Обновление ядра `language_server` и Web UI до `2.43.1`, выделение пакета `com.agy.mod`, адаптация бинарных/ARMv8.0-патчей, HTTP/2 мультиплексирование и loopback TLS warmup, исправление локализации `/i18n/`, восстановление раздела **Customizations** в Настройках и настройка CI/CD в GitHub Actions.

<div align="center">
  <br/>
  <sub>Распространяется по лицензии <a href="LICENSE">Apache 2.0 License</a> &bull; Основано на проекте с открытым исходным кодом <a href="https://github.com/werdio325-png/antigravity-android">werdio325-png/antigravity-android</a></sub>
</div>
