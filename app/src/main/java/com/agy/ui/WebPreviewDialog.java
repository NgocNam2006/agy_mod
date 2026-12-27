package com.agy.ui;

import android.annotation.SuppressLint;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.http.SslError;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.ConsoleMessage;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * In-App Live Web Preview + Console Catcher (HyperOS Bottom Sheet).
 * Previews local dev servers (localhost:3000/5173/8000/8080) with live JS
 * console error capture and 1-tap "Send Errors to AI".
 */
public final class WebPreviewDialog {

    private static String lastUrl = "http://127.0.0.1:3000";

    private WebPreviewDialog() {
    }

    @SuppressLint("SetJavaScriptEnabled")
    public static void show(final MainActivity activity) {
        show(activity, lastUrl);
    }

    @SuppressLint("SetJavaScriptEnabled")
    public static void show(final MainActivity activity, String initialUrl) {
        if (activity == null || activity.isFinishing()) return;
        final String startUrl = (initialUrl == null || initialUrl.trim().isEmpty())
                ? lastUrl : initialUrl.trim();
        lastUrl = startUrl;

        final List<String> consoleErrors = new ArrayList<>();

        final AgySheet sheet = AgySheet.create(
                activity,
                ModLang.t(activity, "Xem trước Web & Bắt lỗi Console", "Live Web Preview & Console Catcher"),
                ModLang.t(activity, "Xem trực tiếp localhost & gửi lỗi JS cho AI sửa ngay", "Preview localhost & send JS console errors to AI"));
        final int d = sheet.dp(1);
        LinearLayout body = sheet.body();

        // URL input row
        LinearLayout urlRow = new LinearLayout(activity);
        urlRow.setOrientation(LinearLayout.HORIZONTAL);
        urlRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams urlRowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        urlRowLp.bottomMargin = 8 * d;
        urlRow.setLayoutParams(urlRowLp);

        final EditText urlInput = new EditText(activity);
        urlInput.setText(startUrl);
        urlInput.setHint("http://127.0.0.1:3000");
        urlInput.setSingleLine(true);
        urlInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        urlInput.setTextColor(AgySheet.COLOR_TEXT);
        urlInput.setHintTextColor(AgySheet.COLOR_MUTED);
        urlInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        urlInput.setPadding(10 * d, 8 * d, 10 * d, 8 * d);
        urlInput.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        urlInput.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        urlRow.addView(urlInput);

        TextView goBtn = makeChip(activity, d, "Go", AgySheet.COLOR_PRIMARY_BTN, Color.WHITE);
        LinearLayout.LayoutParams goLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        goLp.leftMargin = 6 * d;
        goBtn.setLayoutParams(goLp);
        urlRow.addView(goBtn);
        body.addView(urlRow);

        // Quick port chips
        LinearLayout portRow = new LinearLayout(activity);
        portRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        prLp.bottomMargin = 8 * d;
        portRow.setLayoutParams(prLp);

        final int[] ports = new int[]{3000, 5173, 8000, 8080};

        // Console error summary bar
        final TextView errBar = new TextView(activity);
        errBar.setText(ModLang.t(activity, "Console: 0 lỗi", "Console: 0 errors"));
        errBar.setTextColor(Color.parseColor("#22C55E"));
        errBar.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        errBar.setTypeface(Typeface.MONOSPACE);
        errBar.setPadding(10 * d, 7 * d, 10 * d, 7 * d);
        errBar.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams ebLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ebLp.bottomMargin = 8 * d;
        errBar.setLayoutParams(ebLp);

        final Runnable updateErrBar = new Runnable() {
            @Override
            public void run() {
                int n = consoleErrors.size();
                if (n == 0) {
                    errBar.setText(ModLang.t(activity, "Console: 0 lỗi (Sạch)", "Console: 0 errors (Clean)"));
                    errBar.setTextColor(Color.parseColor("#22C55E"));
                } else {
                    String last = consoleErrors.get(n - 1);
                    if (last.length() > 90) last = last.substring(0, 90) + "...";
                    errBar.setText("Console: " + n + " error(s) — " + last);
                    errBar.setTextColor(Color.parseColor("#F87171"));
                }
            }
        };

        errBar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (consoleErrors.isEmpty()) {
                    Toast.makeText(activity, ModLang.t(activity, "Chưa có lỗi Console nào", "No console errors captured"), Toast.LENGTH_SHORT).show();
                    return;
                }
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < consoleErrors.size(); i++) {
                    sb.append(i + 1).append(". ").append(consoleErrors.get(i)).append("\n\n");
                }
                AgySheet.showMessage(activity,
                        ModLang.t(activity, "Chi tiết lỗi Console", "Captured Console Errors"),
                        consoleErrors.size() + " item(s)",
                        sb.toString().trim(),
                        ModLang.t(activity, "Gửi lỗi cho AI", "Send to AI"),
                        new Runnable() {
                            @Override
                            public void run() {
                                sendErrorsToAi(activity, urlInput.getText().toString().trim(), consoleErrors);
                                sheet.dismiss();
                            }
                        });
            }
        });

        // Embedded preview WebView
        final WebView preview = new WebView(activity);
        WebSettings ws = preview.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setAllowFileAccess(false);
        ws.setLoadWithOverviewMode(true);
        ws.setUseWideViewPort(true);
        ws.setBuiltInZoomControls(true);
        ws.setDisplayZoomControls(false);
        preview.setBackgroundColor(Color.parseColor("#0B1020"));

        int previewH = Math.max(280 * d, (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.42f));
        LinearLayout.LayoutParams wvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, previewH);
        wvLp.bottomMargin = 8 * d;
        preview.setLayoutParams(wvLp);

        preview.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (request != null && request.getUrl() != null) {
                    String u = request.getUrl().toString();
                    urlInput.setText(u);
                    lastUrl = u;
                }
                return false;
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request != null && request.isForMainFrame() && error != null) {
                    String msg = "[Network] " + error.getDescription() + " (" + request.getUrl() + ")";
                    consoleErrors.add(msg);
                    activity.runOnUiThread(updateErrBar);
                }
            }

            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                String u = error != null ? error.getUrl() : "";
                if (u != null && (u.startsWith("https://127.0.0.1") || u.startsWith("https://localhost"))) {
                    handler.proceed();
                } else {
                    handler.cancel();
                }
            }
        });

        preview.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage cm) {
                if (cm != null && (cm.messageLevel() == ConsoleMessage.MessageLevel.ERROR
                        || cm.messageLevel() == ConsoleMessage.MessageLevel.WARNING)) {
                    String tag = cm.messageLevel() == ConsoleMessage.MessageLevel.ERROR ? "ERROR" : "WARN";
                    String src = cm.sourceId() != null ? cm.sourceId() : "";
                    int slash = src.lastIndexOf('/');
                    if (slash >= 0 && slash + 1 < src.length()) src = src.substring(slash + 1);
                    String entry = "[" + tag + "] " + cm.message()
                            + (src.isEmpty() ? "" : " (" + src + ":" + cm.lineNumber() + ")");
                    if (consoleErrors.size() < 40) {
                        consoleErrors.add(entry);
                        activity.runOnUiThread(updateErrBar);
                    }
                }
                return true;
            }
        });

        final Runnable loadCurrentUrl = new Runnable() {
            @Override
            public void run() {
                String u = urlInput.getText().toString().trim();
                if (u.isEmpty()) return;
                if (!u.startsWith("http://") && !u.startsWith("https://")) {
                    u = "http://" + u;
                    urlInput.setText(u);
                }
                lastUrl = u;
                consoleErrors.clear();
                updateErrBar.run();
                preview.loadUrl(u);
            }
        };

        for (final int p : ports) {
            TextView chip = makeChip(activity, d, ":" + p, AgySheet.COLOR_CARD, AgySheet.COLOR_TEXT);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            clp.rightMargin = 5 * d;
            chip.setLayoutParams(clp);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    urlInput.setText("http://127.0.0.1:" + p);
                    loadCurrentUrl.run();
                }
            });
            portRow.addView(chip);
        }

        goBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadCurrentUrl.run();
            }
        });

        body.addView(portRow);
        body.addView(errBar);
        body.addView(preview);

        sheet.addKeepOpenButton(activity, ModLang.t(activity, "Tải lại", "Reload"), false, new Runnable() {
            @Override
            public void run() {
                loadCurrentUrl.run();
            }
        });
        sheet.addPrimaryButton(activity, ModLang.t(activity, "Gửi lỗi cho AI", "Send Errors to AI"), new Runnable() {
            @Override
            public void run() {
                sendErrorsToAi(activity, urlInput.getText().toString().trim(), consoleErrors);
            }
        });

        sheet.dialog().setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface dialog) {
                try {
                    preview.stopLoading();
                    preview.destroy();
                } catch (Exception ignored) {
                }
            }
        });

        sheet.show();
        loadCurrentUrl.run();
    }

    private static void sendErrorsToAi(MainActivity activity, String url, List<String> errors) {
        if (errors.isEmpty()) {
            Toast.makeText(activity, ModLang.t(activity, "Không có lỗi Console để gửi", "No console errors to send"), Toast.LENGTH_SHORT).show();
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("I previewed ").append(url).append(" in Live Web Preview and got these console errors. Please diagnose and fix them:\n```\n");
        for (String e : errors) {
            sb.append(e).append("\n");
        }
        sb.append("```");
        activity.insertChatPrompt(sb.toString());
        Toast.makeText(activity, ModLang.t(activity, "Đã chèn lỗi Console vào ô chat!", "Inserted console errors into chat!"), Toast.LENGTH_SHORT).show();
    }

    private static TextView makeChip(MainActivity ctx, int d, String text, int bgColor, int textColor) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(textColor);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(10 * d, 7 * d, 10 * d, 7 * d);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(10 * d);
        bg.setStroke(d, AgySheet.COLOR_BORDER);
        tv.setBackground(bg);
        return tv;
    }
}
