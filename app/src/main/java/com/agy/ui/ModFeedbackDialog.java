package com.agy.ui;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.agy.BuildConfig;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Dedicated "Gửi Ý Kiến Phản Hồi Cho Mod Author" HyperOS Bottom Sheet.
 * Mirrors the native feedback form layout and delivers submissions directly
 * to the Mod Author's Telegram Bot (credentials injected via CI GitHub Secrets).
 */
public final class ModFeedbackDialog {

    private ModFeedbackDialog() {
    }

    public static void show(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;

        final String[] categories = new String[]{
                ModLang.t(activity, "Báo cáo lỗi", "Bug report"),
                ModLang.t(activity, "Yêu cầu tính năng", "Feature request"),
                ModLang.t(activity, "Góp ý giao diện / Mod", "UI / Mod suggestion"),
                ModLang.t(activity, "Ý kiến phản hồi chung", "General feedback")
        };
        final int[] selectedIdx = new int[]{0};
        final boolean[] includeDevice = new boolean[]{true};
        final boolean[] sending = new boolean[]{false};

        final AgySheet sheet = AgySheet.create(
                activity,
                ModLang.t(activity, "Gửi Ý Kiến Phản Hồi Cho Mod Author", "Send Feedback to Mod Author"),
                ModLang.t(activity, "Phản hồi được gửi trực tiếp tới tác giả bản Mod qua Telegram",
                        "Sent directly to the Mod Author via Telegram"));
        final int d = sheet.dp(1);
        LinearLayout body = sheet.body();

        // Section: Category
        addLabel(activity, body, d, ModLang.t(activity, "Loại ý kiến phản hồi", "Feedback type"));

        final LinearLayout[] radioRows = new LinearLayout[categories.length];
        final TextView[] radioMarks = new TextView[categories.length];
        for (int i = 0; i < categories.length; i++) {
            final int idx = i;
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(12 * d, 9 * d, 12 * d, 9 * d);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = 5 * d;
            row.setLayoutParams(rlp);

            TextView mark = new TextView(activity);
            mark.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            mark.setPadding(0, 0, 10 * d, 0);
            row.addView(mark);

            TextView label = new TextView(activity);
            label.setText(categories[i]);
            label.setTextColor(AgySheet.COLOR_TEXT);
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            row.addView(label);

            radioRows[i] = row;
            radioMarks[i] = mark;
            body.addView(row);
        }

        // Section: Description guide (matches native form)
        addLabel(activity, body, d, ModLang.t(activity, "Mô tả", "Description"));
        TextView guide = new TextView(activity);
        guide.setText(ModLang.t(activity,
                "Hãy mô tả chi tiết sự cố hoặc góp ý của bạn:\n"
                + "• Các bước tái hiện sự cố\n"
                + "• Hành vi mong đợi & hành vi thực tế\n"
                + "• Mọi thông báo lỗi hoặc thông tin liên quan",
                "Please describe your issue or suggestion clearly:\n"
                + "• Steps to reproduce\n"
                + "• Expected vs actual behavior\n"
                + "• Any error messages or relevant details"));
        guide.setTextColor(AgySheet.COLOR_MUTED);
        guide.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        guide.setLineSpacing(2 * d, 1.15f);
        guide.setPadding(2 * d, 0, 2 * d, 8 * d);
        body.addView(guide);

        final EditText descInput = new EditText(activity);
        descInput.setHint(ModLang.t(activity, "Mô tả lỗi hoặc ý kiến của bạn (tối thiểu 10 ký tự)...",
                "Describe your issue or feedback (at least 10 characters)..."));
        descInput.setTextColor(AgySheet.COLOR_TEXT);
        descInput.setHintTextColor(AgySheet.COLOR_MUTED);
        descInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        descInput.setGravity(Gravity.TOP | Gravity.START);
        descInput.setMinLines(4);
        descInput.setMaxLines(7);
        descInput.setPadding(11 * d, 10 * d, 11 * d, 10 * d);
        descInput.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dlp.bottomMargin = 9 * d;
        descInput.setLayoutParams(dlp);
        body.addView(descInput);

        // Optional Steps to Reproduce (shown for Bug Report)
        final TextView stepsLabel = addLabel(activity, body, d,
                ModLang.t(activity, "Các bước tái hiện (tùy chọn)", "Steps to reproduce (optional)"));
        final EditText stepsInput = new EditText(activity);
        stepsInput.setHint(ModLang.t(activity, "Ví dụ: 1. Vào Cài đặt -> Mod app  2. Bấm...",
                "e.g. 1. Open Settings -> Mod app  2. Tap..."));
        stepsInput.setTextColor(AgySheet.COLOR_TEXT);
        stepsInput.setHintTextColor(AgySheet.COLOR_MUTED);
        stepsInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        stepsInput.setGravity(Gravity.TOP | Gravity.START);
        stepsInput.setMinLines(2);
        stepsInput.setMaxLines(4);
        stepsInput.setPadding(11 * d, 9 * d, 11 * d, 9 * d);
        stepsInput.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stlp.bottomMargin = 9 * d;
        stepsInput.setLayoutParams(stlp);
        body.addView(stepsInput);

        // Optional contact
        addLabel(activity, body, d, ModLang.t(activity, "Tên / Liên hệ (không bắt buộc)", "Name / Contact (optional)"));
        final EditText contactInput = new EditText(activity);
        contactInput.setHint(ModLang.t(activity, "@telegram, Zalo hoặc tên của bạn...",
                "@telegram, email or your name..."));
        contactInput.setSingleLine(true);
        contactInput.setTextColor(AgySheet.COLOR_TEXT);
        contactInput.setHintTextColor(AgySheet.COLOR_MUTED);
        contactInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        contactInput.setPadding(11 * d, 9 * d, 11 * d, 9 * d);
        contactInput.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = 9 * d;
        contactInput.setLayoutParams(clp);
        body.addView(contactInput);

        // Include device info toggle row
        final LinearLayout devRow = new LinearLayout(activity);
        devRow.setOrientation(LinearLayout.HORIZONTAL);
        devRow.setGravity(Gravity.CENTER_VERTICAL);
        devRow.setPadding(11 * d, 9 * d, 11 * d, 9 * d);
        final TextView devMark = new TextView(activity);
        devMark.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        devMark.setTypeface(null, Typeface.BOLD);
        devMark.setPadding(0, 0, 10 * d, 0);
        devRow.addView(devMark);
        TextView devLabel = new TextView(activity);
        devLabel.setText(ModLang.t(activity,
                "Đính kèm phiên bản App (v" + BuildConfig.APP_VERSION_NAME + ") & thông số máy",
                "Attach App Version (v" + BuildConfig.APP_VERSION_NAME + ") & device info"));
        devLabel.setTextColor(AgySheet.COLOR_TEXT);
        devLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        devRow.addView(devLabel);
        body.addView(devRow);

        final Runnable refreshState = new Runnable() {
            @Override
            public void run() {
                for (int i = 0; i < categories.length; i++) {
                    boolean active = (i == selectedIdx[0]);
                    radioRows[i].setBackground(AgySheet.cardBg(activity,
                            active ? AgySheet.COLOR_CARD_ACTIVE : AgySheet.COLOR_CARD,
                            active ? AgySheet.COLOR_ACCENT : AgySheet.COLOR_BORDER));
                    radioMarks[i].setText(active ? "●" : "○");
                    radioMarks[i].setTextColor(active ? AgySheet.COLOR_ACCENT : AgySheet.COLOR_MUTED);
                }
                int vis = (selectedIdx[0] == 0) ? View.VISIBLE : View.GONE;
                stepsLabel.setVisibility(vis);
                stepsInput.setVisibility(vis);

                devRow.setBackground(AgySheet.cardBg(activity,
                        includeDevice[0] ? AgySheet.COLOR_CARD_ACTIVE : AgySheet.COLOR_CARD,
                        includeDevice[0] ? AgySheet.COLOR_ACCENT : AgySheet.COLOR_BORDER));
                devMark.setText(includeDevice[0] ? "☑" : "☐");
                devMark.setTextColor(includeDevice[0] ? AgySheet.COLOR_ACCENT : AgySheet.COLOR_MUTED);
            }
        };

        for (int i = 0; i < categories.length; i++) {
            final int idx = i;
            radioRows[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedIdx[0] = idx;
                    refreshState.run();
                }
            });
        }
        devRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                includeDevice[0] = !includeDevice[0];
                refreshState.run();
            }
        });
        refreshState.run();

        sheet.addKeepOpenButton(activity, ModLang.t(activity, "Gửi phản hồi", "Send Feedback"), true, new Runnable() {
            @Override
            public void run() {
                if (sending[0]) return;
                String desc = descInput.getText().toString().trim();
                if (desc.length() < 10) {
                    Toast.makeText(activity,
                            ModLang.t(activity, "Vui lòng nhập mô tả ít nhất 10 ký tự",
                                    "Please enter at least 10 characters"),
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                String token = BuildConfig.TG_BOT_TOKEN;
                String chatId = BuildConfig.TG_CHAT_ID;
                if (token == null || token.isEmpty() || chatId == null || chatId.isEmpty()) {
                    Toast.makeText(activity,
                            ModLang.t(activity, "Bản build này chưa cấu hình Telegram Bot",
                                    "Telegram feedback is not configured in this build"),
                            Toast.LENGTH_LONG).show();
                    return;
                }

                String cat = categories[selectedIdx[0]];
                String steps = stepsInput.getText().toString().trim();
                String contact = contactInput.getText().toString().trim();

                StringBuilder msg = new StringBuilder();
                msg.append("📩 PHẢN HỒI MỚI — Antigravity Mod\n");
                msg.append("━━━━━━━━━━━━━━━━━━━━\n");
                msg.append("• Loại: ").append(cat).append("\n");
                if (!contact.isEmpty()) {
                    msg.append("• Người gửi: ").append(contact).append("\n");
                }
                msg.append("\n📝 Mô tả:\n").append(desc).append("\n");
                if (selectedIdx[0] == 0 && !steps.isEmpty()) {
                    msg.append("\n🔁 Các bước tái hiện:\n").append(steps).append("\n");
                }
                if (includeDevice[0]) {
                    msg.append("\n📱 Thiết bị:\n");
                    msg.append("• App: v").append(BuildConfig.APP_VERSION_NAME)
                            .append(" (code ").append(BuildConfig.APP_VERSION_CODE)
                            .append(") | Core ").append(BuildConfig.CORE_VERSION).append("\n");
                    msg.append("• Device: ").append(Build.MANUFACTURER).append(" ").append(Build.MODEL)
                            .append(" (Android ").append(Build.VERSION.RELEASE)
                            .append(", API ").append(Build.VERSION.SDK_INT).append(")\n");
                }

                sending[0] = true;
                Toast.makeText(activity, ModLang.t(activity, "Đang gửi phản hồi...", "Sending feedback..."), Toast.LENGTH_SHORT).show();
                sendToTelegram(activity, token, chatId, msg.toString(), sheet, sending);
            }
        });

        sheet.show();
    }

    private static void sendToTelegram(final MainActivity activity, final String token, final String chatId,
                                       final String text, final AgySheet sheet, final boolean[] sending) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean ok = false;
                String err = "";
                try {
                    URL url = new URL("https://api.telegram.org/bot" + token + "/sendMessage");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setConnectTimeout(12000);
                    conn.setReadTimeout(15000);
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

                    JSONObject payload = new JSONObject();
                    payload.put("chat_id", chatId);
                    payload.put("text", text);
                    byte[] data = payload.toString().getBytes("UTF-8");
                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(data);
                    }
                    int code = conn.getResponseCode();
                    InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
                    String resp = readAll(is);
                    if (code >= 200 && code < 300) {
                        ok = true;
                    } else {
                        err = "HTTP " + code + ": " + resp;
                    }
                } catch (Exception e) {
                    err = e.getMessage();
                }

                final boolean finalOk = ok;
                final String finalErr = err;
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        sending[0] = false;
                        if (finalOk) {
                            sheet.dismiss();
                            Toast.makeText(activity,
                                    ModLang.t(activity, "✅ Đã gửi phản hồi tới Mod Author! Cảm ơn bạn.",
                                            "✅ Feedback sent to Mod Author! Thank you."),
                                    Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(activity,
                                    ModLang.t(activity, "Gửi thất bại: " + finalErr, "Failed to send: " + finalErr),
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        }, "agy-tg-feedback").start();
    }

    private static TextView addLabel(MainActivity ctx, LinearLayout parent, int d, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(AgySheet.COLOR_ACCENT);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(2 * d, 8 * d, 2 * d, 5 * d);
        parent.addView(tv);
        return tv;
    }

    private static String readAll(InputStream is) {
        if (is == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"))) {
            String l;
            while ((l = br.readLine()) != null) sb.append(l);
        } catch (Exception ignored) {
        }
        return sb.toString();
    }
}
