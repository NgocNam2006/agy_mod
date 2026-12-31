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
      nav_features: 'Tính năng',
      nav_showcase: 'Giao diện',
      nav_arch: 'Kiến trúc',
      nav_download: 'Tải về',
      nav_security: 'Bảo mật & Pháp lý',
      pill_loading: 'Đang kiểm tra bản mới nhất • Android ARM64',
      hero_title: 'Lập trình AI tự trị<br />ngay trên Android.',
      hero_sub: 'Bản nâng cấp toàn diện cho Android ARM64 — chạy native không cần PRoot, trọn bộ công cụ Vibe Coding, UI Studio và cập nhật OTA ngay trong ứng dụng.',
      cta_download: 'Tải APK mới nhất',
      cta_github: 'Xem mã nguồn GitHub',
      tab_hero: 'Giao diện chính',
      tab_workspace: 'Không gian dự án',
      tab_desktop: 'Chế độ Desktop',
      tab_exec: 'Thực thi cục bộ',
      tab_bench: 'Hiệu năng Native',
      feat_title: 'Thiết kế cho Vibe Coding & Người mới bắt đầu',
      feat_desc: 'Mọi công cụ mạnh mẽ nhất đều được đóng gói trong giao diện HyperOS Bottom Sheet gọn gàng, dễ tìm và dùng ngay chỉ với 1 chạm.',
      f1_badge: 'Người mới',
      f1_title: 'Thân thiện cho Người mới',
      f1_desc: 'Tích hợp Hướng dẫn nhanh 4 bước kiểm tra trạng thái máy, từ điển giải thích dễ hiểu, ô tìm kiếm nhanh và Chế độ Cơ bản ↔ Đầy đủ (Pro) tránh rối mắt.',
      f2_title: 'Xem trước Web & Bắt lỗi JS',
      f2_desc: 'Mở trực tiếp localhost (:3000, :5173, :8000, :8080) ngay trong ứng dụng, tự động bắt lỗi Console và bấm 1 chạm gửi thẳng cho AI sửa.',
      f3_title: 'Git Checkpoint & Rollback 1 chạm',
      f3_desc: 'Xem status/diff, lưu mốc an toàn trước khi nhờ AI chỉnh sửa lớn. Nếu có lỗi ngoài ý muốn, bấm Rollback 1 chạm để quay lại tức thì.',
      f4_title: 'Project Scaffolder & Kho .env Vault',
      f4_desc: 'Khởi tạo dự án HTML/Tailwind, React+Vite, Express, FastAPI kèm git init trong 1 chạm. Lưu khóa API bảo mật (chmod 600) và bơm vào .env tự động.',
      f5_title: 'Tùy biến giao diện toàn diện',
      f5_desc: 'Chuyển đổi Mobile / Desktop Mod / Desktop Classic, chọn gói giao diện có sẵn, ảnh nền từ Thư viện, nhập theme .zip, chỉnh kính mờ và cỡ chữ.',
      f6_title: 'API Tester, pkg Store & Quick Skills',
      f6_desc: 'Gửi thử GET/POST/PUT/DELETE, cài 1 chạm Node/Python/Git/Go/Rust qua pkg Store, cài kỹ năng AI, Port Radar LAN, Clipboard History và bắt Logcat qua Shizuku.',
      arch_title: '100% Bare-Metal Native trên Android ARM64',
      arch_desc: 'Không chạy PRoot, chroot hay máy ảo nặng nề. Lõi Antigravity 2.43.1 chạy trực tiếp trên nhân Linux của điện thoại với hiệu năng tối đa.',
      arch_local_title: 'Chạy cục bộ trên máy',
      arch_l1: 'Lõi language_server ARM64 + glibc loader và vá tương thích ARMv8.0-A+',
      arch_l2: 'Giao diện WebView cục bộ trên cổng 45167 với độ trễ bằng 0',
      arch_l3: 'Terminal thực (bash, git, python, node, pkg), agy-daemon & Shizuku (rish)',
      arch_l4: 'Sao lưu & khôi phục .tar.gz, tự động sao lưu trước khi cập nhật OTA',
      arch_spec_title: 'Thông số kỹ thuật',
      spec_core: 'Phiên bản lõi (Core)',
      spec_os: 'Yêu cầu hệ điều hành',
      spec_port: 'Cổng cục bộ',
      spec_sign: 'Chữ ký & Cập nhật',
      spec_sign_val: 'Release Keystore cố định + OTA trong app',
      dl_title: 'Cài đặt & Bắt đầu trong 3 bước',
      dl_desc: 'Có thể cài song song với bản gốc (khác package name). Các bản cập nhật sau này chỉ cần tải trực tiếp trong app qua OTA.',
      s1_title: 'Tải và cài đặt APK',
      s1_desc: 'Tải bản phát hành mới nhất bên dưới, cấp quyền cài đặt nguồn ngoài và mở ứng dụng Antigravity Mod.',
      s2_title: 'Đăng nhập & Mở Hướng dẫn 4 bước',
      s2_desc: 'Đăng nhập tài khoản Google của bạn, sau đó vào Cài đặt → Hệ thống → Mod app để chạy Hướng dẫn 4 bước cho người mới.',
      s3_title: 'Bắt đầu Vibe Coding',
      s3_desc: 'Tạo dự án bằng Scaffolder, xem thử trực tiếp bằng Live Web Preview và lưu mốc an toàn với Git Checkpoint.',
      dl_meta_fallback: 'Tự động đồng bộ từ GitHub Releases • Ký Release Keystore cố định • Kèm SHA256SUMS.txt',
      dl_apk_btn: 'Tải xuống APK',
      dl_all_btn: 'Tất cả phiên bản',
      dl_changelog_title: 'Điểm mới trong phiên bản này',
      sec_title: 'Bảo mật, Bản quyền & Miễn trừ Pháp lý',
      sec_desc: 'Minh bạch mã nguồn mở theo giấy phép Apache License 2.0 — ưu tiên quyền riêng tư cục bộ và bảo vệ rõ ràng trách nhiệm pháp lý cho người dùng lẫn tác giả bản Mod.',
      sec_badge_1: 'Bảo mật',
      sec_c1_title: 'Bảo mật & Quyền riêng tư',
      sec_l1: 'Chạy cục bộ 100%, không thu thập hay gửi mã nguồn, prompt hoặc khóa bí mật về máy chủ của Mod Author.',
      sec_l2: 'APK chính thức build tự động bằng GitHub Actions, ký Release Keystore cố định và kèm mã kiểm chứng SHA256SUMS.txt.',
      sec_l3: 'Kho .env Vault & GitHub Token lưu quyền riêng tư (chmod 600), hỗ trợ khóa app Vân tay/PIN và tự ẩn token khi xuất log.',
      sec_l4: 'Báo cáo lỗ hổng bảo mật riêng tư qua GitHub Security Advisories hoặc form phản hồi trong ứng dụng.',
      sec_btn_policy: 'Xem Chính sách Bảo mật (SECURITY.md)',
      sec_badge_2: 'Pháp lý',
      sec_c2_title: 'Bản quyền & Miễn trừ Trách nhiệm',
      sec_r1: 'Phát hành theo Apache License 2.0 (tác giả gốc werdio325-png, tác giả bản Mod NgocNam2006).',
      sec_r2: 'Dự án cộng đồng độc lập, không liên kết, không được tài trợ hay xác nhận bởi Google LLC.',
      sec_r3: 'Phần mềm cung cấp nguyên trạng ("AS IS") cho mục đích học tập và phát triển cá nhân, không kèm bảo hành.',
      sec_r4: 'Người dùng tự chịu trách nhiệm khi chạy lệnh Terminal / Shizuku ADB; Mod Author miễn trừ mọi trách nhiệm pháp lý theo Điều 7 & 8 Apache-2.0.',
      sec_btn_license: 'Giấy phép (LICENSE)',
      sec_btn_notice: 'Thông báo Pháp lý (NOTICE)',
      footer_credits: 'Phát triển dựa trên dự án mã nguồn mở <a href="https://github.com/werdio325-png/antigravity-android" target="_blank" rel="noopener">werdio325-png/antigravity-android</a> (Apache-2.0) • Duy trì &amp; nâng cấp bởi <a href="https://github.com/NgocNam2006/agy_mod" target="_blank" rel="noopener">NgocNam2006</a>.'
    },
    en: {
      nav_features: 'Features',
      nav_showcase: 'Preview',
      nav_arch: 'Architecture',
      nav_download: 'Download',
      nav_security: 'Security & Legal',
      pill_loading: 'Checking latest release • Android ARM64',
      hero_title: 'Autonomous AI coding<br />natively on Android.',
      hero_sub: 'Upgraded ARM64 build — bare-metal runtime with zero PRoot overhead, full Vibe Coding suite, UI Studio, and in-app OTA updates.',
      cta_download: 'Download Latest APK',
      cta_github: 'View on GitHub',
      tab_hero: 'Main Interface',
      tab_workspace: 'Workspace',
      tab_desktop: 'Desktop Mode',
      tab_exec: 'Local Execution',
      tab_bench: 'Native Speed',
      feat_title: 'Built for Vibe Coding & Beginners Alike',
      feat_desc: 'Every modded tool lives inside clean HyperOS Bottom Sheets with instant search and 1-tap workflows.',
      f1_badge: 'Beginner',
      f1_title: 'Beginner-Friendly Redesign',
      f1_desc: 'Includes a live 4-step Quick-Start Guide, plain-language glossary, instant search bar, and Simple ↔ Full (Pro) mode toggle.',
      f2_title: 'Live Web Preview & Console Catcher',
      f2_desc: 'Preview localhost (:3000, :5173, :8000, :8080) right inside the app, capture JS console errors automatically, and send them to AI in 1 tap.',
      f3_title: 'Git Checkpoint & 1-Tap Rollback',
      f3_desc: 'Inspect status and diff, save checkpoints before major AI edits, and roll back cleanly in 1 tap whenever something breaks.',
      f4_title: 'Project Scaffolder & .env Vault',
      f4_desc: 'Scaffold HTML/Tailwind, React+Vite, Express, or FastAPI projects with git init in 1 tap. Store API keys privately (chmod 600) and inject into .env.',
      f5_title: 'UI Studio Customization',
      f5_desc: 'Switch Mobile / Desktop Mod / Desktop Classic, apply 1-tap presets, pick Gallery wallpapers, import .zip themes, and tune blur & font scale.',
      f6_title: 'API Tester, pkg Store & Quick Skills',
      f6_desc: 'Send GET/POST/PUT/DELETE requests, 1-tap install Node/Python/Git/Go/Rust via pkg Store, manage AI Skills, LAN Port Radar, Clipboard History & Shizuku Logcat.',
      arch_title: '100% Bare-Metal Native on Android ARM64',
      arch_desc: 'No PRoot, chroot, or VM overhead. Antigravity Core 2.43.1 runs directly on your device Linux kernel at full native speed.',
      arch_local_title: 'Runs locally on device',
      arch_l1: 'ARM64 language_server + glibc loader with ARMv8.0-A+ compatibility patch',
      arch_l2: 'Local WebView UI served on port 45167 with zero network latency',
      arch_l3: 'Real shell toolchain (bash, git, python, node, pkg), agy-daemon & Shizuku (rish)',
      arch_l4: 'Compressed .tar.gz Backup/Restore with automatic pre-OTA backup',
      arch_spec_title: 'Technical Specifications',
      spec_core: 'Core Version',
      spec_os: 'Operating System',
      spec_port: 'Local Port',
      spec_sign: 'Signing & Updates',
      spec_sign_val: 'Permanent Release Keystore + In-App OTA',
      dl_title: 'Install & Start Coding in 3 Steps',
      dl_desc: 'Installs cleanly alongside the original app (separate package ID). Future updates download and install directly in-app via OTA.',
      s1_title: 'Download & Install APK',
      s1_desc: 'Grab the latest ARM64 APK below, allow installation, and launch Antigravity Mod.',
      s2_title: 'Sign In & Run 4-Step Guide',
      s2_desc: 'Sign in with your Google account, then open Settings → System → Mod app to run the Beginner Quick-Start Guide.',
      s3_title: 'Start Vibe Coding',
      s3_desc: 'Scaffold a starter app, inspect it live in Web Preview, and protect every milestone with Git Checkpoints.',
      dl_meta_fallback: 'Auto-synced from GitHub Releases • Permanent Release Keystore • SHA256SUMS.txt included',
      dl_apk_btn: 'Download APK',
      dl_all_btn: 'All Releases',
      dl_changelog_title: "What's new in this release",
      sec_title: 'Security, License & Legal Disclaimer',
      sec_desc: 'Transparent open-source distribution under Apache License 2.0 — local-first privacy with clear legal protection for both users and the Mod Author.',
      sec_badge_1: 'Security',
      sec_c1_title: 'Security & Privacy',
      sec_l1: '100% local execution with zero telemetry — your code, prompts, and secrets are never sent to any Mod Author server.',
      sec_l2: 'Official APKs are built automatically on GitHub Actions, signed with a permanent Release Keystore, and include SHA256SUMS.txt.',
      sec_l3: '.env Vault and GitHub Tokens are stored privately (chmod 600), with optional Biometric/PIN App Lock and redacted diagnostic logs.',
      sec_l4: 'Report vulnerabilities privately via GitHub Security Advisories or the in-app Mod Author feedback form.',
      sec_btn_policy: 'Read Security Policy (SECURITY.md)',
      sec_badge_2: 'Legal',
      sec_c2_title: 'License & Limitation of Liability',
      sec_r1: 'Licensed under Apache License 2.0 (original upstream port by werdio325-png; mod maintained by NgocNam2006).',
      sec_r2: 'Independent community project — not affiliated with, sponsored by, or endorsed by Google LLC.',
      sec_r3: 'Provided strictly "AS IS" for educational and personal development purposes without warranties of any kind.',
      sec_r4: 'Users assume full responsibility for local shell and Shizuku/ADB commands; Mod Author disclaims all liability under Apache-2.0 Sections 7 & 8.',
      sec_btn_license: 'Apache-2.0 License',
      sec_btn_notice: 'Legal Notice (NOTICE)',
      footer_credits: 'Built on the open-source <a href="https://github.com/werdio325-png/antigravity-android" target="_blank" rel="noopener">werdio325-png/antigravity-android</a> (Apache-2.0) • Maintained &amp; upgraded by <a href="https://github.com/NgocNam2006/agy_mod" target="_blank" rel="noopener">NgocNam2006</a>.'
    }
  };

  let currentShot = 'hero';
  let currentLang = localStorage.getItem('agy_site_lang') || 'vi';
  let currentTheme = localStorage.getItem('agy_site_theme') || 'dark';
  let latestReleaseData = null;

  const htmlEl = document.documentElement;
  const headerEl = document.getElementById('siteHeader');
  const stageImg = document.getElementById('stageImage');
  const langBtn = document.getElementById('langToggle');
  const themeBtn = document.getElementById('themeToggle');

  function updateStageImage() {
    const pair = SHOTS[currentShot] || SHOTS.hero;
    stageImg.style.opacity = '0.45';
    stageImg.src = currentTheme === 'light' ? pair.light : pair.dark;
    stageImg.onload = function () {
      stageImg.style.opacity = '1';
    };
  }

  function applyTheme(theme) {
    currentTheme = theme === 'light' ? 'light' : 'dark';
    htmlEl.setAttribute('data-theme', currentTheme);
    themeBtn.textContent = currentTheme === 'dark' ? '☀' : '☾';
    localStorage.setItem('agy_site_theme', currentTheme);
    updateStageImage();
  }

  function applyLang(lang) {
    currentLang = lang === 'en' ? 'en' : 'vi';
    htmlEl.lang = currentLang;
    langBtn.textContent = currentLang === 'vi' ? 'EN' : 'VI';
    localStorage.setItem('agy_site_lang', currentLang);
    const dict = I18N[currentLang];
    document.querySelectorAll('[data-i18n]').forEach(function (el) {
      const key = el.getAttribute('data-i18n');
      if (!dict[key]) return;
      if (key === 'hero_title' || key === 'footer_credits') {
        el.innerHTML = dict[key];
      } else {
        el.textContent = dict[key];
      }
    });
    if (latestReleaseData) renderRelease(latestReleaseData);
  }

  document.querySelectorAll('.stage-tab').forEach(function (btn) {
    btn.addEventListener('click', function () {
      currentShot = btn.getAttribute('data-shot') || 'hero';
      document.querySelectorAll('.stage-tab').forEach(function (b) {
        const active = b === btn;
        b.classList.toggle('is-active', active);
        b.setAttribute('aria-selected', active ? 'true' : 'false');
      });
      updateStageImage();
    });
  });

  themeBtn.addEventListener('click', function () {
    applyTheme(currentTheme === 'dark' ? 'light' : 'dark');
  });

  langBtn.addEventListener('click', function () {
    applyLang(currentLang === 'vi' ? 'en' : 'vi');
  });

  window.addEventListener('scroll', function () {
    headerEl.classList.toggle('is-scrolled', window.scrollY > 12);
  }, { passive: true });

  applyTheme(currentTheme);
  applyLang(currentLang);

  // Stale-while-revalidate: paint cached release instantly, then ALWAYS check GitHub for latest
  const CACHE_KEY = 'agy_latest_release_v2';

  function escapeHtml(str) {
    return str.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
  }

  function formatInlineMd(line) {
    return escapeHtml(line)
      .replace(/`([^`]+)`/g, '<code>$1</code>')
      .replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>');
  }

  function renderRelease(rel) {
    if (!rel || !rel.tag_name) return;
    latestReleaseData = rel;
    const tag = rel.tag_name;
    const verMatch = tag.match(/v([0-9.]+)/);
    const coreMatch = tag.match(/core-([0-9.]+)/);
    const ver = verMatch ? 'v' + verMatch[1] : tag;
    const core = coreMatch ? coreMatch[1] : '2.43.1';
    const assets = rel.assets || [];
    const apk = assets.find(function (a) { return a.name && a.name.endsWith('.apk'); });
    const sha = assets.find(function (a) { return a.name && a.name.toUpperCase().indexOf('SHA256') !== -1; });
    const pubDate = rel.published_at ? new Date(rel.published_at).toLocaleDateString(currentLang === 'vi' ? 'vi-VN' : 'en-US') : '';

    const pillText = document.getElementById('pillText');
    const heroMeta = document.getElementById('heroVersionMeta');
    const heroBtn = document.getElementById('heroDownloadBtn');
    const relTag = document.getElementById('releaseTag');
    const relName = document.getElementById('releaseName');
    const relMeta = document.getElementById('releaseMeta');
    const directBtn = document.getElementById('directApkBtn');
    const shaBtn = document.getElementById('shaBtn');
    const specCore = document.getElementById('specCore');
    const notesWrap = document.getElementById('releaseNotes');
    const notesList = document.getElementById('releaseNotesList');

    if (pillText) pillText.textContent = ver + ' • Core ' + core + ' • Android ARM64';
    if (heroMeta) heroMeta.textContent = ver;
    if (specCore) specCore.textContent = core;
    if (relTag) relTag.textContent = tag + (pubDate ? ' • ' + pubDate : '');
    if (relName && rel.name) relName.textContent = rel.name;

    if (apk && apk.browser_download_url) {
      const mb = (apk.size / 1048576).toFixed(1);
      if (heroBtn) heroBtn.href = apk.browser_download_url;
      if (directBtn) directBtn.href = apk.browser_download_url;
      if (relMeta) {
        relMeta.textContent = apk.name + ' (' + mb + ' MB) • Release Keystore • Auto-synced';
      }
    }
    if (sha && sha.browser_download_url && shaBtn) {
      shaBtn.href = sha.browser_download_url;
      shaBtn.style.display = 'inline-flex';
    }

    if (rel.body && notesWrap && notesList) {
      const bullets = rel.body
        .split(/\r?\n/)
        .map(function (l) { return l.trim(); })
        .filter(function (l) { return /^[-*]\s+/.test(l); })
        .map(function (l) { return l.replace(/^[-*]\s+/, ''); })
        .slice(0, 8);
      if (bullets.length > 0) {
        notesList.innerHTML = bullets
          .map(function (b) { return '<li>' + formatInlineMd(b) + '</li>'; })
          .join('');
        notesWrap.style.display = 'block';
      }
    }
  }

  // Render cached release immediately for instant paint, then ALWAYS revalidate in background
  try {
    const cached = JSON.parse(localStorage.getItem(CACHE_KEY) || 'null');
    if (cached && cached.data) {
      renderRelease(cached.data);
    }
  } catch (_) {}

  fetch('https://api.github.com/repos/' + REPO + '/releases/latest', {
    cache: 'no-store',
    headers: { Accept: 'application/vnd.github+json' }
  })
    .then(function (r) {
      if (r.ok) return r.json();
      return fetch('https://api.github.com/repos/' + REPO + '/releases?per_page=1', {
        cache: 'no-store',
        headers: { Accept: 'application/vnd.github+json' }
      }).then(function (r2) { return r2.ok ? r2.json().then(function (arr) { return arr && arr[0]; }) : null; });
    })
    .then(function (rel) {
      if (!rel || !rel.tag_name) return;
      renderRelease(rel);
      try {
        localStorage.setItem(CACHE_KEY, JSON.stringify({ ts: Date.now(), data: rel }));
      } catch (_) {}
    })
    .catch(function () {});
})();
