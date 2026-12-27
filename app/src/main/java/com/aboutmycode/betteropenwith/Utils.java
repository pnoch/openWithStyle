package com.aboutmycode.betteropenwith;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;

import java.util.ArrayList;
import java.util.List;

final class Utils {
    /** Retain the three browser dispatcher exclusions from Better Open With. */
    static List<ResolveInfo> resolveIntent(PackageManager pm, Intent intent) {
        List<ResolveInfo> result = new ArrayList<>();
        int flags = Build.VERSION.SDK_INT >= 23 ? PackageManager.MATCH_ALL : 0;
        for (ResolveInfo info : pm.queryIntentActivities(intent, flags)) {
            String name = info.activityInfo.name;
            if (name.equalsIgnoreCase("com.google.android.apps.chrome.VrIntentDispatcher")
                    || name.equalsIgnoreCase("com.opera.browser.leanplum.LeanplumCatchActivity")
                    || name.equalsIgnoreCase(
                            "com.opera.browser.beta.leanplum.LeanplumCatchActivity")) continue;
            result.add(info);
        }
        return result;
    }
}
