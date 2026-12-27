package com.agy.ui;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.InputType;
import android.util.Log;
import android.widget.EditText;
import android.widget.LinearLayout;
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
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

/**
 * Native Antigravity Mod Tools dialog: Quick Skills, multi-snapshot Backup/Restore,
 * Git Sync, System Health, Keep Screen On / Battery settings, UI Scale, Proxy/Env,
 * Restart Core, View Core Logs, Clear WebView Cache, and OTA Update.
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
        boolean keepOn = DesktopModePrefs.isKeepScreenOn(activity);
        int uiScale = DesktopModePrefs.getUiScale(activity);
        final String[] items = new String[]{
                "Quick Skills & Clean Junk",
                "Backup Projects & Config (.tar.gz)",
                "Restore Backup (Pick Snapshot)",
                "Git Sync Skills & Rules (1-tap)",
                "System Health & Storage",
                "UI Scale / Zoom (" + uiScale + "%)",
                "Keep Screen On: " + (keepOn ? "ON" : "OFF") + " / Battery",
                "Proxy & Custom Env Vars",
                "Restart Core (language_server)",
                "View Core Logs (core.log)",
                "Clear WebView Cache & Reload",
                "GitHub Update (OTA) — v" + BuildConfig.APP_VERSION_NAME
        };
        new AlertDialog.Builder(activity)
                .setTitle("Antigravity Mod Tools")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        switch (which) {
                            case 0:
                                SkillManagerDialog.show(activity);
                                break;
                            case 1:
                                showBackupOptions(activity);
                                break;
                            case 2:
                                showRestorePicker(activity);
                                break;
                            case 3:
                                showGitSyncDialog(activity);
                                break;
                            case 4:
                                showSystemHealth(activity);
                                break;
                            case 5:
                                showUiScalePicker(activity);
                                break;
                            case 6:
                                showPowerAndBatteryDialog(activity);
                                break;
                            case 7:
                                showProxyEnvDialog(activity);
                                break;
                            case 8:
                                restartCore(activity);
                                break;
                            case 9:
                                showCoreLogs(activity);
                                break;
                            case 10:
                                activity.clearWebCacheAndReload();
                                break;
                            case 11:
                                UpdateChecker.checkNow(activity, true);
                                break;
                            default:
                                break;
                        }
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
                String rishStatus = checkRishStatus(filesDir);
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

    private static String checkRishStatus(File filesDir) {
        try {
            File rish = new File(filesDir, "usr/bin/rish");
            if (!rish.exists()) return "Not installed";
            Process p = new ProcessBuilder(rish.getAbsolutePath(), "-c", "id -u").start();
            BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line = br.readLine();
            br.close();
            int code = p.waitFor();
            return (code == 0 && line != null && !line.trim().isEmpty())
                    ? "Active (uid=" + line.trim() + ")"
                    : "Not running";
        } catch (Exception e) {
            return "Unavailable";
        }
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
