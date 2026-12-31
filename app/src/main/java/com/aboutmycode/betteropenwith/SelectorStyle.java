package com.aboutmycode.betteropenwith;

import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

/** Shared dimensions and views for the selector and the offline settings sample. */
final class SelectorStyle {
    private final Surface c;
    final boolean compact, slim, clear, iconsOnly;
    final int gap, iconSize, height, stripHeight;

    SelectorStyle(Surface c, Choices choices, boolean editing) {
        this.c = c;
        compact = choices.flag("compact") && !editing;
        slim = choices.flag("slim") && !editing;
        clear = choices.flag("clearTiles") && !editing;
        iconsOnly = choices.flag("iconFavorites");
        gap = c.dp(2 + 4 * choices.setting("spacing"));
        iconSize = c.dp((compact ? 26 : 32) + choices.setting("size") * 8);
        float scale = c.getResources().getDisplayMetrics().scaledDensity;
        int extra = choices.setting("tileHeight") - 1;
        int base =
                choices.grid()
                        ? iconSize
                                + c.dp(compact ? 11 : 15)
                                + Math.round((compact ? 17 : 32) * scale)
                        : Math.max(c.dp(compact ? 48 : 56), iconSize + c.dp(10));
        height = Math.max(c.dp(48), base + c.dp(extra < 0 ? -6 : extra * 12));
        stripHeight =
                iconsOnly
                        ? Math.max(c.dp(48), iconSize + c.dp(8))
                        : c.dp(14) + iconSize + Math.round(18 * scale);
    }

    void control(TextView button) {
        if (!slim) return;
        button.setTextSize(12);
        button.setPadding(c.dp(4), 0, c.dp(4), 0);
    }

    View cell(
            String label,
            Drawable image,
            boolean grid,
            boolean pinned,
            boolean favorite,
            boolean checked,
            boolean system) {
        LinearLayout row = c.box(!grid, 4);
        row.setPadding(c.dp(4), c.dp(2), c.dp(4), c.dp(2));
        row.setGravity(grid ? Gravity.CENTER : Gravity.CENTER_VERTICAL);
        int bg = clear ? Color.TRANSPARENT : favorite ? c.tint : c.tile;
        c.touch(row, system ? HarmonyAction.BLUE : checked ? c.accent : bg);
        row.setContentDescription(system ? HarmonyAction.TITLE : label);
        row.setActivated(checked);
        ImageView icon = new ImageView(c);
        icon.setImageDrawable(image);
        if (system) icon.setPadding(c.dp(4), c.dp(4), c.dp(4), c.dp(4));
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        row.addView(icon, iconSize, iconSize);
        if (pinned && iconsOnly) return row;
        TextView name =
                c.text(
                        (checked ? "✓ " : favorite ? "★ " : "") + label,
                        grid ? 12 : 16,
                        system ? Color.WHITE : checked ? c.paper : c.ink,
                        system);
        int lines = compact || pinned ? 1 : 2;
        name.setMaxLines(lines);
        name.setEllipsize(TextUtils.TruncateAt.END);
        if (grid) {
            name.setLines(lines);
            name.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            name.setPadding(0, c.dp(compact ? 2 : 4), 0, 0);
        } else name.setPadding(c.dp(8), 0, c.dp(4), 0);
        row.addView(name);
        return row;
    }

    View sample(Choices choices) {
        LinearLayout sample = c.box(false, 6);
        sample.setBackgroundDrawable(c.fill(c.paper, 22));
        LinearLayout header = c.box(true, 0);
        c.grow(header, c.text("Sample preview", slim ? 16 : 20, c.ink, true));
        TextView hint = c.text(choices.grid() ? "Grid" : "List", 14, c.accent, true);
        control(hint);
        header.addView(hint);
        sample.addView(header);
        int[] images = {
            android.R.drawable.ic_media_play,
            android.R.drawable.ic_menu_gallery,
            android.R.drawable.ic_menu_save,
            android.R.drawable.ic_menu_compass,
            android.R.drawable.ic_menu_edit,
            android.R.drawable.ic_menu_camera,
            android.R.drawable.ic_menu_share,
            android.R.drawable.ic_menu_search
        };
        String[] labels = {
            "Player", "Gallery", "Downloads", "Browser", "Notes", "Camera", "Share", "Search"
        };
        boolean grid = choices.grid();
        boolean pinned = choices.flag("favoritesRow");
        int windowWidth = c.windowWidthDp();
        int sidebar = AdaptiveLayout.settingsSidebarDp(windowWidth);
        int sampleDp =
                sidebar == 0
                        ? Math.max(200, windowWidth - 44)
                        : Math.min(windowWidth - sidebar - 40, AdaptiveLayout.SETTINGS_MAX_DP) - 12;
        int availableDp =
                Math.min(
                        sampleDp,
                        Math.max(
                                200,
                                AdaptiveLayout.panelWidthDp(windowWidth, choices.setting("width"))
                                        - 24));
        int inset = c.dp((sampleDp - availableDp) / 2);
        sample.setPadding(c.dp(6) + inset, c.dp(6), c.dp(6) + inset, c.dp(6));
        int requested = choices.setting("columns");
        int fitting =
                Choices.columns(
                        availableDp, requested, c.getResources().getConfiguration().fontScale);
        int displayCount = labels.length - (pinned ? 1 : 0);
        int count =
                grid
                        ? AdaptiveLayout.gridColumns(
                                displayCount, fitting, requested == 0, windowWidth)
                        : 2;
        LinearLayout cells = c.box(grid, 0);
        if (grid && windowWidth >= AdaptiveLayout.WIDE_DP) {
            int side =
                    AdaptiveLayout.gridSideInset(
                            c.dp(availableDp), count, gap, c.dp(AdaptiveLayout.WIDE_TILE_MAX_DP));
            cells.setPadding(side, 0, side, 0);
        }
        for (int i = pinned ? -1 : 0; i < count; i++) {
            boolean pin = i < 0;
            int index = pin ? 0 : i + (pinned ? 1 : 0);
            Drawable icon = c.getResources().getDrawable(images[index]).mutate();
            icon.setColorFilter(c.accent, android.graphics.PorterDuff.Mode.SRC_IN);
            View view = cell(labels[index], icon, pin || grid, pin, pin, false, false);
            if (pin) sample.addView(view, Math.max(c.dp(72), iconSize + c.dp(8)), stripHeight);
            else {
                if (i > 0) cells.addView(new Space(c), grid ? gap : 1, grid ? 1 : gap);
                cells.addView(
                        view, new LinearLayout.LayoutParams(grid ? 0 : -1, height, grid ? 1 : 0));
            }
        }
        sample.addView(cells);
        return sample;
    }
}
