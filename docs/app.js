(function () {
  const REPO = 'NgocNam2006/agy_mod';
  const SHOTS = {
    hero: { dark: 'assets/hero_dark.png', light: 'assets/hero_light.png' },
    workspace: { dark: 'assets/workspace_dark.png', light: 'assets/workspace_light.png' },
    desktop: { dark: 'assets/settings_desktop_mode_dark.png', light: 'assets/settings_desktop_mode_light.png' },
    exec: { dark: 'assets/demo_exec_dark.png', light: 'assets/demo_exec_light.png' },
    bench: { dark: 'assets/demo_benchmark_dark.png', light: 'assets/demo_benchmark_light.png' }
  };

  const I18N = {
    vi: {
      nav_download: 'Tải về',
      nav_features: 'Tính năng',
      nav_showcase: 'Giao diện',
      nav_install: 'Cài đặt',
      nav_security: 'Bảo mật & Pháp lý',
      pill_loading: 'Đang đồng bộ phiên bản mới nhất...',
      hero_title: 'Lập trình <span class="grad">AI tự trị</span><br />trên Android ARM64',
      hero_sub: 'Antigravity Mod là bản nâng cấp bare-metal native chạy trực tiếp trên Android không cần PRoot — tích hợp bộ công cụ Vibe Coding, Floating Diff Counter, App Manager, Device Optimizer và cập nhật OTA ngay trong app.',
      cta_download: 'Tải APK mới nhất (arm64-v8a)',
      cta_github: 'Xem mã nguồn trên GitHub',
      dl_title: 'Tải về đồng bộ với GitHub Releases',
      dl_desc: 'Tự động cập nhật phiên bản APK mới nhất đã ký bằng Release Keystore cố định, dung lượng tệp, mã băm SHA-256 và ghi chú phát hành trực tiếp từ GitHub.',
      rel_status_latest: 'Mới nhất',
      rel_meta_loading: 'Đang tải thông tin bản phát hành từ GitHub...',
      dl_apk_btn: 'Tải xuống APK',
      dl_all_btn: 'Trang Release',
      rel_notes_loading: 'Đang tải ghi chú phát hành...',
      rel_history_title: 'Các phiên bản gần đây',
      feat_title: 'Tính năng nổi bật',
      feat_desc: 'Đóng gói gọn gàng trong giao diện HyperOS Bottom Sheet, hỗ trợ tìm kiếm nhanh và dùng ngay chỉ với 1 chạm.',
      f1_title: 'Bộ đếm Code nổi & Git Diff',
      f1_desc: 'Hiển thị trực tiếp tổng dòng code + / - trên màn hình, xem Git Diff tô màu, gửi AI Review và tạo Commit Message 1 chạm.',
      f2_title: 'Xem trước Web & Bắt lỗi JS',
      f2_desc: 'Mở trực tiếp localhost ngay trong app, tự động bắt lỗi Console và bấm 1 chạm gửi thẳng cho AI sửa lỗi.',
      f3_title: 'Khởi tạo Dự án & Kho .env',
      f3_desc: 'Tạo khung HTML, React+Vite, Express, FastAPI, Telegram Bot trong 1 chạm; lưu khóa API riêng tư (chmod 600).',
      f4_title: 'Quản lý App & Tối ưu Thiết bị',
      f4_desc: 'Trích xuất APK, Force Stop/Đóng băng app, Live Logcat & quét tối ưu toàn thiết bị 3 cấp độ qua Shizuku (uid=2000).',
      f5_title: 'Wi-Fi Share (+ QR) & SQLite',
      f5_desc: 'Chia sẻ thư mục qua Wi-Fi kèm mã QR cho PC, xem bảng .db/.sqlite, nén dự án sạch .zip và chẩn đoán mạng LAN.',
      f6_title: 'Neo-Tokyo UI & Night Shield',
      f6_desc: 'Chuyển Mobile / Desktop Mod, ảnh nền từ Thư viện, nhập theme .zip, lọc ánh sáng xanh ban đêm và khóa xoay nhanh.',
      f7_title: '100% Native ARM64 (0% PRoot)',
      f7_desc: 'Lõi language_server ARM64 chạy trực tiếp trên nhân Linux, hỗ trợ bash, git, python, node, pkg và agy-daemon.',
      f8_title: 'Cập nhật OTA & Sao lưu',
      f8_desc: 'Kiểm tra bản phát hành GitHub ngay trong app, tự động sao lưu .tar.gz trước khi nâng cấp và khôi phục cấu hình Mod 1 chạm.',
      prev_title: 'Ảnh chụp thực tế trên Android',
      prev_desc: 'Chuyển đổi chế độ Sáng / Tối ở góc trên để xem đồng bộ giao diện Dark & Light.',
      tab_hero: 'Giao diện chính',
      tab_workspace: 'Không gian dự án',
      tab_desktop: 'Chế độ Desktop',
      tab_exec: 'Thực thi cục bộ',
      tab_bench: 'Hiệu năng Native',
      dl_steps_title: 'Hướng dẫn cài đặt nhanh',
      dl_steps_sub: 'Có thể cài song song với bản gốc (khác package name com.agy.mod). Chỉ mất chưa đầy 1 phút.',
      s1_title: 'Tải và cài đặt APK',
      s1_desc: 'Nhấn nút Tải xuống APK ở trên để tải bản mới nhất đã được ký sẵn trực tiếp từ GitHub Releases.',
      s2_title: 'Đăng nhập & Đồng ý Điều khoản',
      s2_desc: 'Đăng nhập tài khoản Google của bạn, xác nhận Bản quyền & Bảo mật và mở Cài đặt → Hệ thống → Mod app.',
      s3_title: 'Cập nhật OTA tự động',
      s3_desc: 'Khi có phiên bản mới, mở Cài đặt → GitHub Update (OTA) ngay trong app để tải và nâng cấp trực tiếp.',
      sec_title: 'Bảo mật, Bản quyền & Miễn trừ Pháp lý',
      sec_desc: 'Minh bạch mã nguồn mở theo giấy phép Apache License 2.0 — ưu tiên quyền riêng tư cục bộ và bảo vệ rõ ràng trách nhiệm pháp lý cho người dùng lẫn tác giả bản Mod.',
      sec_badge_1: 'Bảo mật',
      sec_c1_title: 'Bảo mật & Quyền riêng tư',
      sec_l1: 'Chạy cục bộ 100%, không thu thập hay gửi mã nguồn, prompt hoặc khóa bí mật về máy chủ của Mod Author.',
      sec_l2: 'APK chính thức build tự động bằng GitHub Actions, ký Release Keystore cố định và kèm mã kiểm chứng SHA256SUMS.txt.',
      sec_l3: 'Kho .env Vault & GitHub Token lưu quyền riêng tư (chmod 600), hỗ trợ khóa app Vân tay/PIN và tự ẩn token khi xuất log.',
      sec_l4: 'Báo cáo lỗ hổng bảo mật riêng tư qua GitHub Security Advisories hoặc form phản hồi trong ứng dụng.',
      sec_btn_policy: 'Chính sách Bảo mật (SECURITY.md)',
      sec_badge_2: 'Pháp lý',
      sec_c2_title: 'Bản quyền & Miễn trừ Trách nhiệm',
      sec_r1: 'Phát hành theo Apache License 2.0 (tác giả gốc werdio325-png, tác giả bản Mod NgocNam2006).',
      sec_r2: 'Dự án cộng đồng độc lập, không liên kết, không được tài trợ hay xác nhận bởi Google LLC.',
      sec_r3: 'Phần mềm cung cấp nguyên trạng ("AS IS") cho mục đích học tập và phát triển cá nhân, không kèm bảo hành.',
      sec_r4: 'Người dùng tự chịu trách nhiệm khi chạy lệnh Terminal / Shizuku ADB; Mod Author miễn trừ mọi trách nhiệm pháp lý theo Điều 7 & 8 Apache-2.0.',
      sec_btn_license: 'Giấy phép (LICENSE)',
      sec_btn_notice: 'Thông báo Pháp lý (NOTICE)',
      footer_credits: '<strong>Copyright &copy; 2027 NgocNam2006 (Antigravity Mod)</strong><br />Mã nguồn mở theo giấy phép <a href="https://github.com/NgocNam2006/agy_mod/blob/main/LICENSE" target="_blank" rel="noopener">Apache License 2.0</a>. Phát triển dựa trên <a href="https://github.com/werdio325-png/antigravity-android" target="_blank" rel="noopener">werdio325-png/antigravity-android</a>.'
    },
    en: {
      nav_download: 'Download',
      nav_features: 'Features',
      nav_showcase: 'Preview',
      nav_install: 'Install',
      nav_security: 'Security & Legal',
      pill_loading: 'Syncing latest release...',
      hero_title: 'Autonomous <span class="grad">AI Coding</span><br />on Android ARM64',
      hero_sub: 'Antigravity Mod is a bare-metal native build running directly on Android without PRoot — featuring a full Vibe Coding suite, Floating Diff Counter, App Manager, Device Optimizer, and in-app OTA updates.',
      cta_download: 'Download Latest APK (arm64-v8a)',
      cta_github: 'View Source on GitHub',
      dl_title: 'Live Sync with GitHub Releases',
      dl_desc: 'Automatically fetches the latest Release-Keystore-signed APK, file size, SHA-256 checksums, and release notes directly from GitHub.',
      rel_status_latest: 'Latest',
      rel_meta_loading: 'Loading release metadata from GitHub...',
      dl_apk_btn: 'Download APK',
      dl_all_btn: 'All Releases',
      rel_notes_loading: 'Loading release notes...',
      rel_history_title: 'Recent Releases',
      feat_title: 'Key Features',
      feat_desc: 'Packaged cleanly inside HyperOS Bottom Sheets with instant search and 1-tap developer workflows.',
      f1_title: 'Floating Diff Counter & Git Diff',
      f1_desc: 'Live floating + / - edited lines badge on screen, color-coded Git Diff viewer, 1-tap AI Code Review & Commit Message generator.',
      f2_title: 'Live Web Preview & Console Catcher',
      f2_desc: 'Preview localhost servers right inside the app, capture JS console errors automatically, and send them to AI in 1 tap.',
      f3_title: 'Project Starter & .env Vault',
      f3_desc: 'Scaffold HTML, React+Vite, Express, FastAPI, or Telegram Bot in 1 tap; store API secrets privately (chmod 600).',
      f4_title: 'App Manager & Device Optimizer',
      f4_desc: 'Extract APKs, Force Stop/Freeze apps, Live Logcat viewer & 3-tier full-device optimization via Shizuku (uid=2000).',
      f5_title: 'Wi-Fi Share (+ QR) & SQLite',
      f5_desc: 'Share any folder over Wi-Fi with scannable QR code, browse .db/.sqlite tables, export clean .zip & run LAN diagnostics.',
      f6_title: 'Neo-Tokyo UI & Night Shield',
      f6_desc: 'Switch Mobile / Desktop Mod layouts, pick Gallery wallpapers, import .zip themes, blue-light Night Shield & rotation lock.',
      f7_title: '100% Native ARM64 (0% PRoot)',
      f7_desc: 'ARM64 language_server runs natively on the Linux kernel with real bash, git, python, node, pkg & agy-daemon.',
      f8_title: 'In-App OTA & Config Backup',
      f8_desc: 'Check GitHub releases inside the app, auto-backup .tar.gz before upgrading, and export/restore Mod settings in 1 tap.',
      prev_title: 'Real Android Screenshots',
      prev_desc: 'Toggle Dark / Light theme in the header to preview both themes in sync.',
      tab_hero: 'Main Interface',
      tab_workspace: 'Workspace',
      tab_desktop: 'Desktop Mode',
      tab_exec: 'Local Execution',
      tab_bench: 'Native Speed',
      dl_steps_title: 'Quick Install Guide',
      dl_steps_sub: 'Installs cleanly alongside the original app (separate package com.agy.mod). Takes under 1 minute.',
      s1_title: 'Download & Install APK',
      s1_desc: 'Tap Download APK above to grab the latest signed ARM64 build directly from GitHub Releases.',
      s2_title: 'Sign In & Accept Terms',
      s2_desc: 'Sign in with your Google account, accept the Legal & Security notice, then open Settings → System → Mod app.',
      s3_title: 'In-App OTA Updates',
      s3_desc: 'Whenever a new release drops, open Settings → GitHub Update (OTA) inside the app to upgrade directly.',
      sec_title: 'Security, License & Legal Disclaimer',
      sec_desc: 'Transparent open-source distribution under Apache License 2.0 — local-first privacy with clear legal protection for both users and the Mod Author.',
      sec_badge_1: 'Security',
      sec_c1_title: 'Security & Privacy',
      sec_l1: '100% local execution with zero telemetry — your code, prompts, and secrets are never sent to any Mod Author server.',
      sec_l2: 'Official APKs are built automatically on GitHub Actions, signed with a permanent Release Keystore, and include SHA256SUMS.txt.',
      sec_l3: '.env Vault and GitHub Tokens are stored privately (chmod 600), with optional Biometric/PIN App Lock and redacted diagnostic logs.',
      sec_l4: 'Report vulnerabilities privately via GitHub Security Advisories or the in-app Mod Author feedback form.',
      sec_btn_policy: 'Security Policy (SECURITY.md)',
      sec_badge_2: 'Legal',
      sec_c2_title: 'License & Limitation of Liability',
      sec_r1: 'Licensed under Apache License 2.0 (original upstream port by werdio325-png; mod maintained by NgocNam2006).',
      sec_r2: 'Independent community project — not affiliated with, sponsored by, or endorsed by Google LLC.',
      sec_r3: 'Provided strictly "AS IS" for educational and personal development purposes without warranties of any kind.',
      sec_r4: 'Users assume full responsibility for local shell and Shizuku/ADB commands; Mod Author disclaims all liability under Apache-2.0 Sections 7 & 8.',
      sec_btn_license: 'Apache-2.0 License',
      sec_btn_notice: 'Legal Notice (NOTICE)',
      footer_credits: '<strong>Copyright &copy; 2027 NgocNam2006 (Antigravity Mod)</strong><br />Open source under <a href="https://github.com/NgocNam2006/agy_mod/blob/main/LICENSE" target="_blank" rel="noopener">Apache License 2.0</a>. Based on <a href="https://github.com/werdio325-png/antigravity-android" target="_blank" rel="noopener">werdio325-png/antigravity-android</a>.'
    }
  };

  let currentLang = localStorage.getItem('agy_lang') || 'vi';
  let currentTheme = localStorage.getItem('agy_theme') || 'dark';
  let currentShot = 'hero';

  const htmlEl = document.documentElement;
  const langToggle = document.getElementById('langToggle');
  const themeToggle = document.getElementById('themeToggle');
  const stageImage = document.getElementById('stageImage');
  const tabs = document.querySelectorAll('.stage-tab');

  function updateThemeBtnLabel() {
    if (!themeToggle) return;
    if (currentLang === 'vi') {
      themeToggle.textContent = currentTheme === 'dark' ? 'Giao diện: Tối' : 'Giao diện: Sáng';
    } else {
      themeToggle.textContent = currentTheme === 'dark' ? 'Theme: Dark' : 'Theme: Light';
    }
  }

  function applyTheme(theme) {
    currentTheme = theme === 'light' ? 'light' : 'dark';
    htmlEl.setAttribute('data-theme', currentTheme);
    localStorage.setItem('agy_theme', currentTheme);
    updateThemeBtnLabel();
    updateStageImage();
  }

  function applyLang(lang) {
    currentLang = lang === 'en' ? 'en' : 'vi';
    htmlEl.setAttribute('lang', currentLang);
    if (langToggle) langToggle.textContent = currentLang === 'vi' ? 'EN' : 'VI';
    localStorage.setItem('agy_lang', currentLang);
    updateThemeBtnLabel();

    const dict = I18N[currentLang];
    document.querySelectorAll('[data-i18n]').forEach(function (el) {
      const key = el.getAttribute('data-i18n');
      if (dict[key] !== undefined) {
        if (key === 'hero_title') el.innerHTML = dict[key];
        else el.textContent = dict[key];
      }
    });
    document.querySelectorAll('[data-i18n-html]').forEach(function (el) {
      const key = el.getAttribute('data-i18n-html');
      if (dict[key] !== undefined) el.innerHTML = dict[key];
    });
  }

  function updateStageImage() {
    if (!stageImage) return;
    const entry = SHOTS[currentShot] || SHOTS.hero;
    stageImage.src = currentTheme === 'light' ? entry.light : entry.dark;
  }

  tabs.forEach(function (tab) {
    tab.addEventListener('click', function () {
      tabs.forEach(function (t) {
        t.classList.remove('is-active');
        t.setAttribute('aria-selected', 'false');
      });
      tab.classList.add('is-active');
      tab.setAttribute('aria-selected', 'true');
      currentShot = tab.getAttribute('data-shot') || 'hero';
      updateStageImage();
    });
  });

  if (themeToggle) {
    themeToggle.addEventListener('click', function () {
      applyTheme(currentTheme === 'dark' ? 'light' : 'dark');
    });
  }

  if (langToggle) {
    langToggle.addEventListener('click', function () {
      applyLang(currentLang === 'vi' ? 'en' : 'vi');
      if (window.__agyLatestList) renderReleaseList(window.__agyLatestList);
    });
  }

  function esc(s) {
    return String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
  }

  function inlineMd(s) {
    let out = esc(s);
    out = out.replace(/`([^`]+)`/g, '<code>$1</code>');
    out = out.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>');
    out = out.replace(/\[([^\]]+)\]\((https?:\/\/[^)]+)\)/g, '<a href="$2" target="_blank" rel="noopener">$1</a>');
    out = out.replace(/(^|[\s(])(https?:\/\/[^\s<)]+)/g, '$1<a href="$2" target="_blank" rel="noopener">$2</a>');
    return out;
  }

  function renderMarkdown(md) {
    if (!md || !md.trim()) {
      return currentLang === 'vi' ? '<p>Không có ghi chú phát hành kèm theo.</p>' : '<p>No release notes provided.</p>';
    }
    const lines = md.replace(/\r/g, '').split('\n');
    let html = '';
    let inUl = false;
    for (const raw of lines) {
      const line = raw.trim();
      if (!line) {
        if (inUl) { html += '</ul>'; inUl = false; }
        continue;
      }
      if (line.startsWith('### ')) {
        if (inUl) { html += '</ul>'; inUl = false; }
        html += '<h3>' + inlineMd(line.slice(4)) + '</h3>';
      } else if (line.startsWith('## ')) {
        if (inUl) { html += '</ul>'; inUl = false; }
        html += '<h2>' + inlineMd(line.slice(3)) + '</h2>';
      } else if (line.startsWith('# ')) {
        if (inUl) { html += '</ul>'; inUl = false; }
        html += '<h1>' + inlineMd(line.slice(2)) + '</h1>';
      } else if (/^[-*]\s+/.test(line) || /^\d+\.\s+/.test(line)) {
        if (!inUl) { html += '<ul>'; inUl = true; }
        html += '<li>' + inlineMd(line.replace(/^([-*]|\d+\.)\s+/, '')) + '</li>';
      } else {
        if (inUl) { html += '</ul>'; inUl = false; }
        html += '<p>' + inlineMd(line) + '</p>';
      }
    }
    if (inUl) html += '</ul>';
    return html;
  }

  function formatSize(bytes) {
    if (!bytes) return '';
    return (bytes / (1024 * 1024)).toFixed(2) + ' MB';
  }

  function formatDate(iso) {
    if (!iso) return '';
    try {
      return new Date(iso).toLocaleDateString(currentLang === 'vi' ? 'vi-VN' : 'en-US', {
        year: 'numeric', month: '2-digit', day: '2-digit'
      });
    } catch (_) { return iso.slice(0, 10); }
  }

  function renderReleaseList(list) {
    if (!Array.isArray(list) || list.length === 0) return;
    window.__agyLatestList = list;
    const latest = list.find(function (r) { return !r.draft && !r.prerelease; }) || list.find(function (r) { return !r.draft; }) || list[0];
    if (!latest) return;

    const assets = Array.isArray(latest.assets) ? latest.assets : [];
    const apk = assets.find(function (a) { return /\.apk$/i.test(a.name); });
    const sha = assets.find(function (a) { return /sha256/i.test(a.name); });
    const tag = latest.tag_name || 'Latest';

    const heroVersion = document.getElementById('heroVersion');
    const relName = document.getElementById('relName');
    const relStatus = document.getElementById('relStatus');
    const relMeta = document.getElementById('relMeta');
    const heroBtn = document.getElementById('heroDownloadBtn');
    const apkBtn = document.getElementById('apkDownloadBtn');
    const shaBtn = document.getElementById('shaBtn');
    const relPageBtn = document.getElementById('relPageBtn');
    const relNotes = document.getElementById('relNotes');
    const historyWrap = document.getElementById('historyWrap');
    const historyItems = document.getElementById('historyItems');

    if (heroVersion) {
      heroVersion.textContent = currentLang === 'vi'
        ? ('Phiên bản ' + tag + (latest.prerelease ? ' (Thử nghiệm)' : ' (Chính thức)'))
        : ('Release ' + tag + (latest.prerelease ? ' (Pre-release)' : ' (Official)'));
    }
    if (relName) relName.textContent = latest.name || ('Antigravity Mod ' + tag);
    if (relStatus) {
      relStatus.textContent = currentLang === 'vi'
        ? (latest.prerelease ? 'Bản thử nghiệm' : 'Phát hành chính thức')
        : (latest.prerelease ? 'Pre-release' : 'Official Release');
    }

    const parts = [(currentLang === 'vi' ? 'Phiên bản: ' : 'Version: ') + tag];
    if (latest.published_at) parts.push((currentLang === 'vi' ? 'Ngày: ' : 'Date: ') + formatDate(latest.published_at));
    if (apk && apk.size) parts.push((currentLang === 'vi' ? 'Dung lượng: ' : 'Size: ') + formatSize(apk.size));
    if (apk && typeof apk.download_count === 'number') {
      parts.push((currentLang === 'vi' ? 'Lượt tải: ' : 'Downloads: ') + apk.download_count.toLocaleString(currentLang === 'vi' ? 'vi-VN' : 'en-US'));
    }
    if (relMeta) relMeta.textContent = parts.join(' · ');

    if (apk && apk.browser_download_url) {
      if (heroBtn) {
        heroBtn.href = apk.browser_download_url;
        heroBtn.textContent = (currentLang === 'vi' ? 'Tải ' : 'Download ') + tag + ' APK (' + formatSize(apk.size) + ')';
      }
      if (apkBtn) {
        apkBtn.href = apk.browser_download_url;
        apkBtn.textContent = (currentLang === 'vi' ? 'Tải xuống ' : 'Download ') + apk.name;
      }
    }
    if (sha && sha.browser_download_url && shaBtn) {
      shaBtn.href = sha.browser_download_url;
      shaBtn.style.display = 'inline-flex';
    }
    if (latest.html_url && relPageBtn) {
      relPageBtn.href = latest.html_url;
    }
    if (relNotes) {
      relNotes.innerHTML = renderMarkdown(latest.body || '');
    }

    if (historyWrap && historyItems) {
      const valid = list.filter(function (r) { return !r.draft; });
      if (valid.length > 1) {
        historyWrap.style.display = 'block';
        historyItems.innerHTML = valid.map(function (r) {
          return '<a class="hist-pill" href="' + esc(r.html_url) + '" target="_blank" rel="noopener">'
            + esc(r.tag_name) + ' · ' + esc(formatDate(r.published_at)) + '</a>';
        }).join('');
      }
    }
  }

  function loadReleases() {
    const cacheKey = 'agy_releases_list_v4';
    try {
      const cached = localStorage.getItem(cacheKey);
      if (cached) {
        const parsed = JSON.parse(cached);
        if (Array.isArray(parsed) && parsed.length > 0) renderReleaseList(parsed);
      }
    } catch (_) {}

    fetch('https://api.github.com/repos/' + REPO + '/releases?per_page=6', {
      cache: 'no-store',
      headers: { Accept: 'application/vnd.github+json' }
    })
      .then(function (r) { return r.ok ? r.json() : null; })
      .then(function (list) {
        if (!Array.isArray(list) || list.length === 0) return;
        try { localStorage.setItem(cacheKey, JSON.stringify(list)); } catch (_) {}
        renderReleaseList(list);
      })
      .catch(function () {});
  }

  applyTheme(currentTheme);
  applyLang(currentLang);
  loadReleases();
})();
