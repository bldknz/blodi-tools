package com.blodi.blodroidtools;

import android.content.SharedPreferences;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

/** "Settings" tab, laid out like iOS Settings. */
public class SettingsPage {
    public static void build(final MainActivity a, LinearLayout page) {
        final Palette p = a.p;
        final SharedPreferences prefs = Palette.prefs(a);

        View st = Ui.sectionHeader(a, p, "Style");
        st.setPadding(st.getPaddingLeft(), a.dp(10), st.getPaddingRight(), st.getPaddingBottom());
        page.addView(st);
        LinearLayout styles = Ui.card(a, p);
        for (int i = 0; i < Palette.STYLE_NAMES.length; i++) {
            final int sidx = i;
            if (i > 0) styles.addView(Ui.separator(a, p, 18));
            ImageView ck = new ImageView(a);
            ck.setImageDrawable(Ui.icon(a, R.drawable.ic_check, p.accent));
            ck.setVisibility(i == p.style ? View.VISIBLE : View.INVISIBLE);
            ck.setLayoutParams(Ui.lp(a.dp(22), a.dp(22)));
            LinearLayout row = Ui.listRow(a, p, Palette.STYLE_NAMES[i], null, ck, new View.OnClickListener() {
                public void onClick(View v) {
                    prefs.edit().putInt(Palette.K_STYLE, sidx).apply();
                    a.recreate();
                }
            });
            android.widget.TextView info = Ui.text(a, Palette.STYLE_INFO[i], 13, p.secondary, 400);
            info.setPadding(0, a.dp(2), 0, 0);
            // put the description under the title
            android.view.View title = row.getChildAt(0);
            row.removeViewAt(0);
            LinearLayout col = Ui.column(a);
            col.addView(title, Ui.lp(-2, -2));
            col.addView(info);
            row.addView(col, 0, Ui.lpW(0, -2, 1));
            styles.addView(row);
        }
        page.addView(styles, Ui.lp(-1, -2));

        View h = Ui.sectionHeader(a, p, "Appearance");
        h.setPadding(h.getPaddingLeft(), a.dp(10), h.getPaddingRight(), h.getPaddingBottom());
        page.addView(h);
        LinearLayout look = Ui.card(a, p);
        String[] names = {"Automatic", "Light", "Dark"};
        int current = prefs.getInt(Palette.K_THEME, 0);
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            if (i > 0) look.addView(Ui.separator(a, p, 18));
            ImageView check = new ImageView(a);
            check.setImageDrawable(Ui.icon(a, R.drawable.ic_check, p.accent));
            check.setVisibility(i == current ? View.VISIBLE : View.INVISIBLE);
            check.setLayoutParams(Ui.lp(a.dp(22), a.dp(22)));
            look.addView(Ui.listRow(a, p, names[i], null, check, new View.OnClickListener() {
                public void onClick(View v) {
                    prefs.edit().putInt(Palette.K_THEME, idx).apply();
                    a.recreate();
                }
            }));
        }
        page.addView(look, Ui.lp(-1, -2));
        page.addView(Ui.footer(a, p, "Automatic follows your phone's light or dark setting."));

        page.addView(Ui.sectionHeader(a, p, "Units and speed"));
        LinearLayout u = Ui.card(a, p);
        Segmented unit = new Segmented(a, p, new String[]{"°C", "°F"}, prefs.getInt(Palette.K_UNIT, 0));
        unit.setOnPick(new Segmented.OnPick() {
            public void pick(int i) { prefs.edit().putInt(Palette.K_UNIT, i).apply(); }
        });
        u.addView(Ui.listRow(a, p, "Temperature", null, unit, null));
        u.addView(Ui.separator(a, p, 18));
        Segmented rate = new Segmented(a, p, new String[]{"Normal", "Fast"}, prefs.getInt(Palette.K_RATE, 0));
        rate.setOnPick(new Segmented.OnPick() {
            public void pick(int i) { prefs.edit().putInt(Palette.K_RATE, i).apply(); }
        });
        u.addView(Ui.listRow(a, p, "Sensor update rate", null, rate, null));
        page.addView(u, Ui.lp(-1, -2));
        page.addView(Ui.footer(a, p, "Fast updates the sensor graphs more often but uses more battery."));

        if (p.style == Palette.IOS) {
            page.addView(Ui.sectionHeader(a, p, "Liquid Glass"));
            LinearLayout glass = Ui.card(a, p);
            String status = Glass.SHADER ? "Full" : Glass.BLUR ? "Blur only" : "Off";
            glass.addView(Ui.listRow(a, p, "Glass effects", status, null, null));
            page.addView(glass, Ui.lp(-1, -2));
            page.addView(Ui.footer(a, p, "Hold the tab bar and slide to switch tabs. Blur needs Android 12, "
                    + "and the bending lens needs Android 13 or newer."));
        }
    }
}
