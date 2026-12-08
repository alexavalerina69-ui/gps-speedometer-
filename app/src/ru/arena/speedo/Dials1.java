package ru.arena.speedo;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.Random;

/** Dials 1-7. */
public final class Dials1 {
    private Dials1() {}

    // ================================================================= 1 NEON GAUGE
    public static class NeonGauge extends Dial {
        public NeonGauge(android.content.Context c) { super(c); }
        public String id() { return "neon"; }
        public String title() { return "Neon Gauge"; }
        public String description() { return "Классическая неоновая стрелка с подсветкой шкалы"; }

        private final RectF oval = new RectF();

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            speedTint(c, th.fx, 0.5f);
            float cx = cx(), cy = cy() + minDim() * 0.06f;
            float rad = minDim() * 0.40f;
            oval.set(cx - rad, cy - rad, cx + rad, cy + rad);
            float start = 150, sweep = 240;

            // outer glow ring
            arc(c, oval, start, sweep, u * 2.2f, th.panel(0.10f), Paint.Cap.ROUND);
            // speed arc
            int hot = th.hotAccent(1f);
            arc(c, oval, start, sweep * frac(), u * 7f, Colors.withAlpha(hot, 40), Paint.Cap.ROUND);
            arc(c, oval, start, sweep * frac(), u * 3.2f, hot, Paint.Cap.ROUND);
            if (th.glow) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(u * 12);
                p.setColor(Colors.withAlpha(hot, 30));
                p.setMaskFilter(new android.graphics.BlurMaskFilter(u * 6, android.graphics.BlurMaskFilter.Blur.NORMAL));
                c.drawArc(oval, start, sweep * frac(), false, p);
                p.setMaskFilter(null);
            }

            // ticks
            int ticks = 24;
            for (int i = 0; i <= ticks; i++) {
                float a = (float) Math.toRadians(start + sweep * i / ticks);
                float r1 = rad * (i % 4 == 0 ? 0.86f : 0.92f);
                float r2 = rad * 1.02f;
                p.setStrokeWidth(i % 4 == 0 ? u * 2.4f : u);
                p.setColor(i % 4 == 0 ? th.text() : th.textFaint());
                p.setStrokeCap(Paint.Cap.ROUND);
                c.drawLine(cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1,
                        cx + (float) Math.cos(a) * r2, cy + (float) Math.sin(a) * r2, p);
                if (i % 4 == 0) {
                    float vr = (maxV() * i / ticks);
                    String s = String.valueOf(Math.round(vr));
                    float tr = rad * 0.70f;
                    text(c, s, cx + (float) Math.cos(a) * tr, cy + (float) Math.sin(a) * tr + u * 4,
                            u * 11, th.textDim(), Paint.Align.CENTER, th.fontMono());
                }
            }

            // needle
            float ang = start + sweep * frac();
            needle(c, cx, cy, ang, rad * 0.92f, u * 3.4f, th.fxAmount > 0.15f ? hot : th.accent);
            fillCircle(c, cx, cy, u * 9, th.panel(0.9f));
            fillCircle(c, cx, cy, u * 5.5f, hot);

