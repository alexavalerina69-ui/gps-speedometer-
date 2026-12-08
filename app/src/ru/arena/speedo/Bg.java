package ru.arena.speedo;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;

import java.io.InputStream;

/**
 * The background layer: solid color, gradient, image, animated GIF or looping video
 * (any file the user picks via the system picker).
 */
public final class Bg extends View {

    private final Context c;
    private Prefs p;
    private Bitmap still;          // blurred/prepared static image
    private Bitmap orig;           // original bitmap for "Ken Burns"
    private ImageView gifView;     // for animated GIFs
    private VideoBg videoView;     // for video backgrounds
    private boolean dirty = true;
    private float kenPhase;
    private long lastFrame;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint veil = new Paint();
    private final RectF rect = new RectF();
    private android.graphics.RadialGradient glowShader;
    private float glowKey = -1f;
    private boolean paused;
    private float tintAmount;
    private int tint;

    public Bg(Context c) {
        super(c);
        this.c = c;
        setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    public void configure(Prefs p) {
        this.p = p;
        dirty = true;
        tintAmount = 0;
        tint = 0;
        releaseVisuals();
        invalidate();
    }

    public void setVideoView(VideoBg v) { this.videoView = v; }
    public void setGifView(ImageView v) { this.gifView = v; }

    private void releaseVisuals() {
        if (gifView != null) {
            Drawable d = gifView.getDrawable();
            if (d instanceof Animatable) ((Animatable) d).stop();
            gifView.setVisibility(GONE);
        }
        if (videoView != null) videoView.releasePlayer();
        still = null;
        orig = null;
    }

    public void detach() {
        releaseVisuals();
    }

    /** Stops the internal animation loop when a GIF/video layer covers this view. */
    public void setPaused(boolean p) {
        if (paused == p) return;
        paused = p;
        invalidate();
    }

    /** Dynamic tint from the current speed (the "прикол"). */
    public void setSpeedTint(int color, float amount) {
        if (Math.abs(amount - tintAmount) < 0.004f && color == tint) return;
        tintAmount = amount;
        tint = color;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (p == null) { canvas.drawColor(0xFF06070B); return; }
        if (paused) {
            String tt = p.bgType;
            if ("image".equals(tt) || "gradient".equals(tt) || "color".equals(tt) || "none".equals(tt)) {
                canvas.drawColor(Colors.withAlpha(Prefs.parseColor(p.bgColor, 0xFF07090F), 255));
            } else {
                canvas.drawColor(0xFF04050A);
            }
            return;
        }
        int w = getWidth(), h = getHeight();
        String t = p.bgType;
        if ("image".equals(t)) {
            drawStill(canvas, w, h, false);
        } else if ("gif".equals(t) || "video".equals(t)) {
            canvas.drawColor(0xFF04050A);
        } else if ("color".equals(t) || "none".equals(t)) {
            canvas.drawColor(Colors.withAlpha(Prefs.parseColor(p.bgColor, 0xFF07090F), 255));
        } else {
            // gradient (default) — diagonal hand-rolled gradient, cheap and smooth
            drawGradient(canvas, w, h);
        }
    }

    private void drawGradient(Canvas canvas, int w, int h) {
        long now = System.currentTimeMillis();
        if (now - lastFrame > 33) { lastFrame = now; kenPhase += 0.0016f; }
        float ang = (float) (Math.sin(kenPhase * 3.1f));
        int a = Prefs.parseColor(p.bgColor, 0xFF07090F);
        int b = Prefs.parseColor(p.bgColor2, 0xFF141B2A);
        int c1 = a, c2 = b;
        // soft motion of the secondary blob gives a living background
        canvas.drawColor(a);
        int steps = 24;
        for (int i = 0; i < steps; i++) {
            float f = i / (float) steps;
            float g = (float) (0.45f + 0.35f * ang);
            int col = Colors.withAlpha(Colors.mix(c2, c1, f), (int) (90 * (1 - f) * (0.7f + 0.3f * g)));
            int y0 = (int) (h * f);
            int y1 = (int) (h * (f + 1f / steps)) + 1;
            veil.setColor(col);
            canvas.drawRect(0, y0, w, y1, veil);
        }
        // radial glow accent (shader rebuilt only when the accent really moves)
        float key = ang + p.uiColor * 0.0000001f;
        if (glowShader == null || Math.abs(key - glowKey) > 0.02f) {
            glowKey = key;
            glowShader = new android.graphics.RadialGradient(
                    w * (0.78f + 0.05f * ang), h * 0.18f, Math.max(w, h) * 0.6f,
                    Colors.withAlpha(p.uiColor, (int) (26 + 22 * (0.5f + 0.5f * ang))), 0x00000000,
                    android.graphics.Shader.TileMode.CLAMP);
        }
        paint.setShader(glowShader);
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);
        invalidate();
    }

