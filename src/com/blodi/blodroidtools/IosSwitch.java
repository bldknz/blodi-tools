package com.blodi.blodroidtools;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** iOS switch: green when on, white knob that stretches while pressed. */
public class IosSwitch extends View {
    public interface OnChange { void changed(boolean on); }

    private final Palette p;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), knob = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private boolean checked;
    private float pos, press;
    private OnChange listener;

    public IosSwitch(Context c, Palette p) {
        super(c);
        this.p = p;
        knob.setColor(0xFFFFFFFF);
        knob.setShadowLayer(Ui.dp(c, 3), 0, Ui.dp(c, 2), 0x33000000);
        setClickable(true);
    }

    public void setOnChange(OnChange l) { listener = l; }

    public void setChecked(boolean on) {
        checked = on;
        pos = on ? 1 : 0;
        invalidate();
    }

    public boolean isChecked() { return checked; }

    public void toggle() {
        checked = !checked;
        animatePos(checked ? 1 : 0);
        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        if (listener != null) listener.changed(checked);
    }

    private void animatePos(float to) {
        ValueAnimator va = ValueAnimator.ofFloat(pos, to);
        va.setDuration(260);
        va.setInterpolator(new DecelerateInterpolator(1.6f));
        va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) {
                pos = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        va.start();
    }

    private void animatePress(float to) {
        ValueAnimator va = ValueAnimator.ofFloat(press, to);
        va.setDuration(180);
        va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) {
                press = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        va.start();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                animatePress(1f);
                getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            case MotionEvent.ACTION_UP:
                animatePress(0f);
                toggle();
                return true;
            case MotionEvent.ACTION_CANCEL:
                animatePress(0f);
                return true;
        }
        return true;
    }

    @Override
    protected void onMeasure(int w, int h) {
        Context c = getContext();
        switch (p.style) {
            case Palette.MATERIAL: setMeasuredDimension(Ui.dp(c, 52), Ui.dp(c, 32)); break;
            case Palette.DOODLE: setMeasuredDimension(Ui.dp(c, 58), Ui.dp(c, 34)); break;
            case Palette.MINIMAL: setMeasuredDimension(Ui.dp(c, 44), Ui.dp(c, 24)); break;
            case Palette.SKEUO: setMeasuredDimension(Ui.dp(c, 62), Ui.dp(c, 30)); break;
            default: setMeasuredDimension(Ui.dp(c, 51), Ui.dp(c, 31));
        }
    }

    private static int blend(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF, aa = (a >>> 24);
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF, ba = (b >>> 24);
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    @Override
    protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        float w = getWidth(), h = getHeight(), rad = h / 2f;
        Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        st.setStyle(Paint.Style.STROKE);
        switch (p.style) {
            case Palette.MATERIAL: {
                // track
                paint.setColor(blend(p.switchOff, p.accent, pos));
                r.set(0, 0, w, h);
                c.drawRoundRect(r, rad, rad, paint);
                float sw = 2 * d * (1f - pos);
                if (sw > 0.1f) {
                    st.setStrokeWidth(sw);
                    st.setColor(p.tertiary);
                    r.set(sw / 2, sw / 2, w - sw / 2, h - sw / 2);
                    c.drawRoundRect(r, rad, rad, st);
                }
                float kd = (16 + 8 * pos + 4 * press) * d;
                float x = rad + (w - 2 * rad) * pos;
                knob.setShadowLayer(0, 0, 0, 0);
                knob.setColor(blend(p.tertiary, p.onAccent, pos));
                c.drawCircle(x, h / 2f, kd / 2f, knob);
                break;
            }
            case Palette.DOODLE: {
                float sw = 3 * d;
                paint.setColor(blend(p.switchOff, p.green, pos));
                r.set(sw / 2, sw / 2, w - sw / 2, h - sw / 2);
                c.drawRoundRect(r, 10 * d, 10 * d, paint);
                st.setStrokeWidth(sw);
                st.setColor(p.cardStrokeColor);
                c.drawRoundRect(r, 10 * d, 10 * d, st);
                float kd = h - 2 * sw - 4 * d + 3 * d * press;
                float x = sw + 2 * d + kd / 2f + (w - 2 * sw - 4 * d - kd) * pos;
                knob.setShadowLayer(0, 0, 0, 0);
                knob.setColor(0xFFFFFFFF);
                c.drawCircle(x, h / 2f, kd / 2f, knob);
                st.setStrokeWidth(2.5f * d);
                st.setColor(0xFF2B2B2B);
                c.drawCircle(x, h / 2f, kd / 2f, st);
                break;
            }
            case Palette.MINIMAL: {
                float sw = Math.max(1f, 1.5f * d);
                paint.setColor(blend(0x00000000, p.label, pos));
                r.set(sw / 2, sw / 2, w - sw / 2, h - sw / 2);
                c.drawRoundRect(r, rad, rad, paint);
                st.setStrokeWidth(sw);
                st.setColor(blend(p.tertiary, p.label, pos));
                c.drawRoundRect(r, rad, rad, st);
                float kd = h - 8 * d + 2 * d * press;
                float x = 4 * d + kd / 2f + (w - 8 * d - kd) * pos;
                knob.setShadowLayer(0, 0, 0, 0);
                knob.setColor(blend(p.label, p.bg, pos));
                c.drawCircle(x, h / 2f, kd / 2f, knob);
                break;
            }
            case Palette.SKEUO: {
                int on = p.accent, off = p.dark ? 0xFF3A3A3A : 0xFFBEBEBE;
                int base = blend(off, on, pos);
                GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{blend(base, 0xFF000000, 0.15f), blend(base, 0xFFFFFFFF, 0.15f)});
                g.setCornerRadius(5 * d);
                g.setStroke(Math.max(1, (int) d), blend(base, 0xFF000000, 0.45f));
                g.setBounds(0, 0, (int) w, (int) h);
                g.draw(c);
                float kw = h * 0.95f + 4 * d * press, kh = h - 6 * d;
                float x = 3 * d + (w - 6 * d - kw) * pos;
                GradientDrawable k = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{0xFFFFFFFF, 0xFFD2D2D2});
                k.setCornerRadius(4 * d);
                k.setStroke(Math.max(1, (int) d), 0xFF7A7A7A);
                k.setBounds((int) x, (int) (3 * d), (int) (x + kw), (int) (3 * d + kh));
                k.draw(c);
                break;
            }
            default: {
                paint.setColor(blend(p.switchOff, p.green, pos));
                r.set(0, 0, w, h);
                c.drawRoundRect(r, rad, rad, paint);
                float inset = Ui.dp(getContext(), 2);
                float kh = h - inset * 2, kw = kh + Ui.dp(getContext(), 7) * press;
                float x = inset + (w - inset * 2 - kw) * pos;
                r.set(x, inset, x + kw, inset + kh);
                c.drawRoundRect(r, kh / 2f, kh / 2f, knob);
            }
        }
    }
}
