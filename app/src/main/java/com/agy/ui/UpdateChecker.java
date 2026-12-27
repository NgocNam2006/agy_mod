package com.agy.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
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
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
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
 * Polished GitHub Releases OTA updater for NgocNam2006/agy_mod.
 * Renders Markdown release notes cleanly and downloads/installs APKs directly
 * inside the app via AppFileProvider (never bounces to an external browser).
 */
public final class UpdateChecker {

    private static final String TAG = "UpdateChecker";
    private static final String LATEST_RELEASE_API =
            "https://api.github.com/repos/NgocNam2006/agy_mod/releases/latest";
    private static final Pattern VERSION_RE = Pattern.compile("(\\d+(?:\\.\\d+)*)");

    private static volatile boolean checkedThisSession = false;

    private UpdateChecker() {
    }

    /** Automatic silent check once per app session. */
    public static void checkOnce(final MainActivity activity) {
        if (checkedThisSession || activity == null) {
            return;
        }
        checkedThisSession = true;
        checkNow(activity, false);
    }

    /** Manual or automatic check; when showUpToDate is true, informs user if already latest. */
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
                            showSimpleDialog(activity, "GitHub Update (OTA)",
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
                                    showStyledOtaDialog(activity, localVer, remoteVer, releaseName, body, finalUrl, finalApkName, finalSize, true);
                                }
                            }
                        });
                    } else if (showUpToDate) {
                        activity.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (!activity.isFinishing()) {
                                    showStyledOtaDialog(activity, localVer != null ? localVer : BuildConfig.APP_VERSION_NAME,
                                            remoteVer != null ? remoteVer : BuildConfig.APP_VERSION_NAME,
                                            releaseName, body, finalUrl, finalApkName, finalSize, false);
                                }
                            }
                        });
                    }
                } catch (Exception e) {
                    Log.d(TAG, "Update check skipped: " + e.getMessage());
                    if (showUpToDate) {
                        showSimpleDialog(activity, "GitHub Update (OTA)", "Update check failed: " + e.getMessage());
                    }
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
            }
        }, "AgyUpdateChecker").start();
    }

    private static void showStyledOtaDialog(
            final MainActivity activity,
            String localVer,
            String remoteVer,
            String releaseName,
            String markdownBody,
            final String apkUrl,
            final String apkName,
            long apkSize,
            boolean hasUpdate) {

        int dp = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 1, activity.getResources().getDisplayMetrics());

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(18 * dp, 16 * dp, 18 * dp, 8 * dp);

        // Header banner card
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(14 * dp, 12 * dp, 14 * dp, 12 * dp);
        GradientDrawable headerBg = new GradientDrawable();
        headerBg.setColor(hasUpdate ? Color.parseColor("#1E293B") : Color.parseColor("#182230"));
        headerBg.setCornerRadius(12 * dp);
        headerBg.setStroke(dp, Color.parseColor(hasUpdate ? "#38BDF8" : "#334155"));
        header.setBackground(headerBg);

        TextView titleView = new TextView(activity);
        titleView.setText(hasUpdate ? "OTA Update Available" : "Up to Date");
        titleView.setTextColor(Color.WHITE);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        titleView.setTypeface(null, Typeface.BOLD);
        header.addView(titleView);

        TextView badgeRow = new TextView(activity);
        String sizeStr = apkSize > 0 ? String.format("  •  %.1f MB", apkSize / (1024.0 * 1024.0)) : "";
        badgeRow.setText(hasUpdate
                ? ("v" + localVer + "  →  v" + remoteVer + sizeStr)
                : ("Current: v" + localVer + "  (Latest: v" + remoteVer + ")"));
        badgeRow.setTextColor(Color.parseColor(hasUpdate ? "#38BDF8" : "#4ADE80"));
        badgeRow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        badgeRow.setTypeface(null, Typeface.BOLD);
        badgeRow.setPadding(0, 4 * dp, 0, 0);
        header.addView(badgeRow);

        if (releaseName != null && !releaseName.isEmpty()) {
            TextView sub = new TextView(activity);
            sub.setText(releaseName);
            sub.setTextColor(Color.parseColor("#CBD5E1"));
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            sub.setPadding(0, 3 * dp, 0, 0);
            header.addView(sub);
        }

        root.addView(header);

        // Markdown changelog area
        ScrollView scroll = new ScrollView(activity);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 240 * dp);
        scrollLp.topMargin = 12 * dp;
        scroll.setLayoutParams(scrollLp);

        TextView notesView = new TextView(activity);
        notesView.setText(renderMarkdown(markdownBody.isEmpty() ? "_No release notes provided._" : markdownBody));
        notesView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        notesView.setLineSpacing(3 * dp, 1.15f);
        notesView.setPadding(4 * dp, 2 * dp, 4 * dp, 4 * dp);
        scroll.addView(notesView);
        root.addView(scroll);

        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setView(root);

        if (hasUpdate && !apkUrl.isEmpty()) {
            builder.setPositiveButton("Download & Install", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int w) {
                    downloadAndInstallOta(activity, apkUrl, apkName);
                }
            });
            builder.setNegativeButton("Later", null);
        } else {
            if (!apkUrl.isEmpty()) {
                builder.setNeutralButton("Reinstall v" + remoteVer, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        downloadAndInstallOta(activity, apkUrl, apkName);
                    }
                });
            }
            builder.setPositiveButton("Close", null);
        }
        builder.show();
    }

    /** Lightweight Markdown renderer for GitHub Release notes (headings, bullets, bold, inline code, links). */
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

            // Convert markdown links [label](url) -> label
            line = line.replaceAll("\\[([^\\]]+)\\]\\([^\\)]+\\)", "$1");

            int lineStart = out.length();
            appendInlineMarkdown(out, line);
            int lineEnd = out.length();

            if (isHeading && lineEnd > lineStart) {
                out.setSpan(new StyleSpan(Typeface.BOLD), lineStart, lineEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new RelativeSizeSpan(1.12f), lineStart, lineEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new ForegroundColorSpan(Color.parseColor("#38BDF8")), lineStart, lineEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            if (i < lines.length - 1) {
                out.append("\n");
            }
        }
        return out;
    }

    private static void appendInlineMarkdown(SpannableStringBuilder out, String text) {
        Pattern token = Pattern.compile("(\\*\\*(.+?)\\*\\*|`([^`]+)`)");
        Matcher m = token.matcher(text);
        int last = 0;
        while (m.find()) {
            if (m.start() > last) {
                out.append(text.substring(last, m.start()));
            }
            if (m.group(2) != null) {
                int s = out.length();
                out.append(m.group(2));
                out.setSpan(new StyleSpan(Typeface.BOLD), s, out.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (m.group(3) != null) {
                int s = out.length();
                out.append(" " + m.group(3) + " ");
                out.setSpan(new TypefaceSpan("monospace"), s, out.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new BackgroundColorSpan(Color.parseColor("#2638BDF8")), s, out.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            last = m.end();
        }
        if (last < text.length()) {
            out.append(text.substring(last));
        }
    }

    private static void downloadAndInstallOta(final MainActivity activity, final String urlStr, final String apkName) {
        int dp = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 1, activity.getResources().getDisplayMetrics());

        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(20 * dp, 16 * dp, 20 * dp, 12 * dp);

        final TextView statusText = new TextView(activity);
        statusText.setText("Connecting to GitHub...");
        statusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        box.addView(statusText);

        final ProgressBar bar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setIndeterminate(true);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        barLp.topMargin = 10 * dp;
        bar.setLayoutParams(barLp);
        box.addView(bar);

        final TextView speedText = new TextView(activity);
        speedText.setText(apkName);
        speedText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        speedText.setGravity(Gravity.END);
        speedText.setPadding(0, 6 * dp, 0, 0);
        box.addView(speedText);

        final AtomicBoolean cancelled = new AtomicBoolean(false);
        final AlertDialog dlg = new AlertDialog.Builder(activity)
                .setTitle("Downloading OTA Update")
                .setView(box)
                .setCancelable(false)
                .setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        cancelled.set(true);
                    }
                })
                .show();

        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                try {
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
                    if (cacheDir == null) {
                        cacheDir = activity.getCacheDir();
                    }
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

                    if (outFile.exists()) {
                        outFile.delete();
                    }
                    if (!tmpFile.renameTo(outFile)) {
                        throw new Exception("Failed to finalize APK file");
                    }

                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            try { dlg.dismiss(); } catch (Exception ignored) {}
                            launchApkInstaller(activity, outFile);
                        }
                    });
                } catch (final Exception e) {
                    if (cancelled.get()) return;
                    Log.w(TAG, "OTA download failed: " + e.getMessage());
                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            try { dlg.dismiss(); } catch (Exception ignored) {}
                            if (activity.isFinishing()) return;
                            new AlertDialog.Builder(activity)
                                    .setTitle("OTA Download Failed")
                                    .setMessage("Error: " + e.getMessage())
                                    .setPositiveButton("Retry", new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface d, int w) {
                                            downloadAndInstallOta(activity, urlStr, apkName);
                                        }
                                    })
                                    .setNegativeButton("Close", null)
                                    .show();
                        }
                    });
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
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

    private static void showSimpleDialog(final MainActivity activity, final String title, final String msg) {
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (!activity.isFinishing()) {
                    new AlertDialog.Builder(activity)
                            .setTitle(title)
                            .setMessage(msg)
                            .setPositiveButton("OK", null)
                            .show();
                }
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
            if (va != vb) {
                return Integer.compare(va, vb);
            }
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
