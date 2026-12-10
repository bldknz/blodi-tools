package com.blodi.blodroidtools;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Round Liquid Glass button (used for the iOS 26 style back button). */
public class GlassButton extends View {
    private final GlassRoot root;
    private final Palette p;
    private final Drawable icon;
    private final Glass glass = new Glass("button");
    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG), tint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path clip = new Path();

    public GlassButton(Context c, GlassRoot root, Palette p, int iconRes, String desc) {
        super(c);
        this.root = root;
        this.p = p;
        icon = c.getDrawable(iconRes).mutate();
        icon.setTint(p.label);
        shadow.setColor(p.dark ? 0xFF1C1C1E : 0xFFF4F4F6);
        shadow.setShadowLayer(Ui.dp(c, 10), 0, Ui.dp(c, 3), p.barShadow);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(Ui.dp(c, 1));
        setContentDescription(desc);
        setClickable(true);
        Ui.pressScale(this);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        float in = Ui.dp(getContext(), 2);
        r.set(in, in, w - in, h - in);
        clip.reset();
        clip.addOval(r, Path.Direction.CW);
        rim.setShader(new LinearGradient(0, 0, w, h, new int[]{Palette.alpha(p.glassRim, 0.85f),
                Palette.alpha(p.glassRim, 0.08f), Palette.alpha(p.glassRim, 0.4f)},
                null, Shader.TileMode.CLAMP));
    }

    private final Paint flat = new Paint(Paint.ANTI_ALIAS_FLAG);

    /** Back button for the non-glass styles. */
    private void drawFlat(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        int iconColor = p.label;
        switch (p.style) {
            case Palette.MATERIAL:
                flat.setColor(p.container);
                c.drawOval(r, flat);
                iconColor = p.onContainer;
                break;
            case Palette.DOODLE:
                flat.setStyle(Paint.Style.FILL);
                flat.setColor(p.dark ? 0xFF000000 : p.ink);
                c.save(); c.translate(3 * d, 3 * d); c.drawOval(r, flat); c.restore();
                flat.setColor(p.card);
                c.drawOval(r, flat);
                flat.setStyle(Paint.Style.STROKE);
                flat.setStrokeWidth(2.5f * d);
                flat.setColor(p.cardStrokeColor);
                c.drawOval(r, flat);
                break;
            case Palette.SKEUO: {
                android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{p.cardTop, p.cardBottom});
                g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                g.setStroke(Math.max(1, (int) d), p.cardStrokeColor);
                g.setBounds((int) r.left, (int) r.top, (int) r.right, (int) r.bottom);
                g.draw(c);
                break;
            }
            default: break; // minimal: just the arrow
        }
        int s = Ui.dp(getContext(), 26);
        int cx = Math.round(r.centerX()) - Ui.dp(getContext(), 1), cy = Math.round(r.centerY());
        icon.setTint(iconColor);
        icon.setBounds(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2);
        icon.draw(c);
    }

    @Override
    protected void onDraw(Canvas c) {
        if (p.style != Palette.IOS) { drawFlat(c); return; }
        float rad = r.width() / 2f;
        boolean hw = c.isHardwareAccelerated() && root.ready();
        c.save();
        c.clipOutPath(clip);
        c.drawOval(r, shadow);
        c.restore();
        float vx = getLeft() + getTranslationX(), vy = getTop() + getTranslationY();
        if (hw) {
            glass.prepare(root.contentNode, root.getWidth(), root.getHeight(),
                    vx + r.left, vy + r.top, vx + r.right, vy + r.bottom, rad,
                    Ui.dp(getContext(), 8), Ui.dp(getContext(), 7), 1f, 0.05f, 0.15f);
            c.save();
            c.clipPath(clip);
            glass.draw(c, vx, vy);
            c.restore();
        }
        tint.setColor(!hw ? p.glassTintSolid : Glass.BLUR ? p.glassTint : Palette.alpha(p.glassTint, 1.5f));
        c.drawOval(r, tint);
        c.drawOval(r, rim);
        int s = Ui.dp(getContext(), 26);
        int cx = Math.round(r.centerX()) - Ui.dp(getContext(), 1), cy = Math.round(r.centerY());
        icon.setBounds(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2);
        icon.draw(c);
    }
}
