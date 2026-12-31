package com.agy.ui;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.widget.FrameLayout;

import java.util.ArrayList;
import java.util.List;

import com.agy.bridge.AndroidBridge;
import com.agy.core.CoreRuntimeState;
import com.agy.core.CoreServiceLauncher;
import com.agy.oauth.OAuthManager;
import com.agy.oauth.OAuthTokenStore;
import com.agy.runtime.RuntimeManager;
import com.agy.shell.ShizukuBridge;
import com.agy.theme.ThemeManager;
import com.agy.ui.lifecycle.AppLifecycle;
import com.agy.ui.lifecycle.BackNavigator;
import com.agy.ui.lifecycle.ThemeRefresher;
import com.agy.ui.splash.SplashController;
import com.agy.ui.webview.AgyWebChromeClient;
import com.agy.ui.webview.DesktopModePrefs;
import com.agy.ui.webview.WebViewHost;
import com.agy.util.SensitiveDataRedactor;
import com.agy.util.ViewParams;

/**
 * Activity host: builds the WebView, starts CoreServerService, shows the
 * three-dot splash until the core UI has rendered, and wires theming/OAuth.
 * All logic lives in the helper classes; this only wires them and polls.
 */
public class MainActivity extends Activity
        implements WebViewHost.Listener, AgyWebChromeClient.FileChooserCallback {

    private static final String TAG = "MainActivity";
    public static final String EXTRA_SHOW_LOGS = "com.agy.EXTRA_SHOW_LOGS";
    public static final String EXTRA_CLEAR_CACHE = "com.agy.EXTRA_CLEAR_CACHE";
    public static final String EXTRA_OPEN_MOD_TOOLS = "com.agy.EXTRA_OPEN_MOD_TOOLS";
    public static final String EXTRA_RESTART_CORE = "com.agy.EXTRA_RESTART_CORE";
    private static final int REQUEST_STORAGE = 100;
    private static final int REQUEST_FILE_CHOOSER = 1002;
    private static final long SPLASH_TIMEOUT_MS = 60000;
    private static final long POLL_STARTUP_INTERVAL_MS = 50;
    private static final long POLL_READY_INTERVAL_MS = 1000;

    public static volatile MainActivity activeActivity;

    private ValueCallback<Uri[]> filePathCallback;

    private ThemeManager themeManager;
    private OAuthManager oauthManager;
    private RuntimeManager runtimeManager;
    private ShizukuBridge shizukuBridge;
    private AndroidBridge androidBridge;
    private WebViewHost webViewHost;
    private SplashController splash;
    private FrameLayout rootLayout;

    private boolean appLoaded = false;
    private boolean activityResumed = false;
    private int loadedGeneration = -1;
    private long splashDeadline;
    private long lastPausedAtMs = 0L;
    private boolean appUnlockedThisSession = false;
    private boolean awaitingAppLock = false;
    private final List<String> clipboardHistory = new ArrayList<>();
    private android.content.ClipboardManager.OnPrimaryClipChangedListener clipboardListener;
    private android.widget.TextView quickDotView;
    private android.widget.TextView diffCounterView;
    private View nightShieldOverlay;
    private final Runnable pollDiffCounter = new Runnable() {
        @Override
        public void run() {
            if (activityResumed && DesktopModePrefs.isDiffCounterEnabled(MainActivity.this)) {
                refreshDiffCounterAsync();
                handler.postDelayed(this, 4000);
            }
        }
    };

    private final Handler handler = new Handler(Looper.getMainLooper());

    /**
     * Runs for the whole activity life: it drives the splash, loads the app on
     * ready, and keeps watching for a post-ready core death.
     */
    private final Runnable pollServer = new Runnable() {
        @Override
        public void run() {
            watchCore();
            if (activityResumed) {
                handler.postDelayed(this, appLoaded
                        ? POLL_READY_INTERVAL_MS : POLL_STARTUP_INTERVAL_MS);
            }
        }
    };

    private void watchCore() {
        String error = CoreRuntimeState.lastError;
        if (error != null) {
            if (CoreRuntimeState.restarting) {
                splash.showTransient(error);
            } else {
                splash.showFatalError(error);
            }
            return;
        }
        if (CoreRuntimeState.serverUrl != null && webViewHost != null) {
            int generation = CoreRuntimeState.readyGeneration;
            if (!appLoaded || (loadedGeneration > 0 && generation != loadedGeneration)) {
                appLoaded = true;
                loadedGeneration = generation;
                splash.clearFatal();
                if (generation > 1) {
                    splash.showLoading();
                }
                webViewHost.loadApp();
                handler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        if (appLoaded && !splash.isFatalShown()) {
                            Log.w(TAG, "watchdog: auto-dismissing splash after timeout");
                            dismissSplash();
                        }
                    }
                }, 10000);
            }
            if (appLoaded && !DesktopModePrefs.isLegalConsentAccepted(this) && OAuthTokenStore.hasToken(this)) {
                LegalConsentDialog.showIfNeeded(this);
            }
            return;
        }
        if (!appLoaded && CoreRuntimeState.serverUrl == null && !splash.isFatalShown()
                && System.currentTimeMillis() > splashDeadline) {
            splash.showFatalError("core did not start within " + (SPLASH_TIMEOUT_MS / 1000) + "s");
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        activeActivity = this;
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);

        themeManager = new ThemeManager(this);
        themeManager.applyToActivity(this);


        oauthManager = new OAuthManager();
        runtimeManager = new RuntimeManager(this);
        shizukuBridge = new ShizukuBridge(this);
        androidBridge = new AndroidBridge(this, runtimeManager, shizukuBridge, themeManager);
        androidBridge.setActivity(this);
        webViewHost = new WebViewHost(this, themeManager, oauthManager, androidBridge, this);
        webViewHost.setListener(this);

        rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(themeManager.getBackgroundColor());
        setContentView(rootLayout);

        rootLayout.addView(webViewHost.getWebView(), ViewParams.full());
        setupNativeQuickDot();
        setupNativeDiffCounter();
        setupNightShieldOverlay();

        splash = new SplashController(this, themeManager, rootLayout);
        splash.setRetryListener(this::retryCore);
        rootLayout.addView(splash.view(), ViewParams.full());
        splash.loadInitial();

        splash.installExitAnimation(this);

        splashDeadline = System.currentTimeMillis() + SPLASH_TIMEOUT_MS;
        requestStoragePermissions();

        startCoreService();
        applyKeepScreenOn(DesktopModePrefs.isKeepScreenOn(this));
        applyImmersiveMode(DesktopModePrefs.isImmersiveMode(this));
        applyNightShield();
        applyScreenOrientation();
        UpdateChecker.checkOnce(this);
        handleQuickActionIntent(getIntent());
        maybePromptAppLock(true);
        registerClipboardHistoryListener();
    }

    private void registerClipboardHistoryListener() {
        try {
            final android.content.ClipboardManager cm =
                    (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm == null) return;
            clipboardListener = new android.content.ClipboardManager.OnPrimaryClipChangedListener() {
                @Override
                public void onPrimaryClipChanged() {
                    try {
                        ClipData clip = cm.getPrimaryClip();
                        if (clip == null || clip.getItemCount() == 0) return;
                        CharSequence cs = clip.getItemAt(0).coerceToText(MainActivity.this);
                        if (cs == null) return;
                        String text = cs.toString().trim();
                        if (text.isEmpty() || text.length() > 4000) return;
                        synchronized (clipboardHistory) {
                            clipboardHistory.remove(text);
                            clipboardHistory.add(0, text);
                            while (clipboardHistory.size() > 12) {
                                clipboardHistory.remove(clipboardHistory.size() - 1);
                            }
                        }
                    } catch (Exception ignored) {
                    }
                }
            };
            cm.addPrimaryClipChangedListener(clipboardListener);
        } catch (Exception ignored) {
        }
    }

    private void startCoreService() {
        try {
            CoreServiceLauncher.start(this);
        } catch (Exception e) {
            showFatalError("cannot start core service: "
                    + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
        }
    }

    /** Keep the splash visible and replace it with a readable failure message. */
    public void showFatalError(String message) {
        splash.showFatalError(message);
    }

    /** Retry re-runs install + start: stop the service, then start it again. */
    private void retryCore() {
        splash.clearFatal();
        appLoaded = false;
        loadedGeneration = -1;
        splashDeadline = System.currentTimeMillis() + SPLASH_TIMEOUT_MS;
        splash.showLoading();
        CoreServiceLauncher.stop(this);
        try {
            java.io.File marker = new java.io.File(runtimeManager.getRuntimeDir(), com.agy.runtime.RuntimePaths.RUNTIME_MARKER);
            if (marker.exists()) {
                marker.delete();
            }
        } catch (Exception ignored) {
        }
        handler.postDelayed(this::startCoreService, 400);
    }

    /**
     * Page load finished, but the Web UI has NOT necessarily painted yet (the
     * app bundle is large), so the splash is NOT dismissed here. Dismissal is
     * driven by web/patches/startup_ready.js -> AndroidBridge.onUiReady().
     */
    @Override
    public void onPageFinished(String url) {
        Log.i(TAG, "onPageFinished " + SensitiveDataRedactor.safeUrl(url));
    }

    /** Idempotent; called by AndroidBridge.onUiReady() on the main thread. */
    public void dismissSplash() {
        Log.i(TAG, "dismissSplash: fading out splashView (280ms)");
        splash.dismiss();
        if (!DesktopModePrefs.isLegalConsentAccepted(this) && OAuthTokenStore.hasToken(this)) {
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (!isFinishing() && !DesktopModePrefs.isLegalConsentAccepted(MainActivity.this)
                            && OAuthTokenStore.hasToken(MainActivity.this)) {
                        LegalConsentDialog.showIfNeeded(MainActivity.this);
                    }
                }
            }, 400);
        }
    }

    public boolean isDesktopMode() {
        return webViewHost != null ? webViewHost.isDesktopMode() : DesktopModePrefs.isDesktopMode(this);
    }

    public void setDesktopMode(boolean enabled) {
        if (webViewHost != null) {
            webViewHost.setDesktopMode(enabled);
        } else {
            DesktopModePrefs.setDesktopMode(this, enabled);
        }
    }

    @Override
    protected void onDestroy() {
        activityResumed = false;
        if (clipboardListener != null) {
            try {
                android.content.ClipboardManager cm =
                        (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) cm.removePrimaryClipChangedListener(clipboardListener);
            } catch (Exception ignored) {
            }
            clipboardListener = null;
        }
        if (activeActivity == this) {
            activeActivity = null;
        }
        DevServerHubDialog.stopActiveServer();
        LanAndToolchainDialog.stopShareServer();
        AppLifecycle.destroy(handler);
        if (androidBridge != null) {
            androidBridge.setActivity(null);
        }
        if (rootLayout != null) {
            rootLayout.removeAllViews();
        }
        if (webViewHost != null) {
            WebView wv = webViewHost.getWebView();
            if (wv != null) {
                try {
                    wv.stopLoading();
                    wv.setWebChromeClient(null);
                    wv.setWebViewClient(null);
                    wv.setDownloadListener(null);
                    wv.destroy();
                } catch (Exception e) {
                    Log.w(TAG, "error destroying webView", e);
                }
            }
        }
        super.onDestroy();
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        AppLifecycle.trimMemory(level, handler, webViewHost);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleQuickActionIntent(intent);
    }

    private void handleQuickActionIntent(Intent intent) {
        if (intent == null) {
            return;
        }
        String action = intent.getAction();
        if (Intent.ACTION_SEND.equals(action)) {
            handleShareIntent(intent);
            return;
        }
        if (intent.getBooleanExtra(EXTRA_OPEN_MOD_TOOLS, false)
                || "com.agy.SHORTCUT_MOD_TOOLS".equals(action)) {
            intent.removeExtra(EXTRA_OPEN_MOD_TOOLS);
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    ModToolsDialog.show(MainActivity.this);
                }
            }, 350);
        } else if (intent.getBooleanExtra(EXTRA_RESTART_CORE, false)
                || "com.agy.SHORTCUT_RESTART_CORE".equals(action)) {
            intent.removeExtra(EXTRA_RESTART_CORE);
            handler.post(new Runnable() {
                @Override
                public void run() {
                    ModToolsDialog.restartCore(MainActivity.this);
                }
            });
        } else if (intent.getBooleanExtra(EXTRA_SHOW_LOGS, false)
                || "com.agy.SHORTCUT_LOGS".equals(action)) {
            intent.removeExtra(EXTRA_SHOW_LOGS);
            handler.post(new Runnable() {
                @Override
                public void run() {
                    ModToolsDialog.showCoreLogs(MainActivity.this);
                }
            });
        } else if (intent.getBooleanExtra(EXTRA_CLEAR_CACHE, false)) {
            intent.removeExtra(EXTRA_CLEAR_CACHE);
            handler.post(new Runnable() {
                @Override
                public void run() {
                    clearWebCacheAndReload();
                }
            });
        }
    }

    private void handleShareIntent(Intent intent) {
        try {
            String type = intent.getType();
            if (type != null && type.startsWith("text/")) {
                String sharedText = intent.getStringExtra(Intent.EXTRA_TEXT);
                if (sharedText != null && !sharedText.isEmpty()) {
                    android.content.ClipboardManager cm =
                            (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData.newPlainText("Shared to Antigravity", sharedText));
                    }
                    android.widget.Toast.makeText(this,
                            "Shared text copied to clipboard — paste into chat!",
                            android.widget.Toast.LENGTH_LONG).show();
                }
            } else {
                Uri streamUri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
                if (streamUri != null) {
                    java.io.File inbox = new java.io.File(getFilesDir(), "shared_inbox");
                    inbox.mkdirs();
                    String name = "shared_" + System.currentTimeMillis();
                    if (type != null && type.contains("/")) {
                        String ext = type.substring(type.indexOf('/') + 1).replaceAll("[^a-zA-Z0-9]", "");
                        if (!ext.isEmpty()) name += "." + ext;
                    }
                    java.io.File outFile = new java.io.File(inbox, name);
                    try (java.io.InputStream in = getContentResolver().openInputStream(streamUri);
                         java.io.FileOutputStream out = new java.io.FileOutputStream(outFile)) {
                        if (in != null) {
                            byte[] buf = new byte[8192];
                            int r;
                            while ((r = in.read(buf)) != -1) out.write(buf, 0, r);
                        }
                    }
                    android.content.ClipboardManager cm =
                            (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData.newPlainText("Shared File Path", outFile.getAbsolutePath()));
                    }
                    android.widget.Toast.makeText(this,
                            "Saved shared file & copied path: " + outFile.getName(),
                            android.widget.Toast.LENGTH_LONG).show();
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "handleShareIntent failed: " + e.getMessage());
        }
    }

    public void openModTools() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                ModToolsDialog.show(MainActivity.this);
            }
        });
    }

    public void openQuickSkills() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                SkillManagerDialog.show(MainActivity.this);
            }
        });
    }

    public void openJunkCleaner() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                SkillManagerDialog.showJunkCleaner(MainActivity.this);
            }
        });
    }

    public void checkUpdatesNow() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                UpdateChecker.checkNow(MainActivity.this, true);
            }
        });
    }

    public void openShizukuConnector() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                DeviceInfoDialog.showShizukuConnector(MainActivity.this);
            }
        });
    }

    public void openDeviceInfo() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                DeviceInfoDialog.show(MainActivity.this);
            }
        });
    }

    public void openGitHubToken() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                DeviceInfoDialog.showGitHubTokenSheet(MainActivity.this);
            }
        });
    }

    public void openUiStudio() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                UiStudioDialog.show(MainActivity.this);
            }
        });
    }

    public void applyUiCustomLive(final String json, final boolean reloadIfDesktop) {
        if (webViewHost == null || webViewHost.getWebView() == null) return;
        webViewHost.getWebView().post(new Runnable() {
            @Override
            public void run() {
                try {
                    String arg = org.json.JSONObject.quote(json == null ? "{}" : json);
                    webViewHost.getWebView().evaluateJavascript(
                            "window.__agApplyUiCustom && window.__agApplyUiCustom(JSON.parse(" + arg + "));", null);
                    if (reloadIfDesktop && isDesktopMode()) {
                        webViewHost.getWebView().reload();
                    }
                } catch (Exception ignored) {
                }
            }
        });
    }

    public void openQuickShell() {
        runOnUiThread(new Runnable() { public void run() { QuickShellDialog.show(MainActivity.this); } });
    }

    public void openPromptSnippets() {
        runOnUiThread(new Runnable() { public void run() { PromptSnippetsDialog.show(MainActivity.this); } });
    }

    public void openMcpManager() {
        runOnUiThread(new Runnable() { public void run() { McpManagerDialog.show(MainActivity.this); } });
    }

    public void openDaemonManager() {
        runOnUiThread(new Runnable() { public void run() { DaemonManagerDialog.show(MainActivity.this); } });
    }

    public void openPortRadar() {
        runOnUiThread(new Runnable() { public void run() { PortRadarDialog.show(MainActivity.this); } });
    }

    public void openPkgStore() {
        runOnUiThread(new Runnable() { public void run() { PkgStoreDialog.show(MainActivity.this); } });
    }

    public void openSshKeys() {
        runOnUiThread(new Runnable() { public void run() { DevToolsDialog.showSshKeyManager(MainActivity.this); } });
    }

    public void openGlobalRules() {
        runOnUiThread(new Runnable() { public void run() { DevToolsDialog.showGlobalRulesEditor(MainActivity.this); } });
    }

    public void exportDiagnosticsZip() {
        runOnUiThread(new Runnable() { public void run() { DevToolsDialog.exportDiagnosticsZip(MainActivity.this); } });
    }

    public void openModLangPicker() {
        runOnUiThread(new Runnable() { public void run() { ModLang.showPicker(MainActivity.this); } });
    }

    public void openWebPreview() {
        runOnUiThread(new Runnable() { public void run() { WebPreviewDialog.show(MainActivity.this); } });
    }

    public void openGitCheckpoint() {
        runOnUiThread(new Runnable() { public void run() { VibeToolsDialog.showGitCheckpoint(MainActivity.this); } });
    }

    public void openProjectScaffolder() {
        runOnUiThread(new Runnable() { public void run() { VibeToolsDialog.showProjectScaffolder(MainActivity.this); } });
    }

    public void openEnvVault() {
        runOnUiThread(new Runnable() { public void run() { VibeToolsDialog.showEnvVault(MainActivity.this); } });
    }

    public void openApiTester() {
        runOnUiThread(new Runnable() { public void run() { ApiTesterDialog.showApiTester(MainActivity.this); } });
    }

    public void openLogcatCatcher() {
        runOnUiThread(new Runnable() { public void run() { ApiTesterDialog.showLogcatCatcher(MainActivity.this); } });
    }

    public void openClipboardHistory() {
        runOnUiThread(new Runnable() { public void run() { ApiTesterDialog.showClipboardHistory(MainActivity.this, clipboardHistory); } });
    }

    public void openCopyright() {
        runOnUiThread(new Runnable() { public void run() { DeviceInfoDialog.showCopyrightSheet(MainActivity.this); } });
    }

    public void openBeginnerGuide() {
        runOnUiThread(new Runnable() { public void run() { BeginnerGuideDialog.show(MainActivity.this); } });
    }

    public void openFileExplorer() {
        runOnUiThread(new Runnable() { public void run() { FileExplorerDialog.showFileExplorer(MainActivity.this); } });
    }

    public void openDevServerHub() {
        runOnUiThread(new Runnable() { public void run() { DevServerHubDialog.showDevServerHub(MainActivity.this); } });
    }

    public void openProjectContext() {
        runOnUiThread(new Runnable() { public void run() { FileExplorerDialog.showProjectContextGenerator(MainActivity.this); } });
    }

    public void openScratchpad() {
        runOnUiThread(new Runnable() { public void run() { FileExplorerDialog.showScratchpad(MainActivity.this); } });
    }

    public void openApkInstaller() {
        runOnUiThread(new Runnable() { public void run() { DevServerHubDialog.showApkInstaller(MainActivity.this); } });
    }

    public void openSafeMode() {
        runOnUiThread(new Runnable() { public void run() { DevServerHubDialog.showSafeModeDialog(MainActivity.this); } });
    }

    public void openModFeedback() {
        runOnUiThread(new Runnable() { public void run() { ModFeedbackDialog.show(MainActivity.this); } });
    }

    public void openRepoCloner() {
        runOnUiThread(new Runnable() { public void run() { RepoClonerDialog.showRepoCloner(MainActivity.this); } });
    }

    public void openProjectZipShare() {
        runOnUiThread(new Runnable() { public void run() { RepoClonerDialog.showProjectZipShare(MainActivity.this); } });
    }

    public void openSqliteViewer() {
        runOnUiThread(new Runnable() { public void run() { SqliteAndMonitorDialog.showSqliteViewer(MainActivity.this); } });
    }

    public void openLiveMonitor() {
        runOnUiThread(new Runnable() { public void run() { SqliteAndMonitorDialog.showLiveMonitor(MainActivity.this); } });
    }

    public void openDeviceOptimizer() {
        runOnUiThread(new Runnable() { public void run() { DeviceOptimizerDialog.show(MainActivity.this); } });
    }

    public void openGitDiffInspector() {
        runOnUiThread(new Runnable() { public void run() { GitAndProjectDialog.showGitDiffInspector(MainActivity.this); } });
    }

    public void openProjectStarter() {
        runOnUiThread(new Runnable() { public void run() { GitAndProjectDialog.showProjectStarter(MainActivity.this); } });
    }

    public void openPromptLibrary() {
        runOnUiThread(new Runnable() { public void run() { GitAndProjectDialog.showPromptLibrary(MainActivity.this); } });
    }

    public void openAppManager() {
        runOnUiThread(new Runnable() { public void run() { SystemShizukuDialog.showAppManager(MainActivity.this); } });
    }

    public void openDaemonPresets() {
        runOnUiThread(new Runnable() { public void run() { SystemShizukuDialog.showDaemonPresets(MainActivity.this); } });
    }

    public void openLogcatViewer() {
        runOnUiThread(new Runnable() { public void run() { SystemShizukuDialog.showLogcatViewer(MainActivity.this); } });
    }

    public void openWifiFileShare() {
        runOnUiThread(new Runnable() { public void run() { LanAndToolchainDialog.showWifiFileShare(MainActivity.this); } });
    }

    public void openToolchainManager() {
        runOnUiThread(new Runnable() { public void run() { LanAndToolchainDialog.showToolchainManager(MainActivity.this); } });
    }

    public void openStorageAnalyzer() {
        runOnUiThread(new Runnable() { public void run() { LanAndToolchainDialog.showStorageAnalyzer(MainActivity.this); } });
    }

    public void openConfigBackupRestore() {
        runOnUiThread(new Runnable() { public void run() { ModExtrasDialog.showConfigBackupRestore(MainActivity.this); } });
    }

    public void openScreenTweaks() {
        runOnUiThread(new Runnable() { public void run() { ModExtrasDialog.showScreenTweaks(MainActivity.this); } });
    }

    public void openNetworkDiagnostics() {
        runOnUiThread(new Runnable() { public void run() { ModExtrasDialog.showNetworkDiagnostics(MainActivity.this); } });
    }

    private void setupNightShieldOverlay() {
        if (rootLayout == null) return;
        View v = new View(this);
        v.setClickable(false);
        v.setFocusable(false);
        v.setVisibility(View.GONE);
        if (Build.VERSION.SDK_INT >= 21) {
            v.setElevation(40f * getResources().getDisplayMetrics().density);
        }
        rootLayout.addView(v, ViewParams.full());
        nightShieldOverlay = v;
    }

    public void setNightShieldEnabled(final boolean enabled) {
        DesktopModePrefs.setNightShieldEnabled(this, enabled);
        applyNightShield();
    }

    public void applyNightShield() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (nightShieldOverlay == null) setupNightShieldOverlay();
                if (nightShieldOverlay == null) return;
                boolean on = DesktopModePrefs.isNightShieldEnabled(MainActivity.this);
                int lvl = DesktopModePrefs.getNightShieldLevel(MainActivity.this);
                int alpha = lvl == 0 ? 0x1E : (lvl == 1 ? 0x34 : 0x4E);
                nightShieldOverlay.setBackgroundColor((alpha << 24) | 0xFF9E3B);
                nightShieldOverlay.setVisibility(on ? View.VISIBLE : View.GONE);
                if (on) nightShieldOverlay.bringToFront();
            }
        });
    }

    public void applyScreenOrientation() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                int mode = DesktopModePrefs.getScreenOrientationMode(MainActivity.this);
                if (mode == 1) setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                else if (mode == 2) setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
                else setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
            }
        });
    }

    private void setupNativeDiffCounter() {
        if (rootLayout == null) return;
        final float density = getResources().getDisplayMetrics().density;
        final int margin = Math.round(10 * density);

        final android.widget.TextView pill = new android.widget.TextView(this);
        pill.setText("+0  -0");
        pill.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12f);
        pill.setTypeface(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD);
        pill.setGravity(android.view.Gravity.CENTER);
        pill.setPadding(Math.round(11 * density), Math.round(6 * density), Math.round(11 * density), Math.round(6 * density));

        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setCornerRadius(999 * density);
        bg.setColor(android.graphics.Color.parseColor("#E6111827"));
        bg.setStroke(Math.round(1.2f * density), android.graphics.Color.parseColor("#38BDF8"));
        pill.setBackground(bg);
        if (Build.VERSION.SDK_INT >= 21) {
            pill.setElevation(14f * density);
        }

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        lp.gravity = android.view.Gravity.TOP | android.view.Gravity.START;
        pill.setLayoutParams(lp);
        rootLayout.addView(pill);

        pill.post(new Runnable() {
            @Override
            public void run() {
                int w = rootLayout.getWidth();
                int h = rootLayout.getHeight();
                if (w > 0 && h > 0) {
                    float xr = DesktopModePrefs.getDiffCounterXRatio(MainActivity.this);
                    float yr = DesktopModePrefs.getDiffCounterYRatio(MainActivity.this);
                    float nx = Math.max(margin, Math.min(w - pill.getWidth() - margin, w * xr));
                    float ny = Math.max(margin * 4, Math.min(h - pill.getHeight() - margin * 2, h * yr));
                    pill.setX(nx);
                    pill.setY(ny);
                }
            }
        });

        pill.setOnTouchListener(new View.OnTouchListener() {
            float downRawX, downRawY, startX, startY;
            boolean dragging = false;
            final float touchSlop = 8 * density;

            @Override
            public boolean onTouch(View v, android.view.MotionEvent ev) {
                switch (ev.getActionMasked()) {
                    case android.view.MotionEvent.ACTION_DOWN:
                        downRawX = ev.getRawX();
                        downRawY = ev.getRawY();
                        startX = v.getX();
                        startY = v.getY();
                        dragging = false;
                        return true;
                    case android.view.MotionEvent.ACTION_MOVE:
                        float dx = ev.getRawX() - downRawX;
                        float dy = ev.getRawY() - downRawY;
                        if (Math.abs(dx) > touchSlop || Math.abs(dy) > touchSlop) dragging = true;
                        if (dragging) {
                            int pw = rootLayout.getWidth();
                            int ph = rootLayout.getHeight();
                            float nx = Math.max(margin, Math.min(pw - v.getWidth() - margin, startX + dx));
                            float ny = Math.max(margin * 3, Math.min(ph - v.getHeight() - margin, startY + dy));
                            v.setX(nx);
                            v.setY(ny);
                        }
                        return true;
                    case android.view.MotionEvent.ACTION_UP:
                        if (!dragging) {
                            openGitDiffInspector();
                        } else {
                            int pw = Math.max(1, rootLayout.getWidth());
                            int ph = Math.max(1, rootLayout.getHeight());
                            DesktopModePrefs.setDiffCounterPosition(MainActivity.this, v.getX() / pw, v.getY() / ph);
                        }
                        return true;
                }
                return false;
            }
        });

        boolean on = DesktopModePrefs.isDiffCounterEnabled(this);
        pill.setVisibility(on ? View.VISIBLE : View.GONE);
        diffCounterView = pill;
        updateDiffPillText(0, 0);
    }

    public void setDiffCounterEnabled(final boolean enabled) {
        DesktopModePrefs.setDiffCounterEnabled(this, enabled);
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (diffCounterView == null) setupNativeDiffCounter();
                if (diffCounterView != null) {
                    diffCounterView.setVisibility(enabled ? View.VISIBLE : View.GONE);
                    if (enabled) {
                        diffCounterView.bringToFront();
                        handler.removeCallbacks(pollDiffCounter);
                        handler.post(pollDiffCounter);
                    } else {
                        handler.removeCallbacks(pollDiffCounter);
                    }
                }
            }
        });
    }

    private void updateDiffPillText(int added, int removed) {
        if (diffCounterView == null) return;
        android.text.SpannableStringBuilder ssb = new android.text.SpannableStringBuilder();
        String addStr = "+" + added;
        String sep = "  ";
        String delStr = "-" + removed;
        ssb.append(addStr);
        ssb.setSpan(new android.text.style.ForegroundColorSpan(android.graphics.Color.parseColor("#4ADE80")),
                0, addStr.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        ssb.append(sep);
        int delStart = ssb.length();
        ssb.append(delStr);
        ssb.setSpan(new android.text.style.ForegroundColorSpan(android.graphics.Color.parseColor("#F87171")),
                delStart, ssb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        diffCounterView.setText(ssb);
    }

    private void refreshDiffCounterAsync() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                final int[] gitStats = GitAndProjectDialog.computeActiveDiffStats(MainActivity.this);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing() || diffCounterView == null) return;
                        if (gitStats[0] > 0 || gitStats[1] > 0 || webViewHost == null || webViewHost.getWebView() == null) {
                            updateDiffPillText(gitStats[0], gitStats[1]);
                            return;
                        }
                        // Fallback: sum visible +N / -M diff badges in current chat DOM
                        String js = "(function(){try{var a=0,d=0;var els=document.querySelectorAll('span,div');for(var i=0;i<els.length;i++){var t=(els[i].childElementCount===0&&els[i].textContent)?els[i].textContent.trim():'';if(/^\\+[0-9]{1,5}$/.test(t))a+=parseInt(t.slice(1),10);else if(/^-[0-9]{1,5}$/.test(t))d+=parseInt(t.slice(1),10);}return a+','+d;}catch(e){return '0,0';}})();";
                        webViewHost.getWebView().evaluateJavascript(js, new ValueCallback<String>() {
                            @Override
                            public void onReceiveValue(String value) {
                                int a = 0, d = 0;
                                if (value != null) {
                                    String clean = value.replace("\"", "").trim();
                                    String[] parts = clean.split(",");
                                    if (parts.length == 2) {
                                        try { a = Integer.parseInt(parts[0]); } catch (Exception ignored) {}
                                        try { d = Integer.parseInt(parts[1]); } catch (Exception ignored) {}
                                    }
                                }
                                updateDiffPillText(a, d);
                            }
                        });
                    }
                });
            }
        }, "agy-diff-counter").start();
    }

    private void setupNativeQuickDot() {
        if (rootLayout == null) return;
        final float density = getResources().getDisplayMetrics().density;
        final int size = Math.round(44 * density);
        final int margin = Math.round(10 * density);

        android.widget.TextView dot = new android.widget.TextView(this);
        dot.setText("⚡");
        dot.setTextColor(android.graphics.Color.parseColor("#E0F2FE"));
        dot.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 18);
        dot.setGravity(android.view.Gravity.CENTER);
        dot.setAlpha(0.9f);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            dot.setElevation(10 * density);
        }

        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        bg.setColor(android.graphics.Color.parseColor("#CC0F172A"));
        bg.setStroke(Math.round(1.5f * density), android.graphics.Color.parseColor("#38BDF8"));
        dot.setBackground(bg);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(size, size);
        lp.gravity = android.view.Gravity.TOP | android.view.Gravity.START;
        dot.setLayoutParams(lp);

        // Restore saved position (ratio-based so rotation/screen changes stay inside bounds)
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        float savedXRatio = DesktopModePrefs.getQuickDotXRatio(this);
        float savedYRatio = DesktopModePrefs.getQuickDotYRatio(this);
        float initX = savedXRatio < 0.5f ? margin : Math.max(margin, screenW - size - margin);
        float initY = Math.max(margin * 5, Math.min(screenH - size - margin * 4, screenH * savedYRatio));
        dot.setX(initX);
        dot.setY(initY);

        final float touchSlop = Math.round(8 * density);
        dot.setOnTouchListener(new View.OnTouchListener() {
            private float downRawX, downRawY, startX, startY;
            private boolean dragged;

            @Override
            public boolean onTouch(View v, android.view.MotionEvent ev) {
                switch (ev.getActionMasked()) {
                    case android.view.MotionEvent.ACTION_DOWN:
                        downRawX = ev.getRawX();
                        downRawY = ev.getRawY();
                        startX = v.getX();
                        startY = v.getY();
                        dragged = false;
                        v.setAlpha(1.0f);
                        return true;
                    case android.view.MotionEvent.ACTION_MOVE:
                        float dx = ev.getRawX() - downRawX;
                        float dy = ev.getRawY() - downRawY;
                        if (!dragged && (Math.abs(dx) > touchSlop || Math.abs(dy) > touchSlop)) {
                            dragged = true;
                        }
                        if (dragged) {
                            int maxX = Math.max(margin, rootLayout.getWidth() - v.getWidth() - margin);
                            int maxY = Math.max(margin, rootLayout.getHeight() - v.getHeight() - margin);
                            float nx = Math.max(margin, Math.min(maxX, startX + dx));
                            float ny = Math.max(margin * 4, Math.min(maxY, startY + dy));
                            v.setX(nx);
                            v.setY(ny);
                        }
                        return true;
                    case android.view.MotionEvent.ACTION_UP:
                    case android.view.MotionEvent.ACTION_CANCEL:
                        v.setAlpha(0.9f);
                        if (!dragged && ev.getActionMasked() == android.view.MotionEvent.ACTION_UP) {
                            openQuickDotMenu();
                        } else if (dragged) {
                            int w = rootLayout.getWidth();
                            int h = Math.max(1, rootLayout.getHeight());
                            boolean snapLeft = (v.getX() + v.getWidth() / 2f) < (w / 2f);
                            float snapX = snapLeft ? margin : Math.max(margin, w - v.getWidth() - margin);
                            v.animate().x(snapX).setDuration(180).start();
                            DesktopModePrefs.setQuickDotPosition(MainActivity.this,
                                    snapLeft ? 0f : 1f, v.getY() / (float) h);
                        }
                        return true;
                }
                return false;
            }
        });

        dot.setVisibility(DesktopModePrefs.isQuickDotEnabled(this) ? View.VISIBLE : View.GONE);
        quickDotView = dot;
        rootLayout.addView(dot);
    }

    public void setQuickDotEnabled(final boolean enabled) {
        DesktopModePrefs.setQuickDotEnabled(this, enabled);
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (quickDotView == null) {
                    setupNativeQuickDot();
                }
                if (quickDotView != null) {
                    quickDotView.setVisibility(enabled ? View.VISIBLE : View.GONE);
                    if (enabled) {
                        quickDotView.bringToFront();
                        if (splash != null && splash.view() != null && splash.view().getVisibility() == View.VISIBLE) {
                            splash.view().bringToFront();
                        }
                    }
                }
            }
        });
        if (webViewHost != null && webViewHost.getWebView() != null) {
            webViewHost.getWebView().post(new Runnable() {
                public void run() {
                    webViewHost.getWebView().evaluateJavascript(
                            "window.__agSetQuickDot && window.__agSetQuickDot(false);", null);
                }
            });
        }
    }

    public void openQuickDotMenu() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                final String[] allKeys = new String[]{
                        "files", "server", "preview", "optimizer", "git_diff", "clip", "git", "pad",
                        "starter", "app_mgr", "wifi_share", "night_shield", "diff_counter",
                        "clone", "sqlite", "zip", "monitor", "shell", "snippets"
                };
                final String[] allLabels = new String[]{
                        ModLang.t(MainActivity.this, "Quản lý File & Sửa Code", "Mini File Explorer & Editor"),
                        ModLang.t(MainActivity.this, "Dev Server Hub (Chạy Web 1 chạm)", "Dev Server Hub (1-Tap Run)"),
                        ModLang.t(MainActivity.this, "Xem trước Web & Bắt lỗi Console", "Live Web Preview & Console"),
                        ModLang.t(MainActivity.this, "Quét & Tối ưu hóa Thiết bị", "Device Scanner & Optimizer"),
                        ModLang.t(MainActivity.this, "Xem Git Diff & AI Review", "Git Diff & AI Code Review"),
                        ModLang.t(MainActivity.this, "Lịch sử Clipboard (12 mục)", "Clipboard History"),
                        ModLang.t(MainActivity.this, "Git Checkpoint & Rollback", "Git Checkpoint & Rollback"),
                        ModLang.t(MainActivity.this, "Sổ nháp nhanh (Scratchpad)", "Quick Scratchpad"),
                        ModLang.t(MainActivity.this, "Khởi tạo Dự án Nhanh (1 chạm)", "One-Tap Project Starter"),
                        ModLang.t(MainActivity.this, "Quản lý Ứng dụng & Trích APK", "App Manager & APK Extractor"),
                        ModLang.t(MainActivity.this, "Chia sẻ File Wi-Fi (+ Mã QR)", "Wi-Fi File Share (+ QR)"),
                        ModLang.t(MainActivity.this, "Bảo vệ Mắt & Khóa Xoay", "Night Shield & Screen Controls"),
                        ModLang.t(MainActivity.this, "Bật/Tắt Bộ đếm Code (+ / -)", "Toggle Floating Diff Counter (+ / -)"),
                        ModLang.t(MainActivity.this, "Clone Repo từ GitHub", "GitHub Repo Cloner"),
                        ModLang.t(MainActivity.this, "Trình xem SQLite (.db)", "Mini SQLite Viewer"),
                        ModLang.t(MainActivity.this, "Nén & Chia sẻ Dự án (.zip)", "Clean Project .zip & Share"),
                        ModLang.t(MainActivity.this, "Giám sát Tài nguyên (Live)", "Live Resource Monitor"),
                        ModLang.t(MainActivity.this, "Quick Shell (Mini Terminal)", "Quick Shell"),
                        ModLang.t(MainActivity.this, "Prompt Snippets (Mẫu lệnh)", "Prompt Snippets")
                };

                String savedCsv = DesktopModePrefs.getQuickDotItems(MainActivity.this);
                final List<String> activeKeys = new ArrayList<>();
                final List<String> activeLabels = new ArrayList<>();
                for (int i = 0; i < allKeys.length; i++) {
                    if (("," + savedCsv + ",").contains("," + allKeys[i] + ",")) {
                        activeKeys.add(allKeys[i]);
                        activeLabels.add(allLabels[i]);
                    }
                }
                if (activeKeys.isEmpty()) {
                    for (int i = 0; i < 7; i++) {
                        activeKeys.add(allKeys[i]);
                        activeLabels.add(allLabels[i]);
                    }
                }
                activeKeys.add("mod_tools");
                activeLabels.add(ModLang.t(MainActivity.this, "Mở toàn bộ Bảng Công cụ Mod", "Open All Mod Tools"));
                activeKeys.add("customize");
                activeLabels.add(ModLang.t(MainActivity.this, "⚙ Tùy chỉnh các nút Quick Dot", "⚙ Customize Quick Dot Items"));

                AgySheet.showActionList(MainActivity.this,
                        ModLang.t(MainActivity.this, "Menu nhanh (Quick Dot)", "Quick Assistive Menu"),
                        "Antigravity Mod v" + com.agy.BuildConfig.APP_VERSION_NAME,
                        activeLabels.toArray(new String[0]),
                        null,
                        new AgySheet.OnIndexClick() {
                            @Override
                            public void onClick(int which) {
                                String k = activeKeys.get(which);
                                if ("files".equals(k)) FileExplorerDialog.showFileExplorer(MainActivity.this);
                                else if ("server".equals(k)) DevServerHubDialog.showDevServerHub(MainActivity.this);
                                else if ("preview".equals(k)) WebPreviewDialog.show(MainActivity.this);
                                else if ("clip".equals(k)) ApiTesterDialog.showClipboardHistory(MainActivity.this, clipboardHistory);
                                else if ("git".equals(k)) VibeToolsDialog.showGitCheckpoint(MainActivity.this);
                                else if ("pad".equals(k)) FileExplorerDialog.showScratchpad(MainActivity.this);
                                else if ("clone".equals(k)) RepoClonerDialog.showRepoCloner(MainActivity.this);
                                else if ("sqlite".equals(k)) SqliteAndMonitorDialog.showSqliteViewer(MainActivity.this);
                                else if ("zip".equals(k)) RepoClonerDialog.showProjectZipShare(MainActivity.this);
                                else if ("monitor".equals(k)) SqliteAndMonitorDialog.showLiveMonitor(MainActivity.this);
                                else if ("optimizer".equals(k)) DeviceOptimizerDialog.show(MainActivity.this);
                                else if ("git_diff".equals(k)) GitAndProjectDialog.showGitDiffInspector(MainActivity.this);
                                else if ("starter".equals(k)) GitAndProjectDialog.showProjectStarter(MainActivity.this);
                                else if ("app_mgr".equals(k)) SystemShizukuDialog.showAppManager(MainActivity.this);
                                else if ("wifi_share".equals(k)) LanAndToolchainDialog.showWifiFileShare(MainActivity.this);
                                else if ("night_shield".equals(k)) ModExtrasDialog.showScreenTweaks(MainActivity.this);
                                else if ("diff_counter".equals(k)) setDiffCounterEnabled(!DesktopModePrefs.isDiffCounterEnabled(MainActivity.this));
                                else if ("shell".equals(k)) QuickShellDialog.show(MainActivity.this);
                                else if ("snippets".equals(k)) PromptSnippetsDialog.show(MainActivity.this);
                                else if ("mod_tools".equals(k)) ModToolsDialog.show(MainActivity.this);
                                else if ("customize".equals(k)) {
                                    boolean[] checked = new boolean[allKeys.length];
                                    String cur = "," + DesktopModePrefs.getQuickDotItems(MainActivity.this) + ",";
                                    for (int i = 0; i < allKeys.length; i++) {
                                        checked[i] = cur.contains("," + allKeys[i] + ",");
                                    }
                                    AgySheet.showMultiChoice(MainActivity.this,
                                            ModLang.t(MainActivity.this, "Tùy chỉnh nút Quick Dot", "Customize Quick Dot"),
                                            ModLang.t(MainActivity.this, "Chọn các công cụ yêu thích hiện trong bóng nổi", "Pick your favorite quick-access tools"),
                                            allLabels, checked,
                                            ModLang.t(MainActivity.this, "Lưu lựa chọn", "Save"), false,
                                            null, null,
                                            new AgySheet.OnMultiConfirm() {
                                                @Override
                                                public void onConfirm(boolean[] res) {
                                                    StringBuilder sb = new StringBuilder();
                                                    for (int i = 0; i < allKeys.length; i++) {
                                                        if (res[i]) {
                                                            if (sb.length() > 0) sb.append(",");
                                                            sb.append(allKeys[i]);
                                                        }
                                                    }
                                                    DesktopModePrefs.setQuickDotItems(MainActivity.this, sb.toString());
                                                    android.widget.Toast.makeText(MainActivity.this,
                                                            ModLang.t(MainActivity.this, "Đã lưu danh sách Quick Dot!", "Saved Quick Dot items!"),
                                                            android.widget.Toast.LENGTH_SHORT).show();
                                                }
                                            });
                                }
                            }
                        });
            }
        });
    }

    public void exportCurrentChatMarkdown() {
        if (webViewHost == null || webViewHost.getWebView() == null) return;
        webViewHost.getWebView().post(new Runnable() {
            @Override
            public void run() {
                String js = "(function(){try{"
                        + "var root=document.querySelector('[data-testid=\"chat-container\"]')||document.querySelector('main')||document.body;"
                        + "var txt=(root&&root.innerText)?root.innerText.trim():'';"
                        + "if(window.Android&&window.Android.saveExportedMarkdown){"
                        + "window.Android.saveExportedMarkdown(window.__AG_NATIVE_BRIDGE_TOKEN__||'',txt);"
                        + "}}catch(_){}})();";
                webViewHost.getWebView().evaluateJavascript(js, null);
            }
        });
    }

    public void saveExportedMarkdown(final String content) {
        if (content == null || content.trim().isEmpty()) {
            runOnUiThread(new Runnable() {
                public void run() {
                    android.widget.Toast.makeText(MainActivity.this,
                            ModLang.t(MainActivity.this, "Không tìm thấy nội dung hội thoại để xuất", "No chat content found to export"),
                            android.widget.Toast.LENGTH_SHORT).show();
                }
            });
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                String path;
                try {
                    java.io.File dir = new java.io.File("/storage/emulated/0/Documents/agy_exports");
                    dir.mkdirs();
                    String ts = new java.text.SimpleDateFormat("yyyyMMdd_HHmm", java.util.Locale.US).format(new java.util.Date());
                    java.io.File out = new java.io.File(dir, "chat_" + ts + ".md");
                    String header = "# Antigravity Chat Export (" + ts + ")\n\n";
                    try (java.io.FileOutputStream fos = new java.io.FileOutputStream(out)) {
                        fos.write((header + content + "\n").getBytes("UTF-8"));
                    }
                    path = out.getAbsolutePath();
                } catch (Exception e) {
                    path = "Error: " + e.getMessage();
                }
                final String finalPath = path;
                runOnUiThread(new Runnable() {
                    public void run() {
                        AgySheet.showMessage(MainActivity.this,
                                ModLang.t(MainActivity.this, "Đã xuất hội thoại (.md)", "Exported Chat (.md)"),
                                null, finalPath,
                                ModLang.t(MainActivity.this, "Copy đường dẫn", "Copy Path"),
                                new Runnable() {
                                    public void run() {
                                        try {
                                            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                                            if (cm != null) {
                                                cm.setPrimaryClip(ClipData.newPlainText("Export Path", finalPath));
                                                android.widget.Toast.makeText(MainActivity.this, "Copied path!", android.widget.Toast.LENGTH_SHORT).show();
                                            }
                                        } catch (Exception ignored) {}
                                    }
                                });
                    }
                });
            }
        }, "agy-export-md").start();
    }

    public void applyImmersiveMode(final boolean enabled) {
        DesktopModePrefs.setImmersiveMode(this, enabled);
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                View decor = getWindow().getDecorView();
                if (enabled) {
                    decor.setSystemUiVisibility(
                            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
                } else {
                    decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
                }
            }
        });
    }

    public void setAppLockEnabled(boolean enabled) {
        if (enabled) {
            android.app.KeyguardManager km = (android.app.KeyguardManager) getSystemService(KEYGUARD_SERVICE);
            if (km == null || !km.isKeyguardSecure()) {
                android.widget.Toast.makeText(this,
                        "Thiết bị chưa cài đặt khóa màn hình (PIN / Vân tay)", android.widget.Toast.LENGTH_LONG).show();
                return;
            }
        }
        DesktopModePrefs.setAppLockEnabled(this, enabled);
        appUnlockedThisSession = true;
        android.widget.Toast.makeText(this,
                "App Lock (Vân tay / PIN): " + (enabled ? "ON" : "OFF"), android.widget.Toast.LENGTH_SHORT).show();
    }

    private void maybePromptAppLock(boolean coldStart) {
        if (!DesktopModePrefs.isAppLockEnabled(this) || awaitingAppLock) return;
        if (!coldStart && appUnlockedThisSession && lastPausedAtMs > 0L
                && (System.currentTimeMillis() - lastPausedAtMs) < 15000L) {
            return;
        }
        android.app.KeyguardManager km = (android.app.KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        if (km == null || !km.isKeyguardSecure()) return;
        @SuppressWarnings("deprecation")
        Intent intent = km.createConfirmDeviceCredentialIntent(
                "Unlock Antigravity Mod",
                "Xác thực vân tay hoặc mã PIN để mở ứng dụng");
        if (intent != null) {
            awaitingAppLock = true;
            try {
                startActivityForResult(intent, REQUEST_APP_LOCK);
            } catch (Exception e) {
                awaitingAppLock = false;
            }
        }
    }

    public void insertChatPrompt(final String text) {
        if (webViewHost == null || webViewHost.getWebView() == null || text == null) return;
        webViewHost.getWebView().post(new Runnable() {
            @Override
            public void run() {
                String q = org.json.JSONObject.quote(text);
                String js = "(function(t){try{"
                        + "var el=document.querySelector('textarea,[contenteditable=\"true\"][role=\"textbox\"],[contenteditable=\"true\"]');"
                        + "if(!el)return;"
                        + "el.focus();"
                        + "if(el.tagName==='TEXTAREA'||el.tagName==='INPUT'){"
                        + "var setter=Object.getOwnPropertyDescriptor(window.HTMLTextAreaElement.prototype,'value')?.set;"
                        + "if(setter)setter.call(el,t);else el.value=t;"
                        + "el.dispatchEvent(new Event('input',{bubbles:true}));"
                        + "}else{"
                        + "document.execCommand('insertText',false,t);"
                        + "}"
                        + "}catch(_){}})(" + q + ");";
                webViewHost.getWebView().evaluateJavascript(js, null);
            }
        });
    }

    public void launchWallpaperPicker() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("image/*");
            startActivityForResult(i, REQUEST_WALLPAPER_PICKER);
        } catch (Exception e) {
            android.widget.Toast.makeText(this, "Cannot open Gallery: " + e.getMessage(), android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    public void clearCustomWallpaper() {
        java.io.File f = new java.io.File(getFilesDir(), "custom_wallpaper.jpg");
        if (f.exists()) f.delete();
        applyUiCustomLive(DesktopModePrefs.getUiCustomJson(this), false);
        android.widget.Toast.makeText(this, "Đã xóa hình nền tùy chỉnh", android.widget.Toast.LENGTH_SHORT).show();
    }

    public String getCustomWallpaperDataUrl() {
        java.io.File f = new java.io.File(getFilesDir(), "custom_wallpaper.jpg");
        if (!f.isFile() || f.length() > 6 * 1024 * 1024) return "";
        try (java.io.FileInputStream in = new java.io.FileInputStream(f)) {
            byte[] buf = new byte[(int) f.length()];
            int off = 0, r;
            while (off < buf.length && (r = in.read(buf, off, buf.length - off)) != -1) off += r;
            return "data:image/jpeg;base64," + android.util.Base64.encodeToString(buf, android.util.Base64.NO_WRAP);
        } catch (Exception e) {
            return "";
        }
    }

    public void launchThemeZipPicker() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/zip", "application/x-zip-compressed", "application/octet-stream"});
            startActivityForResult(i, REQUEST_THEME_ZIP_PICKER);
        } catch (Exception e) {
            android.widget.Toast.makeText(this, "Cannot open file picker: " + e.getMessage(), android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    public void setDesktopLayoutModded(boolean modded) {
        DesktopModePrefs.setDesktopLayoutModded(this, modded);
        if (webViewHost != null && webViewHost.getWebView() != null) {
            webViewHost.getWebView().post(new Runnable() {
                @Override
                public void run() {
                    webViewHost.getWebView().reload();
                }
            });
        }
    }

    public void applyKeepScreenOn(final boolean enabled) {
        DesktopModePrefs.setKeepScreenOn(this, enabled);
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (enabled) {
                    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                } else {
                    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                }
            }
        });
    }

    public void applyUiScale(final int percent) {
        DesktopModePrefs.setUiScale(this, percent);
        if (webViewHost != null && webViewHost.getWebView() != null) {
            webViewHost.getWebView().post(new Runnable() {
                @Override
                public void run() {
                    com.agy.ui.webview.WebSettingsFactory.applyUiScale(webViewHost.getWebView(), percent);
                }
            });
        }
    }

    public void clearWebCacheAndReload() {
        if (webViewHost != null && webViewHost.getWebView() != null) {
            WebView wv = webViewHost.getWebView();
            try {
                wv.clearCache(true);
                android.widget.Toast.makeText(this, "WebView cache cleared, reloading...",
                        android.widget.Toast.LENGTH_SHORT).show();
                webViewHost.loadApp();
            } catch (Exception e) {
                Log.w(TAG, "clearWebCacheAndReload failed: " + e.getMessage());
            }
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        refreshTheme();
        if (quickDotView != null && rootLayout != null) {
            rootLayout.post(new Runnable() {
                @Override
                public void run() {
                    int w = rootLayout.getWidth();
                    int h = rootLayout.getHeight();
                    if (w <= 0 || h <= 0) return;
                    int margin = Math.round(10 * getResources().getDisplayMetrics().density);
                    float xr = DesktopModePrefs.getQuickDotXRatio(MainActivity.this);
                    float yr = DesktopModePrefs.getQuickDotYRatio(MainActivity.this);
                    float nx = xr < 0.5f ? margin : Math.max(margin, w - quickDotView.getWidth() - margin);
                    float ny = Math.max(margin * 4, Math.min(h - quickDotView.getHeight() - margin * 2, h * yr));
                    quickDotView.setX(nx);
                    quickDotView.setY(ny);
                }
            });
        }
    }

    @Override
    protected void onPause() {
        activityResumed = false;
        lastPausedAtMs = System.currentTimeMillis();
        handler.removeCallbacks(pollServer);
        if (webViewHost != null) {
            AppLifecycle.pause(webViewHost.getWebView());
        }
        super.onPause();
    }

    @Override
    protected void onStop() {
        super.onStop();
        com.agy.theme.LauncherIconSwitcher.onAppBackgrounded(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        activityResumed = true;
        activeActivity = this;
        if (webViewHost != null) {
            AppLifecycle.resume(webViewHost.getWebView());
        }
        refreshTheme();
        handler.removeCallbacks(pollServer);
        handler.post(pollServer);
        if (DesktopModePrefs.isDiffCounterEnabled(this)) {
            handler.removeCallbacks(pollDiffCounter);
            handler.post(pollDiffCounter);
        }
        runDozeWatchdogIfNeeded();
        maybePromptAppLock(false);
        if (appLoaded && !DesktopModePrefs.isLegalConsentAccepted(this) && OAuthTokenStore.hasToken(this)) {
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (!isFinishing() && !DesktopModePrefs.isLegalConsentAccepted(MainActivity.this)
                            && OAuthTokenStore.hasToken(MainActivity.this)) {
                        LegalConsentDialog.showIfNeeded(MainActivity.this);
                    }
                }
            }, 250);
        }
    }

    private void runDozeWatchdogIfNeeded() {
        if (!appLoaded || CoreRuntimeState.serverUrl == null || lastPausedAtMs <= 0L) {
            return;
        }
        long elapsed = System.currentTimeMillis() - lastPausedAtMs;
        if (elapsed < 30000L) {
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                try (java.net.Socket s = new java.net.Socket()) {
                    s.connect(new java.net.InetSocketAddress("127.0.0.1", com.agy.BuildConfig.PORT), 1500);
                } catch (Exception e) {
                    Log.w(TAG, "Smart Watchdog: core unreachable after background sleep (" + e.getMessage() + "), auto-restarting");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!isFinishing()) {
                                ModToolsDialog.restartCore(MainActivity.this);
                            }
                        }
                    });
                }
            }
        }, "agy-doze-watchdog").start();
    }

    private void refreshTheme() {
        ThemeRefresher.refresh(this, themeManager, rootLayout, splash, webViewHost);
        if (themeManager != null) {
            com.agy.theme.LauncherIconSwitcher.scheduleSwitch(themeManager.isDark());
        }
        if (webViewHost != null && webViewHost.getWebView() != null) {
            String resolved = themeManager != null ? themeManager.getTheme() : "light";
            webViewHost.getWebView().evaluateJavascript(
                    "window.__AG_RESOLVED_THEME__='" + resolved + "'; window.__agOnSystemThemeChanged && window.__agOnSystemThemeChanged();", null);
        }
    }

    @Override
    public void onBackPressed() {
        if (!BackNavigator.handle(webViewHost != null ? webViewHost.getWebView() : null)) {
            super.onBackPressed();
        }
    }

    private void requestStoragePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                if (!android.os.Environment.isExternalStorageManager()) {
                    Intent intent = new Intent(
                            android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                }
            } catch (Exception e) {
                try {
                    startActivity(new Intent(
                            android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
                } catch (Exception ignored) {
                }
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED
                    || checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{
                        android.Manifest.permission.READ_EXTERNAL_STORAGE,
                        android.Manifest.permission.WRITE_EXTERNAL_STORAGE
                }, REQUEST_STORAGE);
            }
        }
    }

    @Override
    public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> callback,
                                      WebChromeClient.FileChooserParams fileChooserParams) {
        if (filePathCallback != null) {
            filePathCallback.onReceiveValue(null);
            filePathCallback = null;
        }
        this.filePathCallback = callback;

        Intent chooserIntent = null;

        // 1. Try standard intent built by Chromium WebChromeClient
        if (fileChooserParams != null) {
            try {
                Intent defaultIntent = fileChooserParams.createIntent();
                if (defaultIntent != null) {
                    chooserIntent = Intent.createChooser(defaultIntent, "Select Media / Files");
                }
            } catch (Throwable t) {
                Log.w(TAG, "fileChooserParams.createIntent failed: " + t.getMessage());
            }
        }

        // 2. Fallback to universal ACTION_GET_CONTENT chooser (supports Gallery, Photos, Files)
        if (chooserIntent == null) {
            Intent contentIntent = new Intent(Intent.ACTION_GET_CONTENT);
            contentIntent.addCategory(Intent.CATEGORY_OPENABLE);
            contentIntent.setType("*/*");
            if (fileChooserParams != null) {
                String[] acceptTypes = fileChooserParams.getAcceptTypes();
                if (acceptTypes != null && acceptTypes.length > 0) {
                    List<String> validMimes = new ArrayList<>();
                    for (String type : acceptTypes) {
                        if (type != null && type.contains("/")) {
                            validMimes.add(type.trim());
                        }
                    }
                    if (!validMimes.isEmpty()) {
                        contentIntent.putExtra(Intent.EXTRA_MIME_TYPES, validMimes.toArray(new String[0]));
                    }
                }
                if (fileChooserParams.getMode() == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) {
                    contentIntent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                }
            }
            chooserIntent = Intent.createChooser(contentIntent, "Select Media / Files");
        }

        try {
            startActivityForResult(chooserIntent, REQUEST_FILE_CHOOSER);
            return true;
        } catch (Throwable e) {
            Log.w(TAG, "Chooser failed, fallback to plain GET_CONTENT: " + e.getMessage());
            try {
                Intent fallback = new Intent(Intent.ACTION_GET_CONTENT);
                fallback.addCategory(Intent.CATEGORY_OPENABLE);
                fallback.setType("*/*");
                if (fileChooserParams != null
                        && fileChooserParams.getMode() == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) {
                    fallback.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                }
                startActivityForResult(fallback, REQUEST_FILE_CHOOSER);
                return true;
            } catch (Throwable ex) {
                Log.e(TAG, "Cannot launch file chooser: " + ex.getMessage());
                if (filePathCallback != null) {
                    filePathCallback.onReceiveValue(null);
                    filePathCallback = null;
                }
                return false;
            }
        }
    }

    public static final int REQUEST_DIR_CHOOSER = 2002;
    public static final int REQUEST_WALLPAPER_PICKER = 2003;
    public static final int REQUEST_THEME_ZIP_PICKER = 2004;
    public static final int REQUEST_APP_LOCK = 2005;

    public void launchDirectoryPicker() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(intent, REQUEST_DIR_CHOOSER);
        } catch (Throwable t) {
            Log.w(TAG, "Cannot launch directory picker: " + t.getMessage());
            if (webViewHost != null && webViewHost.getWebView() != null) {
                webViewHost.getWebView().evaluateJavascript("window.__onDirectoryPicked && window.__onDirectoryPicked(null);", null);
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_APP_LOCK) {
            awaitingAppLock = false;
            if (resultCode == RESULT_OK) {
                appUnlockedThisSession = true;
            } else {
                finish();
            }
            return;
        }
        if (requestCode == REQUEST_WALLPAPER_PICKER) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                importCustomWallpaper(data.getData());
            }
            return;
        }
        if (requestCode == REQUEST_THEME_ZIP_PICKER) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                importThemeZip(data.getData());
            }
            return;
        }
        if (requestCode == REQUEST_DIR_CHOOSER) {
            String realPath = null;
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                Uri treeUri = data.getData();
                try {
                    grantUriPermission(getPackageName(), treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Throwable ignored) {}
                try {
                    getContentResolver().takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Throwable ignored) {}
                realPath = com.agy.util.DocumentsContractHelper.resolveTreeUriToPath(this, treeUri);
            }
            if (webViewHost != null && webViewHost.getWebView() != null) {
                final String path = realPath;
                webViewHost.getWebView().post(new Runnable() {
                    @Override
                    public void run() {
                        String jsArg = path != null ? org.json.JSONObject.quote(path) : "null";
                        webViewHost.getWebView().evaluateJavascript(
                                "window.__onDirectoryPicked && window.__onDirectoryPicked(" + jsArg + ");", null);
                    }
                });
            }
            return;
        }
        if (requestCode == REQUEST_FILE_CHOOSER) {
            if (filePathCallback != null) {
                Uri[] results = null;
                try {
                    results = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
                } catch (Throwable t) {
                    Log.w(TAG, "parseResult error: " + t.getMessage());
                }
                if (results == null && resultCode == RESULT_OK && data != null) {
                    ClipData clipData = data.getClipData();
                    if (clipData != null && clipData.getItemCount() > 0) {
                        results = new Uri[clipData.getItemCount()];
                        for (int i = 0; i < clipData.getItemCount(); i++) {
                            results[i] = clipData.getItemAt(i).getUri();
                        }
                    } else if (data.getData() != null) {
                        results = new Uri[]{data.getData()};
                    } else if (data.getDataString() != null) {
                        results = new Uri[]{Uri.parse(data.getDataString())};
                    }
                }
                if (results != null) {
                    for (Uri uri : results) {
                        if (uri != null) {
                            try {
                                grantUriPermission(getPackageName(), uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            } catch (Throwable ignored) {}
                            try {
                                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            } catch (Throwable ignored) {}
                        }
                    }
                }
                filePathCallback.onReceiveValue(results);
                filePathCallback = null;
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == com.agy.ui.download.FileDownloader.REQUEST_STORAGE_DOWNLOAD) {
            WebView wv = (webViewHost != null) ? webViewHost.getWebView() : null;
            com.agy.ui.download.FileDownloader.onPermissionResult(this, wv, requestCode, grantResults);
        }
    }

    private void importCustomWallpaper(final Uri uri) {
        android.widget.Toast.makeText(this, "Đang nhập hình nền...", android.widget.Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                    if (in == null) throw new Exception("Cannot open image");
                    android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeStream(in);
                    if (bmp == null) throw new Exception("Unsupported image format");
                    int maxDim = 1440;
                    int w = bmp.getWidth(), h = bmp.getHeight();
                    if (w > maxDim || h > maxDim) {
                        float scale = Math.min((float) maxDim / w, (float) maxDim / h);
                        android.graphics.Bitmap scaled = android.graphics.Bitmap.createScaledBitmap(
                                bmp, Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)), true);
                        if (scaled != bmp) bmp.recycle();
                        bmp = scaled;
                    }
                    java.io.File out = new java.io.File(getFilesDir(), "custom_wallpaper.jpg");
                    try (java.io.FileOutputStream fos = new java.io.FileOutputStream(out)) {
                        bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 86, fos);
                    }
                    bmp.recycle();
                    runOnUiThread(new Runnable() {
                        public void run() {
                            applyUiCustomLive(DesktopModePrefs.getUiCustomJson(MainActivity.this), false);
                            android.widget.Toast.makeText(MainActivity.this,
                                    "Đã áp dụng hình nền tùy chỉnh!", android.widget.Toast.LENGTH_SHORT).show();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            android.widget.Toast.makeText(MainActivity.this,
                                    "Import failed: " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }, "agy-wp-import").start();
    }

    private void importThemeZip(final Uri uri) {
        android.widget.Toast.makeText(this, "Đang giải nén Theme .zip...", android.widget.Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try (java.io.InputStream rawIn = getContentResolver().openInputStream(uri);
                     java.util.zip.ZipInputStream zis = new java.util.zip.ZipInputStream(rawIn)) {
                    java.io.File pluginsDir = new java.io.File(getFilesDir(), ".gemini/config/plugins");
                    pluginsDir.mkdirs();
                    String baseCanon = pluginsDir.getCanonicalPath();
                    String fallbackFolder = "custom-theme-" + (System.currentTimeMillis() % 10000);
                    int count = 0;
                    java.util.zip.ZipEntry ze;
                    while ((ze = zis.getNextEntry()) != null) {
                        String name = ze.getName();
                        if (name == null || name.isEmpty() || name.startsWith("__MACOSX")) continue;
                        java.io.File out = name.contains("/")
                                ? new java.io.File(pluginsDir, name)
                                : new java.io.File(new java.io.File(pluginsDir, fallbackFolder), name);
                        String outCanon = out.getCanonicalPath();
                        if (!outCanon.startsWith(baseCanon + java.io.File.separator)) continue;
                        if (ze.isDirectory()) {
                            out.mkdirs();
                        } else {
                            java.io.File parent = out.getParentFile();
                            if (parent != null) parent.mkdirs();
                            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(out)) {
                                byte[] buf = new byte[8192];
                                int r;
                                while ((r = zis.read(buf)) != -1) fos.write(buf, 0, r);
                            }
                            count++;
                        }
                    }
                    final int finalCount = count;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            AgySheet.showMessage(MainActivity.this,
                                    "Theme Imported",
                                    "~/.gemini/config/plugins/",
                                    "Đã giải nén " + finalCount + " file theme thành công. Khởi động lại Core để áp dụng theme mới trong Cài đặt → Giao diện!",
                                    "Restart Core", new Runnable() {
                                        public void run() { ModToolsDialog.restartCore(MainActivity.this); }
                                    });
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            AgySheet.showMessage(MainActivity.this, "Theme Import Failed", null,
                                    e.getMessage(), null, null);
                        }
                    });
                }
            }
        }, "agy-theme-zip").start();
    }
}
