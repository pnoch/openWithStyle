package com.aboutmycode.betteropenwith;

import android.app.AlertDialog;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.widget.TextView;

import java.util.*;

/** A separate manual action. The preference key is never sent to PackageManager. */
final class HarmonyAction {
    static final String TITLE = "Open in HarmonyOS";
    static final String TARGET = "_ows8.Harmony";
    static final int INDEX = 3;
    private static final int BELOW = 0, ABOVE = 1, PREFER = 2, HIDDEN = 3, GRID = 4;
    private static final String[] MODES = {
        "Show below apps",
        "Pin above apps",
        "Prefer (confirm first)",
        "Hide for this type",
        "Show as grid icon"
    };

    private static int mode(Context c, Choices choices) {
        if (TARGET.equals(choices.target())) return PREFER;
        return c.getSharedPreferences("experiments", 0).getInt("harmony:" + choices.prefix, BELOW);
    }

    static void types(Surface c) {
        Set<String> types =
                new LinkedHashSet<>(Arrays.asList("Video", "Audio", "Images", "PDF", "Links"));
        types.addAll(new TreeSet<>(Arrays.asList(Routing.TYPES)));
        String[] groups = types.toArray(new String[0]);
        new AlertDialog.Builder(c)
                .setTitle(TITLE + " · Content type")
                .setItems(groups, (d, i) -> configure(c, groups[i], () -> {}))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static void configure(Surface c, String group, Runnable refresh) {
        Choices choices = new Choices(c, group);
        new AlertDialog.Builder(c)
                .setTitle(TITLE + " · " + group)
                .setSingleChoiceItems(
                        MODES,
                        mode(c, choices),
                        (dialog, index) -> {
                            Runnable save =
                                    () -> {
                                        if (index == PREFER)
                                            choices.prefs
                                                    .edit()
                                                    .putString(choices.prefix + "target", TARGET)
                                                    .apply();
                                        else if (TARGET.equals(choices.target()))
                                            choices.prefs
                                                    .edit()
                                                    .remove(choices.prefix + "target")
                                                    .apply();
                                        c.getSharedPreferences("experiments", 0)
                                                .edit()
                                                .putInt(
                                                        "harmony:" + choices.prefix,
                                                        index == PREFER ? ABOVE : index)
                                                .apply();
                                        dialog.dismiss();
                                        refresh.run();
                                    };
                            if (index == PREFER) {
                                new AlertDialog.Builder(c)
                                        .setTitle("Prefer HarmonyOS for " + group + "?")
                                        .setMessage(
                                                "This replaces the opening preference for this"
                                                    + " type. When available, HarmonyOS will ask"
                                                    + " for confirmation after the delay. Rules"
                                                    + " still take priority.")
                                        .setPositiveButton("Prefer", (d, i) -> save.run())
                                        .setNegativeButton("Cancel", (d, i) -> dialog.dismiss())
                                        .show();
                            } else save.run();
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    final TextView button;
    final boolean above, gridIcon;
    private final DirectHandoff handoff;

    static HarmonyAction create(
            Surface c,
            SystemTools tools,
            Choices choices,
            String group,
            Runnable stop,
            Runnable refresh) {
        if (!c.getSharedPreferences("experiments", 0).getBoolean("action:" + INDEX, true)
                || choices.flag("hidden:" + HuaweiEntry.FRAMEWORK)) return null;
        int position = mode(c, choices);
        if (position == HIDDEN) return null;
        DirectHandoff handoff = tools.harmonyAction(choices);
        return handoff == null
                ? null
                : new HarmonyAction(c, group, position, handoff, stop, refresh);
    }

    private HarmonyAction(
            Surface c,
            String group,
            int position,
            DirectHandoff handoff,
            Runnable stop,
            Runnable refresh) {
        this.handoff = handoff;
        above = position == ABOVE || position == PREFER;
        gridIcon = position == GRID;
        button =
                c.button(
                        TITLE,
                        v -> {
                            stop.run();
                            handoff.show();
                        });
        button.setOnLongClickListener(
                v -> {
                    stop.run();
                    configure(c, group, refresh);
                    return true;
                });
        c.touch(button, 0xff184b9d);
        button.setTextColor(Color.WHITE);
        int size = c.dp(26);
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.scale(size / 26f, size / 26f);
        Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
        pen.setColor(0xff63ead8);
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeWidth(2.6f);
        canvas.drawArc(new RectF(3, 3, 23, 23), -10, 285, false, pen);
        pen.setColor(Color.WHITE);
        canvas.drawLine(10, 16, 22, 4, pen);
        canvas.drawLine(15, 4, 22, 4, pen);
        canvas.drawLine(22, 4, 22, 11, pen);
        button.setCompoundDrawablesWithIntrinsicBounds(
                new BitmapDrawable(c.getResources(), bitmap), null, null, null);
        button.setPadding(c.dp(16), c.dp(5), c.dp(42), c.dp(5));
    }

    TextView tile(Surface c, int height, boolean compact) {
        android.graphics.drawable.Drawable icon = button.getCompoundDrawables()[0];
        TextView tile = c.text("HarmonyOS", 12, Color.WHITE, true);
        c.touch(tile, 0xff184b9d);
        tile.setGravity(android.view.Gravity.CENTER);
        tile.setCompoundDrawables(null, icon, null, null);
        tile.setCompoundDrawablePadding(c.dp(4));
        int space = height - icon.getBounds().height() - c.dp(4) - tile.getLineHeight();
        int pad = Math.max(0, space / 2);
        tile.setPadding(c.dp(2), pad, c.dp(2), pad);
        tile.setContentDescription(TITLE);
        tile.setMaxLines(compact ? 1 : 2);
        tile.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tile.setLayoutParams(new android.widget.AbsListView.LayoutParams(-1, height));
        return tile;
    }

    void prompt() {
        handoff.show(false);
    }
}
