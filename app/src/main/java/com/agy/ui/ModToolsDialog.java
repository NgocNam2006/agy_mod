package com.agy.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.agy.BuildConfig;
import com.agy.core.CoreRuntimeState;
import com.agy.core.CoreServerService;
import com.agy.ui.webview.DesktopModePrefs;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

/**
 * HyperOS Bottom Sheet dashboard for Antigravity Mod Tools.
 */
public final class ModToolsDialog {

    private static final String TAG = "ModTools";
    private static final String BACKUP_DIR = "/storage/emulated/0/Documents";

    private static final String CAT_BASIC = "basic";
    private static final String CAT_VIBE = "vibe";
    private static final String CAT_UI = "ui";
    private static final String CAT_SYS = "sys";
    private static final String CAT_ALL = "all";

    private static final class ToolEntry {
        final String icon, color, title, desc, badge, cat, keywords;
        final boolean basic;
        final Runnable action;

        ToolEntry(String icon, String color, String title, String desc, String badge,
                  String cat, boolean basic, String keywords, Runnable action) {
            this.icon = icon;
            this.color = color;
            this.title = title;
            this.desc = desc;
            this.badge = badge;
            this.cat = cat;
            this.basic = basic;
            this.keywords = keywords.toLowerCase();
            this.action = action;
        }
    }

    private ModToolsDialog() {
    }

