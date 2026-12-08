package ru.arena.speedo;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

import java.util.Random;

/** Dials 8-14. */
public final class Dials2 {
    private Dials2() {}

    // ================================================================= 8 SPLIT-FLAP (airport)
    public static class SplitFlap extends Dial {
        public SplitFlap(android.content.Context c) { super(c); }
        public String id() { return "splitflap"; }
        public String title() { return "Табло"; }
        public String description() { return "Аэропортовое табло с перекидными цифрами"; }
        private float[] roll = new float[3];
        private int[] lastDig = new int[3];

        @Override public void tick() {
            super.tick();
            int v = Math.round(shown);
            int[] d = {v / 100 % 10, v / 10 % 10, v % 10};
            for (int i = 0; i < 3; i++) {
                if (d[i] != lastDig[i]) {
                    lastDig[i] = d[i];
                    roll[i] = 0.001f;
                }
                if (roll[i] > 0 && roll[i] < 1f) roll[i] = Math.min(1f, roll[i] + 0.09f);
            }
        }

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            speedTint(c, th.fx, 0.4f);
            float digitW = Math.min(W * 0.24f, H * 0.28f);
            float digitH = digitW * 1.35f;
            float gap = digitW * 0.12f;
            float totalW = digitW * 3 + gap * 2;
            float x0 = cx() - totalW / 2f;
            float y0 = cy() - digitH * 0.62f;
            int v = Math.round(shown);
            int[] d = {v / 100 % 10, v / 10 % 10, v % 10};
            for (int i = 0; i < 3; i++) {
                float x = x0 + i * (digitW + gap);
                drawCell(c, x, y0, digitW, digitH, d[i], roll[i], i == 2 ? th.hotAccent(1f) : th.text());
            }
            label(c, unitStr().toUpperCase(), cx(), y0 + digitH + u * 26, u * 14, th.textDim());
            label(c, host == null ? "" : host.sourceLabel(), cx(), y0 - u * 18, u * 12, Colors.withAlpha(th.accent, 220));
            // small stats row
            float sy = y0 + digitH + u * 56;
            String[] k = {"MAX", "AVG", "TRIP"};
            String[] val = {
                String.valueOf(host == null ? 0 : Math.round(host.maxSpeed())),
                String.valueOf(host == null ? 0 : Math.round(host.avgSpeed())),
                U.fmt(host == null ? 0 : host.tripKm(), 2)
            };
            for (int i = 0; i < 3; i++) {
                float xx = cx() + (i - 1) * W * 0.27f;
                label(c, k[i], xx, sy, u * 10, th.textFaint());
                label(c, val[i], xx, sy + u * 18, u * 15, th.textDim());
            }
        }

