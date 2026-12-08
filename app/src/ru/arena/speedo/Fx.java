package ru.arena.speedo;

/** The speed-reactive tint: picks the color and its intensity from the current speed. */
public final class Fx {
    private Fx() {}

    /** 0..1 how far the speed is between the start threshold and the "full" speed. */
    public static float amountFor(Prefs p, float kmh) {
        int t0 = Math.max(1, Math.min(p.fxThreshold, p.fxFull - 5));
        int t1 = Math.max(t0 + 5, p.fxFull);
        if (kmh <= t0) return 0f;
        if (kmh >= t1) return 1f;
        return (kmh - t0) / (float) (t1 - t0);
    }

    public static int colorFor(Prefs p, float kmh) {
        float t = amountFor(p, kmh);
        String pal = p.fxPalette;
        if ("heat".equals(pal)) {
            // yellow -> orange -> red
            if (t < 0.5f) return Colors.mix(0xFFFFC400, 0xFFFF6D00, t * 2f);
            return Colors.mix(0xFFFF6D00, 0xFFFF1744, (t - 0.5f) * 2f);
        } else if ("ice".equals(pal)) {
            // cyan -> azure -> deep blue
            if (t < 0.5f) return Colors.mix(0xFF5EF2FF, 0xFF38A8FF, t * 2f);
            return Colors.mix(0xFF38A8FF, 0xFF2B49FF, (t - 0.5f) * 2f);
        } else if ("toxic".equals(pal)) {
            // lime -> green -> acid
            if (t < 0.5f) return Colors.mix(0xFFD4FF3A, 0xFF5CFF6E, t * 2f);
            return Colors.mix(0xFF5CFF6E, 0xFF00E676, (t - 0.5f) * 2f);
        } else if ("candy".equals(pal)) {
            // pink -> magenta -> violet
            if (t < 0.5f) return Colors.mix(0xFFFF7AD9, 0xFFFF3D9A, t * 2f);
            return Colors.mix(0xFFFF3D9A, 0xFF9B5CFF, (t - 0.5f) * 2f);
        } else {
            // custom / rgb: animate hue with progress around the user's base color
            float[] hsv = new float[3];
            android.graphics.Color.colorToHSV(p.fxColor, hsv);
            float hue = hsv[0] + 70f * t;
            return Colors.hsv(hue, Math.min(1f, hsv[1] * (0.85f + 0.15f * t)), hsv[2]);
        }
    }

    public static String label(String palette) {
        if ("heat".equals(palette)) return "Огонь";
        if ("ice".equals(palette)) return "Лёд";
        if ("toxic".equals(palette)) return "Токсик";
        if ("candy".equals(palette)) return "Неон-кэнди";
        return "Свой цвет радуга";
    }
}
