package com.agy.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Environment;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * v4.4 AI & Vibe Coding Suite:
 * 1. Git Diff & AI Code Review Inspector (plus live +added/-removed counter helper)
 * 2. One-Tap Project Starter (5 clean templates)
 * 3. Tech-Stack Prompt Library (8 pro workflows with auto project context)
 */
public final class GitAndProjectDialog {

    private GitAndProjectDialog() {
    }

    /**
     * Computes live total added/removed lines in the most recently modified git workspace.
     * Returns int[]{added, removed, repoCount}. Runs fast; call on a background thread.
     */
    public static int[] computeActiveDiffStats(Context ctx) {
        int[] out = new int[]{0, 0, 0};
        if (ctx == null) return out;
        try {
            List<File> repos = findGitRepos(ctx);
            out[2] = repos.size();
            if (repos.isEmpty()) return out;
            File active = repos.get(0);
            String numstat = runGit(ctx, active, "diff", "HEAD", "--numstat");
            if (numstat.isEmpty()) {
                numstat = runGit(ctx, active, "diff", "--numstat");
            }
            int added = 0;
            int removed = 0;
            for (String line : numstat.split("\n")) {
                String[] parts = line.trim().split("\\s+");
                if (parts.length >= 2) {
                    try { added += Integer.parseInt(parts[0]); } catch (NumberFormatException ignored) {}
                    try { removed += Integer.parseInt(parts[1]); } catch (NumberFormatException ignored) {}
                }
            }
            out[0] = added;
            out[1] = removed;
        } catch (Exception ignored) {}
        return out;
    }

