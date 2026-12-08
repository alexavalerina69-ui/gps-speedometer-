package ru.arena.speedo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;

/** Side switch: GPS ⟷ интернет measurement, with a little pop animation. */
public final class SourceSwitch extends View {

    public interface Listener {
        void onToggle();
        boolean isInternet();
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final GlassPanel glass = new GlassPanel();
    private final Path tri = new Path();
    private Theme th;
    private Listener listener;
    private float anim;

    public SourceSwitch(Context c) { super(c); }

    public void configure(Theme t, Listener l) { th = t; listener = l; invalidate(); }

    @Override protected void onDraw(Canvas c) {
        if (th == null) return;
        float u = getResources().getDisplayMetrics().density;
        float w = getWidth(), h = getHeight();
        glass.draw(c, 0, 0, w, h, 16 * u, th, listener != null && listener.isInternet(), u);
        boolean net = listener != null && listener.isInternet();
        float cy = h / 2f;
        // satellite glyph
        p.setStyle(Paint.Style.FILL);
        p.setColor(net ? th.textFaint() : th.hotAccent(1f));
        float sy = cy - 12 * u;
        c.drawCircle(w / 2f, sy, 3 * u, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.4f * u);
        c.drawCircle(w / 2f, sy, 7 * u, p);
        p.setStyle(Paint.Style.FILL);
        // wifi glyph
        p.setColor(net ? th.hotAccent(1f) : th.textFaint());
        float wy = cy + 10 * u;
        for (int i = 0; i < 3; i++) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2f * u);
            c.drawArc(w / 2f - (5 + i * 5) * u, wy - (2 + i * 4) * u - 4 * u,
                    w / 2f + (5 + i * 5) * u, wy + (2 + i * 4) * u + 4 * u,
                    220, 100, false, p);
        }
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(w / 2f, wy + 4 * u, 1.6f * u, p);
        // label
        p.setColor(th.textDim());
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(8 * u);
        p.setTypeface(th.fontUiBold());
        c.drawText(net ? "NET" : "GPS", w / 2f, h - 5 * u, p);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_UP) {
            anim = 1;
            invalidate();
            postDelayed(new Runnable() {
                @Override public void run() { anim = 0; invalidate(); }
            }, 150);
            if (listener != null) listener.onToggle();
            return true;
        }
        return true;
    }
}
