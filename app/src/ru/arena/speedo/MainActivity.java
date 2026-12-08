package ru.arena.speedo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** The speedometer screen: background layers + selected dial + overlays. */
public final class MainActivity extends Activity implements SpeedService.Callback, Dial.Host, InfoChip.Host {

    public static final int REQ_BG = 77;
    private static final int REQ_SETTINGS = 78;

    private Prefs prefs;
    private Store store;
    private SpeedService svc;
    private Theme th;

    private FrameLayout root;
    private Bg bg;
    private ImageView gifView;
    private VideoBg videoView;
    private View fxVeil;
    private android.graphics.drawable.GradientDrawable veilDrawable;
    private FrameLayout dialHost;
    private Dial dial;
    private TopBar topBar;
    private InfoChip info;
    private SourceSwitch srcSwitch;
    private SpeedService.Callback cb = this;
    private final Handler main = new Handler(Looper.getMainLooper());
    private float direction = 0;
    private String currentSourcePrefix = "";
    private boolean gpsPromptShown;
    public String pendingBgType = "image";
    private boolean askingBg = false;
    private Runnable anim;
    private float lastAppliedFxAmt = -1f;
    private int lastAppliedAccent = 0;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = Prefs.load(this);
        store = new Store(this);
        svc = new SpeedService(this, prefs, store);
        svc.setCallback(this);
        touchStatusBar();
        if (!prefs.seenBasePermissions) {
            startActivity(new Intent(this, IntroActivity.class));
            finish();
            return;
        }
        build();
        svc.setPrefs(prefs);
        svc.setInternetEnabled(prefs.internetOn);
        svc.start();
        maybeGpsPrompt();
    }

    private void touchStatusBar() {
        Window w = getWindow();
        w.setStatusBarColor(0xFF000000);
        w.setNavigationBarColor(0xFF000000);
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setStatusBarColor(0x00000000);
        w.setNavigationBarColor(0x00000000);
        if (Build.VERSION.SDK_INT >= 21) {
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }
    }

    // ------------------------------------------------------------------ ui build
    private void build() {
        th = new Theme(this, prefs, 0);
        root = new FrameLayout(this);
        root.setBackgroundColor(prefs.baseColor());

        // video layer (under Bg veil)
        videoView = new VideoBg(this);
        videoView.setVisibility(View.GONE);
        root.addView(videoView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        // dynamic background
        bg = new Bg(this);
        bg.setGifView(gifView);
        bg.configure(prefs);
        bg.setVideoView(videoView);
        root.addView(bg, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        // gif layer
        gifView = new ImageView(this);
        gifView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        gifView.setVisibility(View.GONE);
        FrameLayout.LayoutParams glp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);
        root.addView(gifView, glp);
        bg.setGifView(gifView);

        // speed-tint veil: sits above photo/GIF/video but below all UI
        fxVeil = new View(this);
        fxVeil.setBackgroundColor(0x00000000);
        root.addView(fxVeil, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        // dial
        dialHost = new FrameLayout(this);
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);
        root.addView(dialHost, dlp);

        // top bar
        topBar = new TopBar(this);
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, U.dp(this, 58));
        tlp.gravity = Gravity.TOP;
        tlp.topMargin = getStatusBarHeight();
        root.addView(topBar, tlp);
        topBar.setListener(new TopBar.Listener() {
            @Override public void onMenu() { SettingScreen.open(MainActivity.this); }
            @Override public void onInfo() { Help.gpsPrecisionDialog(MainActivity.this); }
        });

        // info chip
        info = new InfoChip(this);
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(U.dp(this, 300), U.dp(this, 30));
        ilp.gravity = Gravity.BOTTOM | Gravity.LEFT;
        ilp.leftMargin = U.dp(this, 16);
        ilp.bottomMargin = U.dp(this, 26);
        root.addView(info, ilp);

        // source switch
        srcSwitch = new SourceSwitch(this);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(U.dp(this, 46), U.dp(this, 92));
        slp.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
        slp.rightMargin = U.dp(this, 8);
        root.addView(srcSwitch, slp);

        setContentView(root);
        applyPrefs();
        startAnim();
    }

    private int getStatusBarHeight() {
        int res = getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (res > 0) return getResources().getDimensionPixelSize(res);
        return U.dp(this, 24);
    }

    private void startAnim() {
        anim = new Runnable() {
            @Override public void run() {
                if (dial != null) dial.tick();
                updateDirection();
                main.postDelayed(this, 40);
            }
        };
        main.post(anim);
    }

    /** Rebuilds theme, dial, background and overlay colors from the prefs. */
    public void applyPrefs() {
        if (root == null) return;
        prefs = Prefs.load(this);
        if (svc != null) svc.setPrefs(prefs);
        if ("net".equals(prefs.source) && !svc.internetEnabled()) {
            svc.setInternetEnabled(true);
            prefs.internetOn = true;
            prefs.save(this);
        }
        float kmh = svc == null ? 0 : svc.speedKmh();
        th = new Theme(this, prefs, kmh);
        buildBackground();
        buildDial();
        topBar.configure(th);
        info.configure(th, this);
        srcSwitch.configure(th, new SourceSwitch.Listener() {
            @Override public void onToggle() {
                boolean nowNet = !svc.internetEnabled();
                svc.setInternetEnabled(nowNet);
                prefs.internetOn = nowNet;
                prefs.save(MainActivity.this);
                svc.refreshPrefs();
                Help.toast(MainActivity.this, nowNet ? "Интернет-измерение включено" : "Только GPS");
                applyPrefs();
            }
            @Override public boolean isInternet() { return svc.internetEnabled(); }
        });
        if (!prefs.fxEnabled() && fxVeil != null) {
            fxVeil.setVisibility(View.GONE);
            fxVeil.setBackgroundColor(0x00000000);
        }
        if (svc != null) svc.refreshPrefs();
    }

    private void buildBackground() {
        // release previous
        bg.detach();
        gifView.setVisibility(View.GONE);
        videoView.setVisibility(View.GONE);
        // order: video, bg, gif, dial, bar...
        root.removeView(videoView);
        root.addView(videoView, 0);
        root.removeView(bg);
        root.addView(bg, 1);
        root.removeView(gifView);
        root.addView(gifView, 2);
        root.removeView(fxVeil);
        fxVeil = new View(this);
        fxVeil.setBackgroundColor(0x00000000);
        veilDrawable = null;
        root.addView(fxVeil, 3);
        root.removeView(dialHost);
        root.addView(dialHost, 4);
        root.bringChildToFront(topBar);
        root.bringChildToFront(info);
        root.bringChildToFront(srcSwitch);
        bg.configure(prefs);
        boolean media = "gif".equals(prefs.bgType) || "video".equals(prefs.bgType);
        bg.setPaused(media);
        fxVeil.setBackgroundColor(0x00000000);
        bg.setVideoView(videoView);
        bg.setGifView(gifView);
        String t = prefs.bgType;
        if (("image".equals(t) || "gif".equals(t) || "video".equals(t))
                && (prefs.bgPath == null || prefs.bgPath.length() == 0) && !askingBg) {
            // picked media type but no file yet: ask for one
            main.post(new Runnable() {
                @Override public void run() {
                    if (askingBg || prefs.bgPath != null && prefs.bgPath.length() > 0) return;
                    askingBg = true;
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    i.setType("image".equals(prefs.bgType) ? "image/*" : "video".equals(prefs.bgType) ? "video/*" : "image/*");
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    pendingBgType = prefs.bgType;
                    try {
                        startActivityForResult(Intent.createChooser(i, "Фон"), REQ_BG);
                    } catch (Exception e) { askingBg = false; }
                }
            });
        }
        if ("video".equals(t) && prefs.bgPath != null && prefs.bgPath.length() > 0) {
            videoView.setVisibility(View.VISIBLE);
            videoView.play(Uri.parse(prefs.bgPath));
        } else if ("gif".equals(t) && prefs.bgPath != null && prefs.bgPath.length() > 0) {
            try {
                setGif(prefs.bgPath);
                gifView.setVisibility(View.VISIBLE);
            } catch (Throwable ignored) { }
        }
    }

    private void setGif(String uri) {
        Uri u = Uri.parse(uri);
        try {
            if (Build.VERSION.SDK_INT >= 28) {
                gifView.setImageURI(u);
            } else {
                gifView.setImageDrawable(android.graphics.drawable.Drawable.createFromStream(
                        getContentResolver().openInputStream(u), "bg"));
            }
            android.graphics.drawable.Drawable d = gifView.getDrawable();
            if (d instanceof android.graphics.drawable.AnimatedImageDrawable) {
                ((android.graphics.drawable.AnimatedImageDrawable) d).setRepeatCount(
                        android.graphics.drawable.AnimatedImageDrawable.REPEAT_INFINITE);
                ((android.graphics.drawable.AnimatedImageDrawable) d).start();
            } else if (d instanceof android.graphics.drawable.Animatable) {
                ((android.graphics.drawable.Animatable) d).start();
            }
        } catch (Throwable ignored) { }
    }

    private void buildDial() {
        String want = prefs.dial;
        if (dial != null && want.equals(dial.id())) {
            dial.applyTheme(th);
            return;
        }
        dialHost.removeAllViews();
        dial = Registry.create(this, want);
        dial.bind(this);
        dial.applyTheme(th);
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);
        dlp.topMargin = U.dp(this, 64);
        dlp.bottomMargin = U.dp(this, 64);
        dialHost.addView(dial, dlp);
        topBar.setTitle(Registry.entry(want).title, "ARENA SPEEDO · " + Registry.entry(want).index + "/20");
        dial.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (dial.hideTopBar()) topBar.setVisibility(topBar.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            }
        });
    }

    public void refreshSource() {
        if (svc != null) svc.refreshPrefs();
    }

    public void resetTrip() {
        if (svc != null) {
            svc.resetTrip();
            if (dial != null) dial.resetAnimation();
        }
    }

    public void clearHistory() {
        if (store != null) store.clearAll();
    }

    // ------------------------------------------------------------------ service callbacks
    @Override public void onSpeedSample(float kmh, float accuracyM, double lat, double lon,
                                        long timeMs, String source, int satellites, float gpsHz) {
        if (th == null || bg == null) return;
        float display = prefs.units == 1 ? kmh * 0.621371f : kmh;
        // recolor on the fly
        if (prefs.fxEnabled()) {
            int fx = Fx.colorFor(prefs, kmh);
            float amt = Fx.amountFor(prefs, kmh);
            if (prefs.fxOnBg()) bg.setSpeedTint(fx, amt);
            else bg.setSpeedTint(fx, 0f);
            updateVeil(fx, amt);
            boolean accentMoved = Math.abs(amt - lastAppliedFxAmt) > 0.02f
                    || (prefs.fxOnArrow() && Math.abs(fx - lastAppliedAccent) > 0x000804);
            if (accentMoved) {
                lastAppliedFxAmt = amt;
                lastAppliedAccent = fx;
                th = new Theme(this, prefs, kmh);
                if (prefs.fxOnArrow() && dial != null) {
                    dial.applyTheme(th);
                    topBar.configure(th);
                }
            }
        }
        info.refresh();
    }

    /** A plain color/radial overlay: recolors photos, GIFs and videos without killing GPU layers. */
    private void updateVeil(int color, float amt) {
        if (fxVeil == null) return;
        boolean media = "gif".equals(prefs.bgType) || "video".equals(prefs.bgType)
                || "image".equals(prefs.bgType);
        if (!prefs.fxOnBg() || !media || amt <= 0.01f) {
            if (fxVeil.getVisibility() != View.GONE) {
                fxVeil.setBackgroundColor(0x00000000);
                fxVeil.setVisibility(View.GONE);
            }
            return;
        }
        if (veilDrawable == null) {
            veilDrawable = new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.BOTTOM_TOP,
                    new int[]{0x00000000, 0x00000000});
        }
        int alpha = (int) (150 * amt);
        veilDrawable.setColors(new int[]{Colors.withAlpha(color, alpha / 3), Colors.withAlpha(color, alpha)});
        if (fxVeil.getVisibility() != View.VISIBLE) fxVeil.setVisibility(View.VISIBLE);
        if (fxVeil.getBackground() != veilDrawable) fxVeil.setBackground(veilDrawable);
    }

    @Override public void onSourceChanged(String source) {
        if (topBar == null || th == null) return;
        if (!source.equals(currentSourcePrefix)) {
            currentSourcePrefix = source;
        }
    }

    @Override public void onGpsFix(boolean fixed) {
        if (!gpsPromptShown && !fixed && !Help.locationEnabled(this) && prefs.promptGpsEnhance) {
            gpsPromptShown = true;
            new AlertDialog.Builder(this)
                    .setTitle("Геолокация выключена")
                    .setMessage("GPS-спидометру нужна геолокация. Включить?")
                    .setPositiveButton("Включить", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) { Help.openLocationSettings(MainActivity.this); }
                    })
                    .setNegativeButton("Позже", null)
                    .show();
        }
    }

    private void maybeGpsPrompt() {
        boolean hasPerm = true;
        if (Build.VERSION.SDK_INT >= 23) {
            hasPerm = checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
                    == android.content.pm.PackageManager.PERMISSION_GRANTED
                    || checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)
                    == android.content.pm.PackageManager.PERMISSION_GRANTED;
        }
        if (!hasPerm) {
            if (!prefs.askedLocationPrompt) {
                prefs.askedLocationPrompt = true;
                prefs.save(this);
                askRuntimeLocationPermission();
            }
            return;
        }
        if (!Help.locationEnabled(this)) {
            main.postDelayed(new Runnable() {
                @Override public void run() { onGpsFix(false); }
            }, 4000);
        }
    }

    /** Asks the system dialog directly from the speedometer screen. */
    private void askRuntimeLocationPermission() {
        if (Build.VERSION.SDK_INT < 23) return;
        String[] perms = Build.VERSION.SDK_INT >= 31
                ? new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,
                               android.Manifest.permission.ACCESS_COARSE_LOCATION}
                : new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION};
        requestPermissions(perms, 71);
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        if (code == 71 && svc != null) {
            prefs.save(this);
            svc.restartProviders();
            if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                Help.toast(this, "Без GPS: скорость по интернету и датчикам");
            }
        }
    }

    private void updateDirection() {
        if (svc == null) return;
        try {
            // a light compass illusion: rotate slowly when moving (no magnetometer permission needed)
            float v = svc.speedKmh();
            if (v > 3) direction = (direction + 0.3f + v * 0.01f) % 360f;
        } catch (Exception ignored) { }
    }

    // ------------------------------------------------------------------ Dial.Host
    @Override public float speedKmh() {
        if (svc == null) return 0;
        return prefs.units == 1 ? svc.speedKmh() * 0.621371f : svc.speedKmh();
    }
    @Override public float maxKmh() { return prefs.units == 1 ? prefs.maxSpeed * 0.621371f : prefs.maxSpeed; }
    @Override public String unit() { return prefs.units == 1 ? "mph" : "км/ч"; }
    @Override public String sourceLabel() { return svc == null ? "GPS" : svc.sourceLabel(); }
    @Override public float accuracy() { return svc == null ? 0 : svc.accuracy(); }
    @Override public int satellites() { return svc == null ? 0 : svc.satellites(); }
    @Override public float gpsHz() { return svc == null ? 0 : svc.gpsHz(); }
    @Override public int ping() { return svc == null ? 0 : svc.pingMs(); }
    @Override public float mbps() { return svc == null ? -1 : svc.internetMbps(); }
    @Override public double tripKm() { return svc == null ? 0 : svc.tripKm(); }
    @Override public float maxSpeed() { return svc == null ? 0 : svc.maxSpeed(); }
    @Override public float avgSpeed() { return svc == null ? 0 : svc.avgSpeed(); }
    @Override public long sessionMillis() { return svc == null ? 0 : svc.sessionMillis(); }
    @Override public float direction() { return direction; }

    // ------------------------------------------------------------------ InfoChip.Host
    @Override public SpeedService svc() { return svc; }

    // ------------------------------------------------------------------ lifecycle
    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_BG && res == RESULT_OK && data != null && data.getData() != null) {
            askingBg = false;
            Uri u = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(u,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) { }
            prefs.bgType = pendingBgType;
            prefs.bgPath = u.toString();
            prefs.save(this);
            applyPrefs();
            Help.toast(this, "Фон установлен");
        } else if (req == REQ_BG) {
            askingBg = false;
            if (prefs.bgPath == null || prefs.bgPath.length() == 0) {
                // user cancelled: fall back to the gradient so the UI stays readable
                prefs.bgType = "gradient";
                prefs.save(this);
                applyPrefs();
            }
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (prefs == null) return;
        if (!prefs.seenBasePermissions) {
            startActivity(new Intent(this, IntroActivity.class));
            finish();
            return;
        }
        prefs = Prefs.load(this);
        if (svc != null) svc.setPrefs(prefs);
        applyPrefs();
    }

    @Override protected void onPause() {
        super.onPause();
        prefs.save(this);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        main.removeCallbacksAndMessages(null);
        if (svc != null) svc.stop();
        if (bg != null) bg.detach();
        if (videoView != null) videoView.shutdown();
        if (store != null) store.close();
    }

    @Override public void onBackPressed() {
        new AlertDialog.Builder(this)
                .setTitle("Выйти из спидометра?")
                .setMessage("Замер скорости будет остановлен.")
                .setPositiveButton("Выйти", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { finish(); }
                })
                .setNegativeButton("Остаться", null)
                .show();
    }
}
