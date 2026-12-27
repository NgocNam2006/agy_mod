package com.agy.ui;

import android.app.ActivityManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.text.InputType;
import android.util.TypedValue;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.agy.BuildConfig;
import com.agy.core.CoreRuntimeState;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Arrays;

/**
 * HyperOS Bottom Sheet dialogs for Device Info, Shizuku Connector,
 * and Conditional GitHub Personal Access Token Manager.
 */
public final class DeviceInfoDialog {

    private static final String SHIZUKU_PKG = "moe.shizuku.privileged.api";

    private DeviceInfoDialog() {
    }

    public static boolean isGitHubSkillInstalled(Context context) {
        if (context == null) return false;
        File filesDir = context.getFilesDir();
        if (new File(filesDir, ".gemini/config/skills/github-workflow/SKILL.md").isFile()) {
            return true;
        }
        File[] roots = new File[]{
                new File(filesDir, ".gemini/config/skills"),
                new File(filesDir, ".gemini/config/plugins")
        };
        for (File root : roots) {
            File[] entries = root.listFiles();
            if (entries == null) continue;
            for (File f : entries) {
                if (f.getName().toLowerCase().contains("github")) {
                    return true;
                }
            }
        }
        return false;
    }

    public static void showGitHubTokenSheet(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final File tokenFile = new File(activity.getFilesDir(), ".gemini/config/github_token");
        final File profileFile = new File(activity.getFilesDir(), "usr/etc/profile.d/15-github-token.sh");
        String existing = readSingleLine(tokenFile);
        String masked = existing.length() > 10
                ? (existing.substring(0, 6) + "••••••••" + existing.substring(existing.length() - 4))
                : (existing.isEmpty() ? "Not configured" : "Saved");

        final AgySheet sheet = AgySheet.create(activity,
                "GitHub Access Token",
                "Status: " + masked);
        int d = sheet.dp(1);

        TextView desc = new TextView(activity);
        desc.setText("Saved securely to ~/.gemini/config/github_token and exported as $GITHUB_TOKEN & $GH_TOKEN so all projects and skills can use it automatically.");
        desc.setTextColor(AgySheet.COLOR_MUTED);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        desc.setPadding(0, 0, 0, 10 * d);
        sheet.body().addView(desc);

        final EditText input = new EditText(activity);
        input.setHint("ghp_... or github_pat_...");
        input.setText(existing);
        input.setTextColor(AgySheet.COLOR_TEXT);
        input.setHintTextColor(AgySheet.COLOR_MUTED);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setPadding(12 * d, 11 * d, 12 * d, 11 * d);
        input.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        sheet.body().addView(input);

        sheet.addSecondaryButton(activity, "Clear", new Runnable() {
            @Override
            public void run() {
                if (tokenFile.exists()) tokenFile.delete();
                if (profileFile.exists()) profileFile.delete();
                Toast.makeText(activity, "Cleared GitHub Access Token", Toast.LENGTH_SHORT).show();
            }
        });
        sheet.addSecondaryButton(activity, "Test", new Runnable() {
            @Override
            public void run() {
                String tok = input.getText().toString().trim();
                if (tok.isEmpty()) {
                    Toast.makeText(activity, "Enter a token first", Toast.LENGTH_SHORT).show();
                    return;
                }
                testGitHubToken(activity, tok);
            }
        });
        sheet.addPrimaryButton(activity, "Save Token", new Runnable() {
            @Override
            public void run() {
                String tok = input.getText().toString().trim();
                if (tok.isEmpty()) {
                    Toast.makeText(activity, "Token cannot be empty", Toast.LENGTH_SHORT).show();
                    return;
                }
                try {
                    File p1 = tokenFile.getParentFile();
                    if (p1 != null) p1.mkdirs();
                    try (FileOutputStream fos = new FileOutputStream(tokenFile)) {
                        fos.write((tok + "\n").getBytes("UTF-8"));
                    }
                    tokenFile.setReadable(false, false);
                    tokenFile.setReadable(true, true);

                    File p2 = profileFile.getParentFile();
                    if (p2 != null) p2.mkdirs();
                    String safeTok = tok.replace("'", "'\"'\"'");
                    String sh = "# Auto-generated by Antigravity Mod\n"
                            + "export GITHUB_TOKEN='" + safeTok + "'\n"
                            + "export GH_TOKEN='" + safeTok + "'\n";
                    try (FileOutputStream fos = new FileOutputStream(profileFile)) {
                        fos.write(sh.getBytes("UTF-8"));
                    }
                    profileFile.setReadable(false, false);
                    profileFile.setReadable(true, true);

                    Toast.makeText(activity, "Saved GitHub token ($GITHUB_TOKEN & ~/.gemini/config/github_token)",
                            Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    Toast.makeText(activity, "Save failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
        sheet.show();
    }

    private static void testGitHubToken(final MainActivity activity, final String token) {
        Toast.makeText(activity, "Testing GitHub token...", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                try {
                    conn = (HttpURLConnection) new URL("https://api.github.com/user").openConnection();
                    conn.setConnectTimeout(7000);
                    conn.setReadTimeout(7000);
                    conn.setRequestProperty("Authorization", "token " + token);
                    conn.setRequestProperty("Accept", "application/vnd.github+json");
                    conn.setRequestProperty("User-Agent", "AntigravityMod/" + BuildConfig.APP_VERSION_NAME);
                    int code = conn.getResponseCode();
                    if (code == 200) {
                        StringBuilder sb = new StringBuilder();
                        try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                            String l;
                            while ((l = br.readLine()) != null) sb.append(l);
                        }
                        JSONObject user = new JSONObject(sb.toString());
                        final String login = user.optString("login", "unknown");
                        final String scopes = conn.getHeaderField("X-OAuth-Scopes");
                        activity.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                AgySheet.showMessage(activity, "GitHub Token Valid", "@" + login,
                                        "Authenticated as @" + login
                                                + (scopes != null && !scopes.isEmpty() ? "\nScopes: " + scopes : ""),
                                        null, null);
                            }
                        });
                    } else {
                        final int c = code;
                        activity.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                AgySheet.showMessage(activity, "GitHub Token Invalid", "HTTP " + c,
                                        "GitHub rejected this token (HTTP " + c + "). Please check permissions or expiry.",
                                        null, null);
                            }
                        });
                    }
                } catch (final Exception e) {
                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            AgySheet.showMessage(activity, "Test Failed", null, e.getMessage(), null, null);
                        }
                    });
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
        }, "agy-gh-test").start();
    }

    public static void show(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String shizuku = probeShizuku(activity.getFilesDir());
                ActivityManager am = (ActivityManager) activity.getSystemService(Context.ACTIVITY_SERVICE);
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                if (am != null) am.getMemoryInfo(mi);
                long totalRamMb = mi.totalMem / (1024 * 1024);
                long availRamMb = mi.availMem / (1024 * 1024);

                StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
                long availStorageGb = stat.getAvailableBytes() / (1024L * 1024L * 1024L);
                long totalStorageGb = stat.getTotalBytes() / (1024L * 1024L * 1024L);

                final String[][] rows = new String[][]{
                        {"Device", Build.MANUFACTURER + " " + Build.MODEL + " (" + Build.DEVICE + ")"},
                        {"Hardware / SoC", Build.HARDWARE + " / " + Build.BOARD},
                        {"Android OS", "Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")"},
                        {"CPU & ABIs", Runtime.getRuntime().availableProcessors() + " cores  •  " + Arrays.toString(Build.SUPPORTED_ABIS)},
                        {"Memory (RAM)", availRamMb + " MB free / " + totalRamMb + " MB total"},
                        {"Storage", availStorageGb + " GB free / " + totalStorageGb + " GB total"},
                        {"App Version", "v" + BuildConfig.APP_VERSION_NAME + " (code " + BuildConfig.APP_VERSION_CODE + ")"},
                        {"Package & Port", BuildConfig.APPLICATION_ID + "  •  :" + BuildConfig.PORT},
                        {"Core Engine", "language_server " + BuildConfig.CORE_VERSION + " (" + (CoreRuntimeState.serverUrl != null ? "Running" : "Starting") + ")"},
                        {"Shizuku (rish)", shizuku}
                };

                final StringBuilder plain = new StringBuilder("=== Antigravity Mod Device Info ===\n");
                for (String[] row : rows) {
                    plain.append(row[0]).append(": ").append(row[1]).append('\n');
                }

                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        AgySheet sheet = AgySheet.create(activity,
                                "Device & Runtime Info",
                                Build.MANUFACTURER + " " + Build.MODEL + " • Android " + Build.VERSION.RELEASE);
                        int d = sheet.dp(1);
                        for (String[] row : rows) {
                            LinearLayout card = new LinearLayout(activity);
                            card.setOrientation(LinearLayout.VERTICAL);
                            card.setPadding(12 * d, 9 * d, 12 * d, 9 * d);
                            card.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
                            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                            clp.bottomMargin = 6 * d;
                            card.setLayoutParams(clp);

                            TextView k = new TextView(activity);
                            k.setText(row[0]);
                            k.setTextColor(AgySheet.COLOR_MUTED);
                            k.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
                            card.addView(k);

                            TextView v = new TextView(activity);
                            v.setText(row[1]);
                            v.setTextColor(AgySheet.COLOR_TEXT);
                            v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                            v.setTypeface(null, Typeface.BOLD);
                            v.setPadding(0, 2 * d, 0, 0);
                            card.addView(v);
                            sheet.body().addView(card);
                        }
                        sheet.addSecondaryButton(activity, "Close", null);
                        sheet.addPrimaryButton(activity, "Copy Info", new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                                    if (cm != null) {
                                        cm.setPrimaryClip(ClipData.newPlainText("Device Info", plain.toString()));
                                        Toast.makeText(activity, "Copied device info", Toast.LENGTH_SHORT).show();
                                    }
                                } catch (Exception ignored) {}
                            }
                        });
                        sheet.show();
                    }
                });
            }
        }, "agy-device-info").start();
    }

    public static void showShizukuConnector(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        Toast.makeText(activity, "Checking Shizuku connection...", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String status = probeShizuku(activity.getFilesDir());
                final boolean connected = status.startsWith("Connected");
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        AgySheet sheet = AgySheet.create(activity, "Shizuku (ADB Shell)", status);
                        int d = sheet.dp(1);
                        TextView tv = new TextView(activity);
                        tv.setText(connected
                                ? "Shizuku is active and authorized! You can run elevated ADB commands via `rish -c \"...\"`."
                                : "Shizuku is not connected yet. Open Shizuku, start the service (Wireless Debugging / ADB), and authorize Antigravity Mod.");
                        tv.setTextColor(AgySheet.COLOR_TEXT);
                        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
                        tv.setLineSpacing(3 * d, 1.15f);
                        tv.setPadding(12 * d, 12 * d, 12 * d, 12 * d);
                        tv.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD,
                                connected ? Color.parseColor("#22C55E") : AgySheet.COLOR_BORDER));
                        sheet.body().addView(tv);

                        sheet.addSecondaryButton(activity, "Open Shizuku", new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    Intent launch = activity.getPackageManager().getLaunchIntentForPackage(SHIZUKU_PKG);
                                    if (launch != null) activity.startActivity(launch);
                                    else Toast.makeText(activity, "Shizuku app is not installed", Toast.LENGTH_LONG).show();
                                } catch (Exception e) {
                                    Toast.makeText(activity, "Cannot open Shizuku: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            }
                        });
                        sheet.addPrimaryButton(activity, "Re-test", new Runnable() {
                            @Override
                            public void run() {
                                showShizukuConnector(activity);
                            }
                        });
                        sheet.show();
                    }
                });
            }
        }, "agy-shizuku-check").start();
    }

    public static void showCopyrightSheet(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final String zaloPhone = "0338152548";
        final String zaloUrl = "https://zalo.me/" + zaloPhone;

        AgySheet sheet = AgySheet.create(
                activity,
                "Copyright",
                "Antigravity Mod v" + BuildConfig.APP_VERSION_NAME + "  •  " + BuildConfig.APPLICATION_ID);
        int d = sheet.dp(1);

        TextView card = new TextView(activity);
        card.setText(
                "Antigravity Mod for Android\n"
                + "Package: " + BuildConfig.APPLICATION_ID + "\n"
                + "Mod Maintainer: NgocNam2006\n"
                + "Upstream Base: werdio325-png/antigravity-android\n"
                + "License: Apache-2.0\n\n"
                + "Liên hệ Zalo: " + zaloPhone + "\n"
                + zaloUrl);
        card.setTextColor(AgySheet.COLOR_TEXT);
        card.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        card.setLineSpacing(3 * d, 1.15f);
        card.setPadding(13 * d, 12 * d, 13 * d, 12 * d);
        card.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        sheet.body().addView(card);

        sheet.addSecondaryButton(activity, "Copy SĐT", new Runnable() {
            @Override
            public void run() {
                try {
                    ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData.newPlainText("Zalo", zaloPhone));
                        Toast.makeText(activity, "Đã copy: " + zaloPhone, Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception ignored) {
                }
            }
        });
        sheet.addPrimaryButton(activity, "Mở Zalo (" + zaloPhone + ")", new Runnable() {
            @Override
            public void run() {
                try {
                    Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(zaloUrl));
                    activity.startActivity(i);
                } catch (Exception e) {
                    Toast.makeText(activity, "Không thể mở Zalo: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
        sheet.show();
    }

    static String probeShizuku(File filesDir) {
        try {
            File rish = new File(filesDir, "usr/bin/rish");
            if (!rish.exists()) return "rish binary not ready yet";
            Process p = new ProcessBuilder(rish.getAbsolutePath(), "-c", "id -u").start();
            BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line = br.readLine();
            br.close();
            int code = p.waitFor();
            if (code == 0 && line != null && !line.trim().isEmpty()) {
                return "Connected (uid=" + line.trim() + ")";
            }
            return "Not running or not authorized";
        } catch (Exception e) {
            return "Unavailable (" + e.getMessage() + ")";
        }
    }

    private static String readSingleLine(File f) {
        if (f == null || !f.isFile()) return "";
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"))) {
            String l = br.readLine();
            return l == null ? "" : l.trim();
        } catch (Exception e) {
            return "";
        }
    }
}
