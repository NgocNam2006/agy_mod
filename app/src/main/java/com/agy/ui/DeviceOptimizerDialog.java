package com.agy.ui;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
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
 * - Basic: Safe local cleanup for Antigravity Mod (no Shizuku required).
 * - Balanced & Deep: Mandatory Shizuku (uid=2000) whole-device optimization
 *   (system-wide cache trim across all apps, background RAM release for 3rd-party apps,
 *   ART dexopt cleanup/speed-profile compilation across all apps, and storage fstrim).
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
        long storageFreeMb, storageFreeGb, storageTotalGb;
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
            long avail = sf.getAvailableBytes();
            s.storageFreeMb = avail / (1024L * 1024L);
            s.storageFreeGb = avail / (1024L * 1024L * 1024L);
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
        final int[] selectedMode = new int[]{snap.shizukuReady ? MODE_MEDIUM : MODE_BASIC};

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
                + "App Junk:  %.1f MB (Cache %.1f + Tmp %.1f + pkg %.1f)\n"
                + "Logs:      %.1f KB  •  Shizuku: %s",
                snap.ramUsedMb, snap.ramTotalMb, snap.ramPct, snap.ramAvailMb,
                snap.storageFreeGb, snap.storageTotalGb,
                junkBytes / (1024.0 * 1024.0),
                snap.appCacheBytes / (1024.0 * 1024.0),
                snap.tmpBytes / (1024.0 * 1024.0),
                snap.pkgCacheBytes / (1024.0 * 1024.0),
                snap.logBytes / 1024.0,
                snap.shizukuReady ? "Connected (uid=2000)" : "OFF (Required for Balanced/Deep)"));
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
        final String shizBadge = snap.shizukuReady
                ? ModLang.t(activity, " • ⚡ Shizuku OK", " • ⚡ Shizuku Ready")
                : ModLang.t(activity, " • 🔒 Cần Shizuku", " • 🔒 Shizuku Required");

        final String[] modeTitles = new String[]{
                ModLang.t(activity, "🟢 Cơ bản (Nhanh & An toàn)", "🟢 Basic (Fast & Safe)"),
                ModLang.t(activity, "🟡 Trung bình (Toàn thiết bị)" + shizBadge, "🟡 Balanced (Full Device)" + shizBadge),
                ModLang.t(activity, "🔴 Chuyên sâu (Toàn thiết bị tối đa)" + shizBadge, "🔴 Deep (Full Device Max)" + shizBadge)
        };
        final String[] modeDescs = new String[]{
                ModLang.t(activity,
                        "Không cần Shizuku — Dọn cache app, file tạm .gemini/tmp, cắt gọn core.log lớn & giải phóng Java heap.",
                        "No Shizuku needed — Clean app cache, .gemini/tmp, trim large core.log & trigger Java GC."),
                ModLang.t(activity,
                        "BẮT BUỘC SHIZUKU — Tối ưu cả thiết bị: dọn cache toàn bộ ứng dụng (4GB), giải phóng RAM nền toàn máy (am kill-all + ứng dụng bên thứ 3) & dọn file ART thừa.",
                        "REQUIRES SHIZUKU — Whole-device optimization: trim caches across all apps (4GB), free background RAM system-wide (am kill-all + 3rd-party background apps) & ART cleanup."),
                ModLang.t(activity,
                        "BẮT BUỘC SHIZUKU — Tối ưu toàn thiết bị tối đa: dọn sạch tối đa cache toàn hệ thống, giải phóng RAM toàn máy, biên dịch ART speed-profile cho TẤT CẢ ứng dụng & bảo trì bộ nhớ lưu trữ (fstrim).",
                        "REQUIRES SHIZUKU — Maximum whole-device optimization: full system cache trim, system-wide RAM release, ART speed-profile compilation for ALL apps & storage fstrim maintenance.")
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
            t.setTextColor((i >= MODE_MEDIUM && !snap.shizukuReady)
                    ? Color.parseColor("#FBBF24") : AgySheet.COLOR_TEXT);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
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
                "✅ An toàn: Không bao giờ xóa dữ liệu cá nhân, dự án, lịch sử chat hay API token của bạn.",
                "✅ Safe: Never deletes personal data, projects, chat history, or API tokens."));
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
                if (selectedMode[0] >= MODE_MEDIUM && !snap.shizukuReady) {
                    showShizukuRequiredDialog(activity, selectedMode[0]);
                    return;
                }
                runOptimization(activity, selectedMode[0], snap);
            }
        });
        sheet.show();
    }

    private static void showShizukuRequiredDialog(final MainActivity activity, int mode) {
        String levelName = mode == MODE_DEEP
                ? ModLang.t(activity, "Chuyên sâu", "Deep")
                : ModLang.t(activity, "Trung bình", "Balanced");
        AgySheet.showMessage(
                activity,
                ModLang.t(activity, "Yêu cầu bật Shizuku", "Shizuku Required"),
                ModLang.t(activity,
                        "Mức " + levelName + " tối ưu hóa toàn bộ thiết bị",
                        levelName + " mode optimizes the entire device"),
                ModLang.t(activity,
                        "Chế độ Trung bình và Chuyên sâu thực hiện tối ưu hóa toàn thiết bị (dọn cache toàn bộ ứng dụng, giải phóng RAM nền toàn máy, biên dịch ART toàn thiết bị và bảo trì bộ nhớ lưu trữ).\n\n"
                        + "Để sử dụng mức này, bạn BẮT BUỘC phải bật dịch vụ Shizuku và cấp quyền cho Antigravity Mod trước.\n\n"
                        + "Hoặc chọn mức 🟢 Cơ bản nếu chỉ muốn dọn dẹp nhanh trong ứng dụng không cần Shizuku.",
                        "Balanced and Deep modes perform full-device optimization (system-wide app cache trim, background RAM release, whole-device ART compilation, and storage maintenance).\n\n"
                        + "You MUST start Shizuku and authorize Antigravity Mod before running this mode.\n\n"
                        + "Alternatively, select 🟢 Basic for fast local app cleanup without Shizuku."),
                ModLang.t(activity, "Kết nối / Mở Shizuku", "Connect / Open Shizuku"),
                new Runnable() {
                    @Override
                    public void run() {
                        DeviceInfoDialog.showShizukuConnector(activity);
                    }
                });
    }

    private static void runOptimization(final MainActivity activity, final int mode, final ScanSnapshot before) {
        final String modeName = mode == MODE_BASIC
                ? ModLang.t(activity, "Cơ bản", "Basic")
                : (mode == MODE_MEDIUM ? ModLang.t(activity, "Trung bình (Toàn thiết bị)", "Balanced (Full Device)")
                        : ModLang.t(activity, "Chuyên sâu (Toàn thiết bị)", "Deep (Full Device)"));
        Toast.makeText(activity,
                ModLang.t(activity,
                        mode == MODE_DEEP
                                ? "Đang tối ưu Chuyên sâu toàn thiết bị (có thể mất 15–60 giây)..."
                                : "Đang tối ưu mức " + modeName + "...",
                        mode == MODE_DEEP
                                ? "Running Deep whole-device optimization (may take 15–60s)..."
                                : "Running " + modeName + " optimization..."),
                Toast.LENGTH_LONG).show();

        new Thread(new Runnable() {
            @Override
            public void run() {
                final File filesDir = activity.getFilesDir();
                final String myPkg = activity.getPackageName();

                // Re-verify Shizuku strictly before running Balanced or Deep
                if (mode >= MODE_MEDIUM) {
                    String liveShiz = DeviceInfoDialog.probeShizuku(filesDir);
                    if (!liveShiz.startsWith("Connected")) {
                        activity.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (!activity.isFinishing()) {
                                    showShizukuRequiredDialog(activity, mode);
                                }
                            }
                        });
                        return;
                    }
                }

                StringBuilder report = new StringBuilder();
                long freedBytes = 0;

                // --- LEVEL 1: BASIC (Local App) ---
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

                // --- LEVEL 2: BALANCED (Full Device via Shizuku) ---
                if (mode >= MODE_MEDIUM) {
                    DevServerHubDialog.stopActiveServer();
                    report.append("✅ Stopped idle Dev Server Hub processes\n");

                    String trimCmd = (mode == MODE_DEEP)
                            ? "pm trim-caches 999999999999"
                            : "pm trim-caches 4096M";
                    boolean okTrim = runRish(filesDir, trimCmd, 25);
                    report.append(okTrim ? "✅" : "⚠")
                            .append(mode == MODE_DEEP
                                    ? " Full-device cache trim (ALL apps, max)\n"
                                    : " Full-device cache trim (ALL apps, 4GB)\n");

                    boolean okKillAll = runRish(filesDir, "am kill-all", 15);
                    report.append(okKillAll ? "✅" : "⚠")
                            .append(" System-wide background RAM release (am kill-all)\n");

                    // Release background memory of all 3rd-party apps safely (never kills self or Shizuku)
                    String kill3rdCmd = "for p in $(pm list packages -3 | cut -d: -f2); do "
                            + "case \"$p\" in " + myPkg + "|moe.shizuku.privileged.api) continue ;; esac; "
                            + "am kill \"$p\" 2>/dev/null; done; true";
                    boolean ok3rd = runRish(filesDir, kill3rdCmd, 25);
                    report.append(ok3rd ? "✅" : "⚠")
                            .append(" Trimmed background processes of all 3rd-party apps\n");

                    // Android 14+ ART stale artifact cleanup (gracefully skipped on older Android)
                    boolean okArtClean = runRish(filesDir, "pm art cleanup 2>/dev/null || true", 20);
                    if (okArtClean) {
                        report.append("✅ System ART unused dex/profile cleanup\n");
                    }
                }

                // --- LEVEL 3: DEEP (Maximum Full-Device Performance via Shizuku) ---
                if (mode == MODE_DEEP) {
                    long fPkg = deleteChildren(new File(filesDir, "usr/var/cache"));
                    freedBytes += fPkg;
                    report.append("✅ Package manager cache: -").append(fmtMb(fPkg)).append("\n");

                    // Whole-device ART speed-profile compilation across ALL installed packages
                    boolean okArtAll = runRish(filesDir, "cmd package compile -m speed-profile -a", 90);
                    report.append(okArtAll ? "✅" : "⚠")
                            .append(" Full-device ART speed-profile optimization (ALL apps)\n");

                    // Storage fstrim / idle maintenance across device flash
                    boolean okFstrim = runRish(filesDir, "sm idle-maint run 2>/dev/null || true", 30);
                    report.append(okFstrim ? "✅" : "⚠")
                            .append(" Full-device storage maintenance (fstrim)\n");
                }

                try { Thread.sleep(500); } catch (InterruptedException ignored) {}
                final ScanSnapshot after = scanDevice(activity);
                final long ramDelta = after.ramAvailMb - before.ramAvailMb;
                final long storageDeltaMb = after.storageFreeMb - before.storageFreeMb;
                final long totalFreed = freedBytes;

                report.append("\n--- ").append(ModLang.t(activity, "KẾT QUẢ TOÀN THIẾT BỊ", "DEVICE RESULT")).append(" ---\n");
                report.append(String.format(Locale.US, "Health Score: %d → %d / 100\n", before.healthScore, after.healthScore));
                report.append(String.format(Locale.US, "RAM Free:     %d → %d MB (%s%d MB)\n",
                        before.ramAvailMb, after.ramAvailMb, ramDelta >= 0 ? "+" : "", ramDelta));
                report.append(String.format(Locale.US, "Storage Free: %s%d MB (%.1f GB free)\n",
                        storageDeltaMb >= 0 ? "+" : "", storageDeltaMb, after.storageFreeMb / 1024.0));
                report.append("App Freed:    ").append(fmtMb(totalFreed));

                final String finalReport = report.toString();
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        AgySheet.showMessage(activity,
                                ModLang.t(activity, "Hoàn tất Tối ưu hóa", "Optimization Complete"),
                                ModLang.t(activity,
                                        modeName + " • Điểm sức khỏe: " + after.healthScore + "/100",
                                        modeName + " • Health Score: " + after.healthScore + "/100"),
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

    /** API-24-compatible Shizuku command runner with strict timeout so optimization never hangs. */
    private static boolean runRish(File filesDir, String cmd, int timeoutSec) {
        Process p = null;
        try {
            File rish = new File(filesDir, "usr/bin/rish");
            if (!rish.exists()) return false;
            ProcessBuilder pb = new ProcessBuilder(rish.getAbsolutePath(), "-c", cmd);
            pb.redirectErrorStream(true);
            p = pb.start();
            final Process proc = p;
            Thread drainer = new Thread(new Runnable() {
                @Override
                public void run() {
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream()))) {
                        while (br.readLine() != null) {}
                    } catch (Exception ignored) {}
                }
            }, "agy-rish-drain");
            drainer.setDaemon(true);
            drainer.start();

            long deadline = System.currentTimeMillis() + (timeoutSec * 1000L);
            while (System.currentTimeMillis() < deadline) {
                try {
                    return p.exitValue() == 0;
                } catch (IllegalThreadStateException running) {
                    try { Thread.sleep(150); } catch (InterruptedException ie) { break; }
                }
            }
            p.destroy();
            return false;
        } catch (Exception e) {
            if (p != null) {
                try { p.destroy(); } catch (Exception ignored) {}
            }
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
