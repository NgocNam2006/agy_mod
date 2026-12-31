package com.agy.ui.webview;

import android.content.Context;

/** Persists Antigravity Mod UI & tool preferences. */
public final class DesktopModePrefs {

    private static final String PREFS = "agy_prefs";
    private static final String KEY_DESKTOP_MODE = "desktop_mode";
    private static final String KEY_KEEP_SCREEN_ON = "keep_screen_on";
    private static final String KEY_UI_SCALE = "ui_scale";
    private static final String KEY_SKILLS_SYNC_REPO = "skills_sync_repo";
    private static final String KEY_DESKTOP_LAYOUT_MODDED = "desktop_layout_modded";
    private static final String KEY_UI_CUSTOM_JSON = "ui_custom_json";
    private static final String KEY_IMMERSIVE_MODE = "immersive_mode";
    private static final String KEY_APP_LOCK = "app_lock_enabled";
    private static final String KEY_AUTO_BACKUP_OTA = "auto_backup_ota";
    private static final String KEY_PROMPT_SNIPPETS = "prompt_snippets_json";
    private static final String KEY_MOD_LANG = "mod_ui_lang";
    private static final String KEY_QUICK_DOT = "quick_dot_enabled";
    private static final String KEY_QUICK_DOT_X = "quick_dot_x_ratio";
    private static final String KEY_QUICK_DOT_Y = "quick_dot_y_ratio";
    private static final String KEY_QUICK_DOT_ITEMS = "quick_dot_items";
    private static final String KEY_QUICK_DOT_OPT_MIGRATED = "quick_dot_optimizer_v432";
    private static final String DEFAULT_QUICK_DOT_ITEMS = "files,server,preview,optimizer,clip,git,pad";
    private static final String KEY_MOD_BEGINNER_MODE = "mod_beginner_mode";
    private static final String KEY_LEGAL_CONSENT = "legal_security_consent_v1";
    private static final String KEY_DIFF_COUNTER = "diff_counter_enabled";
    private static final String KEY_DIFF_COUNTER_X = "diff_counter_x_ratio";
    private static final String KEY_DIFF_COUNTER_Y = "diff_counter_y_ratio";
    private static final String KEY_NIGHT_SHIELD = "night_shield_enabled";
    private static final String KEY_NIGHT_SHIELD_LEVEL = "night_shield_level";
    private static final String KEY_SCREEN_ORIENTATION = "screen_orientation_mode";

    private DesktopModePrefs() {
    }

