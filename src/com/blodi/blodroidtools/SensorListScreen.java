package com.blodi.blodroidtools;

import android.Manifest;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.content.pm.PackageManager;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class SensorListScreen extends Screen {
    private SensorManager sm;
    private final List<Sensor> sensors = new ArrayList<>();
    private final HashMap<Sensor, Integer> index = new HashMap<>();
    private TextView[] vals;
    private long[] lastUpd;
    private final SensorEventListener l = new SensorEventListener() {
        public void onSensorChanged(SensorEvent e) {
            Integer i = index.get(e.sensor);
            if (i == null) return;
            long now = System.currentTimeMillis();
            if (now - lastUpd[i] < 150 && e.sensor.getType() != Sensor.TYPE_PROXIMITY) return;
            lastUpd[i] = now;
            vals[i].setText(SensorInfo.format(e.sensor, e.values));
        }
        public void onAccuracyChanged(Sensor s, int acc) {}
    };

    public SensorListScreen(MainActivity a) { super(a); }

    public String title() { return "Sensor Test"; }

    static String permFor(Sensor s) {
        switch (s.getType()) {
            case Sensor.TYPE_STEP_COUNTER: case Sensor.TYPE_STEP_DETECTOR: return Manifest.permission.ACTIVITY_RECOGNITION;
            case Sensor.TYPE_HEART_RATE: return Manifest.permission.BODY_SENSORS;
            default: return null;
        }
    }

    private boolean granted(Sensor s) {
        String perm = permFor(s);
        return perm == null || a.checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED;
    }

    protected View build() {
        sm = (SensorManager) a.getSystemService(android.content.Context.SENSOR_SERVICE);
        // Hide duplicate "wake-up" variants when the normal one exists
        for (Sensor s : sm.getSensorList(Sensor.TYPE_ALL)) {
            boolean dup = false;
            if (s.isWakeUpSensor()) {
                for (Sensor o : sm.getSensorList(Sensor.TYPE_ALL)) if (o.getType() == s.getType() && !o.isWakeUpSensor()) dup = true;
            }
            if (!dup) sensors.add(s);
        }
        vals = new TextView[sensors.size()];
        lastUpd = new long[sensors.size()];
        LinearLayout page = Ui.column(a);
        View h = Ui.sectionHeader(a, p, sensors.size() + " sensors");
        h.setPadding(h.getPaddingLeft(), dp(10), h.getPaddingRight(), h.getPaddingBottom());
        page.addView(h);
        LinearLayout card = Ui.card(a, p);
        for (int i = 0; i < sensors.size(); i++) {
            final Sensor s = sensors.get(i);
            index.put(s, i);
            if (i > 0) card.addView(Ui.separator(a, p, 60));
            LinearLayout row = Ui.row(a);
            row.setPadding(dp(16), dp(10), dp(14), dp(10));
            row.setMinimumHeight(dp(60));
            row.addView(Ui.iconTile(a, p, SensorInfo.icon(s.getType()), SensorInfo.color(s.getType(), p)));
            LinearLayout col = Ui.column(a);
            col.setPadding(dp(14), 0, 0, 0);
            col.addView(Ui.text(a, SensorInfo.name(s), 17, p.label, 400));
            vals[i] = Ui.text(a, granted(s) ? "Waiting for data…" : "Tap to allow access", 13, p.secondary, 400);
            vals[i].setPadding(0, dp(3), 0, 0);
            vals[i].setFontFeatureSettings("tnum");
            vals[i].setSingleLine(true);
            col.addView(vals[i]);
            row.addView(col, Ui.lpW(0, -2, 1));
            ImageView ch = new ImageView(a);
            ch.setImageDrawable(Ui.icon(a, R.drawable.ic_chevron, p.tertiary));
            row.addView(ch, Ui.lp(dp(20), dp(20)));
            row.setBackground(Ui.rowBg(p));
            row.setClickable(true);
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (!granted(s)) a.requestPerm(permFor(s));
                    else a.push(new SensorDetailScreen(a, s));
                }
            });
            card.addView(row);
        }
        page.addView(card, Ui.lp(-1, -2));
        page.addView(Ui.footer(a, p, "Values update live. Tap a sensor for a graph and details. "
                + "Some sensors only report when something changes, like steps or proximity."));
        return page;
    }

    public void onShow() {
        view();
        for (Sensor s : sensors) {
            if (!granted(s)) continue;
            try { sm.registerListener(l, s, SensorManager.SENSOR_DELAY_UI); } catch (Exception ignored) {}
        }
    }

    public void onHide() { if (sm != null) sm.unregisterListener(l); }
}
