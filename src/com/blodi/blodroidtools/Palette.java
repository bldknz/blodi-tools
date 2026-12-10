package com.blodi.blodroidtools;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;

/** Colours and shape settings for the five app styles, each in light and dark. */
public class Palette {
    public static final String PREFS = "settings";
    public static final String K_THEME = "theme";        // 0 automatic, 1 light, 2 dark
    public static final String K_STYLE = "style";        // see STYLE_NAMES
    public static final String K_UNIT = "unit";          // 0 Celsius, 1 Fahrenheit
    public static final String K_RATE = "rate";          // 0 normal, 1 fast

    public static final int MATERIAL = 0, IOS = 1, DOODLE = 2, MINIMAL = 3, SKEUO = 4;
    public static final String[] STYLE_NAMES = {"Material You", "iOS", "Doodle", "Minimalistic", "Skeuomorphic"};
    public static final String[] STYLE_INFO = {
            "Colours from your wallpaper, soft rounded shapes",
            "Frosted glass tab bar you can slide",
            "Hand-drawn, paper and ink",
            "Clean, quiet and flat",
            "Glossy buttons, like Android 4 TouchWiz"};

    public int style;
    public boolean dark;
    public int bg, card, label, secondary, tertiary, separator, accent, onAccent, container, onContainer;
    public int green, orange, purple, red, yellow, teal, pink, indigo, gray;
    public int rowPressed, fill, switchOff, track, ink;
    public int glassTint, glassTintSolid, glassSelect, glassRim, glassRimDark, barShadow, lensTint;
    public int cardTop, cardBottom, cardStrokeColor, barTop, barBottom;
    public float cardR = 24, cardStroke = 0, shadowOff = 0;
    public int titleSize = 34, titleW = 700;
    public int segTrack, segThumb, segStrokeColor, segSelText;
    public float segStroke = 0;
    public boolean segPill = true;

    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String signature(Context c) {
        int night = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        SharedPreferences p = prefs(c);
        return p.getInt(K_THEME, 0) + "/" + p.getInt(K_STYLE, 0) + "/" + night;
    }

    public static Palette resolve(Context c) {
        SharedPreferences sp = prefs(c);
        int theme = sp.getInt(K_THEME, 0);
        boolean dark;
        if (theme == 1) dark = false;
        else if (theme == 2) dark = true;
        else dark = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        Palette p = new Palette();
        p.style = Math.max(0, Math.min(4, sp.getInt(K_STYLE, 0)));
        Ui.style = p.style;
        p.dark = dark;
        switch (p.style) {
            case IOS: p.ios(); break;
            case DOODLE: p.doodle(); break;
            case MINIMAL: p.minimal(); break;
            case SKEUO: p.skeuo(); break;
            default: p.material(c); break;
        }
        return p;
    }

    private void semantic(int g, int o, int pu, int r, int y, int t, int pk, int in, int gr) {
        green = g; orange = o; purple = pu; red = r; yellow = y; teal = t; pink = pk; indigo = in; gray = gr;
    }

    /** Glass colours are only used by the iOS style but must always have values. */
    private void glassDefaults() {
        if (dark) {
            glassTint = 0x2E1C1C1E; glassTintSolid = 0xB01C1C1E; glassSelect = 0x29FFFFFF;
            glassRim = 0xB3FFFFFF; glassRimDark = 0x33000000; barShadow = 0x80000000; lensTint = 0x14FFFFFF;
        } else {
            glassTint = 0x38FFFFFF; glassTintSolid = 0xB0F9F9F9; glassSelect = 0x14000000;
            glassRim = 0xFFFFFFFF; glassRimDark = 0x1A000000; barShadow = 0x2E000000; lensTint = 0x26FFFFFF;
        }
    }

    private void segDefaults() {
        segTrack = dark ? 0x3D767680 : 0x1F767680;
        segThumb = dark ? 0xFF636366 : 0xFFFFFFFF;
        segStroke = 0; segPill = true;
        segSelText = label;
    }

    // ---------------- Material You ----------------

