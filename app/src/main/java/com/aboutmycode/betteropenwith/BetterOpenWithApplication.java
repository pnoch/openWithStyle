package com.aboutmycode.betteropenwith;

import android.app.Application;
import android.os.Build;
import android.os.StrictMode;

public class BetterOpenWithApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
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
