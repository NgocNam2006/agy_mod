<div align="center">

  <p>
    <b>Tiếng Việt</b> &nbsp;&bull;&nbsp; <a href="README.en.md">English</a> &nbsp;&bull;&nbsp; <a href="README.ru.md">Русский</a>
  </p>

  <br/>

  <img src="docs/assets/logo.png" alt="Antigravity Mod" width="88" height="88" style="border-radius: 20px;" />

  # Antigravity Mod for Android (`com.agy.mod`)

  **Môi trường lập trình AI tự trị chạy native trên Android ARM64 — nâng cấp lên lõi & giao diện Antigravity PC `2.43.1`.**

  [![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://android.com)
  [![Arch](https://img.shields.io/badge/ARM64-v8.0--A%2B-blue?style=flat-square)](https://arm.com)
  [![Version](https://img.shields.io/badge/Mod_Version-4.4-blueviolet?style=flat-square)](https://github.com/NgocNam2006/agy_mod/releases)
  [![Core](https://img.shields.io/badge/Core-2.43.1-0ea5e9?style=flat-square)](https://antigravity.google/download)
  [![Package](https://img.shields.io/badge/Package-com.agy.mod-22c55e?style=flat-square)](#thông-số-định-danh--cổng-mạng)
  [![License](https://img.shields.io/badge/License-Apache_2.0-orange?style=flat-square)](LICENSE)

  <br/>

  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/hero_dark.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/assets/hero_light.png">
    <img alt="Antigravity Mod Interface" src="docs/assets/hero_dark.png" width="100%" style="border-radius: 12px; border: 1px solid rgba(128,128,128,0.2);" />
  </picture>

</div>

> [!IMPORTANT]
> **Ghi công & Nguồn gốc (Attribution):**  
> - **Tác giả gốc (Original Author & Upstream Port):** [werdio325-png](https://github.com/werdio325-png) — dự án gốc [werdio325-png/antigravity-android](https://github.com/werdio325-png/antigravity-android) (v2.4.1, giấy phép **Apache 2.0**).  
> - **Tác giả bản Mod (Mod Author & Maintainer):** [NgocNam2006](https://github.com/NgocNam2006) — repo [NgocNam2006/agy_mod](https://github.com/NgocNam2006/agy_mod) (nâng cấp lõi/UI lên **2.43.1**, sửa TLS/HTTP2/i18n/UI và tự động hóa build qua GitHub Actions).

---

## 1. Tổng quan (Overview)

**Antigravity Mod for Android** là bản nâng cấp và duy trì tiếp nối từ [antigravity-android](https://github.com/werdio325-png/antigravity-android), đưa toàn bộ trải nghiệm lập trình AI tự trị của **Antigravity PC mới nhất (`2.43.1` ARM64)** lên thiết bị Android.

Ứng dụng **không dùng PRoot, chroot hay máy ảo**:
- **Local Runtime (100% trên điện thoại):** Lõi `language_server` (ARM64 + glibc loader), WebView UI cục bộ (`https://127.0.0.1:45167`), hệ thống file dự án, terminal (`bash`, `git`, `python`, `pkg`...), `agy-daemon` và Shizuku chạy **trực tiếp (bare-metal)** trên Android userspace (Bionic).
- **Cloud AI:** Chỉ phần suy luận mô hình AI (Gemini, Orchestrator và các model tiết kiệm mà tài khoản được cấp quyền) kết nối tới máy chủ Google — hoàn toàn giống cơ chế bản PC chính thức.

---

## 2. Điểm mới trong Antigravity Mod v4.4 (Core `2.43.1`)

### Bản cập nhật lớn v4.4 (13 tính năng mới):
* **Bộ đếm dòng code nổi (`+added / -removed`):** bong bóng kéo thả hiển thị trực tiếp tổng số dòng code đã chỉnh sửa ngay trên màn hình (như Quick Dot), chạm để mở **Git Diff Inspector** (có nút bật/tắt nhanh).
* **Git Diff & AI Code Review Inspector:** xem `git status` & `git diff` tô màu `+ / -`, kèm nút 1 chạm **Gửi AI Review Code** và **Tạo Commit Message**.
* **One-Tap Project Starter & Tech-Stack Prompt Library:** khởi tạo nhanh 5 mẫu dự án (*HTML, React+Vite, Express, FastAPI, Telegram Bot*) và 8 mẫu lệnh chuyên sâu chèn thẳng vào chat.
* **App Manager & APK Extractor:** quản lý ứng dụng đã cài, trích xuất `.apk` ra `Download/`, hỗ trợ Force Stop & Đóng băng/Mở lại app qua Shizuku.
* **Wi-Fi File Share Server (+ Mã QR), Toolchain Manager (`pkg`), Smart Storage Analyzer, Live Logcat Viewer, `agy-daemon` Presets:** bộ công cụ đầy đủ cho lập trình di động và truyền file LAN.
* **Backup & Restore Cấu hình Mod (`.json`), Code Night Shield (lọc ánh sáng xanh + khóa xoay nhanh) & Network/LAN Diagnostics.**

### Nâng cấp trong v4.3.3:
* **Tối ưu hóa Toàn Thiết bị (`Device Scanner & Optimizer` — Bắt buộc Shizuku cho mức Trung bình & Chuyên sâu):**
  * **🟢 Cơ bản (Không cần Shizuku):** dọn App Cache, `.gemini/tmp`, cắt gọn `core.log` lớn & giải phóng Java Heap GC.
  * **🟡 Trung bình — Tối ưu toàn thiết bị (`🔒 Bắt buộc bật Shizuku`):** dọn cache toàn bộ ứng dụng (`pm trim-caches 4096M`), giải phóng RAM nền toàn hệ thống (`am kill-all` + thu hồi RAM các app bên thứ 3) & dọn file ART thừa (`pm art cleanup`).
  * **🔴 Chuyên sâu — Tối ưu toàn thiết bị tối đa (`🔒 Bắt buộc bật Shizuku`):** gồm Trung bình + dọn `pkg` cache + dọn sạch tối đa cache toàn bộ ứng dụng trên máy + biên dịch **ART `speed-profile` cho toàn bộ ứng dụng (`-a`)** + bảo trì lưu trữ toàn thiết bị (`sm idle-maint run`), kèm báo cáo RAM & Storage Trước → Sau. Nếu chưa bật Shizuku, app sẽ chặn và mở nhanh trình kết nối Shizuku.

### Sửa lỗi & Cải tiến trong v4.3.2:
* **Sửa lỗi kích hoạt hộp thoại Điều khoản Bản quyền & Bảo mật sau khi đăng nhập:** hỗ trợ tệp token `jetski-standalone-oauth-token-unified` của Core `2.43.1+` (song song tệp cũ) và tự động kiểm tra ngay khi quay lại app (`onResume`), đảm bảo màn hình điều khoản bắt buộc luôn hiển thị chính xác.
* **Đưa `Quét & Tối ưu hóa Thiết bị` vào menu mặc định của `Quick Assistive Dot`.**

### Nâng cấp trong v4.2:
* **GitHub Repo Cloner (1 chạm, hỗ trợ Private):** dán URL `owner/repo` hoặc chọn thẳng từ danh sách repo của bạn qua `$GITHUB_TOKEN`, tự động `git clone` vào `Documents/` và chèn prompt mở dự án vào chat.
* **Mini SQLite Viewer (`.db` / `.sqlite`):** xem bảng dữ liệu, chạy truy vấn `SELECT` chỉ đọc ngay trong Bottom Sheet và bấm 1 chạm **Gửi Schema cho AI**.
* **Nén & Chia sẻ Dự án sạch (`.zip` + Share):** tự động loại bỏ `.git/`, `node_modules/`, `__pycache__/`, `.env` (không lộ khóa bí mật) và mở trình chia sẻ Android.
* **Live System & Core Monitor:** theo dõi thời gian thực mỗi 2 giây (RAM máy, bộ nhớ trống, App RSS, trạng thái Core, dung lượng cache) kèm nút **Dọn rác 1 chạm**.
* **Quick Assistive Dot v2 & Sửa lỗi ổn định:** nhớ vị trí kéo thả sau khi khởi động lại/xoay màn hình, cho phép **tự chọn các công cụ yêu thích** trong bóng nổi, và vá triệt để tiến trình con còn sót khi dừng `Dev Server Hub`.

### Nâng cấp trong v4.1:
* **Tab riêng `Gửi Ý Kiến Phản Hồi Cho Mod Author`:** đặt ngay dưới mục phản hồi gốc trong Cài đặt (không thay thế form gốc của Google), đầy đủ phân loại lỗi/góp ý, mô tả chi tiết, các bước tái hiện, tùy chọn đính kèm thông số máy và gửi trực tiếp về Telegram của Mod Author.
* **Đưa `GitHub Update (OTA)` ra ngoài thanh Cài đặt chính:** giúp kiểm tra và cập nhật phiên bản mới nhanh chóng hơn chỉ với 1 chạm.

### Bản vá v4.0.1:
* **Sửa triệt để Nút bong bóng nổi mở nhanh (`Quick Assistive Dot`):** chuyển sang vẽ bằng **Native Android Overlay View** trực tiếp trên màn hình — luôn hiện ngay khi bật trên cả Mobile & Desktop Mode, hỗ trợ **kéo thả tự do** và tự hít gọn về mép trái/phải.

### Nâng cấp đột phá trong v4.0 — Mobile IDE Toàn diện:
* **Mini File Explorer & Sửa Code nhanh:** duyệt cây thư mục dự án (`Documents/` & `scratch/`), tạo file mới, sửa nhanh code trực tiếp trong Bottom Sheet và bấm 1 chạm **Hỏi AI về file này**.
* **Dev Server Hub (Chạy Web Server 1 chạm):** tự nhận diện `HTML`, `Node.js`, `Vite/React`, `Python FastAPI`, bật/dừng server nền kèm live log và mở **Live Web Preview** ngay trong cùng màn hình.
* **Smart Project Context (Tiết kiệm Quota AI):** gom cây thư mục + `package.json` / `requirements.txt` / `README.md` thành 1 prompt siêu gọn giúp AI hiểu dự án ngay lập tức.
* **Sổ nháp nhanh (`Quick Scratchpad`):** lưu nhanh ý tưởng/bug cục bộ và đẩy thẳng vào ô chat chỉ với 1 chạm.
* **Mã QR chia sẻ LAN (trong Port Radar):** tự tạo mã QR thuần Java cho địa chỉ `http://192.168.x.x:PORT` để quét mở web ngay trên máy tính/điện thoại khác cùng Wi-Fi.
* **Cài nhanh APK qua Shizuku (`pm install -r`) & Chế độ An toàn (`Safe Mode / Auto-Heal`):** quét & cài nhanh `.apk` trong `Download/`/`Documents/`, và phục hồi UI/cache/Core an toàn không mất dữ liệu.

### Nâng cấp trong v3.9 — Trải nghiệm Thân thiện cho Người mới:
* **Hướng dẫn 4 bước cho Người mới (`Beginner Quick-Start Guide`):** tự động kiểm tra trạng thái thực tế trên máy (`Git`, `Python`, `Node`, số `Skill`, `Shizuku`), gợi ý 3 tác vụ phổ biến nhất (*Tạo dự án mới*, *Xem thử Web*, *Lưu mốc & Quay lại*) và tích hợp **Từ điển giải thích dễ hiểu** cho mọi công cụ Mod.
* **Chế độ Cơ bản ↔ Đầy đủ (Pro) trong `Hệ thống → Mod app` & `Mod Tools`:** mặc định hiển thị gọn các công cụ thiết yếu nhất với tiêu đề và mô tả dễ hiểu, ẩn bớt mục nâng cao để người mới không bị ngợp (chuyển sang **Đầy đủ / Pro** chỉ với 1 chạm).
* **Ô Tìm kiếm nhanh & Chip lọc theo mục đích:** tìm ngay bất kỳ công cụ nào (*web*, *git*, *sao lưu*, *giao diện*, *skill*, *api*...) kèm các tab lọc `Cơ bản`, `Vibe Code`, `Giao diện`, `Hệ thống`, `Tất cả`.
* **Nút mẫu 1 chạm (Quick Presets):** điền nhanh tên biến (`GEMINI_API_KEY`, `OPENAI_API_KEY`, `DATABASE_URL`) trong **`.env` Vault** và thử nhanh URL mẫu (`:3000/api`, `:8000/api`, *Test mẫu JSON*) trong **Mini API Tester**.

### Nâng cấp trong v3.8 — Bộ Công cụ Vibe Coding & Dev Toàn diện:
* **In-App Live Web Preview + Console Catcher:** xem trước trực tiếp web dev server (`localhost:3000`, `5173`, `8000`, `8080`) ngay trong HyperOS Bottom Sheet, tự động bắt lỗi JS `console.error` / `console.warn` và 1 chạm **Gửi lỗi cho AI** sửa ngay.
* **Git Checkpoint & 1-Tap Rollback:** chọn repo Git trên máy, xem `git status` / `diff --stat` / lịch sử commit, **Lưu Checkpoint**, **Rollback 1 chạm** (`git reset --hard`) và **Push** tự dùng `$GITHUB_TOKEN`.
* **1-Tap Project Scaffolder:** tạo nhanh dự án chuẩn với 5 bộ khung (**HTML + Tailwind**, **React + Vite**, **Node.js Express API**, **Python FastAPI**, **Static Portfolio**), tự tạo `.gitignore`, `README.md`, `git init` và chèn sẵn prompt vào chat.
* **`.env` & API Keys Vault:** lưu trữ an toàn các khóa API trong `env_vault.json` (`chmod 600`) và bơm 1 chạm vào `.env` của dự án (tự đảm bảo `.env` nằm trong `.gitignore`).
* **Mini API Tester (Postman thu gọn):** gửi `GET / POST / PUT / DELETE` kèm `Authorization` & JSON body, đo độ trễ `ms`, format JSON đẹp và **Gửi cho AI** phân tích lỗi.
* **Android Crash / Logcat Catcher (Shizuku `rish`):** lọc `FATAL EXCEPTION` / `AndroidRuntime` / `E/` theo package và 1 chạm **Gửi Crash cho AI**.
* **Clipboard History (12 mục gần nhất):** tự động ghi nhận 12 đoạn code / lỗi vừa copy trong phiên làm việc, chạm 1 cái để chèn thẳng vào ô chat.

### Nâng cấp trong v3.7 — Bộ Công cụ Dev & Quy trình AI:
* **Localhost Port Radar & LAN Preview:** quét các dev server đang chạy, mở xem trước, copy URL mạng LAN (`http://192.168.x.x:PORT`) hoặc kill cổng bị kẹt.
* **Dev Package Store (`pkg` Store):** cài 1 chạm 12 gói toolchain lập trình (`nodejs`, `python`, `git`, `gh`, `clang`, `golang`, `php`, `rust`, `openssh`, `ffmpeg`, `jq`, `ripgrep`).
* **SSH Key Manager (`ed25519`):** tạo & Copy Public Key trong 1 chạm để dán thẳng lên GitHub/GitLab.
* **Quick Assistive Dot (tùy chọn bật/tắt):** nút bóng nổi mini mép phải mở nhanh Snippets, Shell, Port Radar, Export Chat `.md` & Mod Tools.
* **Global Rules Editor (`AGENTS.md`) & Chat Export (`.md`):** sửa luật toàn cục cho AI kèm mẫu sẵn và xuất hội thoại ra Markdown trong `/storage/emulated/0/Documents/agy_exports/`.
* **Ngôn ngữ giao diện Mod (`Auto / Tiếng Việt / English`) & Xuất gói chẩn đoán (`.zip`):** chuyển ngôn ngữ đồng bộ cho toàn bộ HyperOS Bottom Sheet và xuất `core.log` đã lọc token nhạy cảm.

### Nâng cấp trong v3.6 — Bộ Công cụ Power-User:
* **Quick Shell (Mini Terminal):** chạy trực tiếp lệnh `bash`, `git`, `pkg`, `rish` trong HyperOS Bottom Sheet kèm nút lệnh nhanh và Copy output.
* **Prompt Snippets (Mẫu lệnh nhanh):** lưu & chèn 1 chạm các mẫu prompt hay dùng thẳng vào ô chat.
* **Custom Wallpaper & Theme `.zip` Importer (trong UI Studio):** chọn ảnh trực tiếp từ Thư viện ảnh làm hình nền hoặc giải nén cài nhanh file theme `.zip` vào `~/.gemini/config/plugins/`.
* **MCP Server Quick Manager (`agy-mcp`):** bật/tắt nhanh `Filesystem`, `GitHub` (tự gắn `$GITHUB_TOKEN`), `Context7`, `Memory`, `Fetch`, `SQLite` vào `mcp_config.json`.
* **Quản lý `agy-daemon` trực quan:** xem trạng thái, chạy ngay, tạm dừng, xem log hoặc xóa tác vụ nền bằng giao diện thẻ.
* **Bảo mật & Tiết kiệm pin:** khóa ứng dụng bằng **Vân tay / PIN (App Lock)**, **Eco / Low-Power Mode**, **Immersive Full-Screen Mode** và **Auto-Backup `.tar.gz` tự động trước khi cập nhật OTA**.

### Nâng cấp trong v3.5 — UI Studio (Tùy biến Giao diện Toàn diện):
* **UI Studio (`Hệ thống → Mod app → UI Studio` & `Mod Tools`):** tùy biến sâu và áp dụng trực tiếp cho cả **Mobile**, **Desktop Classic** và **Desktop Mod**:
  * **Gói giao diện 1 chạm (Presets):** `Cyber Glass`, `Compact Coder`, `Mobile Comfort`, `Reset Default`.
  * **Desktop Mod Viewport Width & Sidebar:** chọn độ rộng khung hình (`760px / 860px / 960px / 1024px / 1280px`) và độ rộng thanh Sidebar (`175px / 210px / 250px`).
  * **Mobile Home Default:** chọn màn hình khởi đầu là danh sách hội thoại hoặc mở thẳng **Full Home Wallpaper** giống Desktop.
  * **Tùy biến thị giác:** **Layout Density** (`Compact / Normal / Cozy`), **Chat & Code Font Size** (`90%–124%`), **Glassmorphism Blur** (`Off / Subtle / Medium / Strong`), **Corner Radius** (`6px–24px`), **Accent Color Tint** và **Wallpaper Dim Overlay** (`0%–55%`).

### Bản vá ổn định v3.4.1 – v3.4.3:
* **Mở trọn màn hình Home giống Desktop khi bấm `+ Cuộc trò chuyện mới` trên Mobile:** hiển thị đầy đủ hình nền Home Wallpaper của theme, lời chào và ô nhập liệu kèm nút quay lại (`←`) về danh sách hội thoại.
* **Bật nút `+ Cuộc trò chuyện mới` gốc ngay trên đầu thanh menu Mobile:** mở trực tiếp nút gốc của sidebar Mobile (ngay trên `Tự động hoá` / `Trình bổ trợ`) giống hệt Desktop Mode.
* **Sửa lỗi tab `Hệ thống → Mod app` hiển thị trống:** bổ sung render trực tiếp vào Settings Modal để mọi mục trong `Mod app` hiển thị đầy đủ trên cả Mobile và Desktop Mode, đồng thời tự động cập nhật thẻ `GitHub Access Token` ngay sau khi cài skill GitHub.
* **Vá lỗi bàn phím & vòng đời `AgySheet`:** thêm `SOFT_INPUT_ADJUST_RESIZE` tránh bàn phím che ô nhập liệu và chống crash `BadTokenException`.

### Nâng cấp mới trong v3.4:
* **Toàn bộ giao diện Mod chuyển sang HyperOS Bottom Sheet (`AgySheet`):** bỏ hoàn toàn hộp thoại `AlertDialog` khung xám mặc định của Android, thay bằng bảng trượt từ đáy lên bo góc hiện đại, thanh kéo drag handle, thẻ tùy chọn và nút bấm bo tròn đồng nhất cho tất cả công cụ (**Mod Tools**, **OTA**, **Quick Skills**, **Device Info**, **Shizuku**, **Backup/Restore**).
* **Tab riêng `Hệ thống → Mod app` trong Cài đặt:** gom toàn bộ các mục đã mod (**Desktop Mode**, **Desktop Layout Modded/Classic**, **Mod Tools**, **Quick Skills + Dọn skill rác**, **Shizuku**, **Device Info**, **GitHub Update (OTA)**) về một tab riêng ngay dưới `Các môi trường`.
* **Quản lý `GitHub Access Token` theo điều kiện:** tự động hiển thị khi đã cài skill/plugin GitHub; lưu bảo mật tại `~/.gemini/config/github_token` và tự export `$GITHUB_TOKEN` / `$GH_TOKEN` trong `profile.d` để các dự án & skill GitHub dùng chung tự động (có nút **Test** kiểm tra token).
* **Cải tiến bộ đọc Markdown của OTA:** hiển thị gọn gàng cả cú pháp lồng nhau (như ``**`code`**``) và tải trực tiếp APK ngay trong app.

### Nâng cấp từ v3.3:
* **Thiết kế lại giao diện Mod Tools trực quan dạng thẻ (Card Dashboard):** phân nhóm rõ ràng (`Skills & Sync`, `Backup & Data`, `Display, Power & Shizuku`, `System, Core & OTA`) với icon màu, mô tả ngắn và nhãn trạng thái trực tiếp (`ON/OFF`, `100%`, `Modded/Classic`, `v3.3`).
* **Cải tiến OTA Updater đọc Markdown & tải 100% trong app:** hiển thị release notes Markdown (tiêu đề, in đậm, danh sách, code) đẹp mắt, tải trực tiếp APK ngay trong app kèm thanh tiến trình + tốc độ `MB/s` và tự mở trình cài đặt Android (không chuyển ra trình duyệt).
* **Tích hợp sẵn 2 bộ Theme `neo-tokyo-cyber` & `wild-west-frontier`:** tự động giải nén sẵn vào `~/.gemini/config/plugins/` ngay lần khởi chạy đầu tiên.
* **Mở rộng Cài đặt Chung (`Settings → General`):**
  * Thêm nút **Kết nối Shizuku (ADB Shell)** kiểm tra nhanh `uid=2000` hoặc mở app Shizuku.
  * Thêm mục **Thông tin thiết bị (Device Info)** xem chi tiết CPU/ABI, RAM, Bộ nhớ, Android API, Core/Port, Shizuku kèm nút Copy.
  * Nâng cấp **Quick Skills**: cho phép cài lẻ từng skill, duyệt theo danh mục, cài lẻ từ URL `SKILL.md`, quản lý/gỡ từng skill đã cài và **Dọn skill rác**.
* **Chuyển đổi bố cục Desktop Mode (Modded ↔ Classic) & nút `+ New` trên Mobile:**
  * Công tắc **Desktop Layout (Modded)** trong *Giao diện (Appearance)* hoặc *Mod Tools* giúp chuyển qua lại giữa bố cục Desktop tối ưu `860px` và bố cục gốc trước khi mod.
  * Thêm nút **Cuộc trò chuyện mới (`+ New`)** ngay trên giao diện Mobile giống như Desktop.

### Nâng cấp từ v3.1 – v3.2:
* **Cài Skill Nhanh & Dọn Skill Rác (`Settings → General → Quick Skills`):**
  * Danh mục cài 1 chạm 17+ skill phổ biến: **Code & Web** (`Node.js`, `Python`, `HTML/CSS`, `PHP/Laravel`, `Rust`, `Java/Spring`, `TypeScript/React`, `Go`), **Database & Cloud** (`MySQL`, `PostgreSQL`, `MongoDB`, `Firebase`, `Docker`), **GitHub Actions**, **Google Gemini & DemoLab** (đồng bộ từ GitHub `google-gemini`), **Android** và **Security Audit**.
  * Nút **Dọn skill rác (`Clean Junk`)**: tự động quét các skill lỗi/rỗng, trùng lặp với plugin hoặc quá lớn gây tốn token và **hiển thị hộp thoại xác nhận** trước khi xóa.
* **Cập nhật OTA trực tiếp từ GitHub (`Settings → General → GitHub Update (OTA)`):**
  * Tự động kiểm tra bản phát hành mới từ `NgocNam2006/agy_mod`, tải trực tiếp file `.apk` trong app kèm thanh tiến trình và mở trình cài đặt Android (`AppFileProvider`).
* **Tối ưu giao diện Desktop Mode & Mobile Portrait (`mobile_polish.js`):**
  * Khắc phục hoàn toàn tình trạng chật chội, cắt chữ ở thanh sidebar và tab khi bật **Desktop Mode** trên điện thoại nhờ tự động mở rộng khung nhìn desktop `860px` co giãn mượt mà.
* **Bộ công cụ Mod Tools (`Settings → Appearance → Mod Tools`):**
  * **Sao lưu & khôi phục đa bản nén `.tar.gz`** (`agy-backup`, tùy chọn kèm lịch sử chat, tự động sửa đường dẫn sandbox `/data/user/0/com.agy*`).
  * **1-tap Git Sync** cho `skills`, `rules`, `AGENTS.md` với repo GitHub riêng.
  * **UI Scale / Zoom (`85% – 125%`)**, **Keep Screen On** & lối tắt cài đặt **Không hạn chế pin** (tối ưu cho Xiaomi/HyperOS).
  * **System Health & Storage** (xem trạng thái Core, heap, dung lượng app, Shizuku `rish` và dọn cache tạm), **Proxy & Custom Env Vars**, **Restart Core**, **Xem/Copy `core.log`**, **Xóa Cache WebView**.
* **Tích hợp Native Android & Ổn định nền:**
  * **App Shortcuts** (nhấn giữ icon ngoài màn hình chính để mở nhanh Mod Tools / Logs / Restart Core), **Notification Quick Actions** (nút Restart / Logs / Clear Cache trên thanh thông báo), **Android Share Sheet** (chia sẻ text/ảnh từ app khác vào Antigravity), **Smart Doze Watchdog** (tự phục hồi Core sau khi máy ngủ sâu), và **Git Auto-Fix** (`10-git-fix.sh`).
* **Ký APK bằng Release Keystore cố định & mở rộng CI Tests:**
  * Hỗ trợ ký Release Keystore qua GitHub Actions Secrets (`RELEASE_KEYSTORE_BASE64`, `RELEASE_KEY_ALIAS`, `RELEASE_KEYSTORE_PASS`, `RELEASE_KEY_PASS`) giúp cập nhật đè mượt mà không mất dữ liệu, chạy đủ 3 bộ test (`builder`, `patches`, `web`).

### Nền tảng từ v3.0 (so với bản gốc `v2.4.1` / `Core 2.11.0`):

* **Nâng cấp lõi `language_server` & Web UI từ `2.11.0` → `2.43.1`:**
  * Đồng bộ các tính năng mới nhất từ bản PC (Linux ARM64), bao gồm đầy đủ model mới/tiết kiệm, Orchestrator, hệ thống Plugins mới và hỗ trợ đa ngôn ngữ (Tiếng Việt, Tiếng Anh,...).
* **Package độc lập `com.agy.mod` (chạy song song):**
  * Đổi package name sang **`com.agy.mod`**, tên app **`Antigravity Mod`**, cổng HTTPS **`45167`**, gateway **`45170`**, quyền broadcast/FileProvider riêng — cài đặt & chạy song song hoàn toàn độc lập với bản `com.agy` gốc.
* **HTTP/2 (`h2`) Multiplexing & Loopback TLS Warmup:**
  * `AppLoader.java`, `AgyWebViewClient.java`, và `CoreReadyProbe.java` được nâng cấp để chấp nhận chứng chỉ tự ký ngẫu nhiên mỗi lần khởi chạy của `2.43.1` trên `127.0.0.1:<port>`.
  * Giải phóng hoàn toàn giới hạn 6 kết nối song song của HTTP/1.1, giúp `% quota`, hộp thoại cho phép lệnh, luồng thực thi trực tiếp và background tasks hiển thị đồng thời mượt mà.
* **Hỗ trợ đa ngôn ngữ (i18n) đầy đủ:**
  * Bỏ cờ `--web_bundle_path` trong `RuntimeManager.java` để `language_server` tự phục vụ các gói `/i18n/*.json` nhúng sẵn (vẫn giữ `LocalAssetServer` cho các file web đã patch).
  * Tự động rewrite `/generated/i18n/` → `/i18n/` trong `web/src/core/fetch-rewrite.js` để tránh lỗi mất nhãn chữ (404) trên giao diện Tiếng Việt / Tiếng Anh.
* **Cập nhật Binary Patch Engine (`modules/patches/groups/`) cho `2.43.1`:**
  * `fchmodat.py`: tương thích hàm `syscall.fchmodat2` trên Go mới (khi `MOVZ X0, #53` đã tồn tại song song với `MOVZ X0, #452`).
  * `sigill_handler.py` & `resolv_redirect.py`: hỗ trợ linh hoạt 1 hoặc 2 vị trí patch (`2.43.1` có 1 Go ELF thay vì 2).
  * `crash_suppressor.py`: khớp động offset `ADRP`/`LDR` và hỗ trợ bố cục atomic preinit gọn hơn cho CPU ARMv8.0-A.
  * `enterprise_auth.py`: bỏ qua an toàn khi chữ ký gate cũ không còn trong `2.43.1+`.
* **Cập nhật Web UI Patcher (`web/patch_main.py`):**
  * Chèn lại nút bật/tắt **Desktop Mode** tương thích với màn hình **Appearance** mới của `2.43.1+`.
  * **Khôi phục mục `Trình bổ trợ (Customizations)` ngay trong Cài đặt (⚙️):** gỡ 2 bộ lọc ẩn `"Customizations"` khi bật Plugins mới (`YGc()` và danh sách menu Cài đặt), giúp xem lại **Token Usage** (biểu đồ phân tích Rules / Skills / Subagents / MCP Tools) và toàn bộ danh sách Skills/Rules/MCP trực tiếp trong Cài đặt.
* **Tự động hóa Build & Release hằng ngày bằng GitHub Actions (`.github/workflows/build-and-release.yml`):**
  * Tự động kiểm tra kho APT ARM64 của Google **mỗi ngày (09:00 giờ VN / 02:00 UTC)**: nếu có bản Core mới hơn `config/app.env`, CI tự tải `.deb`, chạy đủ 3 bộ unit tests (`builder`, `patches`, `web` + `node --check`), build APK, ký bằng Release Keystore cố định và phát hành thẳng lên **GitHub Releases** (nếu không có bản mới sẽ dừng sau ~10 giây).

---

## 3. Tính năng chính (Key Features)

* **Autonomous Coding Agent:** Lập kế hoạch, đọc/chỉnh sửa nhiều file trong repo, chạy lệnh shell, kiểm thử và tự sửa lỗi build ngay trên điện thoại.
* **Quản lý gói `pkg` tích hợp:** Cài nhanh công cụ phát triển (`git`, `python`, `nodejs`, `clang`,...) từ kho Termux ngay trong app.
* **Hỗ trợ Shizuku (`rish`):** Thực thi lệnh quyền ADB (`uid=2000`) không cần root (cài APK, `logcat`, `dumpsys`, truy cập thư mục hạn chế).
* **Micro-Daemon nền (`agy-daemon`):** Siêu nhẹ (<10 MB RAM), hỗ trợ cron scheduler, theo dõi file, hàng đợi tác vụ AI và thông báo trạng thái Android (`agy-notify`).
* **Tương thích ARMv8.0-A (`liblse_compat.so`):** Giả lập trong suốt lệnh nguyên tử LSE & SIMD giúp chạy ổn định trên cả các CPU đời cũ.
* **Chế độ Desktop (Desktop Mode):** Chuyển đổi nhanh trong **Cài đặt → Giao diện (Appearance)** cho máy tính bảng, bàn phím rời hoặc Samsung DeX.
* **Trình bổ trợ (Customizations) đầy đủ:** Xem chi tiết ngân sách token (Token Usage) và quản lý Rules, Skills, Subagents, MCP Tools ngay trong **Cài đặt (⚙️)**.

---

## 4. Cài đặt & Bắt đầu nhanh (Quick Start)

1. **Tải APK** mới nhất từ [NgocNam2006/agy_mod/releases](https://github.com/NgocNam2006/agy_mod/releases):
   * `antigravity-mod-4.4.apk` (`com.agy.mod`, cổng `45167`).
   * *Có thể cài song song với bản gốc `com.agy` và nâng cấp đè trực tiếp giữa các bản `com.agy.mod` mà không mất dữ liệu.*
2. **Cấp quyền bộ nhớ** (`All Files Access`). *(Tùy chọn: bật **Shizuku** để dùng `rish` quyền ADB).*
3. **Cài môi trường dòng lệnh** trong terminal hoặc nhờ agent chạy giúp:
   ```bash
   pkg update && pkg install git python nodejs
   ```

> [!TIP]
> **Dành cho người dùng chuyển từ bản gốc `com.agy`:**  
> Các dự án lưu trong `/storage/emulated/0/...` có thể mở trực tiếp từ `com.agy.mod`. Nếu bạn copy file `~/.gitconfig` từ `com.agy` sang, hãy kiểm tra lại đường dẫn `http.sslcainfo` và đổi `/data/user/0/com.agy/...` thành `/data/user/0/com.agy.mod/...`.

---

## 5. Thông số định danh & Cổng mạng

| Thuộc tính | Release (`com.agy.mod`) | Dev (`com.agy.mod.dev`) |
| :--- | :--- | :--- |
| **Package Name** | `com.agy.mod` | `com.agy.mod.dev` |
| **App Name** | `Antigravity Mod` | `Antigravity Mod Dev` |
| **App Version** | `4.4` (`versionCode 51`) | `4.4` (`versionCode 51`) |
| **Upstream Core** | `2.43.1` (ARM64) | `2.43.1` (ARM64) |
| **HTTPS Port** | `45167` | `45168` |
| **Gateway Port** | `45170` | `45171` |
| **Min / Target SDK** | API `24` (Android 7.0) / API `28` | API `24` (Android 7.0) / API `28` |

*(Cấu hình tập trung tại [`config/app.env`](config/app.env).)*

---

## 6. Cấu trúc mã nguồn (Repository Structure)

```text
agy_mod/
├── .github/workflows/
│   └── build-and-release.yml  # CI/CD tự động tải Core ARM64, test, build & publish Release
├── config/
│   ├── app.env                # Package name (com.agy.mod), version (4.4), cổng mạng
│   └── AGENTS.md              # Quy tắc môi trường Android cho AI agent
├── modules/                   # 6 subsystem độc lập (kiến trúc gốc v2.4+)
│   ├── core/                  # Giải nén core, glibc loader, shims, SHA-256 manifest
│   ├── patches/               # Binary patch engine (syscalls, resolv, SIGILL, failfast, PTY)
│   ├── io/                    # I/O Bus: event broker, FIFO pipes, stream splitter
│   ├── env/                   # Path resolver, diagnostics, Flight Recorder logs, CLI
│   ├── builder/               # Bộ build APK không Gradle (javac, D8, aapt, zipalign, apksigner)
│   └── runner/                # Khởi chạy core độc lập, kiểm tra cổng, E2E tests
├── app/                       # Android host app (Splash, WebView, HTTP/2 TLS warmup, bridges)
├── web/                       # Frontend UI (2.43.1), patch_main.py, touch/i18n/bridge fragments
│   ├── src/                   # Mã nguồn rời của boot, core (endpoints, fetch-rewrite) & patches
│   └── generated/             # Bundle JS sau khi build & patch
├── env/                       # Bionic userspace overlay, Termux pkg manager, liblse_compat
├── docs/assets/               # Logo, ảnh minh họa giao diện
├── build.sh                   # Script gốc build APK
└── test_all_modules.sh        # Chạy toàn bộ test suite
```

---

## 7. Hướng dẫn Build & Kiểm thử (Building & Testing)

### Cách 1: Build tự động trên GitHub Actions *(Khuyến nghị)*
1. Fork hoặc push repo lên GitHub.
2. Vào tab **Actions** → chọn **Build and Release Antigravity APKs** → **Run workflow**.
3. *(Tùy chọn)* Nhập `core_version` (ví dụ `2.43.1` hoặc `latest`) và `tag_name` (ví dụ `v4.4-core-2.43.1`).
4. Sau khoảng ~3 phút, tải file APK & `SHA256SUMS.txt` tại mục **Releases** của repo.

### Cách 2: Build cục bộ (Linux / Android ARM64)
Yêu cầu: `openjdk-17`, `python3`, `aapt`, `zipalign`, `apksigner` (và `nodejs` để chạy `node --check`). Đặt `language_server.tar.gz` vào `modules/core/pristine/` rồi chạy:

```bash
# Build lại các bundle web & kiểm tra selftest
bash web/build.sh
bash web/tests/selftest.sh

# Chạy kiểm thử binary patches
bash modules/patches/tests/run_all.sh

# Build APK release (dist/antigravity.apk)
bash build.sh

# Build APK dev cài song song (dist/antigravity-dev.apk)
bash build.sh --dev
```

> [!TIP]
> Mỗi module trong `modules/`, `app/`, `web/` và `env/` đều có file `README.md` riêng mô tả chi tiết kiến trúc kỹ thuật nội bộ (kế thừa từ repo gốc).

---

## 8. Tác giả, Ghi công & Giấy phép (Credits & License)

* **Tác giả gốc (Original Author):** [**werdio325-png**](https://github.com/werdio325-png)
  * Repo gốc: [**werdio325-png/antigravity-android**](https://github.com/werdio325-png/antigravity-android) *(phiên bản gốc v2.4.1 / Core 2.11.0)*
  * Toàn bộ nền tảng kiến trúc native Bionic/ARM64, 6 module lõi (`modules/*`), trình giả lập `liblse_compat.so`, micro-daemon `agy-daemon`, cầu nối Shizuku (`rish`), `pkg` manager và bộ build APK không cần Gradle đều là công trình của tác giả gốc.
* **Tác giả bản Mod (Mod Author):** [**NgocNam2006**](https://github.com/NgocNam2006)
  * Repo mod: [**NgocNam2006/agy_mod**](https://github.com/NgocNam2006/agy_mod) *(từ v2.5.x → v4.4 / Core 2.43.1)*
  * Phụ trách nâng cấp nhân `language_server` & giao diện Web UI lên `2.43.1`, tách package `com.agy.mod`, cập nhật các bản vá binary/ARMv8.0, sửa HTTP/2 multiplexing & TLS warmup, sửa hiển thị đa ngôn ngữ `/i18n/`, khôi phục mục **Trình bổ trợ (Customizations)** trong Cài đặt và xây dựng quy trình CI/CD trên GitHub Actions.

<div align="center"> 
  <br/>
  <sub>Phát hành theo giấy phép <a href="LICENSE">Apache 2.0 License</a> &bull; Dựa trên dự án mã nguồn mở <a href="https://github.com/werdio325-png/antigravity-android">werdio325-png/antigravity-android</a></sub>
</div>
