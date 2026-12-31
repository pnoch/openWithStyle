package com.aboutmycode.betteropenwith;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.view.*;
import android.widget.*;

import java.util.*;

abstract class Surface extends Activity {
    int paper, tile, ink, muted, accent, tint;
    boolean dark, harmonyStyle;
    private int themeMode;
    private String customAccent;

    boolean paletteChanged() {
        android.content.SharedPreferences prefs = getSharedPreferences("selector", 0);
        return dark != prefersDark()
                || themeMode != prefs.getInt("theme", 0)
                || !customAccent.equals(prefs.getString("accent", ""));
    }

    boolean prefersDark() {
        int mode = getSharedPreferences("selector", 0).getInt("theme", 0);
        return mode == 2
                || mode == 6
                || mode == 3
                || (mode == 0 || mode == 4)
                        && (getResources().getConfiguration().uiMode
                                        & Configuration.UI_MODE_NIGHT_MASK)
                                == Configuration.UI_MODE_NIGHT_YES;
    }

    void theme(boolean dialog) {
        dark = prefersDark();
        themeMode = getSharedPreferences("selector", 0).getInt("theme", 0);
        customAccent = getSharedPreferences("selector", 0).getString("accent", "");
        harmonyStyle = themeMode >= 4;
        if (Build.VERSION.SDK_INT >= 21) {
            if (dialog)
                setTheme(
                        dark
                                ? android.R.style.Theme_Material_Dialog_NoActionBar
                                : android.R.style.Theme_Material_Light_Dialog_NoActionBar);
            else
                setTheme(
                        dark
                                ? android.R.style.Theme_Material_NoActionBar
                                : android.R.style.Theme_Material_Light_NoActionBar);
        } else if (dialog)
            setTheme(
                    dark
                            ? android.R.style.Theme_Holo_Dialog_NoActionBar
                            : android.R.style.Theme_Holo_Light_Dialog_NoActionBar);
        else
            setTheme(
                    dark
                            ? android.R.style.Theme_Holo_NoActionBar
                            : android.R.style.Theme_Holo_Light_NoActionBar);
        paper = dark ? 0xff101619 : 0xfff4f7f8;
        tile = dark ? 0xff1e292d : 0xffffffff;
        ink = dark ? 0xfff2f7f6 : 0xff152727;
        muted = dark ? 0xffb6c7c6 : 0xff506463;
        accent = dark ? 0xff94e6d1 : 0xff086858;
        tint = dark ? 0xff19453e : 0xffd9f4ea;
        if (themeMode == 3) {
            paper = Color.BLACK;
            tile = 0xff121212;
        }
        if (harmonyStyle) {
            paper = dark ? 0xff111216 : 0xfff1f3f5;
            tile = dark ? 0xff23242a : Color.WHITE;
            ink = dark ? 0xfffafaff : 0xff17191d;
            accent = dark ? 0xffa6cbff : 0xff004ea8;
            tint = dark ? 0xff19345c : 0xffdeebff;
        }
        if (!customAccent.isEmpty()) {
            int chosen = Color.parseColor("#" + customAccent);
            tint = blend(paper, chosen, dark ? .16f : .12f);
            accent = chosen;
            for (int i = 1;
                    i <= 20
                            && (contrast(accent, tint) < 4.5
                                    || contrast(accent, paper) < 4.5
                                    || contrast(accent, tile) < 4.5);
                    i++) accent = blend(chosen, dark ? Color.WHITE : Color.BLACK, i / 20f);
        }
        if (!dialog && Build.VERSION.SDK_INT >= 23) {
            getWindow().setStatusBarColor(paper);
            getWindow()
                    .getDecorView()
                    .setSystemUiVisibility(dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
    }

    private static int blend(int a, int b, float t) {
        return Color.rgb(
                Math.round(Color.red(a) * (1 - t) + Color.red(b) * t),
                Math.round(Color.green(a) * (1 - t) + Color.green(b) * t),
                Math.round(Color.blue(a) * (1 - t) + Color.blue(b) * t));
    }

    private static double channel(int value) {
        double x = value / 255.0;
        return x <= .04045 ? x / 12.92 : Math.pow((x + .055) / 1.055, 2.4);
    }

    private static double luminance(int c) {
        return .2126 * channel(Color.red(c))
                + .7152 * channel(Color.green(c))
                + .0722 * channel(Color.blue(c));
    }

    private static double contrast(int a, int b) {
        double x = luminance(a), y = luminance(b);
        return (Math.max(x, y) + .05) / (Math.min(x, y) + .05);
    }

    int dp(int n) {
        return Math.round(n * getResources().getDisplayMetrics().density);
    }

    int windowWidthDp() {
        int width = getResources().getConfiguration().screenWidthDp;
        return width > 0
                ? width
                : Math.round(
                        getResources().getDisplayMetrics().widthPixels
                                / getResources().getDisplayMetrics().density);
    }

    int windowHeightDp() {
        int height = getResources().getConfiguration().screenHeightDp;
        return height > 0
                ? height
                : Math.round(
                        getResources().getDisplayMetrics().heightPixels
                                / getResources().getDisplayMetrics().density);
    }

    void centerContent(LinearLayout body, int maxWidthDp) {
        int pad = Math.max(dp(16), (dp(windowWidthDp()) - dp(maxWidthDp)) / 2);
        body.setPadding(pad, dp(22), pad, dp(36));
    }

    GradientDrawable fill(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(radius));
        bg.setColor(color);
        return bg;
    }

    void touch(View v, int color) {
        int radius = harmonyStyle ? 22 : 16;
        int pressed = blend(tint, accent, .18f);
        if (Build.VERSION.SDK_INT >= 21) {
            v.setBackgroundDrawable(
                    new RippleDrawable(
                            ColorStateList.valueOf(pressed),
                            fill(color, radius),
                            fill(Color.WHITE, radius)));
            return;
        }
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[] {android.R.attr.state_pressed}, fill(pressed, radius));
        bg.addState(new int[] {}, fill(color, radius));
        v.setBackgroundDrawable(bg);
    }

