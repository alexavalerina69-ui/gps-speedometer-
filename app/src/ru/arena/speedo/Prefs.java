package ru.arena.speedo;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

/** Central settings store (SharedPreferences wrapper) with sane defaults. */
public final class Prefs {
    public static final String FILE = "speedo_prefs";

    // --- appearance
    public String bgType = "gradient";     // none | gradient | color | image | video | gif
    public String bgColor = "#07090F";
    public String bgColor2 = "#141B2A";
    public String bgPath = "";             // content:// uri of chosen image / video / gif
    public boolean blur = true;            // blur behind panels (static backgrounds)
    public int uiColor = 0xFF22E3FF;
    public int uiColor2 = 0xFF8A5CFF;
    public boolean glow;

    // --- dial
    public String dial = "neon";
    public int maxSpeed = 240;             // dial scale top

    // --- reactivity (the "fun"): how the UI tints as speed grows
    public String fxMode = "both";         // off | arrow | bg | both
    public int fxColor = 0xFFFF2E63;
    public String fxPalette = "rgb";       // rgb | heat | ice | toxic | candy
    public int fxThreshold = 20;           // km/h where the tint starts
    public int fxFull = 120;               // km/h where the tint is at max

    // --- measurement
    public int units = 0;                  // 0 = km/h, 1 = mph
    public String source = "auto";         // auto | gps | net
    public boolean smooth = true;

    // --- misc
    public boolean seenBasePermissions = false;
    public boolean internetOn = false;
    public boolean promptGpsEnhance = true;
    public boolean askedLocationPrompt = false;

    public static Prefs load(Context c) {
        SharedPreferences p = c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
        Prefs s = new Prefs();
        s.bgType = p.getString("bgType", s.bgType);
        s.bgColor = p.getString("bgColor", s.bgColor);
        s.bgColor2 = p.getString("bgColor2", s.bgColor2);
        s.bgPath = p.getString("bgPath", s.bgPath);
        s.blur = p.getBoolean("blur", s.blur);
        s.uiColor = p.getInt("uiColor", s.uiColor);
        s.uiColor2 = p.getInt("uiColor2", s.uiColor2);
        s.glow = p.getBoolean("glow", s.glow);
        s.dial = p.getString("dial", s.dial);
        s.maxSpeed = p.getInt("maxSpeed", s.maxSpeed);
        s.fxMode = p.getString("fxMode", s.fxMode);
        s.fxColor = p.getInt("fxColor", s.fxColor);
        s.fxPalette = p.getString("fxPalette", s.fxPalette);
        s.fxThreshold = p.getInt("fxThreshold", s.fxThreshold);
        s.fxFull = p.getInt("fxFull", s.fxFull);
        s.units = p.getInt("units", s.units);
        s.source = p.getString("source", s.source);
        s.smooth = p.getBoolean("smooth", s.smooth);
        s.seenBasePermissions = p.getBoolean("seenBasePermissions", s.seenBasePermissions);
        s.internetOn = p.getBoolean("internetOn", s.internetOn);
        s.promptGpsEnhance = p.getBoolean("promptGpsEnhance", s.promptGpsEnhance);
        s.askedLocationPrompt = p.getBoolean("askedLocationPrompt", s.askedLocationPrompt);
        return s;
    }

    public void save(Context c) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString("bgType", bgType)
            .putString("bgColor", bgColor)
            .putString("bgColor2", bgColor2)
            .putString("bgPath", bgPath)
            .putBoolean("blur", blur)
            .putInt("uiColor", uiColor)
            .putInt("uiColor2", uiColor2)
            .putBoolean("glow", glow)
            .putString("dial", dial)
            .putInt("maxSpeed", maxSpeed)
            .putString("fxMode", fxMode)
            .putInt("fxColor", fxColor)
            .putString("fxPalette", fxPalette)
            .putInt("fxThreshold", fxThreshold)
            .putInt("fxFull", fxFull)
            .putInt("units", units)
            .putString("source", source)
            .putBoolean("smooth", smooth)
            .putBoolean("seenBasePermissions", seenBasePermissions)
            .putBoolean("internetOn", internetOn)
            .putBoolean("promptGpsEnhance", promptGpsEnhance)
            .putBoolean("askedLocationPrompt", askedLocationPrompt)
            .apply();
    }

    public boolean fxEnabled() { return !"off".equals(fxMode); }
    public boolean fxOnBg() { return "bg".equals(fxMode) || "both".equals(fxMode); }
    public boolean fxOnArrow() { return "arrow".equals(fxMode) || "both".equals(fxMode); }

    /** Parse "#RRGGBB" or "#AARRGGBB"; returns fallback on error. */
    public static int parseColor(String s, int fallback) {
        try {
            if (s == null || s.length() == 0) return fallback;
            if (!s.startsWith("#")) s = "#" + s;
            return Color.parseColor(s);
        } catch (Exception e) {
            return fallback;
        }
    }

    /** Default gradient as a single int for widgets that need a base color. */
    public int baseColor() { return parseColor(bgColor, 0xFF07090F); }

    public static String colorToHex(int c) {
        return String.format("#%02X%02X%02X", Color.red(c), Color.green(c), Color.blue(c));
    }
}