    public static boolean isDesktopMode(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_DESKTOP_MODE, false);
    }

    public static void setDesktopMode(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_DESKTOP_MODE, enabled).apply();
    }

    public static boolean isKeepScreenOn(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_KEEP_SCREEN_ON, false);
    }

    public static void setKeepScreenOn(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_KEEP_SCREEN_ON, enabled).apply();
    }

    public static int getUiScale(Context context) {
        int val = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(KEY_UI_SCALE, 100);
        return Math.max(85, Math.min(125, val));
    }

    public static void setUiScale(Context context, int percent) {
        int clamped = Math.max(85, Math.min(125, percent));
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putInt(KEY_UI_SCALE, clamped).apply();
    }

    public static String getSkillsSyncRepo(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_SKILLS_SYNC_REPO, "");
    }

    public static void setSkillsSyncRepo(Context context, String url) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_SKILLS_SYNC_REPO, url == null ? "" : url.trim()).apply();
    }

    public static boolean isDesktopLayoutModded(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_DESKTOP_LAYOUT_MODDED, true);
    }

    public static void setDesktopLayoutModded(Context context, boolean modded) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_DESKTOP_LAYOUT_MODDED, modded).apply();
    }

    public static String getUiCustomJson(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_UI_CUSTOM_JSON, "{}");
    }

    public static void setUiCustomJson(Context context, String json) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_UI_CUSTOM_JSON, json == null ? "{}" : json).apply();
    }

    public static boolean isImmersiveMode(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_IMMERSIVE_MODE, false);
    }

    public static void setImmersiveMode(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_IMMERSIVE_MODE, enabled).apply();
    }

    public static boolean isAppLockEnabled(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_APP_LOCK, false);
    }

    public static void setAppLockEnabled(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_APP_LOCK, enabled).apply();
    }

    public static boolean isAutoBackupBeforeOta(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_AUTO_BACKUP_OTA, true);
    }

    public static void setAutoBackupBeforeOta(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_AUTO_BACKUP_OTA, enabled).apply();
    }

    public static String getPromptSnippetsJson(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_PROMPT_SNIPPETS, "");
    }

    public static void setPromptSnippetsJson(Context context, String json) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_PROMPT_SNIPPETS, json == null ? "" : json).apply();
    }

    public static String getModLang(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_MOD_LANG, "auto");
    }

    public static void setModLang(Context context, String lang) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_MOD_LANG, lang == null ? "auto" : lang).apply();
    }

    public static boolean isQuickDotEnabled(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_QUICK_DOT, false);
    }

    public static void setQuickDotEnabled(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_QUICK_DOT, enabled).apply();
    }

    public static float getQuickDotXRatio(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getFloat(KEY_QUICK_DOT_X, 1.0f);
    }

    public static float getQuickDotYRatio(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getFloat(KEY_QUICK_DOT_Y, 0.65f);
    }

    public static void setQuickDotPosition(Context context, float xRatio, float yRatio) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putFloat(KEY_QUICK_DOT_X, Math.max(0f, Math.min(1f, xRatio)))
                .putFloat(KEY_QUICK_DOT_Y, Math.max(0.08f, Math.min(0.92f, yRatio)))
                .apply();
    }

    public static String getQuickDotItems(Context context) {
        android.content.SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String saved = prefs.getString(KEY_QUICK_DOT_ITEMS, null);
        if (saved == null) {
            return DEFAULT_QUICK_DOT_ITEMS;
        }
        if (!prefs.getBoolean(KEY_QUICK_DOT_OPT_MIGRATED, false)) {
            if (!saved.isEmpty() && !("," + saved + ",").contains(",optimizer,")) {
                saved = saved + ",optimizer";
            }
            prefs.edit()
                    .putString(KEY_QUICK_DOT_ITEMS, saved)
                    .putBoolean(KEY_QUICK_DOT_OPT_MIGRATED, true)
                    .apply();
        }
        return saved;
    }

    public static void setQuickDotItems(Context context, String csv) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_QUICK_DOT_ITEMS, csv == null ? "" : csv)
                .putBoolean(KEY_QUICK_DOT_OPT_MIGRATED, true)
                .apply();
    }

    /** True = Simple / Beginner-friendly mode (default); False = Full Pro mode. */
    public static boolean isModBeginnerMode(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_MOD_BEGINNER_MODE, true);
    }

    public static void setModBeginnerMode(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_MOD_BEGINNER_MODE, enabled).apply();
    }

    public static boolean isLegalConsentAccepted(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_LEGAL_CONSENT, false);
    }

    public static void setLegalConsentAccepted(Context context, boolean accepted) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_LEGAL_CONSENT, accepted).apply();
    }

    public static boolean isDiffCounterEnabled(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_DIFF_COUNTER, true);
    }

    public static void setDiffCounterEnabled(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_DIFF_COUNTER, enabled).apply();
    }

    public static float getDiffCounterXRatio(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getFloat(KEY_DIFF_COUNTER_X, 0.02f);
    }

    public static float getDiffCounterYRatio(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getFloat(KEY_DIFF_COUNTER_Y, 0.14f);
    }

    public static void setDiffCounterPosition(Context context, float xRatio, float yRatio) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putFloat(KEY_DIFF_COUNTER_X, Math.max(0f, Math.min(1f, xRatio)))
                .putFloat(KEY_DIFF_COUNTER_Y, Math.max(0.06f, Math.min(0.92f, yRatio)))
                .apply();
    }

    public static boolean isNightShieldEnabled(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_NIGHT_SHIELD, false);
    }

    public static void setNightShieldEnabled(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_NIGHT_SHIELD, enabled).apply();
    }

    public static int getNightShieldLevel(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(KEY_NIGHT_SHIELD_LEVEL, 1);
    }

    public static void setNightShieldLevel(Context context, int level) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putInt(KEY_NIGHT_SHIELD_LEVEL, Math.max(0, Math.min(2, level))).apply();
    }

    public static int getScreenOrientationMode(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(KEY_SCREEN_ORIENTATION, 0);
    }

    public static void setScreenOrientationMode(Context context, int mode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putInt(KEY_SCREEN_ORIENTATION, Math.max(0, Math.min(2, mode))).apply();
    }
}
