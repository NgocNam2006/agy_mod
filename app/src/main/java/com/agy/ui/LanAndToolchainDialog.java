package com.agy.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Environment;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;

/**
 * v4.4 Mobile IDE & LAN Suite:
 * 7. Wi-Fi File Share Server + Scannable QR Code (port 8765)
 * 8. Toolchain & Package Manager UI (pkg / python / node / git / ffmpeg / agy-fix-paths)
 * 9. Smart Storage Analyzer (Top heaviest folders with visual percentage bars)
 */
public final class LanAndToolchainDialog {

    private static volatile Process shareServerProc = null;
    private static volatile String shareServerDir = null;
    private static final int SHARE_PORT = 8765;

    private LanAndToolchainDialog() {
    }

    public static void stopShareServer() {
        Process p = shareServerProc;
        shareServerProc = null;
        shareServerDir = null;
        if (p != null) {
            try { p.destroy(); } catch (Exception ignored) {}
        }
    }

    // ==================== 7. WI-FI FILE SHARE SERVER + QR ====================

    public static void showWifiFileShare(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        if (shareServerProc != null && isAliveCompat(shareServerProc)) {
            showRunningShareSheet(activity);
            return;
        }
        final List<File> dirs = new ArrayList<>();
        File ext = Environment.getExternalStorageDirectory();
        dirs.add(new File(ext, "Documents"));
        dirs.add(new File(ext, "Download"));
        File docs = new File(ext, "Documents");
        if (docs.isDirectory()) {
            File[] children = docs.listFiles();
            if (children != null) {
                for (File c : children) {
                    if (c.isDirectory() && !c.getName().startsWith(".")) dirs.add(c);
                    if (dirs.size() >= 12) break;
                }
            }
        }
        String[] labels = new String[dirs.size()];
        for (int i = 0; i < dirs.size(); i++) {
            labels[i] = "📁 " + dirs.get(i).getName() + " (" + dirs.get(i).getAbsolutePath() + ")";
        }
        AgySheet.showActionList(activity,
                ModLang.t(activity, "Chia sẻ File qua Wi-Fi (+ Mã QR)", "Wi-Fi File Share Server (+ QR)"),
                ModLang.t(activity, "Chọn thư mục muốn chia sẻ cho PC / điện thoại cùng Wi-Fi", "Pick a folder to share over local Wi-Fi"),
                labels, null,
                new AgySheet.OnIndexClick() {
                    @Override
                    public void onClick(int which) {
                        startShareServer(activity, dirs.get(which));
                    }
                });
    }

