package com.aboutmycode.betteropenwith;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.view.*;
import android.widget.*;

abstract class Surface extends Activity {
    int paper, tile, ink, muted, accent, tint;
    boolean dark;

    void theme(boolean dialog) {
        int mode = getSharedPreferences("selector", 0).getInt("theme", 0);
        dark =
                mode == 2
                        || mode == 0
                                && (getResources().getConfiguration().uiMode & 48)
                                        == Configuration.UI_MODE_NIGHT_YES;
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
        paper = dark ? 0xff151d1e : 0xfff2f6f5;
        tile = dark ? 0xff232e30 : 0xffffffff;
        ink = dark ? 0xfff2f7f6 : 0xff152727;
        muted = dark ? 0xffb6c7c6 : 0xff506463;
        accent = dark ? 0xff94e6d1 : 0xff086858;
        tint = dark ? 0xff254c45 : 0xffd7f3e9;
    }

    int dp(int n) {
        return Math.round(n * getResources().getDisplayMetrics().density);
    }

    GradientDrawable fill(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(radius));
        bg.setColor(color);
        return bg;
    }

    void touch(View v, int color) {
        StateListDrawable bg = new StateListDrawable();
        bg.addState(
                new int[] {android.R.attr.state_pressed}, fill(dark ? 0xff42665f : 0xffbde3da, 16));
        bg.addState(new int[] {}, fill(color, 16));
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
}
