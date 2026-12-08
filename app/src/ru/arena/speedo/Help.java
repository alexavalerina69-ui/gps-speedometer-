package ru.arena.speedo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.Html;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Small reusable dialogs: GPS help / high-accuracy prompt. */
public final class Help {
    private Help() {}

    public static boolean locationEnabled(Context c) {
        try {
            LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
            return lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
                    || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        } catch (Exception e) {
            return true;
        }
    }

    public static void openLocationSettings(Context c) {
        try {
            c.startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception ignored) { }
    }

    /** Offer the standard Android "high accuracy" page + our own precision settings. */
    public static void gpsPrecisionDialog(final Activity a) {
        final Prefs prefs = Prefs.load(a);
        final boolean gpsOn = locationEnabled(a);
        final String[] items = new String[]{
                (gpsOn ? "● Геолокация Android: включена" : "○ Геолокация Android: выключена — открыть настройки"),
                "Настройки точности в приложении (HP-GPS)",
                "Источник скорости: " + sourceLabel(prefs.source),
                "Единицы: " + (prefs.units == 1 ? "миль/ч" : "км/ч"),
        };
        new AlertDialog.Builder(a)
                .setTitle("Точность GPS")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        if (which == 0) {
                            if (gpsOn) toast(a, "Геолокация уже включена");
                            else openLocationSettings(a);
                        } else if (which == 1) {
                            SettingScreen.mode(a, SettingScreen.MODE_ACCURACY);
                        } else if (which == 2) {
                            cycleSource(a, prefs);
                        } else {
                            prefs.units = prefs.units == 1 ? 0 : 1;
                            prefs.save(a);
                            toast(a, "Единицы: " + (prefs.units == 1 ? "миль/ч" : "км/ч"));
                        }
                    }
                })
                .setNegativeButton("Закрыть", null)
                .show();
    }

    private static String sourceLabel(String s) {
        if ("gps".equals(s)) return "только GPS";
        if ("net".equals(s)) return "интернет";
        if ("sensor".equals(s)) return "датчик";
        return "авто (GPS + интернет + датчик)";
    }

    private static void cycleSource(Activity a, Prefs p) {
        if ("auto".equals(p.source)) p.source = "gps";
        else if ("gps".equals(p.source)) p.source = "net";
        else p.source = "auto";
        p.save(a);
        toast(a, "Источник: " + sourceLabel(p.source));
        if (a instanceof MainActivity) ((MainActivity) a).applyPrefs();
    }

    public static void toast(Context c, String s) {
        Toast.makeText(c, s, Toast.LENGTH_SHORT).show();
    }

    /** Simple scrollable text dialog. */
    public static void text(Activity a, String title, String body) {
        TextView tv = new TextView(a);
        tv.setText(body);
        tv.setTextSize(14);
        tv.setLineSpacing(4, 1);
        tv.setPadding(36, 24, 36, 24);
        tv.setTextColor(0xFFCCD7E6);
        ScrollHolder holder = new ScrollHolder(a, tv);
        new AlertDialog.Builder(a)
                .setTitle(title)
                .setView(holder.view)
                .setPositiveButton("Ок", null)
                .show();
    }

    private static final class ScrollHolder {
        final android.widget.ScrollView view;
        ScrollHolder(Context c, View inner) {
            view = new android.widget.ScrollView(c);
            view.addView(inner);
        }
    }
}
