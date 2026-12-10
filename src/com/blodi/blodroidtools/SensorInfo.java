package com.blodi.blodroidtools;

import android.hardware.Sensor;

import java.util.Locale;

/** Friendly names, units, icons and value formatting for Android sensors. */
public class SensorInfo {

    public static String name(Sensor s) {
        switch (s.getType()) {
            case Sensor.TYPE_ACCELEROMETER: return "Accelerometer";
            case Sensor.TYPE_ACCELEROMETER_UNCALIBRATED: return "Accelerometer (raw)";
            case Sensor.TYPE_LINEAR_ACCELERATION: return "Linear acceleration";
            case Sensor.TYPE_GRAVITY: return "Gravity";
            case Sensor.TYPE_GYROSCOPE: return "Gyroscope";
            case Sensor.TYPE_GYROSCOPE_UNCALIBRATED: return "Gyroscope (raw)";
            case Sensor.TYPE_MAGNETIC_FIELD: return "Magnetometer";
            case Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED: return "Magnetometer (raw)";
            case Sensor.TYPE_ROTATION_VECTOR: return "Rotation";
            case Sensor.TYPE_GAME_ROTATION_VECTOR: return "Game rotation";
            case Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR: return "Geomagnetic rotation";
            case Sensor.TYPE_ORIENTATION: return "Orientation";
            case Sensor.TYPE_LIGHT: return "Light";
            case Sensor.TYPE_PROXIMITY: return "Proximity";
            case Sensor.TYPE_PRESSURE: return "Barometer";
            case Sensor.TYPE_AMBIENT_TEMPERATURE: return "Air temperature";
            case Sensor.TYPE_RELATIVE_HUMIDITY: return "Humidity";
            case Sensor.TYPE_STEP_COUNTER: return "Step counter";
            case Sensor.TYPE_STEP_DETECTOR: return "Step detector";
            case Sensor.TYPE_HEART_RATE: return "Heart rate";
            case Sensor.TYPE_SIGNIFICANT_MOTION: return "Significant motion";
            default:
                String t = s.getStringType();
                if (t != null && t.contains(".")) t = t.substring(t.lastIndexOf('.') + 1);
                if (t == null || t.isEmpty()) return s.getName();
                t = t.replace('_', ' ');
                return Character.toUpperCase(t.charAt(0)) + t.substring(1);
        }
    }

    public static String unit(int type) {
        switch (type) {
            case Sensor.TYPE_ACCELEROMETER: case Sensor.TYPE_ACCELEROMETER_UNCALIBRATED:
            case Sensor.TYPE_LINEAR_ACCELERATION: case Sensor.TYPE_GRAVITY: return "m/s²";
            case Sensor.TYPE_GYROSCOPE: case Sensor.TYPE_GYROSCOPE_UNCALIBRATED: return "rad/s";
            case Sensor.TYPE_MAGNETIC_FIELD: case Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED: return "µT";
            case Sensor.TYPE_ORIENTATION: return "°";
            case Sensor.TYPE_LIGHT: return "lx";
            case Sensor.TYPE_PROXIMITY: return "cm";
            case Sensor.TYPE_PRESSURE: return "hPa";
            case Sensor.TYPE_AMBIENT_TEMPERATURE: return "°C";
            case Sensor.TYPE_RELATIVE_HUMIDITY: return "%";
            case Sensor.TYPE_STEP_COUNTER: return "steps";
            case Sensor.TYPE_HEART_RATE: return "bpm";
            default: return "";
        }
    }

    /** Number of values worth showing. */
    public static int axes(Sensor s) {
        switch (s.getType()) {
            case Sensor.TYPE_LIGHT: case Sensor.TYPE_PROXIMITY: case Sensor.TYPE_PRESSURE:
            case Sensor.TYPE_AMBIENT_TEMPERATURE: case Sensor.TYPE_RELATIVE_HUMIDITY:
            case Sensor.TYPE_STEP_COUNTER: case Sensor.TYPE_STEP_DETECTOR: case Sensor.TYPE_HEART_RATE:
            case Sensor.TYPE_SIGNIFICANT_MOTION:
                return 1;
            default:
                return 3;
        }
    }

