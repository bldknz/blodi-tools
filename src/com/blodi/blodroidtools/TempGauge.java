package com.blodi.blodroidtools;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.text.TextPaint;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** Ring gauge for temperature: cool blue → green → orange → red. */
public class TempGauge extends View {
    private final Palette p;
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG), arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint knob = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint big = new TextPaint(Paint.ANTI_ALIAS_FLAG), small = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private float minC = 15f, maxC = 55f, valueC = Float.NaN, shown = Float.NaN;
    private String text = "—", caption = "Battery";
    private ValueAnimator anim;

    public TempGauge(Context c, Palette p) {
        super(c);
        this.p = p;
        float sw = Ui.dp(c, 16);
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeWidth(sw);
        track.setStrokeCap(Paint.Cap.ROUND);
        track.setColor(p.track);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeWidth(sw);
        arc.setStrokeCap(Paint.Cap.ROUND);
        knob.setColor(0xFFFFFFFF);
        knob.setShadowLayer(Ui.dp(c, 3), 0, Ui.dp(c, 1), 0x40000000);
        big.setTextAlign(Paint.Align.CENTER);
        big.setTypeface(Ui.font(700));
        big.setTextSize(Ui.dp(c, 46));
        big.setColor(p.label);
        big.setFontFeatureSettings("tnum");
        small.setTextAlign(Paint.Align.CENTER);
        small.setTypeface(Ui.font(500));
        small.setTextSize(Ui.dp(c, 15));
        small.setColor(p.secondary);
    }

    public void set(float celsius, String text, String caption) {
        this.text = text;
        this.caption = caption;
        float from = Float.isNaN(shown) ? minC : shown;
        valueC = celsius;
        if (anim != null) anim.cancel();
        anim = ValueAnimator.ofFloat(from, celsius);
        anim.setDuration(700);
        anim.setInterpolator(new DecelerateInterpolator(1.5f));
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator va) {
                shown = (Float) va.getAnimatedValue();
                invalidate();
            }
        });
        anim.start();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        float sw = track.getStrokeWidth();
        float size = Math.min(w, h * 1.1f) - sw * 2;
        float cx = w / 2f, cy = h / 2f + Ui.dp(getContext(), 8);
        r.set(cx - size / 2f, cy - size / 2f, cx + size / 2f, cy + size / 2f);
        SweepGradient g = new SweepGradient(cx, cy,
                new int[]{p.teal, p.green, p.yellow, p.orange, p.red, p.red, p.teal},
                new float[]{0f, 0.25f, 0.42f, 0.58f, 0.75f, 0.9f, 1f});
        Matrix m = new Matrix();
        m.setRotate(135f, cx, cy);
        g.setLocalMatrix(m);
        arc.setShader(g);
    }

    @Override
    protected void onDraw(Canvas c) {
        c.drawArc(r, 135f, 270f, false, track);
        if (!Float.isNaN(shown)) {
            float t = Math.max(0f, Math.min(1f, (shown - minC) / (maxC - minC)));
            float sweep = Math.max(0.5f, 270f * t);
            c.drawArc(r, 135f, sweep, false, arc);
            double ang = Math.toRadians(135f + sweep);
            float kx = r.centerX() + (float) Math.cos(ang) * r.width() / 2f;
            float ky = r.centerY() + (float) Math.sin(ang) * r.height() / 2f;
            c.drawCircle(kx, ky, track.getStrokeWidth() * 0.32f, knob);
        }
        c.drawText(text, r.centerX(), r.centerY() + big.getTextSize() * 0.3f, big);
        c.drawText(caption, r.centerX(), r.centerY() + big.getTextSize() * 0.3f + Ui.dp(getContext(), 26), small);
    }
}
