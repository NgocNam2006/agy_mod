<p align="center">
  <b><a href="#chính-sách-bảo-mật-tiếng-việt">Tiếng Việt</a></b> &nbsp;&bull;&nbsp; <a href="#security-policy-english">English</a>
</p>

---

# Chính sách Bảo mật (Tiếng Việt)

## 1. Phiên bản được hỗ trợ

Chỉ nhánh phát hành mới nhất nhận được các bản vá lỗi bảo mật và cập nhật OTA trực tiếp trong ứng dụng:

| Phiên bản | Trạng thái hỗ trợ | Ghi chú |
| --------- | ----------------- | ------- |
| **v4.x (Mới nhất)** | :white_check_mark: Có | Cập nhật liên tục qua GitHub Releases & OTA trong app |
| **v3.x** | :warning: Đã cũ | Vui lòng cập nhật lên `v4.x` qua **GitHub Update (OTA)** |
| **< v3.0** | :x: Ngừng hỗ trợ | Không còn nhận bản vá |

## 2. Cách báo cáo lỗ hổng bảo mật

Nếu bạn phát hiện lỗ hổng bảo mật trong **Antigravity Mod (`com.agy.mod`)**, vui lòng báo cáo có trách nhiệm và **không đăng công khai chi tiết khai thác** trước khi bản vá được phát hành:

1. **GitHub Security Advisories (Khuyên dùng):** Mở báo cáo lỗ hổng riêng tư tại tab **Security → Advisories → Report a vulnerability** trên repo `NgocNam2006/agy_mod`.
2. **Form phản hồi ngay trong ứng dụng:** Mở **Cài đặt → Gửi Ý Kiến Phản Hồi Cho Mod Author** và mô tả rõ vấn đề.

**Thông tin nên cung cấp:**
- Phiên bản ứng dụng (`v4.x`), phiên bản Android và dòng máy.
- Các bước tái hiện cụ thể và mức độ ảnh hưởng.
- **Tuyệt đối không gửi kèm** API key thật, OAuth token hay GitHub PAT trong báo cáo.

## 3. Kiến trúc bảo mật & Quyền riêng tư

- **Chạy cục bộ 100% & Không thu thập dữ liệu:** Antigravity Mod không thu thập, bán hay gửi mã nguồn, prompt hoặc khóa bí mật của bạn về máy chủ của tác giả bản Mod. Form *Gửi Ý Kiến Phản Hồi Cho Mod Author* chỉ gửi đúng nội dung bạn chủ động nhấn gửi.
- **Tính toàn vẹn & Chữ ký APK:** Mọi bản phát hành chính thức tại `NgocNam2006/agy_mod/releases` đều được build tự động trên GitHub Actions, ký bằng Release Keystore cố định và đi kèm mã kiểm tra `SHA256SUMS.txt`. Luôn kiểm tra mã SHA-256 và chỉ tải APK từ repo chính thức.
- **Lưu trữ khóa bí mật an toàn:**
  - Kho khóa `.env & API Keys Vault` (`~/.gemini/config/env_vault.json`) và `GitHub Access Token` (`~/.gemini/config/github_token`) chỉ lưu cục bộ trong vùng nhớ riêng tư của ứng dụng Android với quyền chỉ chủ sở hữu được đọc/ghi (`chmod 600`).
  - Tính năng **Xuất gói chẩn đoán (`.zip`)** tự động ẩn toàn bộ token, Bearer header và thông tin nhạy cảm khỏi `core.log`.
- **Khóa ứng dụng tùy chọn (`App Lock`):** Có thể bật khóa bằng **Vân tay / PIN** trong **Cài đặt → Hệ thống → Mod app** để bảo vệ dự án, token và quyền Shizuku khi mở app.
- **Quyền ADB nâng cao (`Shizuku / rish`):** Hoàn toàn tùy chọn và chỉ hoạt động khi bạn tự cấp quyền trong ứng dụng Shizuku. Không chạy các lệnh shell không rõ nguồn gốc hoặc cài đặt file APK chưa xác minh.

## 4. Miễn trừ trách nhiệm bảo mật & pháp lý

