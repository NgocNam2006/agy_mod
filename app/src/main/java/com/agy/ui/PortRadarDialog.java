package com.agy.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import com.agy.BuildConfig;

import java.io.BufferedReader;
import java.io.FileReader;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * HyperOS Bottom Sheet Localhost Port Radar & LAN Previewer.
 * Scans active listening TCP ports on the device, resolves Wi-Fi LAN IP,
 * and lets users Preview, Copy LAN URL, or Kill stuck dev server ports.
 */
public final class PortRadarDialog {

    private PortRadarDialog() {
    }

    public static void show(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        Toast.makeText(activity, ModLang.t(activity, "Đang quét các cổng Localhost...", "Scanning local ports..."), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<Integer> ports = scanListeningPorts();
                final String lanIp = getLanIp();
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) return;
                        if (ports.isEmpty()) {
                            AgySheet.showMessage(activity,
                                    ModLang.t(activity, "Port Radar (Localhost)", "Localhost Port Radar"),
                                    "LAN IP: " + lanIp,
                                    ModLang.t(activity, "Chưa phát hiện cổng server nào đang lắng nghe.", "No listening TCP ports detected."),
                                    null, null);
                            return;
                        }
                        final String[] titles = new String[ports.size()];
                        final String[] subs = new String[ports.size()];
                        for (int i = 0; i < ports.size(); i++) {
                            int p = ports.get(i);
                            String tag = (p == BuildConfig.PORT || p == BuildConfig.GATEWAY_PORT)
                                    ? " (Antigravity Core)"
                                    : (p == 3000 || p == 5173 || p == 8000 || p == 8080 ? " (Dev Server)" : "");
                            titles[i] = "localhost:" + p + tag;
                            subs[i] = "LAN: http://" + lanIp + ":" + p;
                        }
                        AgySheet.showActionList(activity,
                                ModLang.t(activity, "Port Radar & Xem trước LAN", "Localhost Port Radar & LAN Preview"),
                                "Wi-Fi LAN IP: " + lanIp + " • " + ports.size() + " port(s)",
                                titles, subs, new AgySheet.OnIndexClick() {
                                    @Override
                                    public void onClick(int which) {
                                        showPortActions(activity, ports.get(which), lanIp);
                                    }
                                });
                    }
                });
            }
        }, "agy-port-radar").start();
    }

    private static void showPortActions(final MainActivity activity, final int port, final String lanIp) {
        final String localUrl = (port == BuildConfig.PORT ? "https://" : "http://") + "127.0.0.1:" + port;
        final String lanUrl = "http://" + lanIp + ":" + port;
        final boolean isCore = (port == BuildConfig.PORT || port == BuildConfig.GATEWAY_PORT);

        String[] titles = isCore
                ? new String[]{
                        ModLang.t(activity, "Copy Local URL", "Copy Local URL"),
                        ModLang.t(activity, "Copy LAN URL", "Copy LAN URL")
                }
                : new String[]{
                        ModLang.t(activity, "Mở xem trước (Trình duyệt)", "Open Preview in Browser"),
                        ModLang.t(activity, "Copy URL mạng LAN (xem trên PC)", "Copy LAN URL (View on PC)"),
                        ModLang.t(activity, "Đóng cổng (Kill Process)", "Kill Process on Port " + port)
                };

        AgySheet.showActionList(activity, "Port :" + port, lanUrl, titles, null, new AgySheet.OnIndexClick() {
            @Override
            public void onClick(int which) {
                if (isCore) {
                    copyText(activity, which == 0 ? localUrl : lanUrl);
                } else if (which == 0) {
                    try {
                        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(localUrl));
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        activity.startActivity(i);
                    } catch (Exception e) {
                        Toast.makeText(activity, e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                } else if (which == 1) {
                    copyText(activity, lanUrl);
                } else if (which == 2) {
                    killPort(activity, port);
                }
            }
        });
    }

    private static void killPort(final MainActivity activity, final int port) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String cmd = "fuser -k " + port + "/tcp 2>/dev/null || pkill -f ':" + port + "' 2>/dev/null || true";
                    new ProcessBuilder("/system/bin/sh", "-c", cmd).start().waitFor();
                } catch (Exception ignored) {
                }
                activity.runOnUiThread(new Runnable() {
                    public void run() {
                        Toast.makeText(activity,
                                ModLang.t(activity, "Đã gửi tín hiệu dừng cổng :" + port, "Sent kill signal to port :" + port),
                                Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }, "agy-kill-port").start();
    }

    private static void copyText(Context ctx, String text) {
        try {
            ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("URL", text));
                Toast.makeText(ctx, "Copied: " + text, Toast.LENGTH_SHORT).show();
            }
        } catch (Exception ignored) {}
    }

    private static List<Integer> scanListeningPorts() {
        Set<Integer> ports = new TreeSet<Integer>();
        parseProcNet("/proc/net/tcp", ports);
        parseProcNet("/proc/net/tcp6", ports);
        return new ArrayList<Integer>(ports);
    }

    private static void parseProcNet(String path, Set<Integer> out) {
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String line = br.readLine(); // header
            while ((line = br.readLine()) != null) {
                String[] parts = line.trim().split("\\s+");
                if (parts.length < 4) continue;
                // State 0A = TCP_LISTEN
                if (!"0A".equalsIgnoreCase(parts[3])) continue;
                String local = parts[1];
                int colon = local.indexOf(':');
                if (colon > 0) {
                    int port = Integer.parseInt(local.substring(colon + 1), 16);
                    if (port >= 1024 && port <= 65535) {
                        out.add(port);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static String getLanIp() {
        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            for (NetworkInterface nif : Collections.list(ifaces)) {
                if (!nif.isUp() || nif.isLoopback()) continue;
                for (InetAddress addr : Collections.list(nif.getInetAddresses())) {
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "127.0.0.1";
    }
}
