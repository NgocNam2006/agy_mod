package com.agy.ui;

import android.text.InputType;
import android.util.Log;
import android.util.TypedValue;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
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
 * HyperOS Bottom Sheet Quick Skills installer (individual/category picker,
 * custom URL installer, installed skills manager, and Junk Skill Cleaner).
 */
public final class SkillManagerDialog {

    private static final String TAG = "SkillManager";

    private SkillManagerDialog() {
    }

    public static void show(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        String[] titles = new String[]{
                "Install Individual Skills (All 17+)",
                "Browse by Category",
                "Install Custom Skill from URL",
                "Manage Installed Skills",
                "Clean Junk Skills (Dọn skill rác)"
        };
        String[] subs = new String[]{
                "Pick any 1 or more skills from the full catalog",
                "Code, Database, DevOps, GitHub, Google Gemini, Mobile, Security",
                "Download any single raw SKILL.md directly from GitHub/Web",
                "View sizes and uninstall individual user skills",
                "Scan broken, duplicate, or oversized skills & confirm deletion"
        };
        AgySheet.showActionList(activity, "Quick Skills Manager", "Install & maintain ~/.gemini/config/skills",
                titles, subs, new AgySheet.OnIndexClick() {
                    @Override
                    public void onClick(int which) {
                        switch (which) {
                            case 0: loadAndShowCatalog(activity, null); break;
                            case 1: loadAndShowCategoryPicker(activity); break;
                            case 2: showCustomUrlInstaller(activity); break;
                            case 3: showInstalledSkillsManager(activity); break;
                            case 4: showJunkCleaner(activity); break;
                            default: break;
                        }
                    }
                });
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
                        if (!activity.isFinishing()) showCatalogSheet(activity, out, categoryFilter);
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
                            AgySheet.showActionList(activity, "Skill Categories", "Choose a category",
                                    catArr, null, new AgySheet.OnIndexClick() {
                                        @Override
                                        public void onClick(int which) {
                                            showCatalogSheet(activity, out, catArr[which]);
                                        }
                                    });
                        } catch (Exception e) {
                            Toast.makeText(activity, "Failed to load categories", Toast.LENGTH_SHORT).show();
                        }
                    }
                });
            }
        }, "agy-skills-cats").start();
    }

    private static void showCustomUrlInstaller(final MainActivity activity) {
        AgySheet sheet = AgySheet.create(activity, "Install Custom Skill", "From raw SKILL.md URL");
        int d = sheet.dp(1);

        TextView hint = new TextView(activity);
        hint.setText("Enter a short skill folder name and a raw SKILL.md URL:");
        hint.setTextColor(AgySheet.COLOR_MUTED);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        hint.setPadding(0, 0, 0, 10 * d);
        sheet.body().addView(hint);

        final EditText nameInput = new EditText(activity);
        nameInput.setHint("Skill name (e.g. nextjs-pro)");
        nameInput.setTextColor(AgySheet.COLOR_TEXT);
        nameInput.setHintTextColor(AgySheet.COLOR_MUTED);
        nameInput.setInputType(InputType.TYPE_CLASS_TEXT);
        nameInput.setPadding(12 * d, 10 * d, 12 * d, 10 * d);
        nameInput.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nlp.bottomMargin = 8 * d;
        nameInput.setLayoutParams(nlp);
        sheet.body().addView(nameInput);

        final EditText urlInput = new EditText(activity);
        urlInput.setHint("https://raw.githubusercontent.com/.../SKILL.md");
        urlInput.setTextColor(AgySheet.COLOR_TEXT);
        urlInput.setHintTextColor(AgySheet.COLOR_MUTED);
        urlInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        urlInput.setPadding(12 * d, 10 * d, 12 * d, 10 * d);
        urlInput.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        sheet.body().addView(urlInput);

        sheet.addSecondaryButton(activity, "Cancel", null);
        sheet.addPrimaryButton(activity, "Install", new Runnable() {
            @Override
            public void run() {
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
                                AgySheet.showMessage(activity, "Custom Skill", name,
                                        res.isEmpty() ? "Installed successfully." : res, null, null);
                            }
                        });
                    }
                }, "agy-skill-url").start();
            }
        });
        sheet.show();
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
                                AgySheet.showMessage(activity, "Installed User Skills", null,
                                        "No custom skills installed in ~/.gemini/config/skills/ yet.", null, null);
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
                            AgySheet.showMultiChoice(activity, "Installed Skills (" + n + ")",
                                    "Select skills to uninstall", labels, checked,
                                    "Uninstall Selected", true, "Close", null,
                                    new AgySheet.OnMultiConfirm() {
                                        @Override
                                        public void onConfirm(boolean[] sel) {
                                            final List<String> rm = new ArrayList<String>();
                                            for (int i = 0; i < n; i++) if (sel[i]) rm.add(paths[i]);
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
                                    });
                        } catch (Exception e) {
                            Toast.makeText(activity, "Failed to list installed skills", Toast.LENGTH_SHORT).show();
                        }
                    }
                });
            }
        }, "agy-skills-installed").start();
    }

    public static void showJunkCleaner(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        Toast.makeText(activity, "Scanning for unused / junk skills...", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String out = runCli(activity, "scan-junk");
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!activity.isFinishing()) showJunkConfirmSheet(activity, out);
                    }
                });
            }
        }, "agy-skills-scan").start();
    }

    private static void showCatalogSheet(final MainActivity activity, String jsonOut, String categoryFilter) {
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
                labels[i] = (categoryFilter == null ? "[" + cat + "] " : "") + title + (inst ? "  ✓" : "");
                checked[i] = false;
            }

            AgySheet.showMultiChoice(activity,
                    categoryFilter == null ? "Select Skills to Install" : "Category: " + categoryFilter,
                    "Tap any skill to select individually",
                    labels, checked,
                    "Install Selected", false,
                    "Clean Junk", new Runnable() {
                        @Override
                        public void run() {
                            showJunkCleaner(activity);
                        }
                    },
                    new AgySheet.OnMultiConfirm() {
                        @Override
                        public void onConfirm(boolean[] sel) {
                            final List<String> selected = new ArrayList<String>();
                            for (int i = 0; i < n; i++) if (sel[i]) selected.add(ids[i]);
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
                                            AgySheet.showMessage(activity, "Quick Skills", null,
                                                    res.isEmpty() ? "Installed successfully." : res, null, null);
                                        }
                                    });
                                }
                            }, "agy-skills-install").start();
                        }
                    });
        } catch (Exception e) {
            Log.w(TAG, "Failed to parse skill catalog: " + e.getMessage());
            AgySheet.showMessage(activity, "Quick Skills", "Error",
                    "Failed to load skill catalog.\n" + jsonOut, null, null);
        }
    }

    private static void showJunkConfirmSheet(final MainActivity activity, String jsonOut) {
        try {
            JSONArray arr = new JSONArray(jsonOut);
            final int n = arr.length();
            if (n == 0) {
                AgySheet.showMessage(activity, "Clean Unused Skills", "All Clean",
                        "No broken, duplicate, or oversized junk skills found. Your skills folder is clean!",
                        null, null);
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
                labels[i] = name + " (" + sizeKb + " KB) — " + reason;
                checked[i] = true;
            }

            AgySheet.showMultiChoice(activity, "Confirm Delete Junk Skills (" + n + ")",
                    "Review and confirm items to remove",
                    labels, checked,
                    "Delete Selected", true,
                    "Cancel", null,
                    new AgySheet.OnMultiConfirm() {
                        @Override
                        public void onConfirm(boolean[] sel) {
                            final List<String> toDelete = new ArrayList<String>();
                            for (int i = 0; i < n; i++) if (sel[i]) toDelete.add(paths[i]);
                            if (toDelete.isEmpty()) return;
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
                                            Toast.makeText(activity,
                                                    res.isEmpty() ? "Cleaned selected skills" : res,
                                                    Toast.LENGTH_LONG).show();
                                        }
                                    });
                                }
                            }, "agy-skills-rm").start();
                        }
                    });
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
            if (!script.exists()) return "[]";
            List<String> cmd = new ArrayList<String>();
            cmd.add(bash.exists() ? bash.getAbsolutePath() : "/system/bin/sh");
            cmd.add(script.getAbsolutePath());
            for (String a : args) cmd.add(a);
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
