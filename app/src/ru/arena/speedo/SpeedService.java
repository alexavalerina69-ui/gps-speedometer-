package ru.arena.speedo;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.GnssStatus;
import android.location.GpsStatus;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.List;

/**
 * Speed engine. Combines:
 *  - GPS / GNSS location (primary),
 *  - Android fused/provider fallbacks,
 *  - internet speed measurement: a small ping + download probe (works indoors w/o fix),
 *  - the device accelerometer to derive motion when GPS is unavailable.
 * Picks the best available source according to the user's preference.
 */
public final class SpeedService {

    public interface Callback {
        void onSpeedSample(float kmh, float accuracyM, double lat, double lon,
                           long timeMs, String source, int satellites, float gpsHz);
        void onSourceChanged(String source);
        void onGpsFix(boolean fixed);
    }

    public static final String SRC_GPS = "gps";
    public static final String SRC_NET = "net";
    public static final String SRC_SENSOR = "sensor";

    private final Context app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile Prefs prefs;
    private final Store store;

    // state
    private boolean started;
    private LocationManager lm;
    private long sessionId = -1;
    private Location lastLoc;
    private float accelSpeed;                 // m/s from accelerometer integration
    private long lastSensorTs;
    private float ax, ay, az;
    private float filtSpeed = 0f;
    private int satellites = 0;
    private float gpsHz = 0f;
    private long lastGpsTs = 0;
    private long lastNetLocTs = 0;
    private boolean lastLocGps = true;
    private volatile float gpsKmh = 0f;
    private volatile float netLocKmh = 0f;
    private int hzCount = 0;
    private long hzWindowStart = 0;
    private volatile float internetMbps = -1f;
    private volatile int pingMs = -1;
    private boolean netLoopRunning;
    private String source = SRC_GPS;
    private float curKmh = 0f;
    private float curAcc = 0f;
    private double curLat = Double.NaN, curLon = Double.NaN;
    private long curTime = 0;
    private int upCounter;
    private volatile List<Float> netRtts = new ArrayList<Float>();
    private long netProbeStarted = 0;
    private double tripKm = 0;
    private float maxSpeed = 0;
    private float speedSum = 0;
    private int speedSamples = 0;
    private long startedAt = 0;
    private Callback cb;
    private boolean wantCallbackTick = true;
    // public-mode: run internet probe only when asked
    private boolean internetEnabled = false;
    private float tickerPhase = 0f;

    public SpeedService(Context c, Prefs p, Store s) {
        this.app = c.getApplicationContext();
        this.prefs = p;
        this.store = s;
        this.lm = (LocationManager) app.getSystemService(Context.LOCATION_SERVICE);
    }

    public void setCallback(Callback c) { this.cb = c; }

    public void setPrefs(Prefs p) { this.prefs = p; }

    /** Re-register location providers after the user grants permission at runtime. */
    public void restartProviders() {
        try { lm.removeUpdates(locListener); } catch (Exception ignored) { }
        registerLocation();
        registerGnss();
        try { if (sensorManager == null) startAccel(); } catch (Exception ignored) { }
        }


    public boolean hasGpsPermission() {
        return app.checkPermission(Manifest.permission.ACCESS_FINE_LOCATION,
                android.os.Process.myPid(), android.os.Process.myUid())
                == PackageManager.PERMISSION_GRANTED;
    }

    public boolean hasNetworkPermission() {
        return app.checkPermission(Manifest.permission.ACCESS_NETWORK_STATE,
                android.os.Process.myPid(), android.os.Process.myUid())
                == PackageManager.PERMISSION_GRANTED;
    }

    // ---------------------------------------------------------------- public api
    public void start() {
        if (started) return;
        started = true;
        startedAt = System.currentTimeMillis();
        sessionId = store.beginSession();
        hzWindowStart = startedAt;
        registerLocation();
        registerGnss();
        startAccel();
        startTicker();
        if (internetEnabled) startNetLoop();
        publish(true);
    }

    public void stop() {
        if (!started) return;
        started = false;
        try { lm.removeUpdates(locListener); } catch (Exception ignored) { }
        try {
            if (sensorManager != null) sensorManager.unregisterListener(accelListener);
        } catch (Exception ignored) { }
        main.removeCallbacks(tick);
        if (sessionId > 0) {
            store.endSession(sessionId, (float) (tripKm / 1000.0),
                    maxSpeed, speedSamples > 0 ? speedSum / speedSamples : 0,
                    SRC_GPS.equals(source) ? 0 : 1, startedAt);
        }
        sessionId = -1;
    }

