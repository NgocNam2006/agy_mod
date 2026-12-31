package com.agy.ui;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.util.TypedValue;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.agy.ui.webview.DesktopModePrefs;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Antigravity Mod v4.0 DevOps & Recovery Suite:
 *   1. Dev Server Hub (auto-detect project stack, 1-tap Start/Stop, live logs & Open Preview)
 *   2. APK Quick Installer (scans Documents/Download for .apk & installs via Shizuku rish pm install -r)
 *   3. Safe Mode / Auto-Heal Recovery (reset UI customizer, clear WebView cache, restart Core cleanly)
 */
public final class DevServerHubDialog {

    private static volatile Process activeProcess = null;
    private static volatile String activeProject = "";
    private static volatile int activePort = 0;
    private static final StringBuilder liveLogs = new StringBuilder();

    private DevServerHubDialog() {
    }

    // =========================================================================
    // 1. DEV SERVER HUB (1-TAP START / STOP / LIVE LOGS / PREVIEW)
    // =========================================================================

    public static void showDevServerHub(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        boolean running = isServerRunning();

        final AgySheet sheet = AgySheet.create(
                activity,
                ModLang.t(activity, "Dev Server Hub (Chạy Web 1 chạm)", "Dev Server Hub (1-Tap Runner)"),
                running
                        ? ModLang.t(activity, "Đang chạy: " + activeProject + " (:" + activePort + ")", "Running: " + activeProject + " (:" + activePort + ")")
                        : ModLang.t(activity, "Tự nhận diện HTML / Node / Vite / FastAPI — không cần gõ lệnh", "Auto-detects HTML / Node / Vite / FastAPI — zero commands"));
        int d = sheet.dp(1);
        LinearLayout body = sheet.body();

        TextView statusCard = new TextView(activity);
        if (running) {
            String logs;
            synchronized (liveLogs) {
                logs = liveLogs.length() == 0 ? "(Server started, listening on http://127.0.0.1:" + activePort + ")" : liveLogs.toString();
            }
            statusCard.setText("● RUNNING: " + activeProject + "\nURL: http://127.0.0.1:" + activePort + "\n\n" + logs);
            statusCard.setTextColor(Color.parseColor("#E2E8F0"));
            statusCard.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, Color.parseColor("#22C55E")));
        } else {
            statusCard.setText(ModLang.t(activity,
                    "Chưa có Dev Server nào chạy qua Hub.\nBấm 'Chọn dự án & Chạy' để tự động bật server nền và mở xem trước ngay.",
                    "No Dev Server running via Hub.\nTap 'Pick Project & Start' to launch a background server and preview it instantly."));
            statusCard.setTextColor(AgySheet.COLOR_MUTED);
            statusCard.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        }
        statusCard.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        statusCard.setTypeface(Typeface.MONOSPACE);
        statusCard.setTextIsSelectable(true);
        statusCard.setPadding(11 * d, 10 * d, 11 * d, 10 * d);
        body.addView(statusCard);

        if (running) {
            sheet.addDangerButton(activity, ModLang.t(activity, "Dừng Server", "Stop Server"), new Runnable() {
                @Override
                public void run() {
                    stopActiveServer();
                    Toast.makeText(activity, ModLang.t(activity, "Đã dừng Dev Server", "Stopped Dev Server"), Toast.LENGTH_SHORT).show();
                }
            });
            sheet.addPrimaryButton(activity, ModLang.t(activity, "Mở Web Preview", "Open Preview"), new Runnable() {
                @Override
                public void run() {
                    WebPreviewDialog.show(activity, "http://127.0.0.1:" + activePort);
                }
            });
        } else {
            sheet.addPrimaryButton(activity, ModLang.t(activity, "Chọn dự án & Chạy", "Pick Project & Start"), new Runnable() {
                @Override
                public void run() {
                    pickProjectAndStart(activity);
                }
            });
        }
        sheet.show();
    }

    private static void pickProjectAndStart(final MainActivity activity) {
        final List<File> projects = FileExplorerDialog.discoverProjects(activity);
        if (projects.isEmpty()) {
            Toast.makeText(activity,
                    ModLang.t(activity, "Chưa có dự án nào. Hãy tạo bằng Project Scaffolder!",
                            "No projects found. Create one with Project Scaffolder!"),
                    Toast.LENGTH_LONG).show();
            return;
        }
        String[] titles = new String[projects.size()];
        String[] subs = new String[projects.size()];
        for (int i = 0; i < projects.size(); i++) {
            File p = projects.get(i);
            String[] spec = detectServerCommand(p);
            titles[i] = p.getName();
            subs[i] = spec[2] + "  →  :" + spec[1];
        }
        AgySheet.showActionList(activity,
                ModLang.t(activity, "Chọn dự án để chạy Server", "Select Project to Run"),
                ModLang.t(activity, "Tự nhận diện lệnh khởi chạy phù hợp", "Auto-detected run commands"),
                titles, subs,
                new AgySheet.OnIndexClick() {
                    @Override
                    public void onClick(int which) {
                        startProjectServer(activity, projects.get(which));
                    }
                });
    }

    /** Returns {command, portStr, label}. */
    private static String[] detectServerCommand(File dir) {
        if (new File(dir, "package.json").isFile()) {
            String pkg = readSmall(new File(dir, "package.json"));
            if (pkg.contains("\"vite\"")) {
                return new String[]{"npm run dev -- --host 127.0.0.1 --port 5173", "5173", "Vite / React"};
            }
            if (pkg.contains("\"dev\"")) {
                return new String[]{"npm run dev", "3000", "Node.js (npm run dev)"};
            }
            if (new File(dir, "server.js").isFile()) {
                return new String[]{"node server.js", "3000", "Node.js (server.js)"};
            }
        }
        if (new File(dir, "main.py").isFile()) {
            String py = readSmall(new File(dir, "main.py"));
            if (py.contains("FastAPI") || py.contains("fastapi")) {
                return new String[]{"python3 -m uvicorn main:app --host 127.0.0.1 --port 8000", "8000", "Python FastAPI"};
            }
            return new String[]{"python3 main.py", "8000", "Python App"};
        }
        return new String[]{"python3 -m http.server 8080 --bind 127.0.0.1", "8080", "Static Web (HTML)"};
    }

    private static void startProjectServer(final MainActivity activity, final File dir) {
        stopActiveServer();
        final String[] spec = detectServerCommand(dir);
        final String cmd = spec[0];
        final int port = Integer.parseInt(spec[1]);
        activeProject = dir.getName() + " (" + spec[2] + ")";
        activePort = port;
        synchronized (liveLogs) {
            liveLogs.setLength(0);
            liveLogs.append("$ ").append(cmd).append("\n");
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    File filesDir = activity.getFilesDir();
                    String prefix = new File(filesDir, "usr").getAbsolutePath();
                    File bash = new File(prefix, "bin/bash");
                    String shell = bash.exists() ? bash.getAbsolutePath() : "/system/bin/sh";
                    ProcessBuilder pb = new ProcessBuilder(shell, "-c", cmd);
                    pb.directory(dir);
                    pb.redirectErrorStream(true);
                    pb.environment().put("HOME", filesDir.getAbsolutePath());
                    pb.environment().put("PREFIX", prefix);
                    pb.environment().put("PATH", prefix + "/bin:/system/bin");
                    Process p = pb.start();
                    activeProcess = p;

                    try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                        String line;
                        while ((line = br.readLine()) != null) {
                            synchronized (liveLogs) {
                                if (liveLogs.length() > 3500) {
                                    liveLogs.delete(0, liveLogs.length() - 2500);
                                }
                                liveLogs.append(line).append("\n");
                            }
                        }
                    }
                } catch (Exception e) {
                    synchronized (liveLogs) {
                        liveLogs.append("Error: ").append(e.getMessage()).append("\n");
                    }
                }
            }
        }, "agy-dev-server").start();

        Toast.makeText(activity,
                ModLang.t(activity, "Đang bật " + dir.getName() + " tại cổng :" + port + "...",
                        "Starting " + dir.getName() + " on port :" + port + "..."),
                Toast.LENGTH_SHORT).show();
        activity.getWindow().getDecorView().postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!activity.isFinishing()) showDevServerHub(activity);
            }
        }, 1200);
    }

    private static boolean isServerRunning() {
        Process p = activeProcess;
        if (p == null) return false;
        try {
            p.exitValue();
            return false;
        } catch (IllegalThreadStateException alive) {
            return true;
        }
    }

    public static void stopActiveServer() {
        Process p = activeProcess;
        final int portToKill = activePort;
        activeProcess = null;
        activePort = 0;
        activeProject = "";
        if (p != null) {
            try { p.destroy(); } catch (Exception ignored) {}
            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    p.destroyForcibly();
                }
            } catch (Exception ignored) {}
        }
        if (portToKill > 0) {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        String cmd = "fuser -k " + portToKill + "/tcp 2>/dev/null || pkill -f ':" + portToKill + "' 2>/dev/null || true";
                        new ProcessBuilder("/system/bin/sh", "-c", cmd).start().waitFor();
                    } catch (Exception ignored) {
                    }
                }
            }, "agy-stop-srv").start();
        }
    }

    // =========================================================================
    // 2. APK QUICK INSTALLER (SHIZUKU RISH)
    // =========================================================================

    public static void showApkInstaller(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<File> apks = new ArrayList<>();
                scanApks(new File("/storage/emulated/0/Download"), apks, 0);
                scanApks(new File("/storage/emulated/0/Documents"), apks, 0);
                Collections.sort(apks, new Comparator<File>() {
                    @Override
                    public int compare(File a, File b) {
                        return Long.compare(b.lastModified(), a.lastModified());
                    }
                });
                if (apks.size() > 25) {
                    apks.subList(25, apks.size()).clear();
                }

                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        if (apks.isEmpty()) {
                            AgySheet.showMessage(activity,
                                    ModLang.t(activity, "Cài nhanh APK (Shizuku)", "APK Quick Installer"),
                                    null,
                                    ModLang.t(activity, "Không tìm thấy file .apk nào trong Download/ hoặc Documents/.",
                                            "No .apk files found in Download/ or Documents/."),
                                    null, null);
                            return;
                        }
                        String[] titles = new String[apks.size()];
                        String[] subs = new String[apks.size()];
                        for (int i = 0; i < apks.size(); i++) {
                            File f = apks.get(i);
                            titles[i] = f.getName();
                            subs[i] = String.format(java.util.Locale.US, "%.1f MB  •  %s",
                                    f.length() / (1024.0 * 1024.0), f.getParentFile() != null ? f.getParentFile().getName() : "");
                        }
                        AgySheet.showActionList(activity,
                                ModLang.t(activity, "Cài nhanh APK (Shizuku pm install)", "APK Quick Installer (Shizuku)"),
                                apks.size() + " APK(s)",
                                titles, subs,
                                new AgySheet.OnIndexClick() {
                                    @Override
                                    public void onClick(int which) {
                                        installApkViaShizuku(activity, apks.get(which));
                                    }
                                });
                    }
                });
            }
        }, "agy-apk-scan").start();
    }

    private static void installApkViaShizuku(final MainActivity activity, final File apk) {
        Toast.makeText(activity, ModLang.t(activity, "Đang cài đặt " + apk.getName() + " qua Shizuku...",
                "Installing " + apk.getName() + " via Shizuku..."), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String out;
                try {
                    File rish = new File(activity.getFilesDir(), "usr/bin/rish");
                    String safePath = apk.getAbsolutePath().replace("'", "'\"'\"'");
                    Process p = new ProcessBuilder(rish.getAbsolutePath(), "-c", "pm install -r '" + safePath + "'").start();
                    StringBuilder sb = new StringBuilder();
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                        String l;
                        while ((l = br.readLine()) != null) sb.append(l).append("\n");
                    }
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getErrorStream()))) {
                        String l;
                        while ((l = br.readLine()) != null) sb.append(l).append("\n");
                    }
                    int code = p.waitFor();
                    out = (code == 0 ? "✅ Installed successfully!\n" : "❌ Exit code " + code + "\n") + sb.toString().trim();
                } catch (Exception e) {
                    out = "Shizuku error: " + e.getMessage() + "\n(Make sure Shizuku service is running)";
                }
                final String finalOut = out;
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        AgySheet.showMessage(activity, "APK Installer", apk.getName(), finalOut, null, null);
                    }
                });
            }
        }, "agy-apk-install").start();
    }

    private static void scanApks(File dir, List<File> out, int depth) {
        if (dir == null || !dir.isDirectory() || depth > 2 || out.size() >= 40) return;
        File[] list = dir.listFiles();
        if (list == null) return;
        for (File f : list) {
            if (f.isFile() && f.getName().toLowerCase().endsWith(".apk")) {
                out.add(f);
            } else if (f.isDirectory() && !f.getName().startsWith(".")) {
                scanApks(f, out, depth + 1);
            }
        }
    }

    // =========================================================================
    // 3. SAFE MODE / AUTO-HEAL RECOVERY
    // =========================================================================

    public static void showSafeModeDialog(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        String msg = ModLang.t(activity,
                "Dùng khi giao diện bị lỗi hiển thị, xung đột theme/CSS hoặc Core không phản hồi.\n\n"
                + "Chế độ An toàn sẽ:\n"
                + "• Đặt lại tùy biến UI Studio về mặc định\n"
                + "• Xóa bộ nhớ đệm WebView & file tạm bị kẹt\n"
                + "• Khởi động lại lõi language_server sạch sẽ\n\n"
                + "✅ KHÔNG xóa dự án, lịch sử chat hay API Token của bạn.",
                "Use this if the UI looks broken, a custom theme conflicts, or Core stops responding.\n\n"
                + "Safe Mode will:\n"
                + "• Reset UI Studio customizations to default\n"
                + "• Clear WebView cache & stale temp locks\n"
                + "• Cleanly restart language_server\n\n"
                + "✅ Keeps all your projects, chat history, and tokens safe.");

        AgySheet.showConfirm(activity,
                ModLang.t(activity, "Chế độ An toàn (Safe Mode / Auto-Heal)", "Safe Mode / Auto-Heal"),
                msg,
                ModLang.t(activity, "Phục hồi ngay", "Heal Now"),
                false,
                new Runnable() {
                    @Override
                    public void run() {
                        DesktopModePrefs.setUiCustomJson(activity, "{}");
                        DesktopModePrefs.setUiScale(activity, 100);
                        DesktopModePrefs.setImmersiveMode(activity, false);
                        stopActiveServer();
                        activity.clearWebCacheAndReload();
                        ModToolsDialog.restartCore(activity);
                        Toast.makeText(activity,
                                ModLang.t(activity, "Đã kích hoạt Safe Mode & khởi động lại Core!",
                                        "Safe Mode applied & Core restarted!"),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private static String readSmall(File f) {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new java.io.FileInputStream(f), "UTF-8"))) {
            String l;
            int n = 0;
            while ((l = br.readLine()) != null && n < 60) {
                sb.append(l).append("\n");
                n++;
            }
        } catch (Exception ignored) {
        }
        return sb.toString();
    }
}
