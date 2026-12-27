package com.agy.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;

/**
 * HyperOS Bottom Sheet Mini Terminal / Quick Shell.
 * Runs Bionic shell commands directly inside $HOME with $PREFIX/bin & profile.d loaded.
 */
public final class QuickShellDialog {

    private QuickShellDialog() {
    }

    public static void show(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        final AgySheet sheet = AgySheet.create(activity, "Quick Shell (Mini Terminal)", "$HOME • Bionic bash");
        int d = sheet.dp(1);

        final EditText cmdInput = new EditText(activity);
        cmdInput.setHint("Enter command (e.g. git status, pkg list, rish -c id)");
        cmdInput.setTextColor(AgySheet.COLOR_TEXT);
        cmdInput.setHintTextColor(AgySheet.COLOR_MUTED);
        cmdInput.setTypeface(Typeface.MONOSPACE);
        cmdInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        cmdInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        cmdInput.setPadding(12 * d, 10 * d, 12 * d, 10 * d);
        cmdInput.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ilp.bottomMargin = 8 * d;
        cmdInput.setLayoutParams(ilp);
        sheet.body().addView(cmdInput);

        // Quick command chips
        HorizontalScrollView chipScroll = new HorizontalScrollView(activity);
        chipScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chipRow = new LinearLayout(activity);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] quickCmds = new String[]{
                "pwd && ls -la",
                "df -h",
                "agy-daemon status",
                "pkg installed",
                "rish -c 'id'",
                "env | grep -E 'HOME|PREFIX|GITHUB'"
        };
        final TextView outputView = new TextView(activity);
        for (final String qc : quickCmds) {
            TextView chip = new TextView(activity);
            chip.setText(qc);
            chip.setTextColor(Color.parseColor("#7DD3FC"));
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            chip.setTypeface(Typeface.MONOSPACE);
            chip.setPadding(10 * d, 6 * d, 10 * d, 6 * d);
            chip.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.rightMargin = 6 * d;
            chip.setLayoutParams(clp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    cmdInput.setText(qc);
                    execCmd(activity, qc, outputView);
                }
            });
            chipRow.addView(chip);
        }
        chipScroll.addView(chipRow);
        LinearLayout.LayoutParams cslp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cslp.bottomMargin = 10 * d;
        chipScroll.setLayoutParams(cslp);
        sheet.body().addView(chipScroll);

        // Terminal Output Area
        outputView.setText("$ Ready. Tap a quick command or enter one above.");
        outputView.setTextColor(Color.parseColor("#A7F3D0"));
        outputView.setTypeface(Typeface.MONOSPACE);
        outputView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        outputView.setTextIsSelectable(true);
        outputView.setMinLines(8);
        outputView.setPadding(12 * d, 10 * d, 12 * d, 10 * d);
        outputView.setBackground(AgySheet.cardBg(activity, Color.parseColor("#090D16"), AgySheet.COLOR_BORDER));
        sheet.body().addView(outputView);

        sheet.addKeepOpenButton(activity, "Copy", false, new Runnable() {
            public void run() {
                try {
                    ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData.newPlainText("Shell Output", outputView.getText().toString()));
                        Toast.makeText(activity, "Copied output", Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception ignored) {}
            }
        });
        sheet.addKeepOpenButton(activity, "Run ▶", true, new Runnable() {
            public void run() {
                String c = cmdInput.getText().toString().trim();
                if (c.isEmpty()) return;
                execCmd(activity, c, outputView);
            }
        });
        sheet.show();
    }

    private static void execCmd(final MainActivity activity, final String command, final TextView outputView) {
        outputView.setText("$ " + command + "\nRunning...");
        new Thread(new Runnable() {
            @Override
            public void run() {
                String res;
                try {
                    File filesDir = activity.getFilesDir();
                    File prefix = new File(filesDir, "usr");
                    File bash = new File(prefix, "bin/bash");
                    String shell = bash.exists() ? bash.getAbsolutePath() : "/system/bin/sh";
                    String wrapped = "for f in \"$PREFIX\"/etc/profile.d/*.sh; do [ -r \"$f\" ] && . \"$f\"; done 2>/dev/null; " + command;
                    ProcessBuilder pb = new ProcessBuilder(shell, "-c", wrapped);
                    pb.directory(filesDir);
                    pb.environment().put("HOME", filesDir.getAbsolutePath());
                    pb.environment().put("PREFIX", prefix.getAbsolutePath());
                    pb.environment().put("PATH", new File(prefix, "bin").getAbsolutePath() + ":/system/bin");
                    pb.environment().put("LD_LIBRARY_PATH", new File(prefix, "lib").getAbsolutePath());
                    pb.redirectErrorStream(true);
                    Process p = pb.start();
                    StringBuilder sb = new StringBuilder();
                    BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                    String line;
                    int count = 0;
                    while ((line = br.readLine()) != null && count < 200) {
                        sb.append(line).append('\n');
                        count++;
                    }
                    br.close();
                    int code = p.waitFor();
                    res = "$ " + command + "\n" + (sb.length() == 0 ? "(no output)\n" : sb.toString()) + "[exit " + code + "]";
                } catch (Exception e) {
                    res = "$ " + command + "\nError: " + e.getMessage();
                }
                final String finalOut = res;
                activity.runOnUiThread(new Runnable() {
                    public void run() {
                        outputView.setText(finalOut);
                    }
                });
            }
        }, "agy-quick-shell").start();
    }
}
