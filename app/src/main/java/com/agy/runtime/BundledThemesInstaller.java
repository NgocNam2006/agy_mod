package com.agy.runtime;

import android.content.Context;
import android.content.res.AssetManager;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Unpacks bundled theme plugins (neo-tokyo-cyber, wild-west-frontier) from
 * APK assets into ~/.gemini/config/plugins/ on first boot before core starts.
 */
final class BundledThemesInstaller {

    private static final String TAG = "BundledThemes";
    private static final String ASSET_ROOT = "env/overlay/share/agy-themes";
    private static final String[] THEMES = new String[]{
            "neo-tokyo-cyber",
            "wild-west-frontier"
    };

    private BundledThemesInstaller() {
    }

    static void installIfNeeded(Context context) {
        if (context == null) return;
        File pluginsDir = new File(context.getFilesDir(), ".gemini/config/plugins");
        AssetManager am = context.getAssets();
        for (String theme : THEMES) {
            File targetDir = new File(pluginsDir, theme);
            File manifest = new File(targetDir, "plugin.json");
            if (manifest.isFile()) {
                continue;
            }
            try {
                copyAssetTree(am, ASSET_ROOT + "/" + theme, targetDir);
                Log.i(TAG, "Installed bundled theme plugin: " + theme);
            } catch (Exception e) {
                Log.w(TAG, "Could not install bundled theme " + theme + ": " + e.getMessage());
            }
        }
    }

    private static void copyAssetTree(AssetManager am, String assetPath, File dst) throws IOException {
        String[] children = am.list(assetPath);
        if (children != null && children.length > 0) {
            if (!dst.exists() && !dst.mkdirs()) {
                throw new IOException("mkdirs failed: " + dst);
            }
            for (String child : children) {
                copyAssetTree(am, assetPath + "/" + child, new File(dst, child));
            }
            return;
        }
        File parent = dst.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        try (InputStream in = am.open(assetPath);
             FileOutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) != -1) {
                out.write(buf, 0, r);
            }
        }
    }
}
