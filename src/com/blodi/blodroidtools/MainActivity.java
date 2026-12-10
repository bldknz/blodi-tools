package com.blodi.blodroidtools;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;

public class MainActivity extends Activity {
    private static final String[] TAB_LABELS = {"Tools", "About", "Settings"};
    private static final int[] TAB_ICONS = {R.drawable.ic_tab_tools, R.drawable.ic_tab_about, R.drawable.ic_tab_settings};

    Palette p;
    private String sig;
    private int tab;
    private GlassRoot root;
    private ScrollView scroll;
    private LinearLayout column;
    private TextView large;
    private FrameLayout holder;
    private TopBar top;
    private TabBar tabs;
    private View tabView;
    private boolean glass;
    private GlassButton back;
    int insetL, insetT, insetR, insetB;
    private LauncherOverlay launcher;
    @SuppressWarnings("unchecked")
    private final ArrayList<Screen>[] stacks = new ArrayList[]{new ArrayList<Screen>(), new ArrayList<Screen>(), new ArrayList<Screen>()};

    int dp(float v) { return Ui.dp(this, v); }

    @Override
    protected void onCreate(Bundle state) {
        p = Palette.resolve(this);
        sig = Palette.signature(this);
        setTheme(p.dark ? android.R.style.Theme_Material_NoActionBar
                : android.R.style.Theme_Material_Light_NoActionBar);
        super.onCreate(state);
        tab = state != null ? state.getInt("tab", 0) : 0;

        final Window w = getWindow();
        w.setStatusBarColor(0);
        w.setNavigationBarColor(0);
        w.setNavigationBarContrastEnforced(false);
        w.setStatusBarContrastEnforced(false);
        if (Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false);
        } else {
            int f = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            if (!p.dark) f |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            w.getDecorView().setSystemUiVisibility(f);
        }
        w.getDecorView().setBackgroundColor(p.bg);

        root = new GlassRoot(this, p.bg);
        FrameLayout contentFrame = new FrameLayout(this);
        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        column = Ui.column(this);
        glass = p.style == Palette.IOS;
        large = Ui.text(this, "", p.titleSize, p.label, p.titleW);
        large.setPadding(dp(4), dp(10), 0, dp(6));
        column.addView(large);
        holder = new FrameLayout(this);
        column.addView(holder, Ui.lp(-1, -2));
        scroll.addView(column, new FrameLayout.LayoutParams(-1, -2));
        contentFrame.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        root.setContent(contentFrame);

