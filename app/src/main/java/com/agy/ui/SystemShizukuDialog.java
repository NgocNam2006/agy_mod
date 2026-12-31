package com.agy.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Environment;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * v4.4 Android System & Shizuku Suite:
 * 4. App Manager & APK Extractor (with Shizuku Force Stop / Clear Cache / Freeze)
 * 5. agy-daemon Quick Automation Presets
 * 6. Live Logcat Viewer & AI Crash Analyzer
 */
public final class SystemShizukuDialog {

    private SystemShizukuDialog() {
    }

    // ==================== 4. APP MANAGER & APK EXTRACTOR ====================

    private static final class AppItem {
        String label, pkg, version, sourceDir;
        long apkSize;
        boolean system, enabled;
    }

    public static void showAppManager(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        Toast.makeText(activity, ModLang.t(activity, "Đang quét ứng dụng...", "Loading installed apps..."), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<AppItem> items = new ArrayList<>();
                PackageManager pm = activity.getPackageManager();
                List<PackageInfo> pkgs = pm.getInstalledPackages(0);
                for (PackageInfo pi : pkgs) {
                    ApplicationInfo ai = pi.applicationInfo;
                    if (ai == null) continue;
                    AppItem it = new AppItem();
                    it.pkg = pi.packageName;
                    it.version = pi.versionName == null ? "" : pi.versionName;
                    CharSequence l = pm.getApplicationLabel(ai);
                    it.label = l == null ? pi.packageName : l.toString();
                    it.sourceDir = ai.sourceDir;
                    it.apkSize = (ai.sourceDir != null) ? new File(ai.sourceDir).length() : 0L;
                    it.system = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
                    it.enabled = ai.enabled;
                    items.add(it);
                }
                Collections.sort(items, new Comparator<AppItem>() {
                    @Override
                    public int compare(AppItem a, AppItem b) {
                        return a.label.compareToIgnoreCase(b.label);
                    }
                });
                final boolean shizReady = DeviceInfoDialog.probeShizuku(activity.getFilesDir()).startsWith("Connected");
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!activity.isFinishing()) renderAppManagerSheet(activity, items, shizReady);
                    }
                });
            }
        }, "agy-app-mgr").start();
    }

    private static void renderAppManagerSheet(final MainActivity activity, final List<AppItem> all, final boolean shizReady) {
        final boolean[] userOnly = new boolean[]{true};
        AgySheet sheet = AgySheet.create(activity,
                ModLang.t(activity, "Quản lý Ứng dụng & Trích xuất APK", "App Manager & APK Extractor"),
                ModLang.t(activity,
                        all.size() + " ứng dụng • Shizuku: " + (shizReady ? "Sẵn sàng" : "Chưa bật"),
                        all.size() + " apps • Shizuku: " + (shizReady ? "Ready" : "Off")));
        final int d = sheet.dp(1);

        final EditText search = new EditText(activity);
        search.setHint(ModLang.t(activity, "Tìm tên app hoặc package...", "Search app name or package..."));
        search.setTextColor(AgySheet.COLOR_TEXT);
        search.setHintTextColor(AgySheet.COLOR_MUTED);
        search.setSingleLine(true);
        search.setPadding(12 * d, 9 * d, 12 * d, 9 * d);
        search.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.bottomMargin = 8 * d;
        search.setLayoutParams(slp);
        sheet.body().addView(search);

        final TextView filterBtn = new TextView(activity);
        filterBtn.setTextColor(AgySheet.COLOR_ACCENT);
        filterBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        filterBtn.setTypeface(null, Typeface.BOLD);
        filterBtn.setPadding(10 * d, 6 * d, 10 * d, 8 * d);
        sheet.body().addView(filterBtn);

        final LinearLayout listBox = new LinearLayout(activity);
        listBox.setOrientation(LinearLayout.VERTICAL);
        sheet.body().addView(listBox);

        final Runnable refresh = new Runnable() {
            @Override
            public void run() {
                filterBtn.setText(userOnly[0]
                        ? ModLang.t(activity, "Đang lọc: Ứng dụng người dùng (Bấm để hiện tất cả)", "Filter: User apps (Tap for All)")
                        : ModLang.t(activity, "Đang lọc: Tất cả ứng dụng (Bấm để chỉ xem app người dùng)", "Filter: All apps (Tap for User only)"));
                listBox.removeAllViews();
                String q = search.getText().toString().trim().toLowerCase(Locale.US);
                int count = 0;
                for (final AppItem it : all) {
                    if (userOnly[0] && it.system) continue;
                    if (!q.isEmpty() && !it.label.toLowerCase(Locale.US).contains(q) && !it.pkg.toLowerCase(Locale.US).contains(q)) {
                        continue;
                    }
                    if (count >= 45) break;
                    count++;
                    LinearLayout row = new LinearLayout(activity);
                    row.setOrientation(LinearLayout.VERTICAL);
                    row.setPadding(11 * d, 9 * d, 11 * d, 9 * d);
                    row.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
                    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    rlp.bottomMargin = 6 * d;
                    row.setLayoutParams(rlp);

                    TextView t = new TextView(activity);
                    t.setText(it.label + (it.enabled ? "" : " [Frozen]"));
                    t.setTextColor(it.enabled ? AgySheet.COLOR_TEXT : Color.parseColor("#FBBF24"));
                    t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
                    t.setTypeface(null, Typeface.BOLD);
                    row.addView(t);

                    TextView sub = new TextView(activity);
                    sub.setText(String.format(Locale.US, "%s • v%s • %.1f MB",
                            it.pkg, it.version, it.apkSize / (1024.0 * 1024.0)));
                    sub.setTextColor(AgySheet.COLOR_MUTED);
                    sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                    row.addView(sub);

                    row.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            showAppActions(activity, it, shizReady);
                        }
                    });
                    listBox.addView(row);
                }
            }
        };

        filterBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                userOnly[0] = !userOnly[0];
                refresh.run();
            }
        });
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { refresh.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        refresh.run();
        sheet.show();
    }

    private static void showAppActions(final MainActivity activity, final AppItem it, final boolean shizReady) {
        String[] actions = new String[]{
                ModLang.t(activity, "📦 Trích xuất file .apk ra Download/", "📦 Extract .apk to Download/"),
                ModLang.t(activity, "⚙ Mở Cài đặt ứng dụng Android", "⚙ Open Android App Settings"),
                ModLang.t(activity, "📋 Copy Package Name", "📋 Copy Package Name"),
                ModLang.t(activity, "⛔ Force Stop (Shizuku)", "⛔ Force Stop (Shizuku)"),
                ModLang.t(activity, it.enabled ? "❄ Đóng băng ứng dụng (Shizuku)" : "☀ Mở lại ứng dụng (Shizuku)",
                        it.enabled ? "❄ Freeze / Disable App (Shizuku)" : "☀ Unfreeze / Enable App (Shizuku)")
        };
        AgySheet.showActionList(activity, it.label, it.pkg, actions, null, new AgySheet.OnIndexClick() {
            @Override
            public void onClick(int which) {
                if (which == 0) {
                    extractApk(activity, it);
                } else if (which == 1) {
                    try {
                        Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:" + it.pkg));
                        activity.startActivity(i);
                    } catch (Exception e) {
                        Toast.makeText(activity, e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                } else if (which == 2) {
                    ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("pkg", it.pkg));
                    Toast.makeText(activity, "Copied: " + it.pkg, Toast.LENGTH_SHORT).show();
                } else if (which == 3 || which == 4) {
                    if (!shizReady) {
                        Toast.makeText(activity, ModLang.t(activity, "Cần bật Shizuku để thực hiện!", "Shizuku required!"), Toast.LENGTH_SHORT).show();
                        DeviceInfoDialog.showShizukuConnector(activity);
                        return;
                    }
                    final String cmd = (which == 3)
                            ? ("am force-stop " + it.pkg)
                            : (it.enabled ? ("pm disable-user --user 0 " + it.pkg) : ("pm enable " + it.pkg));
                    new Thread(new Runnable() {
                        @Override
                        public void run() {
                            final String out = runRishOut(activity.getFilesDir(), cmd);
                            activity.runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    Toast.makeText(activity, out.isEmpty() ? "Done!" : out, Toast.LENGTH_LONG).show();
                                }
                            });
                        }
                    }, "agy-app-shiz").start();
                }
            }
        });
    }

    private static void extractApk(final MainActivity activity, final AppItem it) {
        if (it.sourceDir == null) return;
        Toast.makeText(activity, ModLang.t(activity, "Đang trích xuất APK...", "Extracting APK..."), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    File dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                    dl.mkdirs();
                    String safe = it.pkg + (it.version.isEmpty() ? "" : "-" + it.version.replaceAll("[^a-zA-Z0-9._-]", "_")) + ".apk";
                    final File dest = new File(dl, safe);
                    try (FileInputStream in = new FileInputStream(it.sourceDir);
                         FileOutputStream out = new FileOutputStream(dest)) {
                        byte[] buf = new byte[65536];
                        int n;
                        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    }
                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(activity,
                                    ModLang.t(activity, "Đã lưu: " + dest.getAbsolutePath(), "Saved: " + dest.getAbsolutePath()),
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                } catch (final Exception e) {
                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(activity, "Lỗi: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }, "agy-apk-extract").start();
    }

    // ==================== 5. AGY-DAEMON QUICK PRESETS ====================

    public static void showDaemonPresets(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        String[] actions = new String[]{
                ModLang.t(activity, "📋 Mở Trình quản lý agy-daemon đầy đủ", "📋 Open Full agy-daemon Manager"),
                ModLang.t(activity, "🧹 Tạo lịch tự dọn file tạm mỗi 6 giờ", "🧹 Schedule Auto-Clean Temp (Every 6h)"),
                ModLang.t(activity, "🔋 Tạo cảnh báo Pin yếu (< 15%)", "🔋 Add Low Battery Alert (< 15%)"),
                ModLang.t(activity, "💾 Tạo lịch kiểm tra dung lượng mỗi 24 giờ", "💾 Schedule Daily Storage Check (24h)"),
                ModLang.t(activity, "▶ Khởi động / Restart agy-daemon", "▶ Start / Restart agy-daemon")
        };
        AgySheet.showActionList(activity,
                ModLang.t(activity, "Tự động hóa nền (agy-daemon)", "Background Automations (agy-daemon)"),
                ModLang.t(activity, "Tạo lịch tự động 1 chạm không cần gõ CLI", "1-tap scheduled automations"),
                actions, null,
                new AgySheet.OnIndexClick() {
                    @Override
                    public void onClick(final int which) {
                        if (which == 0) {
                            DaemonManagerDialog.show(activity);
                            return;
                        }
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                String[] cmd;
                                if (which == 1) {
                                    cmd = new String[]{"agy-daemon", "task", "add", "--name", "AutoCleanTmp", "--interval", "6h", "--command", "rm -rf ~/.gemini/tmp/*"};
                                } else if (which == 2) {
                                    cmd = new String[]{"agy-daemon", "task", "add", "--name", "BatteryGuard", "--battery-below", "15", "--command", "agy-notify post -t 'Pin yếu' -m 'Pin dưới 15%, hãy lưu công việc!'"};
                                } else if (which == 3) {
                                    cmd = new String[]{"agy-daemon", "task", "add", "--name", "DiskHealth", "--interval", "24h", "--command", "df -h > ~/.gemini/disk.log"};
                                } else {
                                    cmd = new String[]{"agy-daemon", "restart"};
                                }
                                final String res = runPrefixCmd(activity.getFilesDir(), cmd);
                                activity.runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        Toast.makeText(activity, res.isEmpty() ? "OK!" : res, Toast.LENGTH_LONG).show();
                                    }
                                });
                            }
                        }, "agy-daemon-preset").start();
                    }
                });
    }

    // ==================== 6. LIVE LOGCAT VIEWER & CRASH ANALYZER ====================

    public static void showLogcatViewer(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        String[] modes = new String[]{
                ModLang.t(activity, "🔴 Chỉ xem Lỗi & Crash (Error / Fatal)", "🔴 Errors & Crashes Only (E/F)"),
                ModLang.t(activity, "🟡 Cảnh báo trở lên (Warn / Error)", "🟡 Warnings & Errors (W/E)"),
                ModLang.t(activity, "📄 Log gần nhất (200 dòng)", "📄 Latest System Log (200 lines)")
        };
        AgySheet.showActionList(activity,
                ModLang.t(activity, "Live Logcat & Phân tích Crash", "Live Logcat & Crash Analyzer"),
                ModLang.t(activity, "Dùng Shizuku cho log toàn máy, hoặc tự fallback log của app", "Uses Shizuku system-wide or app log fallback"),
                modes, null,
                new AgySheet.OnIndexClick() {
                    @Override
                    public void onClick(final int which) {
                        fetchAndShowLogcat(activity, which);
                    }
                });
    }

    private static void fetchAndShowLogcat(final MainActivity activity, final int levelMode) {
        Toast.makeText(activity, ModLang.t(activity, "Đang đọc logcat...", "Capturing logcat..."), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String filter = levelMode == 0 ? "*:E" : (levelMode == 1 ? "*:W" : "*:I");
                File filesDir = activity.getFilesDir();
                boolean shiz = DeviceInfoDialog.probeShizuku(filesDir).startsWith("Connected");
                String out;
                if (shiz) {
                    out = runRishOut(filesDir, "logcat -d -t 180 " + filter);
                } else {
                    out = runSystemCmd(new String[]{"/system/bin/logcat", "-d", "-t", "140", filter});
                }
                if (out.isEmpty()) out = "(No matching log lines)";
                final String finalLog = out.length() > 14000 ? out.substring(out.length() - 14000) : out;
                final boolean usedShiz = shiz;
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        AgySheet sheet = AgySheet.create(activity,
                                "Logcat (" + filter + ")",
                                usedShiz ? "Source: Shizuku (System-wide)" : "Source: App Sandbox");
                        int d = sheet.dp(1);
                        TextView tv = new TextView(activity);
                        tv.setText(finalLog);
                        tv.setTextColor(AgySheet.COLOR_TEXT);
                        tv.setTypeface(Typeface.MONOSPACE);
                        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
                        tv.setPadding(10 * d, 8 * d, 10 * d, 8 * d);
                        tv.setBackground(AgySheet.cardBg(activity, Color.parseColor("#0B0D14"), AgySheet.COLOR_BORDER));
                        sheet.body().addView(tv);

                        sheet.addSecondaryButton(activity, ModLang.t(activity, "Copy Log", "Copy Log"), new Runnable() {
                            @Override
                            public void run() {
                                ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("logcat", finalLog));
                                Toast.makeText(activity, "Copied!", Toast.LENGTH_SHORT).show();
                            }
                        });
                        sheet.addPrimaryButton(activity, ModLang.t(activity, "Gửi AI Phân tích & Sửa", "Send to AI to Fix"), new Runnable() {
                            @Override
                            public void run() {
                                String tail = finalLog.length() > 4500 ? finalLog.substring(finalLog.length() - 4500) : finalLog;
                                activity.insertChatPrompt("Hãy phân tích đoạn Android Logcat dưới đây, tìm nguyên nhân lỗi/crash và hướng dẫn cách sửa:\n\n```log\n" + tail + "\n```");
                                Toast.makeText(activity, ModLang.t(activity, "Đã gửi log sang chat!", "Sent log to chat!"), Toast.LENGTH_SHORT).show();
                            }
                        });
                        sheet.show();
                    }
                });
            }
        }, "agy-logcat").start();
    }

    private static String runRishOut(File filesDir, String cmd) {
        try {
            File rish = new File(filesDir, "usr/bin/rish");
            if (!rish.exists()) return "";
            ProcessBuilder pb = new ProcessBuilder(rish.getAbsolutePath(), "-c", cmd);
            pb.redirectErrorStream(true);
            Process p = pb.start();
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line).append("\n");
            }
            p.waitFor();
            return sb.toString().trim();
        } catch (Exception e) {
            return e.getMessage() == null ? "" : e.getMessage();
        }
    }

    private static String runPrefixCmd(File filesDir, String[] args) {
        try {
            File bin = new File(filesDir, "usr/bin/" + args[0]);
            if (bin.exists()) args[0] = bin.getAbsolutePath();
            ProcessBuilder pb = new ProcessBuilder(args);
            pb.environment().put("HOME", filesDir.getAbsolutePath());
            pb.environment().put("PREFIX", new File(filesDir, "usr").getAbsolutePath());
            pb.environment().put("PATH", new File(filesDir, "usr/bin").getAbsolutePath() + ":/system/bin");
            pb.redirectErrorStream(true);
            Process p = pb.start();
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line).append("\n");
            }
            p.waitFor();
            return sb.toString().trim();
        } catch (Exception e) {
            return e.getMessage() == null ? "" : e.getMessage();
        }
    }

    private static String runSystemCmd(String[] args) {
        try {
            ProcessBuilder pb = new ProcessBuilder(args);
            pb.redirectErrorStream(true);
            Process p = pb.start();
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line).append("\n");
            }
            p.waitFor();
            return sb.toString().trim();
        } catch (Exception e) {
            return "";
        }
    }
}
