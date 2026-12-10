package com.blodi.blodroidtools;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.text.TextPaint;
import android.view.Choreographer;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;

/**
 * Floating Liquid Glass tab bar. Tap a tab, or press and hold anywhere on the bar and slide:
 * a glass lens lifts out of the bar, follows your finger with a jelly stretch, magnifies the
 * icons under it and snaps to the nearest tab when you let go.
 */
public class GlassTabBar extends View implements TabBar, Choreographer.FrameCallback {
    public interface OnSelect { void onSelect(int index); void onReselect(int index); }

    private final GlassRoot root;
    private final Palette p;
    private final String[] labels;
    private final Drawable[] icons;
    private OnSelect listener;
    private int selected;

    private final Glass barGlass = new Glass("bar"), lensGlass = new Glass("lens");
    private final RectF pill = new RectF(), sel = new RectF(), lens = new RectF();
    private final Path pillPath = new Path(), lensPath = new Path();
    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG), tint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG), rimDark = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);

    private final Spring ind = new Spring(0.3f);   // indicator x (px)
    private final Spring lift = new Spring(0.002f); // 0 = resting, 1 = lens lifted
    private float stretch;
    private boolean dragging, looping, moved;
    private long lastFrame;
    private float downX;
    private int hovered = -1;
    private VelocityTracker vt;
    private final int slop;

    public GlassTabBar(Context c, GlassRoot root, Palette p, String[] labels, int[] iconRes) {
        super(c);
        this.root = root;
        this.p = p;
        this.labels = labels;
        icons = new Drawable[iconRes.length];
        for (int i = 0; i < iconRes.length; i++) icons[i] = c.getDrawable(iconRes[i]).mutate();
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        setLayerType(LAYER_TYPE_NONE, null);
        shadow.setColor(p.dark ? 0xFF111113 : 0xFFF4F4F6);
        shadow.setShadowLayer(dp(22), 0, dp(8), p.barShadow);
        rim.setStyle(Paint.Style.STROKE);
        rimDark.setStyle(Paint.Style.STROKE);
        rimDark.setStrokeWidth(dp(0.8f));
        rimDark.setColor(p.glassRimDark);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(dp(10.5f));
        text.setTypeface(Ui.font(600));
        lift.set(520f, 0.55f);
        ind.set(420f, 0.7f);
        setContentDescription("Tabs");
        setClickable(true);
    }

    public void setOnSelect(OnSelect l) { listener = l; }

    public void setSelected(int i) {
        selected = i;
        if (getWidth() > 0 && !dragging) ind.snap(center(i));
        invalidate();
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    // ---------------- geometry ----------------

    public static int heightFor(Context c) { return Ui.dp(c, 64 + 28); }

    private void layoutPill() {
        float h = dp(64);
        float w = Math.min(getWidth() - dp(36), dp(420));
        float left = (getWidth() - w) / 2f;
        pill.set(left, getHeight() - h - dp(4), left + w, getHeight() - dp(4));
        pillPath.reset();
        pillPath.addRoundRect(pill, h / 2f, h / 2f, Path.Direction.CW);
    }

    private float itemW() { return (pill.width() - dp(8)) / labels.length; }
    private float center(int i) { return pill.left + dp(4) + itemW() * (i + 0.5f); }

    private int itemAt(float x) {
        int i = (int) Math.floor((x - pill.left - dp(4)) / itemW());
        return Math.max(0, Math.min(labels.length - 1, i));
    }

    /** Clamp to the tab centres with a little rubber-band past the ends. */
    private float rubber(float x) {
        float lo = center(0), hi = center(labels.length - 1);
        if (x < lo) return lo - (float) Math.sqrt(lo - x) * dp(2.2f);
        if (x > hi) return hi + (float) Math.sqrt(x - hi) * dp(2.2f);
        return x;
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        layoutPill();
        if (!dragging) ind.snap(center(selected));
    }

    // ---------------- touch ----------------

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                RectF hit = new RectF(pill);
                hit.inset(0, -dp(10));
                if (!hit.contains(x, y)) return false;
                dragging = true;
                moved = false;
                downX = x;
                hovered = itemAt(x);
                vt = VelocityTracker.obtain();
                vt.addMovement(e);
                getParent().requestDisallowInterceptTouchEvent(true);
                ind.set(900f, 0.82f);
                ind.target = rubber(x);
                lift.set(520f, 0.55f);
                lift.target = 1f;
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                startLoop();
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                if (!dragging) return false;
                if (vt != null) vt.addMovement(e);
                if (Math.abs(x - downX) > slop) moved = true;
                ind.target = rubber(x);
                int now = itemAt(x);
                if (now != hovered) {
                    hovered = now;
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                }
                startLoop();
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                if (!dragging) return false;
                dragging = false;
                if (vt != null) {
                    vt.computeCurrentVelocity(1000);
                    ind.velocity = vt.getXVelocity() * 0.35f;
                    vt.recycle();
                    vt = null;
                }
                int target = e.getActionMasked() == MotionEvent.ACTION_UP ? itemAt(x) : selected;
                ind.set(380f, 0.66f);
                ind.target = center(target);
                lift.set(340f, 0.62f);
                lift.target = 0f;
                if (target == selected && !moved && e.getActionMasked() == MotionEvent.ACTION_UP) {
                    if (listener != null) listener.onReselect(target);
                }
                if (target != selected) {
                    selected = target;
                    performHapticFeedback(Build.VERSION.SDK_INT >= 30
                            ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.VIRTUAL_KEY);
                    if (listener != null) listener.onSelect(target);
                }
                startLoop();
                return true;
            }
        }
        return false;
    }

    private void startLoop() {
        if (looping) return;
        looping = true;
        lastFrame = 0;
        Choreographer.getInstance().postFrameCallback(this);
    }

    @Override
    public void doFrame(long nanos) {
        float dt = lastFrame == 0 ? 0.016f : Math.min(0.034f, (nanos - lastFrame) / 1e9f);
        lastFrame = nanos;
        boolean a = ind.step(dt);
        boolean b = lift.step(dt);
        float s = Math.min(0.3f, Math.abs(ind.velocity) / dp(2600));
        stretch += (s - stretch) * Math.min(1f, dt * 18f);
        boolean c = stretch > 0.002f;
        invalidate();
        if (a || b || c || dragging) {
            Choreographer.getInstance().postFrameCallback(this);
        } else {
            stretch = 0;
            looping = false;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        Choreographer.getInstance().removeFrameCallback(this);
        looping = false;
    }

    // ---------------- drawing ----------------

    @Override
    protected void onDraw(Canvas c) {
        if (pill.isEmpty()) layoutPill();
        float r = pill.height() / 2f;
        float L = Math.max(0f, lift.value);
        boolean hw = c.isHardwareAccelerated() && root.ready();
        float vx = getLeft() + getTranslationX(), vy = getTop() + getTranslationY();

        // 1. soft floating shadow
        c.save();
        c.clipOutPath(pillPath);
        c.drawRoundRect(pill, r, r, shadow);
        c.restore();

        // 2. the glass itself: live blur + refraction of the content behind
        if (hw) {
            barGlass.prepare(root.contentNode, root.getWidth(), root.getHeight(),
                    vx + pill.left, vy + pill.top, vx + pill.right, vy + pill.bottom, r,
                    dp(9), dp(14), 1f, 0.05f, 0.10f);
            c.save();
            c.clipPath(pillPath);
            barGlass.draw(c, vx, vy);
            c.restore();
        }
        tint.setColor(!hw ? p.glassTintSolid : Glass.BLUR ? p.glassTint : Palette.alpha(p.glassTint, 1.5f));
        c.drawRoundRect(pill, r, r, tint);

        // 3. resting selection capsule (fades out as the lens lifts)
        float iw = itemW() - dp(4), ih = pill.height() - dp(10);
        float restAlpha = Math.max(0f, 1f - L * 1.4f);
        if (restAlpha > 0.01f) {
            sel.set(ind.value - iw / 2f, pill.centerY() - ih / 2f, ind.value + iw / 2f, pill.centerY() + ih / 2f);
            fill.setColor(Palette.alpha(p.glassSelect, restAlpha));
            c.drawRoundRect(sel, ih / 2f, ih / 2f, fill);
        }

        // 4. icons and labels
        int active = dragging ? itemAt(ind.value) : selected;
        drawItems(c, active);

        // 5. specular rim
        drawRim(c, pill, r, 1f, false);

        // 6. the lens
        if (L > 0.01f) drawLens(c, L, iw, ih, active, hw, vx, vy);
    }

    private void drawItems(Canvas c, int active) {
        float iconSize = dp(25);
        float iy = pill.centerY() - dp(7);
        for (int i = 0; i < labels.length; i++) {
            float cx = center(i);
            int color = i == active ? p.accent : p.label;
            icons[i].setTint(color);
            icons[i].setBounds(Math.round(cx - iconSize / 2), Math.round(iy - iconSize / 2),
                    Math.round(cx + iconSize / 2), Math.round(iy + iconSize / 2));
            icons[i].draw(c);
            text.setColor(color);
            c.drawText(labels[i], cx, pill.centerY() + dp(19), text);
        }
    }

    private void drawRim(Canvas c, RectF rect, float rad, float alpha, boolean strong) {
        float sw = strong ? dp(1.6f) : dp(1.1f);
        rim.setStrokeWidth(sw);
        int hi = Palette.alpha(p.glassRim, (strong ? 0.95f : 0.75f) * alpha);
        int mid = Palette.alpha(p.glassRim, 0.08f * alpha);
        int lo = Palette.alpha(p.glassRim, (strong ? 0.6f : 0.35f) * alpha);
        rim.setShader(new LinearGradient(rect.left, rect.top, rect.right, rect.bottom,
                new int[]{hi, mid, mid, lo}, new float[]{0f, 0.35f, 0.65f, 1f}, Shader.TileMode.CLAMP));
        RectF in = new RectF(rect);
        in.inset(sw / 2f, sw / 2f);
        c.drawRoundRect(in, rad - sw / 2f, rad - sw / 2f, rim);
        rimDark.setAlpha(Math.round(Color_alpha(p.glassRimDark) * alpha));
        c.drawRoundRect(rect, rad, rad, rimDark);
    }

    private static int Color_alpha(int c) { return (c >>> 24) & 0xFF; }

    private void drawLens(Canvas c, float L, float iw, float ih, int active, boolean hw, float vx, float vy) {
        float sx = 1f + stretch, sy = 1f - stretch * 0.45f;
        float lw = (iw + iw * 0.38f * L) * sx;
        float lh = (ih + (pill.height() + dp(22) - ih) * L) * sy;
        lens.set(ind.value - lw / 2f, pill.centerY() - lh / 2f, ind.value + lw / 2f, pill.centerY() + lh / 2f);
        float lr = Math.min(lw, lh) / 2f;
        float a = Math.min(1f, L);
        lensPath.reset();
        lensPath.addRoundRect(lens, lr, lr, Path.Direction.CW);

        // clear glass: sharp, magnified and strongly bent at the rim
        if (hw) {
            lensGlass.prepare(root.contentNode, root.getWidth(), root.getHeight(),
                    vx + lens.left, vy + lens.top, vx + lens.right, vy + lens.bottom, lr,
                    dp(0.6f), dp(20) * a, 1f + 0.12f * a, 0.14f, 0.22f);
            c.save();
            c.clipPath(lensPath);
            fill.setColor(p.dark ? 0xFF000000 : 0xFFFFFFFF);
            c.drawRect(lens, fill);
            lensGlass.draw(c, vx, vy);
            c.restore();
        }
        c.save();
        c.clipPath(lensPath);
        fill.setColor(Palette.alpha(hw && Glass.BLUR ? p.lensTint : p.glassTintSolid, hw && Glass.BLUR ? 1f : a));
        c.drawRoundRect(lens, lr, lr, fill);
        // icons seen through the lens are magnified
        float z = 1f + 0.18f * a;
        c.scale(z, z, ind.value, pill.centerY());
        drawItems(c, active);
        c.restore();
        drawRim(c, lens, lr, a, true);
    }
}
