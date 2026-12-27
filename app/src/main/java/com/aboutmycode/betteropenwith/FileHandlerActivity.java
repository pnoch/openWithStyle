package com.aboutmycode.betteropenwith;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.*;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;

import org.json.JSONObject;

import java.util.*;

public class FileHandlerActivity extends Surface {
    private Resolver resolver;
    private Routing item;
    private Choices choices;
    private CountDownTimer timer;
    private TextView countdown;
    private boolean suspended, launched, resumed;
    private static long lastLaunch;
    private final List<String> visible = new ArrayList<>();

    @Override
    protected void onCreate(Bundle state) {
        theme(true);
        super.onCreate(state);
        suspended =
                state != null
                        || lastLaunch > 0 && SystemClock.elapsedRealtime() - lastLaunch < 2500;
        Window w = getWindow();
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        setFinishOnTouchOutside(true);
        try {
            if (getIntent().getBooleanExtra(Resolver.MARKER, false)) {
                finish();
                return;
            }
            int id =
                    getPackageManager()
                            .getActivityInfo(getComponentName(), PackageManager.GET_META_DATA)
                            .metaData
                            .getInt("id");
            resolver = new Resolver(this, getIntent());
            String caller = getCallingPackage();
            new AsyncTask<Void, Void, Routing>() {
                protected Routing doInBackground(Void... unused) {
                    try {
                        return resolver.discover(id, caller);
                    } catch (RuntimeException badInput) {
                        return null;
                    }
                }

                protected void onPostExecute(Routing result) {
                    if (isFinishing() || isChangingConfigurations()) return;
                    if (result == null) {
                        notice("Can't read this request");
                        finish();
                        return;
                    }
                    item = result;
                    if (resumed) render();
                }
            }.execute();
        } catch (Exception invalid) {
            finish();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        if (item != null) render();
    }

    @Override
    protected void onPause() {
        resumed = false;
        stopTimer();
        super.onPause();
    }

    private void stopTimer() {
        suspended = true;
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
        if (countdown != null) {
            countdown.setVisibility(View.GONE);
            countdown = null;
        }
    }

    private void open(String pkg) {
        if (launched || !resumed || !visible.contains(pkg)) return;
        stopTimer();
        launched = true;
        if (resolver.launch(resolver.targets.get(pkg))) {
            lastLaunch = SystemClock.elapsedRealtime();
            choices.used(pkg);
            finish();
        } else {
            launched = false;
            notice("App couldn't open this item. Choose another app.");
            render();
        }
    }

    private void render() {
        choices = new Choices(this, item.group);
        JSONObject rule = choices.match(item);
        int action = rule == null ? 1 : rule.optInt("action");
        String target = rule == null ? choices.target() : rule.optString("apps");
        List<String> allowed = Arrays.asList(target.split(","));
        visible.clear();
        for (String pkg : resolver.targets.keySet()) {
            if (!choices.flag("hidden:" + pkg) && (action != 2 || allowed.contains(pkg)))
                visible.add(pkg);
        }
        Collections.sort(
                visible,
                (a, b) -> {
                    boolean fa = choices.flag("fav:" + a), fb = choices.flag("fav:" + b);
                    if (choices.sort() != 3 && fa != fb) return fa ? -1 : 1;
                    long x = choices.rank(a), y = choices.rank(b);
                    if (x != y) return x < y ? -1 : 1;
                    return resolver.targets
                            .get(a)
                            .label
                            .compareToIgnoreCase(resolver.targets.get(b).label);
                });
        boolean grid = choices.prefs.getBoolean("grid", true);
        int width = Math.min(getResources().getDisplayMetrics().widthPixels - dp(20), dp(560));
        LinearLayout sheet = box(false, 14);
        sheet.setBackgroundDrawable(fill(paper, 26));
        LinearLayout header = box(true, 0);
        grow(header, text("Open with", 22, ink, true));
        header.addView(
                button(
                        grid ? "List" : "Grid",
                        v -> {
                            stopTimer();
                            choices.prefs.edit().putBoolean("grid", !grid).apply();
                            render();
                        }));
        header.addView(button("Options", v -> options()));
        sheet.addView(header);
        sheet.addView(
                text(
                        item.group
                                + (rule == null ? "" : "  ·  Rule applied")
                                + "  ·  Hold an app to customize",
                        13,
                        muted,
                        false));
        if (choices.prefs.getBoolean("preview", false) && !item.preview.isEmpty()) {
            TextView preview = text(item.preview, 14, ink, false);
            preview.setSingleLine();
            preview.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            sheet.addView(preview);
        }
        if (visible.isEmpty()) {
            spaced(
                    sheet,
                    text(
                            "No matching apps. Check your rules or restore hidden apps.",
                            16,
                            ink,
                            false));
        } else {
            GridView apps = new GridView(this);
            int cols = grid ? Math.max(1, (width - dp(28)) / dp(88)) : 1;
            apps.setNumColumns(cols);
            apps.setHorizontalSpacing(dp(6));
            apps.setVerticalSpacing(dp(6));
            apps.setSelector(new ColorDrawable(Color.TRANSPARENT));
            apps.setAdapter(
                    new BaseAdapter() {
                        public int getCount() {
                            return visible.size();
                        }

                        public String getItem(int i) {
                            return visible.get(i);
                        }

                        public long getItemId(int i) {
                            return i;
                        }

                        public View getView(int i, View old, ViewGroup parent) {
                            return cell(getItem(i), grid);
                        }
                    });
            apps.setOnItemClickListener((p, v, i, id) -> open(visible.get(i)));
            apps.setOnItemLongClickListener(
                    (p, v, i, id) -> {
                        manage(i);
                        return true;
                    });
            apps.setOnTouchListener(
                    (v, event) -> {
                        if (event.getAction() == MotionEvent.ACTION_DOWN && timer != null)
                            stopTimer();
                        return false;
                    });
            int rows = (visible.size() + cols - 1) / cols;
            int height =
                    Math.min(
                            rows * dp(grid ? 112 : 68) - dp(6),
                            Math.max(dp(106), getResources().getDisplayMetrics().heightPixels / 2));
            sheet.addView(apps, -1, height);
        }
        if (action == 1 && !suspended && Choices.auto(target, visible)) {
            int seconds = choices.prefs.getInt(choices.prefix + "delay", 3);
            if (seconds == 0) {
                open(target);
                return;
            }
            TextView cancel =
                    button(
                            "Cancel automatic opening",
                            v -> {
                                stopTimer();
                                render();
                            });
            countdown = cancel;
            spaced(sheet, cancel);
            timer =
                    new CountDownTimer(seconds * 1000L, 250) {
                        public void onTick(long ms) {
                            cancel.setText(
                                    resolver.targets.get(target).label
                                            + " in "
                                            + ((ms + 999) / 1000)
                                            + "s  ·  Cancel");
                        }

                        public void onFinish() {
                            if (!suspended) open(target);
                        }
                    }.start();
        }
        setContentView(sheet);
        Window window = getWindow();
        window.setLayout(width, -2);
        WindowManager.LayoutParams lp = window.getAttributes();
        lp.y = dp(10);
        window.setAttributes(lp);
        if (!suspended) {
            sheet.setTranslationY(dp(14));
            sheet.animate().translationY(0).setDuration(150).start();
        }
    }

    private View cell(String pkg, boolean grid) {
        Resolver.Target app = resolver.targets.get(pkg);
        LinearLayout row = box(!grid, 4);
        row.setLayoutParams(new AbsListView.LayoutParams(-1, dp(grid ? 106 : 62)));
        row.setGravity(grid ? Gravity.CENTER : Gravity.CENTER_VERTICAL);
        boolean fav = choices.flag("fav:" + pkg);
        touch(row, fav ? tint : tile);
        ImageView icon = new ImageView(this);
        icon.setImageDrawable(app.info.applicationInfo.loadIcon(getPackageManager()));
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int side = dp(grid ? 44 : 40);
        row.addView(icon, side, side);
        TextView name = text((fav ? "★ " : "") + app.label, grid ? 13 : 16, ink, false);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        if (grid) {
            name.setGravity(Gravity.CENTER);
            name.setPadding(0, dp(4), 0, 0);
        }
        row.addView(name);
        row.setContentDescription(app.label);
        return row;
    }

    private void manage(int index) {
        stopTimer();
        String pkg = visible.get(index);
        List<String> actions = new ArrayList<>();
        actions.add(choices.flag("fav:" + pkg) ? "Remove favorite" : "Add favorite");
        actions.add("Hide for " + item.group);
        actions.add("Auto-open for " + item.group);
        if (index > 0) actions.add("Move earlier");
        if (index + 1 < visible.size()) actions.add("Move later");
        new AlertDialog.Builder(this)
                .setTitle(resolver.targets.get(pkg).label)
                .setItems(
                        actions.toArray(new String[0]),
                        (d, i) -> {
                            if (i == 0) choices.toggle("fav:" + pkg);
                            else if (i == 1) choices.toggle("hidden:" + pkg);
                            else if (i == 2)
                                choices.prefs
                                        .edit()
                                        .putString(choices.prefix + "target", pkg)
                                        .apply();
                            else
                                choices.move(
                                        visible,
                                        index,
                                        actions.get(i).equals("Move earlier") ? -1 : 1);
                        })
                .show()
                .setOnDismissListener(d -> render());
    }

    private void options() {
        stopTimer();
        new AlertDialog.Builder(this)
                .setTitle(item.group)
                .setItems(
                        new String[] {
                            "Always ask", "Sort apps", "Restore hidden apps", "Settings and rules"
                        },
                        (d, i) -> {
                            if (i == 0)
                                choices.prefs.edit().remove(choices.prefix + "target").apply();
                            if (i == 1)
                                new AlertDialog.Builder(this)
                                        .setSingleChoiceItems(
                                                Choices.SORT,
                                                choices.sort(),
                                                (dialog, n) -> {
                                                    choices.prefs
                                                            .edit()
                                                            .putInt(choices.prefix + "sort", n)
                                                            .apply();
                                                    dialog.dismiss();
                                                    render();
                                                })
                                        .show();
                            if (i == 2) choices.restore(false);
                            if (i == 3)
                                startActivity(
                                        new Intent(this, HandlerListActivity.class)
                                                .putExtra("group", item.group));
                        })
                .show()
                .setOnDismissListener(d -> render());
    }
}
