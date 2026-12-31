package com.agy.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Environment;
import android.widget.Toast;

import com.agy.ui.webview.DesktopModePrefs;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

/**
 * v4.4 Quality-of-Life & Diagnostics Suite:
 * 10. Backup & Restore all Mod Settings (1-tap .json in Download/)
 * 11. Code Night Shield (Blue-light filter) & Screen Rotation Lock
 * 12. Network & LAN Diagnostics (Real latency tests + PC connect commands)
 */
public final class ModExtrasDialog {

    private static final String BACKUP_FILENAME = "agy_mod_config_backup.json";

    private ModExtrasDialog() {
    }

    // ==================== 10. BACKUP & RESTORE MOD CONFIG ====================

    public static void showConfigBackupRestore(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final File backupFile = new File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                BACKUP_FILENAME);
        String[] actions = new String[]{
                ModLang.t(activity, "💾 Xuất cấu hình Mod ra Download/" + BACKUP_FILENAME,
                        "💾 Export Mod Config to Download/" + BACKUP_FILENAME),
                ModLang.t(activity, "📥 Khôi phục cấu hình từ Download/" + BACKUP_FILENAME,
                        "📥 Restore Mod Config from Download/" + BACKUP_FILENAME)
        };
        AgySheet.showActionList(activity,
                ModLang.t(activity, "Sao lưu & Khôi phục Cấu hình Mod", "Backup & Restore Mod Config"),
                backupFile.exists()
                        ? ModLang.t(activity, "Đã tìm thấy file backup sẵn có", "Existing backup file found")
                        : ModLang.t(activity, "Chưa có file backup trong Download/", "No backup file in Download/ yet"),
                actions, null,
                new AgySheet.OnIndexClick() {
                    @Override
                    public void onClick(int which) {
                        if (which == 0) exportConfig(activity, backupFile);
                        else importConfig(activity, backupFile);
                    }
                });
    }

    private static void exportConfig(MainActivity activity, File dest) {
        try {
            SharedPreferences prefs = activity.getSharedPreferences("agy_prefs", Context.MODE_PRIVATE);
            JSONObject root = new JSONObject();
            for (Map.Entry<String, ?> entry : prefs.getAll().entrySet()) {
                Object v = entry.getValue();
                if (v instanceof Boolean || v instanceof Integer || v instanceof Float || v instanceof Long || v instanceof String) {
                    JSONObject item = new JSONObject();
                    item.put("type", v.getClass().getSimpleName());
                    item.put("val", v);
                    root.put(entry.getKey(), item);
                }
            }
            dest.getParentFile().mkdirs();
            try (FileOutputStream fos = new FileOutputStream(dest)) {
                fos.write(root.toString(2).getBytes("UTF-8"));
            }
            Toast.makeText(activity,
                    ModLang.t(activity, "Đã xuất cấu hình ra " + dest.getAbsolutePath(), "Exported to " + dest.getAbsolutePath()),
                    Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(activity, "Lỗi xuất: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private static void importConfig(MainActivity activity, File src) {
        if (!src.exists()) {
            Toast.makeText(activity, ModLang.t(activity, "Không tìm thấy file backup!", "Backup file not found!"), Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            byte[] data = new byte[(int) src.length()];
            try (FileInputStream fis = new FileInputStream(src)) { fis.read(data); }
            JSONObject root = new JSONObject(new String(data, "UTF-8"));
            SharedPreferences.Editor ed = activity.getSharedPreferences("agy_prefs", Context.MODE_PRIVATE).edit();
            Iterator<String> keys = root.keys();
            int restored = 0;
            while (keys.hasNext()) {
                String k = keys.next();
                JSONObject item = root.optJSONObject(k);
                if (item == null) continue;
                String t = item.optString("type", "");
                if ("Boolean".equals(t)) ed.putBoolean(k, item.optBoolean("val"));
                else if ("Integer".equals(t)) ed.putInt(k, item.optInt("val"));
                else if ("Float".equals(t)) ed.putFloat(k, (float) item.optDouble("val"));
                else if ("Long".equals(t)) ed.putLong(k, item.optLong("val"));
                else if ("String".equals(t)) ed.putString(k, item.optString("val"));
                restored++;
            }
            ed.apply();
            activity.applyNightShield();
            activity.applyScreenOrientation();
            activity.setQuickDotEnabled(DesktopModePrefs.isQuickDotEnabled(activity));
            activity.setDiffCounterEnabled(DesktopModePrefs.isDiffCounterEnabled(activity));
            Toast.makeText(activity,
                    ModLang.t(activity, "Đã khôi phục " + restored + " thiết lập!", "Restored " + restored + " settings!"),
                    Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(activity, "Lỗi khôi phục: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    // ==================== 11. NIGHT SHIELD & SCREEN CONTROLS ====================

    public static void showScreenTweaks(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        boolean night = DesktopModePrefs.isNightShieldEnabled(activity);
        int level = DesktopModePrefs.getNightShieldLevel(activity);
        int orient = DesktopModePrefs.getScreenOrientationMode(activity);
        String orientLabel = orient == 1 ? "Portrait (Dọc)" : (orient == 2 ? "Landscape (Ngang)" : "Auto (Tự xoay)");
        String levelLabel = level == 0 ? "Nhẹ" : (level == 1 ? "Vừa" : "Ấm sâu");

        String[] items = new String[]{
                ModLang.t(activity, "🌙 Lọc ánh sáng xanh (Night Shield): " + (night ? "BẬT" : "TẮT"),
                        "🌙 Blue-Light Night Shield: " + (night ? "ON" : "OFF")),
                ModLang.t(activity, "🔆 Mức độ ấm ánh sáng: " + levelLabel, "🔆 Warmth Intensity: " + levelLabel),
                ModLang.t(activity, "🔄 Khóa xoay màn hình: " + orientLabel, "🔄 Screen Orientation: " + orientLabel),
                ModLang.t(activity, "☀ Giữ sáng màn hình: " + (DesktopModePrefs.isKeepScreenOn(activity) ? "BẬT" : "TẮT"),
                        "☀ Keep Screen On: " + (DesktopModePrefs.isKeepScreenOn(activity) ? "ON" : "OFF"))
        };
        AgySheet.showActionList(activity,
                ModLang.t(activity, "Bảo vệ Mắt & Điều khiển Màn hình", "Night Shield & Screen Controls"),
                ModLang.t(activity, "Code ban đêm dịu mắt + khóa xoay nhanh", "Night eye-care filter & quick rotation lock"),
                items, null,
                new AgySheet.OnIndexClick() {
                    @Override
                    public void onClick(int which) {
                        if (which == 0) {
                            activity.setNightShieldEnabled(!DesktopModePrefs.isNightShieldEnabled(activity));
                        } else if (which == 1) {
                            int next = (DesktopModePrefs.getNightShieldLevel(activity) + 1) % 3;
                            DesktopModePrefs.setNightShieldLevel(activity, next);
                            DesktopModePrefs.setNightShieldEnabled(activity, true);
                            activity.applyNightShield();
                        } else if (which == 2) {
                            int next = (DesktopModePrefs.getScreenOrientationMode(activity) + 1) % 3;
                            DesktopModePrefs.setScreenOrientationMode(activity, next);
                            activity.applyScreenOrientation();
                        } else if (which == 3) {
                            boolean next = !DesktopModePrefs.isKeepScreenOn(activity);
                            DesktopModePrefs.setKeepScreenOn(activity, next);
                            activity.applyKeepScreenOn(next);
                        }
                        showScreenTweaks(activity);
                    }
                });
    }

    // ==================== 12. NETWORK & LAN DIAGNOSTICS ====================

    public static void showNetworkDiagnostics(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        Toast.makeText(activity, ModLang.t(activity, "Đang đo độ trễ mạng & LAN...", "Running network diagnostics..."), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String ip = LanAndToolchainDialog.getLocalWifiIp();
                long ghMs = pingUrl("https://api.github.com/zen");
                long gmMs = pingUrl("https://generativelanguage.googleapis.com/");
                long cfMs = pingUrl("https://1.1.1.1/");

                final StringBuilder sb = new StringBuilder();
                sb.append("Wi-Fi LAN IP:  ").append(ip).append("\n");
                sb.append("Core Port:     127.0.0.1:").append(com.agy.BuildConfig.PORT).append("\n\n");
                sb.append("--- LATENCY ---\n");
                sb.append(String.format(Locale.US, "GitHub API:    %s\n", ghMs >= 0 ? ghMs + " ms" : "Unreachable"));
                sb.append(String.format(Locale.US, "Google Gemini: %s\n", gmMs >= 0 ? gmMs + " ms" : "Unreachable"));
                sb.append(String.format(Locale.US, "Cloudflare:    %s\n\n", cfMs >= 0 ? cfMs + " ms" : "Unreachable"));
                sb.append("--- PC CONNECT COMMANDS ---\n");
                sb.append("ADB Wireless:  adb connect ").append(ip).append(":5555\n");
                sb.append("Dev Server:    http://").append(ip).append(":5173\n");
                sb.append("Wi-Fi Share:   http://").append(ip).append(":8765");

                final String report = sb.toString();
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        AgySheet.showMessage(activity,
                                ModLang.t(activity, "Chẩn đoán Mạng & LAN", "Network & LAN Diagnostics"),
                                "IP: " + ip,
                                report,
                                ModLang.t(activity, "Copy Thông tin", "Copy Info"),
                                new Runnable() {
                                    @Override
                                    public void run() {
                                        ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                                        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("net_diag", report));
                                        Toast.makeText(activity, "Copied!", Toast.LENGTH_SHORT).show();
                                    }
                                });
                    }
                });
            }
        }, "agy-net-diag").start();
    }

    private static long pingUrl(String urlStr) {
        HttpURLConnection conn = null;
        try {
            long t0 = System.currentTimeMillis();
            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setConnectTimeout(3500);
            conn.setReadTimeout(3500);
            conn.setRequestMethod("HEAD");
            conn.getResponseCode();
            return System.currentTimeMillis() - t0;
        } catch (Exception e) {
            return -1;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
