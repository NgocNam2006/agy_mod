package com.agy.ui;

import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.util.TypedValue;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.agy.BuildConfig;
import com.agy.core.CoreRuntimeState;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.Arrays;

/**
 * Styled native Device Info & Shizuku Connection dialogs.
 */
public final class DeviceInfoDialog {

    private static final String SHIZUKU_PKG = "moe.shizuku.privileged.api";

    private DeviceInfoDialog() {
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
                        int dp = (int) TypedValue.applyDimension(
                                TypedValue.COMPLEX_UNIT_DIP, 1, activity.getResources().getDisplayMetrics());

                        LinearLayout root = new LinearLayout(activity);
                        root.setOrientation(LinearLayout.VERTICAL);
                        root.setPadding(16 * dp, 14 * dp, 16 * dp, 8 * dp);

                        LinearLayout header = new LinearLayout(activity);
                        header.setOrientation(LinearLayout.VERTICAL);
                        header.setPadding(14 * dp, 12 * dp, 14 * dp, 12 * dp);
                        GradientDrawable hbg = new GradientDrawable();
                        hbg.setColor(Color.parseColor("#1E293B"));
                        hbg.setCornerRadius(12 * dp);
                        hbg.setStroke(dp, Color.parseColor("#38BDF8"));
                        header.setBackground(hbg);

                        TextView t = new TextView(activity);
                        t.setText("Device & Runtime Info");
                        t.setTextColor(Color.WHITE);
                        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
                        t.setTypeface(null, Typeface.BOLD);
                        header.addView(t);

                        TextView s = new TextView(activity);
                        s.setText(Build.MANUFACTURER + " " + Build.MODEL + "  •  Android " + Build.VERSION.RELEASE);
                        s.setTextColor(Color.parseColor("#94A3B8"));
                        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                        s.setPadding(0, 3 * dp, 0, 0);
                        header.addView(s);
                        root.addView(header);

                        ScrollView scroll = new ScrollView(activity);
                        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, 300 * dp);
                        slp.topMargin = 10 * dp;
                        scroll.setLayoutParams(slp);

                        LinearLayout list = new LinearLayout(activity);
                        list.setOrientation(LinearLayout.VERTICAL);
                        for (String[] row : rows) {
                            LinearLayout card = new LinearLayout(activity);
                            card.setOrientation(LinearLayout.VERTICAL);
                            card.setPadding(12 * dp, 8 * dp, 12 * dp, 8 * dp);
                            GradientDrawable cbg = new GradientDrawable();
                            cbg.setColor(Color.parseColor("#151C28"));
                            cbg.setCornerRadius(10 * dp);
                            card.setBackground(cbg);
                            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                            clp.bottomMargin = 6 * dp;
                            card.setLayoutParams(clp);

                            TextView k = new TextView(activity);
                            k.setText(row[0]);
                            k.setTextColor(Color.parseColor("#94A3B8"));
                            k.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
                            card.addView(k);

                            TextView v = new TextView(activity);
                            v.setText(row[1]);
                            v.setTextColor(Color.parseColor("#F1F5F9"));
                            v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                            v.setTypeface(null, Typeface.BOLD);
                            v.setPadding(0, 2 * dp, 0, 0);
                            card.addView(v);
                            list.addView(card);
                        }
                        scroll.addView(list);
                        root.addView(scroll);

                        new AlertDialog.Builder(activity)
                                .setView(root)
                                .setPositiveButton("Copy Info", new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface d, int w) {
                                        try {
                                            ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                                            if (cm != null) {
                                                cm.setPrimaryClip(ClipData.newPlainText("Device Info", plain.toString()));
                                                Toast.makeText(activity, "Copied device info", Toast.LENGTH_SHORT).show();
                                            }
                                        } catch (Exception ignored) {}
                                    }
                                })
                                .setNegativeButton("Close", null)
                                .show();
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
                        String msg = connected
                                ? "Shizuku is active and authorized!\n\nStatus: " + status
                                + "\n\nYou can run elevated ADB commands via `rish -c \"...\"`."
                                : "Shizuku is not connected yet.\n\nStatus: " + status
                                + "\n\nOpen Shizuku, start the service (Wireless Debugging / ADB), and authorize Antigravity Mod.";

                        AlertDialog.Builder b = new AlertDialog.Builder(activity)
                                .setTitle("Shizuku Connection")
                                .setMessage(msg)
                                .setPositiveButton("Re-test", new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface d, int w) {
                                        showShizukuConnector(activity);
                                    }
                                })
                                .setNegativeButton("Close", null);

                        b.setNeutralButton("Open Shizuku", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                try {
                                    Intent launch = activity.getPackageManager().getLaunchIntentForPackage(SHIZUKU_PKG);
                                    if (launch != null) {
                                        activity.startActivity(launch);
                                    } else {
                                        Toast.makeText(activity, "Shizuku app is not installed", Toast.LENGTH_LONG).show();
                                    }
                                } catch (Exception e) {
                                    Toast.makeText(activity, "Cannot open Shizuku: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            }
                        });
                        b.show();
                    }
                });
            }
        }, "agy-shizuku-check").start();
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
}
