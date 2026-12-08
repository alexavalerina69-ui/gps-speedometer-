package ru.arena.speedo;

import java.io.DataInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Assorted utilities: formatting, network probes, time helpers. */
public final class U {
    private U() {}

    public static String fmt(float v, int decimals) {
        if (Float.isNaN(v) || Float.isInfinite(v)) return "--";
        return String.format(Locale.US, "%." + decimals + "f", v);
    }

    public static String fmt(double v, int decimals) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "--";
        return String.format(Locale.US, "%." + decimals + "f", v);
    }

    public static String fmtTime(long ms) {
        long s = ms / 1000;
        long h = s / 3600;
        long m = (s % 3600) / 60;
        long sec = s % 60;
        if (h > 0) return String.format(Locale.US, "%d:%02d:%02d", h, m, sec);
        return String.format(Locale.US, "%02d:%02d", m, sec);
    }

    public static String fmtClock(long ms) {
        return new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(ms));
    }

    public static String fmtDate(long ms) {
        return new SimpleDateFormat("dd.MM.yy HH:mm", Locale.US).format(new Date(ms));
    }

    public static String fmtN(float v, int decimals) {
        return String.format(Locale.US, "%." + decimals + "f", v);
    }

    public static String arrow(float deg) {
        String[] a = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
        int i = (int) Math.round(((deg % 360) + 360) % 360 / 45.0);
        return a[i % 8];
    }

    public static String card(float deg) {
        String[] a = {"С", "СВ", "В", "ЮВ", "Ю", "ЮЗ", "З", "СЗ"};
        int i = (int) Math.round(((deg % 360) + 360) % 360 / 45.0);
        return a[i % 8];
    }

    // ---------------------------------------------------------------- network
    public static final class PingResult {
        public int avgMs = -1;
        public int minMs = -1;
        public java.util.List<Float> samples = new java.util.ArrayList<Float>();
    }

    /** Small HTTP HEAD/GET probe used as an "internet speed measurement". */
    public static PingResult ping(String url) {
        PingResult r = new PingResult();
        long sum = 0;
        for (int i = 0; i < 4; i++) {
            long t0 = System.nanoTime();
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(2500);
                c.setReadTimeout(2500);
                c.setRequestProperty("Cache-Control", "no-cache");
                c.setUseCaches(false);
                c.getResponseCode();
                InputStream in = c.getInputStream();
                if (in != null) in.close();
            } catch (Throwable ignored) {
            } finally {
                long dt = (System.nanoTime() - t0) / 1000000L;
                if (c != null) c.disconnect();
                if (dt > 0 && dt < 2500) {
                    r.samples.add((float) dt);
                    sum += dt;
                }
            }
        }
        if (r.samples.size() > 0) {
            r.avgMs = (int) (sum / r.samples.size());
            int min = Integer.MAX_VALUE;
            for (float f : r.samples) if (f < min) min = (int) f;
            r.minMs = min;
        }
        return r;
    }

    /** Rough download throughput estimate in Mbit/s using a bounded time window. */
    public static float downloadMbps(String url, int maxMs) {
        long t0 = System.currentTimeMillis();
        HttpURLConnection c = null;
        long bytes = 0;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(3000);
            c.setReadTimeout(3000);
            c.setUseCaches(false);
            InputStream raw = c.getInputStream();
            DataInputStream in = new DataInputStream(raw);
            byte[] buf = new byte[16384];
            while (System.currentTimeMillis() - t0 < maxMs) {
                int n = in.read(buf);
                if (n < 0) break;
                bytes += n;
                if (bytes >= 32 * 1024 * 1024) break;
            }
            in.close();
        } catch (Throwable ignored) {
        } finally {
            if (c != null) c.disconnect();
        }
        long dt = Math.max(1, System.currentTimeMillis() - t0);
        return (bytes * 8f / 1000000f) / (dt / 1000f);
    }

    // ----------------------------------------------------------------- misc
    public static float clamp(float v, float lo, float hi) { return v < lo ? lo : (v > hi ? hi : v); }

    public static int dp(android.content.Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static String base64(byte[] b) {
        return android.util.Base64.encodeToString(b, android.util.Base64.NO_WRAP);
    }
}
