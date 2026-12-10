package com.blodi.blodroidtools;

import android.graphics.Canvas;
import android.graphics.RecordingCanvas;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.Build;

/**
 * One piece of Liquid Glass. It re-draws the app content that sits behind a rounded shape,
 * blurred (Android 12+) and bent/magnified at the edges by a GPU shader (Android 13+).
 */
public class Glass {
    public static int backdrop = 0xFF000000;
    public static final boolean BLUR = Build.VERSION.SDK_INT >= 31;
    public static final boolean SHADER = Build.VERSION.SDK_INT >= 33;

    /** AGSL: rounded-rect lens. Pixels near the rim sample from further out (refraction),
     *  the middle is optionally magnified, colour channels split slightly at the edge. */
    private static final String SRC =
            "uniform shader content;\n"
            + "uniform float4 rect;\n"
            + "uniform float radius;\n"
            + "uniform float refraction;\n"
            + "uniform float zoom;\n"
            + "uniform float chroma;\n"
            + "uniform float shine;\n"
            + "float sdf(float2 p, float2 b, float r) {\n"
            + "  float2 q = abs(p) - b + float2(r, r);\n"
            + "  return length(max(q, float2(0.0, 0.0))) + min(max(q.x, q.y), 0.0) - r;\n"
            + "}\n"
            + "half4 main(float2 coord) {\n"
            + "  float2 center = (rect.xy + rect.zw) * 0.5;\n"
            + "  float2 hb = (rect.zw - rect.xy) * 0.5;\n"
            + "  float2 p = coord - center;\n"
            + "  float d = sdf(p, hb, radius);\n"
            + "  if (d > 0.0) { return content.eval(coord); }\n"
            + "  float t = clamp(-d / max(refraction, 0.001), 0.0, 1.0);\n"
            + "  float bend = (1.0 - t) * (1.0 - t);\n"
            + "  float2 n = float2(sdf(p + float2(1.0, 0.0), hb, radius) - sdf(p - float2(1.0, 0.0), hb, radius),\n"
            + "                    sdf(p + float2(0.0, 1.0), hb, radius) - sdf(p - float2(0.0, 1.0), hb, radius));\n"
            + "  float len = length(n);\n"
            + "  if (len > 0.0001) { n = n / len; } else { n = float2(0.0, 0.0); }\n"
            + "  float2 base = center + p / zoom;\n"
            + "  float2 off = n * bend * refraction;\n"
            + "  half4 cg = content.eval(base + off);\n"
            + "  half4 cr = content.eval(base + off * (1.0 + chroma));\n"
            + "  half4 cb = content.eval(base + off * (1.0 - chroma));\n"
            + "  half4 col = half4(cr.r, cg.g, cb.b, cg.a);\n"
            + "  float light = shine * bend * clamp(0.6 - n.y * 0.8 - n.x * 0.2, 0.0, 1.0);\n"
            + "  col.rgb = col.rgb + half3(light, light, light) * col.a;\n"
            + "  return col;\n"
            + "}\n";

    private final RenderNode node;
    private Object shader; // RuntimeShader on Android 13+
    private int regionL = Integer.MIN_VALUE, regionT, regionR, regionB;
    private final float[] last = new float[10];
    private boolean hasEffect;
    private static boolean shaderBroken;

    public Glass(String name) {
        node = new RenderNode(name);
    }

    /**
     * Prepares the glass for a shape at (l,t,r,b) in the content's coordinates.
     * @param bounds width/height of the content, used to clamp the sampled region
     */
    public void prepare(RenderNode content, int boundsW, int boundsH,
                        float l, float t, float r, float b, float radius,
                        float blur, float refraction, float zoom, float chroma, float shine) {
        float pad = refraction * (1.5f + chroma) + blur * 3f + 4f;
        if (zoom > 1f) pad += Math.max(r - l, b - t) * (zoom - 1f);
        // The region may extend past the screen; that part is filled with the backdrop colour
        // so blur and refraction never sample transparent (black) pixels.
        int rl = (int) Math.floor(l - pad);
        int rt = (int) Math.floor(t - pad);
        int rr = (int) Math.ceil(r + pad);
        int rb = (int) Math.ceil(b + pad);
        if (rr <= rl || rb <= rt) return;
        boolean moved = rl != regionL || rt != regionT || rr != regionR || rb != regionB;
        if (moved) {
            regionL = rl; regionT = rt; regionR = rr; regionB = rb;
            node.setPosition(0, 0, rr - rl, rb - rt);
            RecordingCanvas rc = node.beginRecording();
            rc.drawColor(backdrop);
            rc.translate(-rl, -rt);
            rc.drawRenderNode(content);
            node.endRecording();
        }
        float ll = l - rl, lt = t - rt, lr = r - rl, lb = b - rt;
        float[] now = {ll, lt, lr, lb, radius, blur, refraction, zoom, chroma, shine};
        boolean changed = !hasEffect;
        for (int i = 0; i < now.length && !changed; i++) changed = Math.abs(now[i] - last[i]) > 0.01f;
        if (!changed) return;
        System.arraycopy(now, 0, last, 0, now.length);
        hasEffect = true;
        if (!BLUR) return;
        RenderEffect effect = blur > 0.5f
                ? RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP) : null;
        if (SHADER && !shaderBroken && (refraction > 0.5f || zoom > 1.001f)) {
            try {
                if (shader == null) shader = new RuntimeShader(SRC);
                RuntimeShader s = (RuntimeShader) shader;
                s.setFloatUniform("rect", ll, lt, lr, lb);
                s.setFloatUniform("radius", Math.min(radius, Math.min(lr - ll, lb - lt) / 2f));
                s.setFloatUniform("refraction", Math.max(refraction, 0.001f));
                s.setFloatUniform("zoom", zoom);
                s.setFloatUniform("chroma", chroma);
                s.setFloatUniform("shine", shine);
                RenderEffect lens = RenderEffect.createRuntimeShaderEffect(s, "content");
                effect = effect == null ? lens : RenderEffect.createChainEffect(lens, effect);
            } catch (Throwable err) {
                shaderBroken = true; // fall back to blur only
            }
        }
        node.setRenderEffect(effect);
    }

    /** Draws the prepared glass. (viewLeft, viewTop) is the drawing view's position in the content. */
    public void draw(Canvas c, float viewLeft, float viewTop) {
        if (regionL == Integer.MIN_VALUE) return;
        c.save();
        c.translate(regionL - viewLeft, regionT - viewTop);
        c.drawRenderNode(node);
        c.restore();
    }
}
