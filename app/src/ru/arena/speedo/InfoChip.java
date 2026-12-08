package ru.arena.speedo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;

/** Tiny live readout: source · satellites · accuracy · ping. Tapping expands details. */
public final class InfoChip extends View {

    public interface Host {
        SpeedService svc();
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final GlassPanel glass = new GlassPanel();
    private Theme th;
    private Host host;
    private boolean expanded;
    private final Handler main = new Handler(Looper.getMainLooper());

    public InfoChip(Context c) { super(c); }

    public void configure(Theme t, Host h) { this.th = t; this.host = h; invalidate(); }

    private void scheduleTick() {
        main.removeCallbacks(tick);
        if (getVisibility() == VISIBLE) main.postDelayed(tick, 500);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() { invalidate(); scheduleTick(); }
    };

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); scheduleTick(); }
    @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); main.removeCallbacks(tick); }

    private String line1() {
        SpeedService s = host == null ? null : host.svc();
        if (s == null) return "GPS · --";
        String src = s.sourceLabel();
        if (SpeedService.SRC_GPS.equals(s.source())) {
            return src + " · " + s.satellites() + " спутн · ±" + Math.round(s.accuracy()) + "м";
        }
        if (SpeedService.SRC_NET.equals(s.source())) {
            return "ИНТЕРНЕТ · " + (s.pingMs() < 0 ? "--" : s.pingMs() + "мс") +
                    (s.internetMbps() >= 0 ? " · " + U.fmt(s.internetMbps(), 1) + " Мбит/с" : "");
        }
        return "АКСЕЛЕРОМЕТР";
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int h = Math.round((expanded ? 52 : 30) * getResources().getDisplayMetrics().density);
        setMeasuredDimension(MeasureSpec.getSize(wSpec), h);
    }

    @Override protected void onDraw(Canvas c) {
        if (th == null) return;
        float u = getResources().getDisplayMetrics().density;
        float h = getHeight();
        if (expanded) glass.draw(c, 0, 0, getWidth(), h, 14 * u, th, true, u);
        else glass.draw(c, 0, 0, getWidth(), h, 11 * u, th, false, u);
        p.setStyle(Paint.Style.FILL);
        p.setColor(Colors.withAlpha(th.hotAccent(1f), 230));
        c.drawCircle(14 * u, h / 2f, 3.2f * u, p);
        p.setColor(th.textDim());
        p.setTextSize(11 * u);
        p.setTypeface(th.fontUi());
        p.setTextAlign(Paint.Align.LEFT);
        c.drawText(line1(), 24 * u, (expanded ? 20 * u : h / 2f + 4 * u), p);
        if (expanded) {
            SpeedService s = host == null ? null : host.svc();
            p.setTextSize(10.5f * u);
            p.setColor(th.textFaint());
            String l2 = s == null ? "" : ("HP-GPS " + U.fmt(s.gpsHz(), 1) + "Гц · трек " + U.fmt(s.tripKm(), 2) + "км");
            c.drawText(l2, 24 * u, h - 8 * u, p);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_UP) {
            expanded = !expanded;
            android.view.ViewGroup.LayoutParams lp = getLayoutParams();
            if (lp != null) {
                lp.height = Math.round((expanded ? 52 : 30) * getResources().getDisplayMetrics().density);
                setLayoutParams(lp);
            }
            requestLayout();
            invalidate();
        }
        return true;
    }

    public void refresh() { invalidate(); }
}
