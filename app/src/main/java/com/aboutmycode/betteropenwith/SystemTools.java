package com.aboutmycode.betteropenwith;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import android.os.PersistableBundle;
import android.widget.*;

import java.util.*;

/** Manual handoffs only. Never pass caller-supplied extras, components or unrelated grants. */
final class SystemTools {
    private final Surface activity;
    private final Routing item;
    private final Uri uri;
    private final boolean file;
    private final Set<String> packages;

    static boolean enabled(Context context, Intent request) {
        if (!context.getSharedPreferences("experiments", 0).getBoolean("enabled", false)
                || !Intent.ACTION_VIEW.equals(request.getAction())
                || request.getData() == null) return false;
        String scheme = request.getScheme();
        return scheme != null && scheme.matches("https?|rtsps?|rtmp|content");
    }

    SystemTools(Surface activity, Routing item, Set<String> packages) {
        this(activity, item, packages, activity.getIntent().getData());
    }

    private SystemTools(Surface activity, Routing item, Set<String> packages, Uri uri) {
        this.activity = activity;
        this.item = item;
        this.packages = packages;
        this.uri = uri;
        file = "content".equals(uri.getScheme());
    }

    static void demo(Surface activity, String url, String mime) {
        Uri sample = Uri.parse(url);
        SystemTools tools =
                new SystemTools(
                        activity,
                        new Routing(sample.toString(), null, null, null, 7),
                        Collections.emptySet(),
                        sample);
        new AlertDialog.Builder(activity)
                .setTitle(sample.toString())
                .setItems(
                        new String[] {"Open with system", "Share with system"},
                        (d, i) ->
                                tools.choose(
                                        i == 1
                                                ? tools.request(true)
                                                : new Intent(Intent.ACTION_VIEW)
                                                        .setDataAndType(sample, mime)))
                .setNegativeButton("Cancel", null)
                .show();
    }

    static final String[] ACTIONS = {"System browser / open", "System share", "Copy URL"};

    LinearLayout actions(Runnable stopTimer) {
        LinearLayout row = activity.box(true, 0);
        SharedPreferences prefs = activity.getSharedPreferences("experiments", 0);
        boolean web = uri.getScheme().matches("https?");
        for (int i = 0; i < ACTIONS.length; i++) {
            if (!prefs.getBoolean("action:" + i, true) || (file && i == 2)) continue;
            if (row.getChildCount() > 0) row.addView(new Space(activity), activity.dp(6), 1);
            String label = i == 0 ? (web ? "System browser" : "System open") : ACTIONS[i];
            final int index = i;
            activity.grow(
                    row,
                    activity.button(
                            label,
                            v -> {
                                stopTimer.run();
                                if (index == 2) confirmCopy();
                                else if (index == 0 && web)
                                    confirm(
                                            "Send the full link, including any tokens, to the"
                                                + " system? This bypasses app filters. Any matching"
                                                + " link handler may open.",
                                            "Continue",
                                            () ->
                                                    choose(
                                                            new Intent(Intent.ACTION_VIEW, uri)
                                                                    .addCategory(
                                                                            Intent
                                                                                    .CATEGORY_BROWSABLE)));
                                else handoff(index == 1);
                            }));
        }
        return row;
    }

    private void confirmCopy() {
        confirm(
                "Copy the complete link, including any access tokens, to the system clipboard?",
                "Copy",
                this::copy);
    }

    void show() {
        Map<String, Runnable> options = new LinkedHashMap<>();
        options.put("Open with system", () -> handoff(false));
        options.put("Share with system", () -> handoff(true));
        if (!file) {
            options.put("Copy original URL", this::confirmCopy);
            for (Map.Entry<String, String> e : ExperimentsActivity.shortcuts(activity).entrySet()) {
                options.put("App · " + e.getKey(), () -> shortcut(e.getValue()));
            }
        }
        options.put(
                "Compatibility diagnostics",
                () -> ExperimentsActivity.diagnostics(activity, packages));
        options.put(
                "Configure tools",
                () -> activity.startActivity(new Intent(activity, ExperimentsActivity.class)));
        String[] labels = options.keySet().toArray(new String[0]);
        new AlertDialog.Builder(activity)
                .setTitle("System tools · Experimental")
                .setItems(labels, (d, i) -> options.get(labels[i]).run())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void handoff(boolean share) {
        String content = file ? "read access to this file" : "the full link, including any tokens";
        confirm(
                "Give the system "
                        + content
                        + "? This bypasses app filters. A single matching app may open"
                        + " immediately.",
                "Continue",
                () -> choose(request(share)));
    }

    private Intent request(boolean share) {
        Intent out = new Intent(share ? Intent.ACTION_SEND : Intent.ACTION_VIEW);
        if (file) {
            String type = activity.getIntent().getType();
            if (type == null && !item.mime.isEmpty()) type = item.mime;
            if (share) out.setType(type == null ? "*/*" : type).putExtra(Intent.EXTRA_STREAM, uri);
            else out.setDataAndType(uri, type);
            if (Build.VERSION.SDK_INT >= 16) out.setClipData(ClipData.newRawUri("File", uri));
            out.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } else if (share) out.setType("text/plain").putExtra(Intent.EXTRA_TEXT, uri.toString());
        else out.setDataAndType(uri, activity.getIntent().getType());
        return out;
    }

    private void choose(Intent out) {
        out.putExtra(Resolver.MARKER, true);
        Intent chooser = Intent.createChooser(out, "Choose an app");
        try {
            if (Build.VERSION.SDK_INT >= 24) {
                List<ComponentName> excluded = new ArrayList<>();
                for (ResolveInfo info :
                        activity.getPackageManager().queryIntentActivities(out, 0)) {
                    ActivityInfo ai = info.activityInfo;
                    if (Resolver.excluded(activity, ai.packageName))
                        excluded.add(new ComponentName(ai.packageName, ai.name));
                }
                chooser.putExtra(
                        Intent.EXTRA_EXCLUDE_COMPONENTS, excluded.toArray(new ComponentName[0]));
            }
            activity.startActivity(chooser);
        } catch (RuntimeException unavailable) {
            activity.notice("The system couldn't handle this request");
        }
    }

    private void shortcut(String template) {
        if (!Shortcut.valid(template)) {
            activity.notice("Edit this shortcut first");
            return;
        }
        String scheme = Uri.parse(template).getScheme();
        confirm(
                "Send the complete URL using the "
                        + scheme
                        + " scheme? Any app can register it. A single handler may open"
                        + " immediately.",
                "Continue",
                () -> {
                    Uri link = Uri.parse(Shortcut.expand(template, uri.toString()));
                    choose(
                            new Intent(Intent.ACTION_VIEW, link)
                                    .addCategory(Intent.CATEGORY_BROWSABLE));
                });
    }

    private void confirm(String message, String yes, Runnable action) {
        new AlertDialog.Builder(activity)
                .setMessage(message)
                .setPositiveButton(yes, (d, i) -> action.run())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void copy() {
        ClipData clip = ClipData.newPlainText("URL", uri.toString());
        if (Build.VERSION.SDK_INT >= 24) {
            PersistableBundle extras = new PersistableBundle();
            extras.putBoolean("android.content.extra.IS_SENSITIVE", true);
            clip.getDescription().setExtras(extras);
        }
        try {
            ((ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE))
                    .setPrimaryClip(clip);
            activity.notice("URL copied");
        } catch (SecurityException denied) {
            activity.notice("Clipboard unavailable");
        }
    }
}
