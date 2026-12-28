package com.agy.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * Additional Vibe Coding & Dev Suite sheets (HyperOS Bottom Sheets):
 *   1. Mini API Tester (Postman-lite: GET/POST/PUT/DELETE + Send to AI)
 *   2. Android Crash / Logcat Catcher (via Shizuku rish + Send Crash to AI)
 *   3. Clipboard History (last 12 copied snippets -> 1-tap insert into chat)
 */
public final class ApiTesterDialog {

    private static String lastMethod = "GET";
    private static String lastApiUrl = "http://127.0.0.1:8000/api/health";

    private ApiTesterDialog() {
    }

    // =========================================================================
    // 1. MINI API TESTER (POSTMAN LITE)
    // =========================================================================

    public static void showApiTester(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final String[] methods = new String[]{"GET", "POST", "PUT", "DELETE"};
        final String[] selectedMethod = new String[]{lastMethod};
        final String[] lastResult = new String[]{""};

        final AgySheet sheet = AgySheet.create(
                activity,
                ModLang.t(activity, "Mini API Tester (Postman thu gọn)", "Mini API Tester"),
                ModLang.t(activity, "Test API localhost / external & gửi kết quả cho AI debug", "Test localhost/external APIs & send response to AI"));
        final int d = sheet.dp(1);
        LinearLayout body = sheet.body();

        // Method chips
        LinearLayout mRow = new LinearLayout(activity);
        mRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mrLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mrLp.bottomMargin = 8 * d;
        mRow.setLayoutParams(mrLp);

        final TextView[] methodChips = new TextView[methods.length];
        for (int i = 0; i < methods.length; i++) {
            final int idx = i;
            TextView tv = new TextView(activity);
            tv.setText(methods[i]);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            tv.setTypeface(null, Typeface.BOLD);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(8 * d, 7 * d, 8 * d, 7 * d);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i < methods.length - 1) clp.rightMargin = 5 * d;
            tv.setLayoutParams(clp);
            methodChips[i] = tv;
            mRow.addView(tv);
        }
        final Runnable refreshChips = new Runnable() {
            @Override
            public void run() {
                for (int i = 0; i < methods.length; i++) {
                    boolean active = methods[i].equals(selectedMethod[0]);
                    methodChips[i].setTextColor(active ? Color.WHITE : AgySheet.COLOR_MUTED);
                    GradientDrawable bg = new GradientDrawable();
                    bg.setColor(active ? AgySheet.COLOR_PRIMARY_BTN : AgySheet.COLOR_CARD);
                    bg.setCornerRadius(10 * d);
                    bg.setStroke(d, active ? AgySheet.COLOR_ACCENT : AgySheet.COLOR_BORDER);
                    methodChips[i].setBackground(bg);
                }
            }
        };
        for (int i = 0; i < methods.length; i++) {
            final int idx = i;
            methodChips[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedMethod[0] = methods[idx];
                    lastMethod = methods[idx];
                    refreshChips.run();
                }
            });
        }
        refreshChips.run();
        body.addView(mRow);

        final EditText urlInput = makeField(activity, d, "https://... or http://127.0.0.1:8000/api", lastApiUrl, false);
        urlInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        body.addView(urlInput);

        // Quick URL presets for beginners
        LinearLayout uRow = new LinearLayout(activity);
        uRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams urlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        urlp.bottomMargin = 8 * d;
        uRow.setLayoutParams(urlp);
        String[] uLabels = new String[]{":3000/api", ":8000/api", ModLang.t(activity, "Test mẫu JSON", "Sample JSON")};
        final String[] uUrls = new String[]{
                "http://127.0.0.1:3000/api/health",
                "http://127.0.0.1:8000/api/health",
                "https://jsonplaceholder.typicode.com/todos/1"
        };
        for (int i = 0; i < uLabels.length; i++) {
            final String targetUrl = uUrls[i];
            TextView uc = new TextView(activity);
            uc.setText(uLabels[i]);
            uc.setTextColor(AgySheet.COLOR_ACCENT);
            uc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            uc.setTypeface(null, Typeface.BOLD);
            uc.setGravity(Gravity.CENTER);
            uc.setPadding(6 * d, 6 * d, 6 * d, 6 * d);
            uc.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i < uLabels.length - 1) clp.rightMargin = 5 * d;
            uc.setLayoutParams(clp);
            uc.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    urlInput.setText(targetUrl);
                    lastApiUrl = targetUrl;
                }
            });
            uRow.addView(uc);
        }
        body.addView(uRow);

        final EditText authInput = makeField(activity, d, "Authorization (optional, e.g. Bearer ...)", "", false);
        body.addView(authInput);

        final EditText bodyInput = makeField(activity, d, "JSON Body (for POST/PUT), e.g. {\"hello\":\"world\"}", "", true);
        body.addView(bodyInput);

        final TextView outputView = new TextView(activity);
        outputView.setText(ModLang.t(activity, "Chưa gửi request nào.", "No request sent yet."));
        outputView.setTextColor(AgySheet.COLOR_MUTED);
        outputView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        outputView.setTypeface(Typeface.MONOSPACE);
        outputView.setTextIsSelectable(true);
        outputView.setPadding(10 * d, 10 * d, 10 * d, 10 * d);
        outputView.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        body.addView(outputView);

        sheet.addSecondaryButton(activity, ModLang.t(activity, "Gửi cho AI", "Send to AI"), new Runnable() {
            @Override
            public void run() {
                if (lastResult[0].isEmpty()) {
                    Toast.makeText(activity, ModLang.t(activity, "Hãy bấm Send trước", "Send a request first"), Toast.LENGTH_SHORT).show();
                    return;
                }
                activity.insertChatPrompt("Help me analyze/debug this API response:\n```\n" + lastResult[0] + "\n```");
                Toast.makeText(activity, ModLang.t(activity, "Đã chèn kết quả API vào ô chat!", "Inserted API result into chat!"), Toast.LENGTH_SHORT).show();
            }
        });
        sheet.addKeepOpenButton(activity, "Send", true, new Runnable() {
            @Override
            public void run() {
                final String urlStr = urlInput.getText().toString().trim();
                final String method = selectedMethod[0];
                final String auth = authInput.getText().toString().trim();
                final String reqBody = bodyInput.getText().toString().trim();
                if (urlStr.isEmpty()) return;
                lastApiUrl = urlStr;
                outputView.setText("Sending " + method + " " + urlStr + "...");
                outputView.setTextColor(AgySheet.COLOR_ACCENT);

                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        long t0 = System.currentTimeMillis();
                        String resultText;
                        boolean ok = false;
                        try {
                            HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
                            conn.setRequestMethod(method);
                            conn.setConnectTimeout(10000);
                            conn.setReadTimeout(15000);
                            conn.setRequestProperty("Accept", "application/json, text/plain, */*");
                            if (!auth.isEmpty()) conn.setRequestProperty("Authorization", auth);
                            if (("POST".equals(method) || "PUT".equals(method)) && !reqBody.isEmpty()) {
                                conn.setDoOutput(true);
                                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                                try (OutputStream os = conn.getOutputStream()) {
                                    os.write(reqBody.getBytes("UTF-8"));
                                }
                            }
                            int code = conn.getResponseCode();
                            long ms = System.currentTimeMillis() - t0;
                            ok = code >= 200 && code < 400;
                            InputStream is = ok ? conn.getInputStream() : conn.getErrorStream();
                            String raw = readStream(is);
                            String pretty = tryPrettyJson(raw);
                            if (pretty.length() > 4000) pretty = pretty.substring(0, 4000) + "\n... (truncated)";
                            resultText = method + " " + urlStr + "\nHTTP " + code + "  •  " + ms + " ms\n\n" + pretty;
                        } catch (Exception e) {
                            long ms = System.currentTimeMillis() - t0;
                            resultText = method + " " + urlStr + "\nERROR (" + ms + " ms): " + e.getMessage();
                        }
                        final String finalOut = resultText;
                        final boolean finalOk = ok;
                        lastResult[0] = finalOut;
                        activity.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                outputView.setText(finalOut);
                                outputView.setTextColor(finalOk ? Color.parseColor("#E2E8F0") : Color.parseColor("#F87171"));
                            }
                        });
                    }
                }, "agy-api-tester").start();
            }
        });
        sheet.show();
    }

    // =========================================================================
    // 2. ANDROID CRASH / LOGCAT CATCHER (SHIZUKU RISH)
    // =========================================================================

    public static void showLogcatCatcher(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final String[] captured = new String[]{""};

        final AgySheet sheet = AgySheet.create(
                activity,
                ModLang.t(activity, "Bắt lỗi Android Crash / Logcat", "Android Crash / Logcat Catcher"),
                ModLang.t(activity, "Lọc FATAL EXCEPTION / Error qua Shizuku (rish)", "Filter FATAL EXCEPTION / Error via Shizuku (rish)"));
        int d = sheet.dp(1);
        LinearLayout body = sheet.body();

        final EditText pkgFilter = makeField(activity, d,
                ModLang.t(activity, "Lọc theo tên package / từ khóa (để trống = tất cả)", "Filter by package or keyword (empty = all)"),
                "", false);
        body.addView(pkgFilter);

        final TextView logView = new TextView(activity);
        logView.setText(ModLang.t(activity, "Đang đọc logcat qua Shizuku...", "Reading logcat via Shizuku..."));
        logView.setTextColor(AgySheet.COLOR_MUTED);
        logView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        logView.setTypeface(Typeface.MONOSPACE);
        logView.setTextIsSelectable(true);
        logView.setPadding(10 * d, 10 * d, 10 * d, 10 * d);
        logView.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        body.addView(logView);

        final Runnable fetchLogs = new Runnable() {
            @Override
            public void run() {
                final String filter = pkgFilter.getText().toString().trim().toLowerCase();
                logView.setText(ModLang.t(activity, "Đang quét logcat...", "Scanning logcat..."));
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        String result;
                        try {
                            File rish = new File(activity.getFilesDir(), "usr/bin/rish");
                            if (!rish.exists()) {
                                result = "rish binary not found yet.";
                            } else {
                                Process p = new ProcessBuilder(rish.getAbsolutePath(), "-c", "logcat -d -t 300 *:E").start();
                                StringBuilder sb = new StringBuilder();
                                int matched = 0;
                                try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                                    String line;
                                    while ((line = br.readLine()) != null) {
                                        if (filter.isEmpty() || line.toLowerCase().contains(filter)
                                                || line.contains("FATAL EXCEPTION") || line.contains("AndroidRuntime")) {
                                            sb.append(line).append("\n");
                                            matched++;
                                            if (matched >= 140) break;
                                        }
                                    }
                                }
                                int code = p.waitFor();
                                if (code != 0 && sb.length() == 0) {
                                    result = ModLang.t(activity,
                                            "Shizuku chưa chạy hoặc chưa cấp quyền cho Antigravity Mod.\nHãy mở Shizuku để bắt logcat hệ thống.",
                                            "Shizuku is not running or not authorized.\nStart Shizuku to capture system logcat.");
                                } else if (sb.length() == 0) {
                                    result = ModLang.t(activity, "Không có dòng lỗi (E/) nào khớp bộ lọc.", "No error log lines matched the filter.");
                                } else {
                                    result = sb.toString().trim();
                                }
                            }
                        } catch (Exception e) {
                            result = "Error: " + e.getMessage();
                        }
                        final String finalLog = result;
                        captured[0] = finalLog;
                        activity.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                logView.setText(finalLog);
                                logView.setTextColor(Color.parseColor("#E2E8F0"));
                            }
                        });
                    }
                }, "agy-logcat").start();
            }
        };

        sheet.addKeepOpenButton(activity, ModLang.t(activity, "Quét lại", "Refresh"), false, fetchLogs);
        sheet.addSecondaryButton(activity, "Copy", new Runnable() {
            @Override
            public void run() {
                copyText(activity, "Logcat", captured[0]);
            }
        });
        sheet.addPrimaryButton(activity, ModLang.t(activity, "Gửi Crash cho AI", "Send Crash to AI"), new Runnable() {
            @Override
            public void run() {
                if (captured[0].isEmpty()) return;
                activity.insertChatPrompt("Please diagnose this Android logcat crash/error and suggest a fix:\n```\n" + captured[0] + "\n```");
                Toast.makeText(activity, ModLang.t(activity, "Đã chèn logcat vào ô chat!", "Inserted logcat into chat!"), Toast.LENGTH_SHORT).show();
            }
        });

        sheet.show();
        fetchLogs.run();
    }

    // =========================================================================
    // 3. CLIPBOARD HISTORY (LAST 12 COPIES)
    // =========================================================================

    public static void showClipboardHistory(final MainActivity activity, final List<String> history) {
        if (activity == null || activity.isFinishing()) return;
        final List<String> snapshot = new ArrayList<>();
        if (history != null) {
            synchronized (history) {
                snapshot.addAll(history);
            }
        }

        final AgySheet sheet = AgySheet.create(
                activity,
                ModLang.t(activity, "Lịch sử Clipboard", "Clipboard History"),
                snapshot.size() + ModLang.t(activity, " mục gần nhất (chạm để dán vào chat)", " recent items (tap to insert into chat)"));
        int d = sheet.dp(1);
        LinearLayout body = sheet.body();

        if (snapshot.isEmpty()) {
            TextView empty = new TextView(activity);
            empty.setText(ModLang.t(activity,
                    "Chưa ghi nhận mục copy nào trong phiên này.\nKhi bạn copy văn bản hoặc đoạn code, chúng sẽ tự xuất hiện tại đây để dán nhanh vào chat.",
                    "No copied text recorded in this session yet.\nCopied snippets will appear here for 1-tap chat insertion."));
            empty.setTextColor(AgySheet.COLOR_MUTED);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            empty.setPadding(12 * d, 12 * d, 12 * d, 12 * d);
            empty.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
            body.addView(empty);
        } else {
            for (final String item : snapshot) {
                LinearLayout card = new LinearLayout(activity);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(11 * d, 9 * d, 11 * d, 9 * d);
                card.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                clp.bottomMargin = 6 * d;
                card.setLayoutParams(clp);

                String preview = item.replace("\r", "").trim();
                if (preview.length() > 140) preview = preview.substring(0, 140) + "...";

                TextView tv = new TextView(activity);
                tv.setText(preview);
                tv.setTextColor(AgySheet.COLOR_TEXT);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                card.addView(tv);

                TextView meta = new TextView(activity);
                meta.setText(item.length() + " chars  •  " + ModLang.t(activity, "Chạm để chèn vào chat", "Tap to insert"));
                meta.setTextColor(AgySheet.COLOR_ACCENT);
                meta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
                meta.setPadding(0, 3 * d, 0, 0);
                card.addView(meta);

                card.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        sheet.dismiss();
                        activity.insertChatPrompt(item);
                        Toast.makeText(activity, ModLang.t(activity, "Đã chèn vào ô chat!", "Inserted into chat!"), Toast.LENGTH_SHORT).show();
                    }
                });
                body.addView(card);
            }
            sheet.addSecondaryButton(activity, ModLang.t(activity, "Xóa lịch sử", "Clear"), new Runnable() {
                @Override
                public void run() {
                    if (history != null) {
                        synchronized (history) {
                            history.clear();
                        }
                    }
                    Toast.makeText(activity, ModLang.t(activity, "Đã xóa lịch sử Clipboard", "Cleared Clipboard History"), Toast.LENGTH_SHORT).show();
                }
            });
        }
        sheet.show();
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private static EditText makeField(MainActivity activity, int d, String hint, String initial, boolean multiline) {
        EditText et = new EditText(activity);
        et.setHint(hint);
        et.setText(initial);
        et.setSingleLine(!multiline);
        if (multiline) {
            et.setMinLines(2);
            et.setMaxLines(4);
            et.setGravity(Gravity.TOP | Gravity.START);
        }
        et.setTextColor(AgySheet.COLOR_TEXT);
        et.setHintTextColor(AgySheet.COLOR_MUTED);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        et.setTypeface(Typeface.MONOSPACE);
        et.setPadding(10 * d, 8 * d, 10 * d, 8 * d);
        et.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = 8 * d;
        et.setLayoutParams(lp);
        return et;
    }

    private static String readStream(InputStream is) {
        if (is == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
                if (sb.length() > 16000) break;
            }
        } catch (Exception ignored) {
        }
        return sb.toString().trim();
    }

    private static String tryPrettyJson(String raw) {
        if (raw == null || raw.isEmpty()) return "(empty body)";
        String t = raw.trim();
        try {
            if (t.startsWith("{")) return new JSONObject(t).toString(2);
            if (t.startsWith("[")) return new JSONArray(t).toString(2);
        } catch (Exception ignored) {
        }
        return raw;
    }

    private static void copyText(Context ctx, String label, String text) {
        if (text == null || text.isEmpty()) return;
        try {
            ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText(label, text));
                Toast.makeText(ctx, "Copied!", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception ignored) {
        }
    }
}
