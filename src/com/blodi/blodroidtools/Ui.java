package com.blodi.blodroidtools;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** iOS-style building blocks. */
public class Ui {
    /** Current app style (see Palette), set when the palette is resolved. */
    public static int style;

    public static Typeface font(int weight) {
        switch (style) {
            case Palette.DOODLE:
                return Typeface.create(Typeface.create("casual", Typeface.NORMAL), weight >= 600 ? 700 : 500, false);
            case Palette.MINIMAL:
                return Typeface.create(Typeface.create("sans-serif-light", Typeface.NORMAL),
                        weight >= 600 ? 500 : weight <= 300 ? 300 : 400, false);
            case Palette.SKEUO:
                return Typeface.create(Typeface.DEFAULT, weight >= 600 ? 700 : 400, false);
            default:
                return Typeface.create(Typeface.DEFAULT, weight, false);
        }
    }

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static TextView text(Context c, CharSequence s, float sp, int color, int weight) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(font(weight));
        t.setIncludeFontPadding(false);
        return t;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lpW(int w, int h, float weight) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(w, h);
        l.weight = weight;
        return l;
    }

    public static LinearLayout.LayoutParams lpM(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(l, t, r, b);
        return p;
    }

    public static GradientDrawable round(int color, float r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(r);
        return g;
    }

    public static Drawable icon(Context c, int res, int color) {
        Drawable d = c.getDrawable(res).mutate();
        d.setTint(color);
        return d;
    }

    /** Card background for the current style. */
    public static Drawable cardBg(Context c, Palette p) {
        float r = dp(c, p.cardR);
        GradientDrawable face;
        if (p.cardTop != p.cardBottom) {
            face = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{p.cardTop, p.cardBottom});
        } else {
            face = new GradientDrawable();
            face.setColor(p.card);
        }
        face.setCornerRadius(r);
        if (p.cardStroke > 0) face.setStroke(Math.max(1, dp(c, p.cardStroke)), p.cardStrokeColor);
        if (p.shadowOff > 0) {
            int off = dp(c, p.shadowOff);
            GradientDrawable sh = round(p.dark ? 0xFF000000 : p.ink, r);
            android.graphics.drawable.LayerDrawable ld = new android.graphics.drawable.LayerDrawable(
                    new Drawable[]{sh, face});
            ld.setLayerInset(0, off, off, 0, 0);
            ld.setLayerInset(1, 0, 0, off, off);
            return ld;
        }
        return face;
    }

    /** Card that holds a group of rows. */
    public static LinearLayout card(Context c, Palette p) {
        LinearLayout l = column(c);
        l.setBackground(cardBg(c, p));
        if (p.shadowOff > 0) {
            int off = dp(c, p.shadowOff);
            l.setPadding(0, 0, off, off);
        } else {
            l.setClipToOutline(true);
        }
        return l;
    }

    public static TextView sectionHeader(Context c, Palette p, String s) {
        TextView t;
        switch (p.style) {
            case Palette.IOS:
                t = text(c, s.toUpperCase(), 13, p.secondary, 400);
                t.setLetterSpacing(0.02f);
                t.setPadding(dp(c, 18), dp(c, 26), dp(c, 18), dp(c, 8));
                break;
            case Palette.DOODLE:
                t = text(c, s, 18, p.label, 700);
                t.setPaintFlags(t.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
                t.setPadding(dp(c, 6), dp(c, 26), dp(c, 18), dp(c, 8));
                break;
            case Palette.MINIMAL:
                t = text(c, s.toUpperCase(), 11, p.secondary, 500);
                t.setLetterSpacing(0.14f);
                t.setPadding(dp(c, 2), dp(c, 30), dp(c, 18), dp(c, 10));
                break;
            case Palette.SKEUO:
                t = text(c, s, 15, p.accent, 700);
                t.setPadding(dp(c, 6), dp(c, 20), dp(c, 6), dp(c, 6));
                GradientDrawable line = round(p.accent, 0);
                android.graphics.drawable.LayerDrawable ld = new android.graphics.drawable.LayerDrawable(
                        new Drawable[]{line});
                ld.setLayerGravity(0, Gravity.BOTTOM);
                ld.setLayerHeight(0, dp(c, 2));
                t.setBackground(ld);
                break;
            default:
                t = text(c, s, 14, p.accent, 500);
                t.setPadding(dp(c, 16), dp(c, 24), dp(c, 16), dp(c, 8));
                break;
        }
        return t;
    }

    public static TextView footer(Context c, Palette p, String s) {
        TextView t = text(c, s, 13, p.secondary, 400);
        t.setLineSpacing(0, 1.15f);
        t.setPadding(dp(c, 18), dp(c, 8), dp(c, 18), 0);
        return t;
    }

    public static View separator(Context c, Palette p, int insetDp) {
        View v = new View(c);
        v.setBackgroundColor(p.separator);
        v.setLayoutParams(lpM(-1, Math.max(1, dp(c, 0.5f)), dp(c, insetDp), 0, 0, 0));
        return v;
    }

    public static Drawable rowBg(Palette p) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, new ColorDrawable(p.rowPressed));
        s.addState(new int[]{}, new ColorDrawable(0));
        return s;
    }

    /** A list row: title on the left, an optional value or control on the right. */
    public static LinearLayout listRow(Context c, Palette p, String title, String value, View right,
                                       View.OnClickListener click) {
        LinearLayout row = row(c);
        row.setMinimumHeight(dp(c, 52));
        row.setPadding(dp(c, 18), dp(c, 6), dp(c, 16), dp(c, 6));
        TextView t = text(c, title, 17, p.label, 400);
        if (value != null) {
            row.addView(t, lp(-2, -2));
            TextView v = text(c, value, 17, p.secondary, 400);
            v.setGravity(Gravity.END);
            v.setSingleLine(true);
            v.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(v, lpM(0, -2, dp(c, 12), 0, 0, 0));
            ((LinearLayout.LayoutParams) v.getLayoutParams()).weight = 1;
        } else {
            row.addView(t, lpW(0, -2, 1));
        }
        if (right != null) row.addView(right, lpM(-2, -2, dp(c, 10), 0, 0, 0));
        if (click != null) {
            row.setBackground(rowBg(p));
            row.setClickable(true);
            row.setOnClickListener(click);
        }
        return row;
    }

    /** Coloured icon tile, drawn differently in every style. */
    public static View iconTile(Context c, Palette p, int res, int color) {
        FrameLayout f = new FrameLayout(c);
        int iconColor = 0xFFFFFFFF;
        switch (p.style) {
            case Palette.MATERIAL:
                f.setBackground(round(Palette.alpha(color, 0.18f), dp(c, 15)));
                iconColor = color;
                break;
            case Palette.DOODLE: {
                GradientDrawable g = round(color, dp(c, 15));
                g.setStroke(dp(c, 2.5f), p.cardStrokeColor);
                f.setBackground(g);
                iconColor = 0xFF2B2B2B;
                break;
            }
            case Palette.MINIMAL:
                iconColor = p.label;
                break;
            case Palette.SKEUO: {
                GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{Palette.mix(color, 0xFFFFFFFF, 0.35f), color, Palette.mix(color, 0xFF000000, 0.2f)});
                g.setCornerRadius(dp(c, 5));
                g.setStroke(1, Palette.mix(color, 0xFF000000, 0.4f));
                f.setBackground(g);
                break;
            }
            default:
                f.setBackground(round(color, dp(c, 8)));
                break;
        }
        ImageView iv = new ImageView(c);
        iv.setImageDrawable(icon(c, res, iconColor));
        int s = p.style == Palette.MINIMAL ? 24 : 19;
        if (p.style == Palette.MATERIAL || p.style == Palette.DOODLE) s = 20;
        f.addView(iv, new FrameLayout.LayoutParams(dp(c, s), dp(c, s), Gravity.CENTER));
        int size = p.style == Palette.MINIMAL ? 30 : p.style == Palette.MATERIAL ? 40 : 32;
        f.setLayoutParams(lp(dp(c, size), dp(c, size)));
        return f;
    }

    /** Capsule button. Filled = tinted background with white text; otherwise grey fill. */
    public static TextView capsule(Context c, Palette p, String label, boolean filled, int heightDp) {
        TextView b = text(c, label, 17, filled ? 0xFFFFFFFF : p.label, 600);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(c, 18), 0, dp(c, 18), 0);
        b.setBackground(round(filled ? p.accent : p.fill, dp(c, heightDp / 2f)));
        b.setClickable(true);
        pressScale(b);
        return b;
    }

    /** iOS 26 style press: shrink slightly and dim, spring back on release. */
    public static void pressScale(final View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View view, MotionEvent e) {
                if (!view.isEnabled()) return false;
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        view.animate().scaleX(0.96f).scaleY(0.96f).alpha(0.75f).setDuration(110).start();
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        view.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(260)
                                .setInterpolator(new android.view.animation.OvershootInterpolator(2.2f)).start();
                        break;
                }
                return false;
            }
        });
    }
}
