package com.blodi.blodroidtools;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextPaint;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** Docked bottom navigation bar for the Material You, Doodle, Minimalistic and Skeuomorphic styles. */
public class FlatTabBar extends View implements TabBar {
    private final Palette p;
    private final String[] labels;
    private final Drawable[] icons;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private GlassTabBar.OnSelect listener;
    private int selected, pressed = -1, inset;
    private float pos;
    private ValueAnimator anim;

    public FlatTabBar(Context c, Palette p, String[] labels, int[] iconRes) {
        super(c);
        this.p = p;
        this.labels = labels;
        icons = new Drawable[iconRes.length];
        for (int i = 0; i < iconRes.length; i++) icons[i] = c.getDrawable(iconRes[i]).mutate();
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Ui.font(p.style == Palette.MINIMAL ? 400 : 600));
        text.setTextSize(Ui.dp(c, p.style == Palette.MINIMAL ? 11 : 12));
        setClickable(true);
    }

    /** Height of the bar itself, without the system navigation bar inset. */
    public static int baseHeight(Context c, Palette p) {
        switch (p.style) {
            case Palette.DOODLE: return Ui.dp(c, 70);
            case Palette.MINIMAL: return Ui.dp(c, 58);
            case Palette.SKEUO: return Ui.dp(c, 62);
            default: return Ui.dp(c, 76);
        }
    }

    public void setInset(int px) { inset = px; invalidate(); }

    public void setOnSelect(GlassTabBar.OnSelect l) { listener = l; }

    public void setSelected(int i) {
        selected = i;
        pos = i;
        invalidate();
    }

    private float itemW() { return getWidth() / (float) labels.length; }
    private float cx(float i) { return itemW() * (i + 0.5f); }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int i = Math.max(0, Math.min(labels.length - 1, (int) (e.getX() / itemW())));
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressed = i;
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (pressed != i) { pressed = -1; invalidate(); }
                return true;
            case MotionEvent.ACTION_UP:
                if (pressed == i) {
                    performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                    if (i == selected) {
                        if (listener != null) listener.onReselect(i);
                    } else {
                        selected = i;
                        if (anim != null) anim.cancel();
                        anim = ValueAnimator.ofFloat(pos, i);
                        anim.setDuration(260);
                        anim.setInterpolator(new DecelerateInterpolator(1.8f));
                        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                            public void onAnimationUpdate(ValueAnimator a) {
                                pos = (Float) a.getAnimatedValue();
                                invalidate();
                            }
                        });
                        anim.start();
                        if (listener != null) listener.onSelect(i);
                    }
                }
                pressed = -1;
                invalidate();
                return true;
            case MotionEvent.ACTION_CANCEL:
                pressed = -1;
                invalidate();
                return true;
        }
        return true;
    }

    private void icon(Canvas c, int i, float cx, float cy, float size, int color) {
        icons[i].setTint(color);
        icons[i].setBounds(Math.round(cx - size / 2), Math.round(cy - size / 2),
                Math.round(cx + size / 2), Math.round(cy + size / 2));
        icons[i].draw(c);
    }

    @Override
    protected void onDraw(Canvas c) {
        Context ctx = getContext();
        float w = getWidth(), h = getHeight() - inset, d = ctx.getResources().getDisplayMetrics().density;
        float iw = itemW();
        // bar background
        switch (p.style) {
            case Palette.MATERIAL:
                paint.setColor(p.card);
                c.drawRect(0, 0, w, getHeight(), paint);
                break;
            case Palette.DOODLE:
                paint.setColor(p.card);
                c.drawRect(0, 0, w, getHeight(), paint);
                paint.setColor(p.cardStrokeColor);
                c.drawRect(0, 0, w, 3 * d, paint);
                break;
            case Palette.MINIMAL:
                paint.setColor(p.bg);
                c.drawRect(0, 0, w, getHeight(), paint);
                paint.setColor(p.separator);
                c.drawRect(0, 0, w, Math.max(1f, 0.8f * d), paint);
                break;
            default: {
                GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{p.barTop, p.barBottom});
                g.setBounds(0, 0, (int) w, getHeight());
                g.draw(c);
                paint.setColor(p.dark ? 0xFF000000 : 0xFFA6A6A6);
                c.drawRect(0, 0, w, Math.max(1f, d), paint);
            }
        }
        for (int i = 0; i < labels.length; i++) {
            boolean on = i == selected;
            float near = Math.max(0f, 1f - Math.abs(pos - i)); // 1 when the indicator is on this item
            float cx = cx(i);
            int iconColor, textColor;
            float iconY, textY;
            switch (p.style) {
                case Palette.MATERIAL: {
                    iconY = 28 * d; textY = 60 * d;
                    iconColor = on ? p.onContainer : p.secondary;
                    textColor = on ? p.label : p.secondary;
                    break;
                }
                case Palette.DOODLE:
                    iconY = h * 0.40f; textY = h * 0.80f;
                    iconColor = on ? 0xFF2B2B2B : p.label;
                    textColor = on ? 0xFF2B2B2B : p.label;
                    break;
                case Palette.MINIMAL:
                    iconY = h * 0.42f; textY = h * 0.82f;
                    iconColor = on ? p.label : p.tertiary;
                    textColor = on ? p.label : p.secondary;
                    break;
                default:
                    iconY = h * 0.40f; textY = h * 0.84f;
                    iconColor = on ? p.accent : p.secondary;
                    textColor = on ? p.label : p.secondary;
            }
            // selection shape follows the indicator position
            if (i == 0) drawIndicator(c, w, h, d, iw);
            if (p.style == Palette.SKEUO && pressed == i) {
                paint.setColor(0x553AA6E8);
                c.drawRect(iw * i, 3 * d, iw * (i + 1), h, paint);
            } else if (pressed == i && p.style != Palette.DOODLE) {
                paint.setColor(Palette.alpha(p.label, 0.08f));
                r.set(iw * i + 8 * d, 6 * d, iw * (i + 1) - 8 * d, h - 6 * d);
                c.drawRoundRect(r, 16 * d, 16 * d, paint);
            }
            icon(c, i, cx, iconY, 24 * d, iconColor);
            text.setColor(textColor);
            c.drawText(labels[i], cx, textY, text);
        }
    }

    private void drawIndicator(Canvas c, float w, float h, float d, float iw) {
        float x = cx(pos);
        switch (p.style) {
            case Palette.MATERIAL:
                paint.setColor(p.container);
                r.set(x - 32 * d, 12 * d, x + 32 * d, 44 * d);
                c.drawRoundRect(r, 16 * d, 16 * d, paint);
                break;
            case Palette.DOODLE: {
                float hw = iw * 0.40f;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFF2B2B2B);
                r.set(x - hw + 3 * d, 9 * d + 3 * d, x + hw + 3 * d, h - 6 * d + 3 * d);
                c.drawRoundRect(r, 12 * d, 12 * d, paint);
                paint.setColor(p.yellow);
                r.set(x - hw, 9 * d, x + hw, h - 6 * d);
                c.drawRoundRect(r, 12 * d, 12 * d, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2.5f * d);
                paint.setColor(0xFF2B2B2B);
                c.drawRoundRect(r, 12 * d, 12 * d, paint);
                paint.setStyle(Paint.Style.FILL);
                break;
            }
            case Palette.MINIMAL:
                paint.setColor(p.label);
                r.set(x - 14 * d, 0, x + 14 * d, 2 * d);
                c.drawRect(r, paint);
                break;
            default:
                paint.setColor(Palette.alpha(p.accent, p.dark ? 0.22f : 0.14f));
                r.set(x - iw / 2f, 3 * d, x + iw / 2f, h);
                c.drawRect(r, paint);
                paint.setColor(p.accent);
                r.set(x - iw / 2f, 0, x + iw / 2f, 3 * d);
                c.drawRect(r, paint);
        }
    }
}
