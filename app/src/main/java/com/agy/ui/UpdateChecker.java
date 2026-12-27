package com.agy.ui;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.agy.BuildConfig;
import com.agy.util.AppFileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * HyperOS Bottom Sheet GitHub Releases OTA updater for NgocNam2006/agy_mod.
 * Renders Markdown release notes cleanly and downloads/installs APKs directly in-app.
 */
public final class UpdateChecker {

    private static final String TAG = "UpdateChecker";
    private static final String LATEST_RELEASE_API =
            "https://api.github.com/repos/NgocNam2006/agy_mod/releases/latest";
    private static final Pattern VERSION_RE = Pattern.compile("(\\d+(?:\\.\\d+)*)");

    private static volatile boolean checkedThisSession = false;

    private UpdateChecker() {
    }

    public static void checkOnce(final MainActivity activity) {
        if (checkedThisSession || activity == null) {
            return;
        }
        checkedThisSession = true;
        checkNow(activity, false);
    }

    public static void checkNow(final MainActivity activity, final boolean showUpToDate) {
        if (activity == null) {
            return;
        }
        if (showUpToDate) {
            activity.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(activity, "Checking GitHub Releases...", Toast.LENGTH_SHORT).show();
                }
            });
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                try {
                    if (!showUpToDate) {
                        Thread.sleep(3500);
                    }
                    URL url = new URL(LATEST_RELEASE_API);
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(7000);
                    conn.setReadTimeout(7000);
                    conn.setRequestMethod("GET");
                    conn.setRequestProperty("Accept", "application/vnd.github+json");
                    conn.setRequestProperty("User-Agent", "AntigravityMod/" + BuildConfig.APP_VERSION_NAME);

                    if (conn.getResponseCode() != 200) {
                        if (showUpToDate) {
                            showInfo(activity, "GitHub Update (OTA)",
                                    "Cannot reach GitHub Releases (HTTP " + conn.getResponseCode() + ").");
                        }
                        return;
                    }

                    StringBuilder sb = new StringBuilder();
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                        String line;
                        while ((line = br.readLine()) != null) {
                            sb.append(line).append('\n');
                        }
                    }

                    JSONObject json = new JSONObject(sb.toString());
                    final String tagName = json.optString("tag_name", "");
                    final String releaseName = json.optString("name", tagName);
                    final String body = json.optString("body", "").trim();

                    String downloadUrl = "";
                    String apkFileName = "antigravity-mod-update.apk";
                    long apkSize = 0L;
                    JSONArray assets = json.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            JSONObject a = assets.optJSONObject(i);
                            if (a != null && a.optString("name", "").endsWith(".apk")) {
                                String dl = a.optString("browser_download_url", "");
                                if (!dl.isEmpty()) {
                                    downloadUrl = dl;
                                    apkFileName = a.optString("name", apkFileName);
                                    apkSize = a.optLong("size", 0L);
                                    break;
                                }
                            }
                        }
                    }

                    final String remoteVer = extractVersion(tagName);
                    final String localVer = extractVersion(BuildConfig.APP_VERSION_NAME);
                    final String finalUrl = downloadUrl;
                    final String finalApkName = apkFileName;
                    final long finalSize = apkSize;

                    if (remoteVer != null && localVer != null && compareVersions(remoteVer, localVer) > 0 && !finalUrl.isEmpty()) {
                        activity.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (!activity.isFinishing()) {
                                    showOtaSheet(activity, localVer, remoteVer, releaseName, body, finalUrl, finalApkName, finalSize, true);
                                }
                            }
                        });
                    } else if (showUpToDate) {
                        activity.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (!activity.isFinishing()) {
                                    showOtaSheet(activity,
                                            localVer != null ? localVer : BuildConfig.APP_VERSION_NAME,
                                            remoteVer != null ? remoteVer : BuildConfig.APP_VERSION_NAME,
                                            releaseName, body, finalUrl, finalApkName, finalSize, false);
                                }
                            }
                        });
                    }
                } catch (Exception e) {
                    Log.d(TAG, "Update check skipped: " + e.getMessage());
                    if (showUpToDate) {
                        showInfo(activity, "GitHub Update (OTA)", "Update check failed: " + e.getMessage());
                    }
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
            }
        }, "AgyUpdateChecker").start();
    }

    private static void showOtaSheet(
            final MainActivity activity,
            String localVer,
            String remoteVer,
            String releaseName,
            String markdownBody,
            final String apkUrl,
            final String apkName,
            long apkSize,
            boolean hasUpdate) {

        String sizeStr = apkSize > 0 ? String.format(" • %.1f MB", apkSize / (1024.0 * 1024.0)) : "";
        String sub = hasUpdate
                ? ("v" + localVer + "  →  v" + remoteVer + sizeStr)
                : ("Current: v" + localVer + " (Latest: v" + remoteVer + ")" + sizeStr);

        AgySheet sheet = AgySheet.create(activity,
                hasUpdate ? "OTA Update Available" : "Up to Date",
                sub);
        int d = sheet.dp(1);

        if (releaseName != null && !releaseName.isEmpty()) {
            TextView relBadge = new TextView(activity);
            relBadge.setText(releaseName);
            relBadge.setTextColor(Color.parseColor("#E2E8F0"));
            relBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            relBadge.setTypeface(null, Typeface.BOLD);
            relBadge.setPadding(12 * d, 9 * d, 12 * d, 9 * d);
            relBadge.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD,
                    hasUpdate ? AgySheet.COLOR_ACCENT : Color.parseColor("#22C55E")));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = 10 * d;
            relBadge.setLayoutParams(rlp);
            sheet.body().addView(relBadge);
        }

        TextView notesView = new TextView(activity);
        notesView.setText(renderMarkdown(markdownBody.isEmpty() ? "No release notes provided." : markdownBody));
        notesView.setTextColor(AgySheet.COLOR_TEXT);
        notesView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        notesView.setLineSpacing(3 * d, 1.18f);
        notesView.setPadding(12 * d, 12 * d, 12 * d, 12 * d);
        notesView.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        sheet.body().addView(notesView);

        if (hasUpdate && !apkUrl.isEmpty()) {
            sheet.addSecondaryButton(activity, "Later", null);
            sheet.addPrimaryButton(activity, "Download & Install", new Runnable() {
                @Override
                public void run() {
                    downloadAndInstallOta(activity, apkUrl, apkName);
                }
            });
        } else {
            if (!apkUrl.isEmpty()) {
                sheet.addSecondaryButton(activity, "Reinstall v" + remoteVer, new Runnable() {
                    @Override
                    public void run() {
                        downloadAndInstallOta(activity, apkUrl, apkName);
                    }
                });
            }
            sheet.addPrimaryButton(activity, "Done", null);
        }
        sheet.show();
    }

    /** Clean Markdown renderer handling headings, bullets, bold, inline code (including nested **`code`**), and links. */
    private static CharSequence renderMarkdown(String md) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        String[] lines = md.replace("\r\n", "\n").split("\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) {
                out.append("\n");
                continue;
            }
            boolean isHeading = false;
            if (line.startsWith("### ")) {
                line = line.substring(4).trim();
                isHeading = true;
            } else if (line.startsWith("## ")) {
                line = line.substring(3).trim();
                isHeading = true;
            } else if (line.startsWith("# ")) {
                line = line.substring(2).trim();
                isHeading = true;
            } else if (line.startsWith("- ") || line.startsWith("* ")) {
                line = "•  " + line.substring(2).trim();
            }

            // Strip markdown links [label](url) -> label
            line = line.replaceAll("\\[([^\\]]+)\\]\\([^\\)]+\\)", "$1");

            int lineStart = out.length();
            appendInlineMarkdown(out, line, false);
            int lineEnd = out.length();

            if (isHeading && lineEnd > lineStart) {
                out.setSpan(new StyleSpan(Typeface.BOLD), lineStart, lineEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new RelativeSizeSpan(1.12f), lineStart, lineEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new ForegroundColorSpan(AgySheet.COLOR_ACCENT), lineStart, lineEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            if (i < lines.length - 1) {
                out.append("\n");
            }
        }
        return out;
    }

    private static void appendInlineMarkdown(SpannableStringBuilder out, String text, boolean boldContext) {
        Pattern token = Pattern.compile("(\\*\\*(.+?)\\*\\*|`([^`]+)`)");
        Matcher m = token.matcher(text);
        int last = 0;
        while (m.find()) {
            if (m.start() > last) {
                int s = out.length();
                out.append(text.substring(last, m.start()));
                if (boldContext) {
                    out.setSpan(new StyleSpan(Typeface.BOLD), s, out.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            }
            if (m.group(2) != null) {
                // Recurse so inline `code` inside **bold** is also styled cleanly!
                appendInlineMarkdown(out, m.group(2), true);
            } else if (m.group(3) != null) {
                int s = out.length();
                out.append(" " + m.group(3) + " ");
                out.setSpan(new TypefaceSpan("monospace"), s, out.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new BackgroundColorSpan(Color.parseColor("#2A38BDF8")), s, out.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new ForegroundColorSpan(Color.parseColor("#7DD3FC")), s, out.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                if (boldContext) {
                    out.setSpan(new StyleSpan(Typeface.BOLD), s, out.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            }
            last = m.end();
        }
        if (last < text.length()) {
            int s = out.length();
            out.append(text.substring(last));
            if (boldContext) {
                out.setSpan(new StyleSpan(Typeface.BOLD), s, out.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
    }

    private static void downloadAndInstallOta(final MainActivity activity, final String urlStr, final String apkName) {
        final AtomicBoolean cancelled = new AtomicBoolean(false);
        final AgySheet sheet = AgySheet.createNonCancelable(activity, "Downloading OTA Update", apkName);
        int d = sheet.dp(1);

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(14 * d, 14 * d, 14 * d, 14 * d);
        card.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));

        final TextView statusText = new TextView(activity);
        statusText.setText("Connecting to GitHub...");
        statusText.setTextColor(AgySheet.COLOR_TEXT);
        statusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        statusText.setTypeface(null, Typeface.BOLD);
        card.addView(statusText);

        final ProgressBar bar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setIndeterminate(true);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        barLp.topMargin = 10 * d;
        bar.setLayoutParams(barLp);
        card.addView(bar);

        final TextView speedText = new TextView(activity);
        speedText.setText("Preparing...");
        speedText.setTextColor(AgySheet.COLOR_ACCENT);
        speedText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        speedText.setGravity(Gravity.END);
        speedText.setPadding(0, 6 * d, 0, 0);
        card.addView(speedText);

        sheet.body().addView(card);
        sheet.addSecondaryButton(activity, "Cancel Download", new Runnable() {
            @Override
            public void run() {
                cancelled.set(true);
            }
        });
        sheet.show();

        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                try {
                    if (com.agy.ui.webview.DesktopModePrefs.isAutoBackupBeforeOta(activity)) {
                        activity.runOnUiThread(new Runnable() {
                            public void run() {
                                statusText.setText("Auto-backing up projects & config (.tar.gz)...");
                            }
                        });
                        try {
                            File filesDir = activity.getFilesDir();
                            File prefix = new File(filesDir, "usr");
                            File bash = new File(prefix, "bin/bash");
                            File script = new File(prefix, "bin/agy-backup");
                            if (script.exists()) {
                                ProcessBuilder pb = new ProcessBuilder(
                                        bash.exists() ? bash.getAbsolutePath() : "/system/bin/sh",
                                        script.getAbsolutePath(), "export");
                                pb.environment().put("HOME", filesDir.getAbsolutePath());
                                pb.environment().put("PREFIX", prefix.getAbsolutePath());
                                pb.environment().put("PATH", new File(prefix, "bin").getAbsolutePath() + ":/system/bin");
                                pb.environment().put("LD_LIBRARY_PATH", new File(prefix, "lib").getAbsolutePath());
                                pb.redirectErrorStream(true);
                                Process bp = pb.start();
                                bp.waitFor();
                            }
                        } catch (Exception ignored) {
                        }
                        activity.runOnUiThread(new Runnable() {
                            public void run() {
                                statusText.setText("Connecting to GitHub...");
                            }
                        });
                    }
                    String currentUrl = urlStr;
                    for (int hops = 0; hops < 6; hops++) {
                        conn = (HttpURLConnection) new URL(currentUrl).openConnection();
                        conn.setConnectTimeout(15000);
                        conn.setReadTimeout(30000);
                        conn.setInstanceFollowRedirects(false);
                        conn.setRequestProperty("User-Agent", "AntigravityMod/" + BuildConfig.APP_VERSION_NAME);
                        int code = conn.getResponseCode();
                        if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                            String loc = conn.getHeaderField("Location");
                            conn.disconnect();
                            if (loc == null || loc.isEmpty()) break;
                            currentUrl = loc;
                        } else {
                            break;
                        }
                    }

                    if (conn == null || conn.getResponseCode() != 200) {
                        throw new Exception("HTTP " + (conn == null ? -1 : conn.getResponseCode()));
                    }

                    final long total = conn.getContentLengthLong();
                    File cacheDir = activity.getExternalCacheDir();
                    if (cacheDir == null) cacheDir = activity.getCacheDir();
                    File otaDir = new File(cacheDir, "ota");
                    otaDir.mkdirs();
                    final File outFile = new File(otaDir, apkName);
                    File tmpFile = new File(otaDir, apkName + ".part");

                    long startMs = System.currentTimeMillis();
                    try (InputStream in = conn.getInputStream();
                         FileOutputStream out = new FileOutputStream(tmpFile)) {
                        byte[] buf = new byte[32768];
                        long downloaded = 0;
                        long lastUiMs = 0;
                        int read;
                        while ((read = in.read(buf)) != -1) {
                            if (cancelled.get()) {
                                tmpFile.delete();
                                return;
                            }
                            out.write(buf, 0, read);
                            downloaded += read;
                            long now = System.currentTimeMillis();
                            if (now - lastUiMs >= 200 || downloaded == total) {
                                lastUiMs = now;
                                final long dl = downloaded;
                                final double elapsedSec = Math.max(0.2, (now - startMs) / 1000.0);
                                final double mbPerSec = (dl / (1024.0 * 1024.0)) / elapsedSec;
                                final int pct = total > 0 ? (int) ((dl * 100L) / total) : 0;
                                activity.runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        if (total > 0) {
                                            bar.setIndeterminate(false);
                                            bar.setProgress(pct);
                                            statusText.setText(String.format("%.1f MB / %.1f MB (%d%%)",
                                                    dl / (1024.0 * 1024.0), total / (1024.0 * 1024.0), pct));
                                        } else {
                                            statusText.setText(String.format("Downloaded %.1f MB...", dl / (1024.0 * 1024.0)));
                                        }
                                        speedText.setText(String.format("%.2f MB/s", mbPerSec));
                                    }
                                });
                            }
                        }
                    }

                    if (outFile.exists()) outFile.delete();
                    if (!tmpFile.renameTo(outFile)) {
                        throw new Exception("Failed to finalize APK file");
                    }

                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            sheet.dismiss();
                            launchApkInstaller(activity, outFile);
                        }
                    });
                } catch (final Exception e) {
                    if (cancelled.get()) return;
                    Log.w(TAG, "OTA download failed: " + e.getMessage());
                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            sheet.dismiss();
                            if (activity.isFinishing()) return;
                            AgySheet.showMessage(activity, "OTA Download Failed", apkName,
                                    "Error: " + e.getMessage(), "Retry", new Runnable() {
                                        @Override
                                        public void run() {
                                            downloadAndInstallOta(activity, urlStr, apkName);
                                        }
                                    });
                        }
                    });
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
        }, "AgyOtaDownloader").start();
    }

    private static void launchApkInstaller(MainActivity activity, File apkFile) {
        try {
            Uri uri = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
                    ? AppFileProvider.getUriForFile(activity, apkFile)
                    : Uri.fromFile(apkFile);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(intent);
        } catch (Exception e) {
            Log.w(TAG, "APK installer launch failed: " + e.getMessage());
            Toast.makeText(activity, "Install failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private static void showInfo(final MainActivity activity, final String title, final String msg) {
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                AgySheet.showMessage(activity, title, null, msg, null, null);
            }
        });
    }

    private static String extractVersion(String raw) {
        if (raw == null) return null;
        Matcher m = VERSION_RE.matcher(raw);
        return m.find() ? m.group(1) : null;
    }

    private static int compareVersions(String a, String b) {
        String[] pa = a.split("\\.");
        String[] pb = b.split("\\.");
        int len = Math.max(pa.length, pb.length);
        for (int i = 0; i < len; i++) {
            int va = i < pa.length ? parseIntSafe(pa[i]) : 0;
            int vb = i < pb.length ? parseIntSafe(pb[i]) : 0;
            if (va != vb) return Integer.compare(va, vb);
        }
        return 0;
    }

    private static int parseIntSafe(String s) {
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return 0;
        }
    }
}
