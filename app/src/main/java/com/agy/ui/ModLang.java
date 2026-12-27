package com.agy.ui;

import android.content.Context;

import com.agy.ui.webview.DesktopModePrefs;

import java.util.Locale;

/**
 * Lightweight VI / EN / Auto localization helper for all Mod HyperOS Bottom Sheets.
 */
public final class ModLang {

    private ModLang() {
    }

    public static boolean isVietnamese(Context ctx) {
        if (ctx == null) return true;
        String pref = DesktopModePrefs.getModLang(ctx);
        if ("vi".equals(pref)) return true;
        if ("en".equals(pref)) return false;
        String sys = Locale.getDefault().getLanguage();
        return "vi".equalsIgnoreCase(sys);
    }

    public static String t(Context ctx, String vi, String en) {
        return isVietnamese(ctx) ? vi : en;
    }

    public static String label(Context ctx) {
        String pref = DesktopModePrefs.getModLang(ctx);
        if ("vi".equals(pref)) return "Tiếng Việt";
        if ("en".equals(pref)) return "English";
        return "Auto";
    }

    public static void showPicker(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final String[] vals = new String[]{"auto", "vi", "en"};
        String[] labels = new String[]{
                "Auto (Theo ngôn ngữ thiết bị)",
                "Tiếng Việt",
                "English"
        };
        String cur = DesktopModePrefs.getModLang(activity);
        int idx = "vi".equals(cur) ? 1 : "en".equals(cur) ? 2 : 0;
        AgySheet.showSingleChoice(activity,
                t(activity, "Ngôn ngữ giao diện Mod", "Mod UI Language"),
                t(activity, "Áp dụng cho toàn bộ HyperOS Bottom Sheet", "Applies to all Mod Bottom Sheets"),
                labels, idx, new AgySheet.OnIndexClick() {
                    @Override
                    public void onClick(int which) {
                        DesktopModePrefs.setModLang(activity, vals[which]);
                        ModToolsDialog.show(activity);
                    }
                });
    }
}
