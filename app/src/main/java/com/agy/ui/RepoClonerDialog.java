package com.agy.ui;

import android.content.Intent;
import android.net.Uri;
import android.util.Base64;
import android.util.TypedValue;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.agy.util.AppFileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Antigravity Mod v4.2 Project Transfer Tools:
 *   1. GitHub Repo Cloner (clone public or private repos via $GITHUB_TOKEN + My Repos picker)
 *   2. Clean Project .zip & Share (strips .git, node_modules, .env, __pycache__ & opens Android Share)
 */
public final class RepoClonerDialog {

    private static final String DOCS_DIR = "/storage/emulated/0/Documents";
    private static final Set<String> EXCLUDE_DIRS = new HashSet<>(Arrays.asList(
            ".git", "node_modules", "__pycache__", ".venv", "venv", "dist", "build", ".gradle", ".idea"));
    private static final Set<String> EXCLUDE_FILES = new HashSet<>(Arrays.asList(
            ".env", ".env.local", ".env.production", ".DS_Store"));

    private RepoClonerDialog() {
    }

    // =========================================================================
    // 1. GITHUB REPO CLONER (PUBLIC & PRIVATE)
    // =========================================================================

    public static void showRepoCloner(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final String token = readToken(activity);

        final AgySheet sheet = AgySheet.create(
                activity,
                ModLang.t(activity, "Clone Repo từ GitHub (1 chạm)", "GitHub Repo Cloner (1-Tap)"),
                token.isEmpty()
                        ? ModLang.t(activity, "Hỗ trợ repo công khai (thêm GitHub Token để clone Private)",
                                "Public repos ready (add GitHub Token for Private repos)")
                        : ModLang.t(activity, "Đã có GitHub Token — hỗ trợ cả repo Private!",
                                "GitHub Token detected — Private repos supported!"));
        int d = sheet.dp(1);
        LinearLayout body = sheet.body();

        final EditText urlInput = new EditText(activity);
        urlInput.setHint("https://github.com/owner/repo  or  owner/repo");
        urlInput.setSingleLine(true);
        urlInput.setTextColor(AgySheet.COLOR_TEXT);
        urlInput.setHintTextColor(AgySheet.COLOR_MUTED);
        urlInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        urlInput.setPadding(11 * d, 10 * d, 11 * d, 10 * d);
        urlInput.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        body.addView(urlInput);

        TextView note = new TextView(activity);
        note.setText(ModLang.t(activity,
                "Tự động lưu vào /storage/emulated/0/Documents/<tên-repo> và chèn prompt mở dự án vào chat.",
                "Clones into /storage/emulated/0/Documents/<repo> and inserts a starter prompt into chat."));
        note.setTextColor(AgySheet.COLOR_MUTED);
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        note.setPadding(2 * d, 8 * d, 2 * d, 0);
        body.addView(note);

        if (!token.isEmpty()) {
            sheet.addSecondaryButton(activity, ModLang.t(activity, "Chọn Repo của tôi", "My GitHub Repos"), new Runnable() {
                @Override
                public void run() {
                    pickMyGitHubRepo(activity, token);
                }
            });
        }
        sheet.addPrimaryButton(activity, "Clone", new Runnable() {
            @Override
            public void run() {
                String raw = urlInput.getText().toString().trim();
                if (raw.isEmpty()) {
                    Toast.makeText(activity, ModLang.t(activity, "Hãy nhập URL hoặc owner/repo", "Enter a repo URL or owner/repo"), Toast.LENGTH_SHORT).show();
                    return;
                }
                cloneRepo(activity, normalizeUrl(raw), token);
            }
        });
        sheet.show();
    }