        private void drawCell(Canvas c, float x, float y, float w, float h, int digit, float anim, int col) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(Colors.withAlpha(0xFF000000, 150));
            c.drawRoundRect(new RectF(x, y, x + w, y + h), u * 6, u * 6, p);
            p.setColor(th.panel(0.16f));
            c.drawRoundRect(new RectF(x + u, y + u, x + w - u, y + h - u), u * 5, u * 5, p);
            p.setColor(0x66000000);
            c.drawRect(x, y + h / 2 - u * 0.8f, x + w, y + h / 2 + u * 0.8f, p);
            // flipped digit: slide old digit up, new digit in from below
            if (anim > 0 && anim < 1) {
                int prev = (digit + 9) % 10;
                text(c, String.valueOf(prev), x + w / 2, y + h * 0.5f + u * 6 - h * anim * 0.5f,
                        h * 0.52f, Colors.withAlpha(col, (int) (255 * (1 - anim))), Paint.Align.CENTER, th.fontMono());
                text(c, String.valueOf(digit), x + w / 2, y + h * 0.5f + h * (1 - anim) * 0.55f,
                        h * 0.52f, col, Paint.Align.CENTER, th.fontMono());
            } else {
                text(c, String.valueOf(digit), x + w / 2, y + h * 0.68f, h * 0.56f, col, Paint.Align.CENTER, th.fontMono());
            }
        }
    }

    // ================================================================= 9 SPEEDOMETER 270
    public static class Gauge270 extends Dial {
        public Gauge270(android.content.Context c) { super(c); }
        public String id() { return "gauge270"; }
        public String title() { return "Классика 270°"; }
        public String description() { return "Толстая дуга с крупными делениями и цифрами"; }

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            float cx = cx(), cy = cy() + minDim() * 0.05f;
            float rad = minDim() * 0.36f;
            RectF o = new RectF(cx - rad, cy - rad, cx + rad, cy + rad);
            float start = 135, sweep = 270;
            arc(c, o, start, sweep, u * 16, th.panel(0.10f), Paint.Cap.ROUND);
            int hot = th.hotAccent(1f);
            arc(c, o, start, sweep * frac(), u * 16, Colors.withAlpha(hot, 30), Paint.Cap.ROUND);
            arc(c, o, start, sweep * frac(), u * 4, hot, Paint.Cap.ROUND);
            for (int i = 0; i <= 54; i++) {
                float a = (float) Math.toRadians(start + sweep * i / 54f);
                boolean major = i % 9 == 0;
                float r1 = rad - u * (major ? 11 : 7), r2 = rad - u * 3;
                p.setStrokeWidth(major ? u * 2.4f : u * 1f);
                p.setColor(major ? th.text() : th.textFaint());
                c.drawLine(cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1,
                        cx + (float) Math.cos(a) * r2, cy + (float) Math.sin(a) * r2, p);
                if (major) {
                    float vr = maxV() * i / 54f;
                    text(c, String.valueOf(Math.round(vr)), cx + (float) Math.cos(a) * (rad - u * 30),
                            cy + (float) Math.sin(a) * (rad - u * 30) + u * 5, u * 12, th.text(), Paint.Align.CENTER, th.fontUiBold());
                }
            }
            float ang = start + sweep * frac();
            needle(c, cx, cy, ang, rad - u * 22, u * 4f, th.fxAmount > 0.15f ? hot : th.accent2);
            fillCircle(c, cx, cy, u * 11, Colors.withAlpha(th.text(), 230));
            fillCircle(c, cx, cy, u * 6, th.accent2);
            text(c, speedStr(), cx, cy + rad * 0.55f, minDim() * 0.20f, th.text(), Paint.Align.CENTER, th.fontUiBold());
            label(c, unitStr(), cx, cy + rad * 0.74f, u * 12, th.textDim());
        }
    }

    // ================================================================= 10 RETRO 88 (car dashboard)
    public static class Retro88 extends Dial {
        public Retro88(android.content.Context c) { super(c); }
        public String id() { return "retro88"; }
        public String title() { return "Ретро 88"; }
        public String description() { return "Тёплая приборка старого авто: латунь и стрелка"; }

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            int cream = 0xFFF1E3C6, ink = 0xFF2A1F12;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xF2EFE0C0);
            float pad = u * 10;
            c.drawRoundRect(new RectF(pad, pad, W - pad, H - pad), u * 18, u * 18, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(u * 2);
            p.setColor(ink);
            c.drawRoundRect(new RectF(pad + u * 6, pad + u * 6, W - pad - u * 6, H - pad - u * 6), u * 13, u * 13, p);

            float cx = cx(), cy = cy() + minDim() * 0.06f;
            float rad = minDim() * 0.33f;
            RectF o = new RectF(cx - rad, cy - rad, cx + rad, cy + rad);
            arc(c, o, 150, 240, u * 2, ink, Paint.Cap.BUTT);
            int hot = th.hotAccent(1f);
            arc(c, o, 150, Math.max(0.1f, 240 * frac()), u * 5, hot, Paint.Cap.ROUND);
            for (int i = 0; i <= 20; i++) {
                float a = (float) Math.toRadians(150 + 240 * i / 20f);
                boolean major = i % 5 == 0;
                float r1 = rad * (major ? 0.88f : 0.93f);
                p.setStrokeWidth(major ? u * 2 : u * 1);
                p.setColor(ink);
                c.drawLine(cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1,
                        cx + (float) Math.cos(a) * rad, cy + (float) Math.sin(a) * rad, p);
                if (major) {
                    text(c, String.valueOf(Math.round(maxV() * i / 20f)),
                            cx + (float) Math.cos(a) * rad * 0.74f, cy + (float) Math.sin(a) * rad * 0.74f + u * 5,
                            u * 12, ink, Paint.Align.CENTER, th.fontUiBold());
                }
            }
            needle(c, cx, cy, 150 + 240 * frac(), rad * 0.9f, u * 2.6f, 0xFF7A1E12);
            fillCircle(c, cx, cy, u * 7, ink);
            text(c, speedStr(), cx, cy + rad * 0.5f, minDim() * 0.17f, ink, Paint.Align.CENTER, th.fontUiBold());
            text(c, unitStr(), cx, cy + rad * 0.68f, u * 11, 0xB02A1F12, Paint.Align.CENTER);
            text(c, "88", W - pad - u * 22, H - pad - u * 14, u * 11, 0x802A1F12, Paint.Align.RIGHT);
            label(c, host == null ? "" : host.sourceLabel(), cx, pad + u * 22, u * 11, 0xAA2A1F12);
        }
    }

    // ================================================================= 11 SPECTRUM BAR
    public static class SpectrumBar extends Dial {
        public SpectrumBar(android.content.Context c) { super(c); }
        public String id() { return "spectrum"; }
        public String title() { return "Спектр"; }
        public String description() { return "Горизонтальная шкала со спектральным градиентом"; }
        private final float[] wave = new float[40];

        @Override public void tick() {
            super.tick();
            for (int i = 0; i < wave.length; i++) {
                float tgt = 0.25f + 0.75f * frac() *
                        (0.4f + 0.6f * Math.abs((float) Math.sin(phase * (1.2f + i * 0.13f) + i * 0.7f)));
                wave[i] += (tgt - wave[i]) * 0.15f;
            }
        }

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            float margin = W * 0.08f;
            float left = margin, right = W - margin;
            float baseY = H * 0.72f;
            // spectrum strip
            p.setStyle(Paint.Style.FILL);
            p.setShader(new android.graphics.LinearGradient(left, 0, right, 0,
                    new int[]{0xFF00E5FF, 0xFF8A5CFF, 0xFFFF2E63, 0xFFFFC400}, null,
                    android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(left, baseY, right, baseY + u * 4, p);
            p.setShader(null);
            // fill portion
            int hot = th.hotAccent(1f);
            c.drawRect(left, baseY - u * 2, left + (right - left) * frac(), baseY + u * 6, color(hot));
            // waveform
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(u * 2.2f);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(Colors.withAlpha(hot, 220));
            Path path = new Path();
            float n = wave.length;
            for (int i = 0; i < n; i++) {
                float x = left + (right - left) * i / (n - 1);
                float y = baseY - wave[i] * H * 0.26f;
                if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            c.drawPath(path, p);
            // ticks under
            p.setStrokeWidth(u);
            for (int i = 0; i <= 10; i++) {
                float x = left + (right - left) * i / 10f;
                p.setColor(i <= frac() * 10 ? th.text() : th.textFaint());
                c.drawLine(x, baseY + u * 10, x, baseY + u * 18, p);
                text(c, String.valueOf(Math.round(maxV() * i / 10f)), x, baseY + u * 32, u * 10, th.textFaint(), Paint.Align.CENTER);
            }
            text(c, speedStr(), left, H * 0.30f, minDim() * 0.30f, th.text(), Paint.Align.LEFT, th.fontClock());
            label(c, unitStr(), right, H * 0.27f, u * 14, th.textDim());
            label(c, host == null ? "" : host.sourceLabel(), right, H * 0.32f, u * 11, th.accent);
            label(c, "PEAK " + Math.round(maxV()), right, H * 0.365f, u * 11, th.textFaint());
        }

        private Paint color(int col) { p.setColor(col); return p; }
    }

    // ================================================================= 12 COMPASS
    public static class Compass extends Dial {
        public Compass(android.content.Context c) { super(c); }
        public String id() { return "compass"; }
        public String title() { return "Компас"; }
        public String description() { return "Кольцо сторон света, курс и цифровой HUD"; }

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            float cx = cx(), cy = cy();
            float r = minDim() * 0.38f;
            float heading = host == null ? 0 : host.direction();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(u * 1f);
            p.setColor(th.panel(0.13f));
            c.drawCircle(cx, cy, r, p);
            for (int i = 0; i < 72; i++) {
                float a = (float) Math.toRadians(i * 5 + heading);
                boolean major = i % 9 == 0;
                float r1 = r, r2 = r - u * (major ? 14 : (i % 2 == 0 ? 9 : 5));
                p.setColor(major ? th.text() : th.textFaint());
                p.setStrokeWidth(major ? u * 2 : u);
                c.drawLine(cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1,
                        cx + (float) Math.cos(a) * r2, cy + (float) Math.sin(a) * r2, p);
                if (major) {
                    String[] dir = {"С", "В", "Ю", "З"};
                    String s = dir[(i / 18) % 4];
                    text(c, s, cx + (float) Math.cos(a) * (r - u * 32), cy + (float) Math.sin(a) * (r - u * 32) + u * 6,
                            u * 15, i % 36 == 0 ? th.text() : th.textDim(), Paint.Align.CENTER, th.fontUiBold());
                }
            }
            // heading marker
            p.setStyle(Paint.Style.FILL);
            p.setColor(th.hotAccent(1f));
            Path tri = new Path();
            tri.moveTo(cx, cy - r - u * 2);
            tri.lineTo(cx - u * 7, cy - r + u * 14);
            tri.lineTo(cx + u * 7, cy - r + u * 14);
            tri.close();
            c.drawPath(tri, p);
            fillCircle(c, cx, cy, r * 0.62f, Colors.withAlpha(0xFF0A0E16, 170));
            text(c, speedStr(), cx, cy + u * 14, minDim() * 0.20f, th.text(), Paint.Align.CENTER, th.fontMono());
            label(c, unitStr(), cx, cy + u * 34, u * 11, th.textDim());
            label(c, Math.round((heading % 360)) + "°  " + U.card(heading), cx, cy - r * 0.92f, u * 12, th.textDim());
            label(c, host == null ? "" : host.sourceLabel(), cx, cy + r * 1.12f, u * 11, th.accent);
        }
    }

    // ================================================================= 13 TACHO DYNAMIC
    public static class TachoDynamic extends Dial {
        public TachoDynamic(android.content.Context c) { super(c); }
        public String id() { return "tacho"; }
        public String title() { return "Тахиметр"; }
        public String description() { return "Шкала меняет цвет с ростом скорости"; }
        private final Path pth = new Path();

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            float cx = cx(), cy = cy() + minDim() * 0.04f;
            float rad = minDim() * 0.34f;
            int n = 60;
            float start = -215, sweep = 250;
            for (int i = 0; i < n; i++) {
                float a = (float) Math.toRadians(start + sweep * i / n);
                float f = i / (float) n;
                int col;
                if (f < 0.5f) col = Colors.mix(th.accent, th.accent2, f * 2);
                else col = Colors.mix(th.accent2, th.hotAccent(1f), (f - 0.5f) * 2);
                boolean lit = i / (float) n < frac();
                p.setStrokeWidth(lit ? u * 4.2f : u * 2f);
                p.setColor(lit ? col : Colors.withAlpha(col, 45));
                p.setStrokeCap(Paint.Cap.ROUND);
                float r1 = rad, r2 = rad - u * (i % 5 == 0 ? 22 : 12);
                c.drawLine(cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1,
                        cx + (float) Math.cos(a) * r2, cy + (float) Math.sin(a) * r2, p);
            }
            // full-arc background thin
            RectF o = new RectF(cx - rad - u * 8, cy - rad - u * 8, cx + rad + u * 8, cy + rad + u * 8);
            arc(c, o, start, sweep, u, th.panel(0.08f), Paint.Cap.ROUND);
            text(c, speedStr(), cx, cy + minDim() * 0.045f, minDim() * 0.24f, th.text(), Paint.Align.CENTER, th.fontClock());
            label(c, unitStr(), cx, cy + minDim() * 0.11f, u * 12, th.textDim());
            label(c, host == null ? "" : host.sourceLabel(), cx, H * 0.90f, u * 11, Colors.withAlpha(th.hotAccent(1f), 200));
        }
    }

    // ================================================================= 14 OCEAN WAVE
    public static class OceanWave extends Dial {
        public OceanWave(android.content.Context c) { super(c); }
        private final Path pth = new Path();
        public String id() { return "ocean"; }
        public String title() { return "Океан"; }
        public String description() { return "Волны поднимаются вместе со скоростью"; }

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            float f = frac();
            int deep = Colors.mix(0xFF06294F, th.fx, th.fxAmount * 0.6f);
            int aqua = Colors.mix(0xFF26E0C8, th.fx, th.fxAmount * 0.6f);
            float level = H * (0.88f - 0.55f * f);
            p.setStyle(Paint.Style.FILL);
            for (int layer = 0; layer < 3; layer++) {
                pth.reset();
                float amp = H * (0.02f + 0.02f * f + layer * 0.012f);
                float speed = 1f + layer * 0.5f + f * 3f;
                pth.moveTo(0, H);
                pth.lineTo(0, level + layer * u * 6);
                int seg = 64;
                for (int i = 0; i <= seg; i++) {
                    float x = W * i / seg;
                    float y = level + layer * u * 6
                            + (float) Math.sin(i * 0.28 + phase * speed * 1.4 + layer) * amp
                            + (float) Math.sin(i * 0.11 - phase * speed * 0.9) * amp * 0.8f;
                    pth.lineTo(x, y);
                }
                pth.lineTo(W, H);
                pth.close();
                p.setShader(new android.graphics.LinearGradient(0, level - amp * 2, 0, H, aqua, deep,
                        android.graphics.Shader.TileMode.CLAMP));
                int alpha = 120 + layer * 50;
                p.setAlpha(alpha);
                c.drawPath(pth, p);
                p.setShader(null);
                p.setAlpha(255);
            }
            text(c, speedStr(), cx(), level - u * 40, minDim() * 0.30f, 0xFFFFFFFF, Paint.Align.CENTER, th.fontClock());
            label(c, unitStr(), cx(), level - u * 14, u * 13, 0xCCFFFFFF);
            label(c, host == null ? "" : host.sourceLabel(), cx(), H * 0.10f, u * 12, Colors.withAlpha(aqua, 230));
            label(c, Math.round(f * 100) + "%", cx(), H * 0.94f, u * 12, 0xAAFFFFFF);
        }
    }
}
