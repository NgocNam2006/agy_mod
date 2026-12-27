package com.agy.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.agy.ui.webview.DesktopModePrefs;

import org.json.JSONObject;

/**
 * HyperOS Bottom Sheet UI Studio: deep visual & layout customization for
 * Mobile, Desktop Classic, and Desktop Mod modes with 1-tap Presets and live apply.
 */
public final class UiStudioDialog {

    private UiStudioDialog() {
    }

    public static void show(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final JSONObject cfg = loadConfig(activity);

        final AgySheet sheet = AgySheet.create(
                activity,
                "UI Studio — Tùy biến Giao diện",
                "Mobile • Desktop Classic • Desktop Mod");
        int dp = sheet.dp(1);
        LinearLayout list = sheet.body();

        // 1-tap Quick Presets
        addSection(activity, list, dp, "1-TAP PRESETS (GÓI GIAO DIỆN NHANH)");
        LinearLayout presetRow1 = new LinearLayout(activity);
        presetRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        prLp.bottomMargin = 6 * dp;
        presetRow1.setLayoutParams(prLp);

        addPresetChip(activity, presetRow1, dp, "Cyber Glass", "#0EA5E9", new Runnable() {
            public void run() {
                applyPreset(activity, sheet, 960, 210, "normal", 100, "strong", 18, "#38BDF8", "list", 25, "Cyber Glass");
            }
        });
        addPresetChip(activity, presetRow1, dp, "Compact Coder", "#6366F1", new Runnable() {
            public void run() {
                applyPreset(activity, sheet, 1024, 175, "compact", 94, "subtle", 8, "#818CF8", "list", 35, "Compact Coder");
            }
        });
        list.addView(presetRow1);

        LinearLayout presetRow2 = new LinearLayout(activity);
        presetRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams prLp2 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        prLp2.bottomMargin = 8 * dp;
        presetRow2.setLayoutParams(prLp2);

        addPresetChip(activity, presetRow2, dp, "Mobile Comfort", "#10B981", new Runnable() {
            public void run() {
                applyPreset(activity, sheet, 760, 215, "cozy", 108, "medium", 20, "#10B981", "full", 20, "Mobile Comfort");
            }
        });
        addPresetChip(activity, presetRow2, dp, "Reset Default", "#475569", new Runnable() {
            public void run() {
                DesktopModePrefs.setUiCustomJson(activity, "{}");
                activity.applyUiCustomLive("{}", true);
                sheet.dismiss();
                Toast.makeText(activity, "Đã đặt lại giao diện về mặc định", Toast.LENGTH_SHORT).show();
            }
        });
        list.addView(presetRow2);

        // Desktop Mod Options
        addSection(activity, list, dp, "DESKTOP MOD & LAYOUT");
        int vpWidth = cfg.optInt("desktopWidth", 860);
        addOptionCard(activity, list, dp, sheet, "⊞", "#8B5CF6",
                "Desktop Mod Viewport Width",
                "Độ rộng khung hình ảo khi bật Desktop Mod",
                vpWidth + "px",
                new Runnable() {
                    public void run() {
                        final int[] vals = new int[]{760, 860, 960, 1024, 1280};
                        String[] labels = new String[]{
                                "Compact — 760px (Chữ to, dễ đọc)",
                                "Balanced — 860px (Mặc định)",
                                "Spacious — 960px (Rộng rãi)",
                                "Tablet — 1024px (Chuẩn iPad)",
                                "Ultra-Wide — 1280px (Chuẩn Laptop/DeX)"
                        };
                        int cur = indexOfInt(vals, cfg.optInt("desktopWidth", 860), 1);
                        AgySheet.showSingleChoice(activity, "Desktop Mod Viewport", "Chọn độ rộng khung hình ảo",
                                labels, cur, new AgySheet.OnIndexClick() {
                                    public void onClick(int i) {
                                        saveField(activity, "desktopWidth", vals[i], true);
                                        show(activity);
                                    }
                                });
                    }
                });

        int sbWidth = cfg.optInt("sidebarWidth", 210);
        addOptionCard(activity, list, dp, sheet, "▥", "#6366F1",
                "Desktop Sidebar Width",
                "Độ rộng thanh menu trái ở chế độ Desktop Mod",
                sbWidth + "px",
                new Runnable() {
                    public void run() {
                        final int[] vals = new int[]{175, 210, 250};
                        String[] labels = new String[]{
                                "Slim — 175px (Ưu tiên khung chat)",
                                "Normal — 210px (Cân đối)",
                                "Wide — 250px (Hiển thị tên dài)"
                        };
                        int cur = indexOfInt(vals, cfg.optInt("sidebarWidth", 210), 1);
                        AgySheet.showSingleChoice(activity, "Sidebar Width", "Áp dụng cho Desktop Mod",
                                labels, cur, new AgySheet.OnIndexClick() {
                                    public void onClick(int i) {
                                        saveField(activity, "sidebarWidth", vals[i], false);
                                        show(activity);
                                    }
                                });
                    }
                });

        // Mobile & Common Appearance Options
        addSection(activity, list, dp, "MOBILE & VISUAL STYLE");
        String mobHome = cfg.optString("mobileHomeDefault", "list");
        addOptionCard(activity, list, dp, sheet, "🏠", "#0EA5E9",
                "Mobile Home Default",
                "Màn hình mặc định khi mở app ở chế độ Mobile",
                "full".equals(mobHome) ? "Full Home" : "List",
                new Runnable() {
                    public void run() {
                        final String[] vals = new String[]{"list", "full"};
                        String[] labels = new String[]{
                                "Conversation List (Danh sách hội thoại + nút + New)",
                                "Full Home Wallpaper (Mở thẳng hình nền & lời chào như Desktop)"
                        };
                        int cur = "full".equals(cfg.optString("mobileHomeDefault", "list")) ? 1 : 0;
                        AgySheet.showSingleChoice(activity, "Mobile Home Default", "Chọn màn hình khởi đầu Mobile",
                                labels, cur, new AgySheet.OnIndexClick() {
                                    public void onClick(int i) {
                                        saveField(activity, "mobileHomeDefault", vals[i], false);
                                        show(activity);
                                    }
                                });
                    }
                });

        String density = cfg.optString("density", "normal");
        addOptionCard(activity, list, dp, sheet, "☰", "#14B8A6",
                "Layout Density (Mật độ hiển thị)",
                "Điều chỉnh khoảng cách đệm trên cả Mobile & Desktop",
                capitalize(density),
                new Runnable() {
                    public void run() {
                        final String[] vals = new String[]{"compact", "normal", "cozy"};
                        String[] labels = new String[]{
                                "Compact — Gọn gàng, nhiều nội dung hơn",
                                "Normal — Mặc định cân đối",
                                "Cozy — Thoáng đãng, dễ bấm cảm ứng"
                        };
                        int cur = indexOfStr(vals, cfg.optString("density", "normal"), 1);
                        AgySheet.showSingleChoice(activity, "Layout Density", null,
                                labels, cur, new AgySheet.OnIndexClick() {
                                    public void onClick(int i) {
                                        saveField(activity, "density", vals[i], false);
                                        show(activity);
                                    }
                                });
                    }
                });

        int fontPct = cfg.optInt("fontScale", 100);
        addOptionCard(activity, list, dp, sheet, "Aa", "#38BDF8",
                "Chat & Code Font Size",
                "Cỡ chữ riêng cho nội dung hội thoại và khối code",
                fontPct + "%",
                new Runnable() {
                    public void run() {
                        final int[] vals = new int[]{90, 94, 100, 108, 116, 124};
                        String[] labels = new String[]{"90% (Nhỏ gọn)", "94%", "100% (Mặc định)", "108% (To rõ)", "116%", "124% (Rất to)"};
                        int cur = indexOfInt(vals, cfg.optInt("fontScale", 100), 2);
                        AgySheet.showSingleChoice(activity, "Chat & Code Font Size", null,
                                labels, cur, new AgySheet.OnIndexClick() {
                                    public void onClick(int i) {
                                        saveField(activity, "fontScale", vals[i], false);
                                        show(activity);
                                    }
                                });
                    }
                });

        String glass = cfg.optString("glassBlur", "medium");
        addOptionCard(activity, list, dp, sheet, "◈", "#A855F7",
                "Glassmorphism Blur (Độ mờ kính)",
                "Hiệu ứng kính mờ cho khung chat & thanh công cụ",
                capitalize(glass),
                new Runnable() {
                    public void run() {
                        final String[] vals = new String[]{"off", "subtle", "medium", "strong"};
                        String[] labels = new String[]{
                                "Off — Tắt mờ (Hiệu năng tối đa)",
                                "Subtle — Nhẹ (6px)",
                                "Medium — Vừa (12px)",
                                "Strong — Kính sâu (20px)"
                        };
                        int cur = indexOfStr(vals, cfg.optString("glassBlur", "medium"), 2);
                        AgySheet.showSingleChoice(activity, "Glassmorphism Blur", null,
                                labels, cur, new AgySheet.OnIndexClick() {
                                    public void onClick(int i) {
                                        saveField(activity, "glassBlur", vals[i], false);
                                        show(activity);
                                    }
                                });
                    }
                });

        int radius = cfg.optInt("radius", 12);
        addOptionCard(activity, list, dp, sheet, "▢", "#EC4899",
                "Corner Radius (Bo góc thẻ & khung)",
                "Tùy chỉnh độ bo tròn cho thẻ, nút bấm và khung nhập",
                radius + "px",
                new Runnable() {
                    public void run() {
                        final int[] vals = new int[]{6, 12, 18, 24};
                        String[] labels = new String[]{
                                "Sharp — 6px (Vuông vức)",
                                "Balanced — 12px (Mặc định)",
                                "Rounded — 18px (Bo mềm)",
                                "Pill-Soft — 24px (Bo tròn sâu)"
                        };
                        int cur = indexOfInt(vals, cfg.optInt("radius", 12), 1);
                        AgySheet.showSingleChoice(activity, "Corner Radius", null,
                                labels, cur, new AgySheet.OnIndexClick() {
                                    public void onClick(int i) {
                                        saveField(activity, "radius", vals[i], false);
                                        show(activity);
                                    }
                                });
                    }
                });

        String accent = cfg.optString("accent", "");
        addOptionCard(activity, list, dp, sheet, "🎨", accent.isEmpty() ? "#38BDF8" : accent,
                "Accent Color Tint (Màu nhấn)",
                "Đổi màu viền sáng / nút nhấn theo sở thích",
                accent.isEmpty() ? "Theme" : accent,
                new Runnable() {
                    public void run() {
                        final String[] vals = new String[]{"", "#38BDF8", "#A855F7", "#10B981", "#F59E0B", "#F472B6", "#EF4444"};
                        String[] labels = new String[]{
                                "Theme Default (Theo theme gốc)",
                                "Cyber Cyan (#38BDF8)",
                                "Neon Violet (#A855F7)",
                                "Emerald Mint (#10B981)",
                                "Sunset Amber (#F59E0B)",
                                "Sakura Pink (#F472B6)",
                                "Crimson Red (#EF4444)"
                        };
                        int cur = indexOfStr(vals, cfg.optString("accent", ""), 0);
                        AgySheet.showSingleChoice(activity, "Accent Color Tint", null,
                                labels, cur, new AgySheet.OnIndexClick() {
                                    public void onClick(int i) {
                                        saveField(activity, "accent", vals[i], false);
                                        show(activity);
                                    }
                                });
                    }
                });

        int dim = cfg.optInt("wallpaperDim", 0);
        addOptionCard(activity, list, dp, sheet, "◐", "#F59E0B",
                "Wallpaper Dim Overlay (Độ tối hình nền)",
                "Làm dịu hình nền để chữ luôn rõ nét khi đọc lâu",
                dim + "%",
                new Runnable() {
                    public void run() {
                        final int[] vals = new int[]{0, 20, 35, 55};
                        String[] labels = new String[]{
                                "0% — Trong suốt nguyên bản",
                                "20% — Dịu nhẹ",
                                "35% — Cân bằng dễ đọc",
                                "55% — Tối sâu tập trung code"
                        };
                        int cur = indexOfInt(vals, cfg.optInt("wallpaperDim", 0), 0);
                        AgySheet.showSingleChoice(activity, "Wallpaper Dim Overlay", null,
                                labels, cur, new AgySheet.OnIndexClick() {
                                    public void onClick(int i) {
                                        saveField(activity, "wallpaperDim", vals[i], false);
                                        show(activity);
                                    }
                                });
                    }
                });

        // Wallpaper, Theme Importer, Eco & Immersive
        addSection(activity, list, dp, "WALLPAPER, THEMES & PERFORMANCE");
        boolean hasCustomWp = new java.io.File(activity.getFilesDir(), "custom_wallpaper.jpg").isFile();
        addOptionCard(activity, list, dp, sheet, "🖼", "#EC4899",
                "Custom Wallpaper (Từ Thư viện ảnh)",
                "Đặt ảnh cá nhân làm hình nền Home / Chat ngay lập tức",
                hasCustomWp ? "Active" : "Pick",
                new Runnable() {
                    public void run() {
                        AgySheet.showActionList(activity, "Custom Wallpaper", null,
                                new String[]{"Pick Image from Gallery", "Clear Custom Wallpaper"},
                                new String[]{"Chọn ảnh JPG/PNG từ máy", "Khôi phục hình nền theo theme"},
                                new AgySheet.OnIndexClick() {
                                    public void onClick(int w) {
                                        if (w == 0) activity.launchWallpaperPicker();
                                        else activity.clearCustomWallpaper();
                                    }
                                });
                    }
                });

        addOptionCard(activity, list, dp, sheet, "📦", "#0EA5E9",
                "Import Theme Plugin (.zip)",
                "Cài nhanh file theme .zip vào ~/.gemini/config/plugins/",
                ".zip",
                new Runnable() {
                    public void run() {
                        activity.launchThemeZipPicker();
                    }
                });

        boolean eco = cfg.optBoolean("ecoMode", false);
        addOptionCard(activity, list, dp, sheet, "🍃", "#22C55E",
                "Eco / Low-Power Mode (Tiết kiệm pin)",
                "Tắt blur & hiệu ứng động SVG giúp máy mát và bền pin hơn",
                eco ? "ON" : "OFF",
                new Runnable() {
                    public void run() {
                        boolean next = !cfg.optBoolean("ecoMode", false);
                        saveField(activity, "ecoMode", next, false);
                        Toast.makeText(activity, "Eco Mode: " + (next ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
                        show(activity);
                    }
                });

        boolean immersive = DesktopModePrefs.isImmersiveMode(activity);
        addOptionCard(activity, list, dp, sheet, "⛶", "#6366F1",
                "Immersive Full-Screen Mode",
                "Ẩn thanh trạng thái Android để tăng không gian code & chat",
                immersive ? "ON" : "OFF",
                new Runnable() {
                    public void run() {
                        boolean next = !DesktopModePrefs.isImmersiveMode(activity);
                        activity.applyImmersiveMode(next);
                        Toast.makeText(activity, "Full-Screen Mode: " + (next ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
                        show(activity);
                    }
                });

        sheet.show();
    }

    private static void applyPreset(MainActivity activity, AgySheet sheet,
                                    int width, int sidebar, String density, int font,
                                    String glass, int radius, String accent, String mobHome, int dim,
                                    String presetName) {
        try {
            JSONObject o = new JSONObject();
            o.put("desktopWidth", width);
            o.put("sidebarWidth", sidebar);
            o.put("density", density);
            o.put("fontScale", font);
            o.put("glassBlur", glass);
            o.put("radius", radius);
            o.put("accent", accent);
            o.put("mobileHomeDefault", mobHome);
            o.put("wallpaperDim", dim);
            String json = o.toString();
            DesktopModePrefs.setUiCustomJson(activity, json);
            activity.applyUiCustomLive(json, true);
            sheet.dismiss();
            Toast.makeText(activity, "Đã áp dụng gói giao diện: " + presetName, Toast.LENGTH_SHORT).show();
        } catch (Exception ignored) {
        }
    }

    private static void saveField(MainActivity activity, String key, Object value, boolean needsReload) {
        try {
            JSONObject o = loadConfig(activity);
            o.put(key, value);
            String json = o.toString();
            DesktopModePrefs.setUiCustomJson(activity, json);
            activity.applyUiCustomLive(json, needsReload);
        } catch (Exception ignored) {
        }
    }

    private static JSONObject loadConfig(Context ctx) {
        try {
            return new JSONObject(DesktopModePrefs.getUiCustomJson(ctx));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    private static void addSection(Context ctx, LinearLayout parent, int dp, String label) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(AgySheet.COLOR_ACCENT);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(4 * dp, 8 * dp, 4 * dp, 5 * dp);
        parent.addView(tv);
    }

    private static void addPresetChip(Context ctx, LinearLayout row, int dp,
                                      String label, String colorHex, final Runnable onClick) {
        TextView chip = new TextView(ctx);
        chip.setText(label);
        chip.setTextColor(Color.WHITE);
        chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        chip.setTypeface(null, Typeface.BOLD);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(10 * dp, 10 * dp, 10 * dp, 10 * dp);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#1A2234"));
        bg.setCornerRadius(12 * dp);
        bg.setStroke(dp, Color.parseColor(colorHex));
        chip.setBackground(bg);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (row.getChildCount() > 0) lp.leftMargin = 8 * dp;
        chip.setLayoutParams(lp);
        chip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { onClick.run(); }
        });
        row.addView(chip);
    }

    private static void addOptionCard(
            Context ctx, LinearLayout parent, int dp, final AgySheet sheet,
            String glyph, String accentHex, String titleText, String subText,
            String valText, final Runnable action) {

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(11 * dp, 10 * dp, 11 * dp, 10 * dp);
        card.setBackground(AgySheet.cardBg(ctx, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = 7 * dp;
        card.setLayoutParams(clp);

        TextView icon = new TextView(ctx);
        icon.setText(glyph);
        icon.setTextColor(Color.WHITE);
        icon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        icon.setGravity(Gravity.CENTER);
        GradientDrawable ibg = new GradientDrawable();
        try { ibg.setColor(Color.parseColor(accentHex)); } catch (Exception e) { ibg.setColor(AgySheet.COLOR_PRIMARY_BTN); }
        ibg.setCornerRadius(10 * dp);
        icon.setBackground(ibg);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(32 * dp, 32 * dp);
        ilp.rightMargin = 10 * dp;
        icon.setLayoutParams(ilp);
        card.addView(icon);

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView t = new TextView(ctx);
        t.setText(titleText);
        t.setTextColor(AgySheet.COLOR_TEXT);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        t.setTypeface(null, Typeface.BOLD);
        col.addView(t);

        TextView s = new TextView(ctx);
        s.setText(subText);
        s.setTextColor(AgySheet.COLOR_MUTED);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        s.setPadding(0, 2 * dp, 0, 0);
        col.addView(s);
        card.addView(col);

        TextView pill = new TextView(ctx);
        pill.setText(valText);
        pill.setTextColor(Color.parseColor("#E2E8F0"));
        pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        pill.setTypeface(null, Typeface.BOLD);
        pill.setPadding(8 * dp, 4 * dp, 8 * dp, 4 * dp);
        pill.setBackground(AgySheet.cardBg(ctx, AgySheet.COLOR_SURFACE, AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        plp.leftMargin = 8 * dp;
        pill.setLayoutParams(plp);
        card.addView(pill);

        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                sheet.dismiss();
                action.run();
            }
        });
        parent.addView(card);
    }

    private static int indexOfInt(int[] arr, int val, int def) {
        for (int i = 0; i < arr.length; i++) if (arr[i] == val) return i;
        return def;
    }

    private static int indexOfStr(String[] arr, String val, int def) {
        for (int i = 0; i < arr.length; i++) if (arr[i].equals(val)) return i;
        return def;
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return "";
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
