package com.agy.ui;

import android.app.ActivityManager;
import android.content.Context;
import android.content.DialogInterface;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.util.TypedValue;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.agy.core.CoreRuntimeState;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Antigravity Mod v4.2 Diagnostics & Data Tools:
 *   1. Mini SQLite Browser (scan .db/.sqlite files, browse tables, run SELECT, 1-tap Send Schema to AI)
 *   2. Live System & Core Resource Monitor (auto-refreshes RAM, Storage, Core PID/RSS + 1-tap Clean Junk)
 */
public final class SqliteAndMonitorDialog {

    private static final String DOCS_DIR = "/storage/emulated/0/Documents";

    private SqliteAndMonitorDialog() {
    }

    // =========================================================================
    // 1. MINI SQLITE VIEWER
    // =========================================================================

    public static void showSqliteViewer(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<File> dbs = new ArrayList<>();
                scanDbFiles(new File(DOCS_DIR), dbs, 0);
                scanDbFiles(new File(activity.getFilesDir(), ".gemini/antigravity-app/scratch"), dbs, 0);

                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        if (dbs.isEmpty()) {
                            AgySheet.showMessage(activity,
                                    ModLang.t(activity, "Trình xem SQLite (.db)", "Mini SQLite Viewer"),
                                    null,
                                    ModLang.t(activity, "Chưa tìm thấy file .db / .sqlite / .sqlite3 nào trong Documents/ hoặc scratch/.",
                                            "No .db / .sqlite / .sqlite3 files found in Documents/ or scratch/."),
                                    null, null);
                            return;
                        }
                        String[] titles = new String[dbs.size()];
                        String[] subs = new String[dbs.size()];
                        for (int i = 0; i < dbs.size(); i++) {
                            File f = dbs.get(i);
                            titles[i] = f.getName();
                            subs[i] = f.getAbsolutePath() + "  (" + (f.length() / 1024) + " KB)";
                        }
                        AgySheet.showActionList(activity,
                                ModLang.t(activity, "Chọn Database SQLite", "Select SQLite Database"),
                                dbs.size() + " database(s)",
                                titles, subs,
                                new AgySheet.OnIndexClick() {
                                    @Override
                                    public void onClick(int which) {
                                        openDatabaseSheet(activity, dbs.get(which));
                                    }
                                });
                    }
                });
            }
        }, "agy-db-scan").start();
    }

    private static void openDatabaseSheet(final MainActivity activity, final File dbFile) {
        SQLiteDatabase db = null;
        final List<String> tables = new ArrayList<>();
        final StringBuilder schemaSb = new StringBuilder();
        String err = null;
        try {
            db = SQLiteDatabase.openDatabase(dbFile.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY);
            try (Cursor c = db.rawQuery("SELECT name, sql FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' ORDER BY name", null)) {
                while (c.moveToNext()) {
                    String name = c.getString(0);
                    String sql = c.getString(1);
                    tables.add(name);
                    if (sql != null) schemaSb.append(sql).append(";\n\n");
                }
            }
        } catch (Exception e) {
            err = e.getMessage();
        } finally {
            if (db != null) try { db.close(); } catch (Exception ignored) {}
        }

        if (err != null) {
            Toast.makeText(activity, "SQLite error: " + err, Toast.LENGTH_LONG).show();
            return;
        }

        final String fullSchema = schemaSb.toString().trim();
        final AgySheet sheet = AgySheet.create(
                activity,
                "🗄 " + dbFile.getName(),
                tables.size() + " table(s)  •  Read-Only");
        int d = sheet.dp(1);
        LinearLayout body = sheet.body();

        final EditText queryInput = new EditText(activity);
        String defaultSql = tables.isEmpty()
                ? "SELECT name FROM sqlite_master WHERE type='table';"
                : "SELECT * FROM \"" + tables.get(0) + "\" LIMIT 25;";
        queryInput.setText(defaultSql);
        queryInput.setTextColor(AgySheet.COLOR_TEXT);
        queryInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        queryInput.setTypeface(Typeface.MONOSPACE);
        queryInput.setMinLines(2);
        queryInput.setMaxLines(4);
        queryInput.setPadding(10 * d, 8 * d, 10 * d, 8 * d);
        queryInput.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        qlp.bottomMargin = 8 * d;
        queryInput.setLayoutParams(qlp);
        body.addView(queryInput);

        final TextView resultTv = new TextView(activity);
        resultTv.setTextColor(Color.parseColor("#E2E8F0"));
        resultTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        resultTv.setTypeface(Typeface.MONOSPACE);
        resultTv.setTextIsSelectable(true);
        resultTv.setPadding(10 * d, 10 * d, 10 * d, 10 * d);
        resultTv.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        body.addView(resultTv);

        final Runnable runQuery = new Runnable() {
            @Override
            public void run() {
                String sql = queryInput.getText().toString().trim();
                if (sql.isEmpty()) return;
                SQLiteDatabase rdb = null;
                try {
                    rdb = SQLiteDatabase.openDatabase(dbFile.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY);
                    StringBuilder out = new StringBuilder();
                    try (Cursor c = rdb.rawQuery(sql, null)) {
                        String[] cols = c.getColumnNames();
                        for (int i = 0; i < cols.length; i++) {
                            if (i > 0) out.append(" | ");
                            out.append(cols[i]);
                        }
                        out.append("\n----------------------------------------\n");
                        int rows = 0;
                        while (c.moveToNext() && rows < 40) {
                            for (int i = 0; i < cols.length; i++) {
                                if (i > 0) out.append(" | ");
                                String v = c.isNull(i) ? "NULL" : c.getString(i);
                                if (v != null && v.length() > 36) v = v.substring(0, 36) + "…";
                                out.append(v);
                            }
                            out.append("\n");
                            rows++;
                        }
                        out.append("\n(").append(rows).append(" row(s) shown)");
                    }
                    resultTv.setText(out.toString());
                } catch (Exception e) {
                    resultTv.setText("SQL Error: " + e.getMessage());
                } finally {
                    if (rdb != null) try { rdb.close(); } catch (Exception ignored) {}
                }
            }
        };

        sheet.addKeepOpenButton(activity, ModLang.t(activity, "Chạy SQL", "Run Query"), false, runQuery);
        sheet.addPrimaryButton(activity, ModLang.t(activity, "Gửi Schema cho AI", "Send Schema to AI"), new Runnable() {
            @Override
            public void run() {
                activity.insertChatPrompt("Here is the SQLite schema for `" + dbFile.getAbsolutePath() + "`:\n```sql\n" + fullSchema + "\n```\nHelp me write queries or inspect this database.");
                Toast.makeText(activity, ModLang.t(activity, "Đã chèn Schema SQLite vào chat!", "Inserted SQLite schema into chat!"), Toast.LENGTH_SHORT).show();
            }
        });
        sheet.show();
        runQuery.run();
    }

    private static void scanDbFiles(File dir, List<File> out, int depth) {
        if (dir == null || !dir.isDirectory() || depth > 3 || out.size() >= 30) return;
        File[] list = dir.listFiles();
        if (list == null) return;
        for (File f : list) {
            String n = f.getName();
            if (f.isDirectory()) {
                if (n.equals(".git") || n.equals("node_modules") || n.equals("__pycache__")) continue;
                scanDbFiles(f, out, depth + 1);
            } else {
                String low = n.toLowerCase();
                if (low.endsWith(".db") || low.endsWith(".sqlite") || low.endsWith(".sqlite3")) {
                    out.add(f);
                }
            }
        }
    }

    // =========================================================================
    // 2. LIVE SYSTEM & CORE MONITOR + 1-TAP JUNK CLEANER
    // =========================================================================

    public static void showLiveMonitor(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;

        final AgySheet sheet = AgySheet.create(
                activity,
                ModLang.t(activity, "Giám sát Tài nguyên (Live Monitor)", "Live System & Core Monitor"),
                ModLang.t(activity, "Tự làm mới mỗi 2 giây • RAM, Storage & language_server", "Auto-refreshes every 2s • RAM, Storage & Core"));
        int d = sheet.dp(1);
        final TextView statsTv = new TextView(activity);
        statsTv.setTextColor(AgySheet.COLOR_TEXT);
        statsTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        statsTv.setTypeface(Typeface.MONOSPACE);
        statsTv.setLineSpacing(3 * d, 1.15f);
        statsTv.setPadding(12 * d, 12 * d, 12 * d, 12 * d);
        statsTv.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        sheet.body().addView(statsTv);

        final Handler handler = new Handler(Looper.getMainLooper());
        final boolean[] alive = new boolean[]{true};

        final Runnable tick = new Runnable() {
            @Override
            public void run() {
                if (!alive[0] || activity.isFinishing()) return;
                statsTv.setText(collectLiveStats(activity));
                handler.postDelayed(this, 2000);
            }
        };

        sheet.addSecondaryButton(activity, ModLang.t(activity, "Dọn rác & Cache", "Clean Cache"), new Runnable() {
            @Override
            public void run() {
                long freed = cleanTempAndCache(activity);
                Toast.makeText(activity,
                        ModLang.t(activity,
                                String.format(Locale.US, "Đã dọn %.1f MB cache & file tạm!", freed / (1024.0 * 1024.0)),
                                String.format(Locale.US, "Freed %.1f MB of cache & temp files!", freed / (1024.0 * 1024.0))),
                        Toast.LENGTH_LONG).show();
            }
        });
        sheet.addPrimaryButton(activity, ModLang.t(activity, "Đóng", "Close"), null);

        sheet.dialog().setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface dialog) {
                alive[0] = false;
                handler.removeCallbacks(tick);
            }
        });

        sheet.show();
        handler.post(tick);
    }

    private static String collectLiveStats(MainActivity activity) {
        StringBuilder sb = new StringBuilder();
        try {
            ActivityManager am = (ActivityManager) activity.getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            if (am != null) {
                am.getMemoryInfo(mi);
                long usedMb = (mi.totalMem - mi.availMem) / (1024 * 1024);
                long totalMb = mi.totalMem / (1024 * 1024);
                int pct = totalMb > 0 ? (int) (usedMb * 100 / totalMb) : 0;
                sb.append("RAM:      ").append(usedMb).append(" / ").append(totalMb)
                        .append(" MB (").append(pct).append("%)\n");
            }
        } catch (Exception ignored) {}

        try {
            StatFs sf = new StatFs(Environment.getDataDirectory().getPath());
            long availGb = sf.getAvailableBytes() / (1024 * 1024 * 1024);
            long totalGb = sf.getTotalBytes() / (1024 * 1024 * 1024);
            sb.append("Storage:  ").append(availGb).append(" GB free / ").append(totalGb).append(" GB\n");
        } catch (Exception ignored) {}

        String coreStatus = CoreRuntimeState.serverUrl != null ? "ONLINE" : "STARTING/OFF";
        sb.append("Core:     ").append(coreStatus).append(" (gen ").append(CoreRuntimeState.readyGeneration).append(")\n");

        long appRssMb = getSelfRssKb() / 1024;
        sb.append("App RSS:  ").append(appRssMb).append(" MB\n");

        long cacheBytes = dirSize(activity.getCacheDir()) + dirSize(new File(activity.getFilesDir(), ".gemini/tmp"));
        sb.append(String.format(Locale.US, "Cache:    %.1f MB\n", cacheBytes / (1024.0 * 1024.0)));

        long logsBytes = dirSize(new File(activity.getFilesDir(), "logs"));
        sb.append(String.format(Locale.US, "Logs:     %.1f KB", logsBytes / 1024.0));
        return sb.toString();
    }

    private static long getSelfRssKb() {
        try (BufferedReader br = new BufferedReader(new FileReader("/proc/self/status"))) {
            String l;
            while ((l = br.readLine()) != null) {
                if (l.startsWith("VmRSS:")) {
                    String num = l.replaceAll("[^0-9]", "");
                    if (!num.isEmpty()) return Long.parseLong(num);
                }
            }
        } catch (Exception ignored) {}
        return 0;
    }

    private static long dirSize(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long sum = 0;
        File[] list = f.listFiles();
        if (list != null) {
            for (File c : list) sum += dirSize(c);
        }
        return sum;
    }

    private static long cleanTempAndCache(MainActivity activity) {
        long freed = 0;
        freed += deleteChildren(activity.getCacheDir());
        freed += deleteChildren(new File(activity.getFilesDir(), ".gemini/tmp"));
        return freed;
    }

    private static long deleteChildren(File dir) {
        if (dir == null || !dir.isDirectory()) return 0;
        long sum = 0;
        File[] list = dir.listFiles();
        if (list == null) return 0;
        for (File f : list) {
            if (f.isDirectory()) {
                sum += deleteChildren(f);
                f.delete();
            } else {
                long len = f.length();
                if (f.delete()) sum += len;
            }
        }
        return sum;
    }
}
