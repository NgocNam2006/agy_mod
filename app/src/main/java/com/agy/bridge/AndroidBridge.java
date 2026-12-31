package com.agy.bridge;

import android.content.Context;
import android.webkit.JavascriptInterface;

import com.agy.runtime.RuntimeManager;
import com.agy.shell.ShizukuBridge;
import com.agy.theme.ThemeManager;
import com.agy.ui.MainActivity;

import java.lang.ref.WeakReference;
import java.nio.charset.Charset;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * Minimal, low-privilege JavaScript bridge for the app UI. It is visible to
 * embedded frames, so shell, notification, and arbitrary URL capabilities must
 * not be exposed here. Native-only getters below are intentionally unannotated.
 */
public final class AndroidBridge {

    private final UiBridge ui = new UiBridge();
    private final ThemeBridge themeBridge;
    private final EngineBridge engine;
    private final EngineConfigJson config;
    private final String blobBridgeToken = createBlobBridgeToken();
    private volatile WeakReference<MainActivity> activityRef;

    public AndroidBridge(Context context, RuntimeManager runtime,
                         ShizukuBridge shizuku, ThemeManager theme) {
        Context appContext = context.getApplicationContext();
        this.themeBridge = new ThemeBridge(theme);
        this.engine = new EngineBridge(runtime);
        this.config = new EngineConfigJson(appContext, runtime, engine, shizuku, themeBridge);
    }

    /** Host activity, used to dismiss the native splash once the UI has painted. */
    public void setActivity(MainActivity activity) {
        this.activityRef = activity != null ? new WeakReference<MainActivity>(activity) : null;
        ui.setActivity(activity);
    }

    @JavascriptInterface
    public void onUiReady(String token) {
        if (matchesNativeBridgeToken(token)) {
            ui.onUiReady();
        }
    }

