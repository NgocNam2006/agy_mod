package com.agy.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.agy.ui.webview.DesktopModePrefs;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * HyperOS Bottom Sheet Prompt Snippets: 1-tap insert frequently used prompts
 * directly into the chat composer (plus add/delete custom snippets).
 */
public final class PromptSnippetsDialog {

    private static final String[][] DEFAULTS = new String[][]{
            {"Kiểm tra bug & tối ưu", "Hãy kiểm tra kỹ toàn bộ dự án, tìm và vá các lỗi tiềm ẩn rồi tối ưu hiệu năng."},
            {"Viết Unit Test", "Hãy viết bộ unit test đầy đủ cho các module chính và chạy kiểm thử để đảm bảo pass 100%."},
            {"Cập nhật README & Push", "Cập nhật README cho đồng bộ với các thay đổi mới nhất rồi commit và push lên GitHub."},
            {"Giải thích dự án", "Hãy phân tích và tóm tắt kiến trúc tổng thể, luồng dữ liệu và các file quan trọng nhất trong dự án này."},
            {"Refactor gọn sạch", "Hãy refactor phần mã nguồn hiện tại cho gọn gàng, dễ bảo trì và giữ nguyên hành vi cũ."},
            {"Lập kế hoạch chi tiết", "Trước khi sửa code, hãy đề xuất kế hoạch triển khai từng bước rõ ràng để tôi duyệt trước."}
    };

    private PromptSnippetsDialog() {
    }

    public static void show(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final List<String[]> items = loadSnippets(activity);
        final AgySheet sheet = AgySheet.create(activity, "Prompt Snippets (Mẫu lệnh nhanh)",
                "Bấm 1 chạm để chèn thẳng vào ô chat");
        int d = sheet.dp(1);

        for (int i = 0; i < items.size(); i++) {
            final int idx = i;
            final String[] pair = items.get(i);
            LinearLayout card = new LinearLayout(activity);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(12 * d, 10 * d, 10 * d, 10 * d);
            card.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = 7 * d;
            card.setLayoutParams(lp);

            LinearLayout col = new LinearLayout(activity);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView t = new TextView(activity);
            t.setText(pair[0]);
            t.setTextColor(AgySheet.COLOR_TEXT);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            t.setTypeface(null, Typeface.BOLD);
            col.addView(t);

            TextView s = new TextView(activity);
            s.setText(pair[1]);
            s.setTextColor(AgySheet.COLOR_MUTED);
            s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            s.setMaxLines(2);
            s.setPadding(0, 2 * d, 0, 0);
            col.addView(s);
            card.addView(col);

            TextView del = new TextView(activity);
            del.setText("✕");
            del.setTextColor(AgySheet.COLOR_MUTED);
            del.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            del.setPadding(10 * d, 6 * d, 6 * d, 6 * d);
            del.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    items.remove(idx);
                    saveSnippets(activity, items);
                    sheet.dismiss();
                    show(activity);
                }
            });
            card.addView(del);

            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    sheet.dismiss();
                    insertPrompt(activity, pair[1]);
                }
            });
            sheet.body().addView(card);
        }

        sheet.addSecondaryButton(activity, "Reset", new Runnable() {
            public void run() {
                DesktopModePrefs.setPromptSnippetsJson(activity, "");
                show(activity);
            }
        });
        sheet.addPrimaryButton(activity, "+ Add Snippet", new Runnable() {
            public void run() {
                showAddSnippetSheet(activity, items);
            }
        });
        sheet.show();
    }

    private static void showAddSnippetSheet(final MainActivity activity, final List<String[]> items) {
        AgySheet sheet = AgySheet.create(activity, "Add Prompt Snippet", "Lưu mẫu lệnh thường dùng");
        int d = sheet.dp(1);

        final EditText titleIn = new EditText(activity);
        titleIn.setHint("Tiêu đề ngắn (vd: Build Android)");
        titleIn.setTextColor(AgySheet.COLOR_TEXT);
        titleIn.setHintTextColor(AgySheet.COLOR_MUTED);
        titleIn.setInputType(InputType.TYPE_CLASS_TEXT);
        titleIn.setPadding(12 * d, 10 * d, 12 * d, 10 * d);
        titleIn.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.bottomMargin = 8 * d;
        titleIn.setLayoutParams(tlp);
        sheet.body().addView(titleIn);

        final EditText bodyIn = new EditText(activity);
        bodyIn.setHint("Nội dung prompt đầy đủ...");
        bodyIn.setTextColor(AgySheet.COLOR_TEXT);
        bodyIn.setHintTextColor(AgySheet.COLOR_MUTED);
        bodyIn.setSingleLine(false);
        bodyIn.setMinLines(3);
        bodyIn.setPadding(12 * d, 10 * d, 12 * d, 10 * d);
        bodyIn.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        sheet.body().addView(bodyIn);

        sheet.addSecondaryButton(activity, "Cancel", null);
        sheet.addPrimaryButton(activity, "Save", new Runnable() {
            public void run() {
                String t = titleIn.getText().toString().trim();
                String b = bodyIn.getText().toString().trim();
                if (t.isEmpty() || b.isEmpty()) {
                    Toast.makeText(activity, "Vui lòng nhập đủ tiêu đề và nội dung", Toast.LENGTH_SHORT).show();
                    return;
                }
                items.add(0, new String[]{t, b});
                saveSnippets(activity, items);
                show(activity);
            }
        });
        sheet.show();
    }

    private static void insertPrompt(MainActivity activity, String text) {
        try {
            ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Prompt Snippet", text));
            }
        } catch (Exception ignored) {}
        activity.insertChatPrompt(text);
        Toast.makeText(activity, "Đã chèn prompt (và copy clipboard)", Toast.LENGTH_SHORT).show();
    }

    private static List<String[]> loadSnippets(Context ctx) {
        List<String[]> out = new ArrayList<String[]>();
        String raw = DesktopModePrefs.getPromptSnippetsJson(ctx);
        if (raw != null && !raw.isEmpty()) {
            try {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    out.add(new String[]{o.optString("t", ""), o.optString("b", "")});
                }
                return out;
            } catch (Exception ignored) {}
        }
        for (String[] def : DEFAULTS) {
            out.add(new String[]{def[0], def[1]});
        }
        return out;
    }

    private static void saveSnippets(Context ctx, List<String[]> items) {
        try {
            JSONArray arr = new JSONArray();
            for (String[] pair : items) {
                JSONObject o = new JSONObject();
                o.put("t", pair[0]);
                o.put("b", pair[1]);
                arr.put(o);
            }
            DesktopModePrefs.setPromptSnippetsJson(ctx, arr.toString());
        } catch (Exception ignored) {}
    }
}
