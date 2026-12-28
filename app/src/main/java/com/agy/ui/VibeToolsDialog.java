package com.agy.ui;

import android.graphics.Color;
import android.graphics.Typeface;
import android.text.InputType;
import android.util.Base64;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Vibe Coding & Dev Suite (HyperOS Bottom Sheets):
 *   1. Git Checkpoint & 1-Tap Rollback (status, diff, commit, reset --hard, push)
 *   2. 1-Tap Project Scaffolder (HTML/Tailwind, React+Vite, Express, FastAPI, Portfolio)
 *   3. .env & API Keys Vault (chmod 600 JSON vault + 1-tap inject into project .env)
 */
public final class VibeToolsDialog {

    private static final String DOCS_DIR = "/storage/emulated/0/Documents";

    private VibeToolsDialog() {
    }

    // =========================================================================
    // 1. GIT CHECKPOINT & 1-TAP ROLLBACK
    // =========================================================================

    public static void showGitCheckpoint(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<File> repos = discoverGitRepos(activity);
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        if (repos.isEmpty()) {
                            AgySheet.showMessage(activity,
                                    ModLang.t(activity, "Git Checkpoint & Rollback", "Git Checkpoint & Rollback"),
                                    null,
                                    ModLang.t(activity,
                                            "Chưa tìm thấy repo Git nào trong Documents hoặc scratch.\nBạn có thể tạo dự án mới bằng Project Scaffolder hoặc chạy `git init`.",
                                            "No Git repositories found in Documents or scratch.\nCreate one via Project Scaffolder or run `git init`."),
                                    ModLang.t(activity, "Mở Scaffolder", "Open Scaffolder"),
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            showProjectScaffolder(activity);
                                        }
                                    });
                            return;
                        }
                        if (repos.size() == 1) {
                            showRepoCheckpointSheet(activity, repos.get(0));
                            return;
                        }
                        String[] labels = new String[repos.size()];
                        String[] subs = new String[repos.size()];
                        for (int i = 0; i < repos.size(); i++) {
                            labels[i] = repos.get(i).getName();
                            subs[i] = repos.get(i).getAbsolutePath();
                        }
                        AgySheet.showActionList(activity,
                                ModLang.t(activity, "Chọn Repo Git", "Select Git Repository"),
                                repos.size() + " repos",
                                labels, subs,
                                new AgySheet.OnIndexClick() {
                                    @Override
                                    public void onClick(int which) {
                                        showRepoCheckpointSheet(activity, repos.get(which));
                                    }
                                });
                    }
                });
            }
        }, "agy-git-scan").start();
    }

    private static void showRepoCheckpointSheet(final MainActivity activity, final File repoDir) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String path = repoDir.getAbsolutePath();
                final String branch = runGit(activity, repoDir, "rev-parse --abbrev-ref HEAD").trim();
                final String status = runGit(activity, repoDir, "status -s").trim();
                final String diffStat = runGit(activity, repoDir, "diff --stat").trim();
                final String log = runGit(activity, repoDir, "log -n 4 --oneline").trim();

                final StringBuilder summary = new StringBuilder();
                summary.append("Path: ").append(path).append("\n");
                summary.append("Branch: ").append(branch.isEmpty() ? "(unborn)" : branch).append("\n\n");
                summary.append("--- Working Tree (git status -s) ---\n");
                summary.append(status.isEmpty() ? "(Clean — no uncommitted changes)\n" : status + "\n");
                if (!diffStat.isEmpty()) {
                    summary.append("\n--- Diff Stat ---\n").append(diffStat).append("\n");
                }
                summary.append("\n--- Recent Checkpoints ---\n");
                summary.append(log.isEmpty() ? "(No commits yet)" : log);

                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        final AgySheet sheet = AgySheet.create(
                                activity,
                                "Git: " + repoDir.getName(),
                                "Branch: " + (branch.isEmpty() ? "init" : branch));
                        int d = sheet.dp(1);
                        LinearLayout body = sheet.body();

                        TextView info = new TextView(activity);
                        info.setText(summary.toString());
                        info.setTextColor(AgySheet.COLOR_TEXT);
                        info.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                        info.setTypeface(Typeface.MONOSPACE);
                        info.setTextIsSelectable(true);
                        info.setPadding(11 * d, 10 * d, 11 * d, 10 * d);
                        info.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
                        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        ilp.bottomMargin = 10 * d;
                        info.setLayoutParams(ilp);
                        body.addView(info);

                        final EditText msgInput = new EditText(activity);
                        String ts = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
                        msgInput.setHint("checkpoint: " + ts);
                        msgInput.setSingleLine(true);
                        msgInput.setTextColor(AgySheet.COLOR_TEXT);
                        msgInput.setHintTextColor(AgySheet.COLOR_MUTED);
                        msgInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                        msgInput.setPadding(11 * d, 9 * d, 11 * d, 9 * d);
                        msgInput.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
                        body.addView(msgInput);

                        sheet.addDangerButton(activity, ModLang.t(activity, "Rollback", "Rollback"), new Runnable() {
                            @Override
                            public void run() {
                                confirmRollback(activity, repoDir, status.isEmpty());
                            }
                        });
                        sheet.addSecondaryButton(activity, "Push", new Runnable() {
                            @Override
                            public void run() {
                                runGitPush(activity, repoDir);
                            }
                        });
                        sheet.addPrimaryButton(activity, ModLang.t(activity, "Lưu Checkpoint", "Save Checkpoint"), new Runnable() {
                            @Override
                            public void run() {
                                String m = msgInput.getText().toString().trim();
                                if (m.isEmpty()) m = "checkpoint: " + ts;
                                runGitCheckpointSave(activity, repoDir, m);
                            }
                        });
                        sheet.show();
                    }
                });
            }
        }, "agy-git-info").start();
    }

    private static void runGitCheckpointSave(final MainActivity activity, final File repoDir, final String msg) {
        Toast.makeText(activity, ModLang.t(activity, "Đang lưu checkpoint...", "Saving checkpoint..."), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String safeMsg = msg.replace("'", "'\"'\"'");
                String cmd = "git config user.name >/dev/null 2>&1 || git config user.name 'Antigravity Dev'; "
                        + "git config user.email >/dev/null 2>&1 || git config user.email 'dev@antigravity.local'; "
                        + "git add -A && git commit -m '" + safeMsg + "'";
                final String out = runBashIn(activity, repoDir, cmd);
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        AgySheet.showMessage(activity,
                                ModLang.t(activity, "Kết quả Checkpoint", "Checkpoint Result"),
                                repoDir.getName(), out.trim().isEmpty() ? "Done!" : out.trim(),
                                null, null);
                    }
                });
            }
        }, "agy-git-commit").start();
    }

    private static void confirmRollback(final MainActivity activity, final File repoDir, final boolean workingTreeClean) {
        String title = ModLang.t(activity, "Xác nhận Rollback 1 chạm?", "Confirm 1-Tap Rollback?");
        String body = workingTreeClean
                ? ModLang.t(activity,
                        "Working tree đang sạch. Bạn muốn quay về commit trước đó (git reset --hard HEAD~1) không?\nHành động này sẽ bỏ commit gần nhất.",
                        "Working tree is clean. Reset to previous commit (git reset --hard HEAD~1)?")
                : ModLang.t(activity,
                        "Hủy toàn bộ thay đổi chưa lưu và khôi phục về checkpoint gần nhất (git reset --hard HEAD && git clean -fd)?",
                        "Discard all uncommitted changes and restore last checkpoint (git reset --hard HEAD && git clean -fd)?");
        AgySheet.showConfirm(activity, title, body,
                ModLang.t(activity, "Rollback ngay", "Rollback Now"), true,
                new Runnable() {
                    @Override
                    public void run() {
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                String cmd = workingTreeClean
                                        ? "git reset --hard HEAD~1"
                                        : "git reset --hard HEAD && git clean -fd";
                                final String out = runBashIn(activity, repoDir, cmd);
                                activity.runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        Toast.makeText(activity,
                                                ModLang.t(activity, "Đã Rollback thành công!", "Rollback complete!"),
                                                Toast.LENGTH_SHORT).show();
                                        AgySheet.showMessage(activity, "Rollback Result", repoDir.getName(),
                                                out.trim().isEmpty() ? "OK" : out.trim(), null, null);
                                    }
                                });
                            }
                        }, "agy-git-reset").start();
                    }
                });
    }

    private static void runGitPush(final MainActivity activity, final File repoDir) {
        Toast.makeText(activity, ModLang.t(activity, "Đang đẩy lên remote...", "Pushing to remote..."), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                File tokFile = new File(activity.getFilesDir(), ".gemini/config/github_token");
                String tok = readTextFile(tokFile).trim();
                String cert = new File(activity.getFilesDir(), "usr/etc/tls/cert.pem").getAbsolutePath();
                String authFlag = "";
                if (!tok.isEmpty()) {
                    String b64 = Base64.encodeToString(("x-access-token:" + tok).getBytes(), Base64.NO_WRAP);
                    authFlag = " -c 'http.extraheader=AUTHORIZATION: basic " + b64 + "'";
                }
                String cmd = "git -c 'http.sslcainfo=" + cert + "'" + authFlag + " push 2>&1";
                final String out = runBashIn(activity, repoDir, cmd);
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        AgySheet.showMessage(activity, "Git Push", repoDir.getName(),
                                out.trim().isEmpty() ? "Pushed successfully!" : out.trim(), null, null);
                    }
                });
            }
        }, "agy-git-push").start();
    }

    // =========================================================================
    // 2. 1-TAP PROJECT SCAFFOLDER
    // =========================================================================

    public static void showProjectScaffolder(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final String[] names = new String[]{
                "HTML + Tailwind Single Page",
                "React + Vite App",
                "Node.js Express API",
                "Python FastAPI Backend",
                "Static Portfolio Starter"
        };
        final String[] descs = new String[]{
                "index.html + Tailwind CDN + app.js + git init",
                "package.json + vite.config.js + src/App.jsx + git init",
                "package.json + server.js (port 3000) + .env.example + git init",
                "main.py + requirements.txt (port 8000) + git init",
                "Responsive dark portfolio HTML/CSS/JS + git init"
        };
        AgySheet.showActionList(activity,
                ModLang.t(activity, "Khởi tạo dự án 1 chạm (Scaffolder)", "1-Tap Project Scaffolder"),
                ModLang.t(activity, "Tạo khung dự án chuẩn + git init trong Documents/", "Generate starter project + git init in Documents/"),
                names, descs,
                new AgySheet.OnIndexClick() {
                    @Override
                    public void onClick(final int which) {
                        promptProjectName(activity, which, names[which]);
                    }
                });
    }

    private static void promptProjectName(final MainActivity activity, final int templateIdx, final String templateName) {
        final AgySheet sheet = AgySheet.create(activity,
                ModLang.t(activity, "Đặt tên dự án", "Project Name"),
                templateName);
        int d = sheet.dp(1);

        final EditText nameInput = new EditText(activity);
        nameInput.setHint("my-vibe-app");
        nameInput.setSingleLine(true);
        nameInput.setTextColor(AgySheet.COLOR_TEXT);
        nameInput.setHintTextColor(AgySheet.COLOR_MUTED);
        nameInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        nameInput.setPadding(12 * d, 10 * d, 12 * d, 10 * d);
        nameInput.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        sheet.body().addView(nameInput);

        TextView note = new TextView(activity);
        note.setText(ModLang.t(activity,
                "Thư mục tạo tại: /storage/emulated/0/Documents/<tên-dự-án>",
                "Will create at: /storage/emulated/0/Documents/<project-name>"));
        note.setTextColor(AgySheet.COLOR_MUTED);
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        note.setPadding(2 * d, 8 * d, 2 * d, 0);
        sheet.body().addView(note);

        sheet.addPrimaryButton(activity, ModLang.t(activity, "Tạo & Mở Prompt", "Create & Prompt AI"), new Runnable() {
            @Override
            public void run() {
                String raw = nameInput.getText().toString().trim();
                String clean = raw.replaceAll("[^a-zA-Z0-9_-]", "-").replaceAll("-+", "-");
                if (clean.isEmpty()) clean = "vibe-app-" + (System.currentTimeMillis() % 10000);
                createScaffoldProject(activity, templateIdx, templateName, clean);
            }
        });
        sheet.show();
    }

    private static void createScaffoldProject(final MainActivity activity, final int templateIdx,
                                              final String templateName, final String projectName) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                File dir = new File(DOCS_DIR, projectName);
                try {
                    dir.mkdirs();
                    writeFile(new File(dir, ".gitignore"),
                            "node_modules/\n__pycache__/\n.venv/\ndist/\n.env\n.DS_Store\n");
                    writeFile(new File(dir, "README.md"),
                            "# " + projectName + "\n\nScaffolded with Antigravity Mod (" + templateName + ").\n");

                    if (templateIdx == 0) {
                        writeFile(new File(dir, "index.html"),
                                "<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n  <meta charset=\"UTF-8\">\n"
                                + "  <meta name=\"viewport\" content=\"width=device-width,initial-scale=1.0\">\n"
                                + "  <title>" + projectName + "</title>\n"
                                + "  <script src=\"https://cdn.tailwindcss.com\"></script>\n"
                                + "</head>\n<body class=\"bg-slate-950 text-slate-100 min-h-screen flex items-center justify-center p-6\">\n"
                                + "  <main class=\"max-w-lg w-full bg-slate-900 border border-slate-800 rounded-2xl p-6\">\n"
                                + "    <h1 class=\"text-2xl font-bold text-sky-400\">" + projectName + "</h1>\n"
                                + "    <p class=\"text-slate-400 mt-2\">Ready for vibe coding.</p>\n"
                                + "  </main>\n  <script src=\"app.js\"></script>\n</body>\n</html>\n");
                        writeFile(new File(dir, "app.js"), "console.log('" + projectName + " loaded');\n");
                    } else if (templateIdx == 1) {
                        writeFile(new File(dir, "package.json"),
                                "{\n  \"name\": \"" + projectName + "\",\n  \"private\": true,\n  \"version\": \"0.1.0\",\n"
                                + "  \"type\": \"module\",\n  \"scripts\": {\"dev\": \"vite --host 127.0.0.1 --port 5173\", \"build\": \"vite build\"},\n"
                                + "  \"dependencies\": {\"react\": \"^18.3.1\", \"react-dom\": \"^18.3.1\"},\n"
                                + "  \"devDependencies\": {\"@vitejs/plugin-react\": \"^4.3.1\", \"vite\": \"^5.4.0\"}\n}\n");
                        writeFile(new File(dir, "index.html"),
                                "<!DOCTYPE html>\n<html><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1.0\"><title>"
                                + projectName + "</title></head><body><div id=\"root\"></div><script type=\"module\" src=\"/src/main.jsx\"></script></body></html>\n");
                        File src = new File(dir, "src");
                        src.mkdirs();
                        writeFile(new File(src, "main.jsx"),
                                "import React from 'react';\nimport ReactDOM from 'react-dom/client';\nimport App from './App.jsx';\nReactDOM.createRoot(document.getElementById('root')).render(<App />);\n");
                        writeFile(new File(src, "App.jsx"),
                                "export default function App() {\n  return <div style={{padding:24,fontFamily:'sans-serif'}}><h1>" + projectName + "</h1></div>;\n}\n");
                    } else if (templateIdx == 2) {
                        writeFile(new File(dir, "package.json"),
                                "{\n  \"name\": \"" + projectName + "\",\n  \"version\": \"1.0.0\",\n"
                                + "  \"scripts\": {\"dev\": \"node server.js\"},\n  \"dependencies\": {\"express\": \"^4.19.2\"}\n}\n");
                        writeFile(new File(dir, "server.js"),
                                "const express = require('express');\nconst app = express();\napp.use(express.json());\n"
                                + "app.get('/api/health', (req, res) => res.json({ ok: true, app: '" + projectName + "' }));\n"
                                + "app.listen(3000, '127.0.0.1', () => console.log('API running on http://127.0.0.1:3000'));\n");
                        writeFile(new File(dir, ".env.example"), "PORT=3000\n");
                    } else if (templateIdx == 3) {
                        writeFile(new File(dir, "requirements.txt"), "fastapi\nuvicorn\n");
                        writeFile(new File(dir, "main.py"),
                                "from fastapi import FastAPI\n\napp = FastAPI(title=\"" + projectName + "\")\n\n"
                                + "@app.get(\"/api/health\")\ndef health():\n    return {\"ok\": True, \"app\": \"" + projectName + "\"}\n");
                    } else {
                        writeFile(new File(dir, "index.html"),
                                "<!DOCTYPE html>\n<html lang=\"en\"><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1.0\"><title>"
                                + projectName + " — Portfolio</title><link rel=\"stylesheet\" href=\"style.css\"></head><body>"
                                + "<header><h1>" + projectName + "</h1><p>Developer &amp; Builder</p></header></body></html>\n");
                        writeFile(new File(dir, "style.css"),
                                "body{margin:0;background:#0b1120;color:#f8fafc;font-family:system-ui,sans-serif;display:grid;place-items:center;min-height:100vh}header{text-align:center}\n");
                    }

                    runBashIn(activity, dir,
                            "git init && git config user.name 'Antigravity Dev' && git config user.email 'dev@antigravity.local' && git add -A && git commit -m 'chore: initial scaffold'");

                    final String absPath = dir.getAbsolutePath();
                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            activity.insertChatPrompt(
                                    "I just created a new " + templateName + " project at `" + absPath + "`. Let's build it! First, inspect the files and ask what features I want to add.");
                            Toast.makeText(activity,
                                    ModLang.t(activity, "Đã tạo dự án tại " + absPath, "Created project at " + absPath),
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                } catch (final Exception e) {
                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(activity, "Scaffold failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }, "agy-scaffold").start();
    }

    // =========================================================================
    // 3. .ENV & API KEYS VAULT
    // =========================================================================

    public static void showEnvVault(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final File vaultFile = new File(activity.getFilesDir(), ".gemini/config/env_vault.json");
        final Map<String, String> entries = loadVault(vaultFile);

        final AgySheet sheet = AgySheet.create(
                activity,
                ModLang.t(activity, "Kho .env & API Keys Vault", ".env & API Keys Vault"),
                entries.size() + ModLang.t(activity, " khóa đã lưu (chmod 600)", " keys stored (chmod 600)"));
        int d = sheet.dp(1);
        LinearLayout body = sheet.body();

        if (entries.isEmpty()) {
            TextView empty = new TextView(activity);
            empty.setText(ModLang.t(activity,
                    "Chưa có API Key nào.\nBấm '+ Thêm Key' để lưu GEMINI_API_KEY, OPENAI_API_KEY, SUPABASE_URL... rồi bơm 1 chạm vào file .env của dự án.",
                    "No keys saved yet.\nTap '+ Add Key' to store GEMINI_API_KEY, OPENAI_API_KEY, SUPABASE_URL... and inject into any project's .env."));
            empty.setTextColor(AgySheet.COLOR_MUTED);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            empty.setPadding(12 * d, 12 * d, 12 * d, 12 * d);
            empty.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
            body.addView(empty);
        } else {
            for (final Map.Entry<String, String> kv : entries.entrySet()) {
                LinearLayout row = new LinearLayout(activity);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(12 * d, 10 * d, 12 * d, 10 * d);
                row.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = 6 * d;
                row.setLayoutParams(rlp);

                LinearLayout col = new LinearLayout(activity);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                TextView kTv = new TextView(activity);
                kTv.setText(kv.getKey());
                kTv.setTextColor(AgySheet.COLOR_ACCENT);
                kTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                kTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                col.addView(kTv);

                TextView vTv = new TextView(activity);
                vTv.setText(maskSecret(kv.getValue()));
                vTv.setTextColor(AgySheet.COLOR_MUTED);
                vTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                vTv.setTypeface(Typeface.MONOSPACE);
                col.addView(vTv);
                row.addView(col);

                TextView del = new TextView(activity);
                del.setText("✕");
                del.setTextColor(Color.parseColor("#F87171"));
                del.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
                del.setPadding(10 * d, 6 * d, 6 * d, 6 * d);
                del.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        entries.remove(kv.getKey());
                        saveVault(vaultFile, entries);
                        sheet.dismiss();
                        showEnvVault(activity);
                    }
                });
                row.addView(del);
                body.addView(row);
            }
        }

        if (!entries.isEmpty()) {
            sheet.addSecondaryButton(activity, ModLang.t(activity, "Bơm vào .env", "Inject .env"), new Runnable() {
                @Override
                public void run() {
                    showInjectEnvPicker(activity, entries);
                }
            });
        }
        sheet.addPrimaryButton(activity, ModLang.t(activity, "+ Thêm Key", "+ Add Key"), new Runnable() {
            @Override
            public void run() {
                showAddVaultKeySheet(activity, vaultFile, entries);
            }
        });
        sheet.show();
    }

    private static void showAddVaultKeySheet(final MainActivity activity, final File vaultFile,
                                             final Map<String, String> entries) {
        final AgySheet sheet = AgySheet.create(activity,
                ModLang.t(activity, "Thêm / Sửa API Key", "Add / Edit API Key"),
                ModLang.t(activity, "Lưu an toàn trong env_vault.json", "Stored privately in env_vault.json"));
        int d = sheet.dp(1);
        LinearLayout body = sheet.body();

        final EditText keyInput = new EditText(activity);
        keyInput.setHint("GEMINI_API_KEY");
        keyInput.setSingleLine(true);
        keyInput.setTextColor(AgySheet.COLOR_TEXT);
        keyInput.setHintTextColor(AgySheet.COLOR_MUTED);
        keyInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        keyInput.setTypeface(Typeface.MONOSPACE);
        keyInput.setPadding(11 * d, 9 * d, 11 * d, 9 * d);
        keyInput.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        klp.bottomMargin = 6 * d;
        keyInput.setLayoutParams(klp);
        body.addView(keyInput);

        // Quick key name presets for beginners
        LinearLayout presetRow = new LinearLayout(activity);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams prlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        prlp.bottomMargin = 8 * d;
        presetRow.setLayoutParams(prlp);
        String[] presets = new String[]{"GEMINI_API_KEY", "OPENAI_API_KEY", "DATABASE_URL"};
        for (int i = 0; i < presets.length; i++) {
            final String pk = presets[i];
            TextView chip = new TextView(activity);
            chip.setText(pk.replace("_API_KEY", ""));
            chip.setTextColor(AgySheet.COLOR_ACCENT);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            chip.setTypeface(null, Typeface.BOLD);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(6 * d, 5 * d, 6 * d, 5 * d);
            chip.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i < presets.length - 1) clp.rightMargin = 5 * d;
            chip.setLayoutParams(clp);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    keyInput.setText(pk);
                    keyInput.setSelection(pk.length());
                }
            });
            presetRow.addView(chip);
        }
        body.addView(presetRow);

        final EditText valInput = new EditText(activity);
        valInput.setHint("Secret value...");
        valInput.setSingleLine(true);
        valInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        valInput.setTextColor(AgySheet.COLOR_TEXT);
        valInput.setHintTextColor(AgySheet.COLOR_MUTED);
        valInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        valInput.setTypeface(Typeface.MONOSPACE);
        valInput.setPadding(11 * d, 9 * d, 11 * d, 9 * d);
        valInput.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        body.addView(valInput);

        sheet.addPrimaryButton(activity, ModLang.t(activity, "Lưu Key", "Save Key"), new Runnable() {
            @Override
            public void run() {
                String k = keyInput.getText().toString().trim().replaceAll("[^A-Za-z0-9_]", "_");
                String v = valInput.getText().toString().trim();
                if (k.isEmpty() || v.isEmpty()) {
                    Toast.makeText(activity, ModLang.t(activity, "Nhập đủ tên Key và giá trị", "Enter both key and value"), Toast.LENGTH_SHORT).show();
                    return;
                }
                entries.put(k, v);
                saveVault(vaultFile, entries);
                Toast.makeText(activity, "Saved " + k, Toast.LENGTH_SHORT).show();
                showEnvVault(activity);
            }
        });
        sheet.show();
    }

    private static void showInjectEnvPicker(final MainActivity activity, final Map<String, String> entries) {
        List<File> dirs = discoverProjectDirs(activity);
        if (dirs.isEmpty()) {
            Toast.makeText(activity, ModLang.t(activity, "Không tìm thấy thư mục dự án nào trong Documents/", "No project folders found in Documents/"), Toast.LENGTH_LONG).show();
            return;
        }
        final List<File> targets = dirs;
        String[] labels = new String[targets.size()];
        String[] subs = new String[targets.size()];
        for (int i = 0; i < targets.size(); i++) {
            labels[i] = targets.get(i).getName();
            subs[i] = targets.get(i).getAbsolutePath();
        }
        AgySheet.showActionList(activity,
                ModLang.t(activity, "Chọn dự án để bơm .env", "Inject .env into Project"),
                ModLang.t(activity, "Tự động thêm .env vào .gitignore", "Automatically ensures .env is in .gitignore"),
                labels, subs,
                new AgySheet.OnIndexClick() {
                    @Override
                    public void onClick(int which) {
                        File project = targets.get(which);
                        try {
                            StringBuilder sb = new StringBuilder();
                            sb.append("# Generated by Antigravity Mod .env Vault\n");
                            for (Map.Entry<String, String> kv : entries.entrySet()) {
                                sb.append(kv.getKey()).append("=").append(kv.getValue()).append("\n");
                            }
                            writeFile(new File(project, ".env"), sb.toString());
                            File gi = new File(project, ".gitignore");
                            String giText = gi.isFile() ? readTextFile(gi) : "";
                            if (!giText.contains("\n.env") && !giText.startsWith(".env")) {
                                writeFile(gi, (giText.isEmpty() ? "" : giText + "\n") + ".env\n");
                            }
                            Toast.makeText(activity,
                                    ModLang.t(activity, "Đã bơm " + entries.size() + " key vào " + project.getName() + "/.env",
                                            "Injected " + entries.size() + " keys into " + project.getName() + "/.env"),
                                    Toast.LENGTH_LONG).show();
                        } catch (Exception e) {
                            Toast.makeText(activity, "Inject error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private static List<File> discoverGitRepos(MainActivity activity) {
        List<File> out = new ArrayList<>();
        File[] roots = new File[]{
                new File(DOCS_DIR),
                new File(activity.getFilesDir(), ".gemini/antigravity-app/scratch")
        };
        for (File root : roots) {
            if (!root.isDirectory()) continue;
            File[] children = root.listFiles();
            if (children == null) continue;
            for (File c : children) {
                if (!c.isDirectory() || c.getName().startsWith(".")) continue;
                if (new File(c, ".git").exists()) {
                    out.add(c);
                }
            }
        }
        return out;
    }

    private static List<File> discoverProjectDirs(MainActivity activity) {
        List<File> out = new ArrayList<>();
        File[] roots = new File[]{
                new File(DOCS_DIR),
                new File(activity.getFilesDir(), ".gemini/antigravity-app/scratch")
        };
        for (File root : roots) {
            if (!root.isDirectory()) continue;
            File[] children = root.listFiles();
            if (children == null) continue;
            for (File c : children) {
                if (c.isDirectory() && !c.getName().startsWith(".")) {
                    out.add(c);
                }
            }
        }
        return out;
    }

    private static String runGit(MainActivity activity, File dir, String args) {
        return runBashIn(activity, dir, "git " + args);
    }

    private static String runBashIn(MainActivity activity, File dir, String script) {
        try {
            File filesDir = activity.getFilesDir();
            String prefix = new File(filesDir, "usr").getAbsolutePath();
            File bash = new File(prefix, "bin/bash");
            String shell = bash.exists() ? bash.getAbsolutePath() : "/system/bin/sh";
            String full = "export GIT_CONFIG_NOSYSTEM=1; git config --global --add safe.directory '"
                    + dir.getAbsolutePath().replace("'", "'\"'\"'") + "' >/dev/null 2>&1; " + script;
            ProcessBuilder pb = new ProcessBuilder(shell, "-c", full);
            pb.directory(dir);
            pb.redirectErrorStream(true);
            pb.environment().put("HOME", filesDir.getAbsolutePath());
            pb.environment().put("PREFIX", prefix);
            pb.environment().put("PATH", prefix + "/bin:/system/bin");
            Process p = pb.start();
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                int lines = 0;
                while ((line = br.readLine()) != null && lines < 120) {
                    sb.append(line).append("\n");
                    lines++;
                }
            }
            p.waitFor();
            return sb.toString();
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    private static Map<String, String> loadVault(File f) {
        Map<String, String> map = new LinkedHashMap<>();
        String txt = readTextFile(f);
        if (txt.trim().isEmpty()) return map;
        try {
            JSONObject obj = new JSONObject(txt);
            Iterator<String> it = obj.keys();
            while (it.hasNext()) {
                String k = it.next();
                map.put(k, obj.optString(k, ""));
            }
        } catch (Exception ignored) {
        }
        return map;
    }

    private static void saveVault(File f, Map<String, String> map) {
        try {
            if (f.getParentFile() != null) f.getParentFile().mkdirs();
            JSONObject obj = new JSONObject();
            for (Map.Entry<String, String> kv : map.entrySet()) {
                obj.put(kv.getKey(), kv.getValue());
            }
            writeFile(f, obj.toString(2));
            f.setReadable(false, false);
            f.setReadable(true, true);
            f.setWritable(false, false);
            f.setWritable(true, true);
        } catch (Exception ignored) {
        }
    }

    private static String maskSecret(String v) {
        if (v == null || v.isEmpty()) return "(empty)";
        if (v.length() <= 8) return "••••••••";
        return v.substring(0, 4) + "••••••" + v.substring(v.length() - 4);
    }

    private static void writeFile(File f, String content) throws Exception {
        try (FileOutputStream fos = new FileOutputStream(f)) {
            fos.write(content.getBytes("UTF-8"));
        }
    }

    private static String readTextFile(File f) {
        if (f == null || !f.isFile()) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append("\n");
        } catch (Exception ignored) {
        }
        return sb.toString();
    }
}
