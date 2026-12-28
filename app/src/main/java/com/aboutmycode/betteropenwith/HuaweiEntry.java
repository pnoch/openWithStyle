package com.aboutmycode.betteropenwith;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.*;
import android.text.InputFilter;
import android.widget.*;

import java.util.*;

enum HuaweiEntry {
    BROWSER("Huawei Browser", "com.huawei.browser.LauncherActivity", 0),
    PREVIEW("Huawei Preview", "com.huawei.HwPreviewCustomSchemeEntryActivity", 1),
    MUSIC(
            "Huawei Music",
            "com.android.mediacenter.ui.player.oneshot.MediaPlaybackActivityStarter",
            2),
    DOCS("HUAWEI Docs", "cn.wps.moffice.documentmanager.PreStartActivity2", 3);

    static final String FRAMEWORK = "com.huawei.featurelayer.featureframework";
    private static final String[] ICON_NAMES = {
        "Browser", "Preview", "Music", "Document", "Play", "Star"
    };
    private static final int[] ICONS = {
        android.R.drawable.ic_menu_compass,
        android.R.drawable.ic_menu_gallery,
        android.R.drawable.ic_media_play,
        android.R.drawable.ic_menu_edit,
        android.R.drawable.ic_menu_slideshow,
        android.R.drawable.btn_star_big_on
    };
    final String title, activity, key;
    private final int initial;

    HuaweiEntry(String title, String activity, int icon) {
        this.title = title;
        this.activity = activity;
        this.initial = icon;
        key = "_ows6." + name();
    }

    String pkg() {
        return this == DOCS ? "com.huawei.docs" : FRAMEWORK;
    }

    static HuaweiEntry find(String key) {
        if (key.startsWith("_ows6."))
            for (HuaweiEntry entry : values()) if (entry.key.equals(key)) return entry;
        return null;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("experiments", 0);
    }

    String label(Context c) {
        return prefs(c).getString(key + ".label", title);
    }

    int icon(Context c) {
        return ICONS[prefs(c).getInt(key + ".icon", initial)];
    }

    int color() {
        switch (this) {
            case BROWSER:
                return 0xff2064c2;
            case PREVIEW:
                return 0xff04766c;
            case MUSIC:
                return 0xffb02d5a;
            default:
                return 0xff6144ac;
        }
    }

    void customize(Surface c, Runnable refresh) {
        LinearLayout form = c.box(false, 16);
        EditText name = new EditText(c);
        name.setSingleLine();
        name.setFilters(new InputFilter[] {new InputFilter.LengthFilter(40)});
        name.setHint("Display name");
        name.setText(label(c));
        form.addView(name);
        Spinner icons = new Spinner(c);
        icons.setAdapter(
                new ArrayAdapter<>(c, android.R.layout.simple_spinner_dropdown_item, ICON_NAMES));
        icons.setSelection(prefs(c).getInt(key + ".icon", initial));
        form.addView(icons);
        new AlertDialog.Builder(c)
                .setTitle(title)
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setNeutralButton(
                        "Reset",
                        (d, i) -> {
                            prefs(c).edit().remove(key + ".label").remove(key + ".icon").apply();
                            refresh.run();
                        })
                .setPositiveButton(
                        "Save",
                        (d, i) -> {
                            String value = name.getText().toString().trim();
                            prefs(c).edit()
                                    .putString(key + ".label", value.isEmpty() ? title : value)
                                    .putInt(key + ".icon", icons.getSelectedItemPosition())
                                    .apply();
                            refresh.run();
                        })
                .show();
    }

    static void settings(Surface c) {
        LinearLayout form = c.box(false, 16);
        CheckBox show = new CheckBox(c);
        show.setText("Show matching Huawei entries");
        show.setChecked(prefs(c).getBoolean("entries", false));
        show.setOnCheckedChangeListener(
                (v, on) -> prefs(c).edit().putBoolean("entries", on).apply());
        form.addView(show);
        form.addView(
                c.text(
                        "Music and Docs are experimental. Hold a selector entry to change its name"
                            + " or icon.",
                        14,
                        c.muted,
                        false));
        c.spaced(form, c.button("Exported activities", v -> report(c)));
        c.spaced(form, c.button("Handler checks", v -> HuaweiChecks.show(c)));
        c.spaced(form, c.button("Forget trusted destinations", v -> DirectHandoff.reset(c)));
        ScrollView scroll = new ScrollView(c);
        scroll.addView(form);
        new AlertDialog.Builder(c)
                .setTitle("Huawei entries")
                .setView(scroll)
                .setPositiveButton("Done", null)
                .show();
    }

    private static void report(Surface c) {
        StringBuilder text =
                new StringBuilder(
                        FRAMEWORK
                                + "\n"
                                + "Exported does not imply accessible or native. No activities"
                                + " launched.\n");
        try {
            int flags = PackageManager.GET_ACTIVITIES | PackageManager.GET_DISABLED_COMPONENTS;
            ActivityInfo[] list = c.getPackageManager().getPackageInfo(FRAMEWORK, flags).activities;
            Set<String> lines = new TreeSet<>();
            if (list != null)
                for (ActivityInfo ai : list)
                    if (ai.exported)
                        lines.add(
                                ai.name
                                        + (ai.enabled ? "" : " · disabled")
                                        + (ai.permission == null
                                                ? ""
                                                : " · requires " + ai.permission));
            text.append("Visible exported activities: ").append(lines.size());
            for (String line : lines) text.append("\n\n").append(line);
        } catch (PackageManager.NameNotFoundException | RuntimeException unavailable) {
            text.append("Package unavailable in this environment.");
        }
        ExperimentsActivity.showReport(c, "FeatureFramework", text);
    }
}