    private void drawStill(Canvas canvas, int w, int h, boolean cover) {
        if (still == null || still.isRecycled()) { prepare(); }
        if (still == null) {
            drawGradient(canvas, w, h);
            return;
        }
        // subtle Ken Burns on the original (if blur is off, on the bitmap)
        long now = System.currentTimeMillis();
        if (now - lastFrame > 33) { lastFrame = now; kenPhase += 0.0008f; }
        float scale = Math.max(w / (float) still.getWidth(), h / (float) still.getHeight());
        float zoom = 1.04f + 0.03f * (float) Math.sin(kenPhase * 2.0);
        float dw = still.getWidth() * scale * zoom;
        float dh = still.getHeight() * scale * zoom;
        float dx = (w - dw) / 2f + (float) Math.sin(kenPhase) * w * 0.012f;
        float dy = (h - dh) / 2f + (float) Math.cos(kenPhase * 0.8) * h * 0.012f;
        rect.set(dx, dy, dx + dw, dy + dh);
        canvas.drawBitmap(still, null, rect, paint);
        // darkening veil for readability
        veil.setColor(0x40000000);
        canvas.drawRect(0, 0, w, h, veil);
        invalidate();
    }

    private void prepare() {
        String path = p.bgPath;
        if (path == null || path.length() == 0) return;
        try {
            Bitmap src = decodeSampled(Uri.parse(path), Math.min(1400, getResources().getDisplayMetrics().widthPixels));
            if (src == null) return;
            orig = src;
            if (p.blur) {
                int small = 260;
                float f = Math.min(1f, small / (float) Math.max(src.getWidth(), src.getHeight()));
                Bitmap sm = Bitmap.createScaledBitmap(src,
                        Math.max(1, (int) (src.getWidth() * f)), Math.max(1, (int) (src.getHeight() * f)), true);
                still = fastBlur(sm, 12);
                if (still != sm) sm.recycle();
            } else {
                still = src;
            }
        } catch (Throwable ignored) { }
    }

