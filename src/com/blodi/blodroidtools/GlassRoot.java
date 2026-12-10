package com.blodi.blodroidtools;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RecordingCanvas;
import android.graphics.RenderNode;
import android.view.View;
import android.widget.FrameLayout;

/**
 * Root layout. It records the scrolling content into a RenderNode so the floating glass
 * pieces (tab bar, top edge) can re-draw the same pixels blurred and refracted, live.
 */
public class GlassRoot extends FrameLayout {
    public final RenderNode contentNode = new RenderNode("content");
    private View content;
    private int bgColor;
    private boolean recorded;

    public GlassRoot(Context c, int bgColor) {
        super(c);
        this.bgColor = bgColor;
        Glass.backdrop = bgColor;
    }

    public void setContent(View v) {
        content = v;
        addView(v, 0, new LayoutParams(-1, -1));
    }

    private View overlay;
    private boolean propagating;

    /** A full-screen overlay hides everything else, so the app skips drawing (and blurring) the rest. */
    public void setOverlay(View v) {
        overlay = v;
        invalidate();
    }

    /** Anything changing behind the glass must repaint the whole glass, otherwise Android only
     *  redraws a small damaged area and the blurred copy ends up half-updated (flicker, black boxes). */
    @Override
    public void onDescendantInvalidated(View child, View target) {
        super.onDescendantInvalidated(child, target);
        if (propagating || child != content) return;
        propagating = true;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v != content && v.getVisibility() == VISIBLE) v.invalidate();
        }
        propagating = false;
    }

    public boolean ready() {
        return recorded;
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        if (overlay != null && overlay.getVisibility() == VISIBLE) {
            canvas.drawColor(0xFF000000);
            drawChild(canvas, overlay, getDrawingTime());
            return;
        }
        if (content == null || !canvas.isHardwareAccelerated()) {
            canvas.drawColor(bgColor);
            super.dispatchDraw(canvas);
            return;
        }
        long time = getDrawingTime();
        contentNode.setPosition(0, 0, getWidth(), getHeight());
        RecordingCanvas rc = contentNode.beginRecording();
        rc.drawColor(bgColor);
        drawChild(rc, content, time);
        contentNode.endRecording();
        recorded = true;
        canvas.drawRenderNode(contentNode);
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v != content && (v.getVisibility() == VISIBLE || v.getAnimation() != null)) {
                drawChild(canvas, v, time);
            }
        }
    }
}