    private int sys(Context c, String name) {
        int id = c.getResources().getIdentifier("system_" + name, "color", "android");
        if (id == 0) throw new IllegalStateException(name);
        return c.getColor(id);
    }

    private boolean dynamic(Context c) {
        if (Build.VERSION.SDK_INT < 31) return false;
        try {
            if (!dark) {
                bg = sys(c, "neutral1_10");
                card = mix(sys(c, "neutral1_10"), sys(c, "neutral1_100"), 0.55f);
                label = sys(c, "neutral1_900"); secondary = sys(c, "neutral2_700");
                tertiary = sys(c, "neutral2_500"); separator = sys(c, "neutral2_200");
                accent = sys(c, "accent1_600"); onAccent = sys(c, "accent1_0");
                container = sys(c, "accent1_100"); onContainer = sys(c, "accent1_900");
                fill = sys(c, "neutral2_100"); switchOff = sys(c, "neutral2_100");
                track = sys(c, "neutral2_100"); rowPressed = sys(c, "neutral1_100");
            } else {
                bg = sys(c, "neutral1_900");
                card = mix(sys(c, "neutral1_900"), sys(c, "neutral1_800"), 0.6f);
                label = sys(c, "neutral1_100"); secondary = sys(c, "neutral2_200");
                tertiary = sys(c, "neutral2_400"); separator = sys(c, "neutral2_700");
                accent = sys(c, "accent1_200"); onAccent = sys(c, "accent1_800");
                container = sys(c, "accent1_700"); onContainer = sys(c, "accent1_100");
                fill = sys(c, "neutral1_800"); switchOff = sys(c, "neutral2_700");
                track = sys(c, "neutral2_700"); rowPressed = sys(c, "neutral1_800");
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void material(Context c) {
        if (!dynamic(c)) {
            if (!dark) {
                bg = 0xFFFEF7FF; card = 0xFFF3EDF7; label = 0xFF1D1B20; secondary = 0xFF49454F;
                tertiary = 0xFF79747E; separator = 0xFFCAC4D0; accent = 0xFF6750A4; onAccent = 0xFFFFFFFF;
                container = 0xFFEADDFF; onContainer = 0xFF21005D; fill = 0xFFE6E0E9; switchOff = 0xFFE6E0E9;
                track = 0xFFE6E0E9; rowPressed = 0xFFE7E0EC;
            } else {
                bg = 0xFF141218; card = 0xFF211F26; label = 0xFFE6E0E9; secondary = 0xFFCAC4D0;
                tertiary = 0xFF938F99; separator = 0xFF49454F; accent = 0xFFD0BCFF; onAccent = 0xFF381E72;
                container = 0xFF4F378B; onContainer = 0xFFEADDFF; fill = 0xFF2B2930; switchOff = 0xFF49454F;
                track = 0xFF49454F; rowPressed = 0xFF2B2930;
            }
        }
        if (!dark) semantic(0xFF2E7D32, 0xFFEF6C00, 0xFF7E57C2, 0xFFD32F2F, 0xFFF9A825, 0xFF00897B,
                0xFFD81B60, 0xFF3F51B5, 0xFF757575);
        else semantic(0xFF81C784, 0xFFFFB74D, 0xFFB39DDB, 0xFFEF9A9A, 0xFFFFD54F, 0xFF4DB6AC,
                0xFFF48FB1, 0xFF9FA8DA, 0xFFBDBDBD);
        ink = label;
        cardTop = cardBottom = card; cardR = 28; cardStroke = 0;
        titleSize = 32; titleW = 400;
        segTrack = 0; segThumb = container; segSelText = onContainer;
        segStroke = 1; segStrokeColor = tertiary; segPill = true;
        glassDefaults();
    }

    // ---------------- iOS ----------------

    private void ios() {
        if (!dark) {
            bg = 0xFFF2F2F7; card = 0xFFFFFFFF; label = 0xFF000000; secondary = 0xFF8A8A8E;
            tertiary = 0xFFC4C4C7; separator = 0xFFC6C6C8; accent = 0xFF007AFF;
            semantic(0xFF34C759, 0xFFFF9500, 0xFFAF52DE, 0xFFFF3B30, 0xFFFFCC00, 0xFF30B0C7,
                    0xFFFF2D55, 0xFF5856D6, 0xFF8E8E93);
            rowPressed = 0xFFD1D1D6; fill = 0xFFE9E9EB; switchOff = 0xFFE9E9EA; track = 0xFFE3E3E8;
        } else {
            bg = 0xFF000000; card = 0xFF1C1C1E; label = 0xFFFFFFFF; secondary = 0xFF8D8D93;
            tertiary = 0xFF48484A; separator = 0xFF38383A; accent = 0xFF0A84FF;
            semantic(0xFF30D158, 0xFFFF9F0A, 0xFFBF5AF2, 0xFFFF453A, 0xFFFFD60A, 0xFF40C8E0,
                    0xFFFF375F, 0xFF5E5CE6, 0xFF8E8E93);
            rowPressed = 0xFF2C2C2E; fill = 0xFF2C2C2E; switchOff = 0xFF39393D; track = 0xFF38383A;
        }
        onAccent = 0xFFFFFFFF; container = fill; onContainer = label; ink = label;
        cardTop = cardBottom = card; cardR = 24; cardStroke = 0;
        titleSize = 34; titleW = 700;
        glassDefaults();
        segDefaults();
    }

    // ---------------- Doodle ----------------

    private void doodle() {
        if (!dark) {
            bg = 0xFFFFF6DC; card = 0xFFFFFFFF; label = 0xFF2B2B2B; secondary = 0xFF6B6459;
            tertiary = 0xFF9C9486; separator = 0x802B2B2B; accent = 0xFFFF6B6B;
            ink = 0xFF2B2B2B; cardStrokeColor = 0xFF2B2B2B;
            rowPressed = 0xFFFFE9A8; fill = 0xFFFFE9A8; switchOff = 0xFFEDE4C8; track = 0xFFEDE4C8;
        } else {
            bg = 0xFF1F2A2E; card = 0xFF2B3A40; label = 0xFFF5F0E1; secondary = 0xFFB9B2A0;
            tertiary = 0xFF7D8A8E; separator = 0x80F5F0E1; accent = 0xFFFF8787;
            ink = 0xFF2B2B2B; cardStrokeColor = 0xFFF5F0E1;
            rowPressed = 0xFF3A4D55; fill = 0xFF3A4D55; switchOff = 0xFF3A4D55; track = 0xFF3A4D55;
        }
        semantic(0xFF51CF66, 0xFFFF922B, 0xFFB197FC, 0xFFFF6B6B, 0xFFFFD43B, 0xFF3BC9DB,
                0xFFF783AC, 0xFF748FFC, 0xFF9C9486);
        onAccent = 0xFF2B2B2B; container = yellow; onContainer = 0xFF2B2B2B;
        cardTop = cardBottom = card; cardR = 18; cardStroke = 3; shadowOff = 5;
        titleSize = 38; titleW = 700;
        segTrack = card; segThumb = yellow; segSelText = 0xFF2B2B2B;
        segStroke = 2; segStrokeColor = cardStrokeColor; segPill = false;
        glassDefaults();
    }

    // ---------------- Minimalistic ----------------

    private void minimal() {
        if (!dark) {
            bg = 0xFFFFFFFF; card = 0xFFFFFFFF; label = 0xFF111111; secondary = 0xFF8A8A8A;
            tertiary = 0xFFBDBDBD; separator = 0xFFEAEAEA; accent = 0xFF111111; onAccent = 0xFFFFFFFF;
            rowPressed = 0xFFF2F2F2; fill = 0xFFF2F2F2; switchOff = 0xFFFFFFFF; track = 0xFFEDEDED;
            cardStrokeColor = 0xFFE5E5E5;
            semantic(0xFF2F9E63, 0xFFD9822B, 0xFF7A6CC4, 0xFFD64545, 0xFFC9A227, 0xFF2A9AA8,
                    0xFFD0507E, 0xFF5568C8, 0xFF8A8A8A);
        } else {
            bg = 0xFF000000; card = 0xFF000000; label = 0xFFF2F2F2; secondary = 0xFF8A8A8A;
            tertiary = 0xFF555555; separator = 0xFF222222; accent = 0xFFFFFFFF; onAccent = 0xFF000000;
            rowPressed = 0xFF161616; fill = 0xFF161616; switchOff = 0xFF000000; track = 0xFF222222;
            cardStrokeColor = 0xFF262626;
            semantic(0xFF5BC98C, 0xFFE8A055, 0xFF9C90E0, 0xFFEB7070, 0xFFE0C050, 0xFF5CC0CC,
                    0xFFE880A5, 0xFF8494E8, 0xFF8A8A8A);
        }
        container = fill; onContainer = label; ink = label;
        cardTop = cardBottom = card; cardR = 0; cardStroke = 1;
        titleSize = 30; titleW = 300;
        segTrack = 0; segThumb = label; segSelText = bg;
        segStroke = 1; segStrokeColor = separator; segPill = false;
        glassDefaults();
    }

    // ---------------- Skeuomorphic / TouchWiz ----------------

    private void skeuo() {
        if (!dark) {
            bg = 0xFFE6E6E6; card = 0xFFF8F8F8; label = 0xFF1B1B1B; secondary = 0xFF6E6E6E;
            tertiary = 0xFF9A9A9A; separator = 0xFFD2D2D2; accent = 0xFF1C86CF;
            cardTop = 0xFFFFFFFF; cardBottom = 0xFFEDEDED; cardStrokeColor = 0xFFBDBDBD;
            barTop = 0xFFFAFAFA; barBottom = 0xFFD3D3D3;
            rowPressed = 0xFF8FD0F6; fill = 0xFFDADADA; switchOff = 0xFFCFCFCF; track = 0xFFC8C8C8;
        } else {
            bg = 0xFF0A0A0A; card = 0xFF1E1E1E; label = 0xFFF2F2F2; secondary = 0xFF9C9C9C;
            tertiary = 0xFF6A6A6A; separator = 0xFF2E2E2E; accent = 0xFF3DB0EE;
            cardTop = 0xFF2A2A2A; cardBottom = 0xFF171717; cardStrokeColor = 0xFF444444;
            barTop = 0xFF4A4A4A; barBottom = 0xFF1C1C1C;
            rowPressed = 0xFF1D6E9E; fill = 0xFF333333; switchOff = 0xFF3A3A3A; track = 0xFF050505;
        }
        semantic(0xFF5DBB2B, 0xFFF0861B, 0xFF9B59D0, 0xFFE0462F, 0xFFF2B600, 0xFF1FA7B5,
                0xFFE0457B, 0xFF4A62D0, 0xFF808080);
        onAccent = 0xFFFFFFFF; container = accent; onContainer = 0xFFFFFFFF; ink = label;
        cardR = 6; cardStroke = 1;
        titleSize = 26; titleW = 700;
        segTrack = fill; segThumb = accent; segSelText = 0xFFFFFFFF;
        segStroke = 1; segStrokeColor = cardStrokeColor; segPill = false;
        glassDefaults();
    }

    // ---------------- helpers ----------------

    public static boolean fahrenheit(Context c) { return prefs(c).getInt(K_UNIT, 0) == 1; }

    /** Formats a Celsius value in the chosen unit. */
    public static String temp(Context c, float celsius, int decimals) {
        boolean f = fahrenheit(c);
        float v = f ? celsius * 9f / 5f + 32f : celsius;
        return String.format(java.util.Locale.US, "%." + decimals + "f %s", v, f ? "°F" : "°C");
    }

    public static int alpha(int color, float a) {
        int base = (color >>> 24) & 0xFF;
        return (color & 0x00FFFFFF) | (Math.min(255, Math.round(base * a)) << 24);
    }

    public static int mix(int a, int b, float t) {
        return Color.rgb(
                (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t),
                (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t),
                (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }
}