- **Dự án cộng đồng độc lập:** Antigravity Mod (`com.agy.mod`) là bản mod mã nguồn mở độc lập theo giấy phép **Apache License 2.0** (xem [LICENSE](LICENSE) và [NOTICE](NOTICE)), **không liên kết, không được tài trợ hay xác nhận bởi Google LLC**.
- **Người dùng tự chịu trách nhiệm khi sử dụng:** Ứng dụng cung cấp công cụ terminal cục bộ, Git và tùy chọn Shizuku/ADB theo nguyên trạng (**"AS IS"**), không kèm bất kỳ bảo đảm nào. Tác giả bản Mod (**NgocNam2006**) không chịu trách nhiệm pháp lý đối với:
  - Mọi mất mát dữ liệu, lỗi cấu hình thiết bị hoặc thiệt hại phát sinh từ các lệnh do người dùng hoặc AI thực thi.
  - Các bản APK bị chỉnh sửa hoặc đóng gói lại bởi bên thứ ba ngoài `https://github.com/NgocNam2006/agy_mod/releases`.
  - Thay đổi dịch vụ, chính sách tài khoản từ phía nhà cung cấp gốc hoặc lỗ hổng của các gói/skill bên thứ ba do người dùng tự cài thêm.

---

# Security Policy (English)

## 1. Supported Versions

Only the latest release branch receives security fixes and updates via in-app OTA:

| Version | Supported | Notes |
| ------- | --------- | ----- |
| **v4.x (Latest)** | :white_check_mark: Yes | Active updates via GitHub Releases & In-App OTA |
| **v3.x** | :warning: Deprecated | Please upgrade to `v4.x` via **GitHub Update (OTA)** |
| **< v3.0** | :x: No | End of support |

## 2. Reporting a Vulnerability

If you discover a security vulnerability in **Antigravity Mod (`com.agy.mod`)**, please report it responsibly **without disclosing exploit details publicly** before a fix is published:

1. **GitHub Security Advisories (Recommended):** Open a private vulnerability report under **Security → Advisories → Report a vulnerability** in `NgocNam2006/agy_mod`.
2. **In-App Mod Author Feedback:** Open **Settings → Gửi Ý Kiến Phản Hồi Cho Mod Author** inside the app and describe the issue clearly.

**What to include:**
- App version (`v4.x`), Android version, and device model.
- Clear steps to reproduce the issue and potential impact.
- Never attach your real API keys, OAuth tokens, or GitHub PATs in a report.

## 3. Security Architecture & Privacy

- **100% Local Execution & Zero Telemetry by Mod:** Antigravity Mod does not collect, sell, or transmit your code, prompts, or secrets to any Mod Author server. The optional *Send Feedback to Mod Author* form only sends what you explicitly submit.
- **APK Integrity & Signing:** All official releases on `NgocNam2006/agy_mod/releases` are built automatically by GitHub Actions, signed with a consistent Release Keystore, and accompanied by `SHA256SUMS.txt`. Always verify the SHA-256 checksum and only download APKs from the official repository.
- **Private Secret Storage:**
  - `.env & API Keys Vault` (`~/.gemini/config/env_vault.json`) and GitHub Personal Access Tokens (`~/.gemini/config/github_token`) are stored strictly inside Android's app-private sandbox with owner-only permissions (`chmod 600`).
  - Exporting Diagnostics (`.zip`) automatically redacts tokens, Bearer headers, and sensitive credentials from `core.log`.
- **Optional App Lock:** Biometric / PIN App Lock can be enabled in **Settings → System → Mod app** to protect local projects, tokens, and Shizuku access on launch.
- **Elevated Shell (`Shizuku / rish`):** Shizuku integration is optional and requires explicit user authorization in the Shizuku app. Never run untrusted shell commands or install unverified APKs.

## 4. Legal & Security Disclaimer

- **Independent Project:** Antigravity Mod (`com.agy.mod`) is an independent, community-maintained open-source modification under the **Apache License 2.0** (see [LICENSE](LICENSE) and [NOTICE](NOTICE)). It is **not affiliated with or endorsed by Google LLC**.
- **Use at Your Own Risk:** This software provides local shell, Git, and optional ADB/Shizuku tooling on an **"AS IS" basis without warranty of any kind**. The Mod Author (**NgocNam2006**) is not responsible for:
  - Any data loss, device misconfiguration, or damages caused by commands executed by the user or AI agents.
  - Third-party modified or repackaged APKs downloaded outside `https://github.com/NgocNam2006/agy_mod/releases`.
  - Upstream service changes, account policies, or vulnerabilities in external third-party packages/skills installed by the user.
