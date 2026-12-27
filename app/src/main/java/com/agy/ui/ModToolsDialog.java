package com.agy.ui;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.util.Log;
import android.widget.Toast;

import com.agy.core.CoreServerService;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Native Antigravity Mod Tools dialog: 1-tap Backup, Restore, Restart Core,
 * View Core Logs, Clear WebView Cache, and Check for Updates.
 */
public final class ModToolsDialog {

    private static final String TAG = "ModTools";
    private static final String DEFAULT_BACKUP_PATH = "/storage/emulated/0/Documents/agy_mod_backup.tar";

    private ModToolsDialog() {
    }

    public static void show(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        final String[] items = new String[]{
                "Backup Projects & Config (1-tap)",
                "Restore Backup (auto-fix paths)",
                "Restart Core (language_server)",
                "View Core Logs (core.log)",
                "Clear WebView Cache & Reload",
                "Check for Updates (GitHub)"
        };
        new AlertDialog.Builder(activity)
                .setTitle("Antigravity Mod Tools")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        switch (which) {
                            case 0:
                                runBackupTool(activity, "export");
                                break;
                            case 1:
                                runBackupTool(activity, "import");
                                break;
                            case 2:
                                restartCore(activity);
                                break;
                            case 3:
                                showCoreLogs(activity);
                                break;
                            case 4:
                                activity.clearWebCacheAndReload();
                                break;
                            case 5:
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

    private static void runBackupTool(final MainActivity activity, final String mode) {
        Toast.makeText(activity,
                "export".equals(mode) ? "Backing up to Documents..." : "Restoring backup...",
                Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    File filesDir = activity.getFilesDir();
                    File prefix = new File(filesDir, "usr");
                    File backupBin = new File(prefix, "bin/agy-backup");
                    File bashBin = new File(prefix, "bin/bash");
                    if (!backupBin.isFile()) {
                        showResult(activity, "Backup Tool Missing",
                                "agy-backup not installed yet in " + backupBin.getAbsolutePath());
                        return;
                    }
                    String shell = bashBin.canExecute() ? bashBin.getAbsolutePath() : "/system/bin/sh";
                    ProcessBuilder pb = new ProcessBuilder(shell, backupBin.getAbsolutePath(), mode, DEFAULT_BACKUP_PATH);
                    pb.directory(filesDir);
                    pb.redirectErrorStream(true);
                    pb.environment().put("HOME", filesDir.getAbsolutePath());
                    pb.environment().put("PREFIX", prefix.getAbsolutePath());
                    pb.environment().put("PATH", prefix.getAbsolutePath() + "/bin:/system/bin");
                    Process p = pb.start();
                    StringBuilder out = new StringBuilder();
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"))) {
                        String line;
                        while ((line = br.readLine()) != null) {
                            out.append(line).append('\n');
                        }
                    }
                    int code = p.waitFor();
                    String title = code == 0
                            ? ("export".equals(mode) ? "Backup Complete" : "Restore Complete")
                            : "Backup Tool Failed (exit " + code + ")";
                    String msg = out.toString().trim();
                    if (msg.isEmpty()) {
                        msg = code == 0 ? "Done: " + DEFAULT_BACKUP_PATH : "Unknown error";
                    }
                    if (code == 0 && "import".equals(mode)) {
                        msg += "\n\nTap 'Restart Core' to load restored projects and settings.";
                    }
                    showResult(activity, title, msg);
                } catch (Exception e) {
                    showResult(activity, "Backup Error", e.getMessage() != null ? e.getMessage() : e.toString());
                }
            }
        }, "AgyBackupWorker").start();
    }

    private static void showResult(final MainActivity activity, final String title, final String msg) {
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

    private static String readLogTail(File logFile, int maxLines) {
        if (logFile == null || !logFile.isFile()) {
            return "(core.log not found yet)";
        }
        Deque<String> lines = new ArrayDeque<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(logFile), "UTF-8"))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (lines.size() >= maxLines) {
                    lines.removeFirst();
                }
                lines.addLast(line);
            }
        } catch (Exception e) {
            return "Failed to read log: " + e.getMessage();
        }
        StringBuilder sb = new StringBuilder();
        for (String l : lines) {
            sb.append(l).append('\n');
        }
        return sb.length() == 0 ? "(core.log is empty)" : sb.toString();
    }
}
