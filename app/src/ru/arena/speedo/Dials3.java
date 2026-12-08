package ru.arena.speedo;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import java.util.Random;

/** Dials 15-20. */
public final class Dials3 {
    private Dials3() {}

    // ================================================================= 15 PARTICLE RING
    public static class ParticleRing extends Dial {
        public String id() { return "particle"; }
        public String title() { return "Частицы"; }
        public String description() { return "Кольцо из частиц, разгоняющихся со скоростью"; }
        private final Random rnd = new Random(3);
        private final float[] ang = new float[120];
        private final float[] rad = new float[120];
        private final float[] spd = new float[120];
        private final float[] sz = new float[120];

        public ParticleRing(android.content.Context c) {
            super(c);
            for (int i = 0; i < ang.length; i++) {
                ang[i] = rnd.nextFloat() * 360f;
                rad[i] = 0.55f + rnd.nextFloat() * 0.45f;
                spd[i] = 0.4f + rnd.nextFloat() * 0.8f;
                sz[i] = 0.6f + rnd.nextFloat() * 1.8f;
            }
        }

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            float cx = cx(), cy = cy();
            float r = minDim() * 0.40f;
            float f = frac();
            int hot = th.hotAccent(1f);
            float baseRot = phase * (8f + f * 260f);
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < ang.length; i++) {
                float a = (float) Math.toRadians(ang[i] + baseRot * spd[i] * (0.5f + f));
                float rr = r * rad[i] * (1f - 0.15f * f);
                float x = cx + (float) Math.cos(a) * rr;
                float y = cy + (float) Math.sin(a) * rr;
                int col = Colors.mix(th.accent, hot, rad[i] > 0.9f ? f : f * 0.6f);
                p.setColor(Colors.withAlpha(col, 90 + (int) (140 * rad[i])));
                c.drawCircle(x, y, u * sz[i], p);
            }
            // inner ring
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(u * 1.4f);
            p.setColor(Colors.withAlpha(hot, 90));
            RectF o = new RectF(cx - r * 0.52f, cy - r * 0.52f, cx + r * 0.52f, cy + r * 0.52f);
            arc(c, o, baseRot % 360, 250, u * 2, hot, Paint.Cap.ROUND);
            arc(c, o, (baseRot + 180) % 360, 120, u * 2, th.accent, Paint.Cap.ROUND);
            text(c, speedStr(), cx, cy + u * 16, minDim() * 0.22f, th.text(), Paint.Align.CENTER, th.fontClock());
            label(c, unitStr(), cx, cy + u * 36, u * 10, th.textDim());
            label(c, host == null ? "" : host.sourceLabel(), cx, H * 0.93f, u * 11, Colors.withAlpha(hot, 210));
        }
    }

    // ================================================================= 16 BRUTALIST
    public static class Brutalist extends Dial {
        public Brutalist(android.content.Context c) { super(c); }
        public String id() { return "brutal"; }
        public String title() { return "Брутализм"; }
        public String description() { return "Гигантские цифры и красные полосы. Стиль плаката"; }
        private final int[] bands = {0, 1, 2, 3, 4};

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            int red = Colors.mix(0xFFE5342A, th.fx, th.fxAmount * 0.85f);
            // background bands
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xF00D0D0D);
            c.drawRect(0, 0, W, H, p);
            float f = frac();
            for (int i = 0; i < 6; i++) {
                float y = H * (0.10f + i * 0.145f);
                boolean on = i / 6f < f;
                p.setColor(on ? red : 0x22FFFFFF);
                c.drawRect(0, y, W * (on ? 1f : 0.35f + 0.1f * i), y + H * 0.06f, p);
            }
            p.setColor(red);
            c.drawRect(W * 0.06f, H * 0.06f, W * 0.12f, H * 0.06f + u * 8, p);
            text(c, speedStr(), W * 0.06f, H * 0.86f, minDim() * 0.46f, 0xFFF5F2EA, Paint.Align.LEFT, th.fontUiBold());
            text(c, unitStr().toUpperCase(), W * 0.06f, H * 0.94f, u * 18, red, Paint.Align.LEFT, th.fontUiBold());
            text(c, String.format("%02d", Math.round(f * 100)) + "%", W - W * 0.06f, H * 0.14f, u * 22, 0xFFF5F2EA, Paint.Align.RIGHT, th.fontMono());
            label(c, host == null ? "" : host.sourceLabel(), W * 0.5f, H * 0.045f, u * 11, 0x88FFFFFF);
        }
    }

    // ================================================================= 17 STACKED BARS
    public static class StackedBars extends Dial {
        public StackedBars(android.content.Context c) { super(c); }
        public String id() { return "stacked"; }
        public String title() { return "Столбцы"; }
        public String description() { return "Вертикальные сегменты заполняют экран по мере разгона"; }

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            int cols = 9;
            float pad = W * 0.08f;
            float gap = u * 6;
            float bw = (W - pad * 2 - gap * (cols - 1)) / cols;
            int rows = 14;
            float top = H * 0.16f, bot = H * 0.86f;
            float bh = Math.max(u * 1.2f, (bot - top - gap * (rows - 1)) / rows);
            float f = frac();
            int hot = th.hotAccent(1f);
            for (int col = 0; col < cols; col++) {
                float x = pad + col * (bw + gap);
                float colLevel = f * rows - Math.abs(col - cols / 2) * 0.55f;
                for (int row = 0; row < rows; row++) {
                    float y = bot - (row + 1) * bh - row * gap;
                    boolean on = row < colLevel;
                    p.setColor(on ? Colors.mix(th.accent, hot, row / (float) rows) : th.panel(0.10f));
                    c.drawRect(x, y, x + bw, y + bh, p);
                }
            }
            text(c, speedStr(), pad, top - u * 18, minDim() * 0.16f, th.text(), Paint.Align.LEFT, th.fontClock());
            label(c, unitStr(), W - pad, top - u * 20, u * 12, th.textDim());
            label(c, host == null ? "" : host.sourceLabel(), W - pad, top - u * 4, u * 10, th.accent);
        }
    }

    // ================================================================= 18 CYBER HUD
    public static class CyberHud extends Dial {
        public CyberHud(android.content.Context c) { super(c); }
        public String id() { return "cyber"; }
        public String title() { return "Кибер-Худ"; }
        public String description() { return "Hex-панели, рамки и куча мелкой телеметрии"; }

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            int cyan = Colors.mix(0xFF19E3FF, th.fx, th.fxAmount);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(u * 1.2f);
            p.setColor(Colors.withAlpha(cyan, 150));
            // frame corners
            float m = u * 14, l = u * 26;
            c.drawLine(m, m, m + l, m, p); c.drawLine(m, m, m, m + l, p);
            c.drawLine(W - m, m, W - m - l, m, p); c.drawLine(W - m, m, W - m, m + l, p);
            c.drawLine(m, H - m, m + l, H - m, p); c.drawLine(m, H - m, m, H - m - l, p);
            c.drawLine(W - m, H - m, W - m - l, H - m, p); c.drawLine(W - m, H - m, W - m, H - m - l, p);
            // side columns
            float colW = W * 0.24f;
            text(c, "SPD", m + u * 6, m + u * 26, u * 10, Colors.withAlpha(cyan, 180), Paint.Align.LEFT, th.fontMono());
            text(c, speedStr(), m + u * 6, m + u * 58, u * 26, th.text(), Paint.Align.LEFT, th.fontMono());
            text(c, unitStr(), m + u * 6, m + u * 74, u * 10, cyan, Paint.Align.LEFT, th.fontMono());
            // hex stream near bottom
            StringBuilder hx = new StringBuilder();
            for (int i = 0; i < 12; i++) {
                hx.append(String.format("%02X ", (int) (255 * Math.abs(Math.sin(phase * 1.7 + i)))));
            }
            text(c, hx.toString(), m + u * 6, m + u * 100, u * 9, Colors.withAlpha(cyan, 120), Paint.Align.LEFT, th.fontMono());
            // right telemetry
            String[] k = {"SAT", "HZ", "PING", "NET"};
            String[] v = {
                String.valueOf(host == null ? 0 : host.satellites()),
                U.fmt(host == null ? 0 : host.gpsHz(), 1),
                String.valueOf(host == null ? 0 : host.ping()),
                U.fmt(host == null ? 0 : host.mbps(), 1)};
            for (int i = 0; i < 4; i++) {
                float y = H * 0.34f + i * u * 34;
                text(c, k[i], W - m - u * 6, y, u * 10, Colors.withAlpha(cyan, 150), Paint.Align.RIGHT, th.fontMono());
                text(c, v[i], W - m - u * 6, y + u * 12, u * 14, th.text(), Paint.Align.RIGHT, th.fontMono());
            }
            // main ring
            float cx = cx(), cy = cy();
            float r = minDim() * 0.30f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(u * 2);
            p.setColor(Colors.withAlpha(cyan, 200));
            c.drawCircle(cx, cy, r, p);
            RectF o = new RectF(cx - r - u * 10, cy - r - u * 10, cx + r + u * 10, cy + r + u * 10);
            arc(c, o, -90, 360 * frac(), u * 6, cyan, Paint.Cap.BUTT);
            text(c, speedStr(), cx, cy + u * 12, minDim() * 0.20f, th.text(), Paint.Align.CENTER, th.fontClock());
            // bottom status
            text(c, (host == null ? "" : host.sourceLabel()) + " // " + U.fmtTime(host == null ? 0 : host.sessionMillis()),
                    cx, H - m - u * 10, u * 10, Colors.withAlpha(cyan, 170), Paint.Align.CENTER, th.fontMono());
        }
    }

    // ================================================================= 19 ANALOG DUAL
    public static class AnalogDual extends Dial {
        public AnalogDual(android.content.Context c) { super(c); }
        public String id() { return "analog"; }
        public String title() { return "Парный аналог"; }
        public String description() { return "Две стрелки: скорость и средняя скорость"; }

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            float cx = cx(), cy = cy();
            float r = minDim() * 0.36f;
            // background
            fillCircle(c, cx, cy, r * 1.18f, Colors.withAlpha(0xFF12151E, 200));
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(u * 1.4f);
            p.setColor(th.panel(0.25f));
            c.drawCircle(cx, cy, r * 1.18f, p);
            // main speed arc
            RectF o = new RectF(cx - r, cy - r, cx + r, cy + r);
            float start = 135, sweep = 270;
            arc(c, o, start, sweep, u * 2, th.panel(0.16f), Paint.Cap.ROUND);
            arc(c, o, start, sweep * frac(), u * 4, th.hotAccent(1f), Paint.Cap.ROUND);
            // avg arc (outer)
            RectF o2 = new RectF(cx - r * 1.1f, cy - r * 1.1f, cx + r * 1.1f, cy + r * 1.1f);
            float af = host == null ? 0 : U.clamp(host.avgSpeed() / maxV(), 0, 1);
            arc(c, o2, start, sweep * af, u * 2, Colors.withAlpha(th.accent2, 180), Paint.Cap.ROUND);
            for (int i = 0; i <= 36; i++) {
                float a = (float) Math.toRadians(start + sweep * i / 36f);
                boolean major = i % 6 == 0;
                p.setStrokeWidth(major ? u * 2 : u);
                p.setColor(major ? th.text() : th.textFaint());
                float r1 = r * (major ? 0.82f : 0.88f);
                c.drawLine(cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1,
                        cx + (float) Math.cos(a) * r * 0.96f, cy + (float) Math.sin(a) * r * 0.96f, p);
                if (major) {
                    label(c, String.valueOf(Math.round(maxV() * i / 36f)),
                            cx + (float) Math.cos(a) * r * 0.68f, cy + (float) Math.sin(a) * r * 0.68f + u * 4, u * 10, th.textDim());
                }
            }
            needle(c, cx, cy, start + sweep * frac(), r * 0.86f, u * 3.4f, th.hotAccent(1f));
            needle(c, cx, cy - u * 2, start + sweep * af, r * 0.62f, u * 1.6f, th.accent2);
            fillCircle(c, cx, cy, u * 8, th.text());
            text(c, speedStr(), cx, cy + r * 0.5f, minDim() * 0.13f, th.text(), Paint.Align.CENTER, th.fontUiBold());
            label(c, unitStr() + "  ·  ср. " + Math.round(host == null ? 0 : host.avgSpeed()), cx, cy + r * 0.68f, u * 10, th.textDim());
        }
    }

    // ================================================================= 20 RUNWAY
    public static class Runway extends Dial {
        public Runway(android.content.Context c) { super(c); }
        public String id() { return "runway"; }
        public String title() { return "Взлётка"; }
        public String description() { return "Полоса с разметкой, убегающей под ноги"; }

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF0B0D11);
            c.drawRect(0, 0, W, H, p);
            // perspective runway
            float horizon = H * 0.30f;
            int grey = 0xFF2A2F38;
            c.drawColor(0xFF0B0D11);
            p.setColor(grey);
            Path road = new Path();
            road.moveTo(W * 0.10f, H);
            road.lineTo(W * 0.40f, horizon);
            road.lineTo(W * 0.60f, horizon);
            road.lineTo(W * 0.90f, H);
            road.close();
            c.drawPath(road, p);
            float f = frac();
            int hot = th.hotAccent(1f);
            // dashes racing towards the viewer
            p.setColor(0xFFD9DEE6);
            int dashes = 9;
            for (int i = 0; i < dashes; i++) {
                float t = ((i / (float) dashes) + (phase * (0.12f + f * 1.6f)) % 1f) % 1f;
                float t2 = Math.min(1f, t + 0.05f + 0.04f * f);
                float y1 = horizon + (H - horizon) * t * t;
                float y2 = horizon + (H - horizon) * t2 * t2;
                float halfW1 = (W * 0.10f) + (W * 0.40f) * t * t;
                float halfW2 = (W * 0.10f) + (W * 0.40f) * t2 * t2;
                p.setColor(Colors.withAlpha(0xFFFFFFFF, (int) (90 + 165 * t)));
                c.drawRect(cx() - halfW1 * 0.06f, y1, cx() + halfW1 * 0.06f, y2, p);
            }
            // side lights
            p.setColor(Colors.withAlpha(hot, 200));
            for (int i = 0; i < 7; i++) {
                float t = ((i / 7f) + (phase * (0.1f + f)) % 1f) % 1f;
                float y = horizon + (H - horizon) * t * t;
                float hw = (W * 0.10f) + (W * 0.40f) * t * t;
                fillCircle(c, cx() - hw * 0.94f, y, u * (1.5f + 2.5f * t), Colors.withAlpha(hot, 230));
                fillCircle(c, cx() + hw * 0.94f, y, u * (1.5f + 2.5f * t), Colors.withAlpha(hot, 230));
            }
            // HUD above horizon
            text(c, speedStr(), cx(), H * 0.16f, minDim() * 0.22f, 0xFFFFFFFF, Paint.Align.CENTER, th.fontClock());
            label(c, unitStr(), cx(), H * 0.22f, u * 12, 0xCCFFFFFF);
            label(c, host == null ? "" : host.sourceLabel() + "  ·  " + Math.round(maxV()) + " MAX",
                    cx(), H * 0.25f, u * 10, Colors.withAlpha(hot, 230));
        }
    }
}
