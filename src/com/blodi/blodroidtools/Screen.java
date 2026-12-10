package com.blodi.blodroidtools;

import android.view.View;

/** One page of the app. Screens are pushed onto a tab's stack, iOS style. */
public abstract class Screen {
    protected final MainActivity a;
    protected final Palette p;
    private View view;

    protected Screen(MainActivity a) {
        this.a = a;
        this.p = a.p;
    }

    public abstract String title();

    protected abstract View build();

    public View view() {
        if (view == null) view = build();
        return view;
    }

    /** Called when the screen becomes visible (start sensors, timers…). */
    public void onShow() {}

    /** Called when the screen is hidden (stop everything). */
    public void onHide() {}

    protected int dp(float v) { return a.dp(v); }
}
