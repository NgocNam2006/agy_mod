package com.agy.ui;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.InputType;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.agy.BuildConfig;
import com.agy.core.CoreRuntimeState;
import com.agy.core.CoreServerService;
import com.agy.ui.webview.DesktopModePrefs;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

/**
 * Sleek visual card-based Antigravity Mod Tools dashboard.
 */
public final class ModToolsDialog {

    private static final String TAG = "ModTools";
    private static final String BACKUP_DIR = "/storage/emulated/0/Documents";

    private ModToolsDialog() {
    }

    public static void show(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        final int dp = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 1, activity.getResources().getDisplayMetrics());
        boolean keepOn = DesktopModePrefs.isKeepScreenOn(activity);
        int uiScale = DesktopModePrefs.getUiScale(activity);
        boolean desktopModded = DesktopModePrefs.isDesktopLayoutModded(activity);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0F172A"));
        root.setPadding(14 * dp, 14 * dp, 14 * dp, 10 * dp);

        // Top Header Banner
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(14 * dp, 12 * dp, 14 * dp, 12 * dp);
        GradientDrawable hbg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#1E293B"), Color.parseColor("#172554")});
        hbg.setCornerRadius(14 * dp);
        hbg.setStroke(dp, Color.parseColor("#38BDF8"));
        header.setBackground(hbg);

        TextView title = new TextView(activity);
        title.setText("Antigravity Mod Tools");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTypeface(null, Typeface.BOLD);
        header.addView(title);

        TextView sub = new TextView(activity);
        sub.setText("v" + BuildConfig.APP_VERSION_NAME + "  •  Core " + BuildConfig.CORE_VERSION + "  •  " + BuildConfig.APPLICATION_ID);
        sub.setTextColor(Color.parseColor("#7DD3FC"));
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        sub.setPadding(0, 3 * dp, 0, 0);
        header.addView(sub);
        root.addView(header);

