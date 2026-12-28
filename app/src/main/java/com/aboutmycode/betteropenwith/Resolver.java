package com.aboutmycode.betteropenwith;

import android.content.*;
import android.content.pm.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.util.*;

final class Resolver {
    static final String MARKER = "org.openwithstyle.selector.forwarded";
    private final Context context;
    private final Intent original;
    final Map<String, Target> targets = new LinkedHashMap<>();
    private final Set<String> typed = new HashSet<>();

    boolean matchesType(String key) {
        HuaweiEntry entry = HuaweiEntry.find(key);
        return typed.contains(entry == null ? key : entry.pkg());
    }

    static final class Target {
        final ActivityInfo info;
        final String label, type;

        Target(ResolveInfo ri, PackageManager pm, String type) {
            info = ri.activityInfo;
            label = info.applicationInfo.loadLabel(pm).toString();
            this.type = type;
        }
    }

    Resolver(Context context, Intent incoming) {
        this.context = context;
        original = new Intent(incoming);
        original.setComponent(null).setPackage(null);
        original.setSelector(null);
        original.setFlags(original.getFlags() & ~Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
    }

    static boolean excluded(Context c, String pkg) {
        return pkg.equals(c.getPackageName())
                || pkg.equals("org.openwithstyle.selector")
                || pkg.equals("app.openwithstyle.selector")
                || pkg.equals("com.aboutmycode.betteropenwith");
    }

    private String displayName(Uri data) {
        if (data == null || !"content".equals(data.getScheme())) return null;
        Cursor cursor = null;
        try {
            cursor =
                    context.getContentResolver()
                            .query(
                                    data,
                                    new String[] {OpenableColumns.DISPLAY_NAME},
                                    null,
                                    null,
                                    null);
            if (cursor != null && cursor.moveToFirst()) return cursor.getString(0);
        } catch (RuntimeException ignored) {
            // Virtual providers need not implement a display name.
        } finally {
            if (cursor != null) cursor.close();
        }
        return null;
    }

    Routing discover(int alias, String caller) {
        Uri data = original.getData();
        String type = original.getType();
        if (type == null && data != null && "content".equals(data.getScheme())) {
            try {
                type = context.getContentResolver().getType(data);
            } catch (RuntimeException ignored) {
            }
        }
        Routing item =
                new Routing(original.getDataString(), type, displayName(data), caller, alias);
        probe(data, original.getType(), false);
        if (Intent.ACTION_VIEW.equals(original.getAction()) && data != null) {
            if (!item.mime.isEmpty() && !item.mime.equals(original.getType()))
                probe(data, item.mime, true);
            if ("m3u8".equals(item.ext)) probe(data, "application/x-mpegURL", true);
            if ("Video".equals(item.group)) probe(data, "video/*", true);
            if ("Audio".equals(item.group)) probe(data, "audio/*", true);
            if (original.getType() != null
                    && ("http".equals(data.getScheme()) || "https".equals(data.getScheme())))
                probe(data, null, true);
            if (targets.isEmpty() && data.getScheme() != null)
                probe(new Uri.Builder().scheme(data.getScheme()).build(), null, false);
        }
        return item;
    }

    private void probe(Uri data, String type, boolean adapt) {
        Intent query = new Intent(original.getAction()).setDataAndType(data, type);
        PackageManager pm = context.getPackageManager();
        for (ResolveInfo ri : Utils.resolveIntent(pm, query)) {
            ActivityInfo ai = ri.activityInfo;
            if (!ai.exported || !ai.enabled || excluded(context, ai.packageName)) continue;
            if (ai.permission != null
                    && context.checkCallingOrSelfPermission(ai.permission)
                            != PackageManager.PERMISSION_GRANTED) continue;
            if (type != null && !type.equals("*/*") && !type.equals("application/octet-stream"))
                typed.add(ai.packageName);
            if (!targets.containsKey(ai.packageName))
                targets.put(ai.packageName, new Target(ri, pm, adapt ? type : original.getType()));
        }
    }

    static final String[] MODES = {
        "Automatic", "Original", "URL only", "Video stream", "Audio stream"
    };

    boolean webLink() {
        return Intent.ACTION_VIEW.equals(original.getAction())
                && ("http".equalsIgnoreCase(original.getScheme())
                        || "https".equalsIgnoreCase(original.getScheme()));
    }

    boolean launch(Target app, int mode, Routing item) {
        Intent out = new Intent(original);
        String type = app.type;
        if (webLink() && mode != 0) {
            if (mode == 1) type = original.getType();
            else if (mode == 2) type = null;
            else {
                String family = mode == 3 ? "video/" : "audio/";
                type = item.mime.startsWith(family) ? item.mime : family + "*";
            }
        }
        if (!android.text.TextUtils.equals(out.getType(), type))
            out.setDataAndType(original.getData(), type);
        out.addFlags(Intent.FLAG_ACTIVITY_FORWARD_RESULT | Intent.FLAG_ACTIVITY_PREVIOUS_IS_TOP);
        out.putExtra(MARKER, true);
        out.setComponent(new ComponentName(app.info.packageName, app.info.name));
        try {
            try {
                context.startActivity(out);
            } catch (SecurityException denied) {
                out.setComponent(null).setPackage(app.info.packageName);
                context.startActivity(out);
            }
            return true;
        } catch (RuntimeException unavailable) {
            return false;
        }
    }
}