    /** Resets the trip counters; a fresh session is opened. */
    public void resetTrip() {
        tripKm = 0;
        maxSpeed = 0;
        speedSum = 0;
        speedSamples = 0;
        startedAt = System.currentTimeMillis();
        if (sessionId > 0) {
            store.endSession(sessionId, 0, 0, 0, 0, startedAt);
        }
        sessionId = store.beginSession();
    }

    public void setInternetEnabled(boolean on) {
        internetEnabled = on;
        if (on && started) startNetLoop();
    }

    public boolean internetEnabled() { return internetEnabled; }

    public void refreshPrefs() {
        // called after the user changes source preference: re-decide immediately
        decideSource(true);
    }

    public float speedKmh() { return curKmh; }
    public float accuracy() { return curAcc; }
    public double lat() { return curLat; }
    public double lon() { return curLon; }
    public long time() { return curTime; }
    public int satellites() { return satellites; }
    public float gpsHz() { return gpsHz; }
    public int pingMs() { return pingMs; }
    public float internetMbps() { return internetMbps; }
    public String source() { return source; }
    public String sourceLabel() {
        if (SRC_GPS.equals(source)) return lastLocGps ? "GPS" : "СЕТЬ";
        if (SRC_NET.equals(source)) return "ИНТЕРНЕТ";
        return "ДАТЧИК";
    }

    public double tripKm() { return tripKm / 1000.0; }
    public float maxSpeed() { return maxSpeed; }
    public float avgSpeed() { return speedSamples > 0 ? speedSum / speedSamples : 0; }
    public long sessionMillis() { return startedAt == 0 ? 0 : System.currentTimeMillis() - startedAt; }
    public long sessionId() { return sessionId; }

    /** Target speed in the user's chosen unit. */
    public float displaySpeed() {
        return prefs.units == 1 ? curKmh * 0.621371f : curKmh;
    }

    public String unit() { return prefs.units == 1 ? "mph" : "км/ч"; }

    public float maxDisplay() {
        return prefs.units == 1 ? prefs.maxSpeed * 0.621371f : prefs.maxSpeed;
    }

    // --------------------------------------------------------------- listeners
    private final LocationListener locListener = new LocationListener() {
        @Override public void onLocationChanged(Location l) { onLoc(l); }
        @Override public void onStatusChanged(String p, int s, Bundle b) { }
        @Override public void onProviderEnabled(String p) { }
        @Override public void onProviderDisabled(String p) { }
    };

