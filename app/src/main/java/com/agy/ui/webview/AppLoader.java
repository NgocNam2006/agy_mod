package com.agy.ui.webview;

import android.content.Context;
import android.util.Log;
import android.webkit.WebView;

import com.agy.bridge.AndroidBridge;
import com.agy.theme.ThemeManager;
import com.agy.util.AssetReader;

/**
 * Loads our asset UI (assets/web/index.html) based at the core's https origin
 * so all ConnectRPC streams multiplex over HTTP/2 (ALPN h2). Performs a 1-shot
 * loopback TLS warmup navigation first so WebView caches the ephemeral cert
 * exception for 127.0.0.1:<port> via AgyWebViewClient.onReceivedSslError.
 */
public final class AppLoader {

    private static final String TAG = "WebViewHost";
    private static final String APP_ASSET = "web/index.html";
    public static final String TLS_WARMUP_PATH = "/__agy_tls_handshake__";

    private static volatile Runnable pendingAfterWarmup;

    private AppLoader() {
    }

    public static void load(final Context context, final WebView webView,
                            final ThemeManager theme, final AndroidBridge bridge) {
        final int port = bridge.getEnginePort();
        if (theme != null) {
            theme.applyToWebView(webView);
        }
        pendingAfterWarmup = new Runnable() {
            @Override
            public void run() {
                loadInjected(context, webView, theme, bridge);
            }
        };
        // Trigger a real top-level HTTPS request to 127.0.0.1:<port> so
        // onReceivedSslError() fires and caches the ephemeral cert decision
        // for subsequent HTTP/2 fetch()/ConnectRPC subresources.
        webView.loadUrl("https://127.0.0.1:" + port + TLS_WARMUP_PATH);
    }

    public static boolean completeTlsWarmup(WebView webView) {
        Runnable r = pendingAfterWarmup;
        if (r == null) {
            return false;
        }
        pendingAfterWarmup = null;
        if (webView != null) {
            webView.post(r);
        } else {
            r.run();
        }
        return true;
    }

    private static void loadInjected(Context context, WebView webView,
                                     ThemeManager theme, AndroidBridge bridge) {
        String html = AssetReader.readString(context, APP_ASSET);
        if (html == null) {
            Log.e(TAG, "cannot read " + APP_ASSET + "; UI not loaded");
            return;
        }
        int port = bridge.getEnginePort();
        if (theme != null) {
            theme.applyToWebView(webView);
        }
        String hostTheme;
        if (theme != null && theme.mode() == com.agy.theme.ThemeColors.MODE_DARK) {
            hostTheme = "dark";
        } else if (theme != null && theme.mode() == com.agy.theme.ThemeColors.MODE_LIGHT) {
            hostTheme = "light";
        } else {
            hostTheme = "system";
        }
        String origin = "https://127.0.0.1:" + port + "/";
        String historyUrl = origin + "?hostTheme=" + hostTheme;
        webView.loadDataWithBaseURL(origin, AppHtmlInjector.inject(html, bridge, theme),
                "text/html", "UTF-8", historyUrl);
    }
}
