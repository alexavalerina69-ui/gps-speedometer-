package ru.arena.speedo;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

/** Draws a dynamic glass surface with accent rim lighting (drives the live UI recolor). */
public final class GlassPanel {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();

    public void draw(Canvas c, float left, float top, float right, float bottom, float radius,
                     Theme t, boolean active, float glowScale) {
        int fill = active ? t.hotAccentA(46) : t.panel(0.07f);
        int stroke = active ? Colors.withAlpha(t.hotAccent(1f), 220) : Colors.withAlpha(t.text(), 46);
        r.set(left, top, right, bottom);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(fill);
        c.drawRoundRect(r, radius, radius, paint);
        if (active && t.glow) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(4f * glowScale);
            paint.setColor(Colors.withAlpha(t.hotAccent(1f), 60));
            paint.setMaskFilter(new android.graphics.BlurMaskFilter(6f * glowScale, android.graphics.BlurMaskFilter.Blur.NORMAL));
            c.drawRoundRect(r, radius, radius, paint);
            paint.setMaskFilter(null);
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1f, 1.1f * glowScale));
        paint.setColor(stroke);
        c.drawRoundRect(r, radius, radius, paint);
        // top sheen
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Colors.withAlpha(0xFFFFFF, active ? 26 : 13));
        c.drawRoundRect(new RectF(left + radius, top, right - radius, top + 2f * glowScale), radius, radius, paint);
    }
}
