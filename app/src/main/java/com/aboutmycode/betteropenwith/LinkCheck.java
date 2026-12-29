package com.aboutmycode.betteropenwith;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.*;
import android.os.Build;
import android.widget.*;

import java.util.List;

/** The package manager owns registration state. Only a requested receipt is saved locally. */
final class LinkCheck {
    private static final String[] NAMES = {
        "General web links", "Video extensions", "Typed video links", "Download links"
    };
    private static final String[] COMPONENTS = {
        SiteHandlerActivity.class.getName(),
        "com.aboutmycode.openwith.app.VideoFileHandlerActivity",
        "com.aboutmycode.openwith.app.VideoStreamHandlerActivity",
        "com.aboutmycode.betteropenwith.DownloadLinkActivity"
    };
    private static final long WINDOW = 300000L;
    private final Surface owner;
    private final PackageManager pm;
    private final Runnable refresh;

    LinkCheck(Surface owner, Runnable refresh) {
        this.owner = owner;
        this.pm = owner.getPackageManager();
        this.refresh = refresh;
    }

    private static SharedPreferences receipt(Context c) {
        return c.getSharedPreferences("linkCheck", 0);
    }

    private static boolean active(SharedPreferences prefs) {
        long remaining = prefs.getLong("until", 0) - System.currentTimeMillis();
        return remaining > 0 && remaining <= WINDOW;
    }

    static void receive(Surface owner, Intent intent) {
        if (!Intent.ACTION_VIEW.equals(intent.getAction())
                || !("http".equalsIgnoreCase(intent.getScheme())
                        || "https".equalsIgnoreCase(intent.getScheme()))) return;
        SharedPreferences prefs = receipt(owner);
        if (!active(prefs)) return;
        String entry = "Other web handler";
        for (int i = 0; i < COMPONENTS.length; i++)
            if (COMPONENTS[i].equals(owner.getComponentName().getClassName())) entry = NAMES[i];
        // Never persist strings from the incoming request, even MIME or category names.
        String result =
                "Received: "
                        + entry
                        + "\nType supplied: "
                        + yes(intent.getType() != null)
                        + " · Browsable: "
                        + yes(intent.hasCategory(Intent.CATEGORY_BROWSABLE))
                        + "\nNon-browser: "
                        + (Build.VERSION.SDK_INT < 30
                                ? "unavailable"
                                : yes(
                                        (intent.getFlags()
                                                        & Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER)
                                                != 0));
        prefs.edit().clear().putString("result", result).apply();
    }

    private static String yes(boolean value) {
        return value ? "yes" : "no";
    }

    private ComponentName component(int i) {
        return new ComponentName(owner, COMPONENTS[i]);
    }

    private boolean enabled(int i) {
        int state = pm.getComponentEnabledSetting(component(i));
        return state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                || state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
    }

    boolean browserEnabled() {
        try {
            return enabled(0);
        } catch (RuntimeException unavailable) {
            return true;
        }
    }

    void controls(LinearLayout body) {
        owner.spaced(body, owner.button("Link handlers", v -> settings()));
        SharedPreferences prefs = receipt(owner);
        boolean hasCheck = prefs.contains("until") || prefs.contains("result");
        String message =
                prefs.getString(
                        "result",
                        active(prefs)
                                ? "Waiting for the next web link (5 minutes)"
                                : hasCheck
                                        ? "Check expired without a web link"
                                        : "Check one incoming web link for 5 minutes. Only the"
                                                + " entry and request flags are saved. No URL or"
                                                + " sender is stored.");
        body.addView(owner.text(message, 14, owner.ink, false));
        owner.spaced(
                body,
                owner.button(
                        hasCheck ? "Clear check" : "Check next link",
                        v -> {
                            SharedPreferences.Editor edit = prefs.edit().clear();
                            if (!hasCheck)
                                edit.putLong("until", System.currentTimeMillis() + WINDOW);
                            edit.apply();
                            refresh.run();
                        }));
    }

    private void settings() {
        LinearLayout body = owner.box(false, 16);
        ScrollView scroll = new ScrollView(owner);
        scroll.addView(body);
        AlertDialog dialog =
                new AlertDialog.Builder(owner)
                        .setTitle("Link handlers")
                        .setView(scroll)
                        .setNegativeButton("Close", null)
                        .create();
        body.addView(
                owner.text(
                        "Changes apply immediately. Disabling general links can remove your default"
                                + " browser choice. Restoring handlers may require selecting the"
                                + " default again.",
                        14,
                        owner.ink,
                        false));
        try {
            for (int i = 0; i < NAMES.length; i++) {
                final int index = i;
                CheckBox box = new CheckBox(owner);
                box.setText(NAMES[i]);
                box.setChecked(enabled(i));
                box.setMinHeight(owner.dp(48));
                box.setOnClickListener(v -> change(dialog, index, box.isChecked()));
                body.addView(box);
            }
        } catch (RuntimeException unavailable) {
            owner.notice("Handler controls unavailable");
            return;
        }
        body.addView(
                owner.text(
                        "Video links only turns off general browsing and enables both video"
                            + " entries. Download links keeps its own setting. Local files and"
                            + " Share stay available.",
                        14,
                        owner.ink,
                        false));
        owner.spaced(body, owner.button("Video links only", v -> change(dialog, -1, false)));
        owner.spaced(body, owner.button("Restore defaults", v -> change(dialog, -1, true)));
        dialog.show();
    }

