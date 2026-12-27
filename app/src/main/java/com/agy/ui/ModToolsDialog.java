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
import android.text.InputType;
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

    private ModToolsDialog() {
    }

    public static void show(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;

        boolean keepOn = DesktopModePrefs.isKeepScreenOn(activity);
        int uiScale = DesktopModePrefs.getUiScale(activity);
        boolean desktopModded = DesktopModePrefs.isDesktopLayoutModded(activity);
        boolean hasGitHubSkill = DeviceInfoDialog.isGitHubSkillInstalled(activity);

        final AgySheet sheet = AgySheet.create(
                activity,
                "Antigravity Mod Tools",
                "v" + BuildConfig.APP_VERSION_NAME + "  •  Core " + BuildConfig.CORE_VERSION + "  •  " + BuildConfig.APPLICATION_ID);
        int dp = sheet.dp(1);
        LinearLayout list = sheet.body();

        addSectionHeader(activity, list, dp, "VIBE CODING & DEV SUITE (v3.8)");
        addToolCard(activity, list, dp, sheet, "🖥", "#0EA5E9",
                ModLang.t(activity, "Xem trước Web & Bắt lỗi Console", "Live Web Preview & Console Catcher"),
                ModLang.t(activity, "Xem localhost trực tiếp & gửi lỗi JS cho AI sửa 1 chạm", "Preview localhost & 1-tap send JS console errors to AI"), "Web",
                new Runnable() { public void run() { WebPreviewDialog.show(activity); } });
        addToolCard(activity, list, dp, sheet, "⎇", "#22C55E",
                ModLang.t(activity, "Git Checkpoint & Rollback 1 chạm", "Git Checkpoint & 1-Tap Rollback"),
                ModLang.t(activity, "Xem diff, lưu checkpoint, quay lui an toàn hoặc Push", "Status, diff, save checkpoint, hard rollback & push"), "Git",
                new Runnable() { public void run() { VibeToolsDialog.showGitCheckpoint(activity); } });
        addToolCard(activity, list, dp, sheet, "🚀", "#8B5CF6",
                ModLang.t(activity, "Khởi tạo dự án nhanh (Scaffolder)", "1-Tap Project Scaffolder"),
                ModLang.t(activity, "Tạo khung HTML/Tailwind, React+Vite, Express, FastAPI + git init", "Generate HTML/Tailwind, React+Vite, Express, FastAPI"), "New",
                new Runnable() { public void run() { VibeToolsDialog.showProjectScaffolder(activity); } });
        addToolCard(activity, list, dp, sheet, "🗝", "#F59E0B",
                ModLang.t(activity, "Kho .env & API Keys Vault", ".env & API Keys Vault"),
                ModLang.t(activity, "Lưu khóa bảo mật (chmod 600) & bơm 1 chạm vào dự án .env", "Store keys (chmod 600) & 1-tap inject into project .env"), ".env",
                new Runnable() { public void run() { VibeToolsDialog.showEnvVault(activity); } });
        addToolCard(activity, list, dp, sheet, "⚡", "#06B6D4",
                ModLang.t(activity, "Mini API Tester (Postman thu gọn)", "Mini API Tester (Postman-lite)"),
                ModLang.t(activity, "Gửi GET/POST/PUT/DELETE, xem JSON & gửi cho AI debug", "Send GET/POST/PUT/DELETE, inspect JSON & send to AI"), "API",
                new Runnable() { public void run() { ApiTesterDialog.showApiTester(activity); } });
        addToolCard(activity, list, dp, sheet, "🐞", "#EF4444",
                ModLang.t(activity, "Bắt lỗi Android Crash / Logcat", "Android Crash / Logcat Catcher"),
                ModLang.t(activity, "Lọc FATAL EXCEPTION qua Shizuku & gửi thẳng cho AI", "Capture FATAL EXCEPTION via Shizuku & send to AI"), "Log",
                new Runnable() { public void run() { ApiTesterDialog.showLogcatCatcher(activity); } });
        addToolCard(activity, list, dp, sheet, "📋", "#EC4899",
                ModLang.t(activity, "Lịch sử Clipboard (12 mục)", "Clipboard History (Last 12)"),
                ModLang.t(activity, "Chạm để dán nhanh đoạn code / văn bản vừa copy vào chat", "Tap any recent copy to insert straight into chat"), "Clip",
                new Runnable() { public void run() { activity.openClipboardHistory(); } });

        addSectionHeader(activity, list, dp, "PRODUCTIVITY & SKILLS");
        addToolCard(activity, list, dp, sheet, ">_", "#22C55E",
                ModLang.t(activity, "Quick Shell (Mini Terminal)", "Quick Shell (Mini Terminal)"),
                ModLang.t(activity, "Chạy lệnh bash / git / pkg / rish ngay trong app", "Run bash/git/pkg/rish commands directly in-app"), "Bash",
                new Runnable() { public void run() { QuickShellDialog.show(activity); } });
        addToolCard(activity, list, dp, sheet, "📡", "#0EA5E9",
                ModLang.t(activity, "Port Radar & Xem trước LAN", "Localhost Port Radar & LAN"),
                ModLang.t(activity, "Quét cổng dev server, copy link LAN hoặc kill cổng kẹt", "Scan active ports, copy LAN URL, or kill stuck port"), "Ports",
                new Runnable() { public void run() { PortRadarDialog.show(activity); } });
        addToolCard(activity, list, dp, sheet, "📦", "#10B981",
                ModLang.t(activity, "Kho gói công cụ (pkg Store)", "Dev Package Store (pkg)"),
                ModLang.t(activity, "Cài 1 chạm Node, Python, Git, Go, Rust, PHP, Clang, gh...", "1-tap install Node, Python, Git, Go, Rust, PHP, Clang, gh"), "pkg",
                new Runnable() { public void run() { PkgStoreDialog.show(activity); } });
        addToolCard(activity, list, dp, sheet, "✎", "#F59E0B",
                ModLang.t(activity, "Prompt Snippets (Mẫu lệnh nhanh)", "Prompt Snippets"),
                ModLang.t(activity, "Chèn 1 chạm mẫu lệnh hay dùng thẳng vào ô chat", "1-tap insert saved prompts directly into chat"), "Fast",
                new Runnable() { public void run() { PromptSnippetsDialog.show(activity); } });
        addToolCard(activity, list, dp, sheet, "📄", "#38BDF8",
                ModLang.t(activity, "Xuất hội thoại (.md) & Luật AGENTS.md", "Export Chat (.md) & Global Rules"),
                ModLang.t(activity, "Lưu hội thoại ra Markdown hoặc sửa ~/.gemini/config/AGENTS.md", "Save chat to Markdown or edit AGENTS.md rules"), "Docs",
                new Runnable() {
                    public void run() {
                        AgySheet.showActionList(activity,
                                ModLang.t(activity, "Hội thoại & Luật AI", "Chat & Global Rules"), null,
                                new String[]{
                                        ModLang.t(activity, "Xuất hội thoại hiện tại ra .md", "Export Current Chat to .md"),
                                        ModLang.t(activity, "Chỉnh sửa Luật Toàn cục (AGENTS.md)", "Edit Global Rules (AGENTS.md)")
                                },
                                null,
                                new AgySheet.OnIndexClick() {
                                    public void onClick(int w) {
                                        if (w == 0) activity.exportCurrentChatMarkdown();
                                        else DevToolsDialog.showGlobalRulesEditor(activity);
                                    }
                                });
                    }
                });
        addToolCard(activity, list, dp, sheet, "🔐", "#EC4899",
                ModLang.t(activity, "Khóa SSH (ed25519)", "SSH Key Manager (ed25519)"),
                ModLang.t(activity, "Tạo & Copy Public Key để dán lên GitHub/GitLab", "Generate & copy ed25519 Public Key for GitHub"), "SSH",
                new Runnable() { public void run() { DevToolsDialog.showSshKeyManager(activity); } });
        addToolCard(activity, list, dp, sheet, "⚡", "#0EA5E9",
                "Quick Skills & Clean Junk",
                "Individual/category skills, custom URL, or clean junk", "17+",
                new Runnable() { public void run() { SkillManagerDialog.show(activity); } });
        addToolCard(activity, list, dp, sheet, "🔌", "#8B5CF6",
                "MCP Server Quick Manager",
                "Enable/disable Filesystem, GitHub, Context7, SQLite MCP", "MCP",
                new Runnable() { public void run() { McpManagerDialog.show(activity); } });
        if (hasGitHubSkill) {
            addToolCard(activity, list, dp, sheet, "🔑", "#22C55E",
                    "GitHub Access Token",
                    "Store $GITHUB_TOKEN for projects & GitHub skills", "PAT",
                    new Runnable() { public void run() { DeviceInfoDialog.showGitHubTokenSheet(activity); } });
        }
        addToolCard(activity, list, dp, sheet, "↻", "#6366F1",
                "Git Sync Skills & Rules",
                "1-tap Push / Pull skills, rules & AGENTS.md", "Git",
                new Runnable() { public void run() { showGitSyncSheet(activity); } });

        addSectionHeader(activity, list, dp, "BACKUP & DATA");
        addToolCard(activity, list, dp, sheet, "⬇", "#10B981",
                "Backup Projects & Config",
                "Compressed .tar.gz snapshot (optional chat history)", ".tar.gz",
                new Runnable() { public void run() { showBackupOptions(activity); } });
        addToolCard(activity, list, dp, sheet, "⬆", "#14B8A6",
                "Restore Backup Snapshot",
                "Pick snapshot from Documents & auto-fix sandbox paths", "Pick",
                new Runnable() { public void run() { showRestorePicker(activity); } });

        addSectionHeader(activity, list, dp, "DISPLAY, POWER & SHIZUKU");
        addToolCard(activity, list, dp, sheet, "🎨", "#EC4899",
                "UI Studio (Tùy biến Giao diện)",
                "Presets, độ rộng Desktop, mật độ, kính mờ, bo góc & màu nhấn", "Studio",
                new Runnable() { public void run() { UiStudioDialog.show(activity); } });
        addToolCard(activity, list, dp, sheet, "⊞", "#8B5CF6",
                "Desktop Mode Layout",
                "Switch between Optimized (860px) and Original classic",
                desktopModded ? "Modded" : "Classic",
                new Runnable() {
                    public void run() {
                        boolean next = !DesktopModePrefs.isDesktopLayoutModded(activity);
                        activity.setDesktopLayoutModded(next);
                        Toast.makeText(activity,
                                "Desktop Layout: " + (next ? "Optimized (Modded)" : "Original (Classic)"),
                                Toast.LENGTH_SHORT).show();
                    }
                });
        addToolCard(activity, list, dp, sheet, "🔍", "#A855F7",
                "UI Scale / Zoom",
                "Adjust text & layout zoom independently of Desktop Mode", uiScale + "%",
                new Runnable() { public void run() { showUiScalePicker(activity); } });
        addToolCard(activity, list, dp, sheet, "☀", "#F59E0B",
                "Keep Screen On & Battery",
                "Prevent sleep during AI runs & HyperOS battery settings",
                keepOn ? "ON" : "OFF",
                new Runnable() { public void run() { showPowerAndBatterySheet(activity); } });
        addToolCard(activity, list, dp, sheet, "⌘", "#EC4899",
                "Connect Shizuku (ADB)",
                "Check rish uid=2000 authorization or launch Shizuku", "ADB",
                new Runnable() { public void run() { DeviceInfoDialog.showShizukuConnector(activity); } });

        addSectionHeader(activity, list, dp, "SYSTEM, CORE & OTA");
        boolean appLock = DesktopModePrefs.isAppLockEnabled(activity);
        addToolCard(activity, list, dp, sheet, "🔒", "#EF4444",
                "App Lock (Vân tay / PIN)",
                "Protect projects, GitHub Token & Shizuku on launch",
                appLock ? "ON" : "OFF",
                new Runnable() {
                    public void run() {
                        activity.setAppLockEnabled(!DesktopModePrefs.isAppLockEnabled(activity));
                    }
                });
        addToolCard(activity, list, dp, sheet, "⚙", "#14B8A6",
                "Background Daemon (agy-daemon)",
                "Manage scheduled background tasks, logs & status", "Tasks",
                new Runnable() { public void run() { DaemonManagerDialog.show(activity); } });
        addToolCard(activity, list, dp, sheet, "ℹ", "#38BDF8",
                "Device Info & System Health",
                "Hardware, RAM, storage, Core status & temp cleanup", "Info",
                new Runnable() { public void run() { DeviceInfoDialog.show(activity); } });
        addToolCard(activity, list, dp, sheet, "🌐", "#22C55E",
                "Proxy & Custom Env Vars",
                "Configure HTTP_PROXY / HTTPS_PROXY in profile.d", "Env",
                new Runnable() { public void run() { showProxyEnvSheet(activity); } });
        addToolCard(activity, list, dp, sheet, "⟳", "#FB923C",
                "Restart Core (language_server)",
                "Cleanly restart local core server & reconnect", "Core",
                new Runnable() { public void run() { restartCore(activity); } });
        addToolCard(activity, list, dp, sheet, "≡", "#94A3B8",
                "Core Logs, Health & Cache",
                "Inspect core.log, clean temp files, or clear WebView cache", "Logs",
                new Runnable() { public void run() { showLogsOrCacheMenu(activity); } });
        addToolCard(activity, list, dp, sheet, "🌐", "#8B5CF6",
                ModLang.t(activity, "Ngôn ngữ giao diện Mod", "Mod UI Language"),
                ModLang.t(activity, "Chuyển đổi Auto / Tiếng Việt / English cho Bottom Sheet", "Switch Auto / Vietnamese / English for Mod Sheets"),
                ModLang.label(activity),
                new Runnable() { public void run() { ModLang.showPicker(activity); } });
        addToolCard(activity, list, dp, sheet, "🩺", "#14B8A6",
                ModLang.t(activity, "Xuất gói chẩn đoán (.zip)", "Export Diagnostics (.zip)"),
                ModLang.t(activity, "Đóng gói core.log (đã ẩn token) + thông số máy để báo lỗi", "Bundle sanitized core.log & device info into .zip"), ".zip",
                new Runnable() { public void run() { DevToolsDialog.exportDiagnosticsZip(activity); } });
        addToolCard(activity, list, dp, sheet, "★", "#0EA5E9",
                "GitHub Update (OTA)",
                "Markdown changelog & in-app APK download/install",
                "v" + BuildConfig.APP_VERSION_NAME,
                new Runnable() { public void run() { UpdateChecker.checkNow(activity, true); } });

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