        ScrollView scroll = new ScrollView(activity);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 420 * dp);
        slp.topMargin = 10 * dp;
        scroll.setLayoutParams(slp);

        final LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll);

        final AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(root)
                .setNegativeButton("Close", null)
                .create();

        // Section 1: Skills & Sync
        addSectionHeader(activity, list, dp, "SKILLS & SYNC");
        addToolCard(activity, list, dp, dialog, "⚡", "#0EA5E9",
                "Quick Skills & Clean Junk",
                "Install individual/category skills, URL skills, or clean junk", "17+",
                new Runnable() { public void run() { SkillManagerDialog.show(activity); } });
        addToolCard(activity, list, dp, dialog, "↻", "#6366F1",
                "Git Sync Skills & Rules",
                "1-tap Push / Pull skills, rules & AGENTS.md", "Git",
                new Runnable() { public void run() { showGitSyncDialog(activity); } });

        // Section 2: Backup & Data
        addSectionHeader(activity, list, dp, "BACKUP & DATA");
        addToolCard(activity, list, dp, dialog, "⬇", "#10B981",
                "Backup Projects & Config",
                "Compressed .tar.gz snapshot (optional chat history)", ".tar.gz",
                new Runnable() { public void run() { showBackupOptions(activity); } });
        addToolCard(activity, list, dp, dialog, "⬆", "#14B8A6",
                "Restore Backup Snapshot",
                "Pick snapshot from Documents & auto-fix sandbox paths", "Pick",
                new Runnable() { public void run() { showRestorePicker(activity); } });

        // Section 3: Display, Power & Shizuku
        addSectionHeader(activity, list, dp, "DISPLAY, POWER & SHIZUKU");
        addToolCard(activity, list, dp, dialog, "⊞", "#8B5CF6",
                "Desktop Mode Layout",
                "Switch between Optimized (860px) and Original classic layout",
                desktopModded ? "Modded" : "Classic",
                new Runnable() {
                    public void run() {
                        boolean next = !DesktopModePrefs.isDesktopLayoutModded(activity);
                        activity.setDesktopLayoutModded(next);
                        Toast.makeText(activity,
                                "Desktop Layout: " + (next ? "Optimized (Modded)" : "Original (Classic)"),
                                Toast.LENGTH_SHORT).show();
                    }
                });
        addToolCard(activity, list, dp, dialog, "🔍", "#A855F7",
                "UI Scale / Zoom",
                "Adjust text & layout zoom independently of Desktop Mode", uiScale + "%",
                new Runnable() { public void run() { showUiScalePicker(activity); } });
        addToolCard(activity, list, dp, dialog, "☀", "#F59E0B",
                "Keep Screen On & Battery",
                "Prevent sleep during AI runs & Xiaomi HyperOS battery settings",
                keepOn ? "ON" : "OFF",
                new Runnable() { public void run() { showPowerAndBatteryDialog(activity); } });
        addToolCard(activity, list, dp, dialog, "⌘", "#EC4899",
                "Connect Shizuku (ADB)",
                "Check rish uid=2000 authorization or open Shizuku app", "ADB",
                new Runnable() { public void run() { DeviceInfoDialog.showShizukuConnector(activity); } });

        // Section 4: System, Core & Updates
        addSectionHeader(activity, list, dp, "SYSTEM, CORE & OTA");
        addToolCard(activity, list, dp, dialog, "ℹ", "#38BDF8",
                "Device Info & System Health",
                "Hardware, RAM, storage, Core status & temp cleanup", "Info",
                new Runnable() { public void run() { DeviceInfoDialog.show(activity); } });
        addToolCard(activity, list, dp, dialog, "🌐", "#22C55E",
                "Proxy & Custom Env Vars",
                "Configure HTTP_PROXY / HTTPS_PROXY in profile.d", "Env",
                new Runnable() { public void run() { showProxyEnvDialog(activity); } });
        addToolCard(activity, list, dp, dialog, "⟳", "#FB923C",
                "Restart Core (language_server)",
                "Cleanly restart local core server & reconnect", "Core",
                new Runnable() { public void run() { restartCore(activity); } });
        addToolCard(activity, list, dp, dialog, "≡", "#94A3B8",
                "View Core Logs & Clear Cache",
                "Inspect core.log (last 120 lines) or clear WebView cache", "Logs",
                new Runnable() { public void run() { showLogsOrCacheMenu(activity); } });
        addToolCard(activity, list, dp, dialog, "★", "#0EA5E9",
                "GitHub Update (OTA)",
                "Check changelog & download/install APK directly in-app",
                "v" + BuildConfig.APP_VERSION_NAME,
                new Runnable() { public void run() { UpdateChecker.checkNow(activity, true); } });

        dialog.show();
    }

    private static void addSectionHeader(Context ctx, LinearLayout parent, int dp, String label) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(Color.parseColor("#38BDF8"));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(4 * dp, 10 * dp, 4 * dp, 5 * dp);
        parent.addView(tv);
    }

    private static void addToolCard(
            Context ctx, LinearLayout parent, int dp, final AlertDialog dialog,
            String iconGlyph, String accentHex, String titleText, String subtitleText,
            String badgeText, final Runnable action) {

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(11 * dp, 10 * dp, 11 * dp, 10 * dp);

        GradientDrawable cbg = new GradientDrawable();
        cbg.setColor(Color.parseColor("#1E293B"));
        cbg.setCornerRadius(12 * dp);
        cbg.setStroke(dp, Color.parseColor("#334155"));
        card.setBackground(cbg);

        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = 7 * dp;
        card.setLayoutParams(clp);

        // Colored icon badge
        TextView icon = new TextView(ctx);
        icon.setText(iconGlyph);
        icon.setTextColor(Color.WHITE);
        icon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        icon.setGravity(Gravity.CENTER);
        GradientDrawable ibg = new GradientDrawable();
        ibg.setColor(Color.parseColor(accentHex));
        ibg.setCornerRadius(9 * dp);
        icon.setBackground(ibg);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(34 * dp, 34 * dp);
        ilp.rightMargin = 11 * dp;
        icon.setLayoutParams(ilp);
        card.addView(icon);

        // Text column
        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView title = new TextView(ctx);
        title.setText(titleText);
        title.setTextColor(Color.parseColor("#F8FAFC"));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        title.setTypeface(null, Typeface.BOLD);
        textCol.addView(title);

        TextView sub = new TextView(ctx);
        sub.setText(subtitleText);
        sub.setTextColor(Color.parseColor("#94A3B8"));
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        sub.setPadding(0, 2 * dp, 0, 0);
        textCol.addView(sub);
        card.addView(textCol);

        // Right pill badge
        if (badgeText != null && !badgeText.isEmpty()) {
            TextView pill = new TextView(ctx);
            pill.setText(badgeText);
            pill.setTextColor(Color.parseColor("#E2E8F0"));
            pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            pill.setTypeface(null, Typeface.BOLD);
            pill.setPadding(8 * dp, 4 * dp, 8 * dp, 4 * dp);
            GradientDrawable pbg = new GradientDrawable();
            pbg.setColor(Color.parseColor("#0F172A"));
            pbg.setCornerRadius(8 * dp);
            pbg.setStroke(dp, Color.parseColor("#475569"));
            pill.setBackground(pbg);
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            plp.leftMargin = 8 * dp;
            pill.setLayoutParams(plp);
            card.addView(pill);
        }

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                action.run();
            }
        });
        parent.addView(card);
    }

    private static void showLogsOrCacheMenu(final MainActivity activity) {
        new AlertDialog.Builder(activity)
                .setTitle("Diagnostics & Maintenance")
                .setItems(new String[]{
                        "View Core Logs (core.log)",
                        "System Health & Storage Cleanup",
                        "Clear WebView Cache & Reload"
                }, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        if (which == 0) showCoreLogs(activity);
                        else if (which == 1) showSystemHealth(activity);
                        else activity.clearWebCacheAndReload();
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private static void showBackupOptions(final MainActivity activity) {
        new AlertDialog.Builder(activity)
                .setTitle("Create Compressed Backup (.tar.gz)")
                .setMessage("Save projects, skills, plugins, config & .gitconfig to Documents?")
                .setPositiveButton("Standard Backup", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        runBackupTool(activity, "export", null, false);
                    }
                })
                .setNeutralButton("+ Chat History", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        runBackupTool(activity, "export", null, true);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static void showRestorePicker(final MainActivity activity) {
        File dir = new File(BACKUP_DIR);
        File[] files = dir.listFiles();
        final List<File> backups = new ArrayList<File>();
        if (files != null) {
            for (File f : files) {
                String n = f.getName();
                if (f.isFile() && n.startsWith("agy_mod_backup") && (n.endsWith(".tar.gz") || n.endsWith(".tar"))) {
                    backups.add(f);
                }
            }
        }
        backups.sort(new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return Long.compare(b.lastModified(), a.lastModified());
            }
        });
        if (backups.isEmpty()) {
            new AlertDialog.Builder(activity)
                    .setTitle("Restore Backup")
                    .setMessage("No backup files found in " + BACKUP_DIR + "\nExpected: agy_mod_backup*.tar.gz or .tar")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }
        final String[] labels = new String[backups.size()];
        for (int i = 0; i < backups.size(); i++) {
            File f = backups.get(i);
            double mb = f.length() / (1024.0 * 1024.0);
            labels[i] = String.format("%s (%.2f MB)", f.getName(), mb);
        }
        new AlertDialog.Builder(activity)
                .setTitle("Select Backup Snapshot")
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        runBackupTool(activity, "import", backups.get(which).getAbsolutePath(), false);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static void showGitSyncDialog(final MainActivity activity) {
        final EditText input = new EditText(activity);
        input.setHint("https://github.com/user/my-agy-skills.git");
        input.setText(DesktopModePrefs.getSkillsSyncRepo(activity));
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);

        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 24, 48, 8);
        box.addView(input);

        new AlertDialog.Builder(activity)
                .setTitle("1-tap Git Sync (Skills & Rules)")
                .setMessage("Sync ~/.gemini/config/skills, rules & AGENTS.md with a Git repository:")
                .setView(box)
                .setPositiveButton("Push", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        runSkillsSync(activity, "push", input.getText().toString().trim());
                    }
                })
                .setNeutralButton("Pull", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        runSkillsSync(activity, "pull", input.getText().toString().trim());
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static void runSkillsSync(final MainActivity activity, final String dir, final String repoUrl) {
        if (repoUrl.isEmpty()) {
            Toast.makeText(activity, "Please enter a Git repository URL", Toast.LENGTH_SHORT).show();
            return;
        }
        DesktopModePrefs.setSkillsSyncRepo(activity, repoUrl);
        Toast.makeText(activity, "Running git " + dir + " for skills...", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String out = SkillManagerDialog.runCli(activity, "sync", dir, repoUrl);
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        new AlertDialog.Builder(activity)
                                .setTitle("Git Sync Result")
                                .setMessage(out.isEmpty() ? "Completed." : out)
                                .setPositiveButton("OK", null)
                                .show();
                    }
                });
            }
        }, "agy-skills-sync").start();
    }

    private static void showSystemHealth(final MainActivity activity) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                File filesDir = activity.getFilesDir();
                long totalBytes = computeSize(filesDir);
                long cacheBytes = computeSize(activity.getCacheDir());
                String serverUrl = CoreRuntimeState.serverUrl != null ? CoreRuntimeState.serverUrl : "Not ready";
                String rishStatus = DeviceInfoDialog.probeShizuku(filesDir);
                Runtime rt = Runtime.getRuntime();
                long usedMemMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
                long maxMemMb = rt.maxMemory() / (1024 * 1024);

                final String report = "App: " + BuildConfig.APPLICATION_ID + " v" + BuildConfig.APP_VERSION_NAME
                        + " (Core " + BuildConfig.CORE_VERSION + ")\n"
                        + "Core URL: " + serverUrl + "\n"
                        + "Core Ready Gen: " + CoreRuntimeState.readyGeneration + "\n"
                        + "JVM Heap: " + usedMemMb + " MB / " + maxMemMb + " MB\n"
                        + "App Data Size: " + formatMb(totalBytes) + "\n"
                        + "Cache Size: " + formatMb(cacheBytes) + "\n"
                        + "Shizuku (rish): " + rishStatus;

                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        new AlertDialog.Builder(activity)
                                .setTitle("System Health & Storage")
                                .setMessage(report)
                                .setPositiveButton("Clean Temp Cache", new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface d, int w) {
                                        cleanTempDirs(activity);
                                    }
                                })
                                .setNegativeButton("Close", null)
                                .show();
                    }
                });
            }
        }, "agy-health").start();
    }

    private static void showUiScalePicker(final MainActivity activity) {
        final int[] scales = new int[]{85, 90, 95, 100, 105, 110, 115, 125};
        final String[] labels = new String[scales.length];
        int current = DesktopModePrefs.getUiScale(activity);
        int selectedIdx = 3;
        for (int i = 0; i < scales.length; i++) {
            labels[i] = scales[i] + "%" + (scales[i] == 100 ? " (Default)" : "");
            if (scales[i] == current) selectedIdx = i;
        }
        new AlertDialog.Builder(activity)
                .setTitle("UI Scale / Zoom")
                .setSingleChoiceItems(labels, selectedIdx, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        int val = scales[which];
                        activity.applyUiScale(val);
                        Toast.makeText(activity, "UI Scale set to " + val + "%", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static void showPowerAndBatteryDialog(final MainActivity activity) {
        final boolean keepOn = DesktopModePrefs.isKeepScreenOn(activity);
        new AlertDialog.Builder(activity)
                .setTitle("Power & Background Stability")
                .setMessage("Keep Screen On prevents sleep during long AI tasks.\n"
                        + "On Xiaomi/HyperOS, set Battery Saver to 'No restrictions' to stop Android from killing the core.")
                .setPositiveButton(keepOn ? "Disable Keep Screen On" : "Enable Keep Screen On",
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                boolean next = !keepOn;
                                activity.applyKeepScreenOn(next);
                                Toast.makeText(activity,
                                        "Keep Screen On: " + (next ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
                            }
                        })
                .setNeutralButton("Battery Settings", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        openBatterySettings(activity);
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private static void openBatterySettings(MainActivity activity) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                i.setData(Uri.parse("package:" + activity.getPackageName()));
                activity.startActivity(i);
                return;
            }
        } catch (Exception ignored) {
        }
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + activity.getPackageName()));
            activity.startActivity(i);
        } catch (Exception e) {
            Toast.makeText(activity, "Cannot open battery settings", Toast.LENGTH_SHORT).show();
        }
    }

    private static void showProxyEnvDialog(final MainActivity activity) {
        final File envFile = new File(activity.getFilesDir(), "usr/etc/profile.d/20-custom-env.sh");
        final EditText input = new EditText(activity);
        input.setHint("export HTTP_PROXY=http://127.0.0.1:7890\nexport HTTPS_PROXY=http://127.0.0.1:7890");
        input.setSingleLine(false);
        input.setMinLines(4);
        if (envFile.isFile()) {
            input.setText(readLogTail(envFile, 40));
        }

        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 20, 40, 8);
        box.addView(input);

        new AlertDialog.Builder(activity)
                .setTitle("Proxy & Custom Env Vars")
                .setMessage("Saved to $PREFIX/etc/profile.d/20-custom-env.sh (restart Core to apply):")
                .setView(box)
                .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        try {
                            File parent = envFile.getParentFile();
                            if (parent != null) parent.mkdirs();
                            try (FileOutputStream fos = new FileOutputStream(envFile)) {
                                fos.write((input.getText().toString() + "\n").getBytes("UTF-8"));
                            }
                            Toast.makeText(activity, "Saved custom env vars. Restart Core to apply.", Toast.LENGTH_LONG).show();
                        } catch (Exception e) {
                            Toast.makeText(activity, "Save failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNeutralButton("Clear", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        if (envFile.exists()) envFile.delete();
                        Toast.makeText(activity, "Cleared custom env vars", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    public static void restartCore(Context context) {
        try {
            Intent intent = new Intent(context, CoreServerService.class);
            intent.setAction(CoreServerService.ACTION_RESTART_CORE);
            context.startService(intent);
            Toast.makeText(context, "Restarting Antigravity core...", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.w(TAG, "Failed to restart core: " + e.getMessage());
        }
    }

    public static void showCoreLogs(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        final String tail = readLogTail(new File(activity.getFilesDir(), "logs/core.log"), 120);
        new AlertDialog.Builder(activity)
                .setTitle("Core Log (last 120 lines)")
                .setMessage(tail)
                .setPositiveButton("Copy", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        try {
                            ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                            if (cm != null) {
                                cm.setPrimaryClip(ClipData.newPlainText("core.log", tail));
                                Toast.makeText(activity, "Copied core.log to clipboard", Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception ignored) {
                        }
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private static void runBackupTool(final MainActivity activity, final String mode,
                                      final String archivePath, final boolean includeHistory) {
        Toast.makeText(activity,
                "export".equals(mode) ? "Creating compressed backup..." : "Restoring backup...",
                Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String result;
                boolean ok = false;
                try {
                    File filesDir = activity.getFilesDir();
                    File prefix = new File(filesDir, "usr");
                    File bash = new File(prefix, "bin/bash");
                    File script = new File(prefix, "bin/agy-backup");
                    if (!script.exists()) {
                        result = "Backup tool not found at " + script.getAbsolutePath();
                    } else {
                        List<String> cmd = new ArrayList<String>();
                        cmd.add(bash.exists() ? bash.getAbsolutePath() : "/system/bin/sh");
                        cmd.add(script.getAbsolutePath());
                        cmd.add(mode);
                        if (archivePath != null && !archivePath.isEmpty()) {
                            cmd.add(archivePath);
                        }
                        if (includeHistory) {
                            cmd.add("--include-history");
                        }
                        ProcessBuilder pb = new ProcessBuilder(cmd);
                        pb.environment().put("HOME", filesDir.getAbsolutePath());
                        pb.environment().put("PREFIX", prefix.getAbsolutePath());
                        pb.environment().put("PATH", new File(prefix, "bin").getAbsolutePath() + ":/system/bin");
                        pb.environment().put("LD_LIBRARY_PATH", new File(prefix, "lib").getAbsolutePath());
                        pb.redirectErrorStream(true);
                        Process p = pb.start();
                        StringBuilder out = new StringBuilder();
                        BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                        String line;
                        while ((line = br.readLine()) != null) {
                            out.append(line).append('\n');
                        }
                        br.close();
                        int code = p.waitFor();
                        ok = (code == 0);
                        result = out.toString().trim();
                        if (result.isEmpty()) {
                            result = ok ? "Completed successfully." : "Exited with code " + code;
                        }
                    }
                } catch (Exception e) {
                    result = "Error: " + e.getMessage();
                }

                final String finalMsg = result;
                final boolean finalOk = ok;
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        AlertDialog.Builder b = new AlertDialog.Builder(activity)
                                .setTitle("export".equals(mode) ? "Backup Result" : "Restore Result")
                                .setMessage(finalMsg)
                                .setPositiveButton("OK", null);
                        if (finalOk && "import".equals(mode)) {
                            b.setNeutralButton("Restart Core", new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface d, int w) {
                                    restartCore(activity);
                                }
                            });
                        }
                        b.show();
                    }
                });
            }
        }, "AgyBackupWorker").start();
    }

    private static void cleanTempDirs(final MainActivity activity) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                long freed = deleteChildren(new File(activity.getFilesDir(), "usr/tmp"))
                        + deleteChildren(new File(activity.getCacheDir(), "ota"));
                final String msg = "Freed " + formatMb(freed) + " of temporary files.";
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(activity, msg, Toast.LENGTH_LONG).show();
                    }
                });
            }
        }, "agy-clean-tmp").start();
    }

    private static long deleteChildren(File dir) {
        if (dir == null || !dir.isDirectory()) return 0;
        long bytes = 0;
        File[] children = dir.listFiles();
        if (children == null) return 0;
        for (File c : children) {
            bytes += deleteRecursive(c);
        }
        return bytes;
    }

    private static long deleteRecursive(File f) {
        long bytes = 0;
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) {
                for (File c : children) {
                    bytes += deleteRecursive(c);
                }
            }
        } else {
            bytes += f.length();
        }
        f.delete();
        return bytes;
    }

    private static long computeSize(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long sum = 0;
        File[] children = f.listFiles();
        if (children != null) {
            for (File c : children) {
                sum += computeSize(c);
            }
        }
        return sum;
    }

    private static String formatMb(long bytes) {
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }

    private static String readLogTail(File logFile, int maxLines) {
        if (!logFile.exists()) {
            return "(core.log not found yet)";
        }
        Deque<String> lines = new ArrayDeque<String>(maxLines + 1);
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(logFile), "UTF-8"))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (lines.size() >= maxLines) {
                    lines.removeFirst();
                }
                lines.addLast(line);
            }
        } catch (Exception e) {
            return "Failed to read core.log: " + e.getMessage();
        }
        if (lines.isEmpty()) {
            return "(core.log is empty)";
        }
        StringBuilder sb = new StringBuilder();
        for (String l : lines) {
            sb.append(l).append('\n');
        }
        return sb.toString();
    }
}
