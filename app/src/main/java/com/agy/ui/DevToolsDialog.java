package com.agy.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.agy.BuildConfig;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * HyperOS Bottom Sheets for SSH Key Manager (ed25519), Global Rules Editor (AGENTS.md),
 * and Sanitized Diagnostics Bundle Exporter (.zip).
 */
public final class DevToolsDialog {

    private static final Pattern SECRET_RE = Pattern.compile(
            "(ghp_[A-Za-z0-9_]+|github_pat_[A-Za-z0-9_]+|Bearer\\s+[A-Za-z0-9._\\-]+|token\\s+[A-Za-z0-9._\\-]+)",
            Pattern.CASE_INSENSITIVE);

    private DevToolsDialog() {
    }

    /** 1. SSH Key Manager (~/.ssh/id_ed25519.pub). */
    public static void showSshKeyManager(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final File sshDir = new File(activity.getFilesDir(), ".ssh");
        final File pubFile = new File(sshDir, "id_ed25519.pub");
        final String pubKey = readTextFile(pubFile).trim();
        final boolean hasKey = !pubKey.isEmpty();

        AgySheet sheet = AgySheet.create(activity,
                ModLang.t(activity, "Quản lý khóa SSH (ed25519)", "SSH Key Manager (ed25519)"),
                hasKey ? "~/.ssh/id_ed25519.pub" : ModLang.t(activity, "Chưa tạo khóa SSH", "No SSH key yet"));
        int d = sheet.dp(1);

        TextView tv = new TextView(activity);
        tv.setText(hasKey ? pubKey : ModLang.t(activity,
                "Chưa có cặp khóa SSH ed25519.\nBấm 'Tạo khóa' để sinh khóa mới rồi dán Public Key lên GitHub → Settings → SSH Keys.",
                "No ed25519 SSH key found.\nTap 'Generate Key' to create one and paste the Public Key into GitHub → Settings → SSH Keys."));
        tv.setTextColor(hasKey ? Color.parseColor("#7DD3FC") : AgySheet.COLOR_TEXT);
        tv.setTypeface(hasKey ? Typeface.MONOSPACE : Typeface.DEFAULT);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTextIsSelectable(true);
        tv.setPadding(12 * d, 12 * d, 12 * d, 12 * d);
        tv.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        sheet.body().addView(tv);

        if (hasKey) {
            sheet.addSecondaryButton(activity, ModLang.t(activity, "Tạo lại", "Regenerate"), new Runnable() {
                public void run() { generateSshKey(activity, sshDir); }
            });
            sheet.addPrimaryButton(activity, ModLang.t(activity, "Copy Public Key", "Copy Public Key"), new Runnable() {
                public void run() {
                    try {
                        ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(ClipData.newPlainText("SSH Public Key", pubKey));
                            Toast.makeText(activity, "Copied SSH Public Key!", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception ignored) {}
                }
            });
        } else {
            sheet.addSecondaryButton(activity, ModLang.t(activity, "Đóng", "Close"), null);
            sheet.addPrimaryButton(activity, ModLang.t(activity, "Tạo khóa ed25519", "Generate ed25519 Key"), new Runnable() {
                public void run() { generateSshKey(activity, sshDir); }
            });
        }
        sheet.show();
    }

    private static void generateSshKey(final MainActivity activity, final File sshDir) {
        Toast.makeText(activity, ModLang.t(activity, "Đang tạo khóa SSH...", "Generating SSH key..."), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String err = null;
                try {
                    sshDir.mkdirs();
                    File priv = new File(sshDir, "id_ed25519");
                    File pub = new File(sshDir, "id_ed25519.pub");
                    if (priv.exists()) priv.delete();
                    if (pub.exists()) pub.delete();
                    File prefix = new File(activity.getFilesDir(), "usr");
                    File keygen = new File(prefix, "bin/ssh-keygen");
                    if (!keygen.exists()) {
                        err = ModLang.t(activity,
                                "Chưa cài gói `openssh`. Hãy mở Kho gói (pkg Store) và cài `openssh` trước!",
                                "`openssh` is not installed yet. Open Dev Package Store (pkg) and install `openssh` first!");
                    } else {
                        ProcessBuilder pb = new ProcessBuilder(
                                keygen.getAbsolutePath(), "-t", "ed25519", "-N", "",
                                "-C", "antigravity-mod@android", "-f", priv.getAbsolutePath());
                        pb.environment().put("HOME", activity.getFilesDir().getAbsolutePath());
                        pb.environment().put("PREFIX", prefix.getAbsolutePath());
                        pb.environment().put("LD_LIBRARY_PATH", new File(prefix, "lib").getAbsolutePath());
                        pb.redirectErrorStream(true);
                        Process p = pb.start();
                        int code = p.waitFor();
                        if (code != 0) err = "ssh-keygen exited with code " + code;
                    }
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final String finalErr = err;
                activity.runOnUiThread(new Runnable() {
                    public void run() {
                        if (finalErr != null) {
                            AgySheet.showMessage(activity, "SSH Key", "Notice", finalErr, null, null);
                        } else {
                            showSshKeyManager(activity);
                        }
                    }
                });
            }
        }, "agy-ssh-gen").start();
    }

