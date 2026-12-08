package ru.arena.speedo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

/**
 * Base class for all 20 dial renderers. Each subclass draws a completely
 * different instrument (analog needle, arc, rocket, grid, waveform, ...).
 */
public abstract class Dial extends android.view.View {

    public interface Host {
        float speedKmh();
        float maxKmh();
        String unit();
        String sourceLabel();
        float accuracy();
        int satellites();
        float gpsHz();
        int ping();
        float mbps();
        double tripKm();
        float maxSpeed();
        float avgSpeed();
        long sessionMillis();
        float direction();
    }

    protected Host host;
    protected Theme th;
    protected Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    protected Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
    protected final RectF r = new RectF();
    protected float W, H;                 // view size in px
    protected float u;                    // density unit
    protected float shown;                // animated needle speed
    protected long lastFrame;
    protected float phase;                // free-running animation phase
    protected long born;

    public Dial(android.content.Context c) { super(c); }

    public void bind(Host h) { this.host = h; }

    public void applyTheme(Theme t) {
        this.th = t;
        invalidate();
    }

    public String id() { return "base"; }
    public String title() { return "Базовый"; }
    public String description() { return ""; }
    public boolean needsFullScreen() { return false; }
    public boolean hideTopBar() { return false; }

    /** Called by the host activity every animation tick. */
    public void tick() {
        long now = System.currentTimeMillis();
        if (lastFrame == 0) lastFrame = now;
        float dt = Math.min(0.2f, (now - lastFrame) / 1000f);
        lastFrame = now;
        phase += dt;
        float target = host == null ? 0 : host.speedKmh();
        float k = Math.min(1f, dt * (host != null && host.speedKmh() < 2 ? 3.5f : 8f));
        shown += (target - shown) * k;
        invalidate();
    }

    public void resetAnimation() { shown = 0; lastFrame = 0; }

    // ------------------------------------------------------------- utilities
    protected void baseColors() {
        t.setTypeface(th.fontUi());
        t.setTextSize(u * 13);
        t.setColor(th.textDim());
    }

    protected void text(Canvas c, String s, float x, float y, float size, int color, Paint.Align align, Typeface tf) {
        Paint q = t;
        q.setTypeface(tf != null ? tf : th.fontUi());
        q.setTextSize(size);
        q.setTextAlign(align);
        q.setColor(color);
        q.setStyle(Paint.Style.FILL);
        c.drawText(s, x, y, q);
    }

    protected void text(Canvas c, String s, float x, float y, float size, int color, Paint.Align align) {
        text(c, s, x, y, size, color, align, null);
    }

    protected void label(Canvas c, String s, float x, float y, float size, int color) {
        Paint q = t;
        q.setTypeface(th.fontUi());
        q.setTextSize(size);
        q.setTextAlign(Paint.Align.CENTER);
        q.setColor(color);
        q.setStyle(Paint.Style.FILL);
        c.drawText(s, x, y, q);
    }

    protected String speedStr() {
        float v = host == null ? shown : shown;
        return String.valueOf(Math.round(v));
    }

    protected String unitStr() { return host == null ? "км/ч" : host.unit(); }

    protected float maxV() { return host == null ? 240f : Math.max(20, host.maxKmh()); }

    protected float frac() { return U.clamp(shown / maxV(), 0, 1f); }

    protected void needle(Canvas c, float cx, float cy, float angleDeg, float len, float w, int color) {
        double a = Math.toRadians(angleDeg);
        float sx = (float) Math.cos(a) * len;
        float sy = (float) Math.sin(a) * len;
        p.setStrokeWidth(w);
        p.setAntiAlias(true);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(color);
        c.drawLine(cx, cy, cx + sx, cy + sy, p);
    }

    protected void arc(Canvas c, RectF oval, float start, float sweep, float width, int color, Paint.Cap cap) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setStrokeCap(cap);
        p.setColor(color);
        c.drawArc(oval, start, sweep, false, p);
    }

    protected void fillCircle(Canvas c, float x, float y, float r, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawCircle(x, y, r, p);
    }

    protected void glow(Canvas c, float x, float y, float r, int color) {
        p.setShader(new android.graphics.RadialGradient(x, y, r,
                new int[]{Colors.withAlpha(color, 90), Colors.withAlpha(color, 26), 0x00000000},
                new float[]{0f, 0.55f, 1f}, android.graphics.Shader.TileMode.CLAMP));
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(x, y, r, p);
        p.setShader(null);
    }

    protected void speedTint(Canvas c, int col, float alpha) {
        if (th.fxAmount <= 0.01f) return;
        p.setShader(new android.graphics.RadialGradient(W / 2f, H / 2f, Math.max(W, H) * 0.7f,
                Colors.withAlpha(col, (int) (60 * th.fxAmount)), 0x00000000,
                android.graphics.Shader.TileMode.CLAMP));
        p.setColor(0xFFFFFFFF);
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        W = w; H = h;
        u = getResources().getDisplayMetrics().density;
    }

    protected float cx() { return W / 2f; }
    protected float cy() { return H / 2f; }

    protected float minDim() { return Math.min(W, H); }

    /** Optional content insets so dials can keep clear of the top bar and bottom chips. */
    protected float insetTop, insetBottom;

    public void setInsets(float top, float bottom) {
        this.insetTop = top;
        this.insetBottom = bottom;
        invalidate();
    }
}