    private Bitmap decodeSampled(Uri uri, int maxDim) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            InputStream in = c.getContentResolver().openInputStream(uri);
            BitmapFactory.decodeStream(in, null, o);
            if (in != null) in.close();
            int sample = 1;
            while (Math.max(o.outWidth, o.outHeight) / sample > maxDim) sample *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            o2.inPreferredConfig = Bitmap.Config.ARGB_8888;
            in = c.getContentResolver().openInputStream(uri);
            Bitmap b = BitmapFactory.decodeStream(in, null, o2);
            if (in != null) in.close();
            return b;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Stack/triple box blur: fast enough on UI thread for a one-off. */
    public static Bitmap fastBlur(Bitmap sent, int radius) {
        if (radius < 1) return sent;
        Bitmap out = sent.copy(Bitmap.Config.ARGB_8888, true);
        if (out == null) return sent;
        int w = out.getWidth(), h = out.getHeight();
        int[] pix = new int[w * h];
        out.getPixels(pix, 0, w, 0, 0, w, h);
        int wm = w - 1, hm = h - 1, wh = w * h;
        int div = radius + radius + 1;
        int[] r = new int[wh], g = new int[wh], b = new int[wh], vmin = new int[Math.max(w, h)];
        int divsum = (div + 1) >> 1;
        divsum *= divsum;
        int[] dv = new int[256 * divsum];
        for (int i = 0; i < 256 * divsum; i++) dv[i] = i / divsum;
        int[][] stack = new int[div][3];
        int r1 = radius + 1;
        int yw = 0, yi = 0;
        for (int y = 0; y < h; y++) {
            int rinsum = 0, ginsum = 0, binsum = 0, routsum = 0, goutsum = 0, boutsum = 0, rsum = 0, gsum = 0, bsum = 0;
            for (int i = -radius; i <= radius; i++) {
                int p = pix[yi + Math.min(wm, Math.max(i, 0))];
                int[] sir = stack[i + radius];
                sir[0] = (p & 0xff0000) >> 16;
                sir[1] = (p & 0x00ff00) >> 8;
                sir[2] = (p & 0x0000ff);
                int rbs = r1 - Math.abs(i);
                rsum += sir[0] * rbs;
                gsum += sir[1] * rbs;
                bsum += sir[2] * rbs;
                if (i > 0) { rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]; }
                else { routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]; }
            }
            int stackpointer = radius;
            for (int x = 0; x < w; x++) {
                r[yi] = dv[rsum];
                g[yi] = dv[gsum];
                b[yi] = dv[bsum];
                rsum -= routsum;
                gsum -= goutsum;
                bsum -= boutsum;
                int stackstart = stackpointer - radius + div;
                int[] sir = stack[stackstart % div];
                routsum -= sir[0];
                goutsum -= sir[1];
                boutsum -= sir[2];
                if (y == 0) vmin[x] = Math.min(x + radius + 1, wm);
                int p = pix[yw + vmin[x]];
                sir[0] = (p & 0xff0000) >> 16;
                sir[1] = (p & 0x00ff00) >> 8;
                sir[2] = (p & 0x0000ff);
                rinsum += sir[0];
                ginsum += sir[1];
                binsum += sir[2];
                rsum += rinsum;
                gsum += ginsum;
                bsum += binsum;
                stackpointer = (stackpointer + 1) % div;
                sir = stack[stackpointer % div];
                routsum += sir[0];
                goutsum += sir[1];
                boutsum += sir[2];
                rinsum -= sir[0];
                ginsum -= sir[1];
                binsum -= sir[2];
                yi++;
            }
            yw += w;
        }
        for (int x = 0; x < w; x++) {
            int rinsum = 0, ginsum = 0, binsum = 0, routsum = 0, goutsum = 0, boutsum = 0, rsum = 0, gsum = 0, bsum = 0;
            int yp = -radius * w;
            for (int i = -radius; i <= radius; i++) {
                yi = Math.max(0, yp) + x;
                int[] sir = stack[i + radius];
                sir[0] = r[yi];
                sir[1] = g[yi];
                sir[2] = b[yi];
                int rbs = r1 - Math.abs(i);
                rsum += r[yi] * rbs;
                gsum += g[yi] * rbs;
                bsum += b[yi] * rbs;
                if (i > 0) { rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]; }
                else { routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]; }
                if (i < hm) yp += w;
            }
            yi = x;
            int stackpointer = radius;
            for (int y = 0; y < h; y++) {
                pix[yi] = 0xff000000 | (dv[rsum] << 16) | (dv[gsum] << 8) | dv[bsum];
                rsum -= routsum;
                gsum -= goutsum;
                bsum -= boutsum;
                int stackstart = stackpointer - radius + div;
                int[] sir = stack[stackstart % div];
                routsum -= sir[0];
                goutsum -= sir[1];
                boutsum -= sir[2];
                if (x == 0) vmin[y] = Math.min(y + r1, hm) * w;
                int p = x + vmin[y];
                sir[0] = r[p];
                sir[1] = g[p];
                sir[2] = b[p];
                rinsum += sir[0];
                ginsum += sir[1];
                binsum += sir[2];
                rsum += rinsum;
                gsum += ginsum;
                bsum += binsum;
                stackpointer = (stackpointer + 1) % div;
                sir = stack[stackpointer];
                routsum += sir[0];
                goutsum += sir[1];
                boutsum += sir[2];
                rinsum -= sir[0];
                ginsum -= sir[1];
                binsum -= sir[2];
                yi += w;
            }
        }
        out.setPixels(pix, 0, w, 0, 0, w, h);
        return out;
    }

    @Override public boolean onTouchEvent(MotionEvent e) { return false; }
}