    private void registerLocation() {
        if (!hasGpsPermission()) return;
        boolean ok = false;
        try {
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 250, 0f, locListener, Looper.getMainLooper());
            ok = true;
        } catch (Exception ignored) { }
        if (!ok) {
            try {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 500, 0f, locListener, Looper.getMainLooper());
            } catch (Exception ignored) { }
        }
        // some devices expose a fused/gnss provider (gps sometimes disabled while these work)
        try {
            for (String p : lm.getProviders(true)) {
                if (LocationManager.GPS_PROVIDER.equals(p) || LocationManager.NETWORK_PROVIDER.equals(p)) continue;
                if (p == null || p.contains("passive")) continue;
                lm.requestLocationUpdates(p, 500, 0f, locListener, Looper.getMainLooper());
            }
        } catch (Exception ignored) { }
    }

    private Object gnssCallback; // GnssStatus.Callback or GpsStatus.Listener, kept to unregister
    private LocationListener nmea; // unused placeholder (kept for clarity)

    private void registerGnss() {
        if (!hasGpsPermission()) return;
        try {
            if (Build.VERSION.SDK_INT >= 24) {
                GnssStatus.Callback c = new GnssStatus.Callback() {
                    @Override public void onSatelliteStatusChanged(GnssStatus status) {
                        int used = 0;
                        for (int i = 0; i < status.getSatelliteCount(); i++) if (status.usedInFix(i)) used++;
                        satellites = used;
                    }
                };
                gnssCallback = c;
                lm.registerGnssStatusCallback(c, main);
            } else {
                GpsStatus.Listener l = new GpsStatus.Listener() {
                    @Override public void onGpsStatusChanged(int event) {
                        if (event == GpsStatus.GPS_EVENT_SATELLITE_STATUS) {
                            try {
                                GpsStatus st = lm.getGpsStatus(null);
                                if (st != null) {
                                    int used = 0;
                                    for (android.location.GpsSatellite s : st.getSatellites()) if (s.usedInFix()) used++;
                                    satellites = used;
                                }
                            } catch (Exception ignored) { }
                        }
                    }
                };
                gnssCallback = l;
                lm.addGpsStatusListener(l);
            }
        } catch (Exception ignored) { }
    }

    // ------------------------------------------------------------- accelerometer
    private android.hardware.SensorManager sensorManager;
    private android.hardware.SensorEventListener accelListener;
    private long accelStartup;

    private void startAccel() {
        try {
            sensorManager = (android.hardware.SensorManager) app.getSystemService(Context.SENSOR_SERVICE);
            if (sensorManager == null) return;
            android.hardware.Sensor acc = sensorManager.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER);
            if (acc == null) acc = sensorManager.getDefaultSensor(android.hardware.Sensor.TYPE_LINEAR_ACCELERATION);
            if (acc == null) return;
            final boolean linear = acc.getType() == android.hardware.Sensor.TYPE_LINEAR_ACCELERATION;
            accelListener = new android.hardware.SensorEventListener() {
                @Override public void onSensorChanged(android.hardware.SensorEvent e) {
                    long now = System.currentTimeMillis();
                    if (lastSensorTs == 0) { lastSensorTs = now; return; }
                    float dt = Math.min(0.25f, Math.max(0.005f, (now - lastSensorTs) / 1000f));
                    lastSensorTs = now;
                    if (now - accelStartup < 1200) { accelStartup = now; return; }
                    float x = e.values[0], y = e.values[1], z = e.values[2];
                    if (!linear) {
                        // remove gravity with a slow low-pass filter
                        ax = ax * 0.82f + x * 0.18f;
                        ay = ay * 0.82f + y * 0.18f;
                        az = az * 0.82f + z * 0.18f;
                        x = x - ax; y = y - ay; z = z - az;
                    }
                    float horiz = (float) Math.sqrt(x * x + y * y);
                    // only integrate motion that looks like real travel (damped, deadzoned)
                    float a = horiz - 0.35f;
                    if (a < 0) a = 0;
                    accelSpeed = Math.max(0, accelSpeed + a * dt * 0.6f);
                    accelSpeed *= (float) Math.pow(0.985, dt * 60.0);
                }
                @Override public void onAccuracyChanged(android.hardware.Sensor s, int a) { }
            };
            accelStartup = System.currentTimeMillis();
            lastSensorTs = 0;
            sensorManager.registerListener(accelListener, acc, android.hardware.SensorManager.SENSOR_DELAY_GAME);
        } catch (Exception ignored) { }
    }

    // ----------------------------------------------------------------- ticker
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!started) return;
            decideSource(false);
            if (internetEnabled) startNetLoop();
            publish(false);
            main.postDelayed(this, 120);
        }
    };

    private void startTicker() {
        main.removeCallbacks(tick);
        main.post(tick);
    }

    private void decideSource(boolean force) {
        if (!"auto".equals(prefs.source)) {
            String want = prefs.source;
            boolean gpsFlowing = lastGpsTs > 0 && System.currentTimeMillis() - lastGpsTs < 15000;
            if (want.equals(SRC_GPS) && !hasGpsPermission()) want = SRC_NET;
            else if (want.equals(SRC_GPS) && !gpsFlowing) want = SRC_NET;
            if (!want.equals(source)) setSource(want, force);
            return;
        }
        long now = System.currentTimeMillis();
        boolean gpsFresh = lastGpsTs > 0 && now - lastGpsTs < 6000;
        boolean netFresh = lastNetLocTs > 0 && now - lastNetLocTs < 15000;
        String best;
        if (gpsFresh) best = SRC_GPS;
        else if (internetEnabled || netFresh) best = SRC_NET;
        else if (hasGpsPermission()) best = SRC_GPS;
        else best = SRC_SENSOR;
        if (!best.equals(source)) setSource(best, force);
    }

    private void setSource(String s, boolean force) {
        source = s;
        if (cb != null && (force || true)) cb.onSourceChanged(s);
        // speeds don't translate between sources: restart the counter softly
        filtSpeed = 0;
    }

    private boolean netRttsAvailable() {
        return !netRtts.isEmpty() && System.currentTimeMillis() - netProbeStarted < 20000;
    }

    // ------------------------------------------------------------------- GPS in
    private void onLoc(Location l) {
        if (l == null) return;
        long now = System.currentTimeMillis();
        hzCount++;
        if (now - hzWindowStart > 3000) {
            gpsHz = (hzCount * 1000f) / Math.max(1, now - hzWindowStart);
            hzCount = 0;
            hzWindowStart = now;
        }
        boolean isGps = true;
        try { isGps = LocationManager.GPS_PROVIDER.equals(l.getProvider()); } catch (Exception ignored) { }
        lastLocGps = isGps;
        if (isGps) lastGpsTs = now; else lastNetLocTs = now;
        float mps = l.hasSpeed() ? l.getSpeed() : -1f;
        if (mps < 0 && lastLoc != null) {
            float d = lastLoc.distanceTo(l);
            long dt = Math.max(1, l.getTime() - lastLoc.getTime());
            mps = d / (dt / 1000f);
        }
        if (store != null && sessionId > 0) {
            store.addPoint(sessionId, l, Math.max(0, mps) * 3.6f, 0);
        }
        if (lastLoc != null) {
            float d = lastLoc.distanceTo(l);
            if (d > 1f && d < 500f) tripKm += d;
        }
        lastLoc = l;
        if (mps < 0) mps = 0;
        float kmh = mps * 3.6f;
        if (!isGps) kmh = Math.max(0, kmh);          // network fixes are coarser
        if (isGps) gpsKmh = kmh; else netLocKmh = kmh;
        curAcc = l.hasAccuracy() ? l.getAccuracy() : 0;
        curLat = l.getLatitude();
        curLon = l.getLongitude();
        curTime = l.getTime();
        if (cb != null) cb.onGpsFix(true);
    }

    private void updateFilt(float kmh) {
        if (prefs.smooth) {
            float k = (source.equals(SRC_NET) || source.equals(SRC_SENSOR)) ? 0.35f : 0.5f;
            filtSpeed = filtSpeed + (kmh - filtSpeed) * k;
            curKmh = filtSpeed;
        } else {
            curKmh = kmh;
        }
        if (curKmh < 1.2f) curKmh = 0f; // deadzone kills GPS jitter
        if (curKmh > maxSpeed) maxSpeed = curKmh;
        speedSum += curKmh; speedSamples++;
    }

    private void publish(boolean force) {
        if (!started) return;
        long now = System.currentTimeMillis();
        float target;
        if (SRC_GPS.equals(source)) {
            target = (lastGpsTs > 0 && now - lastGpsTs < 3000) ? gpsKmh : 0f;
        } else if (SRC_NET.equals(source)) {
            if (lastNetLocTs > 0 && now - lastNetLocTs < 12000) {
                // network positioning (Wi-Fi/cell) gives a real, if coarse, speed
                target = netLocKmh;
            } else {
                target = pingDerivedKmh();
            }
        } else {
            target = accelSpeed * 3.6f;
        }
        updateFilt(target);
        if (cb != null) {
            cb.onSpeedSample(curKmh, curAcc, curLat, curLon, curTime, source, satellites, gpsHz);
        }
    }

    /** Fallback when there is no fix at all: derive a small value from live ping jitter. */
    private float pingDerivedKmh() {
        java.util.List<Float> r = netRtts;
        if (r == null || r.isEmpty()) return 0f;
        long now = System.currentTimeMillis();
        if (now - netProbeStarted > 15000) return 0f;   // stable link -> standing still
        float sum = 0;
        for (float f : r) sum += f;
        float avg = sum / r.size();
        float spread = 0;
        for (float f : r) spread += Math.abs(f - avg);
        spread /= r.size();
        return Math.min(60f, spread * 2.2f);
    }

    // ------------------------------------------------------------- net probing
    private Thread netThread;

    private void startNetLoop() {
        if (!internetEnabled || netLoopRunning) return;
        if (!hasNetworkPermission()) return;
        netLoopRunning = true;
        netProbeStarted = System.currentTimeMillis();
        netThread = new Thread(new Runnable() {
            @Override public void run() {
                try {
                    U.PingResult ping = U.ping("https://connectivitycheck.gstatic.com/generate_204");
                    pingMs = ping.avgMs;
                    List<Float> copy = new ArrayList<Float>(ping.samples);
                    netRtts = copy;
                    netProbeStarted = System.currentTimeMillis();
                    internetMbps = U.downloadMbps("https://speed.hetzner.de/1MB.bin", 1500);
                } catch (Throwable t) {
                    try {
                        internetMbps = U.downloadMbps("https://proof.ovh.net/files/1Mb.dat", 1500);
                    } catch (Throwable ignored) { }
                } finally {
                    netLoopRunning = false;
                }
            }
        }, "net-probe");
        netThread.setDaemon(true);
        netThread.start();
    }
}
