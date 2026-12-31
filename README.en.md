<div align="center">

  <p>
    <a href="README.md">Tiếng Việt</a> &nbsp;&bull;&nbsp; <b>English</b> &nbsp;&bull;&nbsp; <a href="README.ru.md">Русский</a>
  </p>

  <br/>

  <img src="docs/assets/logo.png" alt="Antigravity Mod" width="88" height="88" style="border-radius: 20px;" />

  # Antigravity Mod for Android (`com.agy.mod`)

  **Autonomous AI coding environment running natively on Android ARM64 — upgraded to Antigravity Desktop Core & Web UI `2.43.1`.**

  [![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://android.com)
  [![Arch](https://img.shields.io/badge/ARM64-v8.0--A%2B-blue?style=flat-square)](https://arm.com)
  [![Version](https://img.shields.io/badge/Mod_Version-4.4-blueviolet?style=flat-square)](https://github.com/NgocNam2006/agy_mod/releases)
  [![Core](https://img.shields.io/badge/Core-2.43.1-0ea5e9?style=flat-square)](https://antigravity.google/download)
  [![Package](https://img.shields.io/badge/Package-com.agy.mod-22c55e?style=flat-square)](#5-identifiers--network-ports)
  [![License](https://img.shields.io/badge/License-Apache_2.0-orange?style=flat-square)](LICENSE)

  <br/>

  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/hero_dark.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/assets/hero_light.png">
    <img alt="Antigravity Mod Interface" src="docs/assets/hero_dark.png" width="100%" style="border-radius: 12px; border: 1px solid rgba(128,128,128,0.2);" />
  </picture>

</div>

> [!IMPORTANT]
> **Credits & Attribution:**  
> - **Original Author & Upstream Port:** [werdio325-png](https://github.com/werdio325-png) — original repository [werdio325-png/antigravity-android](https://github.com/werdio325-png/antigravity-android) (v2.4.1, **Apache 2.0 License**).  
> - **Mod Author & Maintainer:** [NgocNam2006](https://github.com/NgocNam2006) — repository [NgocNam2006/agy_mod](https://github.com/NgocNam2006/agy_mod) (core/UI upgrade to **2.43.1**, TLS/HTTP2/i18n/UI fixes, and automated GitHub Actions builds).

---

## 1. Overview

**Antigravity Mod for Android** is an upgraded continuation of [antigravity-android](https://github.com/werdio325-png/antigravity-android), bringing the full autonomous AI coding experience of the latest **Antigravity Desktop (`2.43.1` ARM64)** directly to Android devices.

No PRoot, chroot, or virtualization overhead:
- **Local Runtime (100% on-device):** The `language_server` core (ARM64 + glibc loader), local WebView UI (`https://127.0.0.1:45167`), project filesystem, terminal (`bash`, `git`, `python`, `pkg`...), `agy-daemon`, and Shizuku run **bare-metal** inside native Android userspace (Bionic).
- **Cloud AI:** Only AI model inference (Gemini, Orchestrator, and cost-saving models available to your account) connects to Google servers — matching the official desktop architecture.

---

## 2. What's New in Antigravity Mod v4.4 (Core `2.43.1`)

### Mega Update v4.4 (13 New Features):
* **Floating Code Diff Counter (`+added / -removed`):** draggable live overlay badge showing total edited lines directly on screen (like Quick Dot), tap to open **Git Diff Inspector** (toggleable in Settings & Quick Dot).
* **Git Diff & AI Code Review Inspector:** color-coded `git status` & `git diff` viewer with 1-tap **AI Code Review** and **Conventional Commit Message** generation.
* **One-Tap Project Starter & Tech-Stack Prompt Library:** scaffold 5 clean templates (*HTML, React+Vite, Express, FastAPI, Telegram Bot*) and 8 pro prompt workflows directly into chat.
* **App Manager & APK Extractor:** search installed apps, extract `.apk` to `Download/`, plus Shizuku Force Stop & Freeze/Unfreeze.
* **Wi-Fi File Share Server (+ QR), Toolchain Manager (`pkg`), Smart Storage Analyzer, Live Logcat Viewer & `agy-daemon` Presets.**
* **Mod Config Backup & Restore (`.json`), Code Night Shield (blue-light filter + quick rotation lock) & Network/LAN Diagnostics.**

### New in v4.3.3:
* **Whole-Device Scanner & Optimizer (Mandatory Shizuku for Balanced & Deep):**
  * **🟢 Basic (No Shizuku required):** cleans app cache, `.gemini/tmp`, trims large `core.log`, and triggers Java Heap GC.
  * **🟡 Balanced — Full Device (`🔒 Shizuku Required`):** trims caches across all installed apps (`pm trim-caches 4096M`), frees background RAM system-wide (`am kill-all` + background 3rd-party apps) & cleans unused ART files (`pm art cleanup`).
  * **🔴 Deep — Full Device Max (`🔒 Shizuku Required`):** Balanced + cleans `pkg` cache + maximum system-wide cache trim + **ART `speed-profile` compilation across ALL apps (`-a`)** + whole-device storage maintenance (`sm idle-maint run` / `fstrim`), with a Before → After RAM & Storage report. Blocks execution and opens the Shizuku connector if Shizuku is off.

### Fixes & Improvements in v4.3.2:
* **Fixed Post-Login Legal & Security Consent Trigger:** updated `OAuthTokenStore` to detect Core `2.43.1+`'s `jetski-standalone-oauth-token-unified` token file (with legacy fallback) and re-check on `onResume()`.
* **Added `Device Scanner & Optimizer` to Default `Quick Assistive Dot` Menu.**

### Highlights from v4.2:
* **GitHub Repo Cloner (1-Tap, Public & Private):** paste any `owner/repo` or pick directly from your GitHub repositories via `$GITHUB_TOKEN`, clone into `Documents/`, and insert a starter prompt into chat.
* **Mini SQLite Viewer (`.db` / `.sqlite`):** browse tables, run read-only `SELECT` queries inside a Bottom Sheet, and 1-tap **Send Schema to AI**.
* **Clean Project `.zip` & Android Share:** compresses any project while stripping `.git/`, `node_modules/`, `__pycache__/`, and `.env` (zero secret leaks), then opens Android Share.
* **Live System & Core Monitor:** refreshes every 2s (Device RAM, Free Storage, App RSS, Core status, Cache size) with 1-tap **Clean Cache**.
* **Quick Assistive Dot v2 & Stability Fixes:** remembers dragged position across restarts & screen rotation, supports **customizable favorite menu items**, and cleanly terminates child processes when stopping `Dev Server Hub`.

### Highlights from v4.1:
* **Dedicated `Send Feedback to Mod Author` tab:** placed right below the native Google feedback tab in Settings (without replacing it), featuring category selection, detailed description, reproduction steps, optional device info, and direct Telegram delivery to the Mod Author.
* **Top-level `GitHub Update (OTA)` in Settings:** promoted directly onto the main Settings sidebar for 1-tap update checks.

### Fix in v4.0.1:
* **Fixed Quick Assistive Dot not appearing when enabled:** rebuilt as a **Native Android Overlay View** directly over the workspace — appears immediately on both Mobile and Desktop Mode, with **free dragging** and automatic edge-snapping.

### Major Milestone in v4.0 — Complete Mobile IDE Suite:
* **Mini File Explorer & Quick Code Editor:** browse `Documents/` and `scratch/` folders, create new files, edit code right inside a Bottom Sheet, and tap **Ask AI** to send the file straight into chat.
* **Dev Server Hub (1-Tap Runner):** auto-detects `HTML`, `Node.js`, `Vite/React`, and `Python FastAPI` projects, starts/stops background servers with live logs, and launches **Live Web Preview** in 1 tap.
* **Smart Project Context (AI Quota Saver):** summarizes folder tree + `package.json` / `requirements.txt` / `README.md` into 1 compact chat prompt so AI understands your repo immediately.
* **Quick Scratchpad:** persistent local notes for ideas and bug lists with 1-tap send to chat.
* **LAN Share QR Code (in Port Radar):** pure-Java ISO QR generator for `http://192.168.x.x:PORT` so other devices on your Wi-Fi can scan and open your app instantly.
* **APK Quick Installer (Shizuku `pm install -r`) & Safe Mode (`Auto-Heal`):** scan/install `.apk` files in 1 tap, and recover from broken UI/cache/Core states without losing projects or chats.

### Highlights from v3.9 — Beginner-Friendly Experience Redesign:
* **4-Step Beginner Quick-Start Guide:** automatically checks on-device readiness (`Git`, `Python`, `Node`, installed `Skills`, `Shizuku`), offers 3 starter workflows (*Start a New Project*, *Preview Web App*, *Save Checkpoint / Undo*), and includes a **Plain-Language Tool Glossary**.
* **Simple ↔ Full (Pro) Mode in `System → Mod app` & `Mod Tools`:** defaults to a clean, beginner-friendly view showing ~10 essential tools with everyday descriptions while hiding advanced tools until you toggle **Full (Pro)** mode in 1 tap.
* **Live Search Bar & Category Filter Chips:** instantly search across all modded tools (`web`, `git`, `backup`, `theme`, `skill`, `api`...) or filter by `Basic`, `Vibe Code`, `UI`, `System`, and `All`.
* **1-Tap Quick Presets:** quick env-var key chips (`GEMINI_API_KEY`, `OPENAI_API_KEY`, `DATABASE_URL`) in **`.env` Vault** and sample URL chips (`:3000/api`, `:8000/api`, *Sample JSON*) in **Mini API Tester**.

### Highlights from v3.8 — Full Vibe Coding & Dev Suite:
* **In-App Live Web Preview + Console Catcher:** preview local dev servers (`localhost:3000`, `5173`, `8000`, `8080`) directly inside a HyperOS Bottom Sheet with live JS `console.error` / `console.warn` capture and 1-tap **Send Errors to AI**.
* **Git Checkpoint & 1-Tap Rollback:** inspect `git status` / `diff --stat` / recent commits, **Save Checkpoint**, **1-Tap Rollback** (`git reset --hard`), and **Push** (auto-using `$GITHUB_TOKEN`).
* **1-Tap Project Scaffolder:** scaffold starter projects in 1 tap (**HTML + Tailwind**, **React + Vite**, **Node.js Express API**, **Python FastAPI**, **Static Portfolio**) with `.gitignore`, `README.md`, `git init`, and a ready-to-code chat prompt.
* **`.env` & API Keys Vault:** securely store API keys in `env_vault.json` (`chmod 600`) and 1-tap inject into any project's `.env` while ensuring `.env` is in `.gitignore`.
* **Mini API Tester (Postman-lite):** send `GET / POST / PUT / DELETE` with `Authorization` header & JSON body, inspect status + latency (`ms`) + pretty JSON, and **Send to AI** for debugging.
* **Android Crash / Logcat Catcher (Shizuku `rish`):** filter `FATAL EXCEPTION` / `AndroidRuntime` / `E/` by package and 1-tap **Send Crash to AI**.
* **Clipboard History (Last 12):** records the last 12 copied text/code snippets in-session for 1-tap insertion directly into chat.

### Highlights from v3.7 — Dev Tools & AI Workflow Suite:
* **Localhost Port Radar & LAN Preview:** scan listening dev servers, open preview, copy Wi-Fi LAN URL (`http://192.168.x.x:PORT`), or kill stuck ports.
* **Dev Package Store (`pkg` Store):** 1-tap installer for 12 toolchains (`nodejs`, `python`, `git`, `gh`, `clang`, `golang`, `php`, `rust`, `openssh`, `ffmpeg`, `jq`, `ripgrep`).
* **SSH Key Manager (`ed25519`):** generate & copy SSH Public Key in 1 tap for GitHub/GitLab.
* **Quick Assistive Dot (opt-in):** compact translucent edge button opening Snippets, Shell, Port Radar, Export Chat `.md`, and Mod Tools.
* **Global Rules Editor (`AGENTS.md`) & Chat Export (`.md`):** edit global AI rules with quick templates and export chats to `/storage/emulated/0/Documents/agy_exports/`.
* **Mod UI Language (`Auto / VI / EN`) & Sanitized Diagnostics (`.zip`):** switch language across all Bottom Sheets and export token-redacted `core.log` + device info.

### Highlights from v3.6 — Power-User Suite:
* **Quick Shell (Mini Terminal):** run `bash`, `git`, `pkg`, and `rish` commands directly in a HyperOS Bottom Sheet with 1-tap quick chips and Copy output.
* **Prompt Snippets:** save and 1-tap insert reusable prompts directly into the active chat composer.
* **Custom Wallpaper & Theme `.zip` Importer (in UI Studio):** pick any Gallery photo as Home/Chat wallpaper or import `.zip` theme plugins straight into `~/.gemini/config/plugins/`.
* **MCP Server Quick Manager (`agy-mcp`):** toggle `Filesystem`, `GitHub` (auto-wired with `$GITHUB_TOKEN`), `Context7`, `Memory`, `Fetch`, and `SQLite` in `mcp_config.json`.
* **Visual `agy-daemon` Task Manager:** inspect daemon status and Run Now / Pause / Resume / View Logs / Remove scheduled tasks in a Bottom Sheet.
* **Security & Battery:** **Biometric / PIN App Lock**, **Eco / Low-Power Mode**, **Immersive Full-Screen Mode**, and **Auto-Backup `.tar.gz` before OTA updates**.

### Highlights from v3.5 — UI Studio (Deep Layout & Visual Customization):
* **UI Studio (`System → Mod app → UI Studio` & `Mod Tools`):** live customization across **Mobile**, **Desktop Classic**, and **Desktop Mod**:
  * **1-tap Presets:** `Cyber Glass`, `Compact Coder`, `Mobile Comfort`, `Reset Default`.
  * **Desktop Mod Viewport & Sidebar:** pick virtual viewport width (`760px / 860px / 960px / 1024px / 1280px`) and sidebar width (`175px / 210px / 250px`).
  * **Mobile Home Default:** choose between Conversation List or **Full Home Wallpaper** on startup.
  * **Visual Tuning:** **Layout Density** (`Compact / Normal / Cozy`), **Chat & Code Font Size** (`90%–124%`), **Glassmorphism Blur** (`Off / Subtle / Medium / Strong`), **Corner Radius** (`6px–24px`), **Accent Color Tint**, and **Wallpaper Dim Overlay** (`0%–55%`).

### Stability & UI Fixes in v3.4.1 – v3.4.3:
* **Full Desktop-style Home screen on Mobile New Chat:** tapping `+ New Conversation` on Mobile now opens the full Home view with theme Home Wallpaper, greeting, and composer (plus a clean `←` button to return to the conversation list).
* **Native `+ New Conversation` button in Mobile sidebar:** enabled the native `showNewConversation` button at the top of the Mobile menu (directly above Automations & Customizations), matching Desktop Mode.
* **Fixed blank `System → Mod app` screen:** wired `AgyModAppScreen` directly into the Settings Modal renderer so all Mod app controls display immediately on both Mobile and Desktop Mode, with live refresh of the `GitHub Access Token` card right after installing a GitHub skill.
* **Bottom Sheet keyboard & lifecycle hardening:** added `SOFT_INPUT_ADJUST_RESIZE` and `isDestroyed()` guards to `AgySheet`.

### New in v3.4:
* **Unified HyperOS Bottom Sheet UI (`AgySheet`):** replaces all default gray Android `AlertDialog` popups with custom rounded bottom sheets featuring drag handles, modern dark cards, and pill action buttons across **Mod Tools**, **OTA**, **Quick Skills**, **Device Info**, **Shizuku**, and **Backup/Restore**.
* **Dedicated `System → Mod app` Settings Tab:** moves all modded controls (**Desktop Mode**, **Desktop Layout Modded/Classic**, **Mod Tools**, **Quick Skills + Junk Cleaner**, **Shizuku**, **Device Info**, **GitHub OTA**) into a single clean tab right under `Environments`.
* **Conditional `GitHub Access Token` Manager:** appears automatically once a GitHub skill/plugin is installed; securely stores the token in `~/.gemini/config/github_token` and exports `$GITHUB_TOKEN` / `$GH_TOKEN` in `profile.d` for all projects & skills (with built-in **Test** verification).
* **Refined OTA Markdown Renderer:** cleanly handles nested inline code inside bold text while downloading & installing APKs directly in-app.

### Highlights from v3.3:
* **Redesigned Visual Mod Tools Dashboard:** modern card-based layout grouped by category (`Skills & Sync`, `Backup & Data`, `Display, Power & Shizuku`, `System, Core & OTA`) with colored icon badges, subtitles, and live status pills (`ON/OFF`, `100%`, `Modded/Classic`, `v3.3`).
* **Upgraded In-App OTA Updater with Markdown Changelog:** renders GitHub Release Markdown cleanly (headings, bold, bullets, inline code) and downloads APKs directly inside the app with live progress + `MB/s` speed and automatic Android installer launch (no browser bounce).
* **Pre-bundled `neo-tokyo-cyber` & `wild-west-frontier` Themes:** automatically installed into `~/.gemini/config/plugins/` on first boot before core startup.
* **Expanded General Settings (`Settings → General`):**
  * **Shizuku (ADB Shell)** connect/status button (`uid=2000` check + quick launch).
  * **Device Info** card (CPU/ABI, RAM, Storage, Android API, Core/Port, Shizuku status + Copy Info).
  * **Expanded Quick Skills**: install individual skills, browse by category, install single custom skills from any raw `SKILL.md` URL, manage/uninstall installed skills, and **Clean Junk Skills**.
* **Switchable Desktop Mode Layout (Modded ↔ Classic) & Mobile `+ New` Chat:**
  * Toggle between **Optimized (860px Modded)** and **Original (Classic)** Desktop layouts in *Appearance* or *Mod Tools*.
  * Added a quick **`+ New` Conversation** button in Mobile mode matching Desktop UX.

### Highlights from v3.1 – v3.2:
* **Quick Skills Installer & Junk Cleaner (`Settings → General → Quick Skills`):**
  * 1-tap catalog of 17+ curated skills: **Code & Web** (`Node.js`, `Python`, `HTML/CSS`, `PHP/Laravel`, `Rust`, `Java/Spring`, `TypeScript/React`, `Go`), **Databases & Cloud** (`MySQL`, `PostgreSQL`, `MongoDB`, `Firebase`, `Docker`), **GitHub Actions**, **Google Gemini & DemoLab** (synced from `google-gemini` on GitHub), **Android**, and **Security Audit**.
  * **Clean Junk Skills (`Dọn skill rác`)**: scans for broken/empty, duplicate, or oversized token-heavy skills and asks for explicit confirmation before deleting.
* **In-App GitHub OTA Updater (`Settings → General → GitHub Update (OTA)`):**
  * Automatically checks `NgocNam2006/agy_mod` releases, downloads the APK in-app with a progress bar, and launches the Android Package Installer via `AppFileProvider`.
* **Spacious Desktop Mode & Mobile UI Polish (`mobile_polish.js`):**
  * Fixes cramped sidebars and truncated tab bars in **Desktop Mode** on phones using dynamic `860px` desktop viewport scaling and smooth tab scrolling.
* **Mod Tools Suite (`Settings → Appearance → Mod Tools`):**
  * **Multi-snapshot `.tar.gz` Backup & Restore** (`agy-backup`, optional chat history, automatic `/data/user/0/com.agy*` path rewriting).
  * **1-tap Git Sync** for `skills`, `rules`, and `AGENTS.md` with a personal GitHub repo.
  * **UI Scale / Zoom (`85% – 125%`)**, **Keep Screen On** & **Battery Unrestricted** shortcut (ideal for Xiaomi/HyperOS).
  * **System Health & Storage** (Core status, JVM heap, app size, Shizuku `rish` check, temp cache cleanup), **Proxy & Custom Env Vars**, **Restart Core**, **View/Copy `core.log`**, and **Clear WebView Cache**.
* **Android Native Integrations & Stability:**
  * **App Shortcuts** (long-press launcher icon for Mod Tools / Logs / Restart Core), **Notification Quick Actions**, **Android Share Sheet** (`ACTION_SEND` for text & images), **Smart Doze Watchdog** (auto-recovers Core after deep sleep), and **Git Auto-Fix** (`10-git-fix.sh`).
* **Permanent Release Keystore Signing & Full CI Tests:**
  * Supports custom Release Keystore signing via GitHub Actions Secrets (`RELEASE_KEYSTORE_BASE64`, `RELEASE_KEY_ALIAS`, `RELEASE_KEYSTORE_PASS`, `RELEASE_KEY_PASS`) for seamless in-place updates, plus full `builder`, `patches`, and `web` test suites.

### Foundation from v3.0 (vs. original `v2.4.1` / `Core 2.11.0`):

* **`language_server` Core & Web UI upgraded from `2.11.0` → `2.43.1`:**
  * Synced with the latest desktop (Linux ARM64) release, including new/cost-saving models, Orchestrator, the new Plugins system, and full multilingual support (Vietnamese, English, etc.).
* **Independent `com.agy.mod` Package (Side-by-Side Install):**
  * Renamed package to **`com.agy.mod`**, app name **`Antigravity Mod`**, HTTPS port **`45167`**, gateway port **`45170`**, with isolated broadcast permissions and FileProvider — installs and runs completely alongside the original `com.agy` app.
* **HTTP/2 (`h2`) Multiplexing & Loopback TLS Warmup:**
  * Upgraded `AppLoader.java`, `AgyWebViewClient.java`, and `CoreReadyProbe.java` to handle `2.43.1`'s ephemeral self-signed localhost certificates on `127.0.0.1:<port>`.
  * Eliminates Chromium WebView's 6-connection HTTP/1.1 limit so `% quota`, command permission prompts, live execution streams, and background tasks all render simultaneously without stalling.
* **Full Multilingual (i18n) Support:**
  * Removed `--web_bundle_path` in `RuntimeManager.java` so `language_server` serves its embedded `/i18n/*.json` catalogs (while `LocalAssetServer` continues serving patched web files).
  * Rewrites `/generated/i18n/` → `/i18n/` in `web/src/core/fetch-rewrite.js` to prevent missing UI labels (404 errors) in Vietnamese, English, and other locales.
* **Updated Binary Patch Engine (`modules/patches/groups/`) for `2.43.1`:**
  * `fchmodat.py`: updated for newer Go `syscall.fchmodat2` (when `MOVZ X0, #53` already exists alongside `MOVZ X0, #452`).
  * `sigill_handler.py` & `resolv_redirect.py`: flexibly supports 1 or 2 patch sites (`2.43.1` contains 1 Go ELF instead of 2).
  * `crash_suppressor.py`: dynamic `ADRP`/`LDR` offset matching and compact atomic preinit layout support for ARMv8.0-A CPUs.
  * `enterprise_auth.py`: gracefully skips when the legacy gate signature is no longer present in `2.43.1+`.
* **Updated Web UI Patcher (`web/patch_main.py`):**
  * Injects the **Desktop Mode** toggle into the new `2.43.1+` **Appearance** settings screen.
  * **Restored `Customizations` (`Trình bổ trợ`) in Settings (⚙️):** removes the two filters that hid `"Customizations"` when the new Plugins flag is enabled (`YGc()` and the Settings nav list), restoring the **Token Usage** breakdown (Rules / Skills / Subagents / MCP Tools) and the full Skills/Rules/MCP list directly inside Settings.
* **Daily Automated Build & Direct Release via GitHub Actions (`.github/workflows/build-and-release.yml`):**
  * Automatically checks Google's official ARM64 APT index **daily (02:00 UTC)**: when a newer upstream Core is detected, CI fetches the `.deb`, runs all 3 test suites (`builder`, `patches`, `web` + `node --check`), signs the APK with the permanent Release Keystore, updates `CORE_VERSION`, and publishes directly to **GitHub Releases** (skips cleanly in ~10s when up to date).

---

## 3. Key Features

* **Autonomous Coding Agent:** Plans tasks, reads and edits files across repositories, runs shell tools, executes tests, and fixes build errors directly on-device.
* **Built-in `pkg` Manager:** Fast package manager for installing development runtimes (`git`, `python`, `nodejs`, `clang`, etc.) from Termux repositories.
* **Shizuku Support (`rish`):** Elevated ADB-level operations (`uid=2000`) without root (APK installs, `logcat`, `dumpsys`, restricted storage access).
* **Background Micro-Daemon (`agy-daemon`):** Ultra-lightweight (<10 MB RAM) daemon with cron scheduler, file watcher, AI task queue, and Android status notifications (`agy-notify`).
* **ARMv8.0-A Compatibility (`liblse_compat.so`):** Transparent LSE atomic and SIMD instruction emulation for older ARM64 CPUs.
* **Desktop Mode:** Quick toggle in **Settings → Appearance** for tablets, external keyboards, and Samsung DeX.
* **Full Customizations Screen:** Inspect token budgets (Token Usage) and manage Rules, Skills, Subagents, and MCP Tools directly inside **Settings (⚙️)**.

---

## 4. Quick Start

1. **Download the latest APK** from [NgocNam2006/agy_mod/releases](https://github.com/NgocNam2006/agy_mod/releases):
   * `antigravity-mod-4.4.apk` (`com.agy.mod`, port `45167`).
   * *Installs side-by-side with the original `com.agy` app and supports seamless in-place upgrades across `com.agy.mod` releases without losing data.*
2. **Grant Storage Permission** (`All Files Access`). *(Optional: enable **Shizuku** for ADB-level `rish` access).*
3. **Install CLI runtimes** via terminal or ask the agent to run:
   ```bash
   pkg update && pkg install git python nodejs
   ```

> [!TIP]
> **Migrating from original `com.agy`:**  
> Projects stored under `/storage/emulated/0/...` can be opened directly in `com.agy.mod`. If you copy `~/.gitconfig` from `com.agy`, make sure to update `http.sslcainfo` from `/data/user/0/com.agy/...` to `/data/user/0/com.agy.mod/...`.

---

## 5. Identifiers & Network Ports

| Property | Release (`com.agy.mod`) | Dev (`com.agy.mod.dev`) |
| :--- | :--- | :--- |
| **Package Name** | `com.agy.mod` | `com.agy.mod.dev` |
| **App Name** | `Antigravity Mod` | `Antigravity Mod Dev` |
| **App Version** | `4.4` (`versionCode 51`) | `4.4` (`versionCode 51`) |
| **Upstream Core** | `2.43.1` (ARM64) | `2.43.1` (ARM64) |
| **HTTPS Port** | `45167` | `45168` |
| **Gateway Port** | `45170` | `45171` |
| **Min / Target SDK** | API `24` (Android 7.0) / API `28` | API `24` (Android 7.0) / API `28` |

*(Centralized configuration lives in [`config/app.env`](config/app.env).)*

---

## 6. Repository Structure

```text
agy_mod/
├── .github/workflows/
│   └── build-and-release.yml  # CI/CD: fetch ARM64 core, test, build & publish Release
├── config/
│   ├── app.env                # Package name (com.agy.mod), version (4.4), network ports
│   └── AGENTS.md              # Android environment rules for AI agents
├── modules/                   # 6 standalone subsystems (original v2.4+ architecture)
│   ├── core/                  # Core unpacking, glibc loader, shims, SHA-256 manifest
│   ├── patches/               # Binary patch engine (syscalls, resolv, SIGILL, failfast, PTY)
│   ├── io/                    # I/O Bus: event broker, FIFO pipes, stream splitter
│   ├── env/                   # Path resolver, diagnostics, Flight Recorder logs, CLI
│   ├── builder/               # Gradle-free APK builder (javac, D8, aapt, zipalign, apksigner)
│   └── runner/                # Standalone core launcher, port probe, E2E tests
├── app/                       # Android host app (Splash, WebView, HTTP/2 TLS warmup, bridges)
├── web/                       # Frontend UI (2.43.1), patch_main.py, touch/i18n/bridge fragments
│   ├── src/                   # Modular sources for boot, core (endpoints, fetch-rewrite) & patches
│   └── generated/             # Generated JS bundles after build & patching
├── env/                       # Bionic userspace overlay, Termux pkg manager, liblse_compat
├── docs/assets/               # Logo and UI screenshots
├── build.sh                   # Root APK build script
└── test_all_modules.sh        # Full test suite runner
```

---

## 7. Building & Testing

### Option 1: Automated Build on GitHub Actions *(Recommended)*
1. Fork or push the repository to GitHub.
2. Open the **Actions** tab → select **Build and Release Antigravity APKs** → **Run workflow**.
3. *(Optional)* Enter `core_version` (e.g. `2.43.1` or `latest`) and `tag_name` (e.g. `v4.4-core-2.43.1`).
4. After ~3 minutes, download the APK and `SHA256SUMS.txt` from the **Releases** page.

### Option 2: Local Build (Linux / Android ARM64)
Requirements: `openjdk-17`, `python3`, `aapt`, `zipalign`, `apksigner` (and `nodejs` for `node --check`). Place `language_server.tar.gz` inside `modules/core/pristine/`, then run:

```bash
# Rebuild web bundles & run selftest
bash web/build.sh
bash web/tests/selftest.sh

# Run binary patch tests
bash modules/patches/tests/run_all.sh

# Build release APK (dist/antigravity.apk)
bash build.sh

# Build side-by-side dev APK (dist/antigravity-dev.apk)
bash build.sh --dev
```

> [!TIP]
> Every module under `modules/`, `app/`, `web/`, and `env/` includes its own dedicated `README.md` with detailed internal architecture docs (inherited from the upstream repository).

---

## 8. Credits & License

* **Original Author:** [**werdio325-png**](https://github.com/werdio325-png)
  * Original Repository: [**werdio325-png/antigravity-android**](https://github.com/werdio325-png/antigravity-android) *(original v2.4.1 / Core 2.11.0)*
  * The native Bionic/ARM64 architecture, all 6 core modules (`modules/*`), `liblse_compat.so` emulator, `agy-daemon` micro-daemon, Shizuku (`rish`) bridge, `pkg` manager, and Gradle-free APK builder are the original work of the upstream author.
* **Mod Author:** [**NgocNam2006**](https://github.com/NgocNam2006)
  * Mod Repository: [**NgocNam2006/agy_mod**](https://github.com/NgocNam2006/agy_mod) *(v2.5.x → v4.4 / Core 2.43.1)*
  * Responsible for upgrading `language_server` and Web UI to `2.43.1`, separating the `com.agy.mod` package, updating binary/ARMv8.0 patches, implementing HTTP/2 multiplexing & loopback TLS warmup, fixing `/i18n/` multilingual labels, restoring **Customizations** in Settings, and setting up automated GitHub Actions CI/CD.

<div align="center">
  <br/>
  <sub>Licensed under the <a href="LICENSE">Apache 2.0 License</a> &bull; Based on the open-source project <a href="https://github.com/werdio325-png/antigravity-android">werdio325-png/antigravity-android</a></sub>
</div>
