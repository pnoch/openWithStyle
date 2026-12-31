package com.aboutmycode.betteropenwith;

import android.app.AlertDialog;
import android.widget.*;

/** Inline controls for the currently displayed content type and window size. */
final class SelectorControls {
    private final Surface owner;
    private final Choices choices;
    private final String group;
    private final Runnable refresh;
    private final LinearLayout body;
    private final AlertDialog dialog;

    SelectorControls(Surface owner, Choices choices, String group, Runnable refresh) {
        this.owner = owner;
        this.choices = choices;
        this.group = group;
        this.refresh = refresh;
        body = owner.box(false, 12);
        ScrollView scroll = new ScrollView(owner);
        scroll.addView(body);
        String profile = choices.separateWide() ? choices.wideWindow ? " · Wide" : " · Phone" : "";
        dialog =
                new AlertDialog.Builder(owner)
                        .setTitle("Customize · " + group + profile)
                        .setView(scroll)
                        .setNegativeButton("Close", null)
                        .create();
    }

    void show() {
        choice("Icon size", "size", Choices.SIZES);
        choice("Grid columns", "columns", Choices.COLUMNS);
        choice("Tile spacing", "spacing", Choices.SPACING);
        choice("Panel width", "width", Choices.WIDTHS);
        choice("Panel position", "position", Choices.POSITIONS);
        toggle(
                "Favorites row",
                choices.flag("favoritesRow"),
                () -> {
                    choices.toggle("favoritesRow");
                    if (!choices.flag("favoritesRow") && choices.flag("iconFavorites"))
                        choices.toggle("iconFavorites");
                });
        body.addView(
                owner.text(
                        "Pin apps in Edit apps. Hold and drag pinned apps there to set their"
                            + " order.",
                        13,
                        owner.muted,
                        false));
        toggle("Suggested apps", choices.suggestions.enabled(), choices.suggestions::toggle);
        body.addView(owner.text(Suggestions.DESCRIPTION, 13, owner.muted, false));
        if (group.equals("Links")) {
            toggle("Focus web links", choices.flag("focusWeb"), () -> choices.toggle("focusWeb"));
            body.addView(owner.text(Suggestions.FOCUS, 13, owner.muted, false));
        }
        dialog.show();
    }

    private void toggle(String title, boolean checked, Runnable apply) {
        CheckBox box = new CheckBox(owner);
        box.setText(title);
        box.setChecked(checked);
        box.setMinHeight(owner.dp(48));
        box.setOnClickListener(
                v -> {
                    dialog.dismiss();
                    apply.run();
                    refresh.run();
                });
        body.addView(box);
    }

    private void choice(String label, String key, String[] values) {
        int current = choices.setting(key);
        LinearLayout row = owner.box(true, 4);
        row.setMinimumHeight(owner.dp(48));
        owner.touch(row, owner.tile);
        owner.grow(row, owner.text(label, 15, owner.ink, true));
        row.addView(owner.text(values[current], 14, owner.accent, false));
        row.setFocusable(true);
        row.setOnClickListener(
                v -> {
                    dialog.dismiss();
                    new AlertDialog.Builder(owner)
                            .setTitle(label)
                            .setSingleChoiceItems(
                                    values,
                                    current,
                                    (d, index) -> {
                                        choices.prefs
                                                .edit()
                                                .putInt(choices.layoutKey(key), index)
                                                .apply();
                                        d.dismiss();
                                        refresh.run();
                                    })
                            .show();
                });
        owner.spaced(body, row);
    }
}
