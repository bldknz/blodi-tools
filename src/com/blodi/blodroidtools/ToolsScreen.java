package com.blodi.blodroidtools;

import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

/** Home of the Tools tab. More tools can be added to the list later. */
public class ToolsScreen extends Screen {
    public ToolsScreen(MainActivity a) { super(a); }

    public String title() { return "Tools"; }

    private View tool(int icon, int color, String name, String sub, View.OnClickListener click) {
        LinearLayout row = Ui.row(a);
        row.setPadding(dp(16), dp(12), dp(14), dp(12));
        row.setMinimumHeight(dp(64));
        row.addView(Ui.iconTile(a, p, icon, color));
        LinearLayout col = Ui.column(a);
        col.setPadding(dp(14), 0, 0, 0);
        col.addView(Ui.text(a, name, 17, p.label, 400));
        android.widget.TextView s = Ui.text(a, sub, 13, p.secondary, 400);
        s.setPadding(0, dp(3), 0, 0);
        col.addView(s);
        row.addView(col, Ui.lpW(0, -2, 1));
        ImageView ch = new ImageView(a);
        ch.setImageDrawable(Ui.icon(a, R.drawable.ic_chevron, p.tertiary));
        row.addView(ch, Ui.lp(dp(20), dp(20)));
        row.setBackground(Ui.rowBg(p));
        row.setClickable(true);
        row.setOnClickListener(click);
        return row;
    }

    protected View build() {
        LinearLayout page = Ui.column(a);
        View h = Ui.sectionHeader(a, p, "Hardware");
        h.setPadding(h.getPaddingLeft(), dp(10), h.getPaddingRight(), h.getPaddingBottom());
        page.addView(h);
        LinearLayout card = Ui.card(a, p);
        int n = ((SensorManager) a.getSystemService(android.content.Context.SENSOR_SERVICE))
                .getSensorList(Sensor.TYPE_ALL).size();
        card.addView(tool(R.drawable.ic_motion, p.accent, "Sensor Test", n + " sensors found",
                new View.OnClickListener() { public void onClick(View v) { a.push(new SensorListScreen(a)); } }));
        card.addView(Ui.separator(a, p, 60));
        card.addView(tool(R.drawable.ic_thermo, p.orange, "Temperature", "Battery and thermal state",
                new View.OnClickListener() { public void onClick(View v) { a.push(new TemperatureScreen(a)); } }));
        card.addView(Ui.separator(a, p, 60));
        card.addView(tool(R.drawable.ic_apps, p.purple, "Launcher Sim", "App open and close animations",
                new View.OnClickListener() { public void onClick(View v) { a.openLauncher(); } }));
        page.addView(card, Ui.lp(-1, -2));
        page.addView(Ui.footer(a, p, "More tools are coming soon."));
        return page;
    }
}