    private static void startShareServer(final MainActivity activity, final File dir) {
        stopShareServer();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    File py = new File(activity.getFilesDir(), "usr/bin/python3");
                    if (!py.exists()) py = new File(activity.getFilesDir(), "usr/bin/python");
                    ProcessBuilder pb = new ProcessBuilder(
                            py.getAbsolutePath(), "-m", "http.server", String.valueOf(SHARE_PORT), "--bind", "0.0.0.0");
                    pb.directory(dir);
                    pb.environment().put("HOME", activity.getFilesDir().getAbsolutePath());
                    pb.environment().put("PREFIX", new File(activity.getFilesDir(), "usr").getAbsolutePath());
                    pb.redirectErrorStream(true);
                    shareServerProc = pb.start();
                    shareServerDir = dir.getAbsolutePath();
                    Thread.sleep(450);
                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!activity.isFinishing()) showRunningShareSheet(activity);
                        }
                    });
                } catch (final Exception e) {
                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(activity, "Lỗi bật server: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }, "agy-wifi-share").start();
    }

    private static void showRunningShareSheet(final MainActivity activity) {
        String ip = getLocalWifiIp();
        final String url = "http://" + ip + ":" + SHARE_PORT + "/";
        AgySheet sheet = AgySheet.create(activity,
                ModLang.t(activity, "Wi-Fi File Share Đang Chạy", "Wi-Fi File Share Running"),
                shareServerDir == null ? "" : shareServerDir);
        int d = sheet.dp(1);

        TextView urlView = new TextView(activity);
        urlView.setText(url);
        urlView.setTextColor(Color.parseColor("#4ADE80"));
        urlView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        urlView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        urlView.setGravity(Gravity.CENTER);
        urlView.setPadding(12 * d, 10 * d, 12 * d, 10 * d);
        urlView.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, Color.parseColor("#22C55E")));
        sheet.body().addView(urlView);

        try {
            Bitmap qr = MiniQrEncoder.encodeToBitmap(url, 210 * d);
            if (qr != null) {
                ImageView iv = new ImageView(activity);
                iv.setImageBitmap(qr);
                LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(210 * d, 210 * d);
                qlp.gravity = Gravity.CENTER_HORIZONTAL;
                qlp.topMargin = 12 * d;
                qlp.bottomMargin = 8 * d;
                iv.setLayoutParams(qlp);
                sheet.body().addView(iv);
            }
        } catch (Exception ignored) {}

        TextView hint = new TextView(activity);
        hint.setText(ModLang.t(activity,
                "Quét mã QR hoặc mở địa chỉ trên bằng trình duyệt PC/điện thoại cùng mạng Wi-Fi để tải file.",
                "Scan the QR code or open this URL on any PC/phone on the same Wi-Fi network."));
        hint.setTextColor(AgySheet.COLOR_MUTED);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        hint.setGravity(Gravity.CENTER);
        sheet.body().addView(hint);

        sheet.addSecondaryButton(activity, ModLang.t(activity, "Copy URL", "Copy URL"), new Runnable() {
            @Override
            public void run() {
                ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("share_url", url));
                Toast.makeText(activity, "Copied: " + url, Toast.LENGTH_SHORT).show();
            }
        });
        sheet.addDangerButton(activity, ModLang.t(activity, "Dừng Chia sẻ", "Stop Share Server"), new Runnable() {
            @Override
            public void run() {
                stopShareServer();
                Toast.makeText(activity, ModLang.t(activity, "Đã dừng Wi-Fi File Share", "Stopped share server"), Toast.LENGTH_SHORT).show();
            }
        });
        sheet.show();
    }

    // ==================== 8. TOOLCHAIN & PACKAGE MANAGER UI ====================

    public static void showToolchainManager(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        Toast.makeText(activity, ModLang.t(activity, "Đang kiểm tra Toolchain...", "Inspecting toolchain..."), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                File filesDir = activity.getFilesDir();
                String[] bins = new String[]{"python", "node", "npm", "git", "ffmpeg", "sqlite3"};
                final StringBuilder report = new StringBuilder();
                for (String b : bins) {
                    File f = new File(filesDir, "usr/bin/" + b);
                    if (f.exists()) {
                        String ver = runShellShort(filesDir, b + " --version 2>&1 | head -n 1");
                        report.append("✅ ").append(b).append(": ").append(ver.isEmpty() ? "installed" : ver).append("\n");
                    } else {
                        report.append("⚪ ").append(b).append(": not installed\n");
                    }
                }
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        AgySheet sheet = AgySheet.create(activity,
                                ModLang.t(activity, "Quản lý Toolchain & Gói (pkg)", "Toolchain & Package Manager"),
                                ModLang.t(activity, "Môi trường Linux ARM64 ($PREFIX/bin)", "Linux ARM64 Userspace ($PREFIX/bin)"));
                        int d = sheet.dp(1);
                        TextView tv = new TextView(activity);
                        tv.setText(report.toString().trim());
                        tv.setTextColor(AgySheet.COLOR_TEXT);
                        tv.setTypeface(Typeface.MONOSPACE);
                        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                        tv.setLineSpacing(3 * d, 1.15f);
                        tv.setPadding(11 * d, 10 * d, 11 * d, 10 * d);
                        tv.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
                        sheet.body().addView(tv);

                        sheet.addSecondaryButton(activity, "agy-fix-paths", new Runnable() {
                            @Override
                            public void run() {
                                runPkgAction(activity, "agy-fix-paths", "Đang sửa shebang pip/npm...");
                            }
                        });
                        sheet.addPrimaryButton(activity, ModLang.t(activity, "Cài / Cập nhật gói", "Install / Update"), new Runnable() {
                            @Override
                            public void run() {
                                String[] opts = new String[]{
                                        "🔄 pkg update (Cập nhật danh sách gói)",
                                        "🐍 Cài Python (pkg install python)",
                                        "🟢 Cài Node.js (pkg install nodejs)",
                                        "📦 Cài Git (pkg install git)",
                                        "🎬 Cài FFmpeg (pkg install ffmpeg)",
                                        "🗄 Cài SQLite (pkg install sqlite)"
                                };
                                final String[] cmds = new String[]{
                                        "pkg update", "pkg install python", "pkg install nodejs",
                                        "pkg install git", "pkg install ffmpeg", "pkg install sqlite"
                                };
                                AgySheet.showActionList(activity, "pkg Quick Actions", "Native ARM64 Package Manager",
                                        opts, null, new AgySheet.OnIndexClick() {
                                            @Override
                                            public void onClick(int which) {
                                                runPkgAction(activity, cmds[which], "Đang chạy: " + cmds[which] + "...");
                                            }
                                        });
                            }
                        });
                        sheet.show();
                    }
                });
            }
        }, "agy-toolchain").start();
    }

    private static void runPkgAction(final MainActivity activity, final String cmd, String toastMsg) {
        Toast.makeText(activity, toastMsg, Toast.LENGTH_LONG).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String out = runShellShort(activity.getFilesDir(), cmd + " 2>&1 | tail -n 35");
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!activity.isFinishing()) {
                            AgySheet.showMessage(activity, cmd, "Output",
                                    out.isEmpty() ? "Completed!" : out,
                                    ModLang.t(activity, "Kiểm tra lại", "Refresh"),
                                    new Runnable() { public void run() { showToolchainManager(activity); } });
                        }
                    }
                });
            }
        }, "agy-pkg-act").start();
    }

    // ==================== 9. SMART STORAGE ANALYZER ====================

    private static final class DirEntry {
        String label, path;
        long bytes;
        DirEntry(String l, String p, long b) { label = l; path = p; bytes = b; }
    }

    public static void showStorageAnalyzer(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        Toast.makeText(activity, ModLang.t(activity, "Đang phân tích bộ nhớ...", "Analyzing storage usage..."), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                File home = activity.getFilesDir();
                List<DirEntry> entries = new ArrayList<>();
                addEntry(entries, "Linux Userspace (usr/)", new File(home, "usr"));
                addEntry(entries, "AI Brain & Artifacts (.gemini/antigravity-app/brain)", new File(home, ".gemini/antigravity-app/brain"));
                addEntry(entries, "Scratch Workspaces (.gemini/antigravity-app/scratch)", new File(home, ".gemini/antigravity-app/scratch"));
                addEntry(entries, "App Runtime (runtime/)", new File(home, "runtime"));
                addEntry(entries, "App Cache (cache/)", activity.getCacheDir());
                addEntry(entries, "Core Logs (logs/)", new File(home, "logs"));
                addEntry(entries, "Temp Files (.gemini/tmp)", new File(home, ".gemini/tmp"));

                File docs = new File(Environment.getExternalStorageDirectory(), "Documents");
                if (docs.isDirectory()) {
                    File[] children = docs.listFiles();
                    if (children != null) {
                        for (File c : children) {
                            if (c.isDirectory() && !c.getName().startsWith(".")) {
                                addEntry(entries, "Documents/" + c.getName(), c);
                            }
                        }
                    }
                }
                Collections.sort(entries, new Comparator<DirEntry>() {
                    @Override
                    public int compare(DirEntry a, DirEntry b) { return Long.compare(b.bytes, a.bytes); }
                });
                long total = 0;
                for (DirEntry e : entries) total += e.bytes;
                final long fTotal = Math.max(1L, total);
                final List<DirEntry> top = entries.size() > 12 ? entries.subList(0, 12) : entries;

                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        StringBuilder sb = new StringBuilder();
                        for (DirEntry e : top) {
                            int pct = (int) Math.min(100, (e.bytes * 100L) / fTotal);
                            int blocks = Math.max(1, pct / 10);
                            StringBuilder bar = new StringBuilder();
                            for (int i = 0; i < blocks; i++) bar.append("█");
                            for (int i = blocks; i < 10; i++) bar.append("░");
                            sb.append(String.format(Locale.US, "%s %3d%%  %6.1f MB  %s\n",
                                    bar.toString(), pct, e.bytes / (1024.0 * 1024.0), e.label));
                        }
                        AgySheet.showMessage(activity,
                                ModLang.t(activity, "Phân tích Bộ nhớ Chi tiết", "Smart Storage Analyzer"),
                                String.format(Locale.US, "Total scanned: %.1f MB", fTotal / (1024.0 * 1024.0)),
                                sb.toString().trim(),
                                ModLang.t(activity, "Mở Trình Tối ưu hóa", "Open Optimizer"),
                                new Runnable() { public void run() { DeviceOptimizerDialog.show(activity); } });
                    }
                });
            }
        }, "agy-storage-scan").start();
    }

    private static void addEntry(List<DirEntry> list, String label, File dir) {
        if (dir != null && dir.exists()) {
            long sz = calcSize(dir, 0);
            if (sz > 0) list.add(new DirEntry(label, dir.getAbsolutePath(), sz));
        }
    }

    private static long calcSize(File f, int depth) {
        if (f == null || !f.exists() || depth > 8) return 0;
        if (f.isFile()) return f.length();
        long sum = 0;
        File[] list = f.listFiles();
        if (list != null) {
            for (File c : list) sum += calcSize(c, depth + 1);
        }
        return sum;
    }

    public static String getLocalWifiIp() {
        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            while (ifaces != null && ifaces.hasMoreElements()) {
                NetworkInterface ni = ifaces.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {}
        return "127.0.0.1";
    }

    private static boolean isAliveCompat(Process p) {
        try {
            p.exitValue();
            return false;
        } catch (IllegalThreadStateException e) {
            return true;
        }
    }

    private static String runShellShort(File filesDir, String shellCmd) {
        try {
            File bash = new File(filesDir, "usr/bin/bash");
            ProcessBuilder pb = new ProcessBuilder(bash.exists() ? bash.getAbsolutePath() : "/system/bin/sh", "-c", shellCmd);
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
            return "";
        }
    }
}
