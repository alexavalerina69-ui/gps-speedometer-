package ru.arena.speedo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Clean schematic thumbnail for the interface grid (the real, live dial preview sits below it). */
public final class Thumb extends View {

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();
    private final String id;
    private Theme th;

    public Thumb(Context c, String id) {
        super(c);
        this.id = id;
    }

    public void setTheme(Theme t) {
        th = t;
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        if (th == null) return;
        float w = getWidth(), h = getHeight();
        float m = Math.min(w, h) * 0.08f;
        int ac = th.accent, ac2 = th.accent2, dim = th.textDim();
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x14000000);
        c.drawRoundRect(new RectF(0, 0, w, h), m, m, p);

        float cx = w / 2f, cy = h / 2f;
        float s = Math.min(w, h) * 0.34f;     // base radius/size

        if ("neon".equals(id) || "gauge270".equals(id) || "analog".equals(id)) {
            r.set(cx - s, cy - s, cx + s, cy + s);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.16f);
            p.setColor(0x33000000);
            c.drawArc(r, 150, 240, false, p);
            p.setColor(ac);
            c.drawArc(r, 150, 150, false, p);
            if ("analog".equals(id)) {
                p.setStrokeWidth(s * 0.08f);
                p.setColor(ac2);
                c.drawArc(r, 150, 80, false, p);
            }
            float a = (float) Math.toRadians(150 + 150);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.12f);
            p.setColor(ac2);
            c.drawLine(cx, cy, cx + (float) Math.cos(a) * s * 0.8f, cy + (float) Math.sin(a) * s * 0.8f, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(ac);
            c.drawCircle(cx, cy, s * 0.12f, p);
        } else if ("rocket".equals(id)) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.1f);
            p.setColor(ac);
            r.set(cx - s, cy - s, cx + s, cy + s);
            for (int i = 0; i < 4; i++) c.drawArc(r, 20 + i * 90, 60, false, p);
            p.setColor(ac2);
            c.drawLine(cx, cy - s, cx, cy - s * 0.4f, p);
            c.drawLine(cx, cy + s * 0.4f, cx, cy + s, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(cx, cy, s * 0.1f, p);
        } else if ("gridpulse".equals(id) || "stacked".equals(id)) {
            int n = 7;
            float bw = s * 0.22f, gap = s * 0.14f;
            float x0 = cx - (n * bw + (n - 1) * gap) / 2f;
            for (int i = 0; i < n; i++) {
                float bh = s * (0.5f + 0.9f * (float) Math.abs(Math.sin(i * 1.1)));
                p.setColor(i < 4 ? Colors.withAlpha(ac, 240 - i * 30) : 0x33000000);
                c.drawRect(x0 + i * (bw + gap), cy + s * 0.5f - bh, x0 + i * (bw + gap) + bw, cy + s * 0.5f, p);
            }
        } else if ("terminal".equals(id)) {
            p.setColor(ac);
            p.setStyle(Paint.Style.FILL);
            float gh = s * 0.18f, gx = m + s * 0.4f;
            c.drawRect(gx, cy - s * 0.5f, gx + gh * 0.8f, cy - s * 0.5f + gh * 0.8f, p);
            path.reset();
            path.moveTo(gx + gh * 0.6f, cy - s * 0.28f);
            path.lineTo(gx + gh * 1.4f, cy - s * 0.14f);
            path.lineTo(gx + gh * 0.6f, cy);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.1f);
            c.drawPath(path, p);
            p.setStyle(Paint.Style.FILL);
            c.drawRect(gx + gh * 0.4f, cy + s * 0.16f, gx + gh * 2.2f, cy + s * 0.16f + gh * 0.35f, p);
        } else if ("radar".equals(id)) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.06f);
            p.setColor(0x33FFFFFF);
            for (int i = 1; i <= 3; i++) c.drawCircle(cx, cy, s * i / 3f, p);
            p.setColor(ac);
            c.drawCircle(cx, cy, s, p);
            c.drawLine(cx, cy, cx + s * 0.7f, cy - s * 0.7f, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(cx + s * 0.64f, cy - s * 0.64f, s * 0.12f, p);
        } else if ("minimal".equals(id)) {
            p.setColor(th.text());
            p.setTextSize(s * 1.5f);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(th.fontClock());
            c.drawText("88", cx, cy + s * 0.5f, p);
            p.setColor(ac);
            c.drawRect(w * 0.15f, h - m * 3f, w * 0.55f, h - m * 2f, p);
        } else if ("orbit".equals(id)) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.06f);
            p.setColor(0x33FFFFFF);
            c.drawCircle(cx, cy, s * 0.55f, p);
            r.set(cx - s, cy - s * 0.45f, cx + s, cy + s * 0.45f);
            c.drawOval(r, p);
            p.setColor(ac);
            c.drawCircle(cx, cy, s * 0.22f, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(cx + s * 0.8f, cy - s * 0.2f, s * 0.1f, p);
            c.drawCircle(cx - s * 0.5f, cy - s * 0.32f, s * 0.08f, p);
        } else if ("splitflap".equals(id)) {
            float bw = s * 0.56f, gap = s * 0.12f;
            float x0 = cx - (3 * bw + 2 * gap) / 2f;
            for (int i = 0; i < 3; i++) {
                p.setColor(0x33000000);
                c.drawRoundRect(new RectF(x0 + i * (bw + gap), cy - s * 0.7f, x0 + i * (bw + gap) + bw, cy + s * 0.7f), s * 0.1f, s * 0.1f, p);
                p.setColor(th.text());
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(s * 0.8f);
                p.setTypeface(th.fontMono());
                c.drawText(String.valueOf(i == 1 ? 2 : 0), x0 + i * (bw + gap) + bw / 2f, cy + s * 0.28f, p);
            }
        } else if ("retro88".equals(id)) {
            p.setColor(0xF0EFE0C0);
            c.drawRoundRect(new RectF(m, m, w - m, h - m), m * 2, m * 2, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.1f);
            p.setColor(0xFF2A1F12);
            r.set(cx - s, cy - s * 0.8f, cx + s, cy + s * 1.2f);
            c.drawArc(r, 150, 240, false, p);
            c.drawLine(cx, cy, cx - s * 0.5f, cy - s * 0.45f, p);
        } else if ("spectrum".equals(id)) {
            p.setShader(new android.graphics.LinearGradient(w * 0.12f, 0, w * 0.88f, 0,
                    new int[]{0xFF00E5FF, 0xFF8A5CFF, 0xFFFF2E63}, null, android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(w * 0.12f, cy, w * 0.88f, cy + s * 0.16f, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.12f);
            p.setColor(ac);
            path.reset();
            for (int i = 0; i <= 8; i++) {
                float x = w * 0.12f + (w * 0.76f) * i / 8f;
                float y = cy - s * 0.15f - s * 0.6f * (float) Math.abs(Math.sin(i * 0.9));
                if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            c.drawPath(path, p);
        } else if ("compass".equals(id)) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.1f);
            p.setColor(0x33FFFFFF);
            c.drawCircle(cx, cy, s, p);
            p.setColor(ac);
            path.reset();
            path.moveTo(cx, cy - s * 1.15f);
            path.lineTo(cx - s * 0.22f, cy - s * 0.7f);
            path.lineTo(cx + s * 0.22f, cy - s * 0.7f);
            path.close();
            p.setStyle(Paint.Style.FILL);
            c.drawPath(path, p);
            c.drawText("N", cx, cy + s * 0.45f, p);
        } else if ("tacho".equals(id)) {
            p.setStyle(Paint.Style.FILL);
            int n = 16;
            for (int i = 0; i < n; i++) {
                float a = (float) Math.toRadians(-210 + 240f * i / n);
                p.setColor(i < 9 ? Colors.mix(ac, ac2, i / (float) n) : 0x33000000);
                float x1 = cx + (float) Math.cos(a) * s * 0.72f, y1 = cy + (float) Math.sin(a) * s * 0.72f;
                float x2 = cx + (float) Math.cos(a) * s, y2 = cy + (float) Math.sin(a) * s;
                c.drawLine(x1, y1, x2, y2, p);
            }
            p.setColor(th.text());
            p.setTextSize(s * 0.9f);
            p.setTextAlign(Paint.Align.CENTER);
            c.drawText("88", cx, cy + s * 0.3f, p);
        } else if ("ocean".equals(id)) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(Colors.withAlpha(0xFF26E0C8, 200));
            path.reset();
            path.moveTo(0, h * 0.75f);
            for (int i = 0; i <= 10; i++) {
                path.lineTo(w * i / 10f, h * 0.75f + (float) Math.sin(i * 1.2) * h * 0.05f);
            }
            path.lineTo(w, h);
            path.lineTo(0, h);
            path.close();
            c.drawPath(path, p);
            p.setColor(Colors.withAlpha(0xFF06294F, 220));
            path.reset();
            path.moveTo(0, h * 0.84f);
            for (int i = 0; i <= 10; i++) {
                path.lineTo(w * i / 10f, h * 0.84f + (float) Math.sin(i * 1.4 + 1) * h * 0.04f);
            }
            path.lineTo(w, h);
            path.lineTo(0, h);
            path.close();
            c.drawPath(path, p);
        } else if ("particle".equals(id)) {
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 26; i++) {
                double a = i * 1.4;
                float rr = s * (0.45f + 0.5f * (i % 5) / 5f);
                p.setColor(Colors.withAlpha(i % 2 == 0 ? ac : ac2, 230 - i * 4));
                c.drawCircle(cx + (float) Math.cos(a) * rr, cy + (float) Math.sin(a) * rr, s * 0.06f, p);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.08f);
            p.setColor(ac);
            r.set(cx - s * 0.4f, cy - s * 0.4f, cx + s * 0.4f, cy + s * 0.4f);
            c.drawArc(r, 30, 250, false, p);
        } else if ("brutal".equals(id)) {
            p.setColor(Colors.mix(0xFFE5342A, th.fx, 0.3f));
            for (int i = 0; i < 4; i++) c.drawRect(m, h * (0.16f + i * 0.2f), i < 2 ? w - m : w * 0.5f, h * (0.16f + i * 0.2f) + h * 0.09f, p);
            p.setColor(0xFFF5F2EA);
            p.setTextSize(s * 1.6f);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(th.fontUiBold());
            c.drawText("88", cx, cy + s * 0.85f, p);
        } else if ("cyber".equals(id)) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.06f);
            p.setColor(Colors.withAlpha(0xFF19E3FF, 200));
            float l = s * 0.4f;
            c.drawLine(m, m, m + l, m, p); c.drawLine(m, m, m, m + l, p);
            c.drawLine(w - m, m, w - m - l, m, p); c.drawLine(w - m, m, w - m, m + l, p);
            c.drawLine(m, h - m, m + l, h - m, p); c.drawLine(m, h - m, m, h - m - l, p);
            c.drawLine(w - m, h - m, w - m - l, h - m, p); c.drawLine(w - m, h - m, w - m, h - m - l, p);
            c.drawCircle(cx, cy, s * 0.7f, p);
            p.setColor(ac);
            r.set(cx - s * 0.7f, cy - s * 0.7f, cx + s * 0.7f, cy + s * 0.7f);
            c.drawArc(r, -90, 220, false, p);
        } else if ("runway".equals(id)) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF2A2F38);
            path.reset();
            path.moveTo(w * 0.1f, h);
            path.lineTo(w * 0.42f, h * 0.3f);
            path.lineTo(w * 0.58f, h * 0.3f);
            path.lineTo(w * 0.9f, h);
            path.close();
            c.drawPath(path, p);
            p.setColor(0xFFD9DEE6);
            float[] t = {0.45f, 0.65f, 0.82f};
            for (float tt : t) {
                float y = h * (0.3f + 0.7f * tt * tt);
                float hw = w * (0.1f + 0.3f * tt * tt);
                c.drawRect(cx - hw * 0.05f, y, cx + hw * 0.05f, y + h * 0.05f, p);
            }
            p.setColor(ac);
            c.drawCircle(cx - w * 0.3f, h * 0.55f, s * 0.07f, p);
            c.drawCircle(cx + w * 0.3f, h * 0.55f, s * 0.07f, p);
        } else {
            p.setColor(ac);
            c.drawCircle(cx, cy, s * 0.5f, p);
        }
    }
}