    private static void pickMyGitHubRepo(final MainActivity activity, final String token) {
        Toast.makeText(activity, ModLang.t(activity, "Đang tải danh sách repo của bạn...", "Loading your GitHub repos..."), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    HttpURLConnection conn = (HttpURLConnection) new URL(
                            "https://api.github.com/user/repos?sort=updated&per_page=25").openConnection();
                    conn.setRequestProperty("Authorization", "Bearer " + token);
                    conn.setRequestProperty("Accept", "application/vnd.github+json");
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(12000);
                    int code = conn.getResponseCode();
                    if (code != 200) throw new Exception("HTTP " + code);
                    StringBuilder sb = new StringBuilder();
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                        String l;
                        while ((l = br.readLine()) != null) sb.append(l);
                    }
                    JSONArray arr = new JSONArray(sb.toString());
                    final String[] names = new String[arr.length()];
                    final String[] subs = new String[arr.length()];
                    final String[] urls = new String[arr.length()];
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.getJSONObject(i);
                        boolean priv = o.optBoolean("private", false);
                        names[i] = (priv ? "🔒 " : "🌐 ") + o.optString("full_name");
                        subs[i] = o.optString("description", "");
                        urls[i] = o.optString("clone_url");
                    }
                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (activity.isFinishing()) return;
                            if (names.length == 0) {
                                Toast.makeText(activity, "No repos found", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            AgySheet.showActionList(activity,
                                    ModLang.t(activity, "Chọn Repo để Clone", "Select Repository to Clone"),
                                    names.length + " repos",
                                    names, subs,
                                    new AgySheet.OnIndexClick() {
                                        @Override
                                        public void onClick(int which) {
                                            cloneRepo(activity, urls[which], token);
                                        }
                                    });
                        }
                    });
                } catch (final Exception e) {
                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(activity, "GitHub API error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }, "agy-gh-repos").start();
    }

    private static void cloneRepo(final MainActivity activity, final String repoUrl, final String token) {
        Toast.makeText(activity, ModLang.t(activity, "Đang clone " + repoUrl + "...", "Cloning " + repoUrl + "..."), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String repoName = repoUrl;
                if (repoName.endsWith(".git")) repoName = repoName.substring(0, repoName.length() - 4);
                int sl = repoName.lastIndexOf('/');
                if (sl >= 0 && sl + 1 < repoName.length()) repoName = repoName.substring(sl + 1);
                repoName = repoName.replaceAll("[^a-zA-Z0-9._-]", "-");
                if (repoName.isEmpty()) repoName = "cloned-repo-" + (System.currentTimeMillis() % 10000);

                File docs = new File(DOCS_DIR);
                docs.mkdirs();
                File dest = new File(docs, repoName);
                if (dest.exists()) {
                    dest = new File(docs, repoName + "-" + (System.currentTimeMillis() % 1000));
                }

                String out;
                boolean ok = false;
                try {
                    File filesDir = activity.getFilesDir();
                    String prefix = new File(filesDir, "usr").getAbsolutePath();
                    File bash = new File(prefix, "bin/bash");
                    String shell = bash.exists() ? bash.getAbsolutePath() : "/system/bin/sh";
                    String cert = new File(prefix, "etc/tls/cert.pem").getAbsolutePath();
                    String authFlag = "";
                    if (!token.isEmpty() && repoUrl.contains("github.com")) {
                        String b64 = Base64.encodeToString(("x-access-token:" + token).getBytes(), Base64.NO_WRAP);
                        authFlag = " -c 'http.extraheader=AUTHORIZATION: basic " + b64 + "'";
                    }
                    String safeUrl = repoUrl.replace("'", "'\"'\"'");
                    String safeDest = dest.getAbsolutePath().replace("'", "'\"'\"'");
                    String cmd = "export GIT_CONFIG_NOSYSTEM=1; "
                            + "git -c 'http.sslcainfo=" + cert + "'" + authFlag
                            + " clone --depth 1 '" + safeUrl + "' '" + safeDest + "' 2>&1"
                            + " && git config --global --add safe.directory '" + safeDest + "'";
                    ProcessBuilder pb = new ProcessBuilder(shell, "-c", cmd);
                    pb.redirectErrorStream(true);
                    pb.environment().put("HOME", filesDir.getAbsolutePath());
                    pb.environment().put("PREFIX", prefix);
                    pb.environment().put("PATH", prefix + "/bin:/system/bin");
                    Process p = pb.start();
                    StringBuilder sb = new StringBuilder();
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                        String l;
                        while ((l = br.readLine()) != null) sb.append(l).append("\n");
                    }
                    int code = p.waitFor();
                    ok = (code == 0);
                    out = sb.toString().trim();
                } catch (Exception e) {
                    out = "Error: " + e.getMessage();
                }

                final boolean finalOk = ok;
                final String finalOut = out;
                final String destPath = dest.getAbsolutePath();
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (finalOk) {
                            activity.insertChatPrompt("I just cloned `" + repoUrl + "` into `" + destPath + "`. Please inspect the repository and summarize its structure.");
                            Toast.makeText(activity,
                                    ModLang.t(activity, "✅ Đã clone vào " + destPath, "✅ Cloned into " + destPath),
                                    Toast.LENGTH_LONG).show();
                        } else {
                            AgySheet.showMessage(activity, "Git Clone Failed", repoUrl, finalOut, null, null);
                        }
                    }
                });
            }
        }, "agy-git-clone").start();
    }

    private static String normalizeUrl(String raw) {
        if (raw.startsWith("http://") || raw.startsWith("https://")) return raw;
        return "https://github.com/" + raw;
    }

    // =========================================================================
    // 2. CLEAN PROJECT .ZIP & ANDROID SHARE
    // =========================================================================

    public static void showProjectZipShare(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final List<File> projects = FileExplorerDialog.discoverProjects(activity);
        if (projects.isEmpty()) {
            Toast.makeText(activity,
                    ModLang.t(activity, "Không tìm thấy dự án nào trong Documents/ hoặc scratch/",
                            "No project folders found in Documents/ or scratch/"),
                    Toast.LENGTH_LONG).show();
            return;
        }
        String[] titles = new String[projects.size()];
        String[] subs = new String[projects.size()];
        for (int i = 0; i < projects.size(); i++) {
            titles[i] = projects.get(i).getName();
            subs[i] = projects.get(i).getAbsolutePath();
        }
        AgySheet.showActionList(activity,
                ModLang.t(activity, "Nén & Chia sẻ Dự án (.zip sạch)", "Clean Project .zip & Share"),
                ModLang.t(activity, "Tự loại bỏ .git, node_modules, __pycache__ & .env (an toàn không lộ key)",
                        "Auto-excludes .git, node_modules, __pycache__ & .env"),
                titles, subs,
                new AgySheet.OnIndexClick() {
                    @Override
                    public void onClick(int which) {
                        zipAndPromptShare(activity, projects.get(which));
                    }
                });
    }

    private static void zipAndPromptShare(final MainActivity activity, final File projectDir) {
        Toast.makeText(activity, ModLang.t(activity, "Đang nén " + projectDir.getName() + "...",
                "Zipping " + projectDir.getName() + "..."), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                File outDir = new File(DOCS_DIR, "agy_exports");
                outDir.mkdirs();
                String ts = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
                final File zipFile = new File(outDir, projectDir.getName() + "_" + ts + ".zip");
                final int[] fileCount = new int[]{0};
                String err = null;
                try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipFile))) {
                    addDirToZip(projectDir, projectDir.getName(), zos, fileCount);
                } catch (Exception e) {
                    err = e.getMessage();
                }

                final String finalErr = err;
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (finalErr != null) {
                            Toast.makeText(activity, "Zip error: " + finalErr, Toast.LENGTH_LONG).show();
                            return;
                        }
                        String sizeStr = String.format(Locale.US, "%.2f MB", zipFile.length() / (1024.0 * 1024.0));
                        AgySheet.showMessage(activity,
                                ModLang.t(activity, "Đã nén dự án sạch (.zip)", "Clean Project Archive Ready"),
                                fileCount[0] + " files  •  " + sizeStr,
                                ModLang.t(activity,
                                        "File: " + zipFile.getAbsolutePath() + "\n(Đã tự loại bỏ .git, node_modules, __pycache__ & .env)",
                                        "File: " + zipFile.getAbsolutePath() + "\n(Excluded .git, node_modules, __pycache__ & .env)"),
                                ModLang.t(activity, "Chia sẻ (.zip)", "Share .zip"),
                                new Runnable() {
                                    @Override
                                    public void run() {
                                        shareFile(activity, zipFile);
                                    }
                                });
                    }
                });
            }
        }, "agy-proj-zip").start();
    }

    private static void addDirToZip(File dir, String basePath, ZipOutputStream zos, int[] count) throws Exception {
        File[] list = dir.listFiles();
        if (list == null) return;
        byte[] buf = new byte[8192];
        for (File f : list) {
            String name = f.getName();
            if (f.isDirectory()) {
                if (EXCLUDE_DIRS.contains(name)) continue;
                addDirToZip(f, basePath + "/" + name, zos, count);
            } else {
                if (EXCLUDE_FILES.contains(name) || f.length() > 25 * 1024 * 1024) continue;
                zos.putNextEntry(new ZipEntry(basePath + "/" + name));
                try (FileInputStream fis = new FileInputStream(f)) {
                    int r;
                    while ((r = fis.read(buf)) != -1) zos.write(buf, 0, r);
                }
                zos.closeEntry();
                count[0]++;
            }
        }
    }

    private static void shareFile(MainActivity activity, File file) {
        try {
            Uri uri = AppFileProvider.getUriForFile(activity, file);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("application/zip");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(Intent.createChooser(i, ModLang.t(activity, "Chia sẻ dự án .zip", "Share Project .zip")));
        } catch (Exception e) {
            Toast.makeText(activity, "Share failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private static String readToken(MainActivity activity) {
        File f = new File(activity.getFilesDir(), ".gemini/config/github_token");
        if (!f.isFile()) return "";
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"))) {
            String l = br.readLine();
            return l == null ? "" : l.trim();
        } catch (Exception e) {
            return "";
        }
    }
}
