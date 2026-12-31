package com.aboutmycode.betteropenwith;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;

import org.json.*;

import java.util.*;

public class HandlerListActivity extends Surface {
    private Choices choices;
    private String group;
    private LinearLayout body;
    private int page;
    private ScrollView sidebar, detail;
    private int sidebarY;
    private JSONObject deletedRule;
    private int deletedIndex = -1;

    @Override
    protected void onActivityResult(int request, int result, android.content.Intent data) {
        super.onActivityResult(request, result, data);
        if (result == RESULT_OK && data != null)
            new SettingsBackup(this).handle(request, data.getData());
    }

    @Override
    protected void onCreate(Bundle state) {
        theme(false);
        super.onCreate(state);
        if (state != null) sidebarY = state.getInt("sidebarY");
        group = state == null ? getIntent().getStringExtra("group") : state.getString("group");
        if (!Arrays.asList(Routing.TYPES).contains(group)) group = "Video";
        choices = new Choices(this, group);
        if (state != null && state.containsKey("deletedRule")) {
            try {
                deletedRule = new JSONObject(state.getString("deletedRule"));
                deletedIndex = state.getInt("deletedIndex", -1);
            } catch (JSONException invalid) {
                deletedRule = null;
            }
        }
        if (this instanceof QuickRuleActivity) editor(-1);
        else if (state != null && state.getInt("page") == 1) rules();
        else if (state != null && state.getInt("page") == 3) appearance();
        else if (state != null && state.getInt("page") == 4) stylePage();
        else if (state != null && state.getInt("page") == 5) quickAccess();
        else if (state != null && state.getInt("page") == 6) panelSettings();
        else if (state != null && state.getInt("page") == 7) panelAppearance();
        else if (state != null && state.getInt("page") == 8) usageHistory();
        else home();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putString("group", group);
        state.putInt("page", page);
        state.putInt("sidebarY", sidebar == null ? sidebarY : sidebar.getScrollY());
        if (deletedRule != null) {
            state.putString("deletedRule", deletedRule.toString());
            state.putInt("deletedIndex", deletedIndex);
        }
        super.onSaveInstanceState(state);
    }

    @Override
    public void onBackPressed() {
        if (this instanceof QuickRuleActivity) finish();
        else if (page == 2) rules();
        else if (page == 7) stylePage();
        else if (page == 4 || page == 6) appearance();
        else if (page == 1 || page == 3 || page == 5 || page == 8) home();
        else super.onBackPressed();
    }

    private void screen(int number, String title) {
        int scrollY = detail != null && page == number ? detail.getScrollY() : 0;
        if (sidebar != null) sidebarY = sidebar.getScrollY();
        page = number;
        ScrollView scroll = new ScrollView(this);
        detail = scroll;
        scroll.setBackgroundColor(paper);
        body = box(false, 18);
        scroll.addView(body);
        // Keep the standalone rule editor and tester free of navigation that discards input.
        int width = number == 2 ? 0 : AdaptiveLayout.settingsSidebarDp(windowWidthDp());
        if (width == 0) {
            sidebar = null;
            centerContent(body, AdaptiveLayout.settingsWidthDp(windowWidthDp()));
            setContentView(scroll);
        } else {
            LinearLayout panes = box(true, 0);
            sidebar = navigation();
            panes.addView(sidebar, dp(width), -1);
            int pad =
                    Math.max(
                            dp(20),
                            dp(windowWidthDp() - width - AdaptiveLayout.SETTINGS_MAX_DP) / 2);
            body.setPadding(pad, dp(22), pad, dp(36));
            panes.addView(scroll, new LinearLayout.LayoutParams(0, -1, 1));
            setContentView(panes);
            if (scrollY > 0) scroll.post(() -> scroll.scrollTo(0, scrollY));
        }
        LinearLayout header = box(true, 0);
        if (number == 0 && sidebar == null) {
            ImageView logo = new ImageView(this);
            logo.setImageResource(R.drawable.ic_launcher);
            header.addView(logo, dp(40), dp(40));
        }
        if (number != 0 && sidebar == null) header.addView(button("Back", v -> onBackPressed()));
        grow(header, text(number == 0 && sidebar != null ? "General" : title, 26, ink, true));
        if (number == 0) header.addView(quietButton("Search settings", v -> searchSettings()));
        body.addView(header);
    }

