package ru.arena.speedo;

import android.animation.TimeInterpolator;
import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** Custom-drawn top bar with the "три точки" menu button (no framework menu → works everywhere). */
public final class TopBar extends View {

    public interface Listener {
        void onMenu();
        void onInfo();
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rr = new RectF();
    private final Path path = new Path();
    private Theme th;
    private Listener listener;
    private float pressAnim;          // 0..1 highlight of the menu button
    private boolean menuPressed;
    private String title = "";
    private String subtitle = "";
    private final GlassPanel glass = new GlassPanel();

    public TopBar(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    public void configure(Theme t) { this.th = t; invalidate(); }

    public void setListener(Listener l) { this.listener = l; }

    public void setTitle(String a, String b) { title = a; subtitle = b; invalidate(); }

    @Override protected void onDraw(Canvas c) {
        if (th == null) return;
        float u = getResources().getDisplayMetrics().density;
        float h = getHeight();
        float pad = 14 * u;
        // menu button (three dots) top-right
        float bs = 40 * u;
        float bx = getWidth() - pad - bs;
        float by = (h - bs) / 2f;
        glass.draw(c, bx, by, bx + bs, by + bs, 12 * u, th, menuPressed, u);
        p.setStyle(Paint.Style.FILL);
        p.setColor(Colors.withAlpha(th.hotAccent(1f), 240));
        for (int i = 0; i < 3; i++) {
            float dotR = (4f + pressAnim * 0.6f) * u;
            float dx = bx + bs * (0.28f + i * 0.22f);
            c.drawCircle(dx, by + bs / 2f, dotR, p);
        }
        // info button (i) next to menu
        float ix = bx - 12 * u - 34 * u;
        glass.draw(c, ix, by + 3 * u, ix + 34 * u, by + bs - 3 * u, 10 * u, th, false, u);
        p.setColor(th.textDim());
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(16 * u);
        p.setTypeface(th.fontUiBold());
        c.drawText("i", ix + 17 * u, by + bs / 2f + 6 * u, p);
        // live chip
        float chipW = 74 * u;
        float chipX = pad;
        glass.draw(c, chipX, by + 4 * u, chipX + chipW, by + bs - 4 * u, 10 * u, th, false, u);
        p.setColor(th.hotAccent(1f));
        c.drawCircle(chipX + 13 * u, by + bs / 2f, 3.5f * u, p);
        p.setColor(th.textDim());
        p.setTextSize(11 * u);
        p.setTypeface(th.fontUiBold());
        p.setTextAlign(Paint.Align.LEFT);
        c.drawText("LIVE", chipX + 22 * u, by + bs / 2f + 4 * u, p);
        // titles
        float tx = chipX + chipW + 14 * u;
        p.setColor(th.text());
        p.setTextSize(15 * u);
        c.drawText(title, tx, h / 2f - 2 * u, p);
        if (subtitle.length() > 0) {
            p.setColor(th.textFaint());
            p.setTextSize(10.5f * u);
            c.drawText(subtitle, tx, h / 2f + 13 * u, p);
        }
    }

    public void animatePress() {
        pressAnim = 1f;
        invalidate();
        postDelayed(new Runnable() {
            @Override public void run() { pressAnim = 0.4f; invalidate(); }
        }, 90);
        postDelayed(new Runnable() {
            @Override public void run() { pressAnim = 0f; invalidate(); }
        }, 260);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float u = getResources().getDisplayMetrics().density;
        float bs = 40 * u;
        float bx = getWidth() - 14 * u - bs;
        float ix = bx - 12 * u - 34 * u;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (e.getX() >= bx - 8 * u) { menuPressed = true; invalidate(); return true; }
                return true;
            case MotionEvent.ACTION_UP:
                if (e.getX() >= bx - 8 * u && e.getY() < getHeight()) {
                    menuPressed = false;
                    animatePress();
                    if (listener != null) listener.onMenu();
                } else if (e.getX() >= ix - 8 * u && e.getX() < ix + 34 * u) {
                    if (listener != null) listener.onInfo();
                }
                menuPressed = false;
                invalidate();
                return true;
        }
        return false;
    }
}
