package com.agy.ui;

import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.agy.BuildConfig;
import com.agy.ui.webview.DesktopModePrefs;

/**
 * Mandatory, non-dismissible post-login Legal & Security Consent dialog.
 * Shown once right after the user signs in (OAuthTokenStore.hasToken == true).
 * Has NO close button, ignores outside taps, and blocks hardware Back/Escape
 * until the user checks BOTH checkboxes and taps "Tiếp tục sử dụng".
 */
public final class LegalConsentDialog {

    private static volatile boolean showing = false;

    private LegalConsentDialog() {
    }

    public static void showIfNeeded(final MainActivity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        if (DesktopModePrefs.isLegalConsentAccepted(activity) || showing) return;

        showing = true;
        final boolean[] agreedLegal = new boolean[]{false};
        final boolean[] agreedSecurity = new boolean[]{false};

        final AgySheet sheet = AgySheet.createNonCancelable(
                activity,
                ModLang.t(activity, "Điều khoản Bản quyền & Bảo mật", "Legal & Security Notice"),
                ModLang.t(activity,
                        "Vui lòng đọc và đồng ý cả 2 mục bên dưới để tiếp tục sử dụng Antigravity Mod v" + BuildConfig.APP_VERSION_NAME,
                        "Please read and accept both items below to continue using Antigravity Mod v" + BuildConfig.APP_VERSION_NAME));
        final int d = sheet.dp(1);
        LinearLayout body = sheet.body();

        // Block hardware Back & Escape keys completely
        sheet.dialog().setOnKeyListener(new DialogInterface.OnKeyListener() {
            @Override
            public boolean onKey(DialogInterface dialog, int keyCode, KeyEvent event) {
                return keyCode == KeyEvent.KEYCODE_BACK
                        || keyCode == KeyEvent.KEYCODE_ESCAPE
                        || keyCode == KeyEvent.KEYCODE_SEARCH;
            }
        });
        sheet.dialog().setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface dialog) {
                showing = false;
            }
        });

        // 1. Legal & Copyright Disclaimer Card
        addInfoCard(activity, body, d,
                ModLang.t(activity, "1. Bản quyền & Miễn trừ Pháp lý (Apache-2.0)", "1. Copyright & Legal Disclaimer (Apache-2.0)"),
                ModLang.t(activity,
                        "• Bản Mod độc lập dựa trên dự án mã nguồn mở werdio325-png/antigravity-android, nâng cấp & duy trì bởi NgocNam2006 (giấy phép Apache License 2.0).\n"
                        + "• KHÔNG liên kết, không được tài trợ hay xác nhận bởi Google LLC. Mọi nhãn hiệu (Google, Android, Gemini, Antigravity) thuộc chủ sở hữu tương ứng.\n"
                        + "• Phần mềm cung cấp nguyên trạng (\"AS IS\") cho mục đích học tập & phát triển cá nhân. Người dùng tự chịu trách nhiệm hoàn toàn với mọi lệnh chạy trong Terminal, Git, Shizuku/ADB; Mod Author được miễn trừ mọi trách nhiệm pháp lý theo Điều 7 & 8 Apache-2.0.",
                        "• Independent open-source mod based on werdio325-png/antigravity-android, maintained by NgocNam2006 under Apache License 2.0.\n"
                        + "• NOT affiliated with, sponsored by, or endorsed by Google LLC. All trademarks belong to their respective owners.\n"
                        + "• Provided strictly \"AS IS\" without warranty of any kind. Users assume sole responsibility for local shell, Git, and Shizuku/ADB commands; Mod Author disclaims all liability under Apache-2.0 Sections 7 & 8."));

        // 2. Security & Privacy Card
        addInfoCard(activity, body, d,
                ModLang.t(activity, "2. Chính sách Bảo mật & Quyền riêng tư", "2. Security & Privacy Policy"),
                ModLang.t(activity,
                        "• Chạy cục bộ 100% trên thiết bị: bản Mod không thu thập, bán hay gửi mã nguồn, prompt hoặc API key của bạn về máy chủ của Mod Author.\n"
                        + "• Các khóa bí mật (.env Vault, GitHub Token) được lưu trong vùng nhớ riêng tư của ứng dụng (chmod 600); xuất chẩn đoán tự động ẩn token.\n"
                        + "• Chỉ tải APK chính thức từ GitHub Releases của NgocNam2006/agy_mod (kèm SHA256SUMS.txt). Không chạy lệnh shell không rõ nguồn gốc hoặc cấp quyền Shizuku bừa bãi.",
                        "• 100% local on-device execution: the Mod never collects or transmits your code, prompts, or API keys to any Mod Author server.\n"
                        + "• Secrets (.env Vault, GitHub Token) are stored in Android's app-private sandbox (chmod 600); diagnostic exports automatically redact tokens.\n"
                        + "• Only install official APKs from NgocNam2006/agy_mod/releases (verified with SHA256SUMS.txt) and never run untrusted shell/Shizuku commands."));

        // Checkbox 1: Legal
        final LinearLayout chk1Row = new LinearLayout(activity);
        final TextView chk1Mark = new TextView(activity);
        buildCheckRow(activity, body, d, chk1Row, chk1Mark,
                ModLang.t(activity, "Tôi đã đọc và đồng ý với Bản quyền & Miễn trừ Pháp lý",
                        "I have read and agree to the Copyright & Legal Disclaimer"));

        // Checkbox 2: Security
        final LinearLayout chk2Row = new LinearLayout(activity);
        final TextView chk2Mark = new TextView(activity);
        buildCheckRow(activity, body, d, chk2Row, chk2Mark,
                ModLang.t(activity, "Tôi đã đọc và đồng ý với Chính sách Bảo mật & Quyền riêng tư",
                        "I have read and agree to the Security & Privacy Policy"));

        // Custom full-width Continue button inside body so we can control enabled/disabled visual state cleanly
        final TextView continueBtn = new TextView(activity);
        continueBtn.setText(ModLang.t(activity, "Tiếp tục sử dụng", "Continue"));
        continueBtn.setTextColor(Color.WHITE);
        continueBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        continueBtn.setTypeface(null, Typeface.BOLD);
        continueBtn.setGravity(Gravity.CENTER);
        continueBtn.setPadding(16 * d, 13 * d, 16 * d, 13 * d);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = 10 * d;
        continueBtn.setLayoutParams(blp);
        body.addView(continueBtn);

        final Runnable refreshUi = new Runnable() {
            @Override
            public void run() {
                styleCheckRow(activity, chk1Row, chk1Mark, agreedLegal[0]);
                styleCheckRow(activity, chk2Row, chk2Mark, agreedSecurity[0]);
                boolean ready = agreedLegal[0] && agreedSecurity[0];
                continueBtn.setBackground(AgySheet.cardBg(activity,
                        ready ? AgySheet.COLOR_PRIMARY_BTN : AgySheet.COLOR_CARD,
                        ready ? AgySheet.COLOR_ACCENT : AgySheet.COLOR_BORDER));
                continueBtn.setAlpha(ready ? 1.0f : 0.45f);
            }
        };

        chk1Row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                agreedLegal[0] = !agreedLegal[0];
                refreshUi.run();
            }
        });
        chk2Row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                agreedSecurity[0] = !agreedSecurity[0];
                refreshUi.run();
            }
        });
        continueBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!agreedLegal[0] || !agreedSecurity[0]) {
                    Toast.makeText(activity,
                            ModLang.t(activity, "Vui lòng tích đồng ý cả 2 mục để tiếp tục",
                                    "Please check both boxes to continue"),
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                DesktopModePrefs.setLegalConsentAccepted(activity, true);
                showing = false;
                sheet.dismiss();
            }
        });

        refreshUi.run();
        sheet.show();
    }

    private static void addInfoCard(MainActivity ctx, LinearLayout parent, int d, String title, String content) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(12 * d, 10 * d, 12 * d, 10 * d);
        card.setBackground(AgySheet.cardBg(ctx, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = 8 * d;
        card.setLayoutParams(lp);

        TextView t = new TextView(ctx);
        t.setText(title);
        t.setTextColor(AgySheet.COLOR_ACCENT);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        t.setTypeface(null, Typeface.BOLD);
        card.addView(t);

        TextView c = new TextView(ctx);
        c.setText(content);
        c.setTextColor(AgySheet.COLOR_TEXT);
        c.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        c.setLineSpacing(2 * d, 1.18f);
        c.setPadding(0, 5 * d, 0, 0);
        card.addView(c);

        parent.addView(card);
    }

    private static void buildCheckRow(MainActivity ctx, LinearLayout parent, int d,
                                      LinearLayout row, TextView mark, String labelText) {
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(12 * d, 10 * d, 12 * d, 10 * d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = 7 * d;
        row.setLayoutParams(lp);

        mark.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        mark.setTypeface(null, Typeface.BOLD);
        mark.setPadding(0, 0, 10 * d, 0);
        row.addView(mark);

        TextView label = new TextView(ctx);
        label.setText(labelText);
        label.setTextColor(AgySheet.COLOR_TEXT);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        label.setTypeface(null, Typeface.BOLD);
        label.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(label);

        parent.addView(row);
    }

    private static void styleCheckRow(MainActivity ctx, LinearLayout row, TextView mark, boolean checked) {
        row.setBackground(AgySheet.cardBg(ctx,
                checked ? AgySheet.COLOR_CARD_ACTIVE : AgySheet.COLOR_CARD,
                checked ? AgySheet.COLOR_ACCENT : AgySheet.COLOR_BORDER));
        mark.setText(checked ? "☑" : "☐");
        mark.setTextColor(checked ? AgySheet.COLOR_ACCENT : AgySheet.COLOR_MUTED);
    }
}