    private void change(AlertDialog dialog, int index, boolean on) {
        dialog.dismiss();
        try {
            // Enable both media handlers before turning off general browsing.
            for (int i = COMPONENTS.length - 1; i >= 0; i--) {
                if (index >= 0 && i != index) continue;
                if (index < 0 && !on && i == 3) continue;
                boolean wanted = on || (index < 0 && i != 0);
                if (enabled(i) == wanted) continue;
                pm.setComponentEnabledSetting(
                        component(i),
                        wanted
                                ? PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                                : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP);
                if (enabled(i) != wanted) throw new IllegalStateException();
            }
        } catch (RuntimeException denied) {
            owner.notice("Some changes failed. Reopen Link handlers to check.");
        }
        refresh.run();
    }

    void compare(Intent plain, Intent browser, boolean download) {
        String format = download ? "APK" : "MP4";
        StringBuilder report =
                new StringBuilder(
                        "Android query order for a synthetic "
                                + format
                                + ". Launch rules and the sender's"
                                + " visible apps may differ. No link opened.\n");
        if (Build.VERSION.SDK_INT >= 30) {
            Intent telegram =
                    new Intent(browser)
                            .addFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK
                                            | Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER);
            list(
                    report,
                    "Non-browser · Telegram-style",
                    telegram,
                    PackageManager.MATCH_DEFAULT_ONLY);
            list(report, "Non-browser · MATCH_ALL", telegram, PackageManager.MATCH_ALL);
            list(
                    report,
                    "Restricted to Open With Style",
                    new Intent(telegram).setPackage(owner.getPackageName()),
                    PackageManager.MATCH_DEFAULT_ONLY);
            list(
                    report,
                    "Restricted to Better Open With",
                    new Intent(telegram).setPackage("com.aboutmycode.betteropenwith"),
                    PackageManager.MATCH_DEFAULT_ONLY);
        }
        list(report, "Plain link", plain, PackageManager.MATCH_DEFAULT_ONLY);
        list(report, "Browser link", browser, PackageManager.MATCH_DEFAULT_ONLY);
        list(
                report,
                download ? "APK type" : "Video type",
                new Intent(plain)
                        .setDataAndType(
                                plain.getData(), download ? Routing.infer("apk") : "video/mp4"),
                PackageManager.MATCH_DEFAULT_ONLY);
        if (Build.VERSION.SDK_INT >= 23)
            list(report, "Plain link · MATCH_ALL", plain, PackageManager.MATCH_ALL);
        String text = report.toString();
        AlertDialog dialog =
                new AlertDialog.Builder(owner)
                        .setTitle(format + " handlers")
                        .setMessage(text)
                        .setNeutralButton("Copy", null)
                        .setPositiveButton("Close", null)
                        .show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                .setOnClickListener(v -> SystemTools.copyText(owner, format + " handlers", text));
    }

    private void list(StringBuilder report, String title, Intent request, int flags) {
        report.append("\n").append(title).append("\n");
        try {
            List<ResolveInfo> matches =
                    pm.queryIntentActivities(request, flags | PackageManager.GET_RESOLVED_FILTER);
            if (matches.isEmpty()) report.append("No visible matches\n");
            int rank = 0;
            for (ResolveInfo info : matches) {
                ActivityInfo a = info.activityInfo;
                report.append(++rank)
                        .append(". ")
                        .append(a.packageName)
                        .append(" / ")
                        .append(a.name.substring(a.name.lastIndexOf('.') + 1))
                        .append(" · priority ")
                        .append(info.priority)
                        .append(" · match 0x")
                        .append(Integer.toHexString(info.match));
                if (info.filter != null) {
                    if (info.filter.countDataPaths() > 0) report.append(" · path");
                    if (info.filter.countDataTypes() > 0) report.append(" · MIME");
                    if (info.filter.countDataAuthorities() == 0
                            && info.filter.countDataTypes() == 0) report.append(" · general web");
                }
                report.append("\n");
            }
        } catch (RuntimeException unavailable) {
            report.append("Query unavailable\n");
        }
    }
}
