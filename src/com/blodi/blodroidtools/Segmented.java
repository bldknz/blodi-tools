package com.blodi.blodroidtools;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.TextPaint;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;

/** iOS segmented control: capsule track with a sliding white thumb. */
public class Segmented extends View {
    public interface OnPick { void pick(int i); }

    private final Palette p;
    private final String[] items;
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG), thumb = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private int selected;
    private float pos;
    private OnPick listener;

    public Segmented(Context c, Palette p, String[] items, int selected) {
        super(c);
        this.p = p;
        this.items = items;
        this.selected = selected;
        pos = selected;
        track.setColor(p.segTrack);
        thumb.setColor(p.segThumb);
        if (p.style == Palette.IOS) thumb.setShadowLayer(Ui.dp(c, 4), 0, Ui.dp(c, 2), 0x1F000000);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(Ui.dp(c, 14));
        text.setColor(p.label);
        setClickable(true);
    }

    public void setOnPick(OnPick l) { listener = l; }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(Ui.dp(getContext(), 92 * items.length), Ui.dp(getContext(), 34));
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_UP) {
            int i = Math.max(0, Math.min(items.length - 1, (int) (e.getX() / (getWidth() / (float) items.length))));
            if (i != selected) {
                selected = i;
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                ValueAnimator va = ValueAnimator.ofFloat(pos, i);
                va.setDuration(320);
                va.setInterpolator(new OvershootInterpolator(1.1f));
                va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                    public void onAnimationUpdate(ValueAnimator a) {
                        pos = (Float) a.getAnimatedValue();
                        invalidate();
                    }
                });
                va.start();
                if (listener != null) listener.pick(i);
            }
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), seg = w / items.length, in = Ui.dp(getContext(), 2.5f);
        float rad = p.segPill ? h / 2f : Ui.dp(getContext(), 6);
        float sw = p.segStroke > 0 ? Math.max(1f, Ui.dp(getContext(), p.segStroke)) : 0f;
        r.set(0, 0, w, h);
        if (p.segTrack != 0) c.drawRoundRect(r, rad, rad, track);
        float ti = p.style == Palette.IOS ? in : sw + Ui.dp(getContext(), 1.5f);
        float tr = Math.max(0f, rad - ti);
        r.set(seg * pos + ti, ti, seg * (pos + 1) - ti, h - ti);
        c.drawRoundRect(r, tr, tr, thumb);
        if (sw > 0) {
            Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
            st.setStyle(Paint.Style.STROKE);
            st.setStrokeWidth(sw);
            st.setColor(p.segStrokeColor);
            r.set(sw / 2f, sw / 2f, w - sw / 2f, h - sw / 2f);
            c.drawRoundRect(r, rad - sw / 2f, rad - sw / 2f, st);
        }
        Paint.FontMetrics fm = text.getFontMetrics();
        float base = h / 2f - (fm.ascent + fm.descent) / 2f;
        for (int i = 0; i < items.length; i++) {
            text.setTypeface(Ui.font(i == selected ? 600 : 500));
            text.setColor(Math.abs(pos - i) < 0.5f ? p.segSelText : p.label);
            c.drawText(items[i], seg * (i + 0.5f), base, text);
        }
    }
}