    /** 2. Global Rules Editor (~/.gemini/config/AGENTS.md). */
    public static void showGlobalRulesEditor(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final File rulesFile = new File(activity.getFilesDir(), ".gemini/config/AGENTS.md");
        AgySheet sheet = AgySheet.create(activity,
                ModLang.t(activity, "Luật Toàn cục (AGENTS.md)", "Global Rules (AGENTS.md)"),
                "~/.gemini/config/AGENTS.md");
        int d = sheet.dp(1);

        final EditText editor = new EditText(activity);
        editor.setText(readTextFile(rulesFile));
        editor.setHint(ModLang.t(activity, "Nhập các quy tắc chung cho AI...", "Enter global rules for AI..."));
        editor.setTextColor(AgySheet.COLOR_TEXT);
        editor.setHintTextColor(AgySheet.COLOR_MUTED);
        editor.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        editor.setSingleLine(false);
        editor.setMinLines(6);
        editor.setPadding(12 * d, 10 * d, 12 * d, 10 * d);
        editor.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));

        // Quick rule template chips
        HorizontalScrollView scroll = new HorizontalScrollView(activity);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        String[][] templates = new String[][]{
                {"+ Tiếng Việt", "- Luôn trả lời ngắn gọn, rõ ràng bằng Tiếng Việt."},
                {"+ Tự chạy test", "- Luôn chạy unit test và kiểm tra cú pháp trước khi báo hoàn thành."},
                {"+ Code gọn", "- Giữ mã nguồn sạch, tối giản, không tạo file thừa."}
        };
        for (final String[] tpl : templates) {
            TextView chip = new TextView(activity);
            chip.setText(tpl[0]);
            chip.setTextColor(Color.parseColor("#7DD3FC"));
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            chip.setPadding(10 * d, 6 * d, 10 * d, 6 * d);
            chip.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.rightMargin = 6 * d;
            chip.setLayoutParams(clp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    String cur = editor.getText().toString();
                    editor.setText(cur.isEmpty() ? tpl[1] : (cur.trim() + "\n" + tpl[1]));
                }
            });
            row.addView(chip);
        }
        scroll.addView(row);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.bottomMargin = 8 * d;
        scroll.setLayoutParams(slp);
        sheet.body().addView(scroll);
        sheet.body().addView(editor);

        sheet.addSecondaryButton(activity, ModLang.t(activity, "Hủy", "Cancel"), null);
        sheet.addPrimaryButton(activity, ModLang.t(activity, "Lưu AGENTS.md", "Save AGENTS.md"), new Runnable() {
            public void run() {
                try {
                    File parent = rulesFile.getParentFile();
                    if (parent != null) parent.mkdirs();
                    try (FileOutputStream fos = new FileOutputStream(rulesFile)) {
                        fos.write((editor.getText().toString() + "\n").getBytes("UTF-8"));
                    }
                    Toast.makeText(activity, ModLang.t(activity, "Đã lưu AGENTS.md!", "Saved AGENTS.md!"), Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(activity, "Save failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
        sheet.show();
    }

    /** 3. Sanitized Diagnostics Bundle Exporter (.zip). */
    public static void exportDiagnosticsZip(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        Toast.makeText(activity, ModLang.t(activity, "Đang tạo gói chẩn đoán (.zip)...", "Exporting diagnostics (.zip)..."), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String msg;
                try {
                    File outDir = new File("/storage/emulated/0/Documents");
                    outDir.mkdirs();
                    String ts = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
                    File zipFile = new File(outDir, "agy_diagnostics_" + ts + ".zip");
                    try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipFile))) {
                        String sysInfo = "App: " + BuildConfig.APPLICATION_ID + " v" + BuildConfig.APP_VERSION_NAME
                                + " (code " + BuildConfig.APP_VERSION_CODE + ")\n"
                                + "Core: " + BuildConfig.CORE_VERSION + "\n"
                                + "Device: " + Build.MANUFACTURER + " " + Build.MODEL + " (" + Build.DEVICE + ")\n"
                                + "Android: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
                                + "Shizuku: " + DeviceInfoDialog.probeShizuku(activity.getFilesDir()) + "\n";
                        zos.putNextEntry(new ZipEntry("device_info.txt"));
                        zos.write(sysInfo.getBytes("UTF-8"));
                        zos.closeEntry();

                        File coreLog = new File(activity.getFilesDir(), "logs/core.log");
                        String sanitized = SECRET_RE.matcher(readTextFile(coreLog)).replaceAll("[REDACTED]");
                        zos.putNextEntry(new ZipEntry("core_sanitized.log"));
                        zos.write(sanitized.getBytes("UTF-8"));
                        zos.closeEntry();
                    }
                    msg = ModLang.t(activity,
                            "Đã xuất gói chẩn đoán (đã lọc bỏ token nhạy cảm):\n" + zipFile.getAbsolutePath(),
                            "Exported sanitized diagnostics bundle:\n" + zipFile.getAbsolutePath());
                } catch (Exception e) {
                    msg = "Export failed: " + e.getMessage();
                }
                final String finalMsg = msg;
                activity.runOnUiThread(new Runnable() {
                    public void run() {
                        AgySheet.showMessage(activity,
                                ModLang.t(activity, "Gói chẩn đoán (.zip)", "Diagnostics Bundle"),
                                null, finalMsg, null, null);
                    }
                });
            }
        }, "agy-diag-zip").start();
    }

    private static String readTextFile(File f) {
        if (f == null || !f.isFile()) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"))) {
            String l;
            int lines = 0;
            while ((l = br.readLine()) != null && lines < 500) {
                sb.append(l).append('\n');
                lines++;
            }
        } catch (Exception ignored) {
        }
        return sb.toString();
    }
}
