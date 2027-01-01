package com.aboutmycode.betteropenwith;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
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
    private final Map<String, String> displayLabels = new HashMap<>();
    private Map<String, Runnable> entries = Collections.emptyMap();
    private final Set<String> selected = new HashSet<>();
    private boolean editing, bypass, compact;
    private SelectorStyle style;
    private CustomIcons icons;
    private QuickAccess quick;
    private boolean quickInOptions;
    private boolean ignoreSite;
    private boolean expanded;
    private boolean showAllOnce, filtered;
    private final List<String> lastHidden = new ArrayList<>();
    private int pendingScroll = -1, pendingScrollTop;
    android.app.Dialog pendingStream;

    @Override
    protected void onCreate(Bundle state) {
        theme(true);
        super.onCreate(state);
        icons =
                new CustomIcons(
                        this,
                        state,
                        () -> {
                            if (item != null && resumed) render();
                        });
        bypass = state != null && state.getBoolean("bypass");
        ignoreSite = state != null && state.getBoolean("ignoreSite");
        if (state != null) {
            expanded = state.getBoolean("expanded");
            showAllOnce = state.getBoolean("showAllOnce");
            editing = state.getBoolean("editing");
            ArrayList<String> restored = state.getStringArrayList("selected");
            if (restored != null) selected.addAll(restored);
            pendingScroll = state.getInt("scroll", -1);
            pendingScrollTop = state.getInt("scrollTop", 0);
            ArrayList<String> hidden = state.getStringArrayList("lastHidden");
            if (hidden != null) lastHidden.addAll(hidden);
        }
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
            if (state == null) LinkCheck.receive(this, getIntent());
            if (getComponentName()
                    .getClassName()
                    .equals("com.aboutmycode.betteropenwith.SharedLinkActivity")) {
                Intent view = WebLinksActivity.sharedLink(getIntent());
                if (view == null) {
                    notice("Share a single HTTP or HTTPS link without other text");
                    finish();
                    return;
                }
                // Never copy sender extras or grants, or auto-launch shared text.
                setIntent(view);
                suspended = true;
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
        if (paletteChanged()) {
            recreate();
            return;
        }
        resumed = true;
        if (item != null) render();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (paletteChanged()) {
            recreate();
            return;
        }
        rememberScroll();
        stopTimer();
        if (item != null) render();
    }

    private void rememberScroll() {
        GridView apps = findViewById(android.R.id.list);
        if (apps == null) return;
        pendingScroll = apps.getFirstVisiblePosition();
        View first = apps.getChildAt(0);
        pendingScrollTop = first == null ? 0 : first.getTop() - apps.getPaddingTop();
    }

    @Override
    protected void onPause() {
        resumed = false;
        if (pendingStream != null) {
            pendingStream.cancel();
            pendingStream = null;
        }
        stopTimer();
        super.onPause();
    }

    private void pauseTimer() {
        suspended = true;
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
        if (countdown != null) countdown.setText(R.string.countdown_paused);
    }

    private void stopTimer() {
        pauseTimer();
        if (countdown != null) {
            countdown.setVisibility(View.GONE);
            countdown = null;
        }
    }

    private void open(String pkg) {
        open(pkg, 0);
    }

    private void open(String pkg, int rememberMinutes) {
        if (launched || !resumed || !visible.contains(pkg)) return;
        stopTimer();
        if (entries.containsKey(pkg)) {
            entries.get(pkg).run();
            return;
        }
        launched = true;
        if (resolver.launch(resolver.targets.get(pkg), choices.mode(pkg), item)) {
            lastLaunch = SystemClock.elapsedRealtime();
            if (rememberMinutes > 0) choices.remember(pkg, rememberMinutes);
            choices.used(pkg);
            choices.suggestions.record(item.origin, pkg);
            finish();
        } else {
            launched = false;
            notice("App couldn't open this item. Choose another app.");
            render();
        }
    }

    private String label(String key) {
        if (displayLabels.containsKey(key)) return displayLabels.get(key);
        HuaweiEntry entry = HuaweiEntry.find(key);
        if (entry != null) return entry.label(this);
        String custom = choices.prefs.getString(choices.prefix + "name:" + key, "");
        if (!custom.isEmpty()) return custom;
        String name = resolver.targets.get(key).label;
        return key.equals(HuaweiEntry.FRAMEWORK) && name.equals("FeatureFramework")
                ? "Feature Framework"
                : name;
    }

    private void distinguishLabels() {
        displayLabels.clear();
        Map<String, List<String>> groups = new HashMap<>();
        for (String key : visible) {
            String title = label(key);
            if (!groups.containsKey(title)) groups.put(title, new ArrayList<>());
            groups.get(title).add(key);
        }
        for (Map.Entry<String, List<String>> group : groups.entrySet()) {
            List<String> keys = group.getValue();
            if (keys.size() < 2) continue;
            Collections.sort(keys);
            for (int i = 0; i < keys.size(); i++)
                displayLabels.put(keys.get(i), (i + 1) + " · " + group.getKey());
        }
    }

    private void render() {
        choices = new Choices(this, item.group);
        if (SampleProvider.isSample(getIntent().getData()) || LinkCheck.askForLanPage(this, item))
            suspended = true;
        JSONObject rule = bypass ? null : choices.match(item);
        int action = rule == null ? 1 : rule.optInt("action");
        String website =
                rule == null && !bypass && !ignoreSite && resolver.webLink()
                        ? choices.website(item)
                        : "";
        String siteApps =
                rule == null && !bypass && !ignoreSite && resolver.webLink()
                        ? choices.siteList(item)
                        : "";
        if (!siteApps.isEmpty()) action = 2;
        String target =
                rule != null
                        ? rule.optString("apps")
                        : !siteApps.isEmpty()
                                ? siteApps
                                : !website.isEmpty() ? website : choices.effectiveTarget();
        List<String> allowed = Arrays.asList(target.split(","));
        visible.clear();
        SystemTools tools =
                SystemTools.enabled(this, getIntent())
                        ? new SystemTools(this, item, resolver.targets.keySet())
                        : null;
        entries =
                tools != null && getSharedPreferences("experiments", 0).getBoolean("entries", false)
                        ? tools.selectorEntries(choices, action != 2)
                        : Collections.emptyMap();
        Set<String> split = new HashSet<>();
        for (String key : entries.keySet()) {
            String pkg = HuaweiEntry.find(key).pkg();
            split.add(pkg);
            if (!choices.flag("hidden:" + key)
                    && !choices.flag("hidden:" + pkg)
                    && (action != 2 || allowed.contains(pkg))) visible.add(key);
        }
        for (String pkg : resolver.targets.keySet()) {
            if (split.contains(pkg) && !(action == 1 && pkg.equals(target))) continue;
            if (!choices.flag("hidden:" + pkg) && (action != 2 || allowed.contains(pkg)))
                visible.add(pkg);
        }
        filtered = false;
        if (!editing
                && !showAllOnce
                && action != 2
                && resolver.webLink()
                && item.group.equals("Links")
                && choices.flag("focusWeb")) {
            List<String> known = new ArrayList<>();
            for (String key : visible) {
                if (key.equals(target)
                        || choices.flag("fav:" + key)
                        || choices.uses(key) > 0
                        || entries.containsKey(key)) known.add(key);
            }
            if (!known.isEmpty() && known.size() < visible.size()) {
                visible.retainAll(known);
                filtered = true;
            }
        }
        distinguishLabels();
        Collections.sort(
                visible,
                (a, b) -> {
                    boolean fa = choices.flag("fav:" + a), fb = choices.flag("fav:" + b);
                    if (fa != fb) return fa ? -1 : 1;
                    if (fa && choices.favoriteRank(a) != choices.favoriteRank(b))
                        return choices.favoriteRank(a) < choices.favoriteRank(b) ? -1 : 1;
                    if (choices.sort() == Choices.SMART
                            && resolver.matchesType(a) != resolver.matchesType(b))
                        return resolver.matchesType(a) ? -1 : 1;
                    long x = choices.rank(a), y = choices.rank(b);
                    if (x != y) return x < y ? -1 : 1;
                    return label(a).compareToIgnoreCase(label(b));
                });
        boolean grid = choices.grid();
        Map<String, String> eligible = new LinkedHashMap<>();
        for (String pkg : visible)
            if (!entries.containsKey(pkg) && resolver.targets.containsKey(pkg))
                eligible.put(pkg, label(pkg));
        quick =
                new QuickAccess(
                        this,
                        choices,
                        item,
                        resolver.webLink(),
                        eligible,
                        picked -> open(picked.iterator().next()),
                        this::pauseTimer,
                        this::render);
        quickInOptions = false;
        style = new SelectorStyle(this, choices, editing);
        compact = style.compact;
        int windowWidth = windowWidthDp();
        int width =
                Math.min(
                        dp(AdaptiveLayout.panelWidthDp(windowWidth, choices.setting("width"))),
                        dp(windowWidth));
        int inset = compact ? 8 : 12;
        LinearLayout sheet = box(false, inset);
        sheet.setId(R.id.selector_sheet);
        sheet.setBackgroundDrawable(fill(style.panelColor, style.radius));
        if (Build.VERSION.SDK_INT >= 21) sheet.setElevation(dp(8));
        LinearLayout header = box(true, 0);
        LinearLayout titles = box(false, 0);
        TextView title = text(editing ? "Edit apps" : "Open with", style.slim ? 17 : 21, ink, true);
        title.setPadding(dp(8), dp(2), dp(8), 0);
        String summaryText =
                editing
                        ? "Tap to select  ·  Hold and drag to reorder"
                        : item.group
                                + (bypass
                                        ? "  ·  Rule ignored once"
                                        : rule != null
                                                ? "  ·  Rule applied"
                                                : !siteApps.isEmpty()
                                                        ? "  ·  Website app list"
                                                        : !website.isEmpty()
                                                                ? "  ·  Website preference"
                                                                : "")
                                + "  ·  "
                                + visible.size()
                                + (visible.size() == 1 ? " app" : " apps")
                                + (filtered ? " · Filtered" : "");
        TextView summary = text(summaryText, style.slim ? 12 : 13, muted, false);
        summary.setSingleLine(true);
        summary.setEllipsize(TextUtils.TruncateAt.END);
        summary.setPadding(dp(8), 0, dp(8), dp(2));
        titles.addView(title);
        titles.addView(summary);
        grow(header, titles);
        if (!editing && !visible.isEmpty()) {
            TextView search =
                    quietButton(
                            "Search",
                            v -> {
                                stopTimer();
                                searchApps();
                            });
            header.addView(search);
            header.addView(new Space(this), dp(2), 1);
        }
        header.addView(
                quietButton(
                        grid ? "List" : "Grid",
                        v -> {
                            stopTimer();
                            choices.switchLayout();
                            render();
                        }));
        header.addView(new Space(this), dp(2), 1);
        header.addView(
                editing ? button("Done", v -> endEdit()) : quietButton("Options", v -> options()));
        sheet.addView(header);
        compactControls(header);
        if (!lastHidden.isEmpty() && !editing) {
            String undoLabel =
                    lastHidden.size() == 1
                            ? "Undo hiding " + label(lastHidden.get(0))
                            : "Undo hiding " + lastHidden.size() + " apps";
            TextView undo =
                    button(
                            undoLabel,
                            v -> {
                                stopTimer();
                                choices.setFlags(lastHidden, "hidden:", false);
                                lastHidden.clear();
                                render();
                            });
            sheet.addView(undo);
        }
        int mode = choices.setting("preview");
        String caption = mode == 1 ? item.filename : item.preview;
        if (!editing && mode != 0 && !caption.isEmpty()) {
            TextView preview = text(caption, 14, ink, false);
            preview.setSingleLine();
            preview.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            sheet.addView(preview);
        }
        LinearLayout actions = !editing && tools != null ? tools.actions(this::stopTimer) : null;
        if (actions != null) compactControls(actions);
        HarmonyAction harmony =
                !editing && tools != null && action != 2
                        ? HarmonyAction.create(
                                this, tools, choices, item.group, this::stopTimer, this::render)
                        : null;
        if (harmony != null && style.slim) harmony.button.setTextSize(12);
        boolean harmonyTile = harmony != null && harmony.gridIcon && grid && !visible.isEmpty();
        View harmonyBar = null;
        if (harmony != null && !harmonyTile) {
            harmonyBar = harmony.button;
            if (getSharedPreferences("experiments", 0).getBoolean("entries", false)) {
                LinearLayout bar = box(true, 0);
                harmony.button.setPadding(dp(8), dp(5), dp(8), dp(5));
                grow(bar, harmony.button);
                bar.addView(new Space(this), dp(6), 1);
                TextView apps =
                        button(
                                "Apps",
                                v -> {
                                    stopTimer();
                                    tools.harmonyApps(choices);
                                });
                apps.setContentDescription("HarmonyOS apps");
                bar.addView(apps, dp(76), -2);
                harmonyBar = bar;
            }
            if (harmony.above) spaced(sheet, harmonyBar);
        }
        boolean showActions = actions != null && actions.getChildCount() > 0;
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
            apps.setId(android.R.id.list);
            apps.setSaveEnabled(false);
            int gap = style.gap;
            int available = width - dp(2 * inset);
            int requested = choices.setting("columns");
            int fitting =
                    grid
                            ? Choices.columns(
                                    Math.round(
                                            available / getResources().getDisplayMetrics().density),
                                    requested,
                                    getResources().getConfiguration().fontScale)
                            : 1;
            int cellHeight = style.height;
            int display = dp(windowHeightDp());
            int room =
                    display
                            - dp(
                                    (showActions ? 322 : 250)
                                            + (harmony == null || harmonyTile ? 0 : 56));
            int stripHeight = style.stripHeight;
            View shortcuts = editing ? null : quick.bar();
            quickInOptions = shortcuts != null && room < cellHeight + dp(56);
            if (shortcuts != null && !quickInOptions) {
                sheet.addView(shortcuts, -1, dp(52));
                room -= dp(52);
            }
            int pinned = 0;
            if (!editing
                    && choices.flag("favoritesRow")
                    && room >= stripHeight + cellHeight + dp(8)) {
                while (pinned < visible.size() && choices.flag("fav:" + visible.get(pinned)))
                    pinned++;
                if (pinned > 0) {
                    sheet.addView(
                            appStrip(
                                    "Favorites",
                                    visible.subList(0, pinned),
                                    stripHeight,
                                    available),
                            -1,
                            stripHeight + gap);
                    room -= stripHeight + gap;
                }
            }
            List<String> gridKeys = new ArrayList<>(visible.subList(pinned, visible.size()));
            if (!editing
                    && choices.suggestions.enabled()
                    && gridKeys.size() > 1
                    && room >= stripHeight + cellHeight + gap) {
                List<String> suggested =
                        choices.suggestions.forPage(item.origin, gridKeys, choices);
                if (!suggested.isEmpty()) {
                    sheet.addView(
                            appStrip("Suggested apps", suggested, stripHeight, available),
                            -1,
                            stripHeight + gap);
                    room -= stripHeight + gap;
                    gridKeys.removeAll(suggested);
                }
            }
            if (!editing && choices.flag("recentRow") && room >= stripHeight + cellHeight + gap) {
                List<String> recent = choices.recent(gridKeys);
                if (!recent.isEmpty()) {
                    sheet.addView(
                            appStrip("Recent apps", recent, stripHeight, available),
                            -1,
                            stripHeight + gap);
                    room -= stripHeight + gap;
                }
            }
            final int count = gridKeys.size() + (harmonyTile ? 1 : 0);
            int cols =
                    grid
                            ? AdaptiveLayout.gridColumns(
                                    count, fitting, requested == 0, windowWidth)
                            : 1;
            apps.setNumColumns(cols);
            apps.setHorizontalSpacing(gap);
            apps.setVerticalSpacing(gap);
            if (grid && windowWidth >= AdaptiveLayout.WIDE_DP) {
                int side =
                        AdaptiveLayout.gridSideInset(
                                available, cols, gap, dp(AdaptiveLayout.WIDE_TILE_MAX_DP));
                apps.setPadding(side, 0, side, 0);
            }
            apps.setSelector(new ColorDrawable(Color.TRANSPARENT));
            apps.setAdapter(
                    new BaseAdapter() {
                        public int getCount() {
                            return count;
                        }

                        public String getItem(int i) {
                            return harmonyTile && i == count - 1
                                    ? HarmonyAction.TARGET
                                    : gridKeys.get(i);
                        }

                        public long getItemId(int i) {
                            return i;
                        }

                        public View getView(int i, View old, ViewGroup parent) {
                            if (harmonyTile && i == count - 1)
                                return cell(getItem(i), true, false, harmony);
                            return cell(getItem(i), grid, false);
                        }
                    });
            apps.setOnItemClickListener(
                    (p, v, i, id) -> {
                        if (harmonyTile && i == count - 1) {
                            harmony.button.performClick();
                            return;
                        }
                        String pkg = gridKeys.get(i);
                        if (!editing) {
                            open(pkg);
                            return;
                        }
                        if (!selected.add(pkg)) selected.remove(pkg);
                        apps.invalidateViews();
                    });
            if (editing) apps.setOnDragListener((v, e) -> drag(apps, e));
            apps.setOnItemLongClickListener(
                    (p, v, i, id) -> {
                        if (editing)
                            return v.startDrag(
                                    ClipData.newPlainText("order", ""),
                                    new View.DragShadowBuilder(v),
                                    Integer.valueOf(i),
                                    0);
                        if (harmonyTile && i == count - 1) return harmony.button.performLongClick();
                        manage(visible.indexOf(gridKeys.get(i)));
                        return true;
                    });
            apps.setOnTouchListener(this::pauseOnTouch);
            int rows = (count + cols - 1) / cols;
            int cap = display * (32 + choices.setting("height") * 16) / 100;
            int budget = Math.min(cap, room);
            int stride = cellHeight + gap;
            int wholeRows = Math.max(1, (budget + gap) / stride);
            if (!editing && choices.flag("expandable") && rows > 1 && room + gap >= 2 * stride) {
                wholeRows = expanded ? (room + gap) / stride : 1;
                expansionControl(title);
            }
            int height = Math.min(rows, wholeRows) * stride - gap;
            apps.setScrollBarStyle(View.SCROLLBARS_OUTSIDE_OVERLAY);
            if (rows > 0) {
                sheet.addView(apps, -1, height);
                restoreGrid(apps);
            }
        }
        if (harmonyBar != null && !harmony.above) footer(sheet, harmonyBar);
        if (showActions) footer(sheet, actions);
        if (showActions || harmony != null && !harmony.above && !harmonyTile)
            sheet.setPadding(dp(inset), dp(inset), dp(inset), dp(8));
        if (editing) {
            LinearLayout bar = box(true, 0);
            grow(bar, button("Pin", v -> batch("fav:", true)));
            bar.addView(new Space(this), dp(6), 1);
            grow(bar, button("Unpin", v -> batch("fav:", false)));
            bar.addView(new Space(this), dp(6), 1);
            grow(bar, button("Hide selected", v -> batch("hidden:", true)));
            spaced(sheet, bar);
        }
        boolean preferHarmony =
                rule == null && harmony != null && HarmonyAction.TARGET.equals(target);
        if (action == 1
                && !suspended
                && !entries.containsKey(target)
                && (preferHarmony || Choices.auto(target, visible))) {
            Runnable launch =
                    () -> {
                        if (preferHarmony) {
                            stopTimer();
                            harmony.prompt();
                        } else if (rule != null
                                || target.equals(
                                        website.isEmpty()
                                                ? choices.effectiveTarget()
                                                : choices.website(item))) open(target);
                        else stopTimer();
                    };
            int seconds = choices.prefs.getInt(choices.prefix + "delay", 3);
            if (seconds == 0 && !preferHarmony) {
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
                            String targetLabel =
                                    preferHarmony
                                            ? getString(R.string.harmony_confirm)
                                            : resolver.targets.get(target).label;
                            cancel.setText(
                                    getString(
                                            R.string.countdown_tick,
                                            targetLabel,
                                            (ms + 999) / 1000));
                        }

                        public void onFinish() {
                            if (!suspended) launch.run();
                        }
                    }.start();
        }
        setContentView(sheet);
        Window window = getWindow();
        window.setLayout(width, -2);
        WindowManager.LayoutParams lp = window.getAttributes();
        int position = choices.setting("position");
        lp.gravity =
                Gravity.CENTER_HORIZONTAL
                        | (position == 1
                                ? Gravity.CENTER_VERTICAL
                                : position == 2 ? Gravity.TOP : Gravity.BOTTOM);
        lp.y = position == 1 ? 0 : dp(12);
        lp.dimAmount = style.dim;
        window.setAttributes(lp);
        if (!suspended) {
            sheet.setTranslationY(dp(14));
            sheet.animate().translationY(0).setDuration(150).start();
        }
    }

    private void restoreGrid(GridView apps) {
        int position = pendingScroll, top = pendingScrollTop;
        pendingScroll = -1;
        pendingScrollTop = 0;
        // Row zero at offset zero is already the default. Reapplying it can make GridView
        // request item -1 while the new adapter is still settling.
        if (position < 0 || position == 0 && top == 0) return;
        apps.post(
                () -> {
                    int last = apps.getAdapter() == null ? -1 : apps.getAdapter().getCount() - 1;
                    if (last < 0) return;
                    if (Build.VERSION.SDK_INT >= 21)
                        apps.setSelectionFromTop(Math.min(position, last), top);
                    else apps.setSelection(Math.min(position, last));
                });
    }

    private void compactControls(LinearLayout row) {
        if (!style.slim) return;
        for (int i = 0; i < row.getChildCount(); i++) {
            View v = row.getChildAt(i);
            if (v instanceof TextView && v.isClickable()) style.control((TextView) v);
        }
    }

    private void footer(LinearLayout sheet, View actions) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(style.slim ? 2 : 4);
        sheet.addView(actions, params);
    }

    private boolean pauseOnTouch(View view, MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN && timer != null) pauseTimer();
        return false;
    }

    // Swipes call performClick; keyboard and accessibility clicks use the same listener.
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private void expansionControl(TextView title) {
        title.setText(expanded ? "Collapse" : "Expand");
        title.setTextColor(accent);
        title.setMinHeight(dp(48));
        title.setFocusable(true);
        title.setOnClickListener(
                v -> {
                    stopTimer();
                    expanded = !expanded;
                    render();
                });
        title.setOnTouchListener(
                new View.OnTouchListener() {
                    float start;

                    public boolean onTouch(View v, MotionEvent e) {
                        switch (e.getActionMasked()) {
                            case MotionEvent.ACTION_DOWN:
                                stopTimer();
                                start = e.getRawY();
                                v.setPressed(true);
                                break;
                            case MotionEvent.ACTION_UP:
                                v.setPressed(false);
                                float dy = e.getRawY() - start;
                                if ((Math.abs(dy) < dp(12)
                                                && e.getX() >= 0
                                                && e.getX() < v.getWidth())
                                        || (expanded ? dy > dp(36) : dy < -dp(36)))
                                    v.performClick();
                                break;
                            case MotionEvent.ACTION_CANCEL:
                                v.setPressed(false);
                                break;
                        }
                        return true;
                    }
                });
    }

    private View appStrip(String name, List<String> keys, int height, int available) {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setContentDescription(name);
        LinearLayout strip = box(true, 0);
        scroll.addView(strip);
        if (name.equals("Suggested apps")) strip.addView(text("Suggested", 13, accent, true));
        int slot =
                available
                        / Math.max(
                                1,
                                available
                                        / (style.iconsOnly
                                                ? style.stripHeight + style.gap
                                                : dp(88)));
        for (int i = 0; i < keys.size(); i++) {
            String key = keys.get(i);
            int index = visible.indexOf(key);
            View favorite = cell(key, true, true);
            favorite.setFocusable(true);
            favorite.setOnTouchListener(this::pauseOnTouch);
            favorite.setOnClickListener(v -> open(key));
            favorite.setOnLongClickListener(
                    v -> {
                        manage(index);
                        return true;
                    });
            if (i > 0) strip.addView(new Space(this), style.gap, 1);
            strip.addView(favorite, slot - style.gap, height);
        }
        return scroll;
    }

    private View cell(String pkg, boolean grid, boolean pinnedRow) {
        return cell(pkg, grid, pinnedRow, null);
    }

    private View cell(String pkg, boolean grid, boolean pinnedRow, HarmonyAction harmony) {
        boolean system = harmony != null;
        String label = system ? "HarmonyOS" : label(pkg);
        boolean fav = !system && choices.flag("fav:" + pkg);
        boolean checked = editing && selected.contains(pkg);
        View row =
                style.cell(
                        label,
                        system
                                ? harmony.button.getCompoundDrawables()[0]
                                : icon(pkg, style.iconSize, icons.get(choices.prefix + pkg)),
                        grid,
                        pinnedRow,
                        fav,
                        checked,
                        system);
        row.setLayoutParams(new AbsListView.LayoutParams(-1, style.height));
        return row;
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        icons.result(request, result, data);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        icons.save(state);
        rememberScroll();
        state.putBoolean("bypass", bypass);
        state.putBoolean("ignoreSite", ignoreSite);
        state.putBoolean("expanded", expanded);
        state.putBoolean("showAllOnce", showAllOnce);
        state.putBoolean("editing", editing);
        state.putStringArrayList("selected", new ArrayList<>(selected));
        state.putStringArrayList("lastHidden", new ArrayList<>(lastHidden));
        state.putInt("scroll", pendingScroll);
        state.putInt("scrollTop", pendingScrollTop);
        super.onSaveInstanceState(state);
    }

    @Override
    public void onBackPressed() {
        if (editing) endEdit();
        else super.onBackPressed();
    }

    private void endEdit() {
        selected.clear();
        editing = false;
        render();
    }

    private void batch(String key, boolean on) {
        if (selected.isEmpty()) {
            notice("Select one or more apps");
            return;
        }
        choices.setFlags(selected, key, on);
        if ("hidden:".equals(key)) {
            lastHidden.clear();
            lastHidden.addAll(selected);
        }
        endEdit();
    }

    private boolean drag(GridView apps, DragEvent e) {
        if (!(e.getLocalState() instanceof Integer)) return false;
        int y = (int) e.getY();
        if (e.getAction() == DragEvent.ACTION_DRAG_LOCATION) {
            if (y < dp(24)) apps.smoothScrollBy(-dp(40), 100);
            if (y > apps.getHeight() - dp(24)) apps.smoothScrollBy(dp(40), 100);
        }
        if (e.getAction() == DragEvent.ACTION_DROP) {
            int from = (Integer) e.getLocalState(), to = apps.pointToPosition((int) e.getX(), y);
            if (to < 0 || from == to) return true;
            move(from, to);
            render();
            GridView reordered = findViewById(android.R.id.list);
            if (reordered != null) reordered.setSelection(to);
        }
        return true;
    }

    private void move(int from, int to) {
        if (choices.flag("fav:" + visible.get(from)) != choices.flag("fav:" + visible.get(to))) {
            notice("Pinned apps stay first. Move within the same group.");
            return;
        }
        choices.move(visible, from, to - from);
    }

    private void rename(String pkg) {
        String key = choices.prefix + "name:" + pkg;
        EditText field = new EditText(this);
        field.setHint("Custom name");
        field.setSingleLine();
        field.setFilters(
                new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(40)});
        field.setText(choices.prefs.getString(key, ""));
        new AlertDialog.Builder(this)
                .setTitle("Rename for " + item.group)
                .setMessage(resolver.targets.get(pkg).label + "\n" + pkg)
                .setView(field)
                .setNegativeButton("Cancel", null)
                .setNeutralButton(
                        "Reset",
                        (d, i) -> {
                            choices.prefs.edit().remove(key).apply();
                            render();
                        })
                .setPositiveButton(
                        "Save",
                        (d, i) -> {
                            String name = field.getText().toString().trim();
                            if (!Choices.validName(name)) {
                                notice("Enter a name or use Reset");
                                return;
                            }
                            choices.prefs.edit().putString(key, name).apply();
                            render();
                        })
                .show();
    }

    private void manage(int index) {
        stopTimer();
        String pkg = visible.get(index);
        List<String> actions = new ArrayList<>();
        actions.add(choices.flag("fav:" + pkg) ? "Remove favorite" : "Add favorite");
        actions.add("Hide for " + item.group);
        HuaweiEntry entry = HuaweiEntry.find(pkg);
        actions.add(entry == null ? "Auto-open for " + item.group : "Change name or icon");
        if (entry == null) actions.add("Quick access");
        if (index > 0) actions.add("Move earlier");
        if (index + 1 < visible.size()) actions.add("Move later");
        if (entry == null) {
            actions.add("Rename app");
            actions.add("Custom icon");
            if (resolver.webLink()) actions.add("Opening mode");
            actions.add("Remember for " + item.group);
            actions.add("Create rule");
        }
        new AlertDialog.Builder(this)
                .setTitle(
                        displayLabels.containsKey(pkg)
                                        || icons.get(choices.prefix + pkg) != null
                                        || choices.prefs.contains(choices.prefix + "name:" + pkg)
                                ? label(pkg) + "\n" + (entry == null ? pkg : entry.title)
                                : label(pkg))
                .setItems(
                        actions.toArray(new String[0]),
                        (d, i) -> {
                            if (i == 0) choices.toggle("fav:" + pkg);
                            else if (i == 1) {
                                choices.setFlags(Collections.singleton(pkg), "hidden:", true);
                                lastHidden.clear();
                                lastHidden.add(pkg);
                            } else if (i == 2 && entry != null) entry.customize(this, this::render);
                            else if (i == 2) {
                                choices.remember("", 0);
                                choices.prefs
                                        .edit()
                                        .putString(choices.prefix + "target", pkg)
                                        .apply();
                            } else if (actions.get(i).equals("Quick access")) quick.configure(pkg);
                            else if (actions.get(i).equals("Rename app")) rename(pkg);
                            else if (actions.get(i).equals("Custom icon"))
                                icons.choose(choices.prefix + pkg, pkg);
                            else if (actions.get(i).equals("Opening mode"))
                                new AlertDialog.Builder(this)
                                        .setTitle(label(pkg) + " · " + item.group + " links")
                                        .setSingleChoiceItems(
                                                Resolver.MODES,
                                                choices.mode(pkg),
                                                (dialog, mode) -> {
                                                    choices.prefs
                                                            .edit()
                                                            .putInt(
                                                                    choices.prefix + "mode:" + pkg,
                                                                    mode)
                                                            .apply();
                                                    dialog.dismiss();
                                                })
                                        .show();
                            else if (actions.get(i).startsWith("Remember for")) {
                                int[] minutes = {5, 15, 60, Choices.MAX_TEMPORARY_MINUTES};
                                new AlertDialog.Builder(this)
                                        .setTitle(
                                                "Auto-open "
                                                        + item.group
                                                        + " in "
                                                        + label(pkg)
                                                        + " unless a rule matches")
                                        .setItems(
                                                new String[] {
                                                    "5 minutes", "15 minutes", "1 hour", "4 hours"
                                                },
                                                (dialog, n) -> {
                                                    open(pkg, minutes[n]);
                                                })
                                        .show();
                            } else if (actions.get(i).equals("Create rule")) quickRule(pkg);
                            else
                                move(
                                        index,
                                        index + (actions.get(i).equals("Move earlier") ? -1 : 1));
                        })
                .show()
                .setOnDismissListener(d -> render());
    }

    private void searchApps() {
        LinearLayout panel = box(false, 12);
        EditText query = new EditText(this);
        query.setHint("Name or package");
        query.setSingleLine();
        panel.addView(query);
        ListView list = new ListView(this);
        panel.addView(list, -1, dp(280));
        AlertDialog dialog =
                new AlertDialog.Builder(this).setTitle("Search apps").setView(panel).create();
        List<String> matches = new ArrayList<>();
        ArrayAdapter<String> rows = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
        list.setAdapter(rows);
        query.addTextChangedListener(
                new android.text.TextWatcher() {
                    public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

                    public void onTextChanged(CharSequence s, int a, int b, int c) {}

                    public void afterTextChanged(android.text.Editable s) {
                        String term = Routing.lower(s.toString().trim());
                        matches.clear();
                        rows.setNotifyOnChange(false);
                        rows.clear();
                        for (String key : visible) {
                            if (Routing.lower(label(key) + " " + key).contains(term)) {
                                matches.add(key);
                                rows.add(label(key));
                            }
                        }
                        rows.notifyDataSetChanged();
                    }
                });
        query.setText("");
        list.setOnItemClickListener(
                (p, v, i, id) -> {
                    dialog.dismiss();
                    open(matches.get(i));
                });
        dialog.show();
    }

    private void quickRule(String pkg) {
        startActivity(
                new Intent(this, QuickRuleActivity.class)
                        .putExtra("apps", pkg)
                        .putExtra("group", item.group)
                        .putExtra("host", item.authority)
                        .putExtra("ext", item.ext)
                        .putExtra("mime", item.ext.isEmpty() ? item.mime : "")
                        .putStringArrayListExtra(
                                "packages", new ArrayList<>(resolver.targets.keySet())));
    }

    private void options() {
        stopTimer();
        Map<String, Runnable> actions = new LinkedHashMap<>();
        actions.put("Edit apps", () -> editing = true);
        if (filtered) actions.put("Show all once", () -> showAllOnce = true);
        actions.put(
                "Customize selector",
                () -> new SelectorControls(this, choices, item.group, this::render).show());
        if (quickInOptions) actions.put("Quick access", quick::show);
        if (!visible.isEmpty()) actions.put("Search apps", this::searchApps);
        actions.put(compact ? "Standard mode" : "Compact mode", () -> choices.toggle("compact"));
        if (SystemTools.enabled(this, getIntent())) {
            SystemTools tools = new SystemTools(this, item, resolver.targets.keySet());
            JSONObject rule = bypass ? null : choices.match(item);
            if (rule == null || rule.optInt("action") != 2)
                actions.put("HarmonyOS apps", () -> tools.harmonyApps(choices));
            actions.put("System tools", tools::show);
        }
        actions.put("Create rule", () -> quickRule(""));
        if (!bypass && choices.match(item) != null)
            actions.put("Ignore rule once", () -> bypass = true);
        else if (!bypass
                && !ignoreSite
                && (resolver.webLink()
                        && (!choices.website(item).isEmpty() || !choices.siteList(item).isEmpty())))
            actions.put("Ignore website once", () -> ignoreSite = true);
        actions.put("Hidden apps", () -> hiddenApps(choices, this::render));
        actions.put(
                "Always ask",
                () -> {
                    choices.remember("", 0);
                    choices.prefs.edit().remove(choices.prefix + "target").apply();
                });
        actions.put(
                "Sort apps",
                () ->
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
                                .show());
        actions.put(
                "Restore hidden apps",
                () -> {
                    choices.restore(false);
                    lastHidden.clear();
                });
        actions.put(
                "Settings and rules",
                () ->
                        startActivity(
                                new Intent(this, HandlerListActivity.class)
                                        .putExtra("group", item.group)));
        String[] labels = actions.keySet().toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle(item.group)
                .setItems(labels, (d, i) -> actions.get(labels[i]).run())
                .show()
                .setOnDismissListener(d -> render());
    }
}
