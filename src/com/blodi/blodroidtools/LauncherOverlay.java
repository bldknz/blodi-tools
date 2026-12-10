package com.blodi.blodroidtools;

import android.graphics.Outline;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Collections;

/**
 * Simulated launcher focused on open/close animations. It is deliberately tiny: one wallpaper,
 * 16 icons and a small pool of window views. A window opens by growing a rounded clip from the
 * icon's rectangle to the full screen (no layout passes, no big bitmaps), driven by its own spring.
 * Windows are independent, so apps can open and close in parallel. The side-bar on the right edge
 * of a window closes it, by dragging it left or tapping it.
 */
public class LauncherOverlay extends FrameLayout implements Choreographer.FrameCallback {
    private static final String[] NAMES = {"Sensors", "Compass", "Weather", "Health", "Steps", "Battery",
            "Thermo", "Humidity", "Gauge", "Radar", "Motion", "Memory"};
    private static final int[] ICONS = {R.drawable.ic_motion, R.drawable.ic_compass, R.drawable.ic_sun,
            R.drawable.ic_heart, R.drawable.ic_walk, R.drawable.ic_battery, R.drawable.ic_thermo,
            R.drawable.ic_drop, R.drawable.ic_gauge, R.drawable.ic_radar, R.drawable.ic_rotate, R.drawable.ic_memory};
    private static final String[] DOCK_NAMES = {"Tools", "About", "Settings", "Tasks"};
    private static final int[] DOCK_ICONS = {R.drawable.ic_tab_tools, R.drawable.ic_tab_about,
            R.drawable.ic_tab_settings, R.drawable.ic_check};

    /** Rounded-rect clip that the spring animates. */
    private static class Clip extends ViewOutlineProvider {
        float l, t, r, b, rad;
        public void getOutline(View v, Outline o) { o.setRoundRect((int) l, (int) t, (int) r, (int) b, rad); }
    }

    private static final int POOL = 4;

    /** One app window with its own spring, so several can animate at once. */
    private class AppWin {
        final FrameLayout win, strip;
        final ImageView splash;
        final LinearLayout content;
        final TextView title;
        final Spring spring = new Spring(0.0008f);
        final Clip clip = new Clip();
        int idx = -1;
        float il, it, ir, ib, iconR, iconInner, startX, startP;
        boolean dragging, moved;
        VelocityTracker vt;