            // digits
            text(c, speedStr(), cx, cy + rad * 0.52f, minDim() * 0.22f, th.text(), Paint.Align.CENTER, th.fontClock());
            label(c, unitStr().toUpperCase(), cx, cy + rad * 0.70f, u * 12, th.textDim());
            label(c, host != null ? host.sourceLabel() : "", cx, cy - rad * 0.55f, u * 11, Colors.withAlpha(th.accent, 200));
        }
    }

    // ================================================================= 2 SPACE ROCKET
    public static class SpaceRocket extends Dial {
        public String id() { return "rocket"; }
        public String title() { return "Космолёт"; }
        public String description() { return "Прицел и телеметрия звездолёта: скорость как вектор тяги"; }
        private final Random rnd = new Random(7);
        private final float[] stars = new float[90];
        private final RectF oval = new RectF();

        public SpaceRocket(android.content.Context c) {
            super(c);
            for (int i = 0; i < stars.length; i++) stars[i] = rnd.nextFloat();
        }

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            // starfield streaking downward with speed
            float sp = frac();
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < stars.length / 2; i++) {
                float x = stars[i * 2] * W;
                float y = (stars[i * 2 + 1] + phase * (0.05f + sp * 0.5f)) % 1f * H;
                p.setColor(Colors.withAlpha(0xFFFFFF, (int) (40 + 160 * stars[(i * 3) % stars.length])));
                float len = u * (1 + sp * 8);
                c.drawRect(x, y, x + u * 0.8f, y + len, p);
            }
            speedTint(c, th.fx, 1f);
            float cx = cx(), cy = cy();
            float r = minDim() * 0.30f;
            oval.set(cx - r, cy - r, cx + r, cy + r);

            // targeting reticle
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(u * 1.2f);
            p.setColor(Colors.withAlpha(th.accent, 150));
            c.drawArc(oval, 20, 70, false, p);
            c.drawArc(oval, 110, 70, false, p);
            c.drawArc(oval, 200, 70, false, p);
            c.drawArc(oval, 290, 70, false, p);
            p.setStrokeWidth(u * 0.8f);
            p.setColor(th.textFaint());
            c.drawLine(cx - r * 1.35f, cy, cx - r * 1.1f, cy, p);
            c.drawLine(cx + r * 1.1f, cy, cx + r * 1.35f, cy, p);
            c.drawLine(cx, cy - r * 1.35f, cx, cy - r * 1.1f, p);
            c.drawLine(cx, cy + r * 1.1f, cx, cy + r * 1.35f, p);

            // throttle arc
            arc(c, oval, 130, 280 * frac(), u * 6, Colors.withAlpha(th.hotAccent(1f), 70), Paint.Cap.BUTT);
            arc(c, oval, 130, 280 * frac(), u * 2, th.hotAccent(1f), Paint.Cap.BUTT);

            text(c, speedStr(), cx, cy + r * 0.26f, minDim() * 0.26f, th.text(), Paint.Align.CENTER, th.fontMono());
            label(c, "V " + unitStr().toUpperCase(), cx, cy + r * 0.55f, u * 11, th.accent);

            // telemetry stack left
            float lx = W * 0.06f;
            float ly = H * 0.10f;
            tel(c, lx, ly, "SAT", String.valueOf(host == null ? 0 : host.satellites()));
            tel(c, lx, ly + u * 30, "GPS", U.fmt(host == null ? 0 : host.gpsHz(), 1) + "hz");
            tel(c, lx, ly + u * 60, "PING", (host == null ? 0 : host.ping()) + "ms");

            // vertical ladder right
            float bx = W * 0.93f;
            float top = H * 0.10f, bot = H * 0.90f;
            p.setStrokeWidth(u * 1f);
            p.setColor(th.textFaint());
            c.drawLine(bx, top, bx, bot, p);
            for (int i = 0; i <= 10; i++) {
                float yy = bot - (bot - top) * i / 10f;
                p.setColor(i / 10f <= frac() ? th.hotAccent(1f) : th.textFaint());
                c.drawLine(bx - u * 8, yy, bx, yy, p);
            }
            label(c, "T+" + (host == null ? "0:00" : U.fmtTime(host.sessionMillis())), W * 0.5f, H * 0.06f, u * 11, th.textDim());
        }

        private void tel(Canvas c, float x, float y, String k, String v) {
            text(c, k, x, y, u * 10, th.textDim(), Paint.Align.LEFT, th.fontMono());
            text(c, v, x, y + u * 13, u * 14, th.text(), Paint.Align.LEFT, th.fontMono());
        }
    }

    // ================================================================= 3 GRID PULSE
    public static class GridPulse extends Dial {
        public GridPulse(android.content.Context c) { super(c); }
        public String id() { return "gridpulse"; }
        public String title() { return "Grid Pulse"; }
        public String description() { return "Шкала-эквалайзер: сетка столбиков скорости"; }

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            speedTint(c, th.fx, 0.6f);
            float pad = u * 18;
            int cols = 28;
            float gap = u * 3;
            float bw = (W - pad * 2 - gap * (cols - 1)) / cols;
            float bottom = H * 0.66f, maxHgt = H * 0.34f;
            // grid lines
            p.setStrokeWidth(u * 0.6f);
            for (int i = 0; i <= 4; i++) {
                p.setColor(th.textFaint());
                float yy = bottom - maxHgt * i / 4f;
                c.drawLine(pad, yy, W - pad, yy, p);
            }
            float lit = frac() * cols;
            int hot = th.hotAccent(1f);
            for (int i = 0; i < cols; i++) {
                float x = pad + i * (bw + gap);
                // pseudo waveform so the unlit part still looks alive
                float base = 0.16f + 0.20f * (float) (0.5 + 0.5 * Math.sin(phase * 2.2 + i * 0.55));
                float f = Math.max(0, Math.min(1f, (lit - i)));
                float hh = maxHgt * (base + f * (0.7f + 0.3f * (float) Math.sin(phase * 5 + i)));
                int col = f > 0.02f ? Colors.mix(hot, th.hotAccent2(1f), i / (float) cols) : th.panel(0.13f);
                p.setColor(Colors.withAlpha(col, f > 0.02f ? 235 : 60));
                RectF bb = new RectF(x, bottom - hh, x + bw, bottom);
                c.drawRoundRect(bb, bw * 0.4f, bw * 0.4f, p);
                p.setColor(Colors.withAlpha(col, 40));
                c.drawRect(x, bottom + u * 4, x + bw, bottom + u * 6 + f * hh * 0.15f, p);
            }
            // top readout
            text(c, speedStr(), pad, H * 0.36f, minDim() * 0.30f, th.text(), Paint.Align.LEFT, th.fontClock());
            label(c, unitStr().toUpperCase(), W - pad, H * 0.30f, u * 15, th.textDim());
            label(c, host != null ? host.sourceLabel() : "", W - pad, H * 0.35f, u * 11, th.accent);
            label(c, "MAX " + Math.round(maxV()), W - pad, H * 0.395f, u * 11, th.textDim());
            label(c, "TRIP " + U.fmt(host == null ? 0 : host.tripKm(), 2) + " km", pad, H * 0.42f, u * 11, th.textDim());
        }
    }

    // ================================================================= 4 TERMINAL
    public static class Terminal extends Dial {
        public Terminal(android.content.Context c) { super(c); }
        public String id() { return "terminal"; }
        public String title() { return "Терминал"; }
        public String description() { return "Всё текстом: ASCII-шкала и лог телеметрии"; }

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            int green = Colors.mix(0xFF39FF6A, th.fx, th.fxAmount * 0.8f);
            // scanlines
            p.setColor(0x14000000);
            for (float y = 0; y < H; y += u * 4) c.drawRect(0, y, W, y + u * 1.6f, p);
            float pad = u * 16;
            float lh = u * 19;
            float y = H * 0.14f;
            String sp = speedStr();
            int barLen = 34;
            int on = (int) (frac() * barLen);
            StringBuilder bar = new StringBuilder();
            for (int i = 0; i < barLen; i++) bar.append(i < on ? '#' : '-');
            text(c, "$ speedo --live", pad, y, u * 13, green, Paint.Align.LEFT, th.fontMono());
            y += lh * 1.6f;
            text(c, "SPEED  " + sp + " " + unitStr(), pad, y, u * 26, th.text(), Paint.Align.LEFT, th.fontMono());
            y += lh * 1.15f;
            text(c, "[" + bar + "]", pad, y, u * 12, green, Paint.Align.LEFT, th.fontMono());
            y += lh;
            text(c, String.format("source=%s  sats=%d  hz=%.1f",
                    host == null ? "-" : host.sourceLabel().toLowerCase(),
                    host == null ? 0 : host.satellites(),
                    host == null ? 0 : host.gpsHz()), pad, y, u * 12, Colors.withAlpha(green, 200), Paint.Align.LEFT, th.fontMono());
            y += lh;
            text(c, String.format("acc=%.0fm  ping=%dms  net=%.1fMb/s",
                    host == null ? 0 : host.accuracy(), host == null ? 0 : host.ping(),
                    host == null ? 0 : host.mbps()), pad, y, u * 12, Colors.withAlpha(green, 200), Paint.Align.LEFT, th.fontMono());
            y += lh;
            text(c, String.format("trip=%.2fkm  max=%d  avg=%d",
                    host == null ? 0 : host.tripKm(), Math.round(host == null ? 0 : host.maxSpeed()),
                    Math.round(host == null ? 0 : host.avgSpeed())), pad, y, u * 12,
                    Colors.withAlpha(green, 200), Paint.Align.LEFT, th.fontMono());
            y += lh;
            text(c, "session " + (host == null ? "0:00" : U.fmtTime(host.sessionMillis())), pad, y, u * 12,
                    Colors.withAlpha(green, 200), Paint.Align.LEFT, th.fontMono());
            y += lh * 1.3f;
            int dots = (int) (phase * 3) % 4;
            String cur = "> " + (dots == 1 ? "." : dots == 2 ? ".." : dots == 3 ? "..." : "");
            text(c, cur, pad, y, u * 13, green, Paint.Align.LEFT, th.fontMono());
        }
    }

    // ================================================================= 5 RADAR
    public static class Radar extends Dial {
        public Radar(android.content.Context c) { super(c); }
        public String id() { return "radar"; }
        public String title() { return "Радар"; }
        public String description() { return "Круговой радар с разверткой и отметкой цели"; }

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            float cx = cx(), cy = cy();
            float r = minDim() * 0.36f;
            int green = Colors.mix(0xFF35F0A2, th.fx, th.fxAmount * 0.7f);
            // rings
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(u * 1f);
            for (int i = 1; i <= 4; i++) {
                p.setColor(Colors.withAlpha(green, 40 + i * 10));
                c.drawCircle(cx, cy, r * i / 4f, p);
            }
            c.drawLine(cx - r, cy, cx + r, cy, p);
            c.drawLine(cx, cy - r, cx, cy + r, p);
            // sweep
            float sw = (phase * 110f) % 360f;
            int sweepCol = Colors.withAlpha(green, 90);
            p.setShader(new android.graphics.SweepGradient(cx, cy,
                    new int[]{0x00000000, sweepCol, Colors.withAlpha(green, 0)}, new float[]{0f, 0.999f, 1f}));
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(cx, cy, r, p);
            p.setShader(null);
            // blip at angle of sweep trailing: radius grows with speed
            double ba = Math.toRadians(sw - 40);
            float br = r * (0.25f + 0.7f * frac());
            float bx = cx + (float) Math.cos(ba) * br, by = cy + (float) Math.sin(ba) * br;
            glow(c, bx, by, u * 22, th.hotAccent(1f));
            fillCircle(c, bx, by, u * 3.2f, th.hotAccent(1f));
            // center readout
            fillCircle(c, cx, cy, r * 0.42f, 0x66000000);
            text(c, speedStr(), cx, cy + u * 9, minDim() * 0.17f, th.text(), Paint.Align.CENTER, th.fontMono());
            label(c, unitStr(), cx, cy + u * 26, u * 11, Colors.withAlpha(green, 220));
            label(c, host != null ? host.sourceLabel() : "", cx, cy - r * 0.72f, u * 11, th.textDim());
            label(c, "RANGE " + Math.round(maxV()), cx, cy + r * 1.14f, u * 11, th.textDim());
            label(c, "AZ " + Math.round((phase * 110f) % 360) + "°", cx, cy - r * 1.14f, u * 11, th.textDim());
        }
    }

    // ================================================================= 6 MINIMAL
    public static class Minimal extends Dial {
        public Minimal(android.content.Context c) { super(c); }
        public String id() { return "minimal"; }
        public String title() { return "Минимал"; }
        public String description() { return "Только цифры. Ничего лишнего"; }

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            speedTint(c, th.fx, 0.35f);
            text(c, speedStr(), cx(), cy() + minDim() * 0.10f, minDim() * 0.44f, th.text(), Paint.Align.CENTER, th.fontClock());
            label(c, unitStr(), cx(), cy() + minDim() * 0.20f, u * 16, th.textDim());
            // thin progress line at bottom
            float y = H * 0.86f;
            p.setColor(th.panel(0.12f));
            p.setStyle(Paint.Style.FILL);
            c.drawRect(W * 0.12f, y, W * 0.88f, y + u * 1.5f, p);
            int hot = th.hotAccent(1f);
            c.drawRect(W * 0.12f, y, W * 0.12f + W * 0.76f * frac(), y + u * 1.5f, color(hot));
            label(c, host == null ? "" : host.sourceLabel(), cx(), H * 0.93f, u * 10, th.textFaint());
        }

        private Paint color(int col) { p.setColor(col); return p; }
    }

    // ================================================================= 7 ORBIT
    public static class Orbit extends Dial {
        public Orbit(android.content.Context c) { super(c); }
        public String id() { return "orbit"; }
        public String title() { return "Орбита"; }
        public String description() { return "Планеты на орбитах: чем быстрее — тем ближе к ядру"; }

        @Override protected void onDraw(Canvas c) {
            if (th == null) return;
            float cx = cx(), cy = cy();
            float r = minDim() * 0.40f;
            int hot = th.hotAccent(1f);
            glow(c, cx, cy, r * 0.7f, th.accent);
            // orbit rings
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(u * 1f);
            for (int i = 1; i <= 3; i++) {
                p.setColor(th.panel(0.10f + 0.05f * i));
                c.drawCircle(cx, cy, r * i / 3f, p);
            }
            // planets
            for (int i = 0; i < 5; i++) {
                double a = phase * (0.35 + i * 0.28) * (1 + frac() * 2.2) + i * 1.7;
                float rr = r * (0.35f + 0.22f * i);
                float px = cx + (float) Math.cos(a) * rr;
                float py = cy + (float) Math.sin(a) * rr * 0.42f;
                int col = i % 2 == 0 ? Colors.mix(th.accent, hot, frac()) : hot;
                fillCircle(c, px, py, u * (2.5f + i * 0.9f), Colors.withAlpha(col, 230));
            }
            // core
            fillCircle(c, cx, cy, minDim() * 0.15f, Colors.withAlpha(0xFF0B0E18, 210));
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(u * 2f);
            p.setColor(hot);
            c.drawCircle(cx, cy, minDim() * 0.15f, p);
            text(c, speedStr(), cx, cy + u * 12, minDim() * 0.14f, th.text(), Paint.Align.CENTER, th.fontMono());
            label(c, unitStr(), cx, cy + u * 28, u * 10, th.textDim());
            label(c, host == null ? "" : host.sourceLabel(), cx, H * 0.90f, u * 11, th.textDim());
        }
    }
}
