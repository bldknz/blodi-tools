package com.blodi.blodroidtools;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.text.TextPaint;
import android.view.View;

import java.util.Locale;

/** Scrolling line chart with up to 3 series and automatic scale. */
public class LiveChart extends View {
    private final int cap;
    private final float[][] data;
    private final int[] colors;
    private int count, head;
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG), grid = new Paint();
    private final TextPaint label = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private float minSpan = 1f;
    private boolean pending;
    private int decimals = 1;

    public LiveChart(Context c, Palette p, int series, int capacity, int[] colors) {
        super(c);
        cap = capacity;
        data = new float[series][capacity];
        this.colors = colors;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(Ui.dp(c, 2));
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setStrokeCap(Paint.Cap.ROUND);
        grid.setColor(p.separator);
        grid.setStrokeWidth(Math.max(1, Ui.dp(c, 0.5f)));
        label.setColor(p.secondary);
        label.setTextSize(Ui.dp(c, 11));
        label.setFontFeatureSettings("tnum");
    }

    public void setMinSpan(float s) { minSpan = s; }
    public void setDecimals(int d) { decimals = d; }

    public void clear() {
        count = 0;
        head = 0;
        invalidate();
    }

    public void add(float[] v) {
        for (int s = 0; s < data.length; s++) data[s][head] = s < v.length ? v[s] : 0f;
        head = (head + 1) % cap;
        if (count < cap) count++;
        if (!pending) {
            pending = true;
            postInvalidateOnAnimation();
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        pending = false;
        float w = getWidth(), h = getHeight();
        float labelW = Ui.dp(getContext(), 44);
        float top = Ui.dp(getContext(), 8), bottom = h - Ui.dp(getContext(), 8), right = w - labelW;
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (int s = 0; s < data.length; s++)
            for (int i = 0; i < count; i++) {
                float v = data[s][i];
                if (v < min) min = v;
                if (v > max) max = v;
            }
        if (count == 0) { min = 0; max = 1; }
        if (max - min < minSpan) {
            float mid = (max + min) / 2f;
            min = mid - minSpan / 2f;
            max = mid + minSpan / 2f;
        }
        float pad = (max - min) * 0.12f;
        min -= pad;
        max += pad;
        for (int g = 0; g <= 2; g++) {
            float y = top + (bottom - top) * g / 2f;
            c.drawLine(0, y, right, y, grid);
            float val = max - (max - min) * g / 2f;
            c.drawText(String.format(Locale.US, "%." + decimals + "f", val), right + Ui.dp(getContext(), 6),
                    y + label.getTextSize() / 3f, label);
        }
        if (count < 2) return;
        for (int s = 0; s < data.length; s++) {
            path.reset();
            for (int i = 0; i < count; i++) {
                int idx = (head - count + i + cap) % cap;
                float x = right * i / (float) (cap - 1) + right * (cap - count) / (float) (cap - 1);
                float y = bottom - (data[s][idx] - min) / (max - min) * (bottom - top);
                if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            line.setColor(colors[s % colors.length]);
            c.drawPath(path, line);
        }
    }
}
