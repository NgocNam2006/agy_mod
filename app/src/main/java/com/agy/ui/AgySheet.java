package com.agy.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Custom HyperOS / Material-3 Bottom Sheet dialog framework.
 * Eliminates the default gray Android AlertDialog chrome across all Mod UIs.
 */
public final class AgySheet {

    public static final int COLOR_SURFACE = Color.parseColor("#111623");
    public static final int COLOR_CARD = Color.parseColor("#1A2234");
    public static final int COLOR_CARD_ACTIVE = Color.parseColor("#1E3A5F");
    public static final int COLOR_BORDER = Color.parseColor("#2B364D");
    public static final int COLOR_ACCENT = Color.parseColor("#38BDF8");
    public static final int COLOR_PRIMARY_BTN = Color.parseColor("#0284C7");
    public static final int COLOR_DANGER_BTN = Color.parseColor("#DC2626");
    public static final int COLOR_TEXT = Color.parseColor("#F8FAFC");
    public static final int COLOR_MUTED = Color.parseColor("#94A3B8");

    private final Dialog dialog;
    private final LinearLayout bodyContainer;
    private final LinearLayout footerContainer;
    private final int dp;

    private AgySheet(Activity activity, String title, String subtitle, boolean cancelable) {
        this.dp = dp(activity, 1);
        this.dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(cancelable);
        dialog.setCanceledOnTouchOutside(cancelable);

        LinearLayout sheet = new LinearLayout(activity);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(16 * dp, 10 * dp, 16 * dp, 18 * dp);

        GradientDrawable sheetBg = new GradientDrawable();
        sheetBg.setColor(COLOR_SURFACE);
        sheetBg.setCornerRadii(new float[]{
                24 * dp, 24 * dp, 24 * dp, 24 * dp,
                0, 0, 0, 0
        });
        sheetBg.setStroke(dp, COLOR_BORDER);
        sheet.setBackground(sheetBg);

        // Drag handle pill
        View handle = new View(activity);
        GradientDrawable handleBg = new GradientDrawable();
        handleBg.setColor(Color.parseColor("#475569"));
        handleBg.setCornerRadius(3 * dp);
        handle.setBackground(handleBg);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(40 * dp, 4 * dp);
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.bottomMargin = 12 * dp;
        handle.setLayoutParams(hlp);
        sheet.addView(handle);

        // Header row (Title + Subtitle + Circular Close Button)
        LinearLayout headerRow = new LinearLayout(activity);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hdrLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hdrLp.bottomMargin = 12 * dp;
        headerRow.setLayoutParams(hdrLp);

        LinearLayout titleCol = new LinearLayout(activity);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView titleView = new TextView(activity);
        titleView.setText(title);
        titleView.setTextColor(COLOR_TEXT);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17.5f);
        titleView.setTypeface(null, Typeface.BOLD);
        titleCol.addView(titleView);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView subView = new TextView(activity);
            subView.setText(subtitle);
            subView.setTextColor(COLOR_ACCENT);
            subView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            subView.setPadding(0, 2 * dp, 0, 0);
            titleCol.addView(subView);
        }
        headerRow.addView(titleCol);

        if (cancelable) {
            TextView closeBtn = new TextView(activity);
            closeBtn.setText("✕");
            closeBtn.setTextColor(COLOR_MUTED);
            closeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            closeBtn.setGravity(Gravity.CENTER);
            GradientDrawable cbg = new GradientDrawable();
            cbg.setColor(COLOR_CARD);
            cbg.setCornerRadius(16 * dp);
            cbg.setStroke(dp, COLOR_BORDER);
            closeBtn.setBackground(cbg);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(32 * dp, 32 * dp);
            clp.leftMargin = 10 * dp;
            closeBtn.setLayoutParams(clp);
            closeBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                }
            });
            headerRow.addView(closeBtn);
        }
        sheet.addView(headerRow);

        // Scrollable Body
        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        int maxBodyH = (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.62f);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.weight = 0;
        scroll.setLayoutParams(slp);

        this.bodyContainer = new LinearLayout(activity);
        bodyContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(bodyContainer);

        // Cap scroll height neatly when content is tall
        LinearLayout scrollWrap = new LinearLayout(activity) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                int maxSpec = MeasureSpec.makeMeasureSpec(maxBodyH, MeasureSpec.AT_MOST);
                super.onMeasure(widthMeasureSpec, maxSpec);
            }
        };
        scrollWrap.setOrientation(LinearLayout.VERTICAL);
        scrollWrap.addView(scroll);
        sheet.addView(scrollWrap);

        // Footer button bar
        this.footerContainer = new LinearLayout(activity);
        footerContainer.setOrientation(LinearLayout.HORIZONTAL);
        footerContainer.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        flp.topMargin = 14 * dp;
        footerContainer.setLayoutParams(flp);
        footerContainer.setVisibility(View.GONE);
        sheet.addView(footerContainer);

        dialog.setContentView(sheet);

        Window win = dialog.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            win.setGravity(Gravity.BOTTOM);
            win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams lp = win.getAttributes();
            lp.dimAmount = 0.62f;
            lp.windowAnimations = android.R.style.Animation_InputMethod;
            win.setAttributes(lp);
            win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
    }

    private static boolean isActivityAlive(Activity activity) {
        return activity != null && !activity.isFinishing() && !activity.isDestroyed();
    }

    public static AgySheet create(Activity activity, String title, String subtitle) {
        return new AgySheet(activity, title, subtitle, true);
    }

    public static AgySheet createNonCancelable(Activity activity, String title, String subtitle) {
        return new AgySheet(activity, title, subtitle, false);
    }

    public LinearLayout body() {
        return bodyContainer;
    }

    public Dialog dialog() {
        return dialog;
    }

    public int dp(int value) {
        return value * dp;
    }

    public static int dp(Context ctx, int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, ctx.getResources().getDisplayMetrics());
    }

    public AgySheet addSecondaryButton(Activity activity, String label, final Runnable onClick) {
        addButtonInternal(activity, label, COLOR_CARD, COLOR_BORDER, COLOR_TEXT, onClick, true);
        return this;
    }

    public AgySheet addPrimaryButton(Activity activity, String label, final Runnable onClick) {
        addButtonInternal(activity, label, COLOR_PRIMARY_BTN, COLOR_ACCENT, Color.WHITE, onClick, true);
        return this;
    }

    public AgySheet addDangerButton(Activity activity, String label, final Runnable onClick) {
        addButtonInternal(activity, label, COLOR_DANGER_BTN, Color.parseColor("#F87171"), Color.WHITE, onClick, true);
        return this;
    }

    public AgySheet addKeepOpenButton(Activity activity, String label, boolean primary, final Runnable onClick) {
        addButtonInternal(activity, label,
                primary ? COLOR_PRIMARY_BTN : COLOR_CARD,
                primary ? COLOR_ACCENT : COLOR_BORDER,
                primary ? Color.WHITE : COLOR_TEXT,
                onClick, false);
        return this;
    }

    private void addButtonInternal(Activity activity, String label, int bgColor, int strokeColor,
                                   int textColor, final Runnable onClick, final boolean dismissAfter) {
        footerContainer.setVisibility(View.VISIBLE);
        TextView btn = new TextView(activity);
        btn.setText(label);
        btn.setTextColor(textColor);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(16 * dp, 11 * dp, 16 * dp, 11 * dp);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(12 * dp);
        bg.setStroke(dp, strokeColor);
        btn.setBackground(bg);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (footerContainer.getChildCount() > 0) {
            lp.leftMargin = 8 * dp;
        }
        btn.setLayoutParams(lp);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (dismissAfter) {
                    dialog.dismiss();
                }
                if (onClick != null) {
                    onClick.run();
                }
            }
        });
        footerContainer.addView(btn);
    }

    public void show() {
        try {
            dialog.show();
        } catch (Exception ignored) {
        }
    }

    public void dismiss() {
        try {
            dialog.dismiss();
        } catch (Exception ignored) {
        }
    }

    /** Styled card helper for consistent HyperOS card surfaces. */
    public static GradientDrawable cardBg(Context ctx, int fillColor, int strokeColor) {
        int d = dp(ctx, 1);
        GradientDrawable g = new GradientDrawable();
        g.setColor(fillColor);
        g.setCornerRadius(14 * d);
        g.setStroke(d, strokeColor);
        return g;
    }

    /** Convenience: styled message sheet. */
    public static void showMessage(Activity activity, String title, String subtitle,
                                   CharSequence message, String primaryLabel, Runnable onPrimary) {
        if (!isActivityAlive(activity)) return;
        AgySheet sheet = create(activity, title, subtitle);
        TextView tv = new TextView(activity);
        tv.setText(message);
        tv.setTextColor(COLOR_TEXT);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        tv.setLineSpacing(sheet.dp(3), 1.15f);
        tv.setPadding(sheet.dp(12), sheet.dp(12), sheet.dp(12), sheet.dp(12));
        tv.setBackground(cardBg(activity, COLOR_CARD, COLOR_BORDER));
        sheet.body().addView(tv);
        if (primaryLabel != null && onPrimary != null) {
            sheet.addSecondaryButton(activity, "Close", null);
            sheet.addPrimaryButton(activity, primaryLabel, onPrimary);
        } else {
            sheet.addPrimaryButton(activity, "OK", null);
        }
        sheet.show();
    }

    /** Convenience: styled confirm sheet with Cancel + Primary/Danger button. */
    public static void showConfirm(Activity activity, String title, CharSequence message,
                                   String confirmLabel, boolean danger, Runnable onConfirm) {
        if (!isActivityAlive(activity)) return;
        AgySheet sheet = create(activity, title, null);
        TextView tv = new TextView(activity);
        tv.setText(message);
        tv.setTextColor(COLOR_TEXT);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        tv.setLineSpacing(sheet.dp(3), 1.15f);
        tv.setPadding(sheet.dp(12), sheet.dp(12), sheet.dp(12), sheet.dp(12));
        tv.setBackground(cardBg(activity, COLOR_CARD, COLOR_BORDER));
        sheet.body().addView(tv);
        sheet.addSecondaryButton(activity, "Cancel", null);
        if (danger) {
            sheet.addDangerButton(activity, confirmLabel, onConfirm);
        } else {
            sheet.addPrimaryButton(activity, confirmLabel, onConfirm);
        }
        sheet.show();
    }

    /** Convenience: styled selectable item list sheet. */
    public interface OnIndexClick {
        void onClick(int index);
    }

    public static void showActionList(Activity activity, String title, String subtitle,
                                      String[] titles, String[] subtitles, final OnIndexClick listener) {
        if (!isActivityAlive(activity)) return;
        final AgySheet sheet = create(activity, title, subtitle);
        int d = sheet.dp(1);
        for (int i = 0; i < titles.length; i++) {
            final int idx = i;
            LinearLayout card = new LinearLayout(activity);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(14 * d, 12 * d, 14 * d, 12 * d);
            card.setBackground(cardBg(activity, COLOR_CARD, COLOR_BORDER));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = 8 * d;
            card.setLayoutParams(lp);

            TextView t = new TextView(activity);
            t.setText(titles[i]);
            t.setTextColor(COLOR_TEXT);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            t.setTypeface(null, Typeface.BOLD);
            card.addView(t);

            if (subtitles != null && i < subtitles.length && subtitles[i] != null && !subtitles[i].isEmpty()) {
                TextView s = new TextView(activity);
                s.setText(subtitles[i]);
                s.setTextColor(COLOR_MUTED);
                s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                s.setPadding(0, 3 * d, 0, 0);
                card.addView(s);
            }
            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sheet.dismiss();
                    if (listener != null) listener.onClick(idx);
                }
            });
            sheet.body().addView(card);
        }
        sheet.show();
    }

    /** Convenience: styled single-choice sheet (e.g. UI Scale). */
    public static void showSingleChoice(Activity activity, String title, String subtitle,
                                        String[] labels, int selectedIdx, final OnIndexClick listener) {
        if (!isActivityAlive(activity)) return;
        final AgySheet sheet = create(activity, title, subtitle);
        int d = sheet.dp(1);
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            boolean active = (i == selectedIdx);
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(14 * d, 12 * d, 14 * d, 12 * d);
            row.setBackground(cardBg(activity, active ? COLOR_CARD_ACTIVE : COLOR_CARD,
                    active ? COLOR_ACCENT : COLOR_BORDER));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = 7 * d;
            row.setLayoutParams(lp);

            TextView t = new TextView(activity);
            t.setText(labels[i]);
            t.setTextColor(active ? Color.WHITE : COLOR_TEXT);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            t.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
            t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(t);

            TextView mark = new TextView(activity);
            mark.setText(active ? "●" : "○");
            mark.setTextColor(active ? COLOR_ACCENT : COLOR_MUTED);
            mark.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            row.addView(mark);

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sheet.dismiss();
                    if (listener != null) listener.onClick(idx);
                }
            });
            sheet.body().addView(row);
        }
        sheet.show();
    }

    /** Convenience: styled multi-choice sheet with card checkboxes. */
    public interface OnMultiConfirm {
        void onConfirm(boolean[] checked);
    }

    public static void showMultiChoice(final Activity activity, String title, String subtitle,
                                       String[] labels, final boolean[] checked,
                                       String primaryLabel, boolean dangerPrimary,
                                       String secondaryLabel, final Runnable onSecondary,
                                       final OnMultiConfirm onConfirm) {
        if (!isActivityAlive(activity)) return;
        final AgySheet sheet = create(activity, title, subtitle);
        int d = sheet.dp(1);
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            final LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(13 * d, 11 * d, 13 * d, 11 * d);
            row.setBackground(cardBg(activity, checked[idx] ? COLOR_CARD_ACTIVE : COLOR_CARD,
                    checked[idx] ? COLOR_ACCENT : COLOR_BORDER));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = 7 * d;
            row.setLayoutParams(lp);

            final TextView box = new TextView(activity);
            box.setText(checked[idx] ? "✓" : "");
            box.setTextColor(Color.WHITE);
            box.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            box.setTypeface(null, Typeface.BOLD);
            box.setGravity(Gravity.CENTER);
            box.setBackground(cardBg(activity, checked[idx] ? COLOR_PRIMARY_BTN : COLOR_SURFACE,
                    checked[idx] ? COLOR_ACCENT : COLOR_BORDER));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(24 * d, 24 * d);
            blp.rightMargin = 12 * d;
            box.setLayoutParams(blp);
            row.addView(box);

            TextView t = new TextView(activity);
            t.setText(labels[idx]);
            t.setTextColor(COLOR_TEXT);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(t);

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    checked[idx] = !checked[idx];
                    row.setBackground(cardBg(activity, checked[idx] ? COLOR_CARD_ACTIVE : COLOR_CARD,
                            checked[idx] ? COLOR_ACCENT : COLOR_BORDER));
                    box.setText(checked[idx] ? "✓" : "");
                    box.setBackground(cardBg(activity, checked[idx] ? COLOR_PRIMARY_BTN : COLOR_SURFACE,
                            checked[idx] ? COLOR_ACCENT : COLOR_BORDER));
                }
            });
            sheet.body().addView(row);
        }

        if (secondaryLabel != null) {
            sheet.addSecondaryButton(activity, secondaryLabel, onSecondary);
        }
        Runnable primaryRun = new Runnable() {
            @Override
            public void run() {
                if (onConfirm != null) onConfirm.onConfirm(checked);
            }
        };
        if (dangerPrimary) {
            sheet.addDangerButton(activity, primaryLabel, primaryRun);
        } else {
            sheet.addPrimaryButton(activity, primaryLabel, primaryRun);
        }
        sheet.show();
    }
}
