package com.aboutmycode.betteropenwith;

import android.app.Application;
import android.os.Build;
import android.os.StrictMode;

public class BetterOpenWithApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // A killed process or an APK switch can leave a private Preview file behind.
        java.io.File[] stale = new java.io.File(getCacheDir(), "preview-video").listFiles();
        if (stale != null) for (java.io.File file : stale) file.delete();
        // Upstream workaround for legacy senders that still supply file:// URIs.
        if (Build.VERSION.SDK_INT >= 24) {
            try {
                StrictMode.class.getMethod("disableDeathOnFileUriExposure").invoke(null);
            } catch (Exception ignored) {
                // Some runtimes block hidden APIs. The chooser handles launch failures.
            }
        }
    }
}
