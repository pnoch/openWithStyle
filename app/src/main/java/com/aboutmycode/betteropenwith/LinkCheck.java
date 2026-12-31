package com.aboutmycode.betteropenwith;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import android.widget.*;

import java.util.List;

/** The package manager owns registration state. Only a requested receipt is saved locally. */
final class LinkCheck {
    private static final int GENERAL = 0, EMUI = 5, HTML = 6;
    private static final int OPTIONAL_START = EMUI;
    private static final String[] NAMES = {
        "General web links",
        "Video extensions",
        "Typed video links",
        "Download links",
        "GitHub release pages",
        "EMUI compatibility",
        "HTML pages"
    };
    private static final String[] COMPONENTS = {
        SiteHandlerActivity.class.getName(),
        "com.aboutmycode.openwith.app.VideoFileHandlerActivity",
        "com.aboutmycode.openwith.app.VideoStreamHandlerActivity",
        "com.aboutmycode.betteropenwith.DownloadLinkActivity",
        "com.aboutmycode.betteropenwith.GitHubReleaseActivity",
        "com.aboutmycode.betteropenwith.PlainWebActivity",
        "com.aboutmycode.betteropenwith.HtmlPageActivity"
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
        return (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && i < OPTIONAL_START)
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
        try {
            if (enabled(EMUI) && enabled(HTML)) {
                body.addView(
                        owner.text(
                                "EMUI compatibility and HTML pages can show duplicate entries for"
                                    + " the same page. Use the EMUI preset under Link handlers →"
                                    + " EMUI and LAN to keep one of these handlers.",
                                15,
                                owner.accent,
                                true));
            }
        } catch (RuntimeException unavailable) {
            body.addView(
                    owner.text(
                            "Could not check for overlapping handlers.", 14, owner.muted, false));
        }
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
            for (int i = 0; i < OPTIONAL_START; i++) toggle(body, dialog, i);
        } catch (RuntimeException unavailable) {
            owner.notice("Handler controls unavailable");
            return;
        }
        owner.spaced(
                body,
                owner.button(
                        "EMUI and LAN",
                        v -> {
                            dialog.dismiss();
                            compatibility();
                        }));
        body.addView(
                owner.text(
                        "Video links only disables general, EMUI and HTML handlers and enables both"
                                + " video entries. Download and GitHub switches stay unchanged.",
                        14,
                        owner.ink,
                        false));
        owner.spaced(body, owner.button("Video links only", v -> change(dialog, -1, false)));
        owner.spaced(body, owner.button("Restore defaults", v -> change(dialog, -1, true)));
        dialog.show();
    }

    private void toggle(LinearLayout body, AlertDialog dialog, int index) {
        CheckBox box = new CheckBox(owner);
        box.setText(NAMES[index]);
        box.setChecked(enabled(index));
        box.setMinHeight(owner.dp(48));
        box.setOnClickListener(v -> change(dialog, index, box.isChecked()));
        body.addView(box);
    }

    private static SharedPreferences lanPrefs(Context c) {
        return c.getSharedPreferences("localWebOptions", 0);
    }

    static boolean askForLanPage(Context c, Routing item) {
        return item.scope == 1
                && item.group.equals("Links")
                && lanPrefs(c).getBoolean("ask", false);
    }

    private void compatibility() {
        LinearLayout body = owner.box(false, 16);
        ScrollView scroll = new ScrollView(owner);
        scroll.addView(body);
        AlertDialog dialog =
                new AlertDialog.Builder(owner)
                        .setTitle("EMUI and LAN")
                        .setView(scroll)
                        .setNegativeButton("Close", null)
                        .create();
        body.addView(
                owner.text(
                        "The EMUI preset turns on General web links and EMUI compatibility for all"
                            + " HTTP/HTTPS sites. It turns off HTML pages to avoid a second entry"
                            + " for .html and .htm links. Other settings stay unchanged.",
                        14,
                        owner.ink,
                        false));
        owner.spaced(
                body,
                owner.button(
                        "Apply EMUI preset",
                        v -> {
                            dialog.dismiss();
                            try {
                                setEnabled(EMUI, true);
                                setEnabled(GENERAL, true);
                                setEnabled(HTML, false);
                                owner.notice("EMUI preset applied");
                            } catch (RuntimeException denied) {
                                owner.notice("Some changes failed. Reopen Link handlers to check.");
                            }
                            refresh.run();
                        }));
        try {
            for (int i = OPTIONAL_START; i < NAMES.length; i++) toggle(body, dialog, i);
        } catch (RuntimeException unavailable) {
            owner.notice("Handler controls unavailable");
        }
        CheckBox lan = new CheckBox(owner);
        lan.setText("Always ask for LAN pages");
        lan.setMinHeight(owner.dp(48));
        lan.setChecked(lanPrefs(owner).getBoolean("ask", false));
        lan.setOnClickListener(
                v -> {
                    lanPrefs(owner).edit().putBoolean("ask", lan.isChecked()).apply();
                    dialog.dismiss();
                });
        body.addView(lan);
        body.addView(
                owner.text(
                        "Pauses automatic opening for local pages in Links, including private IPs"
                            + " on any port. Applies only after Android sends a link here. Android"
                            + " cannot register private IP ranges alone.",
                        14,
                        owner.ink,
                        false));
        owner.spaced(
                body,
                owner.button(
                        "Compare web pages",
                        v -> {
                            dialog.dismiss();
                            comparePages();
                        }));
        dialog.show();
    }

    private void comparePages() {
        StringBuilder report =
                new StringBuilder(
                        "Synthetic web requests. No page opened. Android and the sending app may"
                                + " filter the chooser differently.\n");
        for (String path : new String[] {"play.html#full", "watch"}) {
            String name = path.equals("watch") ? "Extensionless" : "HTML page";
            Intent plain =
                    new Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("http://172.20.0.9:18080/sample/" + path));
            Intent browser = new Intent(plain).addCategory(Intent.CATEGORY_BROWSABLE);
            list(report, name + " · plain", plain, PackageManager.MATCH_DEFAULT_ONLY);
            list(report, name + " · browsable", browser, PackageManager.MATCH_DEFAULT_ONLY);
            list(
                    report,
                    name + " · restricted to Open With Style",
                    new Intent(plain).setPackage(owner.getPackageName()),
                    PackageManager.MATCH_DEFAULT_ONLY);
        }
        showReport("Web page", report.toString());
    }

    private void setEnabled(int index, boolean wanted) {
        if (enabled(index) == wanted) return;
        int state = PackageManager.COMPONENT_ENABLED_STATE_DEFAULT;
        if (wanted != (index < OPTIONAL_START)) {
            state =
                    wanted
                            ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                            : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
        }
        pm.setComponentEnabledSetting(component(index), state, PackageManager.DONT_KILL_APP);
        if (enabled(index) != wanted) throw new IllegalStateException();
    }

    private void change(AlertDialog dialog, int index, boolean on) {
        dialog.dismiss();
        try {
            // Enable both media handlers before turning off general browsing.
            for (int i = COMPONENTS.length - 1; i >= 0; i--) {
                if (index >= 0 && i != index) continue;
                if (index < 0 && !on && i > 2 && i < OPTIONAL_START) continue;
                boolean byDefault = i < OPTIONAL_START;
                boolean wanted = index >= 0 ? on : byDefault && (on || i != 0);
                setEnabled(i, wanted);
            }
            if (index < 0 && on) lanPrefs(owner).edit().remove("ask").apply();
        } catch (RuntimeException denied) {
            owner.notice("Some changes failed. Reopen Link handlers to check.");
        }
        refresh.run();
    }

    void compare(Intent plain, Intent browser, String format, String typeLabel, String mime) {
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
                typeLabel,
                new Intent(plain).setDataAndType(plain.getData(), mime),
                PackageManager.MATCH_DEFAULT_ONLY);
        if (Build.VERSION.SDK_INT >= 23)
            list(report, "Plain link · MATCH_ALL", plain, PackageManager.MATCH_ALL);
        showReport(format, report.toString());
    }

    private void showReport(String format, String text) {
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
