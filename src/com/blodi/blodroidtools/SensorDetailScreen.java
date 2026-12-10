package com.blodi.blodroidtools;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public class SensorDetailScreen extends Screen {
    private final Sensor s;
    private SensorManager sm;
    private TextView[] axis;
    private TextView summary;
    private LiveChart chart;
    private IosSwitch pause;
    private long lastChart;
    private final SensorEventListener l = new SensorEventListener() {
        public void onSensorChanged(SensorEvent e) {
            if (pause != null && pause.isChecked()) return;
            int n = Math.min(SensorInfo.axes(s), e.values.length);
            for (int i = 0; i < n; i++) axis[i].setText(SensorInfo.number(e.values[i]));
            if (summary != null) summary.setText(SensorInfo.format(s, e.values));
            long now = System.currentTimeMillis();
            if (now - lastChart >= 40) {
                lastChart = now;
                chart.add(e.values);
            }
        }
        public void onAccuracyChanged(Sensor sn, int acc) {}
    };

    public SensorDetailScreen(MainActivity a, Sensor s) {
        super(a);
        this.s = s;
    }

    public String title() { return SensorInfo.name(s); }

    protected View build() {
        sm = (SensorManager) a.getSystemService(android.content.Context.SENSOR_SERVICE);
        LinearLayout page = Ui.column(a);
        int n = SensorInfo.axes(s);
        String unit = SensorInfo.unit(s.getType());

        // Live values
        View h = Ui.sectionHeader(a, p, "Live" + (unit.isEmpty() ? "" : " · " + unit));
        h.setPadding(h.getPaddingLeft(), dp(10), h.getPaddingRight(), h.getPaddingBottom());
        page.addView(h);
        LinearLayout live = Ui.card(a, p);
        axis = new TextView[n];
        String[] names = SensorInfo.axisNames(s);
        int[] cols = {p.accent, p.green, p.orange};
        LinearLayout vrow = Ui.row(a);
        vrow.setPadding(dp(16), dp(16), dp(16), dp(10));
        for (int i = 0; i < n; i++) {
            LinearLayout c = Ui.column(a);
            c.setGravity(Gravity.CENTER_HORIZONTAL);
            axis[i] = Ui.text(a, "—", n == 1 ? 40 : 21, p.label, 700);
            axis[i].setFontFeatureSettings("tnum");
            axis[i].setSingleLine(true);
            c.addView(axis[i]);
            TextView nm = Ui.text(a, names[i], 13, cols[i % 3], 600);
            nm.setPadding(0, dp(4), 0, 0);
            c.addView(nm);
            vrow.addView(c, Ui.lpW(0, -2, 1));
        }
        live.addView(vrow);
        if (s.getType() == Sensor.TYPE_PROXIMITY || s.getType() == Sensor.TYPE_STEP_DETECTOR) {
            summary = Ui.text(a, "Waiting for data…", 15, p.secondary, 500);
            summary.setGravity(Gravity.CENTER);
            summary.setPadding(0, 0, 0, dp(10));
            live.addView(summary);
        }
        int[] colors = n == 1 ? new int[]{p.accent} : cols;
        chart = new LiveChart(a, p, n, 150, colors);
        chart.setMinSpan(Math.max(0.2f, s.getResolution() * 10f));
        live.addView(chart, Ui.lpM(-1, dp(150), dp(14), 0, dp(10), dp(12)));
        page.addView(live, Ui.lp(-1, -2));

        LinearLayout ctl = Ui.card(a, p);
        pause = new IosSwitch(a, p);
        ctl.addView(Ui.listRow(a, p, "Pause", null, pause, new View.OnClickListener() {
            public void onClick(View v) { pause.toggle(); }
        }));
        page.addView(ctl, Ui.lpM(-1, -2, 0, dp(14), 0, 0));

        // Details
        page.addView(Ui.sectionHeader(a, p, "Details"));
        LinearLayout d = Ui.card(a, p);
        String[][] rows = {
                {"Name", s.getName()},
                {"Vendor", s.getVendor()},
                {"Type", s.getStringType()},
                {"Version", String.valueOf(s.getVersion())},
                {"Maximum range", SensorInfo.number(s.getMaximumRange()) + (unit.isEmpty() ? "" : " " + unit)},
                {"Resolution", String.valueOf(s.getResolution())},
                {"Power", s.getPower() + " mA"},
                {"Minimum delay", s.getMinDelay() == 0 ? "On change" : s.getMinDelay() + " µs"},
        };
        for (int i = 0; i < rows.length; i++) {
            if (i > 0) d.addView(Ui.separator(a, p, 18));
            d.addView(Ui.listRow(a, p, rows[i][0], rows[i][1], null, null));
        }
        page.addView(d, Ui.lp(-1, -2));
        return page;
    }

    public void onShow() {
        view();
        int rate = Palette.prefs(a).getInt(Palette.K_RATE, 0) == 1
                ? SensorManager.SENSOR_DELAY_GAME : SensorManager.SENSOR_DELAY_UI;
        try { sm.registerListener(l, s, rate); } catch (Exception ignored) {}
    }

    public void onHide() { if (sm != null) sm.unregisterListener(l); }
}
