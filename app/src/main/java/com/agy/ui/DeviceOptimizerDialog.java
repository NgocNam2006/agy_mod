package com.agy.ui;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Environment;
import android.os.StatFs;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.InputStreamReader;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

/**
 * 3-Tier Device Scanner & Optimizer (Basic / Balanced / Deep) in a HyperOS Bottom Sheet.
 * Safely cleans app/pkg caches, trims oversized logs, frees RAM, and uses Shizuku (rish)
 * for system-level trim-caches & ART speed-profile optimization when available.
 * Never touches user projects, chat history, skills, or tokens.
 */
public final class DeviceOptimizerDialog {

    private static final int MODE_BASIC = 0;
    private static final int MODE_MEDIUM = 1;
    private static final int MODE_DEEP = 2;

    private DeviceOptimizerDialog() {
    }

    public static void show(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        Toast.makeText(activity,
                ModLang.t(activity, "Đang quét tình trạng thiết bị...", "Scanning device health..."),
                Toast.LENGTH_SHORT).show();

        new Thread(new Runnable() {
            @Override
            public void run() {
                final ScanSnapshot snap = scanDevice(activity);
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!activity.isFinishing()) {
                            renderOptimizerSheet(activity, snap);
                        }
                    }
                });
            }
        }, "agy-opt-scan").start();
    }

    private static final class ScanSnapshot {
        long ramUsedMb, ramTotalMb, ramAvailMb;
        int ramPct;
        long storageFreeGb, storageTotalGb;
        long appCacheBytes, tmpBytes, logBytes, pkgCacheBytes;
        boolean shizukuReady;
        int healthScore;
    }

    private static ScanSnapshot scanDevice(MainActivity activity) {
        ScanSnapshot s = new ScanSnapshot();
        try {
            ActivityManager am = (ActivityManager) activity.getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            if (am != null) {
                am.getMemoryInfo(mi);
                s.ramTotalMb = mi.totalMem / (1024 * 1024);
                s.ramAvailMb = mi.availMem / (1024 * 1024);
                s.ramUsedMb = Math.max(0, s.ramTotalMb - s.ramAvailMb);
                s.ramPct = s.ramTotalMb > 0 ? (int) (s.ramUsedMb * 100 / s.ramTotalMb) : 0;
            }
        } catch (Exception ignored) {}

        try {
            StatFs sf = new StatFs(Environment.getDataDirectory().getPath());
            s.storageFreeGb = sf.getAvailableBytes() / (1024L * 1024L * 1024L);
            s.storageTotalGb = sf.getTotalBytes() / (1024L * 1024L * 1024L);
        } catch (Exception ignored) {}

        File filesDir = activity.getFilesDir();
        s.appCacheBytes = dirSize(activity.getCacheDir());
        s.tmpBytes = dirSize(new File(filesDir, ".gemini/tmp"));
        s.logBytes = dirSize(new File(filesDir, "logs"));
        s.pkgCacheBytes = dirSize(new File(filesDir, "usr/var/cache"));

        String shiz = DeviceInfoDialog.probeShizuku(filesDir);
        s.shizukuReady = shiz.startsWith("Connected");

        int score = 100;
        if (s.ramPct > 85) score -= 28;
        else if (s.ramPct > 72) score -= 15;
        else if (s.ramPct > 60) score -= 7;
        long totalJunkMb = (s.appCacheBytes + s.tmpBytes + s.pkgCacheBytes) / (1024 * 1024);
        if (totalJunkMb > 150) score -= 18;
        else if (totalJunkMb > 40) score -= 9;
        if (s.logBytes > 4 * 1024 * 1024) score -= 6;
        if (s.storageFreeGb < 3) score -= 15;
        s.healthScore = Math.max(30, Math.min(100, score));
        return s;
    }

    private static void renderOptimizerSheet(final MainActivity activity, final ScanSnapshot snap) {
        final int[] selectedMode = new int[]{MODE_MEDIUM};

        final AgySheet sheet = AgySheet.create(
                activity,
                ModLang.t(activity, "Quét & Tối ưu hóa Thiết bị", "Device Scanner & Optimizer"),
                ModLang.t(activity,
                        "Điểm sức khỏe: " + snap.healthScore + "/100  •  Shizuku: " + (snap.shizukuReady ? "Sẵn sàng" : "Chưa bật"),
                        "Health Score: " + snap.healthScore + "/100  •  Shizuku: " + (snap.shizukuReady ? "Ready" : "Off")));
        final int d = sheet.dp(1);
        LinearLayout body = sheet.body();

        // Live Scan Summary Card
        long junkBytes = snap.appCacheBytes + snap.tmpBytes + snap.pkgCacheBytes;
        TextView summary = new TextView(activity);
        summary.setText(String.format(Locale.US,
                "RAM:       %d / %d MB (%d%%) — Free %d MB\n"
                + "Storage:   %d GB free / %d GB\n"
                + "Junk/Tmp:  %.1f MB (Cache %.1f + Tmp %.1f + pkg %.1f)\n"
                + "Logs:      %.1f KB  •  Shizuku: %s",
                snap.ramUsedMb, snap.ramTotalMb, snap.ramPct, snap.ramAvailMb,
                snap.storageFreeGb, snap.storageTotalGb,
                junkBytes / (1024.0 * 1024.0),
                snap.appCacheBytes / (1024.0 * 1024.0),
                snap.tmpBytes / (1024.0 * 1024.0),
                snap.pkgCacheBytes / (1024.0 * 1024.0),
                snap.logBytes / 1024.0,
                snap.shizukuReady ? "Connected (uid=2000)" : "Sandbox Mode"));
        summary.setTextColor(AgySheet.COLOR_TEXT);
        summary.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        summary.setTypeface(Typeface.MONOSPACE);
        summary.setLineSpacing(2 * d, 1.15f);
        summary.setPadding(11 * d, 10 * d, 11 * d, 10 * d);
        summary.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD,
                snap.healthScore >= 80 ? Color.parseColor("#22C55E")
                        : (snap.healthScore >= 65 ? Color.parseColor("#F59E0B") : Color.parseColor("#EF4444"))));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.bottomMargin = 10 * d;
        summary.setLayoutParams(slp);
        body.addView(summary);

        // 3 Optimization Mode Cards
        final String[] modeTitles = new String[]{
                ModLang.t(activity, "🟢 Cơ bản (Nhanh & An toàn)", "🟢 Basic (Fast & Safe)"),
                ModLang.t(activity, "🟡 Trung bình (Cân bằng RAM & Cache)", "🟡 Balanced (RAM & Cache)"),
                ModLang.t(activity, "🔴 Chuyên sâu (Hiệu năng tối đa)", "🔴 Deep (Max Performance)")
        };
        final String[] modeDescs = new String[]{
                ModLang.t(activity,
                        "Dọn cache app, file tạm .gemini/tmp, cắt gọn core.log lớn & giải phóng Java heap.",
                        "Clean app cache, .gemini/tmp, trim large core.log & run Java GC."),
                ModLang.t(activity,
                        "Gồm Cơ bản + dừng Dev Server thừa + dọn WebView cache + (Shizuku) trim-caches 1GB & am kill-all.",
                        "Basic + stop idle Dev Servers + clear WebView cache + (Shizuku) trim-caches 1GB & am kill-all."),
                ModLang.t(activity,
                        "Gồm Trung bình + dọn pkg cache + (Shizuku) trim-caches 4GB + tối ưu ART speed-profile cho app.",
                        "Balanced + clean pkg cache + (Shizuku) trim-caches 4GB + ART speed-profile compile.")
        };

        final LinearLayout[] cards = new LinearLayout[3];
        final TextView[] marks = new TextView[3];
        for (int i = 0; i < 3; i++) {
            LinearLayout card = new LinearLayout(activity);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(12 * d, 10 * d, 12 * d, 10 * d);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.bottomMargin = 7 * d;
            card.setLayoutParams(clp);

            LinearLayout col = new LinearLayout(activity);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView t = new TextView(activity);
            t.setText(modeTitles[i]);
            t.setTextColor(AgySheet.COLOR_TEXT);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            t.setTypeface(null, Typeface.BOLD);
            col.addView(t);

            TextView sub = new TextView(activity);
            sub.setText(modeDescs[i]);
            sub.setTextColor(AgySheet.COLOR_MUTED);
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            sub.setPadding(0, 3 * d, 0, 0);
            col.addView(sub);
            card.addView(col);

            TextView mark = new TextView(activity);
            mark.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            mark.setPadding(10 * d, 0, 0, 0);
            card.addView(mark);

            cards[i] = card;
            marks[i] = mark;
            body.addView(card);
        }

        final Runnable refreshSelection = new Runnable() {
            @Override
            public void run() {
                for (int i = 0; i < 3; i++) {
                    boolean active = (i == selectedMode[0]);
                    cards[i].setBackground(AgySheet.cardBg(activity,
                            active ? AgySheet.COLOR_CARD_ACTIVE : AgySheet.COLOR_CARD,
                            active ? AgySheet.COLOR_ACCENT : AgySheet.COLOR_BORDER));
                    marks[i].setText(active ? "●" : "○");
                    marks[i].setTextColor(active ? AgySheet.COLOR_ACCENT : AgySheet.COLOR_MUTED);
                }
            }
        };
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            cards[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedMode[0] = idx;
                    refreshSelection.run();
                }
            });
        }
        refreshSelection.run();

        TextView safeNote = new TextView(activity);
        safeNote.setText(ModLang.t(activity,
                "✅ An toàn: Không bao giờ xóa dự án, lịch sử chat, skills hay API token của bạn.",
                "✅ Safe: Never deletes your projects, chat history, skills, or API tokens."));
        safeNote.setTextColor(Color.parseColor("#86EFAC"));
        safeNote.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        safeNote.setPadding(4 * d, 4 * d, 4 * d, 0);
        body.addView(safeNote);

        sheet.addSecondaryButton(activity, ModLang.t(activity, "Quét lại", "Rescan"), new Runnable() {
            @Override
            public void run() {
                show(activity);
            }
        });
        sheet.addPrimaryButton(activity, ModLang.t(activity, "Tối ưu hóa ngay", "Optimize Now"), new Runnable() {
            @Override
            public void run() {
                runOptimization(activity, selectedMode[0], snap);
            }
        });
        sheet.show();
    }

    private static void runOptimization(final MainActivity activity, final int mode, final ScanSnapshot before) {
        String modeName = mode == MODE_BASIC
                ? ModLang.t(activity, "Cơ bản", "Basic")
                : (mode == MODE_MEDIUM ? ModLang.t(activity, "Trung bình", "Balanced") : ModLang.t(activity, "Chuyên sâu", "Deep"));
        Toast.makeText(activity,
                ModLang.t(activity, "Đang tối ưu mức " + modeName + "...", "Running " + modeName + " optimization..."),
                Toast.LENGTH_SHORT).show();

        new Thread(new Runnable() {
            @Override
            public void run() {
                StringBuilder report = new StringBuilder();
                long freedBytes = 0;
                File filesDir = activity.getFilesDir();

                // --- LEVEL 1: BASIC ---
                long fCache = deleteChildren(activity.getCacheDir());
                long fTmp = deleteChildren(new File(filesDir, ".gemini/tmp"));
                freedBytes += fCache + fTmp;
                report.append("✅ App Cache & Temp: -").append(fmtMb(fCache + fTmp)).append("\n");

                long fLog = trimCoreLog(new File(filesDir, "logs/core.log"));
                freedBytes += fLog;
                if (fLog > 0) {
                    report.append("✅ Trimmed core.log: -").append(fmtMb(fLog)).append("\n");
                }
                System.gc();
                report.append("✅ Java Heap GC triggered\n");

                // --- LEVEL 2: MEDIUM ---
                if (mode >= MODE_MEDIUM) {
                    DevServerHubDialog.stopActiveServer();
                    report.append("✅ Stopped idle Dev Server Hub processes\n");
                    if (before.shizukuReady) {
                        String trimSize = (mode == MODE_DEEP) ? "4096M" : "1024M";
                        boolean okTrim = runRish(filesDir, "pm trim-caches " + trimSize);
                        report.append(okTrim ? "✅" : "⚠").append(" Shizuku pm trim-caches ").append(trimSize).append("\n");
                        boolean okKill = runRish(filesDir, "am kill-all");
                        report.append(okKill ? "✅" : "⚠").append(" Shizuku am kill-all (background RAM)\n");
                    } else {
                        report.append("ℹ Shizuku chưa bật — bỏ qua tối ưu hệ thống mức ADB\n");
                    }
                }

                // --- LEVEL 3: DEEP ---
                if (mode == MODE_DEEP) {
                    long fPkg = deleteChildren(new File(filesDir, "usr/var/cache"));
                    freedBytes += fPkg;
                    report.append("✅ Package manager cache: -").append(fmtMb(fPkg)).append("\n");
                    if (before.shizukuReady) {
                        boolean okArt = runRish(filesDir, "cmd package compile -m speed-profile -f " + activity.getPackageName());
                        report.append(okArt ? "✅" : "⚠").append(" ART speed-profile optimization (")
                                .append(activity.getPackageName()).append(")\n");
                    }
                }

                try { Thread.sleep(400); } catch (InterruptedException ignored) {}
                final ScanSnapshot after = scanDevice(activity);
                final long ramDelta = after.ramAvailMb - before.ramAvailMb;
                final long totalFreed = freedBytes;

                report.append("\n--- ").append(ModLang.t(activity, "KẾT QUẢ", "RESULT")).append(" ---\n");
                report.append(String.format(Locale.US, "Health Score: %d → %d / 100\n", before.healthScore, after.healthScore));
                report.append(String.format(Locale.US, "RAM Free:     %d → %d MB (%s%d MB)\n",
                        before.ramAvailMb, after.ramAvailMb, ramDelta >= 0 ? "+" : "", ramDelta));
                report.append("Local Freed:  ").append(fmtMb(totalFreed));

                final String finalReport = report.toString();
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        AgySheet.showMessage(activity,
                                ModLang.t(activity, "Hoàn tất Tối ưu hóa (" + modeName + ")", "Optimization Complete (" + modeName + ")"),
                                ModLang.t(activity, "Điểm sức khỏe mới: " + after.healthScore + "/100", "New Health Score: " + after.healthScore + "/100"),
                                finalReport,
                                ModLang.t(activity, "Quét lại", "Rescan"),
                                new Runnable() {
                                    @Override
                                    public void run() { show(activity); }
                                });
                    }
                });
            }
        }, "agy-opt-run").start();
    }

    private static boolean runRish(File filesDir, String cmd) {
        try {
            File rish = new File(filesDir, "usr/bin/rish");
            if (!rish.exists()) return false;
            Process p = new ProcessBuilder(rish.getAbsolutePath(), "-c", cmd).start();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                while (br.readLine() != null) {}
            }
            return p.waitFor() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private static long trimCoreLog(File logFile) {
        if (logFile == null || !logFile.isFile() || logFile.length() < 1024 * 1024) return 0;
        long before = logFile.length();
        try {
            Deque<String> tail = new ArrayDeque<>();
            try (BufferedReader br = new BufferedReader(new FileReader(logFile))) {
                String l;
                while ((l = br.readLine()) != null) {
                    tail.addLast(l);
                    if (tail.size() > 200) tail.removeFirst();
                }
            }
            StringBuilder sb = new StringBuilder();
            for (String l : tail) sb.append(l).append("\n");
            try (FileOutputStream fos = new FileOutputStream(logFile)) {
                fos.write(sb.toString().getBytes("UTF-8"));
            }
            return Math.max(0, before - logFile.length());
        } catch (Exception e) {
            return 0;
        }
    }

    private static long dirSize(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long sum = 0;
        File[] list = f.listFiles();
        if (list != null) {
            for (File c : list) sum += dirSize(c);
        }
        return sum;
    }

    private static long deleteChildren(File dir) {
        if (dir == null || !dir.isDirectory()) return 0;
        long sum = 0;
        File[] list = dir.listFiles();
        if (list == null) return 0;
        for (File f : list) {
            if (f.isDirectory()) {
                sum += deleteChildren(f);
                f.delete();
            } else {
                long len = f.length();
                if (f.delete()) sum += len;
            }
        }
        return sum;
    }

    private static String fmtMb(long bytes) {
        return String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0));
    }
}
