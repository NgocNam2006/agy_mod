package com.agy.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;

import com.agy.BuildConfig;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lightweight background update checker against GitHub Releases for NgocNam2006/agy_mod.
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
                            showInfo(activity, "Check Update", "Cannot reach GitHub Releases (HTTP " + conn.getResponseCode() + ").");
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
                    JSONArray assets = json.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            JSONObject a = assets.optJSONObject(i);
                            if (a != null && a.optString("name", "").endsWith(".apk")) {
                                String dl = a.optString("browser_download_url", "");
                                if (!dl.isEmpty()) {
                                    downloadUrl = dl;
                                    break;
                                }
                            }
                        }
                    }

                    String remoteVer = extractVersion(tagName);
                    String localVer = extractVersion(BuildConfig.APP_VERSION_NAME);
                    if (remoteVer != null && localVer != null && compareVersions(remoteVer, localVer) > 0) {
                        final String finalUrl = downloadUrl;
                        final String title = "Update Available: v" + remoteVer;
                        final String msg = "Current version: v" + localVer
                                + "\nLatest release: " + tagName
                                + (body.isEmpty() ? "" : "\n\n" + trimNotes(body));
                        activity.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (activity.isFinishing()) {
                                    return;
                                }
                                new AlertDialog.Builder(activity)
                                        .setTitle(title)
                                        .setMessage(msg)
                                        .setPositiveButton("Download APK", new DialogInterface.OnClickListener() {
                                            @Override
                                            public void onClick(DialogInterface d, int w) {
                                                openUrl(activity, finalUrl);
                                            }
                                        })
                                        .setNegativeButton("Later", null)
                                        .show();
                            }
                        });
                    } else if (showUpToDate) {
                        showInfo(activity, "Up to Date",
                                "You are running the latest version (v" + BuildConfig.APP_VERSION_NAME + ").");
                    }
                } catch (Exception e) {
                    Log.d(TAG, "Update check skipped: " + e.getMessage());
                    if (showUpToDate) {
                        showInfo(activity, "Check Update", "Update check failed: " + e.getMessage());
                    }
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
            }
        }, "AgyUpdateChecker").start();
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
        return body.length() > 400 ? body.substring(0, 400) + "..." : body;
    }
}
