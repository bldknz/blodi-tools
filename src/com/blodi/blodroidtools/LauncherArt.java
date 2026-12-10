package com.blodi.blodroidtools;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** Drawables for the iOS 26 style launcher: vivid wallpaper, glass icons, frosted glass panels. */
final class LauncherArt {
    private LauncherArt() {}

    private abstract static class Base extends Drawable {
        public void setAlpha(int a) {}
        public void setColorFilter(ColorFilter f) {}
        public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Smooth colourful wallpaper made from a gradient and a few big soft colour blobs. */
    static class Wall extends Base {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int[] blobC = {0xFF22D3EE, 0xFFFF4FA3, 0xFFFF9A3C, 0xFF7C5CFF, 0xFF2F6BFF};
        private final float[][] blobP = {{0.15f, 0.12f, 0.75f}, {0.95f, 0.38f, 0.7f}, {0.1f, 0.88f, 0.8f},
                {0.7f, 0.95f, 0.6f}, {0.55f, 0.5f, 0.55f}};

        public void draw(Canvas c) {
            Rect b = getBounds();
            float w = b.width(), h = b.height();
            if (w <= 0) return;
            p.setShader(new LinearGradient(0, 0, w * 0.4f, h, 0xFF1B2A8F, 0xFF4B1D8C, Shader.TileMode.CLAMP));
            c.drawRect(b, p);
            float big = Math.max(w, h);
            for (int i = 0; i < blobC.length; i++) {
                float cx = b.left + w * blobP[i][0], cy = b.top + h * blobP[i][1], r = big * blobP[i][2] * 0.6f;
                p.setShader(new RadialGradient(cx, cy, r, (blobC[i] & 0x00FFFFFF) | 0xCC000000,
                        blobC[i] & 0x00FFFFFF, Shader.TileMode.CLAMP));
                c.drawCircle(cx, cy, r, p);
            }
            p.setShader(null);
        }
    }

    private static Path squircle(float l, float t, float s, float n) {
        Path path = new Path();
        float r = s / 2f, cx = l + r, cy = t + r;
        int steps = 80;
        for (int i = 0; i < steps; i++) {
            double a = 2 * Math.PI * i / steps;
            double co = Math.cos(a), si = Math.sin(a);
            float x = (float) (cx + r * Math.signum(co) * Math.pow(Math.abs(co), 2.0 / n));
            float y = (float) (cy + r * Math.signum(si) * Math.pow(Math.abs(si), 2.0 / n));
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        path.close();
        return path;
    }

    /** Liquid-glass app icon: tinted body, top sheen, bottom glow and a lit glass rim. */
    static class Icon extends Base {
        private final int color;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Path body, rim;
        private float s;

        Icon(int color) { this.color = color; }

        @Override
        protected void onBoundsChange(Rect b) {
            s = Math.min(b.width(), b.height());
            body = squircle(0, 0, s, 4.6f);
            float sw = Math.max(1f, s * 0.024f);
            rim = squircle(sw / 2, sw / 2, s - sw, 4.6f);
        }

        public void draw(Canvas c) {
            if (body == null) return;
            c.save();
            c.translate(getBounds().left, getBounds().top);
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0, 0, 0, s, new int[]{Palette.mix(color, 0xFFFFFFFF, 0.38f), color,
                    Palette.mix(color, 0xFF000000, 0.18f)}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            c.drawPath(body, p);
            c.save();
            c.clipPath(body);
            // light gathering at the bottom edge, like thick glass
            p.setShader(new RadialGradient(s * 0.5f, s * 1.08f, s * 0.75f, 0x55FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, s, s, p);
            // specular sheen across the top
            p.setShader(new LinearGradient(0, 0, 0, s * 0.5f, 0x80FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            c.drawOval(new RectF(-s * 0.25f, -s * 0.62f, s * 1.25f, s * 0.5f), p);
            c.restore();
            p.setShader(new LinearGradient(0, 0, s, s, new int[]{0xE6FFFFFF, 0x14FFFFFF, 0x80FFFFFF},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f, s * 0.024f));
            c.drawPath(rim, p);
            p.setShader(null);
            c.restore();
        }
    }

    /** Frosted glass panel: light tint, soft sheen and a bright edge. */
    static class Panel extends Base {
        private final float radius;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Panel(float radius) { this.radius = radius; }

        public void draw(Canvas c) {
            Rect b = getBounds();
            float w = b.width(), h = b.height(), r = Math.min(radius, h / 2f);
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0, b.top, 0, b.bottom, 0x40FFFFFF, 0x14FFFFFF, Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(b), r, r, p);
            float sw = Math.max(1f, h * 0.018f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(sw);
            p.setShader(new LinearGradient(b.left, b.top, b.left + w, b.bottom,
                    new int[]{0xCCFFFFFF, 0x10FFFFFF, 0x66FFFFFF}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(b.left + sw / 2, b.top + sw / 2, b.right - sw / 2, b.bottom - sw / 2),
                    r - sw / 2, r - sw / 2, p);
            p.setShader(null);
        }
    }
}
