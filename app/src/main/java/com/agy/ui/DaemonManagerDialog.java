package com.agy.ui;

import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * HyperOS Bottom Sheet manager for agy-daemon background tasks.
 */
public final class DaemonManagerDialog {

    private DaemonManagerDialog() {
    }

    public static void show(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        Toast.makeText(activity, "Loading agy-daemon tasks...", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String statusOut = runDaemon(activity, "status");
                final String tasksJson = runDaemon(activity, "task", "list", "--json");
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!activity.isFinishing()) {
                            renderSheet(activity, statusOut, tasksJson);
                        }
                    }
                });
            }
        }, "agy-daemon-ui").start();
    }

    private static void renderSheet(final MainActivity activity, String statusOut, String tasksJson) {
        boolean running = statusOut.toLowerCase().contains("running") || statusOut.toLowerCase().contains("pid");
        final AgySheet sheet = AgySheet.create(activity, "Background Daemon (agy-daemon)",
                running ? "Status: Running" : "Status: Stopped");
        int d = sheet.dp(1);

        TextView stCard = new TextView(activity);
        stCard.setText(statusOut.isEmpty() ? "(agy-daemon not initialized yet)" : statusOut);
        stCard.setTextColor(AgySheet.COLOR_TEXT);
        stCard.setTypeface(Typeface.MONOSPACE);
        stCard.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        stCard.setPadding(12 * d, 10 * d, 12 * d, 10 * d);
        stCard.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD,
                running ? Color.parseColor("#22C55E") : AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.bottomMargin = 10 * d;
        stCard.setLayoutParams(slp);
        sheet.body().addView(stCard);

        try {
            int start = tasksJson.indexOf('[');
            if (start >= 0) {
                JSONArray arr = new JSONArray(tasksJson.substring(start));
                if (arr.length() == 0) {
                    TextView empty = new TextView(activity);
                    empty.setText("No scheduled background tasks yet. Add tasks via `agy-daemon task add ...`.");
                    empty.setTextColor(AgySheet.COLOR_MUTED);
                    empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                    empty.setPadding(4 * d, 4 * d, 4 * d, 4 * d);
                    sheet.body().addView(empty);
                } else {
                    for (int i = 0; i < arr.length(); i++) {
                        final JSONObject t = arr.getJSONObject(i);
                        final String id = t.optString("id", t.optString("name", "task"));
                        final String name = t.optString("name", id);
                        final boolean paused = "paused".equalsIgnoreCase(t.optString("status", ""));

                        LinearLayout card = new LinearLayout(activity);
                        card.setOrientation(LinearLayout.HORIZONTAL);
                        card.setGravity(Gravity.CENTER_VERTICAL);
                        card.setPadding(12 * d, 10 * d, 12 * d, 10 * d);
                        card.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
                        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        clp.bottomMargin = 7 * d;
                        card.setLayoutParams(clp);

                        LinearLayout col = new LinearLayout(activity);
                        col.setOrientation(LinearLayout.VERTICAL);
                        col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                        TextView tv = new TextView(activity);
                        tv.setText(name);
                        tv.setTextColor(AgySheet.COLOR_TEXT);
                        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
                        tv.setTypeface(null, Typeface.BOLD);
                        col.addView(tv);

                        TextView sub = new TextView(activity);
                        sub.setText("Status: " + t.optString("status", "active"));
                        sub.setTextColor(paused ? Color.parseColor("#F59E0B") : Color.parseColor("#4ADE80"));
                        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                        col.addView(sub);
                        card.addView(col);

                        card.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {
                                sheet.dismiss();
                                showTaskActions(activity, id, name, paused);
                            }
                        });
                        sheet.body().addView(card);
                    }
                }
            }
        } catch (Exception ignored) {
        }

        sheet.addSecondaryButton(activity, running ? "Stop" : "Start", new Runnable() {
            public void run() {
                runDaemonAsync(activity, running ? "stop" : "start");
            }
        });
        sheet.addPrimaryButton(activity, "Restart Daemon", new Runnable() {
            public void run() {
                runDaemonAsync(activity, "restart");
            }
        });
        sheet.show();
    }

    private static void showTaskActions(final MainActivity activity, final String id, String name, final boolean paused) {
        AgySheet.showActionList(activity, name, "Task ID: " + id,
                new String[]{
                        "Run Now",
                        paused ? "Resume Task" : "Pause Task",
                        "View Task Logs",
                        "Remove Task"
                },
                null,
                new AgySheet.OnIndexClick() {
                    @Override
                    public void onClick(int which) {
                        if (which == 0) runDaemonAsync(activity, "task", "run-now", id);
                        else if (which == 1) runDaemonAsync(activity, "task", paused ? "resume" : "pause", id);
                        else if (which == 2) {
                            new Thread(new Runnable() {
                                public void run() {
                                    final String logs = runDaemon(activity, "task", "logs", id);
                                    activity.runOnUiThread(new Runnable() {
                                        public void run() {
                                            AgySheet.showMessage(activity, "Task Logs", id,
                                                    logs.isEmpty() ? "(no logs)" : logs, null, null);
                                        }
                                    });
                                }
                            }, "agy-daemon-logs").start();
                        } else if (which == 3) {
                            runDaemonAsync(activity, "task", "remove", id);
                        }
                    }
                });
    }

    private static void runDaemonAsync(final MainActivity activity, final String... args) {
        new Thread(new Runnable() {
            public void run() {
                final String out = runDaemon(activity, args);
                activity.runOnUiThread(new Runnable() {
                    public void run() {
                        Toast.makeText(activity, out.isEmpty() ? "Done" : out, Toast.LENGTH_LONG).show();
                    }
                });
            }
        }, "agy-daemon-cmd").start();
    }

    private static String runDaemon(MainActivity activity, String... args) {
        try {
            File filesDir = activity.getFilesDir();
            File prefix = new File(filesDir, "usr");
            File bash = new File(prefix, "bin/bash");
            File script = new File(prefix, "bin/agy-daemon");
            if (!script.exists()) return "";
            List<String> cmd = new ArrayList<String>();
            cmd.add(bash.exists() ? bash.getAbsolutePath() : "/system/bin/sh");
            cmd.add(script.getAbsolutePath());
            for (String a : args) cmd.add(a);
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.environment().put("HOME", filesDir.getAbsolutePath());
            pb.environment().put("PREFIX", prefix.getAbsolutePath());
            pb.environment().put("PATH", new File(prefix, "bin").getAbsolutePath() + ":/system/bin");
            pb.environment().put("LD_LIBRARY_PATH", new File(prefix, "lib").getAbsolutePath());
            pb.redirectErrorStream(true);
            Process p = pb.start();
            StringBuilder out = new StringBuilder();
            BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line;
            while ((line = br.readLine()) != null) {
                if (out.length() > 0) out.append('\n');
                out.append(line);
            }
            br.close();
            p.waitFor();
            return out.toString().trim();
        } catch (Exception e) {
            return "";
        }
    }
}
