package com.agy.ui;

import android.util.Log;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * HyperOS Bottom Sheet MCP Server Quick Manager (~/.gemini/config/mcp_config.json).
 */
public final class McpManagerDialog {

    private static final String TAG = "McpManager";

    private McpManagerDialog() {
    }

    public static void show(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        Toast.makeText(activity, "Loading MCP servers...", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String jsonOut = runCli(activity, "list");
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        try {
                            JSONArray arr = new JSONArray(jsonOut);
                            final int n = arr.length();
                            final String[] ids = new String[n];
                            final String[] labels = new String[n];
                            final boolean[] checked = new boolean[n];
                            for (int i = 0; i < n; i++) {
                                JSONObject o = arr.getJSONObject(i);
                                ids[i] = o.getString("id");
                                labels[i] = o.optString("title", ids[i]) + "\n" + o.optString("description", "");
                                checked[i] = o.optBoolean("enabled", false);
                            }
                            AgySheet.showMultiChoice(activity,
                                    "MCP Server Quick Manager",
                                    "~/.gemini/config/mcp_config.json",
                                    labels, checked,
                                    "Apply & Save", false,
                                    "Cancel", null,
                                    new AgySheet.OnMultiConfirm() {
                                        @Override
                                        public void onConfirm(boolean[] sel) {
                                            final List<String> cmd = new ArrayList<String>();
                                            cmd.add("apply");
                                            for (int i = 0; i < n; i++) if (sel[i]) cmd.add(ids[i]);
                                            new Thread(new Runnable() {
                                                public void run() {
                                                    final String res = runCli(activity, cmd.toArray(new String[0]));
                                                    activity.runOnUiThread(new Runnable() {
                                                        public void run() {
                                                            AgySheet.showMessage(activity, "MCP Servers Updated",
                                                                    "Restart Core to activate changes",
                                                                    res.isEmpty() ? "Saved mcp_config.json." : res,
                                                                    "Restart Core", new Runnable() {
                                                                        public void run() { ModToolsDialog.restartCore(activity); }
                                                                    });
                                                        }
                                                    });
                                                }
                                            }, "agy-mcp-apply").start();
                                        }
                                    });
                        } catch (Exception e) {
                            Log.w(TAG, "MCP parse failed: " + e.getMessage());
                            AgySheet.showMessage(activity, "MCP Manager", "Error",
                                    "Failed to read MCP config.\n" + jsonOut, null, null);
                        }
                    }
                });
            }
        }, "agy-mcp-list").start();
    }

    private static String runCli(MainActivity activity, String... args) {
        try {
            File filesDir = activity.getFilesDir();
            File prefix = new File(filesDir, "usr");
            File bash = new File(prefix, "bin/bash");
            File script = new File(prefix, "bin/agy-mcp");
            if (!script.exists()) return "[]";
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
