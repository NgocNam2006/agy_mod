package com.agy.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Antigravity Mod v4.0 Productivity Sheets:
 *   1. Mini File Explorer & Quick Code Editor (browse, edit, save, + new file, 1-tap Ask AI)
 *   2. Smart Project Context Summarizer (generates compact tree + config context to save AI quota)
 *   3. Quick Scratchpad (persistent local notes -> 1-tap insert into chat)
 */
public final class FileExplorerDialog {

    private static final String DOCS_DIR = "/storage/emulated/0/Documents";

    private FileExplorerDialog() {
    }

    // =========================================================================
    // 1. MINI FILE EXPLORER & QUICK CODE EDITOR
    // =========================================================================

    public static void showFileExplorer(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        File docs = new File(DOCS_DIR);
        if (docs.isDirectory()) {
            browseDirectory(activity, docs);
        } else {
            browseDirectory(activity, activity.getFilesDir());
        }
    }

    private static void browseDirectory(final MainActivity activity, final File dir) {
        if (activity == null || activity.isFinishing() || dir == null) return;
        File[] raw = dir.listFiles();
        List<File> items = new ArrayList<>();
        if (raw != null) {
            Arrays.sort(raw, new Comparator<File>() {
                @Override
                public int compare(File a, File b) {
                    if (a.isDirectory() != b.isDirectory()) return a.isDirectory() ? -1 : 1;
                    return a.getName().compareToIgnoreCase(b.getName());
                }
            });
            for (File f : raw) {
                if (f.getName().equals(".git") || f.getName().equals("node_modules")) continue;
                items.add(f);
                if (items.size() >= 80) break;
            }
        }

        final AgySheet sheet = AgySheet.create(
                activity,
                "📁 " + (dir.getName().isEmpty() ? "/" : dir.getName()),
                dir.getAbsolutePath());
        int d = sheet.dp(1);
        LinearLayout body = sheet.body();

        // Quick root switcher row
        LinearLayout rootRow = new LinearLayout(activity);
        rootRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = 8 * d;
        rootRow.setLayoutParams(rlp);

        addMiniChip(activity, rootRow, d, "Documents", new Runnable() {
            public void run() { sheet.dismiss(); browseDirectory(activity, new File(DOCS_DIR)); }
        });
        addMiniChip(activity, rootRow, d, "Scratch", new Runnable() {
            public void run() {
                sheet.dismiss();
                File sc = new File(activity.getFilesDir(), ".gemini/antigravity-app/scratch");
                sc.mkdirs();
                browseDirectory(activity, sc);
            }
        });
        addMiniChip(activity, rootRow, d, "⬆ Up", new Runnable() {
            public void run() {
                File parent = dir.getParentFile();
                if (parent != null && parent.canRead()) {
                    sheet.dismiss();
                    browseDirectory(activity, parent);
                }
            }
        });
        body.addView(rootRow);

        if (items.isEmpty()) {
            TextView empty = new TextView(activity);
            empty.setText(ModLang.t(activity, "Thư mục trống.", "Empty folder."));
            empty.setTextColor(AgySheet.COLOR_MUTED);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            empty.setPadding(12 * d, 14 * d, 12 * d, 14 * d);
            empty.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
            body.addView(empty);
        } else {
            for (final File f : items) {
                LinearLayout row = new LinearLayout(activity);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(11 * d, 9 * d, 11 * d, 9 * d);
                row.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = 5 * d;
                row.setLayoutParams(lp);

                TextView nameTv = new TextView(activity);
                nameTv.setText((f.isDirectory() ? "📁 " : "📄 ") + f.getName());
                nameTv.setTextColor(f.isDirectory() ? AgySheet.COLOR_ACCENT : AgySheet.COLOR_TEXT);
                nameTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                nameTv.setTypeface(null, f.isDirectory() ? Typeface.BOLD : Typeface.NORMAL);
                nameTv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(nameTv);

                TextView sizeTv = new TextView(activity);
                sizeTv.setText(f.isDirectory() ? "›" : formatSize(f.length()));
                sizeTv.setTextColor(AgySheet.COLOR_MUTED);
                sizeTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
                row.addView(sizeTv);

                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        sheet.dismiss();
                        if (f.isDirectory()) {
                            browseDirectory(activity, f);
                        } else {
                            openQuickEditor(activity, f);
                        }
                    }
                });
                body.addView(row);
            }
        }

        sheet.addSecondaryButton(activity, ModLang.t(activity, "+ File mới", "+ New File"), new Runnable() {
            @Override
            public void run() {
                promptNewFile(activity, dir);
            }
        });
        sheet.addPrimaryButton(activity, ModLang.t(activity, "Tóm tắt thư mục cho AI", "Summarize for AI"), new Runnable() {
            @Override
            public void run() {
                summarizeDirectoryToChat(activity, dir);
            }
        });
        sheet.show();
    }

    private static void promptNewFile(final MainActivity activity, final File dir) {
        final AgySheet sheet = AgySheet.create(activity,
                ModLang.t(activity, "Tạo file mới", "Create New File"),
                dir.getAbsolutePath());
        int d = sheet.dp(1);
        final EditText nameInput = new EditText(activity);
        nameInput.setHint("index.html / app.js / notes.md");
        nameInput.setSingleLine(true);
        nameInput.setTextColor(AgySheet.COLOR_TEXT);
        nameInput.setHintTextColor(AgySheet.COLOR_MUTED);
        nameInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        nameInput.setPadding(11 * d, 9 * d, 11 * d, 9 * d);
        nameInput.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        sheet.body().addView(nameInput);

        sheet.addPrimaryButton(activity, ModLang.t(activity, "Tạo & Mở", "Create & Open"), new Runnable() {
            @Override
            public void run() {
                String n = nameInput.getText().toString().trim().replace("/", "_");
                if (n.isEmpty()) return;
                File target = new File(dir, n);
                try {
                    if (!target.exists()) writeText(target, "");
                    openQuickEditor(activity, target);
                } catch (Exception e) {
                    Toast.makeText(activity, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            }
        });
        sheet.show();
    }

    private static void openQuickEditor(final MainActivity activity, final File file) {
        if (file.length() > 256 * 1024) {
            Toast.makeText(activity,
                    ModLang.t(activity, "File lớn hơn 256KB — chỉ hỗ trợ sửa file code/văn bản nhỏ",
                            "File > 256KB — Quick Editor supports text/code files up to 256KB"),
                    Toast.LENGTH_LONG).show();
            return;
        }
        final String content = readText(file);
        final AgySheet sheet = AgySheet.create(
                activity,
                "📄 " + file.getName(),
                file.getAbsolutePath());
        int d = sheet.dp(1);

        final EditText editor = new EditText(activity);
        editor.setText(content);
        editor.setTextColor(AgySheet.COLOR_TEXT);
        editor.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setMinLines(10);
        editor.setPadding(10 * d, 10 * d, 10 * d, 10 * d);
        editor.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        sheet.body().addView(editor);

        sheet.addSecondaryButton(activity, ModLang.t(activity, "Hỏi AI", "Ask AI"), new Runnable() {
            @Override
            public void run() {
                String txt = editor.getText().toString();
                if (txt.length() > 4000) txt = txt.substring(0, 4000) + "\n... (truncated)";
                activity.insertChatPrompt("Look at file `" + file.getAbsolutePath() + "`:\n```\n" + txt + "\n```\nHelp me review or improve it.");
                Toast.makeText(activity, ModLang.t(activity, "Đã gửi file vào ô chat!", "Inserted file into chat!"), Toast.LENGTH_SHORT).show();
            }
        });
        sheet.addPrimaryButton(activity, ModLang.t(activity, "Lưu file", "Save"), new Runnable() {
            @Override
            public void run() {
                try {
                    writeText(file, editor.getText().toString());
                    Toast.makeText(activity, ModLang.t(activity, "Đã lưu " + file.getName(), "Saved " + file.getName()), Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(activity, "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            }
        });
        sheet.show();
    }

    // =========================================================================
    // 2. SMART PROJECT CONTEXT SUMMARIZER (QUOTA SAVER)
    // =========================================================================

    public static void showProjectContextGenerator(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final List<File> dirs = discoverProjects(activity);
        if (dirs.isEmpty()) {
            Toast.makeText(activity,
                    ModLang.t(activity, "Chưa có dự án nào trong Documents/ hoặc scratch/",
                            "No project folders found in Documents/ or scratch/"),
                    Toast.LENGTH_LONG).show();
            return;
        }
        String[] titles = new String[dirs.size()];
        String[] subs = new String[dirs.size()];
        for (int i = 0; i < dirs.size(); i++) {
            titles[i] = dirs.get(i).getName();
            subs[i] = dirs.get(i).getAbsolutePath();
        }
        AgySheet.showActionList(activity,
                ModLang.t(activity, "Quét ngữ cảnh dự án (Tiết kiệm Quota)", "Smart Project Context (Quota Saver)"),
                ModLang.t(activity, "Chọn dự án để gom cây thư mục & cấu hình vào 1 prompt gọn", "Select a project to summarize tree & config into 1 prompt"),
                titles, subs,
                new AgySheet.OnIndexClick() {
                    @Override
                    public void onClick(int which) {
                        summarizeDirectoryToChat(activity, dirs.get(which));
                    }
                });
    }

    private static void summarizeDirectoryToChat(final MainActivity activity, final File dir) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                StringBuilder sb = new StringBuilder();
                sb.append("Project context for `").append(dir.getAbsolutePath()).append("`:\n\n");
                sb.append("Files:\n```\n");
                int[] count = new int[]{0};
                appendTree(dir, "", 0, sb, count);
                sb.append("```\n");

                String[] keyFiles = new String[]{"package.json", "requirements.txt", "README.md"};
                for (String kf : keyFiles) {
                    File f = new File(dir, kf);
                    if (f.isFile() && f.length() < 4096) {
                        String body = readText(f).trim();
                        if (body.length() > 900) body = body.substring(0, 900) + "\n...";
                        sb.append("\n").append(kf).append(":\n```\n").append(body).append("\n```\n");
                    }
                }
                sb.append("\nPlease keep this structure in mind so you don't need to re-scan the workspace.");
                final String prompt = sb.toString();
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        activity.insertChatPrompt(prompt);
                        Toast.makeText(activity,
                                ModLang.t(activity, "Đã chèn tóm tắt dự án vào ô chat!", "Inserted compact project context into chat!"),
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        }, "agy-ctx-sum").start();
    }

    private static void appendTree(File dir, String indent, int depth, StringBuilder sb, int[] count) {
        if (depth > 3 || count[0] >= 60) return;
        File[] list = dir.listFiles();
        if (list == null) return;
        Arrays.sort(list, new Comparator<File>() {
            public int compare(File a, File b) { return a.getName().compareToIgnoreCase(b.getName()); }
        });
        for (File f : list) {
            String n = f.getName();
            if (n.equals(".git") || n.equals("node_modules") || n.equals("__pycache__")
                    || n.equals("dist") || n.equals("build") || n.equals(".venv")) continue;
            if (count[0] >= 60) {
                sb.append(indent).append("... (more files)\n");
                return;
            }
            sb.append(indent).append(f.isDirectory() ? n + "/\n" : n + "\n");
            count[0]++;
            if (f.isDirectory()) {
                appendTree(f, indent + "  ", depth + 1, sb, count);
            }
        }
    }

    // =========================================================================
    // 3. QUICK SCRATCHPAD (PERSISTENT NOTES)
    // =========================================================================

    public static void showScratchpad(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final File padFile = new File(activity.getFilesDir(), ".gemini/config/scratchpad.txt");
        String existing = readText(padFile);

        final AgySheet sheet = AgySheet.create(
                activity,
                ModLang.t(activity, "Sổ nháp nhanh (Scratchpad)", "Quick Scratchpad"),
                ModLang.t(activity, "Ghi nhanh ý tưởng, danh sách bug & đẩy thẳng vào ô chat", "Jot down ideas or bugs and push straight to chat"));
        int d = sheet.dp(1);

        final EditText pad = new EditText(activity);
        pad.setText(existing);
        pad.setHint(ModLang.t(activity, "Ghi chú ý tưởng, lỗi cần sửa, danh sách việc cần làm...", "Write notes, todos, or draft prompts..."));
        pad.setTextColor(AgySheet.COLOR_TEXT);
        pad.setHintTextColor(AgySheet.COLOR_MUTED);
        pad.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        pad.setGravity(Gravity.TOP | Gravity.START);
        pad.setMinLines(8);
        pad.setPadding(11 * d, 10 * d, 11 * d, 10 * d);
        pad.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        sheet.body().addView(pad);

        sheet.addSecondaryButton(activity, ModLang.t(activity, "Lưu nháp", "Save"), new Runnable() {
            @Override
            public void run() {
                try {
                    if (padFile.getParentFile() != null) padFile.getParentFile().mkdirs();
                    writeText(padFile, pad.getText().toString());
                    Toast.makeText(activity, ModLang.t(activity, "Đã lưu sổ nháp!", "Scratchpad saved!"), Toast.LENGTH_SHORT).show();
                } catch (Exception ignored) {
                }
            }
        });
        sheet.addPrimaryButton(activity, ModLang.t(activity, "Đẩy vào Chat", "Send to Chat"), new Runnable() {
            @Override
            public void run() {
                String txt = pad.getText().toString().trim();
                try {
                    if (padFile.getParentFile() != null) padFile.getParentFile().mkdirs();
                    writeText(padFile, txt);
                } catch (Exception ignored) {
                }
                if (!txt.isEmpty()) {
                    activity.insertChatPrompt(txt);
                    Toast.makeText(activity, ModLang.t(activity, "Đã đẩy nội dung vào ô chat!", "Inserted into chat!"), Toast.LENGTH_SHORT).show();
                }
            }
        });
        sheet.show();
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    static List<File> discoverProjects(MainActivity activity) {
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
                if (c.isDirectory() && !c.getName().startsWith(".")) out.add(c);
            }
        }
        return out;
    }

    private static void addMiniChip(MainActivity ctx, LinearLayout row, int d, String label, final Runnable onClick) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(AgySheet.COLOR_ACCENT);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(8 * d, 6 * d, 8 * d, 6 * d);
        tv.setBackground(AgySheet.cardBg(ctx, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (row.getChildCount() > 0) lp.leftMargin = 6 * d;
        tv.setLayoutParams(lp);
        tv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { onClick.run(); }
        });
        row.addView(tv);
    }

    private static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return (bytes / 1024) + " KB";
        return String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    private static void writeText(File f, String content) throws Exception {
        try (FileOutputStream fos = new FileOutputStream(f)) {
            fos.write(content.getBytes("UTF-8"));
        }
    }

    private static String readText(File f) {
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