        AppWin() {
            win = new FrameLayout(a);
            win.setVisibility(GONE);
            win.setClipToOutline(true);
            win.setOutlineProvider(clip);
            splash = new ImageView(a);
            win.addView(splash, new LayoutParams(bigIcon, bigIcon));
            content = Ui.column(a);
            content.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            title = Ui.text(a, "", 28, 0xFFFFFFFF, 700);
            content.addView(title);
            TextView sub = Ui.text(a, "Simulated app", 14, 0xBFFFFFFF, 400);
            sub.setPadding(0, a.dp(4), 0, a.dp(26));
            content.addView(sub);
            int[] widths = {210, 168, 189};
            for (int w : widths) {
                View bar = new View(a);
                bar.setBackground(Ui.round(0x38FFFFFF, a.dp(7)));
                content.addView(bar, Ui.lpM(a.dp(w), a.dp(14), 0, 0, 0, a.dp(14)));
            }
            TextView tip = Ui.text(a, "Swipe the side-bar left to close", 13, 0x99FFFFFF, 400);
            tip.setPadding(0, a.dp(30), 0, 0);
            content.addView(tip);
            win.addView(content, new LayoutParams(-1, -1));

            strip = new FrameLayout(a);
            View pill = new View(a);
            pill.setBackground(Ui.round(0xB3FFFFFF, a.dp(3)));
            LayoutParams pl = new LayoutParams(a.dp(5), a.dp(88), Gravity.END | Gravity.CENTER_VERTICAL);
            pl.rightMargin = a.dp(9);
            strip.addView(pill, pl);
            LayoutParams sl = new LayoutParams(a.dp(40), a.dp(240), Gravity.END | Gravity.CENTER_VERTICAL);
            sl.rightMargin = a.insetR;
            win.addView(strip, sl);
            strip.addOnLayoutChangeListener(new OnLayoutChangeListener() {
                public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                    // keep Android's back gesture away from the side-bar
                    v.setSystemGestureExclusionRects(Collections.singletonList(new Rect(0, 0, r - l, b - t)));
                }
            });
            strip.setOnTouchListener(new OnTouchListener() {
                public boolean onTouch(View v, MotionEvent e) { return sidebar(AppWin.this, v, e); }
            });
        }
    }

    private final MainActivity a;
    private final Palette p;
    private final FrameLayout home, appLayer;
    private final LinearLayout grid;
    private final TextView hint, exit;
    private final FrameLayout homeBar;
    private final FrameLayout dock;
    private final View blurLayer;
    private final AppWin[] wins = new AppWin[POOL];
    private final int[] colors = new int[16];
    private final int bigIcon;
    private final int slop;
    private int W, H;
    private boolean looping;
    private long last;

    private static float lerp(float x, float y, float t) { return x + (y - x) * t; }
    private static float clamp(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }

    public LauncherOverlay(MainActivity a, Palette p) {
        super(a);
        this.a = a;
        this.p = p;
        bigIcon = a.dp(72);
        slop = ViewConfiguration.get(a).getScaledTouchSlop();
        int[] pal = {p.accent, p.red, p.yellow, p.pink, p.green, p.teal, p.orange, p.indigo, p.teal, p.purple,
                p.purple, p.gray, p.indigo, p.accent, p.green, p.orange};
        if (p.style == Palette.MINIMAL) pal[0] = p.indigo;
        System.arraycopy(pal, 0, colors, 0, 16);
        setClickable(true);

        View wall = new View(a);
        wall.setBackground(new LauncherArt.Wall());
        addView(wall, new LayoutParams(-1, -1));

        home = new FrameLayout(a);
        grid = Ui.column(a);
        for (int r = 0; r < 3; r++) {
            LinearLayout row = Ui.row(a);
            for (int c = 0; c < 4; c++) {
                final int idx = r * 4 + c;
                LinearLayout cell = Ui.column(a);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                cell.setPadding(0, a.dp(8), 0, a.dp(8));
                final View tile = makeTile(colors[idx], ICONS[idx], 60);
                cell.addView(tile, Ui.lp(a.dp(60), a.dp(60)));
                TextView lb = Ui.text(a, NAMES[idx], 11.5f, 0xFFFFFFFF, 500);
                lb.setShadowLayer(3, 0, 1, 0x66000000);
                lb.setPadding(0, a.dp(6), 0, 0);
                cell.addView(lb);
                cell.setClickable(true);
                cell.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) { openApp(idx, tile); }
                });
                row.addView(cell, Ui.lpW(0, -2, 1));
            }
            grid.addView(row, Ui.lp(-1, -2));
        }
        home.addView(grid, new LayoutParams(-1, -2, Gravity.TOP));
        hint = Ui.text(a, "Close apps with the bar at the bottom, the side-bar or Back. Leave with the button on the top right.", 12, 0xB3FFFFFF, 400);
        hint.setGravity(Gravity.CENTER);
        LayoutParams hl = new LayoutParams(-1, -2, Gravity.BOTTOM);
        home.addView(hint, hl);
        // iOS 26 dock: a wide glass pill that really blurs the wallpaper behind it
        dock = new FrameLayout(a);
        dock.setClipToOutline(true);
        dock.setOutlineProvider(new ViewOutlineProvider() {
            public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), a.dp(36)); }
        });
        blurLayer = new View(a);
        blurLayer.setBackground(new LauncherArt.Wall());
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            blurLayer.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(46f, 46f,
                    android.graphics.Shader.TileMode.CLAMP));
        }
        dock.addView(blurLayer, new LayoutParams(a.dp(100), a.dp(100)));
        View tint = new View(a);
        tint.setBackground(new LauncherArt.Panel(a.dp(36)));
        dock.addView(tint, new LayoutParams(-1, -1));
        LinearLayout dockRow = Ui.row(a);
        dockRow.setGravity(Gravity.CENTER_VERTICAL);
        for (int i = 0; i < 4; i++) {
            final int idx = 12 + i;
            final View tile = makeTile(colors[idx], DOCK_ICONS[i], 60);
            tile.setClickable(true);
            tile.setOnClickListener(new OnClickListener() {
                public void onClick(View v) { openApp(idx, tile); }
            });
            FrameLayout cellF = new FrameLayout(a);
            cellF.addView(tile, new LayoutParams(a.dp(60), a.dp(60), Gravity.CENTER));
            dockRow.addView(cellF, Ui.lpW(0, -1, 1));
        }
        dock.addView(dockRow, new LayoutParams(-1, -1));
        dock.addOnLayoutChangeListener(new OnLayoutChangeListener() {
            public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                blurLayer.setTranslationX(-l);
                blurLayer.setTranslationY(-t);
            }
        });
        LayoutParams dl = new LayoutParams(-1, a.dp(86), Gravity.BOTTOM);
        home.addView(dock, dl);
        // The home screen never changes, so keep it cached as one GPU texture. Scaling and
        // fading it is then nearly free, and there is no hitch when an animation starts.
        home.setLayerType(LAYER_TYPE_HARDWARE, null);
        addView(home, new LayoutParams(-1, -1));

        // windows are built up front so opening an app never allocates anything
        appLayer = new FrameLayout(a);
        addView(appLayer, new LayoutParams(-1, -1));
        for (int i = 0; i < POOL; i++) {
            wins[i] = new AppWin();
            appLayer.addView(wins[i].win, new LayoutParams(-1, -1));
        }

        // the only way out of the launcher; always above the apps
        exit = Ui.text(a, "Exit launcher", 13, 0xFFFFFFFF, 600);
        exit.setBackground(new LauncherArt.Panel(a.dp(16)));
        exit.setPadding(a.dp(14), a.dp(7), a.dp(14), a.dp(7));
        exit.setClickable(true);
        exit.setOnClickListener(new OnClickListener() {
            public void onClick(View v) { a.closeLauncher(); }
        });
        addView(exit, new LayoutParams(-2, -2, Gravity.TOP | Gravity.END));

        // the launcher's own home bar: tap it or swipe up to close the app on screen
        homeBar = new FrameLayout(a);
        View pill = new View(a);
        pill.setBackground(Ui.round(0xE6FFFFFF, a.dp(3)));
        homeBar.addView(pill, new LayoutParams(a.dp(130), a.dp(5), Gravity.CENTER));
        homeBar.setOnTouchListener(new OnTouchListener() {
            float y0;
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: y0 = e.getRawY(); return true;
                    case MotionEvent.ACTION_UP:
                        if (y0 - e.getRawY() > slop || Math.abs(y0 - e.getRawY()) <= slop) back();
                        return true;
                }
                return true;
            }
        });
        homeBar.addOnLayoutChangeListener(new OnLayoutChangeListener() {
            public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                v.setSystemGestureExclusionRects(Collections.singletonList(new Rect(0, 0, r - l, b - t)));
            }
        });
        addView(homeBar, new LayoutParams(a.dp(220), a.dp(34), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
        relayout();
    }

    /** Re-applies system insets (they change when the screen is rotated 180 degrees). */
    void relayout() {
        grid.setPadding(a.dp(14) + a.insetL, a.insetT + a.dp(64), a.dp(14) + a.insetR, 0);
        LayoutParams hl = (LayoutParams) hint.getLayoutParams();
        hl.bottomMargin = a.insetB + a.dp(34) + a.dp(86) + a.dp(12);
        hint.setLayoutParams(hl);
        LayoutParams dl = (LayoutParams) dock.getLayoutParams();
        dl.bottomMargin = a.insetB + a.dp(34);
        dl.leftMargin = a.insetL + a.dp(18);
        dl.rightMargin = a.insetR + a.dp(18);
        dock.setLayoutParams(dl);
        LayoutParams bl = (LayoutParams) homeBar.getLayoutParams();
        bl.bottomMargin = a.insetB;
        homeBar.setLayoutParams(bl);
        LayoutParams el = (LayoutParams) exit.getLayoutParams();
        el.topMargin = a.insetT + a.dp(12);
        el.rightMargin = a.insetR + a.dp(14);
        exit.setLayoutParams(el);
        for (AppWin w : wins) {
            LayoutParams sl = (LayoutParams) w.strip.getLayoutParams();
            sl.rightMargin = a.insetR;
            w.strip.setLayoutParams(sl);
        }
    }

    private View makeTile(int color, int iconRes, int sizeDp) {
        final int s = a.dp(sizeDp);
        FrameLayout f = new FrameLayout(a);
        f.setBackground(new LauncherArt.Icon(color));
        f.setElevation(a.dp(5));
        f.setOutlineProvider(new ViewOutlineProvider() {
            public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), v.getWidth() * 0.3f);
                o.setAlpha(0.55f);
            }
        });
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            f.setOutlineSpotShadowColor(0x99000000);
            f.setOutlineAmbientShadowColor(0x55000000);
        }
        ImageView iv = new ImageView(a);
        iv.setImageDrawable(Ui.icon(a, iconRes, 0xFFFFFFFF));
        iv.setAlpha(0.96f);
        f.addView(iv, new LayoutParams(Math.round(s * 0.52f), Math.round(s * 0.52f), Gravity.CENTER));
        return f;
    }

    // ---------------- open / close ----------------

    private AppWin find(int idx) {
        for (AppWin w : wins) if (w.idx == idx) return w;
        return null;
    }

    private void openApp(int idx, View tile) {
        AppWin w = find(idx);
        if (w != null) {
            // same app tapped again while it is closing: turn it around where it is
            if (w.spring.target > 0f) return;
            w.spring.set(300f, 0.96f);
            w.spring.target = 1f;
            w.win.bringToFront();
            startLoop();
            return;
        }
        for (AppWin f : wins) if (f.idx == -1) { w = f; break; }
        if (w == null) return;
        int[] t = new int[2], o = new int[2];
        tile.getLocationOnScreen(t);
        getLocationOnScreen(o);
        w.il = t[0] - o[0];
        w.it = t[1] - o[1];
        w.ir = w.il + tile.getWidth();
        w.ib = w.it + tile.getHeight();
        w.iconR = tile.getWidth() * 0.3f;
        w.iconInner = tile.getWidth() * 0.52f;
        w.idx = idx;
        w.win.setBackgroundColor(Palette.mix(colors[idx], 0xFF000000, 0.22f));
        w.splash.setImageDrawable(Ui.icon(a, idx < 12 ? ICONS[idx] : DOCK_ICONS[idx - 12], 0xFFFFFFFF));
        w.title.setText(idx < 12 ? NAMES[idx] : DOCK_NAMES[idx - 12]);
        layoutWindow(w);
        w.content.setLayerType(LAYER_TYPE_HARDWARE, null);
        w.spring.snap(0);
        w.spring.set(300f, 0.96f);
        w.spring.target = 1f;
        apply(w, 0f);
        w.win.setVisibility(VISIBLE);
        w.win.bringToFront();
        startLoop();
    }

    private void closeWin(AppWin w) {
        if (w.idx == -1) return;
        w.spring.set(340f, 1.0f);
        w.spring.target = 0f;
        startLoop();
    }

    /** Back / home bar: closes the newest open app. It never leaves the launcher. */
    public void back() {
        AppWin top = null;
        int best = -1;
        for (AppWin w : wins) {
            if (w.idx == -1 || w.spring.target <= 0f) continue;
            int z = appLayer.indexOfChild(w.win);
            if (z > best) { best = z; top = w; }
        }
        // with no app open, Back does nothing: the launcher is left with the top-right button
        if (top != null) closeWin(top);
    }

    /** Instantly closes every open app (used when the user presses Home). */
    void closeAllNow() {
        for (AppWin w : wins) {
            if (w.idx == -1) continue;
            w.dragging = false;
            if (w.vt != null) { w.vt.recycle(); w.vt = null; }
            w.spring.snap(0f);
            w.win.setVisibility(GONE);
            w.content.setLayerType(LAYER_TYPE_NONE, null);
            w.idx = -1;
        }
        applyHome(0f);
    }

    private void startLoop() {
        if (looping) return;
        looping = true;
        last = 0;
        Choreographer.getInstance().postFrameCallback(this);
    }

    @Override
    public void doFrame(long nanos) {
        float dt = last == 0 ? 0.016f : Math.min(0.034f, (nanos - last) / 1e9f);
        last = nanos;
        boolean any = false;
        float maxQ = 0f;
        for (AppWin w : wins) {
            if (w.idx == -1) continue;
            if (!w.dragging) {
                w.spring.step(dt);
                apply(w, w.spring.value);
            }
            if (w.dragging || w.spring.isActive()) {
                any = true;
            } else if (w.spring.target <= 0f) {
                w.win.setVisibility(GONE);
                w.content.setLayerType(LAYER_TYPE_NONE, null);
                w.idx = -1;
                continue;
            }
            maxQ = Math.max(maxQ, clamp(w.spring.value, 0f, 1f));
        }
        applyHome(maxQ);
        if (any) Choreographer.getInstance().postFrameCallback(this);
        else looping = false;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        Choreographer.getInstance().removeFrameCallback(this);
        looping = false;
    }

    private void layoutWindow(AppWin w) {
        if (H == 0) return;
        w.content.setPadding(0, Math.round(H * 0.30f + bigIcon / 2f + a.dp(26)), 0, 0);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        W = w;
        H = h;
        LayoutParams bp = (LayoutParams) blurLayer.getLayoutParams();
        bp.width = w;
        bp.height = h;
        blurLayer.setLayoutParams(bp);
        for (AppWin x : wins) {
            layoutWindow(x);
            if (x.idx != -1) {
                x.spring.snap(x.spring.target > 0f ? 1f : 0f);
                apply(x, x.spring.value);
            }
        }
    }

    private void applyHome(float q) {
        float e = q * q * (3f - 2f * q);
        home.setScaleX(1f - 0.08f * e);
        home.setScaleY(1f - 0.08f * e);
        home.setAlpha(1f - 0.55f * e);
    }

    /** One frame for one window: only transforms, a clip and alphas change. */
    private void apply(AppWin w, float pr) {
        if (W == 0) return;
        float g = Math.max(0f, pr), q = Math.min(1f, g);
        w.clip.l = lerp(w.il, 0, g);
        w.clip.t = lerp(w.it, 0, g);
        w.clip.r = lerp(w.ir, W, g);
        w.clip.b = lerp(w.ib, H, g);
        w.clip.rad = lerp(w.iconR, 0, Math.min(1f, g));
        w.win.invalidateOutline();

        float s = lerp(w.iconInner / bigIcon, 1f, g);
        float cx = lerp((w.il + w.ir) / 2f, W / 2f, g), cy = lerp((w.it + w.ib) / 2f, H * 0.30f, g);
        w.splash.setScaleX(s);
        w.splash.setScaleY(s);
        w.splash.setTranslationX(cx - bigIcon / 2f);
        w.splash.setTranslationY(cy - bigIcon / 2f);

        float ca = clamp((q - 0.4f) / 0.4f, 0f, 1f);
        w.content.setAlpha(ca);
        w.content.setScaleX(0.9f + 0.1f * ca);
        w.content.setScaleY(0.9f + 0.1f * ca);
        w.strip.setAlpha(ca);
    }

    // ---------------- side-bar ----------------

    private boolean sidebar(AppWin w, View v, MotionEvent e) {
        float range = W * 0.55f;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                // A closing (or barely open) window must not grab touches: its side-bar sits over
                // the right-hand icons underneath, and those have to stay tappable.
                if (w.idx == -1 || w.spring.target <= 0f || w.spring.value < 0.5f) return false;
                w.dragging = true;
                w.moved = false;
                w.startX = e.getRawX();
                w.startP = clamp(w.spring.value, 0f, 1f);
                w.vt = VelocityTracker.obtain();
                w.vt.addMovement(e);
                v.getParent().requestDisallowInterceptTouchEvent(true);
                w.spring.velocity = 0;
                startLoop();
                return true;
            case MotionEvent.ACTION_MOVE: {
                if (!w.dragging) return false;
                w.vt.addMovement(e);
                float dx = w.startX - e.getRawX();
                if (Math.abs(dx) > slop) w.moved = true;
                float pr = clamp(w.startP - dx / range, 0f, 1f);
                w.spring.value = pr;
                w.spring.target = pr;
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                if (!w.dragging) return false;
                float dx = w.startX - e.getRawX();
                w.vt.addMovement(e);
                w.vt.computeCurrentVelocity(1000);
                float left = -w.vt.getXVelocity();
                w.vt.recycle();
                w.vt = null;
                w.dragging = false;
                boolean tap = !w.moved && e.getActionMasked() == MotionEvent.ACTION_UP;
                boolean close = tap || dx > W * 0.22f || left > 900f;
                w.spring.velocity = tap ? 0f : clamp(-left / range, -8f, 8f);
                w.spring.set(close ? 340f : 320f, close ? 1.0f : 0.86f);
                w.spring.target = close ? 0f : 1f;
                startLoop();
                return true;
            }
        }
        return true;
    }
}
