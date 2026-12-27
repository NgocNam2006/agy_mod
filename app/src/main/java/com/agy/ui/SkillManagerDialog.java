package com.agy.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.text.InputType;
import android.util.Log;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Native Quick Skills installer (category/individual picker, custom URL installer,
 * installed skills manager, and interactive Junk Skill Cleaner).
 */
public final class SkillManagerDialog {

    private static final String TAG = "SkillManager";

    private SkillManagerDialog() {
    }

    public static void show(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        final String[] modes = new String[]{
                "Install Individual Skills (All 17+)",
                "Browse by Category (Code / DB / GitHub / Gemini...)",
                "Install Custom Skill from URL (SKILL.md)",
                "Manage Installed Skills (View / Uninstall)",
                "Clean Junk Skills (Scan & Confirm)"
        };
        new AlertDialog.Builder(activity)
                .setTitle("Quick Skills Manager")
                .setItems(modes, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        switch (which) {
                            case 0:
                                loadAndShowCatalog(activity, null);
                                break;
                            case 1:
                                loadAndShowCategoryPicker(activity);
                                break;
                            case 2:
                                showCustomUrlInstaller(activity);
                                break;
                            case 3:
                                showInstalledSkillsManager(activity);
                                break;
                            case 4:
                                showJunkCleaner(activity);
                                break;
                            default:
                                break;
                        }
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private static void loadAndShowCatalog(final MainActivity activity, final String categoryFilter) {
        Toast.makeText(activity, "Loading skills catalog...", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String out = runCli(activity, "list");
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        showCatalogDialog(activity, out, categoryFilter);
                    }
                });
            }
        }, "agy-skills-list").start();
    }

    private static void loadAndShowCategoryPicker(final MainActivity activity) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String out = runCli(activity, "list");
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        try {
                            JSONArray arr = new JSONArray(out);
                            Set<String> cats = new LinkedHashSet<String>();
                            for (int i = 0; i < arr.length(); i++) {
                                String c = arr.getJSONObject(i).optString("category", "Other");
                                if (!c.isEmpty()) cats.add(c);
                            }
                            final String[] catArr = cats.toArray(new String[0]);
                            new AlertDialog.Builder(activity)
                                    .setTitle("Select Skill Category")
                                    .setItems(catArr, new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface d, int which) {
                                            showCatalogDialog(activity, out, catArr[which]);
                                        }
                                    })
                                    .setNegativeButton("Back", new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface d, int w) {
                                            show(activity);
                                        }
                                    })
                                    .show();
                        } catch (Exception e) {
                            Toast.makeText(activity, "Failed to load categories", Toast.LENGTH_SHORT).show();
                        }
                    }
                });
            }
        }, "agy-skills-cats").start();
    }

    private static void showCustomUrlInstaller(final MainActivity activity) {
        final EditText nameInput = new EditText(activity);
        nameInput.setHint("Skill name (e.g. my-nextjs-skill)");
        nameInput.setInputType(InputType.TYPE_CLASS_TEXT);

        final EditText urlInput = new EditText(activity);
        urlInput.setHint("https://raw.githubusercontent.com/.../SKILL.md");
        urlInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);

        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(44, 20, 44, 8);
        box.addView(nameInput);
        box.addView(urlInput);

        new AlertDialog.Builder(activity)
                .setTitle("Install Single Skill from URL")
                .setMessage("Download any raw SKILL.md directly into ~/.gemini/config/skills/:")
                .setView(box)
                .setPositiveButton("Install", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        final String name = nameInput.getText().toString().trim();
                        final String url = urlInput.getText().toString().trim();
                        if (name.isEmpty() || url.isEmpty()) {
                            Toast.makeText(activity, "Please enter both name and URL", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        Toast.makeText(activity, "Downloading skill " + name + "...", Toast.LENGTH_SHORT).show();
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                final String res = runCli(activity, "install-url", name, url);
                                activity.runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        if (activity.isFinishing()) return;
                                        new AlertDialog.Builder(activity)
                                                .setTitle("Custom Skill")
                                                .setMessage(res.isEmpty() ? "Done." : res)
                                                .setPositiveButton("OK", null)
                                                .show();
                                    }
                                });
                            }
                        }, "agy-skill-url").start();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static void showInstalledSkillsManager(final MainActivity activity) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String out = runCli(activity, "installed");
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        try {
                            JSONArray arr = new JSONArray(out);
                            final int n = arr.length();
                            if (n == 0) {
                                new AlertDialog.Builder(activity)
                                        .setTitle("Installed User Skills")
                                        .setMessage("No custom skills installed in ~/.gemini/config/skills/ yet.")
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
                                long kb = Math.max(1, o.optLong("size", 0) / 1024);
                                labels[i] = o.optString("name", "?") + " (" + kb + " KB)";
                                checked[i] = false;
                            }
                            new AlertDialog.Builder(activity)
                                    .setTitle("Installed Skills (" + n + ") — Select to Uninstall")
                                    .setMultiChoiceItems(labels, checked, new DialogInterface.OnMultiChoiceClickListener() {
                                        @Override
                                        public void onClick(DialogInterface d, int which, boolean isChecked) {
                                            checked[which] = isChecked;
                                        }
                                    })
                                    .setPositiveButton("Uninstall Selected", new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface d, int w) {
                                            final List<String> rm = new ArrayList<String>();
                                            for (int i = 0; i < n; i++) {
                                                if (checked[i]) rm.add(paths[i]);
                                            }
                                            if (rm.isEmpty()) return;
                                            new Thread(new Runnable() {
                                                @Override
                                                public void run() {
                                                    List<String> cmd = new ArrayList<String>();
                                                    cmd.add("remove");
                                                    cmd.addAll(rm);
                                                    final String res = runCli(activity, cmd.toArray(new String[0]));
                                                    activity.runOnUiThread(new Runnable() {
                                                        @Override
                                                        public void run() {
                                                            Toast.makeText(activity,
                                                                    res.isEmpty() ? "Uninstalled selected skills" : res,
                                                                    Toast.LENGTH_LONG).show();
                                                        }
                                                    });
                                                }
                                            }, "agy-skill-uninst").start();
                                        }
                                    })
                                    .setNegativeButton("Close", null)
                                    .show();
                        } catch (Exception e) {
                            Toast.makeText(activity, "Failed to list installed skills", Toast.LENGTH_SHORT).show();
                        }
                    }
                });
            }
        }, "agy-skills-installed").start();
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

    private static void showCatalogDialog(final MainActivity activity, String jsonOut, String categoryFilter) {
        try {
            JSONArray rawArr = new JSONArray(jsonOut);
            List<JSONObject> filtered = new ArrayList<JSONObject>();
            for (int i = 0; i < rawArr.length(); i++) {
                JSONObject o = rawArr.getJSONObject(i);
                if (categoryFilter == null || categoryFilter.equalsIgnoreCase(o.optString("category", ""))) {
                    filtered.add(o);
                }
            }
            final int n = filtered.size();
            final String[] ids = new String[n];
            final String[] labels = new String[n];
            final boolean[] checked = new boolean[n];

            for (int i = 0; i < n; i++) {
                JSONObject o = filtered.get(i);
                ids[i] = o.getString("id");
                String cat = o.optString("category", "");
                String title = o.optString("title", ids[i]);
                boolean inst = o.optBoolean("installed", false);
                labels[i] = (categoryFilter == null ? "[" + cat + "] " : "") + title + (inst ? " ✓" : "");
                checked[i] = false;
            }

            String dialogTitle = categoryFilter == null
                    ? "Select Skills to Install"
                    : "Category: " + categoryFilter;

            new AlertDialog.Builder(activity)
                    .setTitle(dialogTitle)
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