    @JavascriptInterface
    public void openDirectoryPicker() {
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) {
            act.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    act.launchDirectoryPicker();
                }
            });
        }
    }

    @JavascriptInterface
    public void onUiError(String token, final String errorMessage) {
        if (matchesNativeBridgeToken(token)) {
            ui.onUiError(errorMessage);
        }
    }

    @JavascriptInterface
    public boolean setTheme(String mode) {
        return themeBridge.setTheme(mode);
    }

    @JavascriptInterface
    public boolean setThemeByUser(final String mode) {
        return themeBridge.setThemeByUser(mode);
    }

    @JavascriptInterface
    public void onVisualThemeChanged(String visual) {
        themeBridge.onVisualThemeChanged(visual);
    }

    @JavascriptInterface
    public String getTheme() {
        return themeBridge.getTheme();
    }

    @JavascriptInterface
    public boolean isDesktopMode() {
        return ui.isDesktopMode();
    }

    @JavascriptInterface
    public void setDesktopMode(boolean enabled) {
        ui.setDesktopMode(enabled);
    }

    @JavascriptInterface
    public void openModTools(String token) {
        if (!matchesNativeBridgeToken(token)) {
            return;
        }
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) {
            act.openModTools();
        }
    }

    @JavascriptInterface
    public void openQuickSkills(String token) {
        if (!matchesNativeBridgeToken(token)) {
            return;
        }
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) {
            act.openQuickSkills();
        }
    }

    @JavascriptInterface
    public void openJunkCleaner(String token) {
        if (!matchesNativeBridgeToken(token)) {
            return;
        }
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) {
            act.openJunkCleaner();
        }
    }

    @JavascriptInterface
    public void checkUpdates(String token) {
        if (!matchesNativeBridgeToken(token)) {
            return;
        }
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) {
            act.checkUpdatesNow();
        }
    }

    @JavascriptInterface
    public void connectShizuku(String token) {
        if (!matchesNativeBridgeToken(token)) {
            return;
        }
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) {
            act.openShizukuConnector();
        }
    }

    @JavascriptInterface
    public void openDeviceInfo(String token) {
        if (!matchesNativeBridgeToken(token)) {
            return;
        }
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) {
            act.openDeviceInfo();
        }
    }

    @JavascriptInterface
    public boolean isGitHubSkillInstalled() {
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        return act != null && com.agy.ui.DeviceInfoDialog.isGitHubSkillInstalled(act);
    }

    @JavascriptInterface
    public void openGitHubToken(String token) {
        if (!matchesNativeBridgeToken(token)) {
            return;
        }
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) {
            act.openGitHubToken();
        }
    }

    @JavascriptInterface
    public void openUiStudio(String token) {
        if (!matchesNativeBridgeToken(token)) {
            return;
        }
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) {
            act.openUiStudio();
        }
    }

    @JavascriptInterface
    public String getUiCustomJson() {
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        return act != null ? com.agy.ui.webview.DesktopModePrefs.getUiCustomJson(act) : "{}";
    }

    @JavascriptInterface
    public String getCustomWallpaperDataUrl() {
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        return act != null ? act.getCustomWallpaperDataUrl() : "";
    }

    @JavascriptInterface
    public void openQuickShell(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openQuickShell();
    }

    @JavascriptInterface
    public void openPromptSnippets(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openPromptSnippets();
    }

    @JavascriptInterface
    public void openMcpManager(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openMcpManager();
    }

    @JavascriptInterface
    public void openDaemonManager(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openDaemonManager();
    }

    @JavascriptInterface
    public boolean isAppLockEnabled() {
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        return act != null && com.agy.ui.webview.DesktopModePrefs.isAppLockEnabled(act);
    }

    @JavascriptInterface
    public void setAppLockEnabled(String token, boolean enabled) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.setAppLockEnabled(enabled);
    }

    @JavascriptInterface
    public boolean isImmersiveMode() {
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        return act != null && com.agy.ui.webview.DesktopModePrefs.isImmersiveMode(act);
    }

    @JavascriptInterface
    public void setImmersiveMode(String token, boolean enabled) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.applyImmersiveMode(enabled);
    }

    @JavascriptInterface
    public boolean isAutoBackupBeforeOta() {
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        return act == null || com.agy.ui.webview.DesktopModePrefs.isAutoBackupBeforeOta(act);
    }

    @JavascriptInterface
    public void setAutoBackupBeforeOta(String token, boolean enabled) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) com.agy.ui.webview.DesktopModePrefs.setAutoBackupBeforeOta(act, enabled);
    }

    @JavascriptInterface
    public void openPortRadar(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openPortRadar();
    }

    @JavascriptInterface
    public void openPkgStore(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openPkgStore();
    }

    @JavascriptInterface
    public void openSshKeys(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openSshKeys();
    }

    @JavascriptInterface
    public void openGlobalRules(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openGlobalRules();
    }

    @JavascriptInterface
    public void exportDiagnostics(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.exportDiagnosticsZip();
    }

    @JavascriptInterface
    public void exportChatMarkdown(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.exportCurrentChatMarkdown();
    }

    @JavascriptInterface
    public void saveExportedMarkdown(String token, String markdown) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.saveExportedMarkdown(markdown);
    }

    @JavascriptInterface
    public void openModLang(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openModLangPicker();
    }

    @JavascriptInterface
    public boolean isQuickDotEnabled() {
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        return act != null && com.agy.ui.webview.DesktopModePrefs.isQuickDotEnabled(act);
    }

    @JavascriptInterface
    public void setQuickDotEnabled(String token, boolean enabled) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.setQuickDotEnabled(enabled);
    }

    @JavascriptInterface
    public void openQuickDotMenu(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openQuickDotMenu();
    }

    @JavascriptInterface
    public void openWebPreview(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openWebPreview();
    }

    @JavascriptInterface
    public void openGitCheckpoint(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openGitCheckpoint();
    }

    @JavascriptInterface
    public void openProjectScaffolder(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openProjectScaffolder();
    }

    @JavascriptInterface
    public void openEnvVault(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openEnvVault();
    }

    @JavascriptInterface
    public void openApiTester(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openApiTester();
    }

    @JavascriptInterface
    public void openLogcatCatcher(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openLogcatCatcher();
    }

    @JavascriptInterface
    public void openClipboardHistory(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openClipboardHistory();
    }

    @JavascriptInterface
    public void openCopyright(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openCopyright();
    }

    @JavascriptInterface
    public void openBeginnerGuide(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openBeginnerGuide();
    }

    @JavascriptInterface
    public boolean isModBeginnerMode() {
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        return act == null || com.agy.ui.webview.DesktopModePrefs.isModBeginnerMode(act);
    }

    @JavascriptInterface
    public void setModBeginnerMode(String token, boolean enabled) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) com.agy.ui.webview.DesktopModePrefs.setModBeginnerMode(act, enabled);
    }

    @JavascriptInterface
    public void openFileExplorer(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openFileExplorer();
    }

    @JavascriptInterface
    public void openDevServerHub(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openDevServerHub();
    }

    @JavascriptInterface
    public void openProjectContext(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openProjectContext();
    }

    @JavascriptInterface
    public void openScratchpad(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openScratchpad();
    }

    @JavascriptInterface
    public void openApkInstaller(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openApkInstaller();
    }

    @JavascriptInterface
    public void openSafeMode(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openSafeMode();
    }

    @JavascriptInterface
    public void openModFeedback(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openModFeedback();
    }

    @JavascriptInterface
    public void openRepoCloner(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openRepoCloner();
    }

    @JavascriptInterface
    public void openProjectZipShare(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openProjectZipShare();
    }

    @JavascriptInterface
    public void openSqliteViewer(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openSqliteViewer();
    }

    @JavascriptInterface
    public void openLiveMonitor(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openLiveMonitor();
    }

    @JavascriptInterface
    public void openDeviceOptimizer(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openDeviceOptimizer();
    }

    @JavascriptInterface
    public boolean isDiffCounterEnabled() {
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        return act != null && com.agy.ui.webview.DesktopModePrefs.isDiffCounterEnabled(act);
    }

    @JavascriptInterface
    public void setDiffCounterEnabled(String token, boolean enabled) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.setDiffCounterEnabled(enabled);
    }

    @JavascriptInterface
    public boolean isNightShieldEnabled() {
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        return act != null && com.agy.ui.webview.DesktopModePrefs.isNightShieldEnabled(act);
    }

    @JavascriptInterface
    public void setNightShieldEnabled(String token, boolean enabled) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.setNightShieldEnabled(enabled);
    }

    @JavascriptInterface
    public void openGitDiffInspector(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openGitDiffInspector();
    }

    @JavascriptInterface
    public void openProjectStarter(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openProjectStarter();
    }

    @JavascriptInterface
    public void openPromptLibrary(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openPromptLibrary();
    }

    @JavascriptInterface
    public void openAppManager(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openAppManager();
    }

    @JavascriptInterface
    public void openDaemonPresets(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openDaemonPresets();
    }

    @JavascriptInterface
    public void openLogcatViewer(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openLogcatViewer();
    }

    @JavascriptInterface
    public void openWifiFileShare(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openWifiFileShare();
    }

    @JavascriptInterface
    public void openToolchainManager(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openToolchainManager();
    }

    @JavascriptInterface
    public void openStorageAnalyzer(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openStorageAnalyzer();
    }

    @JavascriptInterface
    public void openConfigBackupRestore(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openConfigBackupRestore();
    }

    @JavascriptInterface
    public void openScreenTweaks(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openScreenTweaks();
    }

    @JavascriptInterface
    public void openNetworkDiagnostics(String token) {
        if (!matchesNativeBridgeToken(token)) return;
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) act.openNetworkDiagnostics();
    }

    @JavascriptInterface
    public boolean isDesktopLayoutModded() {
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        return act == null || com.agy.ui.webview.DesktopModePrefs.isDesktopLayoutModded(act);
    }

    @JavascriptInterface
    public void setDesktopLayoutModded(boolean modded) {
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) {
            act.setDesktopLayoutModded(modded);
        }
    }

    @JavascriptInterface
    public String getAppVersion() {
        return com.agy.BuildConfig.APP_VERSION_NAME;
    }

    // Native-only helpers used while preparing the trusted app document.
    public boolean isEngineReady() {
        return engine.isReady();
    }

    public int getEnginePort() {
        return engine.getPort();
    }

    public String getEngineBaseUrl() {
        return engine.getBaseUrl();
    }

    public String getCsrfToken() {
        return engine.getCsrfToken();
    }

    public String getConfig() {
        return config.get();
    }

    /** Native-only token inserted into the trusted top-level document. */
    public String getBlobBridgeToken() {
        return blobBridgeToken;
    }

    /** Saves a downloaded blob only for scripts holding the top-level document token. */
    @JavascriptInterface
    public void saveBlob(String token, String base64Data, String filename, String mimeType) {
        if (!matchesNativeBridgeToken(token)) {
            return;
        }
        final MainActivity act = activityRef != null ? activityRef.get() : MainActivity.activeActivity;
        if (act != null) {
            com.agy.ui.download.FileDownloader.handleBlobData(
                    act, base64Data, filename, mimeType);
        }
    }

    private boolean matchesNativeBridgeToken(String candidate) {
        if (candidate == null) {
            return false;
        }
        try {
            byte[] expected = blobBridgeToken.getBytes(Charset.forName("UTF-8"));
            byte[] actual = candidate.getBytes(Charset.forName("UTF-8"));
            return MessageDigest.isEqual(expected, actual);
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String createBlobBridgeToken() {
        byte[] random = new byte[32];
        new SecureRandom().nextBytes(random);
        char[] hex = "0123456789abcdef".toCharArray();
        char[] encoded = new char[random.length * 2];
        for (int i = 0; i < random.length; i++) {
            int value = random[i] & 0xff;
            encoded[i * 2] = hex[value >>> 4];
            encoded[i * 2 + 1] = hex[value & 0x0f];
        }
        return new String(encoded);
    }
}
