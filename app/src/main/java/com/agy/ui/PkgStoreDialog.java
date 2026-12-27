package com.agy.ui;

import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * HyperOS Bottom Sheet Termux `pkg` Quick Store: 1-tap install common dev toolchains.
 */
public final class PkgStoreDialog {

    private static final String[][] PACKAGES = new String[][]{
            {"nodejs", "node", "Node.js & npm — JavaScript/TypeScript runtime"},
            {"python", "python3", "Python 3 & pip — Scripting, AI & backend"},
            {"git", "git", "Git — Version control"},
            {"gh", "gh", "GitHub CLI — PRs, Releases & Actions"},
            {"clang", "clang", "Clang C/C++ Compiler — Native ARM64 builds"},
            {"golang", "go", "Go (Golang) — Fast compiled services"},
            {"php", "php", "PHP 8 — Web & Laravel runtime"},
            {"rust", "rustc", "Rust & Cargo — Systems programming"},
            {"openssh", "ssh-keygen", "OpenSSH — SSH keys & remote git"},
            {"ffmpeg", "ffmpeg", "FFmpeg — Audio/Video processing"},
            {"jq", "jq", "jq — Fast JSON CLI processor"},
            {"ripgrep", "rg", "ripgrep — Ultra-fast code search"}
    };

    private PkgStoreDialog() {
    }

    public static void show(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        File binDir = new File(activity.getFilesDir(), "usr/bin");
        final int n = PACKAGES.length;
        final String[] labels = new String[n];
        final boolean[] checked = new boolean[n];
        for (int i = 0; i < n; i++) {
            boolean inst = new File(binDir, PACKAGES[i][1]).exists();
            labels[i] = PACKAGES[i][0] + (inst ? "  ✓" : "") + "\n" + PACKAGES[i][2];
            checked[i] = false;
        }

        AgySheet.showMultiChoice(activity,
                ModLang.t(activity, "Kho gói công cụ (pkg Store)", "Dev Package Store (pkg)"),
                ModLang.t(activity, "Chọn các công cụ cần cài đặt 1 chạm", "Select toolchains to install in 1 tap"),
                labels, checked,
                ModLang.t(activity, "Cài đặt đã chọn", "Install Selected"), false,
                ModLang.t(activity, "Đóng", "Close"), null,
                new AgySheet.OnMultiConfirm() {
                    @Override
                    public void onConfirm(boolean[] sel) {
                        List<String> chosen = new ArrayList<String>();
                        for (int i = 0; i < n; i++) if (sel[i]) chosen.add(PACKAGES[i][0]);
                        if (chosen.isEmpty()) {
                            Toast.makeText(activity, ModLang.t(activity, "Chưa chọn gói nào", "No packages selected"), Toast.LENGTH_SHORT).show();
                            return;
                        }
                        runPkgInstall(activity, chosen);
                    }
                });
    }

    private static void runPkgInstall(final MainActivity activity, final List<String> pkgs) {
        StringBuilder joined = new StringBuilder();
        for (String p : pkgs) {
            if (joined.length() > 0) joined.append(' ');
            joined.append(p);
        }
        final String pkgList = joined.toString();
        final AgySheet sheet = AgySheet.create(activity,
                ModLang.t(activity, "Đang cài đặt gói...", "Installing Packages..."),
                "pkg install " + pkgList);
        int d = sheet.dp(1);

        final TextView logView = new TextView(activity);
        logView.setText("$ pkg install " + pkgList + "\nStarting...");
        logView.setTextColor(Color.parseColor("#A7F3D0"));
        logView.setTypeface(Typeface.MONOSPACE);
        logView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        logView.setMinLines(8);
        logView.setPadding(12 * d, 10 * d, 12 * d, 10 * d);
        logView.setBackground(AgySheet.cardBg(activity, Color.parseColor("#090D16"), AgySheet.COLOR_BORDER));
        sheet.body().addView(logView);
        sheet.addPrimaryButton(activity, ModLang.t(activity, "Đóng", "Close"), null);
        sheet.show();

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    File filesDir = activity.getFilesDir();
                    File prefix = new File(filesDir, "usr");
                    File bash = new File(prefix, "bin/bash");
                    String shell = bash.exists() ? bash.getAbsolutePath() : "/system/bin/sh";
                    ProcessBuilder pb = new ProcessBuilder(shell, "-c", "pkg install " + pkgList);
                    pb.directory(filesDir);
                    pb.environment().put("HOME", filesDir.getAbsolutePath());
                    pb.environment().put("PREFIX", prefix.getAbsolutePath());
                    pb.environment().put("PATH", new File(prefix, "bin").getAbsolutePath() + ":/system/bin");
                    pb.environment().put("LD_LIBRARY_PATH", new File(prefix, "lib").getAbsolutePath());
                    pb.redirectErrorStream(true);
                    Process p = pb.start();
                    final StringBuilder sb = new StringBuilder("$ pkg install " + pkgList + "\n");
                    BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line).append('\n');
                        final String snap = sb.length() > 4000 ? sb.substring(sb.length() - 4000) : sb.toString();
                        activity.runOnUiThread(new Runnable() {
                            public void run() { logView.setText(snap); }
                        });
                    }
                    br.close();
                    int code = p.waitFor();
                    sb.append(code == 0 ? "\n[OK] Installation finished!" : "\n[EXIT " + code + "]");
                    final String fin = sb.toString();
                    activity.runOnUiThread(new Runnable() {
                        public void run() { logView.setText(fin); }
                    });
                } catch (final Exception e) {
                    activity.runOnUiThread(new Runnable() {
                        public void run() { logView.setText("Error: " + e.getMessage()); }
                    });
                }
            }
        }, "agy-pkg-install").start();
    }
}
