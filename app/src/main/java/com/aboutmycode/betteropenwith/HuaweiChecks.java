package com.aboutmycode.betteropenwith;

import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.AsyncTask;

import java.util.*;

/** Probe standard Android intents only. Never launch a component based on its name alone. */
final class HuaweiChecks {
    static final String CHOOSER = "com.huawei.HwChooserCustomSchemeEntryActivity";
    static final String SHARE =
            "com.huawei.featurelayer.featureframework.crosslakefusion.share.AncoShareJumpActivity";
    static final String OPEN_LABEL = "Huawei Open With";
    static final String SHARE_LABEL = "Huawei Share";

    static boolean matches(Context c, Intent scoped, String name) {
        try {
            for (ResolveInfo match :
                    c.getPackageManager()
                            .queryIntentActivities(scoped, PackageManager.MATCH_DEFAULT_ONLY)) {
                ActivityInfo ai = match.activityInfo;
                if (ai != null
                        && ai.enabled
                        && ai.exported
                        && ai.applicationInfo.enabled
                        && (ai.permission == null
                                || c.checkCallingOrSelfPermission(ai.permission)
                                        == PackageManager.PERMISSION_GRANTED)
                        && scoped.getPackage().equals(ai.packageName)
                        && name.equals(ai.name)) return true;
            }
        } catch (RuntimeException unavailable) {
            return false;
        }
        return false;
    }

    private static final String AVAILABLE = "enabled, exported";

    private static String status(Context c, String name) {
        try {
            ActivityInfo ai =
                    c.getPackageManager()
                            .getActivityInfo(
                                    new ComponentName(HuaweiEntry.FRAMEWORK, name),
                                    PackageManager.GET_DISABLED_COMPONENTS);
            if (!ai.enabled || !ai.applicationInfo.enabled) return "disabled";
            if (!ai.exported) return "private";
            if (ai.permission != null
                    && c.checkCallingOrSelfPermission(ai.permission)
                            != PackageManager.PERMISSION_GRANTED) return "permission required";
            return AVAILABLE;
        } catch (PackageManager.NameNotFoundException | RuntimeException unavailable) {
            return "unavailable";
        }
    }

    private static String report(Context c) {
        StringBuilder text =
                new StringBuilder(
                                "Synthetic requests only. Matches do not guarantee launch or"
                                        + " playback.\n"
                                        + "Last direct request: ")
                        .append(
                                c.getSharedPreferences("experiments", 0)
                                        .getString("directResult", "No launch recorded"))
                        .append("\n");
        Map<String, Intent> views = new LinkedHashMap<>();
        for (String scheme : new String[] {"https", "http", "rtsp"})
            views.put(
                    scheme,
                    new Intent(
                            Intent.ACTION_VIEW, Uri.parse(scheme + "://example.invalid/sample")));
        for (String scheme : new String[] {"https", "http"}) {
            Uri mp4 = Uri.parse(scheme + "://example.invalid/sample.mp4");
            views.put(scheme + " · .mp4 URL", new Intent(Intent.ACTION_VIEW, mp4));
            views.put(
                    scheme + " · video/mp4",
                    new Intent(Intent.ACTION_VIEW).setDataAndType(mp4, "video/mp4"));
        }
        for (String type :
                new String[] {
                    "application/pdf",
                    "video/mp4",
                    "audio/mpeg",
                    "image/jpeg",
                    "image/png",
                    "image/webp",
                    "text/plain",
                    "application/zip",
                    "audio/flac",
                    "audio/wav",
                    "video/webm",
                    "video/x-matroska",
                    "application/msword",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                }) {
            views.put(
                    "content · " + type,
                    new Intent(Intent.ACTION_VIEW)
                            .setDataAndType(Uri.parse("content://example.invalid/sample"), type));
        }
        for (String name : new String[] {CHOOSER, SHARE, HuaweiEntry.PREVIEW.activity}) {
            String title =
                    CHOOSER.equals(name)
                            ? OPEN_LABEL
                            : SHARE.equals(name) ? SHARE_LABEL : HuaweiEntry.PREVIEW.title;
            String state = status(c, name);
            text.append("\n").append(title).append(" · ").append(state).append("\n");
            if (!state.equals(AVAILABLE)) continue;
            Set<String> results = new LinkedHashSet<>();
            if (CHOOSER.equals(name)
                    && matches(
                            c,
                            Intent.createChooser(views.get("https"), null)
                                    .setPackage(HuaweiEntry.FRAMEWORK),
                            name)) results.add("CHOOSER · wrapped VIEW");
            for (Map.Entry<String, Intent> entry : views.entrySet()) {
                Intent request = new Intent(entry.getValue());
                String mode = "VIEW · " + entry.getKey();
                if (SHARE.equals(name)) {
                    String type = request.getType() == null ? "text/plain" : request.getType();
                    request = new Intent(Intent.ACTION_SEND).setType(type);
                    mode = "SEND · " + type;
                }
                if (matches(c, request.setPackage(HuaweiEntry.FRAMEWORK), name)) results.add(mode);
            }
            if (results.isEmpty()) text.append("No standard matches in these tests\n");
            for (String line : results) text.append(line).append("\n");
        }
        return text.toString();
    }

    static void show(Surface c) {
        new AsyncTask<Void, Void, String>() {
            protected String doInBackground(Void... unused) {
                return report(c.getApplicationContext());
            }

            protected void onPostExecute(String report) {
                if (!c.isFinishing() && !c.isChangingConfigurations())
                    ExperimentsActivity.showReport(c, "Handler checks", new StringBuilder(report));
            }
        }.execute();
    }
}
