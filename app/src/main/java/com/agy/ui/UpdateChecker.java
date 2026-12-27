package com.agy.ui;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * GitHub Releases OTA update checker & in-app APK downloader/installer for NgocNam2006/agy_mod.
 * Uses only Android framework APIs (no external libraries) and fails silently offline.
 */
public final class UpdateChecker {

    private static final String TAG = "UpdateChecker";
    private static final String LATEST_RELEASE_API =
            "https://api.github.com/repos/NgocNam2006/agy_mod/releases/latest";
    private static final String RELEASES_PAGE =
            "https://github.com/NgocNam2006/agy_mod/releases";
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
                    conn.setConnectTimeout(6000);
                    conn.setReadTimeout(6000);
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
                    String tagName = json.optString("tag_name", "");
                    String htmlUrl = json.optString("html_url", RELEASES_PAGE);
                    String body = json.optString("body", "").trim();

                    String downloadUrl = htmlUrl;
                    String apkFileName = "antigravity-mod-update.apk";
                    boolean hasDirectApk = false;
                    JSONArray assets = json.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            JSONObject a = assets.optJSONObject(i);
                            if (a != null && a.optString("name", "").endsWith(".apk")) {
                                String dl = a.optString("browser_download_url", "");
                                if (!dl.isEmpty()) {
                                    downloadUrl = dl;
                                    apkFileName = a.optString("name", apkFileName);
                                    hasDirectApk = true;
                                    break;
                                }
                            }
                        }
                    }

                    String remoteVer = extractVersion(tagName);
                    String localVer = extractVersion(BuildConfig.APP_VERSION_NAME);
                    if (remoteVer != null && localVer != null && compareVersions(remoteVer, localVer) > 0) {
                        final String finalUrl = downloadUrl;
                        final String finalApkName = apkFileName;
                        final boolean canOta = hasDirectApk;
                        final String title = "OTA Update Available: v" + remoteVer;
                        final String msg = "Current version: v" + localVer
                                + "\nLatest release: " + tagName
                                + (body.isEmpty() ? "" : "\n\n" + trimNotes(body));
                        activity.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (activity.isFinishing()) {
                                    return;
                                }
                                AlertDialog.Builder b = new AlertDialog.Builder(activity)
                                        .setTitle(title)
                                        .setMessage(msg)
                                        .setNegativeButton("Later", null);
                                if (canOta) {
                                    b.setPositiveButton("Download & Install OTA", new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface d, int w) {
                                            downloadAndInstallOta(activity, finalUrl, finalApkName);
                                        }
                                    });
                                    b.setNeutralButton("Browser", new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface d, int w) {
                                            openUrl(activity, finalUrl);
                                        }
                                    });
                                } else {
                                    b.setPositiveButton("Open Release", new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface d, int w) {
                                            openUrl(activity, finalUrl);
                                        }
                                    });
                                }
                                b.show();
                            }
                        });
                    } else if (showUpToDate) {
                        showInfo(activity, "GitHub Update (OTA)",
                                "You are running the latest version (v" + BuildConfig.APP_VERSION_NAME + ").");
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

    @SuppressWarnings("deprecation")
    private static void downloadAndInstallOta(final MainActivity activity, final String urlStr, final String apkName) {
        final ProgressDialog progress = new ProgressDialog(activity);
        progress.setTitle("Downloading OTA Update");
        progress.setMessage("Connecting to GitHub...");
        progress.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        progress.setMax(100);
        progress.setIndeterminate(true);
        progress.setCancelable(false);
        progress.show();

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

                    try (InputStream in = conn.getInputStream();
                         FileOutputStream out = new FileOutputStream(tmpFile)) {
                        byte[] buf = new byte[16384];
                        long downloaded = 0;
                        int lastPct = -1;
                        int read;
                        while ((read = in.read(buf)) != -1) {
                            out.write(buf, 0, read);
                            downloaded += read;
                            if (total > 0) {
                                final int pct = (int) ((downloaded * 100L) / total);
                                if (pct != lastPct) {
                                    lastPct = pct;
                                    final long dlMb = downloaded / (1024 * 1024);
                                    final long totMb = Math.max(1, total / (1024 * 1024));
                                    activity.runOnUiThread(new Runnable() {
                                        @Override
                                        public void run() {
                                            progress.setIndeterminate(false);
                                            progress.setProgress(pct);
                                            progress.setMessage(dlMb + " MB / " + totMb + " MB");
                                        }
                                    });
                                }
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
                            try { progress.dismiss(); } catch (Exception ignored) {}
                            launchApkInstaller(activity, outFile, urlStr);
                        }
                    });
                } catch (final Exception e) {
                    Log.w(TAG, "OTA download failed: " + e.getMessage());
                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            try { progress.dismiss(); } catch (Exception ignored) {}
                            if (activity.isFinishing()) return;
                            new AlertDialog.Builder(activity)
                                    .setTitle("OTA Download Failed")
                                    .setMessage(e.getMessage() + "\n\nOpen download link in browser instead?")
                                    .setPositiveButton("Open Browser", new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface d, int w) {
                                            openUrl(activity, urlStr);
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

    private static void launchApkInstaller(MainActivity activity, File apkFile, String fallbackUrl) {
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
            Toast.makeText(activity, "Opening in browser...", Toast.LENGTH_SHORT).show();
            openUrl(activity, fallbackUrl);
        }
    }

    private static void showInfo(final MainActivity activity, final String title, final String msg) {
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

    private static void openUrl(MainActivity activity, String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Exception e) {
            Log.w(TAG, "Failed to open update URL: " + e.getMessage());
        }
    }

    private static String extractVersion(String raw) {
        if (raw == null) {
            return null;
        }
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

    private static String trimNotes(String body) {
        return body.length() > 450 ? body.substring(0, 450) + "..." : body;
    }
}
