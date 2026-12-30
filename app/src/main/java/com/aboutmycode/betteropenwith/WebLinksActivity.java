package com.aboutmycode.betteropenwith;

import android.app.role.RoleManager;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.*;

/** Check Android routing without sending a real URL to another application. */
public final class WebLinksActivity extends Surface {
    static Intent sharedLink(Intent incoming) {
        if (!Intent.ACTION_SEND.equals(incoming.getAction())
                || !"text/plain".equals(incoming.getType())
                || incoming.hasExtra(Intent.EXTRA_STREAM)) return null;
        CharSequence text = incoming.getCharSequenceExtra(Intent.EXTRA_TEXT);
        if (text == null) return null;
        String value = text.toString().trim();
        if (!value.startsWith("http://") && !value.startsWith("https://")) return null;
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (Character.isWhitespace(ch)
                    || Character.isSpaceChar(ch)
                    || Character.isISOControl(ch)
                    || ch == '\\') return null;
        }
        Uri uri = Uri.parse(value);
        if (uri.getHost() == null || uri.getHost().isEmpty()) return null;
        return new Intent(Intent.ACTION_VIEW, uri);
    }

    @Override
    protected void onCreate(Bundle state) {
        theme(false);
        super.onCreate(state);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(paper);
        LinearLayout body = box(false, 18);
        centerContent(body, AdaptiveLayout.settingsWidthDp(windowWidthDp()));
        scroll.addView(body);
        body.addView(text("Web links", 24, ink, true));
        boolean held = isBrowser();
        spaced(
                body,
                text(
                        held
                                ? "Default browser: Open With Style"
                                : "Web link lookup: "
                                        + destination(web("https://example.invalid/")),
                        17,
                        accent,
                        true));
        body.addView(
                text(
                        "Choose Open With Style as the default browser to send ordinary web links"
                            + " here. This affects all websites in this Android environment. You"
                            + " can change it back in Default apps.",
                        15,
                        ink,
                        false));
        LinkCheck check = new LinkCheck(this, this::render);
        check.controls(body);
        if (!held && Build.VERSION.SDK_INT >= 29 && check.browserEnabled())
            spaced(body, button("Request browser role", v -> requestBrowser()));
        spaced(body, button("Open default apps", v -> defaults()));
        spaced(body, text("MP4 link check", 19, ink, true));
        Uri sample = Uri.parse("http://192.0.2.33:18080/sample/clip.mp4");
        Intent plain = new Intent(Intent.ACTION_VIEW, sample);
        body.addView(
                text(
                        "No link opened. Android reports these destinations for a sample address"
                                + " with a port and nested path:",
                        14,
                        muted,
                        false));
        body.addView(
                text(
                        "Plain link: "
                                + destination(plain)
                                + "\nBrowser link: "
                                + destination(web(sample.toString()))
                                + "\nVideo type: "
                                + destination(
                                        new Intent(Intent.ACTION_VIEW)
                                                .setDataAndType(sample, "video/mp4")),
                        15,
                        ink,
                        false));
        spaced(
                body,
                button(
                        "Compare handlers",
                        v ->
                                check.compare(
                                        plain,
                                        web(sample.toString()),
                                        "MP4",
                                        "Video type",
                                        "video/mp4")));
        Uri apk =
                Uri.parse(
                        "https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test16/OpenWithStyle-2.0.0-test16.apk");
        spaced(
                body,
                button(
                        "Compare APK handlers",
                        v ->
                                check.compare(
                                        new Intent(Intent.ACTION_VIEW, apk),
                                        web(apk.toString()),
                                        "APK",
                                        "APK type",
                                        Routing.infer("apk"))));
        Uri release =
                Uri.parse("https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test17");
        spaced(
                body,
                button(
                        "Compare GitHub release handlers",
                        v ->
                                check.compare(
                                        new Intent(Intent.ACTION_VIEW, release),
                                        web(release.toString()),
                                        "GitHub release",
                                        "HTML type",
                                        "text/html")));
        spaced(body, text("If links still skip the selector", 18, ink, true));
        body.addView(
                text(
                        "In Telegram, use the system default browser instead of a specific app or"
                            + " the in-app browser. Check saved defaults for the app that opens."
                            + " Apps that target another package directly can bypass this"
                            + " setting.\n\n"
                            + "Alternatively, share just the link to Open With Style. Shared links"
                            + " always wait for your choice.",
                        15,
                        ink,
                        false));
        spaced(body, button("Done", v -> finish()));
        setContentView(scroll);
    }

    private Intent web(String url) {
        return new Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addCategory(Intent.CATEGORY_BROWSABLE)
                .addCategory(Intent.CATEGORY_DEFAULT);
    }

    private String destination(Intent query) {
        try {
            PackageManager pm = getPackageManager();
            ResolveInfo result = pm.resolveActivity(query, PackageManager.MATCH_DEFAULT_ONLY);
            if (result == null || result.activityInfo == null) return "No visible handler";
            ActivityInfo info = result.activityInfo;
            if ("android".equals(info.packageName)) return "System chooser";
            if (getPackageName().equals(info.packageName)) return "Open With Style";
            return info.applicationInfo.loadLabel(pm).toString();
        } catch (RuntimeException unavailable) {
            return "Unavailable";
        }
    }

    private boolean isBrowser() {
        if (Build.VERSION.SDK_INT < 29) return false;
        try {
            RoleManager roles = getSystemService(RoleManager.class);
            return roles != null
                    && roles.isRoleAvailable(RoleManager.ROLE_BROWSER)
                    && roles.isRoleHeld(RoleManager.ROLE_BROWSER);
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    private void requestBrowser() {
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                RoleManager roles = getSystemService(RoleManager.class);
                if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_BROWSER)) {
                    startActivityForResult(
                            roles.createRequestRoleIntent(RoleManager.ROLE_BROWSER), 1);
                    return;
                }
            } catch (RuntimeException unavailable) {
                /* Try settings below. */
            }
        }
        defaults();
    }

    private void defaults() {
        try {
            startActivity(
                    new Intent(
                            Build.VERSION.SDK_INT >= 24
                                    ? Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS
                                    : Settings.ACTION_APPLICATION_SETTINGS));
        } catch (RuntimeException unavailable) {
            notice("Open Default apps in your Android environment's settings");
        }
    }
}