    private ScrollView navigation() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(tile);
        LinearLayout menu = box(false, 12);
        scroll.addView(menu);
        spaced(menu, text("Open With Style", 20, ink, true));
        nav(menu, "General", 0, this::home);
        spaced(menu, text(group, 14, muted, true));
        nav(menu, "Appearance", 4, this::stylePage);
        nav(menu, "App layout", 3, this::appearance);
        nav(menu, "Quick access", 5, this::quickAccess);
        nav(menu, "Routing rules", 1, this::rules);
        spaced(menu, text("Tools", 14, muted, true));
        nav(menu, "HarmonyOS", -1, this::harmonyTools);
        nav(menu, "Backup", -1, () -> new SettingsBackup(this).menu());
        scroll.post(() -> scroll.scrollTo(0, sidebarY));
        return scroll;
    }

    private void nav(LinearLayout menu, String label, int destination, Runnable open) {
        boolean active =
                page == destination
                        || (page == 6 && destination == 3)
                        || (page == 7 && destination == 4);
        TextView item = text(label, 16, active ? accent : ink, active);
        item.setMinHeight(dp(48));
        item.setPadding(dp(14), dp(8), dp(14), dp(8));
        item.setSelected(active);
        touch(item, active ? tint : tile);
        item.setFocusable(true);
        item.setOnClickListener(v -> open.run());
        spaced(menu, item);
    }

    private void harmonyTools() {
        startActivity(new Intent(this, ExperimentsActivity.class));
    }

    private void hint(String message) {
        body.addView(text(message, 14, muted, false));
    }

    private void row(String label, String value, Runnable action) {
        LinearLayout row = box(true, 6);
        row.setTag(label);
        row.setContentDescription(label + ", " + value);
        touch(row, tile);
        grow(row, text(label, 16, ink, true));
        TextView detail = text(value, 14, accent, false);
        detail.setMaxWidth(dp(156));
        row.addView(detail);
        row.setMinimumHeight(dp(54));
        row.setFocusable(true);
        row.setOnClickListener(v -> action.run());
        spaced(body, row);
    }

    private void pick(String title, String[] labels, int selected, String key) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setSingleChoiceItems(
                        labels,
                        selected,
                        (d, n) -> {
                            choices.prefs.edit().putInt(key, n).apply();
                            d.dismiss();
                            if (key.equals("theme")) recreate();
                            else if (page == 6) panelSettings();
                            else if (page == 7) panelAppearance();
                            else if (page == 4) stylePage();
                            else if (page == 3) appearance();
                            else home();
                        })
                .show();
    }

    private String currentLayout() {
        if (!choices.separateWide()) return "Shared layout";
        return choices.wideWindow ? "Wide layout" : "Phone layout";
    }

    private void panelSettings() {
        screen(6, "Panel · " + group);
        spaced(body, text(currentLayout(), 18, accent, true));
        row(
                "Separate wide layout",
                choices.separateWide() ? "On" : "Off",
                () -> {
                    choices.setSeparateWide(!choices.separateWide());
                    choices = new Choices(this, group);
                    panelSettings();
                });
        hint(
                "At 600 dp or wider, use a separate layout for this type. The first time, it copies"
                    + " your current layout. Turn it off to share the phone layout again. Your wide"
                    + " settings are kept.");
        setting("Panel width", "width", Choices.WIDTHS);
        setting("Panel position", "position", Choices.POSITIONS);
        setting("Tile spacing", "spacing", Choices.SPACING);
        hint(
                "Automatic adapts to the window. Percentage widths keep at least 360 dp where"
                        + " possible. Preview privacy, apps and routing stay shared.");
    }

    private void appearance() {
        screen(3, "Layout · " + group);
        if (sidebar != null) body.addView(new SelectorStyle(this, choices, false).sample(choices));
        row("Panel and screens", currentLayout(), this::panelSettings);
        row(
                "Layout",
                choices.grid() ? "Grid" : "List",
                () -> {
                    choices.switchLayout();
                    appearance();
                });
        setting("Icon size", "size", Choices.SIZES);
        setting("Grid columns", "columns", Choices.COLUMNS);
        setting("Sheet height", "height", Choices.HEIGHTS);
        setting("Preview", "preview", Choices.PREVIEWS);
        layoutToggle("Compact mode", "compact");
        layoutToggle("Favorites row", "favoritesRow");
        if (sidebar == null) row("Selector style", "Live preview", this::stylePage);
        layoutToggle("Expandable selector", "expandable");
        layoutToggle("Recent apps row", "recentRow");
        hint(
                "Columns adapt to fit narrow windows. Host and path can reveal private server"
                        + " details.");
    }

    private void panelAppearance() {
        screen(7, "Panel and labels · " + group);
        body.addView(new SelectorStyle(this, choices, false).sample(choices));
        hint(currentLayout() + " · Sample background shows the dimming effect.");
        setting("Corner radius", "radius", Choices.RADII);
        setting("Panel opacity", "opacity", Choices.OPACITY);
        setting("Background dimming", "dimming", Choices.DIMMING);
        layoutToggle("Icon-only grid", "iconGrid");
        setting("Label size", "labelSize", Choices.SIZES);
        setting("Maximum lines", "labelLines", Choices.LINES);
        spaced(
                body,
                button(
                        "Reset appearance",
                        v ->
                                new AlertDialog.Builder(this)
                                        .setTitle("Reset panel and labels?")
                                        .setMessage(
                                                "Reset these six controls for "
                                                        + group
                                                        + " · "
                                                        + currentLayout()
                                                        + ". Your theme, icons and other settings"
                                                        + " stay unchanged.")
                                        .setNegativeButton("Cancel", null)
                                        .setPositiveButton(
                                                "Reset",
                                                (d, i) -> {
                                                    choices.resetAppearance();
                                                    panelAppearance();
                                                })
                                        .show()));
        hint(
                "Hold an Android app in the selector to change its icon. Edit apps shows grid"
                        + " labels even in icon-only mode.");
    }

    private void stylePage() {
        screen(4, "Style · " + group);
        body.addView(new SelectorStyle(this, choices, false).sample(choices));
        if (sidebar != null) themeRow();
        row("Panel and labels", currentLayout(), this::panelAppearance);
        String color = choices.prefs.getString("accent", "");
        row("Accent color", color.isEmpty() ? "Theme default" : "#" + color, this::accentPicker);
        setting("Tile height", "tileHeight", new String[] {"Short", "Standard", "Tall"});
        setting("Tile spacing", "spacing", Choices.SPACING);
        layoutToggle("Transparent tiles", "clearTiles");
        layoutToggle("Compact controls", "slim");
        layoutToggle("Icon-only favorites", "iconFavorites");
        hint(
                "Accent color applies to all types. Icon-only favorites turns on the favorites row."
                        + " Sample apps are for preview only.");
    }

    private void accentPicker() {
        String[] colors = {"", "007B72", "1475EE", "8146D6", "DA365B", "DF7214"};
        new AlertDialog.Builder(this)
                .setTitle("Accent color · all types")
                .setItems(
                        new String[] {
                            "Theme default",
                            "Teal",
                            "Blue",
                            "Violet",
                            "Rose",
                            "Orange",
                            "Custom hex color"
                        },
                        (d, i) -> {
                            if (i < colors.length) {
                                saveAccent(colors[i]);
                                return;
                            }
                            EditText field = new EditText(this);
                            field.setHint("#RRGGBB");
                            field.setSingleLine();
                            field.setText(choices.prefs.getString("accent", ""));
                            field.selectAll();
                            new AlertDialog.Builder(this)
                                    .setTitle("Custom accent")
                                    .setMessage("Text brightness adjusts for contrast.")
                                    .setView(field)
                                    .setNegativeButton("Cancel", null)
                                    .setPositiveButton(
                                            "Apply",
                                            (dialog, n) -> {
                                                String color = value(field).replaceFirst("^#", "");
                                                if (color.matches("[0-9a-fA-F]{6}"))
                                                    saveAccent(color);
                                                else notice("Use six hexadecimal digits");
                                            })
                                    .show();
                        })
                .show();
    }

    private void saveAccent(String color) {
        if (color.isEmpty()) choices.prefs.edit().remove("accent").apply();
        else choices.prefs.edit().putString("accent", color).apply();
        recreate();
    }

    private void layoutToggle(String title, String key) {
        row(
                title,
                choices.flag(key) ? "On" : "Off",
                () -> {
                    choices.toggle(key);
                    if (key.equals("iconFavorites")
                            && choices.flag(key)
                            && !choices.flag("favoritesRow")) choices.toggle("favoritesRow");
                    if (key.equals("favoritesRow")
                            && !choices.flag(key)
                            && choices.flag("iconFavorites")) choices.toggle("iconFavorites");
                    if (page == 7) panelAppearance();
                    else if (page == 4) stylePage();
                    else appearance();
                });
    }

    private void setting(String label, String key, String[] labels) {
        int index = choices.setting(key);
        row(label, labels[index], () -> pick(label, labels, index, choices.layoutKey(key)));
    }

    private void openCopiedLink() {
        try {
            ClipboardManager manager = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            ClipData clip = manager.getPrimaryClip();
            if (clip != null && clip.getItemCount() == 1) {
                CharSequence text = clip.getItemAt(0).getText();
                Intent send =
                        new Intent(Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, text == null ? "" : text.toString());
                if (WebLinksActivity.sharedLink(send) != null) {
                    startActivity(
                            send.setClassName(
                                    this, "com.aboutmycode.betteropenwith.SharedLinkActivity"));
                    return;
                }
            }
        } catch (RuntimeException unavailable) {
            notice("Cannot open the clipboard right now");
            return;
        }
        notice("Copy a single HTTP or HTTPS link first");
    }

    private void searchSettings() {
        SettingsSearch search = new SettingsSearch(this);
        search.add(
                this::resetType,
                "Reset current type",
                "Reset layout and appearance",
                "Reset app choices and routing");
        search.add(
                this::usageHistory,
                "Usage history",
                "Clear usage counts",
                "Clear suggested history");
        search.add(
                this::panelAppearance,
                "Panel and labels",
                "Corner radius",
                "Panel opacity",
                "Background dimming",
                "Icon-only grid",
                "Label size",
                "Maximum lines",
                "Reset appearance",
                "Custom icon");
        search.add(
                this::home,
                "Content type",
                "Theme",
                "Sort",
                "Opening",
                "Auto-open delay",
                "Hidden apps",
                "Open copied link");
        search.add(
                this::appearance,
                "Layout",
                "Icon size",
                "Grid columns",
                "Sheet height",
                "Preview",
                "Compact mode",
                "Favorites row",
                "Expandable selector",
                "Recent apps row");
        search.add(
                this::panelSettings,
                "Panel and screens",
                "Separate wide layout",
                "Panel width",
                "Panel position",
                "Tile spacing");
        search.add(
                this::stylePage,
                "Selector style",
                "Accent color",
                "Tile height",
                "Transparent tiles",
                "Compact controls",
                "Icon-only favorites");
        search.add(
                this::quickAccess,
                "Quick access",
                "Suggested apps",
                "Download shortcut",
                "Browser shortcut",
                "App groups",
                "Website preferences");
        search.add(
                () -> {
                    group = "Links";
                    choices = new Choices(this, group);
                    quickAccess();
                },
                "Focus web links");
        search.add(
                this::rules,
                "Routing rules",
                "Add rule",
                "Test rules",
                "Import rule",
                "Copy saved rule");
        search.add(
                this::harmonyTools, "HarmonyOS integration", "Huawei Preview", "Selector actions");
        search.add(
                () -> startActivity(new Intent(this, WebLinksActivity.class)),
                "Web links",
                "Link handlers",
                "Default browser",
                "EMUI and LAN");
        search.add(() -> new SettingsBackup(this).menu(), "Settings backup · Import / export");
        search.show(
                label -> {
                    View row = body.findViewWithTag(label);
                    if (row != null)
                        detail.post(() -> detail.scrollTo(0, Math.max(0, row.getTop() - dp(16))));
                });
    }

    private void themeRow() {
        String[] themes = Choices.THEMES;
        int mode = choices.prefs.getInt("theme", 0);
        row("Theme", themes[mode], () -> pick("Theme", themes, mode, "theme"));
    }

    private void home() {
        screen(0, getTitle().toString());
        row(
                "Web links",
                "Check defaults",
                () -> startActivity(new android.content.Intent(this, WebLinksActivity.class)));
        if (sidebar == null) row("Routing rules", choices.rules.size() + " saved", this::rules);
        row("Open copied link", "Choose app", this::openCopiedLink);
        themeRow();
        spaced(body, text("Content preferences", 18, accent, true));
        row(
                "Content type",
                group,
                () -> {
                    String[] types =
                            new TreeSet<>(Arrays.asList(Routing.TYPES)).toArray(new String[0]);
                    new AlertDialog.Builder(this)
                            .setTitle("Content type")
                            .setItems(
                                    types,
                                    (d, i) -> {
                                        group = types[i];
                                        choices = new Choices(this, group);
                                        home();
                                    })
                            .show();
                });
        row("Reset current type", group, this::resetType);
        if (sidebar == null) {
            row("Layout and preview", choices.grid() ? "Grid" : "List", this::appearance);
            row("Quick access", "Sites and apps", this::quickAccess);
        }
        if (!choices.temporaryTarget().isEmpty())
            row(
                    "Clear temporary default",
                    label(choices.temporaryTarget())
                            + " · "
                            + choices.temporaryRemainingMinutes()
                            + " min",
                    () -> {
                        choices.remember("", 0);
                        home();
                    });
        row(
                "Sort",
                Choices.SORT[choices.sort()],
                () -> pick("Sort", Choices.SORT, choices.sort(), choices.prefix + "sort"));
        row("Usage history", "Counts and suggestions", this::usageHistory);
        row(
                "Opening",
                choices.target().isEmpty() ? "Always ask" : label(choices.target()),
                () -> {
                    new AlertDialog.Builder(this)
                            .setItems(
                                    new String[] {"Always ask", "Open automatically"},
                                    (d, i) -> {
                                        if (i == 0) {
                                            choices.remember("", 0);
                                            choices.prefs
                                                    .edit()
                                                    .remove(choices.prefix + "target")
                                                    .apply();
                                            home();
                                        } else
                                            apps(
                                                    choices.target(),
                                                    false,
                                                    pkg -> {
                                                        choices.remember("", 0);
                                                        choices.prefs
                                                                .edit()
                                                                .putString(
                                                                        choices.prefix + "target",
                                                                        pkg)
                                                                .apply();
                                                        home();
                                                    });
                                    })
                            .show();
                });
        int seconds = choices.prefs.getInt(choices.prefix + "delay", 3);
        String[] delays = new String[31];
        delays[0] = "Immediate";
        for (int i = 1; i < delays.length; i++) delays[i] = i + " s";
        row(
                "Auto-open delay",
                delays[seconds],
                () -> pick("Delay for " + group, delays, seconds, choices.prefix + "delay"));
        row(
                "Hidden apps",
                Integer.toString(choices.hidden().size()),
                () -> hiddenApps(choices, this::home));
        if (sidebar == null) {
            row("HarmonyOS integration", "Tools", this::harmonyTools);
            row("Settings backup", "Import / export", () -> new SettingsBackup(this).menu());
        }
        spaced(
                body,
                button(
                        "Restore all hidden apps",
                        v -> {
                            choices.restore(true);
                            notice("All hidden apps restored");
                        }));
        spaced(
                body,
                button(
                        "About and license",
                        v ->
                                new AlertDialog.Builder(this)
                                        .setTitle("Open With Style " + BuildConfig.VERSION_NAME)
                                        .setMessage(getString(R.string.license))
                                        .setPositiveButton("Close", null)
                                        .show()));
    }

    private void resetType() {
        new AlertDialog.Builder(this)
                .setTitle("Reset " + group)
                .setItems(
                        new String[] {
                            "Layout and appearance",
                            "App choices and routing",
                            "Everything for " + group
                        },
                        (d, kind) ->
                                new AlertDialog.Builder(this)
                                        .setTitle("Reset " + group + "?")
                                        .setMessage(
                                                kind == 0
                                                        ? "Layout, panel and appearance preferences"
                                                                + " for "
                                                                + group
                                                                + " return to defaults. Theme,"
                                                                + " accent, apps and routing stay"
                                                                + " unchanged."
                                                        : kind == 1
                                                                ? "Hidden and favorite apps, custom"
                                                                        + " names, opening modes,"
                                                                        + " sort order, saved"
                                                                        + " websites, usage counts"
                                                                        + " and temporary defaults"
                                                                        + " for "
                                                                        + group
                                                                        + " are cleared. Layout and"
                                                                        + " other types stay"
                                                                        + " unchanged."
                                                                : "Layout, appearance, app choices,"
                                                                      + " websites, usage counts"
                                                                      + " and suggested history for"
                                                                      + " "
                                                                        + group
                                                                        + " are cleared. Other"
                                                                        + " types, routing rules,"
                                                                        + " theme and accent stay"
                                                                        + " unchanged.")
                                        .setNegativeButton("Cancel", null)
                                        .setPositiveButton(
                                                "Reset",
                                                (confirm, i) -> {
                                                    if (kind == 0) choices.resetLayout();
                                                    else if (kind == 1) choices.resetAppChoices();
                                                    else {
                                                        choices.resetLayout();
                                                        choices.resetAppChoices();
                                                        choices.suggestions.clearHistory();
                                                    }
                                                    choices = new Choices(this, group);
                                                    notice(group + " reset");
                                                    home();
                                                })
                                        .show())
                .show();
    }

    private void usageHistory() {
        screen(8, "Usage history · " + group);
        int uses = choices.usageCount();
        row(
                "Clear usage counts",
                uses + (uses == 1 ? " app" : " apps"),
                () ->
                        new AlertDialog.Builder(this)
                                .setTitle("Clear usage counts?")
                                .setMessage(
                                        "Most used, Recent and Smart sorting lose their counts"
                                                + " for "
                                                + group
                                                + ". Other types stay unchanged.")
                                .setNegativeButton("Cancel", null)
                                .setPositiveButton(
                                        "Clear",
                                        (d, i) -> {
                                            choices.clearUsage();
                                            notice(group + " usage counts cleared");
                                            usageHistory();
                                        })
                                .show());
        int history = choices.suggestions.historyCount();
        row(
                "Clear suggested history",
                choices.suggestions.enabled()
                        ? history + (history == 1 ? " site use" : " site uses")
                        : "Off",
                () -> {
                    if (!choices.suggestions.enabled()) {
                        notice("Turn on Suggested apps under Quick access first");
                        return;
                    }
                    new AlertDialog.Builder(this)
                            .setTitle("Clear suggested history?")
                            .setMessage(
                                    "Site hashes and app pairings for "
                                            + group
                                            + " are erased. Suggested apps stays on and"
                                            + " usage counts stay unchanged.")
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton(
                                    "Clear",
                                    (d, i) -> {
                                        choices.suggestions.clearHistory();
                                        notice(group + " suggested history cleared");
                                        usageHistory();
                                    })
                            .show();
                });
        hint(
                "Usage counts power Most used, Recent and Smart sorting. Suggested history powers"
                        + " Suggested apps and stays on this device. Each clear action affects"
                        + " only this content type.");
    }

    private void quickAccess() {
        screen(5, "Quick access");
        row(
                "Suggested apps",
                choices.suggestions.enabled() ? "On" : "Off",
                () -> {
                    choices.suggestions.toggle();
                    quickAccess();
                });
        hint(Suggestions.DESCRIPTION);
        if (group.equals("Links")) {
            row(
                    "Focus web links",
                    choices.flag("focusWeb") ? "On" : "Off",
                    () -> {
                        choices.toggle("focusWeb");
                        quickAccess();
                    });
            hint(Suggestions.FOCUS);
        }
        hint(
                "Hold an app in the selector and choose Quick access to save it for a website or"
                        + " add it to a group. Only visible, compatible apps appear.");
        spaced(body, text("Web shortcuts · all types", 18, accent, true));
        shortcut("Download shortcut", Choices.DOWNLOAD);
        shortcut("Browser shortcut", Choices.BROWSER);
        spaced(body, text("App groups · all types", 18, accent, true));
        Map<String, String> groups = choices.named("group:");
        if (groups.isEmpty()) hint("No groups yet");
        for (Map.Entry<String, String> entry : groups.entrySet()) {
            String name = entry.getKey(), members = entry.getValue();
            row(
                    name,
                    Integer.toString(members.split(",").length),
                    () -> {
                        new AlertDialog.Builder(this)
                                .setTitle(name)
                                .setItems(
                                        new String[] {"Edit members", "Delete group"},
                                        (dialog, i) -> {
                                            if (i == 0)
                                                apps(
                                                        members,
                                                        true,
                                                        value ->
                                                                saveAccess("group:" + name, value));
                                            else removeAccess("group:" + name, name);
                                        })
                                .show();
                    });
        }
        spaced(body, text("Website preferences · " + group, 18, accent, true));
        hint("Rules take priority over website preferences and app lists.");
        String prefix = choices.prefix + "site:";
        Map<String, String> sites = choices.named(prefix);
        if (sites.isEmpty()) hint("No websites saved for " + group);
        for (Map.Entry<String, String> site : sites.entrySet())
            row(
                    site.getKey(),
                    label(site.getValue()),
                    () ->
                            removeAccess(
                                    prefix + site.getKey(),
                                    site.getKey() + "\n" + site.getValue()));
        spaced(body, text("Website app lists · " + group, 18, accent, true));
        hint("These websites show only their selected eligible apps. Remove a list here.");
        String listPrefix = choices.prefix + "siteList:";
        Map<String, String> lists = choices.named(listPrefix);
        if (lists.isEmpty()) hint("No website app lists saved for " + group);
        for (Map.Entry<String, String> list : lists.entrySet()) {
            String count = Integer.toString(list.getValue().split(",").length);
            row(
                    list.getKey(),
                    count + (list.getValue().contains(",") ? " apps" : " app"),
                    () ->
                            removeAccess(
                                    listPrefix + list.getKey(),
                                    list.getKey() + "\n" + list.getValue()));
        }
    }

    private void shortcut(String title, String key) {
        String current = choices.prefs.getString(key, "");
        row(
                title,
                current.isEmpty() ? "Off" : label(current),
                () ->
                        new AlertDialog.Builder(this)
                                .setTitle(title)
                                .setItems(
                                        new String[] {"Choose app", "Off"},
                                        (d, i) -> {
                                            if (i == 0)
                                                apps(current, false, pkg -> saveAccess(key, pkg));
                                            else saveAccess(key, "");
                                        })
                                .show());
    }

    private void removeAccess(String key, String detail) {
        new AlertDialog.Builder(this)
                .setTitle("Remove from quick access?")
                .setMessage(detail)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Remove", (d, i) -> saveAccess(key, ""))
                .show();
    }

    private void saveAccess(String key, String value) {
        choices.prefs.edit().putString(key, value.isEmpty() ? null : value).apply();
        quickAccess();
    }

    private String label(String pkg) {
        if (HarmonyAction.TARGET.equals(pkg)) return HarmonyAction.TITLE + " · Confirm";
        try {
            return getPackageManager()
                    .getApplicationInfo(pkg, 0)
                    .loadLabel(getPackageManager())
                    .toString();
        } catch (PackageManager.NameNotFoundException missing) {
            return pkg;
        }
    }

    private interface PackageSelection {
        void accept(String packages);
    }

    private void apps(String current, boolean multiple, PackageSelection done) {
        apps(current, multiple, false, done);
    }

    private void apps(String current, boolean multiple, boolean forRule, PackageSelection done) {
        PackageManager pm = getPackageManager();
        Set<String> picked = new LinkedHashSet<>(Arrays.asList(current.split(",")));
        picked.remove("");
        if (forRule && this instanceof QuickRuleActivity) {
            List<String> matches = getIntent().getStringArrayListExtra("packages");
            picker(
                    "Compatible apps",
                    matches,
                    picked,
                    multiple,
                    "Apply",
                    p -> done.accept(TextUtils.join(",", p)));
            return;
        }
        List<ApplicationInfo> all = new ArrayList<>(pm.getInstalledApplications(0));
        Collections.sort(all, new ApplicationInfo.DisplayNameComparator(pm));
        List<String> pkgs = new ArrayList<>();
        for (ApplicationInfo a : all) {
            if (!a.enabled || Resolver.excluded(this, a.packageName)) continue;
            if ((a.flags & ApplicationInfo.FLAG_SYSTEM) != 0
                    && pm.getLaunchIntentForPackage(a.packageName) == null) continue;
            pkgs.add(a.packageName);
        }
        picker(
                "Visible apps",
                pkgs,
                picked,
                multiple,
                "Apply",
                p -> done.accept(TextUtils.join(",", p)));
    }

    private void rules() {
        screen(1, "Routing rules");
        hint(
                "First matching rule wins. All filled conditions must match. Hosts also accept"
                        + " IPv4 or bracketed IPv6 CIDR ranges without a port. Tap a rule to edit,"
                        + " reorder, copy or delete it.");
        spaced(body, button("Add rule", v -> editor(-1)));
        spaced(body, button("Import rule", v -> importRule()));
        spaced(body, button("Test rules", v -> tester()));
        if (deletedRule != null)
            spaced(
                    body,
                    button(
                            "Undo delete rule " + (deletedIndex + 1),
                            v -> {
                                int at = Math.max(0, Math.min(deletedIndex, choices.rules.size()));
                                choices.rules.add(at, deletedRule);
                                choices.saveRules();
                                deletedRule = null;
                                deletedIndex = -1;
                                rules();
                            }));
        for (int i = 0; i < choices.rules.size(); i++) {
            int index = i;
            JSONObject r = choices.rules.get(i);
            String detail = Choices.ACTION[r.optInt("action")];
            String warning = Choices.ruleWarning(choices.rules, i);
            if (!warning.isEmpty()) detail = warning + " · " + detail;
            row((i + 1) + ". " + r.optString("name"), detail, () -> editor(index));
        }
    }

    private void importRule() {
        EditText input = new EditText(this);
        input.setHint("Paste one exported rule JSON");
        input.setSingleLine(false);
        input.setMinLines(4);
        input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(65536)});
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setTextColor(ink);
        input.setHintTextColor(muted);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(input);
        new AlertDialog.Builder(this)
                .setTitle("Import rule")
                .setMessage("Adds one validated rule. It does not import settings or change apps.")
                .setView(scroll)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                        "Import",
                        (d, i) -> {
                            try {
                                JSONObject rule = Backup.parseRule(input.getText().toString());
                                choices.rules.add(rule);
                                choices.saveRules();
                                rules();
                            } catch (Exception invalid) {
                                notice("Invalid rule JSON. Nothing changed.");
                            }
                        })
                .show();
    }

    private void tester() {
        screen(2, "Test rules");
        hint("Offline check. Nothing opens or gets saved. Omit private tokens.");
        EditText url = field("HTTP or HTTPS URL", "");
        url.setFilters(new InputFilter[0]);
        url.setSaveEnabled(false);
        url.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                        | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        EditText caller = field("Source package (optional)", "");
        EditText mime = field("MIME (optional)", "");
        TextView result = text("", 16, ink, false);
        spaced(
                body,
                button(
                        "Check",
                        v -> {
                            Routing sample =
                                    new Routing(
                                            value(url),
                                            value(mime),
                                            null,
                                            value(caller).isEmpty() ? null : value(caller),
                                            7);
                            if (sample.scope == 0) {
                                result.setText(R.string.invalid_link);
                                return;
                            }
                            List<JSONObject> found = choices.matches(sample);
                            JSONObject match = found.isEmpty() ? null : found.get(0);
                            String outcome = "No matching rule";
                            String site = choices.website(sample);
                            String listed = choices.siteList(sample);
                            if (!listed.isEmpty()) outcome = "Website app list · " + listed;
                            else if (!site.isEmpty())
                                outcome = "Website preference · " + label(site) + "\n" + site;
                            if (match != null) {
                                outcome =
                                        (choices.rules.indexOf(match) + 1)
                                                + ". "
                                                + match.optString("name")
                                                + "\n"
                                                + Choices.ACTION[match.optInt("action")]
                                                + "\n"
                                                + match.optString("apps");
                                if (found.size() > 1) {
                                    List<String> numbers = new ArrayList<>();
                                    for (JSONObject r : found)
                                        numbers.add(Integer.toString(choices.rules.indexOf(r) + 1));
                                    outcome +=
                                            "\nAlso matches rule"
                                                    + (numbers.size() > 2 ? "s " : " ")
                                                    + TextUtils.join(", ", numbers)
                                                    + " (first wins)";
                                }
                            }
                            result.setText(
                                    getString(
                                            R.string.rule_result,
                                            Routing.SCOPES[sample.scope],
                                            sample.group,
                                            sample.mime,
                                            outcome));
                        }));
        spaced(body, result);
    }

    private EditText field(String title, String value) {
        EditText input = new EditText(this);
        input.setSingleLine();
        input.setText(value);
        input.setHint(title);
        input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(512)});
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setTextSize(16);
        input.setTextColor(ink);
        input.setHintTextColor(muted);
        input.setMinHeight(dp(48));
        body.addView(input);
        return input;
    }

    private String value(EditText field) {
        return field.getText().toString().trim();
    }

    private void editor(int index) {
        JSONObject rule = index < 0 ? new JSONObject() : choices.rules.get(index);
        boolean quick = this instanceof QuickRuleActivity;
        if (quick) {
            try {
                for (String key : new String[] {"host", "ext", "mime"})
                    rule.put(key, getIntent().getStringExtra(key));
                rule.put("apps", getIntent().getStringExtra("apps"));
                rule.put("action", rule.optString("apps").isEmpty() ? 2 : 1);
            } catch (JSONException invalid) {
                finish();
                return;
            }
        }
        screen(2, index < 0 ? "New rule" : "Edit rule");
        EditText name = field("Rule name", rule.optString("name"));
        EditText source = field("Source package (optional)", rule.optString("source"));
        spaced(body, button("Choose source", v -> apps(value(source), false, source::setText)));
        CheckBox fallback = new CheckBox(this);
        fallback.setText("If source is unknown, use other conditions");
        fallback.setTextColor(ink);
        fallback.setMinHeight(dp(48));
        fallback.setChecked(rule.optBoolean("fallback"));
        body.addView(fallback);
        EditText host = field("Exact host or IP, optional :port", rule.optString("host"));
        Spinner scope = new Spinner(this);
        scope.setAdapter(
                new ArrayAdapter<>(
                        this, android.R.layout.simple_spinner_dropdown_item, Routing.SCOPES));
        scope.setSelection(rule.optInt("scope"));
        body.addView(scope, -1, dp(48));
        EditText pattern = field("URL pattern, e.g. http://*/media/*", rule.optString("pattern"));
        EditText ext = field("Extension, e.g. mp4", rule.optString("ext"));
        EditText mime = field("MIME, e.g. video/*", rule.optString("mime"));
        hint(
                "Hosts can be exact names or literal CIDR ranges such as 192.168.1.0/24 or"
                        + " [fd00::]/8. CIDR ranges cannot include a port. Patterns exclude query"
                        + " and fragment. Never enter access tokens.");
        Spinner action = new Spinner(this);
        action.setAdapter(
                new ArrayAdapter<>(
                        this, android.R.layout.simple_spinner_dropdown_item, Choices.ACTION));
        action.setSelection(rule.optInt("action"));
        body.addView(action, -1, dp(52));
        EditText targets = field("Target packages, comma separated", rule.optString("apps"));
        targets.setFilters(new InputFilter[] {new InputFilter.LengthFilter(16384)});
        TextView choose =
                button(
                        "Choose apps",
                        v ->
                                apps(
                                        value(targets),
                                        action.getSelectedItemPosition() == 2,
                                        true,
                                        targets::setText));
        spaced(body, choose);
        action.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    public void onItemSelected(AdapterView<?> p, View view, int i, long id) {
                        targets.setVisibility(i == 0 ? View.GONE : View.VISIBLE);
                        choose.setVisibility(targets.getVisibility());
                    }

                    public void onNothingSelected(AdapterView<?> p) {}
                });
        spaced(
                body,
                button(
                        "Save rule",
                        v -> {
                            int kind = action.getSelectedItemPosition();
                            String selected = value(targets).replace(" ", "");
                            String extension = value(ext).replaceFirst("^\\.", "");
                            if ((value(source)
                                                    + value(host)
                                                    + value(pattern)
                                                    + extension
                                                    + value(mime))
                                            .isEmpty()
                                    && scope.getSelectedItemPosition() == 0) {
                                notice("Add a condition");
                                return;
                            }
                            if (!Routing.validHostRule(value(host))
                                    || value(pattern).contains("?")
                                    || value(pattern).contains("#")) {
                                notice("Check the host or pattern");
                                return;
                            }
                            if (kind != 0
                                    && (!selected.matches("[a-zA-Z0-9_.]+(,[a-zA-Z0-9_.]+)*")
                                            || kind == 1 && selected.contains(","))) {
                                notice("Choose valid target apps");
                                return;
                            }
                            JSONObject saved = new JSONObject();
                            try {
                                saved.put(
                                        "name",
                                        value(name).isEmpty()
                                                ? "Rule "
                                                        + (index < 0
                                                                ? choices.rules.size() + 1
                                                                : index + 1)
                                                : value(name));
                                saved.put("source", value(source))
                                        .put("scope", scope.getSelectedItemPosition())
                                        .put("fallback", fallback.isChecked())
                                        .put("host", value(host))
                                        .put("pattern", value(pattern))
                                        .put("ext", extension)
                                        .put("mime", value(mime))
                                        .put("action", kind)
                                        .put("apps", kind == 0 ? "" : selected);
                            } catch (JSONException invalid) {
                                notice("Can't save rule");
                                return;
                            }
                            if (quick) choices.rules.add(0, saved);
                            else if (index < 0) choices.rules.add(saved);
                            else choices.rules.set(index, saved);
                            choices.saveRules();
                            if (quick) {
                                finish();
                                return;
                            }
                            rules();
                        }));
        if (index > 0)
            spaced(
                    body,
                    button(
                            "Move up",
                            v -> {
                                Collections.swap(choices.rules, index, index - 1);
                                choices.saveRules();
                                rules();
                            }));
        if (index >= 0)
            spaced(
                    body,
                    button(
                            "Copy saved rule",
                            v ->
                                    SystemTools.copyText(
                                            this, "Rule", choices.rules.get(index).toString())));
        if (index >= 0)
            spaced(
                    body,
                    button(
                            "Delete rule",
                            v -> {
                                deletedRule = choices.rules.remove(index);
                                deletedIndex = index;
                                choices.saveRules();
                                rules();
                            }));
        body.setFocusableInTouchMode(true);
        body.requestFocus();
    }
}