    public static void show(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;

        boolean keepOn = DesktopModePrefs.isKeepScreenOn(activity);
        int uiScale = DesktopModePrefs.getUiScale(activity);
        boolean desktopModded = DesktopModePrefs.isDesktopLayoutModded(activity);
        boolean hasGitHubSkill = DeviceInfoDialog.isGitHubSkillInstalled(activity);
        boolean appLock = DesktopModePrefs.isAppLockEnabled(activity);

        final AgySheet sheet = AgySheet.create(
                activity,
                ModLang.t(activity, "Bảng Công cụ Mod", "Antigravity Mod Tools"),
                "v" + BuildConfig.APP_VERSION_NAME + "  •  Core " + BuildConfig.CORE_VERSION + "  •  " + BuildConfig.APPLICATION_ID);
        final int dp = sheet.dp(1);
        LinearLayout root = sheet.body();

        // 1. Featured Beginner Quick-Start banner
        LinearLayout guideCard = new LinearLayout(activity);
        guideCard.setOrientation(LinearLayout.HORIZONTAL);
        guideCard.setGravity(Gravity.CENTER_VERTICAL);
        guideCard.setPadding(12 * dp, 11 * dp, 12 * dp, 11 * dp);
        guideCard.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD_ACTIVE, AgySheet.COLOR_ACCENT));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        glp.bottomMargin = 9 * dp;
        guideCard.setLayoutParams(glp);

        TextView gIcon = new TextView(activity);
        gIcon.setText("✨");
        gIcon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        gIcon.setPadding(0, 0, 10 * dp, 0);
        guideCard.addView(gIcon);

        LinearLayout gCol = new LinearLayout(activity);
        gCol.setOrientation(LinearLayout.VERTICAL);
        gCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView gTitle = new TextView(activity);
        gTitle.setText(ModLang.t(activity, "Mới dùng? Bấm vào đây để bắt đầu (4 bước)", "New here? Start with 4-Step Guide"));
        gTitle.setTextColor(Color.WHITE);
        gTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        gTitle.setTypeface(null, Typeface.BOLD);
        gCol.addView(gTitle);
        TextView gSub = new TextView(activity);
        gSub.setText(ModLang.t(activity, "Kiểm tra máy, chọn việc muốn làm & giải thích dễ hiểu từng nút", "Live setup check, 1-tap starter workflows & plain-language glossary"));
        gSub.setTextColor(Color.parseColor("#CBD5E1"));
        gSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        gCol.addView(gSub);
        guideCard.addView(gCol);

        guideCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sheet.dismiss();
                BeginnerGuideDialog.show(activity);
            }
        });
        root.addView(guideCard);

        // 2. Live Search bar
        final EditText searchInput = new EditText(activity);
        searchInput.setHint(ModLang.t(activity, "🔍 Tìm nhanh: web, git, sao lưu, giao diện, skill...", "🔍 Search tools: web, git, backup, theme, skill..."));
        searchInput.setSingleLine(true);
        searchInput.setTextColor(AgySheet.COLOR_TEXT);
        searchInput.setHintTextColor(AgySheet.COLOR_MUTED);
        searchInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        searchInput.setPadding(12 * dp, 9 * dp, 12 * dp, 9 * dp);
        searchInput.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.bottomMargin = 8 * dp;
        searchInput.setLayoutParams(slp);
        root.addView(searchInput);

        // 3. Category filter chips
        final String[] catKeys = new String[]{CAT_BASIC, CAT_VIBE, CAT_UI, CAT_SYS, CAT_ALL};
        final String[] catLabels = new String[]{
                ModLang.t(activity, "Cơ bản", "Basic"),
                "Vibe Code",
                ModLang.t(activity, "Giao diện", "UI"),
                ModLang.t(activity, "Hệ thống", "System"),
                ModLang.t(activity, "Tất cả", "All")
        };
        final String[] activeCat = new String[]{
                DesktopModePrefs.isModBeginnerMode(activity) ? CAT_BASIC : CAT_ALL
        };

        LinearLayout chipRow = new LinearLayout(activity);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams crlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        crlp.bottomMargin = 9 * dp;
        chipRow.setLayoutParams(crlp);

        final TextView[] chipViews = new TextView[catKeys.length];
        for (int i = 0; i < catKeys.length; i++) {
            TextView tv = new TextView(activity);
            tv.setText(catLabels[i]);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            tv.setTypeface(null, Typeface.BOLD);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(6 * dp, 7 * dp, 6 * dp, 7 * dp);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i < catKeys.length - 1) clp.rightMargin = 4 * dp;
            tv.setLayoutParams(clp);
            chipViews[i] = tv;
            chipRow.addView(tv);
        }
        root.addView(chipRow);

        // Build full tool catalog with plain-language descriptions
        final List<ToolEntry> catalog = new ArrayList<>();
        catalog.add(new ToolEntry("📥", "#0EA5E9",
                ModLang.t(activity, "Clone Repo từ GitHub (1 chạm)", "GitHub Repo Cloner (1-Tap)"),
                ModLang.t(activity, "Clone repo công khai hoặc Private của bạn thẳng vào Documents/", "Clone public or private GitHub repos straight into Documents/"),
                "Clone", CAT_VIBE, true, "clone repo github git tai ve private",
                new Runnable() { public void run() { RepoClonerDialog.showRepoCloner(activity); } }));
        catalog.add(new ToolEntry("📁", "#38BDF8",
                ModLang.t(activity, "Quản lý File & Sửa Code nhanh", "Mini File Explorer & Editor"),
                ModLang.t(activity, "Duyệt thư mục dự án, sửa nhanh file code & bấm 1 chạm hỏi AI", "Browse project files, quick edit & 1-tap Ask AI"),
                "Files", CAT_VIBE, true, "file explorer editor code sua file thu muc",
                new Runnable() { public void run() { FileExplorerDialog.showFileExplorer(activity); } }));
        catalog.add(new ToolEntry("▶", "#10B981",
                ModLang.t(activity, "Chạy Web Server 1 chạm (Dev Hub)", "Dev Server Hub (1-Tap Runner)"),
                ModLang.t(activity, "Tự nhận diện HTML/Node/Vite/FastAPI, bật nền & mở Preview ngay", "Auto-detect & start HTML/Node/Vite/FastAPI server + live logs"),
                "Run", CAT_VIBE, true, "dev server hub start stop run web preview",
                new Runnable() { public void run() { DevServerHubDialog.showDevServerHub(activity); } }));
        catalog.add(new ToolEntry("🧠", "#A855F7",
                ModLang.t(activity, "Quét ngữ cảnh dự án (Tiết kiệm Quota)", "Smart Project Context (Quota Saver)"),
                ModLang.t(activity, "Gom cây thư mục & cấu hình thành 1 prompt gọn cho AI hiểu ngay", "Summarize project tree & config into 1 compact prompt"),
                "Quota", CAT_VIBE, true, "context quota tiet kiem tom tat du an tree",
                new Runnable() { public void run() { FileExplorerDialog.showProjectContextGenerator(activity); } }));
        catalog.add(new ToolEntry("📝", "#F59E0B",
                ModLang.t(activity, "Sổ nháp nhanh (Scratchpad)", "Quick Scratchpad"),
                ModLang.t(activity, "Ghi nhanh ý tưởng, lỗi cần sửa & đẩy thẳng vào ô chat", "Jot down ideas/bugs locally & push to chat in 1 tap"),
                "Note", CAT_VIBE, true, "scratchpad note so nhap ghi chu",
                new Runnable() { public void run() { FileExplorerDialog.showScratchpad(activity); } }));
        catalog.add(new ToolEntry("🚀", "#8B5CF6",
                ModLang.t(activity, "Tạo dự án mới 1 chạm (Scaffolder)", "1-Tap Project Scaffolder"),
                ModLang.t(activity, "Tạo sẵn khung Web HTML, React, Express, FastAPI — bấm là code ngay", "Create starter HTML, React, Express, or FastAPI project + git init"),
                "New", CAT_VIBE, true, "new project tao du an scaffolder html react express fastapi",
                new Runnable() { public void run() { VibeToolsDialog.showProjectScaffolder(activity); } }));
        catalog.add(new ToolEntry("🖥", "#0EA5E9",
                ModLang.t(activity, "Xem thử Web & Bắt lỗi Console", "Live Web Preview & Console"),
                ModLang.t(activity, "Mở xem web localhost ngay trong app — có lỗi JS bấm 1 chạm gửi AI sửa", "Preview localhost web apps & 1-tap send JS errors to AI"),
                "Web", CAT_VIBE, true, "web preview localhost xem thu console error js",
                new Runnable() { public void run() { WebPreviewDialog.show(activity); } }));
        catalog.add(new ToolEntry("⏪", "#22C55E",
                ModLang.t(activity, "Lưu mốc & Quay lại (Git Checkpoint)", "Git Checkpoint & Rollback"),
                ModLang.t(activity, "Lưu bản code đang chạy ngon; AI lỡ sửa hỏng chỉ cần bấm Rollback", "Save checkpoint, view diff, 1-tap rollback & push"),
                "Git", CAT_VIBE, true, "git checkpoint rollback undo backup push commit diff",
                new Runnable() { public void run() { VibeToolsDialog.showGitCheckpoint(activity); } }));
        catalog.add(new ToolEntry("⚡", "#0EA5E9",
                ModLang.t(activity, "Cài kỹ năng AI (Quick Skills)", "Quick Skills & Clean Junk"),
                ModLang.t(activity, "Cài thêm kỹ năng Web, Python, Firebase, GitHub giúp AI thông minh hơn", "Install individual/category AI skills or clean unused ones"),
                "17+", CAT_VIBE, true, "skill quick skills cai ky nang don rac junk",
                new Runnable() { public void run() { SkillManagerDialog.show(activity); } }));
        catalog.add(new ToolEntry("📦", "#10B981",
                ModLang.t(activity, "Kho công cụ lập trình (pkg Store)", "Dev Package Store (pkg)"),
                ModLang.t(activity, "Cài 1 chạm Node.js, Python, Git, Go, Rust, PHP không cần gõ lệnh", "1-tap install Node, Python, Git, Go, Rust, PHP, Clang, gh"),
                "pkg", CAT_VIBE, true, "pkg store install node python git go rust php",
                new Runnable() { public void run() { PkgStoreDialog.show(activity); } }));
        catalog.add(new ToolEntry("🎨", "#EC4899",
                ModLang.t(activity, "Tùy biến Giao diện (UI Studio)", "UI Studio (Themes & Layout)"),
                ModLang.t(activity, "Đổi kiểu hiển thị, hình nền, cỡ chữ, kính mờ & nhập theme .zip", "Presets, Desktop width, wallpaper, font size, glass blur & .zip themes"),
                "Studio", CAT_UI, true, "ui studio giao dien theme wallpaper hinh nen font blur",
                new Runnable() { public void run() { UiStudioDialog.show(activity); } }));
        catalog.add(new ToolEntry("📋", "#EC4899",
                ModLang.t(activity, "Lịch sử Clipboard (Dán nhanh)", "Clipboard History (Last 12)"),
                ModLang.t(activity, "Xem lại 12 đoạn chữ/code vừa copy — chạm 1 cái dán thẳng vào chat", "Tap any of your last 12 copies to insert straight into chat"),
                "Clip", CAT_VIBE, true, "clipboard copy paste dan nhanh lich su",
                new Runnable() { public void run() { activity.openClipboardHistory(); } }));
        catalog.add(new ToolEntry("✎", "#F59E0B",
                ModLang.t(activity, "Mẫu lệnh nhanh (Prompt Snippets)", "Prompt Snippets"),
                ModLang.t(activity, "Lưu các câu lệnh bạn hay hỏi AI để chèn nhanh trong 1 chạm", "Save & 1-tap insert your favorite prompts into chat"),
                "Fast", CAT_VIBE, true, "prompt snippets mau lenh nhanh chat",
                new Runnable() { public void run() { PromptSnippetsDialog.show(activity); } }));
        catalog.add(new ToolEntry("⬇", "#10B981",
                ModLang.t(activity, "Sao lưu & Khôi phục dữ liệu", "Backup & Restore (.tar.gz)"),
                ModLang.t(activity, "Tạo bản sao lưu toàn bộ dự án & cài đặt, hoặc khôi phục lại an toàn", "Create or restore compressed .tar.gz snapshots"),
                ".tar.gz", CAT_SYS, true, "backup restore sao luu khoi phuc snapshot",
                new Runnable() {
                    public void run() {
                        AgySheet.showActionList(activity,
                                ModLang.t(activity, "Sao lưu & Khôi phục", "Backup & Restore"), null,
                                new String[]{
                                        ModLang.t(activity, "Tạo bản sao lưu mới (.tar.gz)", "Create Backup (.tar.gz)"),
                                        ModLang.t(activity, "Khôi phục từ file đã lưu", "Restore from Snapshot")
                                }, null,
                                new AgySheet.OnIndexClick() {
                                    public void onClick(int w) {
                                        if (w == 0) showBackupOptions(activity);
                                        else showRestorePicker(activity);
                                    }
                                });
                    }
                }));
        catalog.add(new ToolEntry("★", "#0EA5E9",
                ModLang.t(activity, "Cập nhật ứng dụng (OTA)", "GitHub Update (OTA)"),
                ModLang.t(activity, "Kiểm tra bản Mod mới nhất, đọc thay đổi & tải cài ngay trong app", "Check latest release, view changelog & install in-app"),
                "v" + BuildConfig.APP_VERSION_NAME, CAT_SYS, true, "ota update cap nhat version",
                new Runnable() { public void run() { UpdateChecker.checkNow(activity, true); } }));

        // Pro / Extended tools
        catalog.add(new ToolEntry("🗄", "#6366F1",
                ModLang.t(activity, "Trình xem SQLite (.db / .sqlite)", "Mini SQLite Viewer"),
                ModLang.t(activity, "Xem bảng dữ liệu, chạy SELECT & bấm 1 chạm gửi Schema cho AI", "Browse tables, run SELECT & 1-tap Send Schema to AI"),
                "SQL", CAT_VIBE, false, "sqlite db database sql schema table",
                new Runnable() { public void run() { SqliteAndMonitorDialog.showSqliteViewer(activity); } }));
        catalog.add(new ToolEntry("📤", "#10B981",
                ModLang.t(activity, "Nén & Chia sẻ Dự án (.zip sạch)", "Clean Project .zip & Share"),
                ModLang.t(activity, "Nén dự án (tự bỏ node_modules, .git, .env) & chia sẻ 1 chạm", "Zip project (excluding .git, node_modules, .env) & share"),
                "Share", CAT_VIBE, true, "zip share chia se nen du an export",
                new Runnable() { public void run() { RepoClonerDialog.showProjectZipShare(activity); } }));
        catalog.add(new ToolEntry("🗝", "#F59E0B",
                ModLang.t(activity, "Kho khóa API (.env Vault)", ".env & API Keys Vault"),
                ModLang.t(activity, "Cất giữ các mã API (Gemini, OpenAI...) & bơm 1 chạm vào file .env", "Store API keys privately (chmod 600) & inject into .env"),
                ".env", CAT_VIBE, false, "env vault api key secret gemini openai supabase",
                new Runnable() { public void run() { VibeToolsDialog.showEnvVault(activity); } }));
        catalog.add(new ToolEntry("⚡", "#06B6D4",
                ModLang.t(activity, "Test API nhanh (Postman thu gọn)", "Mini API Tester"),
                ModLang.t(activity, "Gửi thử GET/POST/PUT/DELETE, xem JSON đẹp & gửi AI phân tích lỗi", "Send GET/POST/PUT/DELETE requests & debug JSON with AI"),
                "API", CAT_VIBE, false, "api tester postman get post json http",
                new Runnable() { public void run() { ApiTesterDialog.showApiTester(activity); } }));
        catalog.add(new ToolEntry(">_", "#22C55E",
                ModLang.t(activity, "Cửa sổ lệnh nhanh (Quick Shell)", "Quick Shell (Mini Terminal)"),
                ModLang.t(activity, "Chạy lệnh bash / git / pkg / rish ngay trong app không cần chuyển tab", "Run bash/git/pkg/rish commands directly in-app"),
                "Bash", CAT_VIBE, false, "shell terminal bash lenh cmd",
                new Runnable() { public void run() { QuickShellDialog.show(activity); } }));
        catalog.add(new ToolEntry("📡", "#0EA5E9",
                ModLang.t(activity, "Quét cổng Web (Port Radar & LAN)", "Port Radar & LAN Preview"),
                ModLang.t(activity, "Xem server nào đang chạy, lấy link LAN mở trên PC hoặc tắt cổng kẹt", "Scan active localhost ports, copy LAN URL, or kill stuck port"),
                "Ports", CAT_VIBE, false, "port radar lan localhost kill server",
                new Runnable() { public void run() { PortRadarDialog.show(activity); } }));
        catalog.add(new ToolEntry("🐞", "#EF4444",
                ModLang.t(activity, "Bắt lỗi Crash Android (Logcat)", "Android Crash / Logcat Catcher"),
                ModLang.t(activity, "Lấy báo cáo crash ứng dụng qua Shizuku & gửi thẳng cho AI sửa", "Capture FATAL EXCEPTION via Shizuku & send to AI"),
                "Log", CAT_VIBE, false, "logcat crash android bug shizuku",
                new Runnable() { public void run() { ApiTesterDialog.showLogcatCatcher(activity); } }));
        catalog.add(new ToolEntry("📄", "#38BDF8",
                ModLang.t(activity, "Xuất chat (.md) & Luật AI (AGENTS.md)", "Export Chat & Global Rules"),
                ModLang.t(activity, "Lưu cuộc trò chuyện ra file Markdown hoặc đặt luật chung cho AI", "Export chat to .md or edit global AGENTS.md rules"),
                "Docs", CAT_VIBE, false, "export markdown agents rules luat ai",
                new Runnable() {
                    public void run() {
                        AgySheet.showActionList(activity,
                                ModLang.t(activity, "Hội thoại & Luật AI", "Chat & Global Rules"), null,
                                new String[]{
                                        ModLang.t(activity, "Xuất hội thoại hiện tại ra .md", "Export Current Chat to .md"),
                                        ModLang.t(activity, "Chỉnh sửa Luật Toàn cục (AGENTS.md)", "Edit Global Rules (AGENTS.md)")
                                }, null,
                                new AgySheet.OnIndexClick() {
                                    public void onClick(int w) {
                                        if (w == 0) activity.exportCurrentChatMarkdown();
                                        else DevToolsDialog.showGlobalRulesEditor(activity);
                                    }
                                });
                    }
                }));
        catalog.add(new ToolEntry("±", "#4ADE80",
                ModLang.t(activity, "Bộ đếm Code nổi (+ / -)", "Floating Code Diff Counter (+ / -)"),
                ModLang.t(activity, "Hiện bong bóng kéo thả tổng số dòng code thêm/xóa (+ / -) như Quick Dot", "Draggable floating +added / -removed lines badge like Quick Dot"),
                DesktopModePrefs.isDiffCounterEnabled(activity) ? "ON" : "OFF", CAT_VIBE, true, "diff counter code cong tru bong bong noi",
                new Runnable() {
                    public void run() {
                        boolean next = !DesktopModePrefs.isDiffCounterEnabled(activity);
                        activity.setDiffCounterEnabled(next);
                        Toast.makeText(activity,
                                ModLang.t(activity, "Bộ đếm Code (+ / -): " + (next ? "BẬT" : "TẮT"),
                                        "Diff Counter (+ / -): " + (next ? "ON" : "OFF")),
                                Toast.LENGTH_SHORT).show();
                    }
                }));
        catalog.add(new ToolEntry("⇄", "#38BDF8",
                ModLang.t(activity, "Xem Git Diff & AI Review", "Git Diff & AI Code Review"),
                ModLang.t(activity, "Xem thay đổi code tô màu + / - & nhờ AI Review hoặc viết Commit", "Color-coded git diff viewer with 1-tap AI Review & Commit Msg"),
                "Diff", CAT_VIBE, true, "git diff review commit message code",
                new Runnable() { public void run() { GitAndProjectDialog.showGitDiffInspector(activity); } }));
        catalog.add(new ToolEntry("🚀", "#A855F7",
                ModLang.t(activity, "Khởi tạo Dự án Nhanh (1 chạm)", "One-Tap Project Starter"),
                ModLang.t(activity, "Tạo nhanh mẫu HTML, React+Vite, Express, FastAPI, Telegram Bot", "Scaffold HTML, React+Vite, Express, FastAPI, Telegram Bot"),
                "New", CAT_VIBE, true, "project starter template khoi tao du an moi",
                new Runnable() { public void run() { GitAndProjectDialog.showProjectStarter(activity); } }));
        catalog.add(new ToolEntry("📚", "#F59E0B",
                ModLang.t(activity, "Thư viện Mẫu Lệnh Chuyên Sâu", "Tech-Stack Prompt Library"),
                ModLang.t(activity, "8 mẫu lệnh Debug, Refactor, Unit Test, Security, Tối ưu UI...", "8 pro templates: Debug, Refactor, Tests, Security, Performance"),
                "Pro", CAT_VIBE, true, "prompt library mau lenh debug refactor test",
                new Runnable() { public void run() { GitAndProjectDialog.showPromptLibrary(activity); } }));
        catalog.add(new ToolEntry("🔌", "#8B5CF6",
                "MCP Server Quick Manager",
                ModLang.t(activity, "Bật/tắt nhanh kết nối MCP (Filesystem, GitHub, Context7, SQLite)", "Toggle Filesystem, GitHub, Context7, SQLite MCP servers"),
                "MCP", CAT_VIBE, false, "mcp server plugin github sqlite context7",
                new Runnable() { public void run() { McpManagerDialog.show(activity); } }));
        catalog.add(new ToolEntry("🔐", "#EC4899",
                ModLang.t(activity, "Khóa SSH (ed25519)", "SSH Key Manager (ed25519)"),
                ModLang.t(activity, "Tạo & Copy khóa SSH công khai để kết nối GitHub/GitLab", "Generate & copy ed25519 Public Key for GitHub"),
                "SSH", CAT_VIBE, false, "ssh key ed25519 github gitlab",
                new Runnable() { public void run() { DevToolsDialog.showSshKeyManager(activity); } }));
        if (hasGitHubSkill) {
            catalog.add(new ToolEntry("🔑", "#22C55E",
                    "GitHub Access Token",
                    ModLang.t(activity, "Lưu $GITHUB_TOKEN dùng chung cho dự án & skill GitHub", "Store $GITHUB_TOKEN for projects & GitHub skills"),
                    "PAT", CAT_VIBE, false, "github token pat",
                    new Runnable() { public void run() { DeviceInfoDialog.showGitHubTokenSheet(activity); } }));
        }
        catalog.add(new ToolEntry("↻", "#6366F1",
                "Git Sync Skills & Rules",
                ModLang.t(activity, "Đồng bộ 1 chạm các Skill & Luật AI lên kho Git riêng", "1-tap Push / Pull skills, rules & AGENTS.md"),
                "Sync", CAT_VIBE, false, "git sync skills rules",
                new Runnable() { public void run() { showGitSyncSheet(activity); } }));

        // UI & Display
        catalog.add(new ToolEntry("⊞", "#8B5CF6",
                ModLang.t(activity, "Bố cục Desktop (Mod ↔ Gốc)", "Desktop Mode Layout"),
                ModLang.t(activity, "Chuyển qua lại giữa giao diện Desktop tối ưu (860px) và bản gốc", "Switch between Optimized (860px) and Original classic"),
                desktopModded ? "Modded" : "Classic", CAT_UI, false, "desktop layout modded classic",
                new Runnable() {
                    public void run() {
                        boolean next = !DesktopModePrefs.isDesktopLayoutModded(activity);
                        activity.setDesktopLayoutModded(next);
                        Toast.makeText(activity,
                                "Desktop Layout: " + (next ? "Optimized (Modded)" : "Original (Classic)"),
                                Toast.LENGTH_SHORT).show();
                    }
                }));
        catalog.add(new ToolEntry("🔍", "#A855F7",
                ModLang.t(activity, "Phóng to / Thu nhỏ (UI Scale)", "UI Scale / Zoom"),
                ModLang.t(activity, "Chỉnh kích thước chữ & giao diện dễ đọc hơn", "Adjust text & layout zoom"),
                uiScale + "%", CAT_UI, false, "scale zoom phong to thu nho chu",
                new Runnable() { public void run() { showUiScalePicker(activity); } }));
        catalog.add(new ToolEntry("🌐", "#8B5CF6",
                ModLang.t(activity, "Ngôn ngữ giao diện Mod", "Mod UI Language"),
                ModLang.t(activity, "Đổi Tiếng Việt / English / Tự động cho các bảng Mod", "Switch Auto / Vietnamese / English for Mod Sheets"),
                ModLang.label(activity), CAT_UI, false, "language ngon ngu vietnamese english",
                new Runnable() { public void run() { ModLang.showPicker(activity); } }));
        catalog.add(new ToolEntry("🌙", "#F59E0B",
                ModLang.t(activity, "Bảo vệ Mắt (Night Shield) & Khóa Xoay", "Night Shield & Screen Controls"),
                ModLang.t(activity, "Lọc ánh sáng xanh ban đêm dịu mắt + khóa xoay Dọc/Ngang nhanh", "Warm blue-light filter overlay + quick Portrait/Landscape lock"),
                DesktopModePrefs.isNightShieldEnabled(activity) ? "ON" : "OFF", CAT_UI, true, "night shield blue light mat khoa xoay rotation",
                new Runnable() { public void run() { ModExtrasDialog.showScreenTweaks(activity); } }));
        catalog.add(new ToolEntry("💾", "#14B8A6",
                ModLang.t(activity, "Sao lưu & Khôi phục Cấu hình Mod", "Backup & Restore Mod Config"),
                ModLang.t(activity, "Xuất/nhập toàn bộ cài đặt Mod ra 1 file .json trong Download/", "Export/import all Mod settings to Download/.json"),
                "JSON", CAT_UI, false, "backup restore sao luu khoi phuc cai dat json",
                new Runnable() { public void run() { ModExtrasDialog.showConfigBackupRestore(activity); } }));
        catalog.add(new ToolEntry("☀", "#F59E0B",
                ModLang.t(activity, "Giữ sáng màn hình & Pin", "Keep Screen On & Battery"),
                ModLang.t(activity, "Chống tắt màn hình khi AI đang chạy tác vụ dài", "Prevent sleep during AI runs & battery settings"),
                keepOn ? "ON" : "OFF", CAT_UI, false, "screen on battery pin giu sang",
                new Runnable() { public void run() { showPowerAndBatterySheet(activity); } }));

        // System
        catalog.add(new ToolEntry("⌘", "#EC4899",
                ModLang.t(activity, "Kết nối Shizuku (ADB)", "Connect Shizuku (ADB)"),
                ModLang.t(activity, "Kiểm tra quyền ADB không cần root hoặc mở app Shizuku", "Check rish uid=2000 authorization or launch Shizuku"),
                "ADB", CAT_SYS, false, "shizuku adb rish quyen",
                new Runnable() { public void run() { DeviceInfoDialog.showShizukuConnector(activity); } }));
        catalog.add(new ToolEntry("🔒", "#EF4444",
                ModLang.t(activity, "Khóa ứng dụng (Vân tay / PIN)", "App Lock (Biometric / PIN)"),
                ModLang.t(activity, "Bảo vệ dự án & mã khóa khi mở ứng dụng", "Protect projects & tokens on launch"),
                appLock ? "ON" : "OFF", CAT_SYS, false, "lock khoa van tay pin bao mat",
                new Runnable() { public void run() { activity.setAppLockEnabled(!DesktopModePrefs.isAppLockEnabled(activity)); } }));
        catalog.add(new ToolEntry("🧹", "#22C55E",
                ModLang.t(activity, "Quét & Tối ưu hóa Thiết bị (3 cấp độ)", "Device Scanner & Optimizer (3-Tier)"),
                ModLang.t(activity, "Chấm điểm sức khỏe máy & tối ưu Cơ bản / Trung bình / Chuyên sâu", "Health score & Basic / Balanced / Deep optimization"),
                "Boost", CAT_SYS, true, "optimize boost toi uu quet rac ram cache shizuku",
                new Runnable() { public void run() { DeviceOptimizerDialog.show(activity); } }));
        catalog.add(new ToolEntry("📊", "#06B6D4",
                ModLang.t(activity, "Giám sát Tài nguyên (Live Monitor)", "Live System & Core Monitor"),
                ModLang.t(activity, "Theo dõi RAM, Storage, Core RSS mỗi 2 giây & dọn rác 1 chạm", "Auto-refresh RAM, Storage, Core RSS & 1-tap Clean Cache"),
                "Live", CAT_SYS, true, "monitor ram cpu storage live don rac cache",
                new Runnable() { public void run() { SqliteAndMonitorDialog.showLiveMonitor(activity); } }));
        catalog.add(new ToolEntry("ℹ", "#38BDF8",
                ModLang.t(activity, "Thông tin thiết bị & Sức khỏe máy", "Device Info & System Health"),
                ModLang.t(activity, "Xem CPU, RAM, bộ nhớ trống, cổng Core & dọn file tạm", "Hardware, RAM, storage, Core status & temp cleanup"),
                "Info", CAT_SYS, false, "device info thong tin may ram cpu storage",
                new Runnable() { public void run() { DeviceInfoDialog.show(activity); } }));
        catalog.add(new ToolEntry("📱", "#EC4899",
                ModLang.t(activity, "Quản lý Ứng dụng & Trích xuất APK", "App Manager & APK Extractor"),
                ModLang.t(activity, "Tìm app, trích .apk ra Download/ & Force Stop/Đóng băng (Shizuku)", "Extract .apk to Download/ & Shizuku Force Stop/Freeze"),
                "Apps", CAT_SYS, true, "app manager apk extractor trich xuat dong bang freeze",
                new Runnable() { public void run() { SystemShizukuDialog.showAppManager(activity); } }));
        catalog.add(new ToolEntry("📡", "#22C55E",
                ModLang.t(activity, "Chia sẻ File qua Wi-Fi (+ Mã QR)", "Wi-Fi File Share Server (+ QR)"),
                ModLang.t(activity, "Mở server HTTP cục bộ kèm mã QR tải file nhanh cho PC/điện thoại", "Share any folder over Wi-Fi with scannable QR code"),
                "Wi-Fi", CAT_SYS, true, "wifi file share qr truyen file lan",
                new Runnable() { public void run() { LanAndToolchainDialog.showWifiFileShare(activity); } }));
        catalog.add(new ToolEntry("🧰", "#38BDF8",
                ModLang.t(activity, "Quản lý Toolchain & Gói (pkg)", "Toolchain & Package Manager"),
                ModLang.t(activity, "Kiểm tra python/node/git/ffmpeg, chạy pkg update & agy-fix-paths", "Inspect runtimes, pkg update, agy-fix-paths & 1-tap install"),
                "pkg", CAT_SYS, false, "pkg toolchain python node npm git ffmpeg fix paths",
                new Runnable() { public void run() { LanAndToolchainDialog.showToolchainManager(activity); } }));
        catalog.add(new ToolEntry("💿", "#A855F7",
                ModLang.t(activity, "Phân tích Bộ nhớ Chi tiết", "Smart Storage Analyzer"),
                ModLang.t(activity, "Xếp hạng Top thư mục nặng nhất trong app & Documents/", "Rank heaviest folders in app & Documents/ with usage bars"),
                "Disk", CAT_SYS, false, "storage analyzer phan tich bo nho dung luong",
                new Runnable() { public void run() { LanAndToolchainDialog.showStorageAnalyzer(activity); } }));
        catalog.add(new ToolEntry("🪲", "#EF4444",
                ModLang.t(activity, "Live Logcat & Phân tích Crash", "Live Logcat & Crash Analyzer"),
                ModLang.t(activity, "Lọc log Error/Warn (Shizuku/App) & gửi 1 chạm cho AI sửa lỗi", "Filter Android logcat & 1-tap send stacktrace to AI"),
                "Logcat", CAT_SYS, false, "logcat crash analyzer bug log shizuku",
                new Runnable() { public void run() { SystemShizukuDialog.showLogcatViewer(activity); } }));
        catalog.add(new ToolEntry("📶", "#06B6D4",
                ModLang.t(activity, "Chẩn đoán Mạng & LAN", "Network & LAN Diagnostics"),
                ModLang.t(activity, "Xem IP Wi-Fi, đo ping GitHub/Gemini/Cloudflare & lệnh kết nối PC", "LAN IP, latency check & PC connect commands"),
                "Net", CAT_SYS, false, "network lan ping latency dns ip",
                new Runnable() { public void run() { ModExtrasDialog.showNetworkDiagnostics(activity); } }));
        catalog.add(new ToolEntry("⚙", "#14B8A6",
                ModLang.t(activity, "Tác vụ nền & Mẫu tự động (agy-daemon)", "Background Daemon & Presets (agy-daemon)"),
                ModLang.t(activity, "Quản lý lịch chạy tự động & tạo nhanh lịch dọn rác/pin yếu", "Manage scheduled tasks & 1-tap automation presets"),
                "Tasks", CAT_SYS, false, "daemon background task tac vu nen auto",
                new Runnable() { public void run() { SystemShizukuDialog.showDaemonPresets(activity); } }));
        catalog.add(new ToolEntry("🌐", "#22C55E",
                "Proxy & Custom Env Vars",
                ModLang.t(activity, "Cài đặt HTTP_PROXY / biến môi trường tùy chỉnh", "Configure HTTP_PROXY / HTTPS_PROXY in profile.d"),
                "Env", CAT_SYS, false, "proxy env bien moi truong",
                new Runnable() { public void run() { showProxyEnvSheet(activity); } }));
        catalog.add(new ToolEntry("⟳", "#FB923C",
                ModLang.t(activity, "Khởi động lại Lõi (Restart Core)", "Restart Core (language_server)"),
                ModLang.t(activity, "Dùng khi app bị đơ hoặc mất kết nối server cục bộ", "Cleanly restart local core server & reconnect"),
                "Core", CAT_SYS, false, "restart core khoi dong lai server",
                new Runnable() { public void run() { restartCore(activity); } }));
        catalog.add(new ToolEntry("≡", "#94A3B8",
                ModLang.t(activity, "Nhật ký Core & Xóa bộ nhớ đệm", "Core Logs & Clear Cache"),
                ModLang.t(activity, "Xem file core.log hoặc làm mới bộ nhớ đệm WebView", "Inspect core.log or clear WebView cache"),
                "Logs", CAT_SYS, false, "log cache xoa bo nho dem",
                new Runnable() { public void run() { showLogsOrCacheMenu(activity); } }));
        catalog.add(new ToolEntry("📦", "#22C55E",
                ModLang.t(activity, "Cài nhanh APK (Shizuku pm install)", "APK Quick Installer (Shizuku)"),
                ModLang.t(activity, "Quét file .apk trong Download/Documents & cài 1 chạm qua Shizuku", "Scan .apk files & 1-tap install via Shizuku rish"),
                "APK", CAT_SYS, false, "apk install cai dat shizuku pm",
                new Runnable() { public void run() { DevServerHubDialog.showApkInstaller(activity); } }));
        catalog.add(new ToolEntry("🛡", "#EF4444",
                ModLang.t(activity, "Chế độ An toàn (Safe Mode / Auto-Heal)", "Safe Mode / Auto-Heal"),
                ModLang.t(activity, "Phục hồi giao diện lỗi, xóa cache & khởi động lại Core (không mất dữ liệu)", "Reset UI customizer, clear cache & restart Core safely"),
                "Heal", CAT_SYS, true, "safe mode auto heal phuc hoi sua loi treo",
                new Runnable() { public void run() { DevServerHubDialog.showSafeModeDialog(activity); } }));
        catalog.add(new ToolEntry("🩺", "#14B8A6",
                ModLang.t(activity, "Xuất gói chẩn đoán (.zip)", "Export Diagnostics (.zip)"),
                ModLang.t(activity, "Đóng gói log (đã ẩn mã bí mật) để gửi báo lỗi nhanh", "Bundle sanitized core.log & device info into .zip"),
                ".zip", CAT_SYS, false, "diagnostics chan doan zip bug report",
                new Runnable() { public void run() { DevToolsDialog.exportDiagnosticsZip(activity); } }));

        final LinearLayout listContainer = new LinearLayout(activity);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(listContainer);

        final Runnable renderList = new Runnable() {
            @Override
            public void run() {
                // Style filter chips
                for (int i = 0; i < catKeys.length; i++) {
                    boolean sel = catKeys[i].equals(activeCat[0]);
                    chipViews[i].setTextColor(sel ? Color.WHITE : AgySheet.COLOR_MUTED);
                    GradientDrawable bg = new GradientDrawable();
                    bg.setColor(sel ? AgySheet.COLOR_PRIMARY_BTN : AgySheet.COLOR_CARD);
                    bg.setCornerRadius(9 * dp);
                    bg.setStroke(dp, sel ? AgySheet.COLOR_ACCENT : AgySheet.COLOR_BORDER);
                    chipViews[i].setBackground(bg);
                }

                listContainer.removeAllViews();
                String q = searchInput.getText().toString().trim().toLowerCase();
                int shown = 0;
                for (ToolEntry e : catalog) {
                    boolean matchCat;
                    if (!q.isEmpty()) {
                        matchCat = e.title.toLowerCase().contains(q)
                                || e.desc.toLowerCase().contains(q)
                                || e.keywords.contains(q);
                    } else if (CAT_ALL.equals(activeCat[0])) {
                        matchCat = true;
                    } else if (CAT_BASIC.equals(activeCat[0])) {
                        matchCat = e.basic;
                    } else {
                        matchCat = activeCat[0].equals(e.cat);
                    }
                    if (matchCat) {
                        addToolCard(activity, listContainer, dp, sheet,
                                e.icon, e.color, e.title, e.desc, e.badge, e.action);
                        shown++;
                    }
                }
                if (shown == 0) {
                    TextView empty = new TextView(activity);
                    empty.setText(ModLang.t(activity, "Không tìm thấy công cụ nào phù hợp.", "No matching tools found."));
                    empty.setTextColor(AgySheet.COLOR_MUTED);
                    empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                    empty.setGravity(Gravity.CENTER);
                    empty.setPadding(12 * dp, 18 * dp, 12 * dp, 18 * dp);
                    listContainer.addView(empty);
                }
            }
        };

        for (int i = 0; i < catKeys.length; i++) {
            final int idx = i;
            chipViews[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    activeCat[0] = catKeys[idx];
                    if (CAT_BASIC.equals(catKeys[idx])) {
                        DesktopModePrefs.setModBeginnerMode(activity, true);
                    } else if (CAT_ALL.equals(catKeys[idx])) {
                        DesktopModePrefs.setModBeginnerMode(activity, false);
                    }
                    renderList.run();
                }
            });
        }

        searchInput.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { renderList.run(); }
            public void afterTextChanged(Editable s) {}
        });

        renderList.run();
        sheet.show();
    }

    private static void addSectionHeader(Context ctx, LinearLayout parent, int dp, String label) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(AgySheet.COLOR_ACCENT);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(4 * dp, 10 * dp, 4 * dp, 5 * dp);
        parent.addView(tv);
    }

    private static void addToolCard(
            Context ctx, LinearLayout parent, int dp, final AgySheet sheet,
            String iconGlyph, String accentHex, String titleText, String subtitleText,
            String badgeText, final Runnable action) {

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(11 * dp, 10 * dp, 11 * dp, 10 * dp);
        card.setBackground(AgySheet.cardBg(ctx, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));

        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = 7 * dp;
        card.setLayoutParams(clp);

        TextView icon = new TextView(ctx);
        icon.setText(iconGlyph);
        icon.setTextColor(Color.WHITE);
        icon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        icon.setGravity(Gravity.CENTER);
        GradientDrawable ibg = new GradientDrawable();
        ibg.setColor(Color.parseColor(accentHex));
        ibg.setCornerRadius(10 * dp);
        icon.setBackground(ibg);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(34 * dp, 34 * dp);
        ilp.rightMargin = 11 * dp;
        icon.setLayoutParams(ilp);
        card.addView(icon);

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView title = new TextView(ctx);
        title.setText(titleText);
        title.setTextColor(AgySheet.COLOR_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        title.setTypeface(null, Typeface.BOLD);
        textCol.addView(title);

        TextView sub = new TextView(ctx);
        sub.setText(subtitleText);
        sub.setTextColor(AgySheet.COLOR_MUTED);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        sub.setPadding(0, 2 * dp, 0, 0);
        textCol.addView(sub);
        card.addView(textCol);

        if (badgeText != null && !badgeText.isEmpty()) {
            TextView pill = new TextView(ctx);
            pill.setText(badgeText);
            pill.setTextColor(Color.parseColor("#E2E8F0"));
            pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            pill.setTypeface(null, Typeface.BOLD);
            pill.setPadding(8 * dp, 4 * dp, 8 * dp, 4 * dp);
            pill.setBackground(AgySheet.cardBg(ctx, AgySheet.COLOR_SURFACE, AgySheet.COLOR_BORDER));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            plp.leftMargin = 8 * dp;
            pill.setLayoutParams(plp);
            card.addView(pill);
        }

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sheet.dismiss();
                action.run();
            }
        });
        parent.addView(card);
    }

    private static void showLogsOrCacheMenu(final MainActivity activity) {
        AgySheet.showActionList(activity, "Diagnostics & Maintenance", "Logs, storage health & cache",
                new String[]{
                        "View Core Logs (core.log)",
                        "System Health & Storage Cleanup",
                        "Clear WebView Cache & Reload"
                },
                new String[]{
                        "Inspect last 120 lines of language_server output",
                        "View JVM heap, data size, Shizuku & clean tmp files",
                        "Flush WebView HTTP cache and reload UI"
                },
                new AgySheet.OnIndexClick() {
                    @Override
                    public void onClick(int which) {
                        if (which == 0) showCoreLogs(activity);
                        else if (which == 1) showSystemHealth(activity);
                        else activity.clearWebCacheAndReload();
                    }
                });
    }

    private static void showBackupOptions(final MainActivity activity) {
        AgySheet sheet = AgySheet.create(activity, "Create Compressed Backup", "Saved to Documents (.tar.gz)");
        int d = sheet.dp(1);
        TextView msg = new TextView(activity);
        msg.setText("Packs projects, skills, plugins, config & .gitconfig into a timestamped .tar.gz archive.");
        msg.setTextColor(AgySheet.COLOR_TEXT);
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        msg.setPadding(12 * d, 12 * d, 12 * d, 12 * d);
        msg.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        sheet.body().addView(msg);

        sheet.addSecondaryButton(activity, "+ Chat History", new Runnable() {
            @Override
            public void run() {
                runBackupTool(activity, "export", null, true);
            }
        });
        sheet.addPrimaryButton(activity, "Standard Backup", new Runnable() {
            @Override
            public void run() {
                runBackupTool(activity, "export", null, false);
            }
        });
        sheet.show();
    }

    private static void showRestorePicker(final MainActivity activity) {
        File dir = new File(BACKUP_DIR);
        File[] files = dir.listFiles();
        final List<File> backups = new ArrayList<File>();
        if (files != null) {
            for (File f : files) {
                String n = f.getName();
                if (f.isFile() && n.startsWith("agy_mod_backup") && (n.endsWith(".tar.gz") || n.endsWith(".tar"))) {
                    backups.add(f);
                }
            }
        }
        backups.sort(new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return Long.compare(b.lastModified(), a.lastModified());
            }
        });
        if (backups.isEmpty()) {
            AgySheet.showMessage(activity, "Restore Backup", "No snapshots found",
                    "No backup files found in " + BACKUP_DIR + "\nExpected: agy_mod_backup*.tar.gz or .tar",
                    null, null);
            return;
        }
        String[] titles = new String[backups.size()];
        String[] subs = new String[backups.size()];
        for (int i = 0; i < backups.size(); i++) {
            File f = backups.get(i);
            titles[i] = f.getName();
            subs[i] = String.format("%.2f MB • Auto-rewrites sandbox paths", f.length() / (1024.0 * 1024.0));
        }
        AgySheet.showActionList(activity, "Select Backup Snapshot", BACKUP_DIR, titles, subs,
                new AgySheet.OnIndexClick() {
                    @Override
                    public void onClick(int which) {
                        runBackupTool(activity, "import", backups.get(which).getAbsolutePath(), false);
                    }
                });
    }

    private static void showGitSyncSheet(final MainActivity activity) {
        AgySheet sheet = AgySheet.create(activity, "1-tap Git Sync", "Skills, rules & AGENTS.md");
        int d = sheet.dp(1);

        final EditText input = new EditText(activity);
        input.setHint("https://github.com/user/my-agy-skills.git");
        input.setText(DesktopModePrefs.getSkillsSyncRepo(activity));
        input.setTextColor(AgySheet.COLOR_TEXT);
        input.setHintTextColor(AgySheet.COLOR_MUTED);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setPadding(12 * d, 11 * d, 12 * d, 11 * d);
        input.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        sheet.body().addView(input);

        sheet.addSecondaryButton(activity, "Pull", new Runnable() {
            @Override
            public void run() {
                runSkillsSync(activity, "pull", input.getText().toString().trim());
            }
        });
        sheet.addPrimaryButton(activity, "Push", new Runnable() {
            @Override
            public void run() {
                runSkillsSync(activity, "push", input.getText().toString().trim());
            }
        });
        sheet.show();
    }

    private static void runSkillsSync(final MainActivity activity, final String dir, final String repoUrl) {
        if (repoUrl.isEmpty()) {
            Toast.makeText(activity, "Please enter a Git repository URL", Toast.LENGTH_SHORT).show();
            return;
        }
        DesktopModePrefs.setSkillsSyncRepo(activity, repoUrl);
        Toast.makeText(activity, "Running git " + dir + " for skills...", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String out = SkillManagerDialog.runCli(activity, "sync", dir, repoUrl);
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        AgySheet.showMessage(activity, "Git Sync Result", dir.toUpperCase(),
                                out.isEmpty() ? "Completed." : out, null, null);
                    }
                });
            }
        }, "agy-skills-sync").start();
    }

    private static void showSystemHealth(final MainActivity activity) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                File filesDir = activity.getFilesDir();
                long totalBytes = computeSize(filesDir);
                long cacheBytes = computeSize(activity.getCacheDir());
                String serverUrl = CoreRuntimeState.serverUrl != null ? CoreRuntimeState.serverUrl : "Not ready";
                String rishStatus = DeviceInfoDialog.probeShizuku(filesDir);
                Runtime rt = Runtime.getRuntime();
                long usedMemMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
                long maxMemMb = rt.maxMemory() / (1024 * 1024);

                final String report = "App: " + BuildConfig.APPLICATION_ID + " v" + BuildConfig.APP_VERSION_NAME
                        + " (Core " + BuildConfig.CORE_VERSION + ")\n"
                        + "Core URL: " + serverUrl + "\n"
                        + "Core Ready Gen: " + CoreRuntimeState.readyGeneration + "\n"
                        + "JVM Heap: " + usedMemMb + " MB / " + maxMemMb + " MB\n"
                        + "App Data Size: " + formatMb(totalBytes) + "\n"
                        + "Cache Size: " + formatMb(cacheBytes) + "\n"
                        + "Shizuku (rish): " + rishStatus;

                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        AgySheet.showMessage(activity, "System Health & Storage", BuildConfig.APPLICATION_ID,
                                report, "Clean Temp Cache", new Runnable() {
                                    @Override
                                    public void run() {
                                        cleanTempDirs(activity);
                                    }
                                });
                    }
                });
            }
        }, "agy-health").start();
    }

    private static void showUiScalePicker(final MainActivity activity) {
        final int[] scales = new int[]{85, 90, 95, 100, 105, 110, 115, 125};
        final String[] labels = new String[scales.length];
        int current = DesktopModePrefs.getUiScale(activity);
        int selectedIdx = 3;
        for (int i = 0; i < scales.length; i++) {
            labels[i] = scales[i] + "%" + (scales[i] == 100 ? " (Default)" : "");
            if (scales[i] == current) selectedIdx = i;
        }
        AgySheet.showSingleChoice(activity, "UI Scale / Zoom", "Current: " + current + "%",
                labels, selectedIdx, new AgySheet.OnIndexClick() {
                    @Override
                    public void onClick(int which) {
                        int val = scales[which];
                        activity.applyUiScale(val);
                        Toast.makeText(activity, "UI Scale set to " + val + "%", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private static void showPowerAndBatterySheet(final MainActivity activity) {
        final boolean keepOn = DesktopModePrefs.isKeepScreenOn(activity);
        AgySheet sheet = AgySheet.create(activity, "Power & Background Stability",
                "Keep Screen On: " + (keepOn ? "ON" : "OFF"));
        int d = sheet.dp(1);
        TextView tv = new TextView(activity);
        tv.setText("Keep Screen On prevents sleep during long AI tasks.\nOn Xiaomi/HyperOS, set Battery Saver to 'No restrictions' to stop Android from killing the core.");
        tv.setTextColor(AgySheet.COLOR_TEXT);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        tv.setLineSpacing(3 * d, 1.15f);
        tv.setPadding(12 * d, 12 * d, 12 * d, 12 * d);
        tv.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        sheet.body().addView(tv);

        sheet.addSecondaryButton(activity, "Battery Settings", new Runnable() {
            @Override
            public void run() {
                openBatterySettings(activity);
            }
        });
        sheet.addPrimaryButton(activity, keepOn ? "Turn OFF" : "Turn ON", new Runnable() {
            @Override
            public void run() {
                boolean next = !keepOn;
                activity.applyKeepScreenOn(next);
                Toast.makeText(activity, "Keep Screen On: " + (next ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
            }
        });
        sheet.show();
    }

    private static void openBatterySettings(MainActivity activity) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                i.setData(Uri.parse("package:" + activity.getPackageName()));
                activity.startActivity(i);
                return;
            }
        } catch (Exception ignored) {
        }
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + activity.getPackageName()));
            activity.startActivity(i);
        } catch (Exception e) {
            Toast.makeText(activity, "Cannot open battery settings", Toast.LENGTH_SHORT).show();
        }
    }

    private static void showProxyEnvSheet(final MainActivity activity) {
        final File envFile = new File(activity.getFilesDir(), "usr/etc/profile.d/20-custom-env.sh");
        AgySheet sheet = AgySheet.create(activity, "Proxy & Custom Env Vars", "$PREFIX/etc/profile.d/20-custom-env.sh");
        int d = sheet.dp(1);

        final EditText input = new EditText(activity);
        input.setHint("export HTTP_PROXY=http://127.0.0.1:7890\nexport HTTPS_PROXY=http://127.0.0.1:7890");
        input.setTextColor(AgySheet.COLOR_TEXT);
        input.setHintTextColor(AgySheet.COLOR_MUTED);
        input.setSingleLine(false);
        input.setMinLines(4);
        input.setPadding(12 * d, 11 * d, 12 * d, 11 * d);
        input.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        if (envFile.isFile()) {
            input.setText(readLogTail(envFile, 40));
        }
        sheet.body().addView(input);

        sheet.addSecondaryButton(activity, "Clear", new Runnable() {
            @Override
            public void run() {
                if (envFile.exists()) envFile.delete();
                Toast.makeText(activity, "Cleared custom env vars", Toast.LENGTH_SHORT).show();
            }
        });
        sheet.addPrimaryButton(activity, "Save", new Runnable() {
            @Override
            public void run() {
                try {
                    File parent = envFile.getParentFile();
                    if (parent != null) parent.mkdirs();
                    try (FileOutputStream fos = new FileOutputStream(envFile)) {
                        fos.write((input.getText().toString() + "\n").getBytes("UTF-8"));
                    }
                    Toast.makeText(activity, "Saved custom env vars. Restart Core to apply.", Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    Toast.makeText(activity, "Save failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
        sheet.show();
    }

    public static void restartCore(Context context) {
        try {
            Intent intent = new Intent(context, CoreServerService.class);
            intent.setAction(CoreServerService.ACTION_RESTART_CORE);
            context.startService(intent);
            Toast.makeText(context, "Restarting Antigravity core...", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.w(TAG, "Failed to restart core: " + e.getMessage());
        }
    }

    public static void showCoreLogs(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final String tail = readLogTail(new File(activity.getFilesDir(), "logs/core.log"), 120);
        AgySheet.showMessage(activity, "Core Logs", "Last 120 lines of core.log", tail, "Copy Logs", new Runnable() {
            @Override
            public void run() {
                try {
                    ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData.newPlainText("core.log", tail));
                        Toast.makeText(activity, "Copied core.log to clipboard", Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception ignored) {}
            }
        });
    }

    private static void runBackupTool(final MainActivity activity, final String mode,
                                      final String archivePath, final boolean includeHistory) {
        Toast.makeText(activity,
                "export".equals(mode) ? "Creating compressed backup..." : "Restoring backup...",
                Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String result;
                boolean ok = false;
                try {
                    File filesDir = activity.getFilesDir();
                    File prefix = new File(filesDir, "usr");
                    File bash = new File(prefix, "bin/bash");
                    File script = new File(prefix, "bin/agy-backup");
                    if (!script.exists()) {
                        result = "Backup tool not found at " + script.getAbsolutePath();
                    } else {
                        List<String> cmd = new ArrayList<String>();
                        cmd.add(bash.exists() ? bash.getAbsolutePath() : "/system/bin/sh");
                        cmd.add(script.getAbsolutePath());
                        cmd.add(mode);
                        if (archivePath != null && !archivePath.isEmpty()) cmd.add(archivePath);
                        if (includeHistory) cmd.add("--include-history");
                        ProcessBuilder pb = new ProcessBuilder(cmd);
                        pb.environment().put("HOME", filesDir.getAbsolutePath());
                        pb.environment().put("PREFIX", prefix.getAbsolutePath());
                        pb.environment().put("PATH", new File(prefix, "bin").getAbsolutePath() + ":/system/bin");
                        pb.environment().put("LD_LIBRARY_PATH", new File(prefix, "lib").getAbsolutePath());
                        pb.redirectErrorStream(true);
                        Process p = pb.start();
                        StringBuilder out = new StringBuilder();
                        BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                        String line;
                        while ((line = br.readLine()) != null) out.append(line).append('\n');
                        br.close();
                        int code = p.waitFor();
                        ok = (code == 0);
                        result = out.toString().trim();
                        if (result.isEmpty()) result = ok ? "Completed successfully." : "Exited with code " + code;
                    }
                } catch (Exception e) {
                    result = "Error: " + e.getMessage();
                }

                final String finalMsg = result;
                final boolean finalOk = ok;
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (finalOk && "import".equals(mode)) {
                            AgySheet.showMessage(activity, "Restore Result", "Success", finalMsg,
                                    "Restart Core", new Runnable() {
                                        @Override
                                        public void run() {
                                            restartCore(activity);
                                        }
                                    });
                        } else {
                            AgySheet.showMessage(activity,
                                    "export".equals(mode) ? "Backup Result" : "Restore Result",
                                    finalOk ? "Success" : "Notice", finalMsg, null, null);
                        }
                    }
                });
            }
        }, "AgyBackupWorker").start();
    }

    private static void cleanTempDirs(final MainActivity activity) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                long freed = deleteChildren(new File(activity.getFilesDir(), "usr/tmp"))
                        + deleteChildren(new File(activity.getCacheDir(), "ota"));
                final String msg = "Freed " + formatMb(freed) + " of temporary files.";
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(activity, msg, Toast.LENGTH_LONG).show();
                    }
                });
            }
        }, "agy-clean-tmp").start();
    }

    private static long deleteChildren(File dir) {
        if (dir == null || !dir.isDirectory()) return 0;
        long bytes = 0;
        File[] children = dir.listFiles();
        if (children == null) return 0;
        for (File c : children) bytes += deleteRecursive(c);
        return bytes;
    }

    private static long deleteRecursive(File f) {
        long bytes = 0;
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) for (File c : children) bytes += deleteRecursive(c);
        } else {
            bytes += f.length();
        }
        f.delete();
        return bytes;
    }

    private static long computeSize(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long sum = 0;
        File[] children = f.listFiles();
        if (children != null) for (File c : children) sum += computeSize(c);
        return sum;
    }

    private static String formatMb(long bytes) {
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }

    private static String readLogTail(File logFile, int maxLines) {
        if (!logFile.exists()) return "(core.log not found yet)";
        Deque<String> lines = new ArrayDeque<String>(maxLines + 1);
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(logFile), "UTF-8"))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (lines.size() >= maxLines) lines.removeFirst();
                lines.addLast(line);
            }
        } catch (Exception e) {
            return "Failed to read core.log: " + e.getMessage();
        }
        if (lines.isEmpty()) return "(core.log is empty)";
        StringBuilder sb = new StringBuilder();
        for (String l : lines) sb.append(l).append('\n');
        return sb.toString();
    }
}
