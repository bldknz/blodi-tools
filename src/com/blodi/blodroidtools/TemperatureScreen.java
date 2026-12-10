package com.blodi.blodroidtools;

import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TemperatureScreen extends Screen {
    private final Handler h = new Handler(Looper.getMainLooper());
    private TempGauge gauge;
    private TextView state, minMax, level, volt, health, charge, thermal, headroom;
    private LiveChart chart;
    private float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
    private final List<File> zoneFiles = new ArrayList<>();
    private final List<TextView> zoneVals = new ArrayList<>();
    private boolean running;
    private final Runnable tick = new Runnable() {
        public void run() {
            if (!running) return;
            update();
            h.postDelayed(this, 2000);
        }
    };

    public TemperatureScreen(MainActivity a) { super(a); }

    public String title() { return "Temperature"; }

    protected View build() {
        LinearLayout page = Ui.column(a);
        View hd = Ui.sectionHeader(a, p, "Battery");
        hd.setPadding(hd.getPaddingLeft(), dp(10), hd.getPaddingRight(), hd.getPaddingBottom());
        page.addView(hd);
        LinearLayout card = Ui.card(a, p);
        gauge = new TempGauge(a, p);
        card.addView(gauge, Ui.lpM(-1, dp(250), dp(30), dp(10), dp(30), 0));
        state = Ui.text(a, "—", 17, p.green, 600);
        state.setGravity(Gravity.CENTER);
        card.addView(state, Ui.lpM(-1, -2, 0, 0, 0, dp(4)));
        minMax = Ui.text(a, "", 13, p.secondary, 400);
        minMax.setGravity(Gravity.CENTER);
        card.addView(minMax, Ui.lpM(-1, -2, 0, 0, 0, dp(16)));
        page.addView(card, Ui.lp(-1, -2));

        page.addView(Ui.sectionHeader(a, p, "Last 2 minutes"));
        LinearLayout hc = Ui.card(a, p);
        chart = new LiveChart(a, p, 1, 60, new int[]{p.orange});
        chart.setMinSpan(2f);
        hc.addView(chart, Ui.lpM(-1, dp(140), dp(14), dp(14), dp(10), dp(12)));
        page.addView(hc, Ui.lp(-1, -2));

        page.addView(Ui.sectionHeader(a, p, "Battery details"));
        LinearLayout d = Ui.card(a, p);
        level = Ui.text(a, "", 17, p.secondary, 400);
        volt = Ui.text(a, "", 17, p.secondary, 400);
        health = Ui.text(a, "", 17, p.secondary, 400);
        charge = Ui.text(a, "", 17, p.secondary, 400);
        d.addView(valueRow("Level", level));
        d.addView(Ui.separator(a, p, 18));
        d.addView(valueRow("Charging", charge));
        d.addView(Ui.separator(a, p, 18));
        d.addView(valueRow("Voltage", volt));
        d.addView(Ui.separator(a, p, 18));
        d.addView(valueRow("Health", health));
        page.addView(d, Ui.lp(-1, -2));

        page.addView(Ui.sectionHeader(a, p, "Thermal state"));
        LinearLayout t = Ui.card(a, p);
        thermal = Ui.text(a, "", 17, p.secondary, 400);
        headroom = Ui.text(a, "", 17, p.secondary, 400);
        t.addView(valueRow("Status", thermal));
        t.addView(Ui.separator(a, p, 18));
        t.addView(valueRow("Headroom", headroom));
        page.addView(t, Ui.lp(-1, -2));
        page.addView(Ui.footer(a, p, "Headroom shows how close the phone is to throttling. "
                + "100% means it will start slowing down."));

        findZones();
        page.addView(Ui.sectionHeader(a, p, "Thermal sensors"));
        LinearLayout z = Ui.card(a, p);
        if (zoneFiles.isEmpty()) {
            z.addView(Ui.listRow(a, p, "Not available", "Blocked by Android", null, null));
        } else {
            for (int i = 0; i < zoneFiles.size(); i++) {
                File dir = zoneFiles.get(i).getParentFile();
                TextView v = Ui.text(a, "", 17, p.secondary, 400);
                v.setFontFeatureSettings("tnum");
                zoneVals.add(v);
                if (i > 0) z.addView(Ui.separator(a, p, 18));
                z.addView(valueRow(prettyZone(read(new File(dir, "type"))), v));
            }
        }
        page.addView(z, Ui.lp(-1, -2));
        return page;
    }

    private View valueRow(String title, TextView value) {
        LinearLayout row = Ui.row(a);
        row.setMinimumHeight(dp(48));
        row.setPadding(dp(18), dp(6), dp(16), dp(6));
        row.addView(Ui.text(a, title, 17, p.label, 400), Ui.lpW(0, -2, 1));
        value.setFontFeatureSettings("tnum");
        row.addView(value);
        return row;
    }

    private static String read(File f) {
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String s = r.readLine();
            return s == null ? null : s.trim();
        } catch (Exception e) {
            return null;
        }
    }

    private static String prettyZone(String raw) {
        if (raw == null || raw.isEmpty()) return "Sensor";
        String s = raw.replace('_', ' ').replace('-', ' ');
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private void findZones() {
        File[] dirs = new File("/sys/class/thermal").listFiles();
        if (dirs == null) return;
        Arrays.sort(dirs);
        for (File d : dirs) {
            if (!d.getName().startsWith("thermal_zone")) continue;
            File t = new File(d, "temp");
            String v = read(t);
            if (v == null) continue;
            try {
                float c = Float.parseFloat(v);
                if (Math.abs(c) > 1000) c /= 1000f;
                if (c < -20 || c > 150) continue;
            } catch (Exception e) { continue; }
            zoneFiles.add(t);
            if (zoneFiles.size() >= 14) break;
        }
    }

    private static String healthName(int v) {
        switch (v) {
            case BatteryManager.BATTERY_HEALTH_GOOD: return "Good";
            case BatteryManager.BATTERY_HEALTH_OVERHEAT: return "Overheating";
            case BatteryManager.BATTERY_HEALTH_DEAD: return "Dead";
            case BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE: return "Over voltage";
            case BatteryManager.BATTERY_HEALTH_COLD: return "Cold";
            case BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE: return "Failure";
            default: return "Unknown";
        }
    }

    private static final String[] THERMAL = {"None", "Light", "Moderate", "Severe", "Critical", "Emergency", "Shutdown"};

    private void update() {
        Intent i = a.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i != null) {
            float c = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
            if (c > -50) {
                min = Math.min(min, c);
                max = Math.max(max, c);
                String word; int col;
                if (c < 20) { word = "Cool"; col = p.teal; }
                else if (c < 38) { word = "Normal"; col = p.green; }
                else if (c < 43) { word = "Warm"; col = p.orange; }
                else { word = "Hot"; col = p.red; }
                state.setText(word);
                state.setTextColor(col);
                gauge.set(c, Palette.temp(a, c, 1), "Battery");
                minMax.setText("Min " + Palette.temp(a, min, 1) + "   ·   Max " + Palette.temp(a, max, 1));
                chart.add(new float[]{Palette.fahrenheit(a) ? c * 9f / 5f + 32f : c});
            }
            int lv = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), sc = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            level.setText(lv < 0 ? "—" : Math.round(lv * 100f / sc) + "%");
            volt.setText(i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) / 1000f + " V");
            health.setText(healthName(i.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)));
            int st = i.getIntExtra(BatteryManager.EXTRA_STATUS, 0);
            int plug = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
            String how = (plug & BatteryManager.BATTERY_PLUGGED_USB) != 0 ? "USB"
                    : (plug & BatteryManager.BATTERY_PLUGGED_AC) != 0 ? "AC"
                    : (plug & BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 ? "Wireless" : "";
            charge.setText(st == BatteryManager.BATTERY_STATUS_CHARGING ? "Yes" + (how.isEmpty() ? "" : " · " + how)
                    : st == BatteryManager.BATTERY_STATUS_FULL ? "Full" : "No");
        }
        PowerManager pm = (PowerManager) a.getSystemService(android.content.Context.POWER_SERVICE);
        try {
            int ts = pm.getCurrentThermalStatus();
            thermal.setText(ts >= 0 && ts < THERMAL.length ? THERMAL[ts] : "Unknown");
        } catch (Throwable e) { thermal.setText("Unknown"); }
        try {
            float hr = pm.getThermalHeadroom(10);
            headroom.setText(Float.isNaN(hr) ? "Not supported" : Math.round(hr * 100) + "%");
        } catch (Throwable e) { headroom.setText("Not supported"); }
        for (int k = 0; k < zoneFiles.size(); k++) {
            String v = read(zoneFiles.get(k));
            String out = "—";
            try {
                float c = Float.parseFloat(v);
                if (Math.abs(c) > 1000) c /= 1000f;
                out = Palette.temp(a, c, 1);
            } catch (Exception ignored) {}
            zoneVals.get(k).setText(out);
        }
    }

    public void onShow() {
        view();
        running = true;
        h.removeCallbacks(tick);
        h.post(tick);
    }

    public void onHide() {
        running = false;
        h.removeCallbacks(tick);
    }
}
