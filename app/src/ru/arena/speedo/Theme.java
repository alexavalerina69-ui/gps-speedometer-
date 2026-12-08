package ru.arena.speedo;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Typeface;

/** Dynamic "UI customization": a palette derived from the user's colors and the current speed. */
public final class Theme {

    public final int accent;        // primary custom color
    public final int accent2;       // secondary custom color
    public final int fx;            // speed-reactive tint color (the "прикол")
    public final float fxAmount;    // 0..1 speed intensity
    public final boolean glow;
    public final int bgBase;
    public final int bgBase2;
    /** true when the user runs a photo/GIF/video background behind the UI */
    public final boolean mediaBg;

    public Theme(Context c, Prefs p, float speedKmh) {
        accent = p.uiColor;
        accent2 = p.uiColor2;
        glow = p.glow;
        bgBase = Prefs.parseColor(p.bgColor, 0xFF07090F);
        bgBase2 = Prefs.parseColor(p.bgColor2, 0xFF141B2A);
        fx = Fx.colorFor(p, speedKmh);
        fxAmount = Fx.amountFor(p, speedKmh);
        mediaBg = "image".equals(p.bgType) || "gif".equals(p.bgType) || "video".equals(p.bgType);
    }

    private Theme(int accent, int accent2, int fx, float fxAmount, boolean glow, int b1, int b2) {
        this.accent = accent; this.accent2 = accent2; this.fx = fx; this.fxAmount = fxAmount;
        this.glow = glow; this.bgBase = b1; this.bgBase2 = b2;
        this.mediaBg = false;
    }

    public static Theme staticTheme(Context c, Prefs p) {
        return new Theme(p.uiColor, p.uiColor2, 0, 0f, p.glow,
                Prefs.parseColor(p.bgColor, 0xFF07090F), Prefs.parseColor(p.bgColor2, 0xFF141B2A));
    }

    // ---- colors
    public int accent(int alpha) { return Colors.withAlpha(accent, alpha); }
    public int accent2(int alpha) { return Colors.withAlpha(accent2, alpha); }

    /** Accent that shifts toward the speed tint as the user accelerates. */
    public int hotAccent(float extra) {
        float t = clamp01(fxAmount * Math.max(extra, 1f));
        return Colors.mix(accent, fx, t);
    }

    public int hotAccent2(float extra) {
        float t = clamp01(fxAmount * Math.max(extra, 1f));
        return Colors.mix(accent2, fx, t);
    }

    public int hotAccentA(int alpha) { return Colors.withAlpha(hotAccent(1f), alpha); }

    /** Primary text color: light on dark, dark on light backgrounds. */
    public int text() {
        if (mediaBg) return 0xFFFFFFFF;
        double l = Colors.luminance(bgBase);
        if (l > 0.55) return 0xE0000000;
        return 0xFFFFFFFF;
    }

    public int textDim() { return Colors.withAlpha(text(), 130); }
    public int textFaint() { return Colors.withAlpha(text(), 55); }

    /** Fill for side panels such as the speedometer switch. */
    public int panel(float alpha) {
        double l = Colors.luminance(bgBase);
        int v = l > 0.55 ? 0x000000 : 0xFFFFFF;
        return Colors.withAlpha(v, (int) (alpha * 255));
    }

    // ---- geometry scaling
    public float unit(Context c) {
        return c.getResources().getDisplayMetrics().density;
    }

    public static float clamp01(float v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }

    public boolean landscape(Context c) {
        return c.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    public Typeface fontClock() {
        return Typeface.create("sans-serif-light", Typeface.NORMAL);
    }

    public Typeface fontUi() { return Typeface.create("sans-serif", Typeface.NORMAL); }
    public Typeface fontUiBold() { return Typeface.create("sans-serif-medium", Typeface.NORMAL); }
    public Typeface fontMono() { return Typeface.MONOSPACE; }
}
