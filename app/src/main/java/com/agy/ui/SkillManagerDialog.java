package com.agy.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.util.Log;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Native Quick Skills installer & Junk Skill Cleaner dialog.
 * Backs onto $PREFIX/bin/agy-skills so skills are installed directly into
 * ~/.gemini/config/skills/<id>/SKILL.md and junk skills require explicit confirmation.
 */
public final class SkillManagerDialog {

    private static final String TAG = "SkillManager";

    private SkillManagerDialog() {
    }

    public static void show(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        Toast.makeText(activity, "Loading Quick Skills catalog...", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String out = runCli(activity, "list");
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        showCatalogDialog(activity, out);
                    }
                });
            }
        }, "agy-skills-list").start();
    }

    public static void showJunkCleaner(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        Toast.makeText(activity, "Scanning for unused / junk skills...", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String out = runCli(activity, "scan-junk");
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        showJunkConfirmDialog(activity, out);
                    }
                });
            }
        }, "agy-skills-scan").start();
    }

    private static void showCatalogDialog(final MainActivity activity, String jsonOut) {
        try {
            JSONArray arr = new JSONArray(jsonOut);
            final int n = arr.length();
            final String[] ids = new String[n];
            final String[] labels = new String[n];
            final boolean[] checked = new boolean[n];

            for (int i = 0; i < n; i++) {
                JSONObject o = arr.getJSONObject(i);
                ids[i] = o.getString("id");
                String cat = o.optString("category", "");
                String title = o.optString("title", ids[i]);
                boolean inst = o.optBoolean("installed", false);
                labels[i] = "[" + cat + "] " + title + (inst ? " (Installed)" : "");
                checked[i] = false;
            }

            new AlertDialog.Builder(activity)
                    .setTitle("Quick Skills Installer")
                    .setMultiChoiceItems(labels, checked, new DialogInterface.OnMultiChoiceClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which, boolean isChecked) {
                            checked[which] = isChecked;
                        }
                    })
                    .setPositiveButton("Install Selected", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            final List<String> selected = new ArrayList<String>();
                            for (int i = 0; i < n; i++) {
                                if (checked[i]) {
                                    selected.add(ids[i]);
                                }
                            }
                            if (selected.isEmpty()) {
                                Toast.makeText(activity, "No skills selected", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            Toast.makeText(activity, "Installing " + selected.size() + " skill(s)...", Toast.LENGTH_SHORT).show();
                            new Thread(new Runnable() {
                                @Override
                                public void run() {
                                    List<String> cmdArgs = new ArrayList<String>();
                                    cmdArgs.add("install");
                                    cmdArgs.addAll(selected);
                                    final String res = runCli(activity, cmdArgs.toArray(new String[0]));
                                    activity.runOnUiThread(new Runnable() {
                                        @Override
                                        public void run() {
                                            if (activity.isFinishing()) return;
                                            new AlertDialog.Builder(activity)
                                                    .setTitle("Quick Skills")
                                                    .setMessage(res.isEmpty() ? "Installed successfully." : res)
                                                    .setPositiveButton("OK", null)
                                                    .show();
                                        }
                                    });
                                }
                            }, "agy-skills-install").start();
                        }
                    })
                    .setNeutralButton("Clean Junk", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            showJunkCleaner(activity);
                        }
                    })
                    .setNegativeButton("Close", null)
                    .show();
        } catch (Exception e) {
            Log.w(TAG, "Failed to parse skill catalog: " + e.getMessage());
            new AlertDialog.Builder(activity)
                    .setTitle("Quick Skills")
                    .setMessage("Failed to load skill catalog.\n" + jsonOut)
                    .setPositiveButton("OK", null)
                    .show();
        }
    }

    private static void showJunkConfirmDialog(final MainActivity activity, String jsonOut) {
        try {
            JSONArray arr = new JSONArray(jsonOut);
            final int n = arr.length();
            if (n == 0) {
                new AlertDialog.Builder(activity)
                        .setTitle("Clean Unused Skills")
                        .setMessage("No broken, duplicate, or oversized junk skills found. Your skills folder is clean!")
                        .setPositiveButton("OK", null)
                        .show();
                return;
            }
            final String[] paths = new String[n];
            final String[] labels = new String[n];
            final boolean[] checked = new boolean[n];
            for (int i = 0; i < n; i++) {
                JSONObject o = arr.getJSONObject(i);
                paths[i] = o.getString("path");
                String name = o.optString("name", "unknown");
                String reason = o.optString("reason", "");
                long sizeKb = Math.max(1, o.optLong("size", 0) / 1024);
                labels[i] = name + " (" + sizeKb + " KB)\n" + reason;
                checked[i] = true;
            }

            new AlertDialog.Builder(activity)
                    .setTitle("Confirm Delete Junk Skills (" + n + ")")
                    .setMultiChoiceItems(labels, checked, new DialogInterface.OnMultiChoiceClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which, boolean isChecked) {
                            checked[which] = isChecked;
                        }
                    })
                    .setPositiveButton("Delete Selected", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            final List<String> toDelete = new ArrayList<String>();
                            for (int i = 0; i < n; i++) {
                                if (checked[i]) {
                                    toDelete.add(paths[i]);
                                }
                            }
                            if (toDelete.isEmpty()) {
                                return;
                            }
                            new Thread(new Runnable() {
                                @Override
                                public void run() {
                                    List<String> cmdArgs = new ArrayList<String>();
                                    cmdArgs.add("remove");
                                    cmdArgs.addAll(toDelete);
                                    final String res = runCli(activity, cmdArgs.toArray(new String[0]));
                                    activity.runOnUiThread(new Runnable() {
                                        @Override
                                        public void run() {
                                            if (activity.isFinishing()) return;
                                            Toast.makeText(activity,
                                                    res.isEmpty() ? "Cleaned selected skills" : res,
                                                    Toast.LENGTH_LONG).show();
                                        }
                                    });
                                }
                            }, "agy-skills-rm").start();
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        } catch (Exception e) {
            Log.w(TAG, "Failed to parse junk scan: " + e.getMessage());
            Toast.makeText(activity, "Scan failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    static String runCli(MainActivity activity, String... args) {
        try {
            File filesDir = activity.getFilesDir();
            File prefix = new File(filesDir, "usr");
            File bash = new File(prefix, "bin/bash");
            File script = new File(prefix, "bin/agy-skills");
            if (!script.exists()) {
                return "[]";
            }
            List<String> cmd = new ArrayList<String>();
            cmd.add(bash.exists() ? bash.getAbsolutePath() : "/system/bin/sh");
            cmd.add(script.getAbsolutePath());
            for (String a : args) {
                cmd.add(a);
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
                if (out.length() > 0) out.append('\n');
                out.append(line);
            }
            br.close();
            p.waitFor();
            return out.toString().trim();
        } catch (Exception e) {
            Log.w(TAG, "agy-skills error: " + e.getMessage());
            return "";
        }
    }
}
