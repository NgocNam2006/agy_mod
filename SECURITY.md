# Security Policy / Chính sách Bảo mật

## Supported Versions / Phiên bản được hỗ trợ

Only the latest release branch receives security fixes and updates via in-app OTA:

| Version / Phiên bản | Supported / Hỗ trợ | Notes / Ghi chú |
| ------------------- | ------------------ | --------------- |
| **v4.x (Latest)**   | :white_check_mark: Yes | Active updates via GitHub Releases & In-App OTA |
| **v3.x**            | :warning: Deprecated | Please upgrade to `v4.x` via OTA |
| **< v3.0**          | :x: No | End of support |

---

## Reporting a Vulnerability / Báo cáo lỗ hổng bảo mật

If you discover a security vulnerability in **Antigravity Mod (`com.agy.mod`)**, please report it responsibly **without disclosing exploit details publicly** before a fix is published:

1. **GitHub Security Advisories (Recommended):** Open a private vulnerability report under the **Security → Advisories → Report a vulnerability** tab of `NgocNam2006/agy_mod`.
2. **In-App Mod Author Feedback:** Open **Settings → Gửi Ý Kiến Phản Hồi Cho Mod Author** inside the app and describe the issue clearly.

**What to include / Thông tin cần cung cấp:**
- App version (`v4.x`), Android version, and device model.
- Clear steps to reproduce the issue and potential impact.
- Never attach your real API keys, OAuth tokens, or GitHub PATs in a report.

---

## Security Architecture & Privacy / Kiến trúc Bảo mật & Quyền riêng tư

- **100% Local Execution & Zero Telemetry by Mod:** Antigravity Mod does not collect, sell, or transmit your code, prompts, or secrets to any Mod Author server. The optional *Send Feedback to Mod Author* form only sends what you explicitly submit.
- **APK Integrity & Signing:** All official releases on `NgocNam2006/agy_mod/releases` are built automatically by GitHub Actions, signed with a consistent Release Keystore, and accompanied by `SHA256SUMS.txt`. Always verify the SHA-256 checksum and only download APKs from the official repository.
- **Private Secret Storage:**
  - `.env & API Keys Vault` (`~/.gemini/config/env_vault.json`) and GitHub Personal Access Tokens (`~/.gemini/config/github_token`) are stored strictly inside Android's app-private sandbox with owner-only permissions (`chmod 600`).
  - Exporting Diagnostics (`.zip`) automatically redacts tokens, Bearer headers, and sensitive credentials from `core.log`.
- **Optional App Lock:** Biometric / PIN App Lock can be enabled in **Settings → System → Mod app** to protect local projects, tokens, and Shizuku access on launch.
- **Elevated Shell (`Shizuku / rish`):** Shizuku integration is optional and requires explicit user authorization in the Shizuku app. Never run untrusted shell commands or install unverified APKs.

---

## Legal & Security Disclaimer / Miễn trừ Trách nhiệm Pháp lý

- **Independent Project:** Antigravity Mod (`com.agy.mod`) is an independent, community-maintained open-source modification under the **Apache License 2.0** (see [LICENSE](LICENSE) and [NOTICE](NOTICE)). It is **not affiliated with or endorsed by Google LLC**.
- **Use at Your Own Risk:** This software provides local shell, Git, and optional ADB/Shizuku tooling on an **"AS IS" basis without warranty of any kind**. The Mod Author (**NgocNam2006**) is not responsible for:
  - Any data loss, device misconfiguration, or damages caused by commands executed by the user or AI agents.
  - Third-party modified or repackaged APKs downloaded outside `https://github.com/NgocNam2006/agy_mod/releases`.
  - Upstream service changes, account policies, or vulnerabilities in external third-party packages/skills installed by the user.