        top = new TopBar(this, root, p);
        root.addView(top, new FrameLayout.LayoutParams(-1, dp(56), Gravity.TOP));
        back = new GlassButton(this, root, p, R.drawable.ic_back, "Back");
        back.setVisibility(View.GONE);
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { pop(); }
        });
        root.addView(back, new FrameLayout.LayoutParams(dp(46), dp(46), Gravity.TOP | Gravity.START));
        if (glass) tabView = new GlassTabBar(this, root, p, TAB_LABELS, TAB_ICONS);
        else tabView = new FlatTabBar(this, p, TAB_LABELS, TAB_ICONS);
        tabs = (TabBar) tabView;
        final FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(-1,
                glass ? GlassTabBar.heightFor(this) : FlatTabBar.baseHeight(this, p), Gravity.BOTTOM);
        root.addView(tabView, tlp);
        tabs.setOnSelect(new GlassTabBar.OnSelect() {
            public void onSelect(int i) { selectTab(i); }
            public void onReselect(int i) {
                while (stacks[i].size() > 1) pop();
            }
        });
        scroll.setOnScrollChangeListener(new View.OnScrollChangeListener() {
            public void onScrollChange(View v, int x, int y, int ox, int oy) { top.setScroll(y); }
        });

        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @SuppressWarnings("deprecation")
            public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                int l, t, r, b;
                if (Build.VERSION.SDK_INT >= 30) {
                    android.graphics.Insets s = in.getInsets(WindowInsets.Type.systemBars()
                            | WindowInsets.Type.displayCutout());
                    l = s.left; t = s.top; r = s.right; b = s.bottom;
                } else {
                    l = in.getSystemWindowInsetLeft(); t = in.getSystemWindowInsetTop();
                    r = in.getSystemWindowInsetRight(); b = in.getSystemWindowInsetBottom();
                }
                insetL = l;
                insetT = t;
                insetR = r;
                insetB = b;
                int bar = glass ? GlassTabBar.heightFor(MainActivity.this) : FlatTabBar.baseHeight(MainActivity.this, p) + b;
                column.setPadding(dp(16) + l, t + dp(4), dp(16) + r, (glass ? b : 0) + bar + dp(28));
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) top.getLayoutParams();
                lp.height = t + dp(52);
                top.setLayoutParams(lp);
                top.setStatusInset(t);
                FrameLayout.LayoutParams bl = (FrameLayout.LayoutParams) back.getLayoutParams();
                bl.topMargin = t + dp(4);
                bl.leftMargin = l + dp(12);
                back.setLayoutParams(bl);
                if (glass) {
                    tlp.bottomMargin = b;
                    tlp.leftMargin = l;
                    tlp.rightMargin = r;
                } else {
                    tlp.height = FlatTabBar.baseHeight(MainActivity.this, p) + b;
                    ((FlatTabBar) tabView).setInset(b);
                }
                tabView.setLayoutParams(tlp);
                if (launcher != null) launcher.relayout();
                return Build.VERSION.SDK_INT >= 30 ? WindowInsets.CONSUMED : in.consumeSystemWindowInsets();
            }
        });

        setContentView(root);
        if (state == null) {
            root.post(new Runnable() {
                public void run() { showPreReleaseNotice(); }
            });
        }
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController ic = w.getInsetsController();
            if (ic != null) {
                int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                ic.setSystemBarsAppearance(p.dark ? 0 : light, light);
            }
        }

        stacks[0].add(new ToolsScreen(this));
        stacks[1].add(new SimpleScreen(this, "About", true));
        stacks[2].add(new SimpleScreen(this, "Settings", false));
        tabs.setSelected(tab);
        show(0);
    }

    /** A tab root page made from the About or Settings builders. */
    private static class SimpleScreen extends Screen {
        private final String title;
        private final boolean about;
        SimpleScreen(MainActivity a, String title, boolean about) {
            super(a);
            this.title = title;
            this.about = about;
        }
        public String title() { return title; }
        protected View build() {
            LinearLayout page = Ui.column(a);
            if (about) AboutPage.build(a, page); else SettingsPage.build(a, page);
            return page;
        }
    }

    // ---------------- navigation ----------------

    private Screen current() {
        ArrayList<Screen> s = stacks[tab];
        return s.get(s.size() - 1);
    }

    /** direction: 0 none, 1 forward, -1 backward */
    private void show(int direction) {
        Screen s = current();
        holder.removeAllViews();
        View v = s.view();
        if (v.getParent() != null) ((android.view.ViewGroup) v.getParent()).removeView(v);
        holder.addView(v, new FrameLayout.LayoutParams(-1, -2));
        boolean deep = stacks[tab].size() > 1;
        large.setText(s.title());
        large.setPadding(dp(4), deep ? dp(52) : dp(10), 0, dp(6));
        back.setVisibility(deep ? View.VISIBLE : View.GONE);
        top.setTitle(s.title());
        scroll.scrollTo(0, 0);
        top.setScroll(0);
        if (direction != 0) {
            holder.setAlpha(0f);
            holder.setTranslationX(direction * dp(36));
            holder.animate().alpha(1f).translationX(0).setDuration(260)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
        } else {
            holder.setAlpha(1f);
            holder.setTranslationX(0);
        }
        s.onShow();
    }

    void push(Screen s) {
        current().onHide();
        stacks[tab].add(s);
        show(1);
    }

    private void pop() {
        if (stacks[tab].size() <= 1) return;
        current().onHide();
        stacks[tab].remove(stacks[tab].size() - 1);
        show(-1);
    }

    private void selectTab(int t) {
        if (t == tab) return;
        current().onHide();
        tab = t;
        show(0);
        holder.setAlpha(0f);
        holder.setTranslationY(dp(10));
        holder.animate().alpha(1f).translationY(0).setDuration(220).start();
    }

    private void showPreReleaseNotice() {
        if (isFinishing()) return;
        int theme = p.dark ? android.R.style.Theme_Material_Dialog_Alert : android.R.style.Theme_Material_Light_Dialog_Alert;
        new android.app.AlertDialog.Builder(this, theme)
                .setTitle("Pre-release version")
                .setMessage("Blodi Tools " + versionName() + " is a pre-release. It is still being built and "
                        + "tested, so some tools may be unfinished, look odd or not work on every phone. "
                        + "Please report anything that breaks.")
                .setPositiveButton("I understand", null)
                .show();
    }

    // ---------------- launcher simulator ----------------

    void openLauncher() {
        if (launcher != null) return;
        // pin the app so the real Home / Recents can't leave it; the launcher has its own home bar
        try { startLockTask(); } catch (Exception ignored) { }
        launcher = new LauncherOverlay(this, p);
        launcher.setAlpha(0f);
        root.addView(launcher, new FrameLayout.LayoutParams(-1, -1));
        root.setOverlay(launcher);
        launcher.animate().alpha(1f).setDuration(180).start();
    }

    void closeLauncher() {
        final LauncherOverlay l = launcher;
        if (l == null) return;
        launcher = null;
        try { stopLockTask(); } catch (Exception ignored) { }
        l.animate().alpha(0f).setDuration(160).withEndAction(new Runnable() {
            public void run() {
                root.setOverlay(null);
                root.removeView(l);
            }
        }).start();
    }

    // ---------------- permissions ----------------

    void requestPerm(String perm) {
        requestPermissions(new String[]{perm}, 7);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        recreate();
    }

    // ---------------- lifecycle ----------------

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tab", tab);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!Palette.signature(this).equals(sig)) { recreate(); return; }
        if (!stacks[tab].isEmpty()) current().onShow();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (!stacks[tab].isEmpty()) current().onHide();
    }

    @Override
    public void onBackPressed() {
        if (launcher != null) { launcher.back(); return; }
        if (stacks[tab].size() > 1) pop();
        else if (tab != 0) { selectTab(0); tabs.setSelected(0); }
        else super.onBackPressed();
    }

    String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "1.0";
        }
    }

    long versionCode() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).getLongVersionCode();
        } catch (Exception e) {
            return 1;
        }
    }
}