    public static String[] axisNames(Sensor s) {
        if (axes(s) == 1) return new String[]{"Value"};
        if (s.getType() == Sensor.TYPE_ORIENTATION) return new String[]{"Azimuth", "Pitch", "Roll"};
        return new String[]{"X", "Y", "Z"};
    }

    public static int icon(int type) {
        switch (type) {
            case Sensor.TYPE_ACCELEROMETER: case Sensor.TYPE_ACCELEROMETER_UNCALIBRATED:
            case Sensor.TYPE_LINEAR_ACCELERATION: case Sensor.TYPE_GRAVITY: case Sensor.TYPE_SIGNIFICANT_MOTION:
                return R.drawable.ic_motion;
            case Sensor.TYPE_GYROSCOPE: case Sensor.TYPE_GYROSCOPE_UNCALIBRATED:
            case Sensor.TYPE_ROTATION_VECTOR: case Sensor.TYPE_GAME_ROTATION_VECTOR:
            case Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR:
                return R.drawable.ic_rotate;
            case Sensor.TYPE_MAGNETIC_FIELD: case Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED: case Sensor.TYPE_ORIENTATION:
                return R.drawable.ic_compass;
            case Sensor.TYPE_LIGHT: return R.drawable.ic_sun;
            case Sensor.TYPE_PROXIMITY: return R.drawable.ic_radar;
            case Sensor.TYPE_PRESSURE: return R.drawable.ic_gauge;
            case Sensor.TYPE_AMBIENT_TEMPERATURE: return R.drawable.ic_thermo;
            case Sensor.TYPE_RELATIVE_HUMIDITY: return R.drawable.ic_drop;
            case Sensor.TYPE_STEP_COUNTER: case Sensor.TYPE_STEP_DETECTOR: return R.drawable.ic_walk;
            case Sensor.TYPE_HEART_RATE: return R.drawable.ic_heart;
            default: return R.drawable.ic_memory;
        }
    }

    public static int color(int type, Palette p) {
        switch (icon(type)) {
            case 0: return p.gray;
        }
        int i = icon(type);
        if (i == R.drawable.ic_motion) return p.accent;
        if (i == R.drawable.ic_rotate) return p.purple;
        if (i == R.drawable.ic_compass) return p.red;
        if (i == R.drawable.ic_sun) return p.yellow;
        if (i == R.drawable.ic_radar) return p.green;
        if (i == R.drawable.ic_gauge) return p.teal;
        if (i == R.drawable.ic_thermo) return p.orange;
        if (i == R.drawable.ic_drop) return p.indigo;
        if (i == R.drawable.ic_walk) return p.green;
        if (i == R.drawable.ic_heart) return p.pink;
        return p.gray;
    }

    public static String number(float v) {
        float a = Math.abs(v);
        if (a >= 1000) return String.format(Locale.US, "%.0f", v);
        if (a >= 100) return String.format(Locale.US, "%.1f", v);
        return String.format(Locale.US, "%.2f", v);
    }

    /** One-line summary for the list. */
    public static String format(Sensor s, float[] v) {
        if (v == null) return "Waiting for data…";
        String u = unit(s.getType());
        if (s.getType() == Sensor.TYPE_PROXIMITY) {
            return (v[0] < s.getMaximumRange() ? "Near" : "Far") + " · " + number(v[0]) + " cm";
        }
        if (s.getType() == Sensor.TYPE_STEP_DETECTOR) return "Step detected";
        int n = Math.min(axes(s), v.length);
        if (n == 1) return number(v[0]) + (u.isEmpty() ? "" : " " + u);
        StringBuilder b = new StringBuilder();
        String[] names = axisNames(s);
        for (int i = 0; i < n; i++) {
            if (i > 0) b.append("   ");
            b.append(names[i].substring(0, 1)).append(' ').append(number(v[i]));
        }
        if (!u.isEmpty()) b.append("  ").append(u);
        return b.toString();
    }
}
