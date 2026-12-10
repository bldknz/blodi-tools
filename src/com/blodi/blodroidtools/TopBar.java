package com.blodi.blodroidtools;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.text.TextPaint;
import android.view.View;

/** iOS scroll-edge effect: content blurs and fades under the status bar, and a small
 *  centred title appears once the large title has scrolled away. */
public class TopBar extends View {
    private final GlassRoot root;
    private final Palette p;
    private final Glass glass = new Glass("top");
    private final Paint tint = new Paint(), mask = new Paint();
    private final TextPaint title = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private String titleText = "Blodroid";
    private float scroll;
    private int statusInset;

    public TopBar(Context c, GlassRoot root, Palette p) {
        super(c);
        this.root = root;
        this.p = p;
        mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        title.setTextAlign(Paint.Align.CENTER);
        title.setTextSize(Ui.dp(c, 17));
        title.setTypeface(Ui.font(600));
        title.setColor(p.label);
    }

    public void setStatusInset(int px) { statusInset = px; invalidate(); }
    public void setScroll(float y) { scroll = y; invalidate(); }
    public void setTitle(String s) { titleText = s; invalidate(); }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        mask.setShader(new LinearGradient(0, h * 0.45f, 0, h, 0xFF000000, 0x00000000, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        float a = Math.max(0f, Math.min(1f, scroll / (40 * d)));
        if (a <= 0f) return;
        int w = getWidth(), h = getHeight();
        if (p.style != Palette.IOS) {
            tint.setColor(Palette.alpha(p.style == Palette.MATERIAL ? p.card : p.bg, a));
            c.drawRect(0, 0, w, h, tint);
            tint.setColor(Palette.alpha(p.separator, a));
            c.drawRect(0, h - Math.max(1f, 0.8f * d), w, h, tint);
            float fa = Math.max(0f, Math.min(1f, (scroll - 34 * d) / (16 * d)));
            if (fa > 0f) {
                title.setAlpha(Math.round(255 * fa));
                c.drawText(titleText, w / 2f, statusInset + 27 * d, title);
            }
            return;
        }
        int save = c.saveLayerAlpha(0, 0, w, h, Math.round(255 * a));
        boolean hw = c.isHardwareAccelerated() && root.ready();
        if (hw && Glass.BLUR) {
            float vx = getLeft(), vy = getTop();
            glass.prepare(root.contentNode, root.getWidth(), root.getHeight(),
                    vx, vy, vx + w, vy + h, 0, 18 * d, 0, 1f, 0f, 0f);
            glass.draw(c, vx, vy);
            tint.setColor(Palette.alpha(p.bg, 0.55f));
        } else {
            tint.setColor(Palette.alpha(p.bg, 0.94f));
        }
        c.drawRect(0, 0, w, h, tint);
        c.drawRect(0, 0, w, h, mask);
        c.restoreToCount(save);

        float ta = Math.max(0f, Math.min(1f, (scroll - 34 * d) / (16 * d)));
        if (ta > 0f) {
            title.setAlpha(Math.round(255 * ta));
            c.drawText(titleText, w / 2f, statusInset + 27 * d, title);
        }
    }
}