    /** Finds git repos in Documents/ and scratch/, sorted by most recently modified. */
    public static List<File> findGitRepos(Context ctx) {
        List<File> found = new ArrayList<>();
        File[] roots = new File[]{
                new File(ctx.getFilesDir(), ".gemini/antigravity-app/scratch"),
                new File(Environment.getExternalStorageDirectory(), "Documents")
        };
        for (File root : roots) {
            if (root == null || !root.isDirectory()) continue;
            File[] children = root.listFiles();
            if (children == null) continue;
            for (File c : children) {
                if (c.isDirectory() && new File(c, ".git").exists()) {
                    found.add(c);
                }
            }
        }
        File[] arr = found.toArray(new File[0]);
        Arrays.sort(arr, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                long ta = Math.max(a.lastModified(), new File(a, ".git/index").lastModified());
                long tb = Math.max(b.lastModified(), new File(b, ".git/index").lastModified());
                return Long.compare(tb, ta);
            }
        });
        return new ArrayList<>(Arrays.asList(arr));
    }

    // ==================== 1. GIT DIFF & AI REVIEW INSPECTOR ====================

    public static void showGitDiffInspector(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<File> repos = findGitRepos(activity);
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        if (repos.isEmpty()) {
                            AgySheet.showMessage(activity,
                                    ModLang.t(activity, "Git Diff Inspector", "Git Diff Inspector"),
                                    ModLang.t(activity, "Không tìm thấy repo Git nào", "No Git repositories found"),
                                    ModLang.t(activity,
                                            "Chưa có thư mục Git nào trong Documents/ hoặc scratch/. Hãy Clone Repo hoặc tạo dự án mới trước.",
                                            "No Git repos found in Documents/ or scratch/. Clone a repo or create a project first."),
                                    ModLang.t(activity, "Khởi tạo dự án mới", "Project Starter"),
                                    new Runnable() { public void run() { showProjectStarter(activity); } });
                            return;
                        }
                        if (repos.size() == 1) {
                            openDiffForRepo(activity, repos.get(0));
                            return;
                        }
                        String[] names = new String[repos.size()];
                        for (int i = 0; i < repos.size(); i++) {
                            names[i] = repos.get(i).getName() + " (" + repos.get(i).getParentFile().getName() + ")";
                        }
                        AgySheet.showActionList(activity,
                                ModLang.t(activity, "Chọn dự án xem Git Diff", "Select Git Repo for Diff"),
                                ModLang.t(activity, "Tự động sắp theo dự án sửa gần nhất", "Sorted by most recently modified"),
                                names, null,
                                new AgySheet.OnIndexClick() {
                                    @Override
                                    public void onClick(int which) {
                                        openDiffForRepo(activity, repos.get(which));
                                    }
                                });
                    }
                });
            }
        }, "agy-git-diff-list").start();
    }

    private static void openDiffForRepo(final MainActivity activity, final File repo) {
        Toast.makeText(activity, ModLang.t(activity, "Đang đọc git diff...", "Loading git diff..."), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String status = runGit(activity, repo, "status", "-sb");
                String diff = runGit(activity, repo, "diff", "HEAD");
                if (diff.isEmpty()) diff = runGit(activity, repo, "diff");
                int add = 0, del = 0;
                for (String line : diff.split("\n")) {
                    if (line.startsWith("+") && !line.startsWith("+++")) add++;
                    else if (line.startsWith("-") && !line.startsWith("---")) del++;
                }
                final int fAdd = add;
                final int fDel = del;
                final String fullDiff = diff.length() > 14000 ? diff.substring(0, 14000) + "\n... (truncated)" : diff;

                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        AgySheet sheet = AgySheet.create(activity,
                                "Git Diff: " + repo.getName(),
                                "+" + fAdd + "  -" + fDel + "  •  " + repo.getAbsolutePath());
                        int d = sheet.dp(1);

                        TextView stView = new TextView(activity);
                        stView.setText(status.isEmpty() ? "(clean working tree)" : status);
                        stView.setTextColor(AgySheet.COLOR_TEXT);
                        stView.setTypeface(Typeface.MONOSPACE);
                        stView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                        stView.setPadding(10 * d, 8 * d, 10 * d, 8 * d);
                        stView.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        lp.bottomMargin = 8 * d;
                        stView.setLayoutParams(lp);
                        sheet.body().addView(stView);

                        TextView diffView = new TextView(activity);
                        diffView.setTypeface(Typeface.MONOSPACE);
                        diffView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
                        diffView.setPadding(10 * d, 8 * d, 10 * d, 8 * d);
                        diffView.setBackground(AgySheet.cardBg(activity, Color.parseColor("#0B0D14"), AgySheet.COLOR_BORDER));
                        if (fullDiff.isEmpty()) {
                            diffView.setText(ModLang.t(activity, "(Chưa có thay đổi code nào so với HEAD)", "(No uncommitted code changes)"));
                            diffView.setTextColor(AgySheet.COLOR_MUTED);
                        } else {
                            SpannableStringBuilder ssb = new SpannableStringBuilder();
                            String[] lines = fullDiff.split("\n");
                            int limit = Math.min(lines.length, 220);
                            for (int i = 0; i < limit; i++) {
                                String l = lines[i];
                                int start = ssb.length();
                                ssb.append(l).append("\n");
                                int color = AgySheet.COLOR_TEXT;
                                if (l.startsWith("+") && !l.startsWith("+++")) color = Color.parseColor("#4ADE80");
                                else if (l.startsWith("-") && !l.startsWith("---")) color = Color.parseColor("#F87171");
                                else if (l.startsWith("@@")) color = Color.parseColor("#38BDF8");
                                else if (l.startsWith("diff --git")) color = Color.parseColor("#FBBF24");
                                ssb.setSpan(new ForegroundColorSpan(color), start, ssb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                            }
                            diffView.setText(ssb);
                        }
                        sheet.body().addView(diffView);

                        sheet.addSecondaryButton(activity, ModLang.t(activity, "Tạo Commit Message", "AI Commit Msg"), new Runnable() {
                            @Override
                            public void run() {
                                String p = "Hãy đọc git diff dưới đây của dự án `" + repo.getName()
                                        + "` (+" + fAdd + " -" + fDel + ") và viết giúp tôi 1 commit message chuẩn Conventional Commits thật ngắn gọn, chính xác:\n\n```diff\n"
                                        + (fullDiff.length() > 4000 ? fullDiff.substring(0, 4000) : fullDiff) + "\n```";
                                activity.insertChatPrompt(p);
                                Toast.makeText(activity, ModLang.t(activity, "Đã chèn yêu cầu vào chat!", "Inserted into chat!"), Toast.LENGTH_SHORT).show();
                            }
                        });
                        sheet.addPrimaryButton(activity, ModLang.t(activity, "Gửi AI Review Code", "Send to AI Review"), new Runnable() {
                            @Override
                            public void run() {
                                String p = "Hãy review kỹ các thay đổi code (+" + fAdd + " -" + fDel + ") trong dự án `"
                                        + repo.getName() + "` dưới đây, chỉ ra bug tiềm ẩn, edge-case hoặc điểm cần tối ưu:\n\n```diff\n"
                                        + (fullDiff.length() > 5000 ? fullDiff.substring(0, 5000) : fullDiff) + "\n```";
                                activity.insertChatPrompt(p);
                                Toast.makeText(activity, ModLang.t(activity, "Đã gửi Diff sang chat!", "Sent Diff to chat!"), Toast.LENGTH_SHORT).show();
                            }
                        });
                        sheet.show();
                    }
                });
            }
        }, "agy-git-diff-read").start();
    }

    // ==================== 2. ONE-TAP PROJECT STARTER ====================

    public static void showProjectStarter(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final String[] templates = new String[]{
                ModLang.t(activity, "🌐 HTML / CSS / JS Landing Page", "🌐 HTML / CSS / JS Landing Page"),
                ModLang.t(activity, "⚛ React + Vite App (Modern UI)", "⚛ React + Vite App (Modern UI)"),
                ModLang.t(activity, "🟢 Node.js Express REST API", "🟢 Node.js Express REST API"),
                ModLang.t(activity, "🐍 Python FastAPI Backend", "🐍 Python FastAPI Backend"),
                ModLang.t(activity, "🤖 Telegram Bot (Python)", "🤖 Telegram Bot (Python)")
        };
        AgySheet.showActionList(activity,
                ModLang.t(activity, "Khởi tạo Dự án Nhanh (1 chạm)", "One-Tap Project Starter"),
                ModLang.t(activity, "Tạo khung dự án sạch trong Documents/ và mở chat", "Scaffold clean starter in Documents/"),
                templates, null,
                new AgySheet.OnIndexClick() {
                    @Override
                    public void onClick(final int which) {
                        promptProjectNameAndCreate(activity, which, templates[which]);
                    }
                });
    }

    private static void promptProjectNameAndCreate(final MainActivity activity, final int tplIndex, String tplTitle) {
        AgySheet sheet = AgySheet.create(activity, tplTitle,
                ModLang.t(activity, "Nhập tên thư mục dự án (không dấu, không khoảng trắng)", "Enter project folder name"));
        int d = sheet.dp(1);
        final EditText nameInput = new EditText(activity);
        nameInput.setHint("my-awesome-app");
        nameInput.setText("my-project-" + (System.currentTimeMillis() % 1000));
        nameInput.setTextColor(AgySheet.COLOR_TEXT);
        nameInput.setHintTextColor(AgySheet.COLOR_MUTED);
        nameInput.setPadding(12 * d, 10 * d, 12 * d, 10 * d);
        nameInput.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        sheet.body().addView(nameInput);

        sheet.addPrimaryButton(activity, ModLang.t(activity, "Tạo dự án ngay", "Create Project"), new Runnable() {
            @Override
            public void run() {
                String raw = nameInput.getText().toString().trim().replaceAll("[^a-zA-Z0-9._-]", "-");
                if (raw.isEmpty()) raw = "new-project";
                final File dir = new File(new File(Environment.getExternalStorageDirectory(), "Documents"), raw);
                try {
                    dir.mkdirs();
                    if (tplIndex == 0) {
                        writeText(new File(dir, "index.html"),
                                "<!DOCTYPE html>\n<html lang=\"vi\">\n<head>\n  <meta charset=\"UTF-8\">\n  <meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">\n  <title>" + raw + "</title>\n  <link rel=\"stylesheet\" href=\"style.css\">\n</head>\n<body>\n  <main class=\"card\"><h1>" + raw + "</h1><p>Built with Antigravity Mod on Android.</p></main>\n  <script src=\"app.js\"></script>\n</body>\n</html>\n");
                        writeText(new File(dir, "style.css"),
                                "body{margin:0;min-height:100vh;display:grid;place-items:center;background:#0f172a;color:#f8fafc;font-family:system-ui,sans-serif}.card{padding:2rem;border-radius:1rem;background:#1e293b;border:1px solid #334155}\n");
                        writeText(new File(dir, "app.js"), "console.log('" + raw + " ready');\n");
                    } else if (tplIndex == 1) {
                        writeText(new File(dir, "package.json"),
                                "{\n  \"name\": \"" + raw + "\",\n  \"private\": true,\n  \"version\": \"0.1.0\",\n  \"type\": \"module\",\n  \"scripts\": {\"dev\": \"vite --host 127.0.0.1 --port 5173\", \"build\": \"vite build\"},\n  \"dependencies\": {\"react\": \"^18.3.1\", \"react-dom\": \"^18.3.1\"},\n  \"devDependencies\": {\"@vitejs/plugin-react\": \"^4.3.1\", \"vite\": \"^5.4.0\"}\n}\n");
                        writeText(new File(dir, "index.html"),
                                "<!doctype html><html><head><meta charset=\"UTF-8\"/><meta name=\"viewport\" content=\"width=device-width,initial-scale=1.0\"/><title>" + raw + "</title></head><body><div id=\"root\"></div><script type=\"module\" src=\"/src/main.jsx\"></script></body></html>\n");
                        new File(dir, "src").mkdirs();
                        writeText(new File(dir, "src/main.jsx"),
                                "import React from 'react';\nimport ReactDOM from 'react-dom/client';\nReactDOM.createRoot(document.getElementById('root')).render(<h1>" + raw + "</h1>);\n");
                    } else if (tplIndex == 2) {
                        writeText(new File(dir, "package.json"),
                                "{\n  \"name\": \"" + raw + "\",\n  \"version\": \"1.0.0\",\n  \"type\": \"module\",\n  \"scripts\": {\"start\": \"node server.js\"},\n  \"dependencies\": {\"express\": \"^4.19.2\"}\n}\n");
                        writeText(new File(dir, "server.js"),
                                "import express from 'express';\nconst app = express();\napp.use(express.json());\napp.get('/api/health', (req, res) => res.json({ ok: true, app: '" + raw + "' }));\napp.listen(3000, '127.0.0.1', () => console.log('API running on http://127.0.0.1:3000'));\n");
                    } else if (tplIndex == 3) {
                        writeText(new File(dir, "requirements.txt"), "fastapi\nuvicorn\n");
                        writeText(new File(dir, "main.py"),
                                "from fastapi import FastAPI\n\napp = FastAPI(title=\"" + raw + "\")\n\n@app.get(\"/health\")\ndef health():\n    return {\"ok\": True, \"app\": \"" + raw + "\"}\n");
                    } else {
                        writeText(new File(dir, "requirements.txt"), "python-telegram-bot>=21.0\n");
                        writeText(new File(dir, "bot.py"),
                                "import os\nfrom telegram import Update\nfrom telegram.ext import Application, CommandHandler, ContextTypes\n\nasync def start(update: Update, ctx: ContextTypes.DEFAULT_TYPE):\n    await update.message.reply_text('Hello from " + raw + "!')\n\ndef main():\n    app = Application.builder().token(os.environ['BOT_TOKEN']).build()\n    app.add_handler(CommandHandler('start', start))\n    app.run_polling()\n\nif __name__ == '__main__':\n    main()\n");
                    }
                    writeText(new File(dir, "README.md"), "# " + raw + "\n\nCreated with Antigravity Mod Project Starter.\n");
                    activity.insertChatPrompt("Hãy mở và giúp tôi phát triển dự án tại `" + dir.getAbsolutePath() + "`.");
                    Toast.makeText(activity,
                            ModLang.t(activity, "Đã tạo dự án tại " + dir.getAbsolutePath(), "Created at " + dir.getAbsolutePath()),
                            Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    Toast.makeText(activity, "Lỗi tạo dự án: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            }
        });
        sheet.show();
    }

    // ==================== 3. TECH-STACK PROMPT LIBRARY ====================

    public static void showPromptLibrary(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final String[][] items = new String[][]{
                {"🐞 Debug & Fix Crash", "Hãy phân tích lỗi hiện tại trong dự án, tìm đúng nguyên nhân gốc rễ (root cause) và sửa triệt để mà không làm vỡ các tính năng khác. Sau khi sửa hãy kiểm tra lại build/syntax."},
                {"♻ Refactor & Clean Code", "Hãy rà soát code hiện tại, tách nhỏ các hàm quá dài, loại bỏ code thừa/trùng lặp và cải thiện khả năng đọc hiểu nhưng giữ nguyên 100% hành vi hiện có."},
                {"🧪 Viết Unit Tests", "Hãy viết bộ unit test đầy đủ (bao gồm happy path và edge cases) cho module hiện tại và chạy test để xác nhận toàn bộ đều PASS."},
                {"🛡 Kiểm tra Bảo mật (Security Audit)", "Hãy kiểm tra bảo mật toàn bộ dự án: rò rỉ API key/secret, XSS, SQL injection, path traversal, quyền truy cập file và đề xuất bản vá cụ thể."},
                {"⚡ Tối ưu Hiệu năng & RAM", "Hãy tìm các điểm nghẽn hiệu năng (CPU, RAM, render chậm, query thừa) trong dự án hiện tại và tối ưu hóa kèm so sánh trước/sau."},
                {"🎨 Nâng cấp UI/UX Mobile", "Hãy thiết kế lại giao diện cho hiện đại, mượt trên màn hình điện thoại (responsive, contrast rõ, touch target tối thiểu 44px, dark/light mode đẹp)."},
                {"🔌 Thiết kế REST API chuẩn", "Hãy thiết kế và cài đặt REST API sạch sẽ (validation input, HTTP status code chuẩn, xử lý lỗi rõ ràng, không lộ stacktrace ra client)."},
                {"📘 Viết Tài liệu README.md", "Hãy viết hoặc cập nhật README.md đầy đủ, súc tích: giới thiệu, tính năng chính, hướng dẫn cài đặt & chạy, cấu trúc thư mục và lưu ý bảo mật."}
        };
        String[] labels = new String[items.length];
        for (int i = 0; i < items.length; i++) labels[i] = items[i][0];

        AgySheet.showActionList(activity,
                ModLang.t(activity, "Thư viện Mẫu Lệnh Chuyên Sâu", "Tech-Stack Prompt Library"),
                ModLang.t(activity, "Chọn 1 mẫu để chèn thẳng vào ô chat & copy clipboard", "Tap to insert into chat & copy"),
                labels, null,
                new AgySheet.OnIndexClick() {
                    @Override
                    public void onClick(int which) {
                        String text = items[which][1];
                        try {
                            ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Prompt", text));
                        } catch (Exception ignored) {}
                        activity.insertChatPrompt(text);
                        Toast.makeText(activity, ModLang.t(activity, "Đã chèn mẫu lệnh vào chat!", "Inserted prompt!"), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private static String runGit(Context ctx, File dir, String... args) {
        try {
            File git = new File(ctx.getFilesDir(), "usr/bin/git");
            List<String> cmd = new ArrayList<>();
            cmd.add(git.exists() ? git.getAbsolutePath() : "git");
            cmd.add("-c");
            cmd.add("safe.directory=*");
            for (String a : args) cmd.add(a);
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.directory(dir);
            pb.environment().put("GIT_CONFIG_NOSYSTEM", "1");
            pb.redirectErrorStream(true);
            Process p = pb.start();
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                int lines = 0;
                while ((line = br.readLine()) != null && lines < 600) {
                    sb.append(line).append("\n");
                    lines++;
                }
            }
            p.waitFor();
            return sb.toString().trim();
        } catch (Exception e) {
            return "";
        }
    }

    private static void writeText(File f, String content) throws Exception {
        try (FileOutputStream fos = new FileOutputStream(f)) {
            fos.write(content.getBytes("UTF-8"));
        }
    }
}
