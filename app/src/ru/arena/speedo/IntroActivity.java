package ru.arena.speedo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** First launch: friendly explanation + permission requests required for the app to work. */
public final class IntroActivity extends Activity {

    private static final int REQ = 91;
    private final List<String> missing = new ArrayList<String>();
    private Prefs prefs;
    private TextView permStatus;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = Prefs.load(this);
        Window w = getWindow();
        w.setStatusBarColor(0xFF07090F);
        w.setNavigationBarColor(0xFF07090F);
        if (Build.VERSION.SDK_INT >= 21) {
            w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        }
        buildUi();
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF07090F, 0xFF10182A, 0xFF07090F}));

        ImageView logo = new ImageView(this);
        logo.setImageResource(getResources().getIdentifier("logo", "drawable", getPackageName()));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(120), dp(120));
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        lp.topMargin = dp(54);
        root.addView(logo, lp);

        ScrollView sc = new ScrollView(this);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);
        slp.topMargin = dp(180);
        root.addView(sc, slp);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(28), dp(8), dp(28), dp(40));
        sc.addView(col);

        TextView title = new TextView(this);
        title.setText("ARENA SPEEDO");
        title.setTextSize(30);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-light", 0));
        title.setTextColor(0xFFFFFFFF);
        title.setGravity(Gravity.CENTER);
        title.setLetterSpacing(0.18f);
        col.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Спидометр на GPS и интернете");
        sub.setTextSize(14);
        sub.setTextColor(0xFF8FA3BF);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(2), 0, dp(22));
        col.addView(sub);

        // 20 UI teaser
        TextView teaser = new TextView(this);
        teaser.setText("20 интерфейсов · фон фото/GIF/видео · живая кастомизация цвета · скорость меняет краски");
        teaser.setTextSize(13);
        teaser.setTextColor(0xFFB9C6DA);
        teaser.setGravity(Gravity.CENTER);
        teaser.setPadding(0, 0, 0, dp(24));
        col.addView(teaser);

        addPermRow(col, "📍", "Геолокация", "Скорость по GPS. Обязательно для спидометра.");
        addPermRow(col, "🌐", "Интернет", "Измерение скорости связи и определение положения в сети.");
        addPermRow(col, "📱", "Датчики", "Акселерометр подстрахует, если GPS нет.");

        permStatus = new TextView(this);
        permStatus.setTextSize(12.5f);
        permStatus.setPadding(0, dp(10), 0, dp(16));
        col.addView(permStatus);

        Button go = new Button(this);
        go.setText("Разрешить и поехали →");
        go.setAllCaps(false);
        go.setTextSize(16);
        go.setTextColor(0xFF05121A);
        go.setBackground(tint(0xFF22E3FF));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        gp.bottomMargin = dp(10);
        col.addView(go, gp);
        go.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { requestAll(); }
        });

        Button skip = new Button(this);
        skip.setText("Пропустить (спидометр без GPS)");
        skip.setAllCaps(false);
        skip.setTextSize(13);
        skip.setTextColor(0xFF8FA3BF);
        skip.setBackgroundColor(0x00000000);
        col.addView(skip);
        skip.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { goMain(); }
        });

        setContentView(root);
        updateStatus();
    }

    private TextView addPermRow(LinearLayout col, String icon, String name, String desc) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(9), 0, dp(9));
        TextView ic = new TextView(this);
        ic.setText(icon);
        ic.setTextSize(22);
        ic.setPadding(0, 0, dp(14), 0);
        row.addView(ic);
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        TextView n = new TextView(this);
        n.setText(name);
        n.setTextColor(0xFFFFFFFF);
        n.setTextSize(15);
        TextView d = new TextView(this);
        d.setText(desc);
        d.setTextColor(0xFF7F92AC);
        d.setTextSize(12);
        tx.addView(n);
        tx.addView(d);
        row.addView(tx);
        col.addView(row);
        return ic;
    }

    private void updateStatus() {
        if (permStatus == null) return;
        if (hasGps()) {
            permStatus.setText("✔ Доступ к геолокации выдан — спидометр готов.");
            permStatus.setTextColor(0xFF3BE38F);
        } else {
            permStatus.setText("⚠ Без геолокации скорость будет считаться по интернету/датчикам.");
            permStatus.setTextColor(0xFFFFB020);
        }
    }

    private boolean hasGps() {
        if (Build.VERSION.SDK_INT < 23) return true;
        return checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestAll() {
        if (Build.VERSION.SDK_INT < 23) { goMain(); return; }
        missing.clear();
        String[] wanted = new String[]{
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.ACCESS_COARSE_LOCATION,
                android.Manifest.permission.ACCESS_NETWORK_STATE,
                android.Manifest.permission.INTERNET,
        };
        for (String w : wanted) {
            if (checkSelfPermission(w) != PackageManager.PERMISSION_GRANTED) missing.add(w);
        }
        if (missing.isEmpty()) { askBackgroundLocation(); return; }
        requestPermissions(missing.toArray(new String[0]), REQ);
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (code != REQ) return;
        boolean fine = checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarse = checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (!fine && !coarse) {
            new AlertDialog.Builder(this)
                    .setTitle("Геолокация не разрешена")
                    .setMessage("Спидометр умеет работать от интернета и датчиков, но точность будет ниже. " +
                            "Можно включить GPS позже в настройках Android.")
                    .setPositiveButton("Продолжить", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) { goMain(); }
                    })
                    .setNegativeButton("Включить", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) { goAppSettings(); }
                    })
                    .show();
            return;
        }
        askBackgroundLocation();
    }

    private void askBackgroundLocation() {
        if (Build.VERSION.SDK_INT >= 29 && hasGps()
                && checkSelfPermission(android.Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            new AlertDialog.Builder(this)
                    .setTitle("Скорость в фоне (по желанию)")
                    .setMessage("Разрешить геолокацию «всегда»? Это не обязательно: спидометр работает и при открытом экране.")
                    .setPositiveButton("Разрешить", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            requestPermissions(new String[]{android.Manifest.permission.ACCESS_BACKGROUND_LOCATION}, 92);
                            goMain();
                        }
                    })
                    .setNegativeButton("Не сейчас", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) { goMain(); }
                    })
                    .show();
        } else {
            goMain();
        }
    }

    private void goAppSettings() {
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Exception ignored) { goMain(); }
    }

    private void goMain() {
        prefs.seenBasePermissions = true;
        prefs.promptGpsEnhance = false;
        prefs.save(this);
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    @Override protected void onResume() {
        super.onResume();
        updateStatus();
    }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private GradientDrawable tint(int color) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{color, 0xFF8A5CFF});
        g.setCornerRadius(dp(26));
        return g;
    }
}