    LinearLayout box(boolean horizontal, int pad) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(horizontal ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(dp(pad), dp(pad), dp(pad), dp(pad));
        return b;
    }

    TextView text(String label, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(label);
        v.setTextSize(size);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setPadding(dp(8), dp(6), dp(8), dp(6));
        return v;
    }

    TextView button(String label, View.OnClickListener click) {
        TextView v = text(label, 14, accent, true);
        v.setGravity(Gravity.CENTER);
        v.setMinHeight(dp(48));
        v.setMinWidth(dp(48));
        touch(v, tint);
        v.setOnClickListener(click);
        v.setFocusable(true);
        return v;
    }

    TextView quietButton(String label, View.OnClickListener click) {
        TextView v = text(label, 13, accent, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(12), 0, dp(12), 0);
        v.setMinHeight(dp(48));
        v.setMinWidth(dp(48));
        touch(v, Color.TRANSPARENT);
        v.setOnClickListener(click);
        v.setFocusable(true);
        return v;
    }

    void grow(LinearLayout parent, View v) {
        parent.addView(v, new LinearLayout.LayoutParams(0, -2, 1));
    }

    void spaced(LinearLayout parent, View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(8);
        parent.addView(v, lp);
    }

    void notice(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    Drawable icon(String pkg, int size) {
        return icon(pkg, size, null);
    }

    private static final int ICON_CACHE_LIMIT = 96;
    private static final LinkedHashMap<String, Bitmap> ICON_CACHE = new LinkedHashMap<>();

    private static Bitmap cachedIcon(String key) {
        synchronized (ICON_CACHE) {
            return ICON_CACHE.get(key);
        }
    }

    private static void cacheIcon(String key, Bitmap image) {
        synchronized (ICON_CACHE) {
            ICON_CACHE.put(key, image);
            if (ICON_CACHE.size() > ICON_CACHE_LIMIT) {
                Iterator<String> oldest = ICON_CACHE.keySet().iterator();
                if (oldest.hasNext()) {
                    oldest.next();
                    oldest.remove();
                }
            }
        }
    }

    Drawable icon(String pkg, int size, Drawable source) {
        HuaweiEntry entry = HuaweiEntry.find(pkg);
        String cacheKey = null;
        try {
            if (source == null) {
                if (entry == null) {
                    android.content.pm.PackageInfo info =
                            getPackageManager().getPackageInfo(pkg, 0);
                    cacheKey = pkg + "|" + size + "|" + tile + "|" + info.lastUpdateTime;
                    source = getPackageManager().getApplicationIcon(info.applicationInfo);
                } else {
                    int iconId = entry.icon(this);
                    cacheKey =
                            pkg
                                    + "|"
                                    + size
                                    + "|"
                                    + tile
                                    + "|"
                                    + entry.name()
                                    + "."
                                    + entry.color()
                                    + "."
                                    + iconId;
                    source = getResources().getDrawable(iconId);
                }
                Bitmap cached = cachedIcon(cacheKey);
                if (cached != null) return new BitmapDrawable(getResources(), cached);
            }
        } catch (PackageManager.NameNotFoundException missing) {
            source = getPackageManager().getDefaultActivityIcon();
            cacheKey = null;
        }
        Bitmap image = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(entry == null ? tile : entry.color());
        canvas.drawRoundRect(new RectF(0, 0, size, size), size * .24f, size * .24f, paint);
        int w = Math.max(1, source.getIntrinsicWidth()),
                h = Math.max(1, source.getIntrinsicHeight());
        float scale = (float) size / Math.max(w, h);
        if (entry != null) {
            source = source.mutate();
            source.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
            scale *= .78f;
        }
        int dx = (size - Math.round(w * scale)) / 2, dy = (size - Math.round(h * scale)) / 2;
        source.setBounds(dx, dy, size - dx, size - dy);
        source.draw(canvas);
        // Clip the entire icon, including square legacy bitmaps.
        Bitmap rounded = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        paint.setShader(new BitmapShader(image, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        new Canvas(rounded)
                .drawRoundRect(new RectF(0, 0, size, size), size * .24f, size * .24f, paint);
        if (cacheKey != null) cacheIcon(cacheKey, rounded);
        return new BitmapDrawable(getResources(), rounded);
    }

    interface Selection {
        void accept(Set<String> packages);
    }

    void picker(
            String title,
            List<String> packages,
            Collection<String> current,
            boolean multiple,
            String apply,
            Selection done) {
        if (packages.isEmpty()) {
            notice("No apps available");
            return;
        }
        Set<String> picked = new LinkedHashSet<>(current);
        ListView list = new ListView(this);
        list.setChoiceMode(multiple ? ListView.CHOICE_MODE_MULTIPLE : ListView.CHOICE_MODE_SINGLE);
        list.setAdapter(
                new BaseAdapter() {
                    public int getCount() {
                        return packages.size();
                    }

                    public String getItem(int i) {
                        return packages.get(i);
                    }

                    public long getItemId(int i) {
                        return i;
                    }

                    public View getView(int i, View recycled, ViewGroup parent) {
                        CheckedTextView row =
                                (CheckedTextView)
                                        (recycled == null
                                                ? getLayoutInflater()
                                                        .inflate(
                                                                multiple
                                                                        ? android.R.layout
                                                                                .simple_list_item_multiple_choice
                                                                        : android.R.layout
                                                                                .simple_list_item_single_choice,
                                                                parent,
                                                                false)
                                                : recycled);
                        String pkg = getItem(i);
                        try {
                            row.setText(
                                    getPackageManager()
                                            .getApplicationInfo(pkg, 0)
                                            .loadLabel(getPackageManager()));
                        } catch (PackageManager.NameNotFoundException missing) {
                            HuaweiEntry entry = HuaweiEntry.find(pkg);
                            row.setText(entry == null ? pkg : entry.label(Surface.this));
                        }
                        row.setCompoundDrawablePadding(dp(12));
                        row.setCompoundDrawablesWithIntrinsicBounds(
                                icon(pkg, dp(34)), null, null, null);
                        row.setTextColor(ink);
                        row.setTextSize(16);
                        row.setMinHeight(dp(58));
                        row.setChecked(picked.contains(pkg));
                        return row;
                    }
                });
        for (int i = 0; i < packages.size(); i++)
            if (picked.contains(packages.get(i))) list.setItemChecked(i, true);
        AlertDialog.Builder builder =
                new AlertDialog.Builder(this)
                        .setTitle(title)
                        .setView(list)
                        .setNegativeButton("Cancel", null);
        if (multiple) builder.setPositiveButton(apply, (d, i) -> done.accept(picked));
        AlertDialog dialog = builder.show();
        list.setOnItemClickListener(
                (p, v, i, id) -> {
                    String pkg = packages.get(i);
                    if (!multiple) {
                        dialog.dismiss();
                        done.accept(Collections.singleton(pkg));
                    } else if (list.isItemChecked(i)) picked.add(pkg);
                    else picked.remove(pkg);
                });
    }

    void hiddenApps(Choices choices, Runnable refresh) {
        picker(
                "Hidden apps · " + choices.prefix.replace("/", ""),
                choices.hidden(),
                Collections.emptyList(),
                true,
                "Restore selected",
                picked -> {
                    choices.setFlags(picked, "hidden:", false);
                    refresh.run();
                });
    }
}
