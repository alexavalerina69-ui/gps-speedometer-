package ru.arena.speedo;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Space;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * The demo-style settings menu with a live preview of every interface,
 * opened from the "три точки" button.
 */
public final class SettingScreen {

    public static final int MODE_ALL = 0;
    public static final int MODE_ACCURACY = 1;

    private final Activity act;
    private final Prefs prefs;
    private final Theme th;
    private final int mode;
    private Dialog dialog;
    private LinearLayout previewHost;
    private TextView previewTitle;
    private ViewGroup cardsGrid;

    private SettingScreen(Activity a, int mode) {
        this.act = a;
        this.prefs = Prefs.load(a);
        this.th = Theme.staticTheme(a, prefs);
        this.mode = mode;
    }

    public static void open(Activity a) { new SettingScreen(a, MODE_ALL).show(); }

    public static void mode(Activity a, int m) { new SettingScreen(a, m).show(); }

    private float u() { return act.getResources().getDisplayMetrics().density; }
    private int dp(float v) { return Math.round(v * u()); }

    // ------------------------------------------------------------------ chrome
    private void show() {
        FrameLayout root = new FrameLayout(act);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF0A0D14, 0xFF05060A}));

        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);

        // header row
        LinearLayout head = new LinearLayout(act);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setPadding(dp(18), dp(14), dp(14), dp(8));
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView ttl = new TextView(act);
        ttl.setText(mode == MODE_ACCURACY ? "Точность GPS" : "Настройки");
        ttl.setTextSize(22);
        ttl.setTextColor(0xFFFFFFFF);
        ttl.setTypeface(Typeface.create("sans-serif-medium", 0));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ttl.setMaxLines(1);
        head.addView(ttl, tlp);
        TextView close = new TextView(act);
        close.setText("✕");
        close.setTextSize(20);
        close.setTextColor(0xFF8FA3BF);
        close.setPadding(dp(14), dp(6), dp(10), dp(6));
        close.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { dialog.dismiss(); }
        });
        head.addView(close);
        col.addView(head);

        ScrollView sc = new ScrollView(act);
        col.addView(sc, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout body = new LinearLayout(act);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), 0, dp(16), dp(28));
        sc.addView(body);

        if (mode == MODE_ALL) {
            buildPreviews(body);
            buildBackgrounds(body);
            buildColors(body);
            buildFx(body);
            buildDial(body);
            buildMeasure(body);
            buildData(body);
            buildAbout(body);
        } else {
            buildAccuracy(body);
        }

        root.addView(col);
        dialog = new Dialog(act, android.R.style.Theme_DeviceDefault_NoActionBar);
        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            w.setBackgroundDrawable(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{0xFF0A0D14, 0xFF05060A}));
            w.setStatusBarColor(0xFF0A0D14);
            w.setNavigationBarColor(0xFF05060A);
        }
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface d) {
                prefs.save(act);
                if (act instanceof MainActivity) ((MainActivity) act).applyPrefs();
            }
        });
        dialog.show();
        if (w != null) w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    // ------------------------------------------------------------------ widgets
    private LinearLayout section(String title, String subtitle) {
        LinearLayout s = new LinearLayout(act);
        s.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(22);
        s.setLayoutParams(lp);
        TextView t = new TextView(act);
        t.setText(title);
        t.setTextSize(13);
        t.setTextColor(0xFF5E7694);
        t.setTypeface(Typeface.create("sans-serif-medium", 0));
        t.setLetterSpacing(0.12f);
        s.addView(t);
        if (subtitle != null) {
            TextView sd = new TextView(act);
            sd.setText(subtitle);
            sd.setTextSize(11.5f);
            sd.setTextColor(0xFF465972);
            sd.setPadding(0, dp(2), 0, dp(8));
            s.addView(sd);
        } else {
            s.addView(new Space(act), new LinearLayout.LayoutParams(1, dp(8)));
        }
        return s;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(act);
        c.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF10151F);
        g.setCornerRadius(dp(16));
        g.setStroke(dp(1), 0x1AFFFFFF);
        c.setBackground(g);
        c.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        c.setLayoutParams(lp);
        return c;
    }

    private Button pill(String text) {
        Button b = new Button(act);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(13.5f);
        b.setTextColor(0xFFE7EEF8);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF1A2230);
        g.setCornerRadius(dp(18));
        g.setStroke(dp(1), 0x22FFFFFF);
        b.setBackground(g);
        b.setPadding(dp(14), 0, dp(14), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
        lp.rightMargin = dp(8);
        lp.topMargin = dp(4);
        lp.bottomMargin = dp(4);
        b.setLayoutParams(lp);
        return b;
    }

    private HorizontalScrollView pills(Button[] buttons) {
        HorizontalScrollView h = new HorizontalScrollView(act);
        h.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (Button b : buttons) row.addView(b);
        h.addView(row);
        return h;
    }

    private void mark(Button[] buttons, int selected) {
        for (int i = 0; i < buttons.length; i++) {
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(18));
            if (i == selected) {
                g.setColor(0xFF22E3FF);
                g.setStroke(dp(1), 0xFF22E3FF);
                buttons[i].setTextColor(0xFF04121A);
            } else {
                g.setColor(0xFF1A2230);
                g.setStroke(dp(1), 0x22FFFFFF);
                buttons[i].setTextColor(0xFFE7EEF8);
            }
            buttons[i].setBackground(g);
        }
    }

    private TextView rowLabel(String text, String value) {
        TextView t = new TextView(act);
        t.setText(text + (value != null ? "  ·  " + value : ""));
        t.setTextSize(13.5f);
        t.setTextColor(0xFFC6D3E4);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    // ------------------------------------------------------------------ previews
    private void buildPreviews(LinearLayout body) {
        final List<Registry.Entry> list = Registry.list();
        LinearLayout s = section("ИНТЕРФЕЙС · " + list.size() + " ШТУК", "Нажмите на макет, чтобы выбрать. Ниже — живые предпросмотры.");
        body.addView(s);

        previewTitle = new TextView(act);
        previewTitle.setTextSize(16);
        previewTitle.setTextColor(0xFFFFFFFF);
        previewTitle.setPadding(0, 0, 0, dp(8));
        s.addView(previewTitle);

        LinearLayout grid = new LinearLayout(act);
        grid.setOrientation(LinearLayout.VERTICAL);
        cardsGrid = grid;
        s.addView(grid);

        int cols = 2;
        LinearLayout row = null;
        for (int i = 0; i < list.size(); i++) {
            if (i % cols == 0) {
                row = new LinearLayout(act);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                grid.addView(row, rlp);
            }
            final Registry.Entry e = list.get(i);
            View card = previewCard(e);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i % cols == 0) clp.rightMargin = dp(4);
            else clp.leftMargin = dp(4);
            clp.bottomMargin = dp(8);
            row.addView(card, clp);
        }

        previewHost = new LinearLayout(act);
        s.addView(previewHost);
        refreshPreview(false);
    }

    private View previewCard(final Registry.Entry e) {
        FrameLayout card = new FrameLayout(act);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF10151F);
        g.setCornerRadius(dp(14));
        card.setBackground(g);
        LinearLayout inner = new LinearLayout(act);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(8), dp(8), dp(8), dp(8));
        card.addView(inner);

        Thumb thumb = new Thumb(act, e.id);
        thumb.setTheme(th);
        android.widget.FrameLayout thumbHolder = new android.widget.FrameLayout(act);
        thumbHolder.addView(thumb, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        inner.addView(thumbHolder, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(62)));
        TextView name = new TextView(act);
        name.setText(e.index + ". " + e.title);
        name.setTextSize(11.5f);
        name.setTextColor(0xFFD5E0EE);
        name.setMaxLines(1);
        name.setPadding(dp(4), dp(6), 0, 0);
        inner.addView(name);
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { select(e); }
        });
        card.setTag(e.id);
        selectStyle(card, e.id.equals(prefs.dial));
        return card;
    }

    private void selectStyle(View card, boolean on) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(14));
        if (on) {
            g.setColor(0xFF0E2A33);
            g.setStroke(dp(2), 0xFF22E3FF);
        } else {
            g.setColor(0xFF10151F);
            g.setStroke(dp(1), 0x14FFFFFF);
        }
        card.setBackground(g);
    }

    private void select(Registry.Entry e) {
        prefs.dial = e.id;
        prefs.save(act);
        updateCardStyles();
        refreshPreview(true);
        if (act instanceof MainActivity) ((MainActivity) act).applyPrefs();
    }

    private void updateCardStyles() {
        if (cardsGrid == null) return;
        for (int i = 0; i < cardsGrid.getChildCount(); i++) {
            View row = cardsGrid.getChildAt(i);
            if (!(row instanceof ViewGroup)) continue;
            ViewGroup rg = (ViewGroup) row;
            for (int j = 0; j < rg.getChildCount(); j++) {
                View card = rg.getChildAt(j);
                Object tag = card.getTag();
                if (tag instanceof String) selectStyle(card, tag.equals(prefs.dial));
            }
        }
    }

    private void refreshPreview(boolean keepScroll) {
        if (previewHost == null) return;
        previewHost.removeAllViews();
        Registry.Entry cur = Registry.entry(prefs.dial);
        if (previewTitle != null) previewTitle.setText("Живое превью: " + cur.index + ". " + cur.title
                + " — нажмите на превью, чтобы посмотреть ещё раз");
        // full-width live preview of the current interface
        FrameLayout box = new FrameLayout(act);
        final GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF0B0F16, 0xFF10182A});
        g.setCornerRadius(dp(16));
        box.setBackground(g);
        Dial d = Registry.create(act, prefs.dial);
        PreviewHost host = new PreviewHost(prefs);
        d.bind(host);
        d.applyTheme(th);
        d.setClickable(true);
        d.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { refreshPreview(true); }
        });
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220));
        lp.topMargin = dp(4);
        lp.bottomMargin = dp(4);
        box.addView(d, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        previewHost.addView(box, lp);
        startDialTicker(d, host);
        if (keepScroll) Help.toast(act, "Интерфейс выбран");
    }

    private void startDialTicker(final Dial d, final PreviewHost h) {
        final android.os.Handler hn = new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable r = new Runnable() {
            @Override public void run() {
                if (d.getParent() == null || !d.isAttachedToWindow()) {
                    hn.removeCallbacks(this);
                    return;
                }
                h.advance();
                d.tick();
                hn.postDelayed(this, 40);
            }
        };
        if (d.isAttachedToWindow()) hn.post(r);
        d.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { hn.removeCallbacks(r); hn.post(r); }
            @Override public void onViewDetachedFromWindow(View v) { hn.removeCallbacks(r); }
        });
    }

    /** Fake speed sweep for the preview animations. */
    private static final class PreviewHost implements Dial.Host {
        private final Prefs p;
        private float t;
        private float dir = 1;
        private float speed = 12;
        PreviewHost(Prefs p) { this.p = p; }
        void advance() {
            if (speed >= 170) dir = -1;
            if (speed <= 8) dir = 1;
            speed += dir * 1.7f;
        }
        public float speedKmh() { return speed * (p.fxFull / 120f); }
        public float maxKmh() { return p.maxSpeed; }
        public String unit() { return p.units == 1 ? "mph" : "км/ч"; }
        public String sourceLabel() { return "GPS"; }
        public float accuracy() { return 4; }
        public int satellites() { return 9; }
        public float gpsHz() { return 1.0f; }
        public int ping() { return 42; }
        public float mbps() { return 24.5f; }
        public double tripKm() { return 3.74; }
        public float maxSpeed() { return 143; }
        public float avgSpeed() { return 48; }
        public long sessionMillis() { return t > 0 ? 125000 : 0; }
        public float direction() { return 78; }
    }

    // ------------------------------------------------------------------ background
    private void buildBackgrounds(LinearLayout body) {
        body.addView(section("ФОН", "Картинка, GIF или видео любого формата — из галереи или файлов."));
        final Button[] b = {
                pill("Градиент"), pill("Цвет"), pill("Картинка"), pill("GIF"), pill("Видео"), pill("Без фона")
        };
        final String[] ids = {"gradient", "color", "image", "gif", "video", "none"};
        for (int i = 0; i < b.length; i++) {
            final String id = ids[i];
            b[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if ("image".equals(id) || "gif".equals(id) || "video".equals(id)) {
                        pickBg(id);
                    } else {
                        prefs.bgType = id;
                        prefs.save(act);
                        mark(b, indexOf(ids, id));
                        if (act instanceof MainActivity) ((MainActivity) act).applyPrefs();
                    }
                }
            });
        }
        mark(b, indexOf(ids, prefs.bgType));
        body.addView(pills(b));

        LinearLayout c = card();
        final Switch blur = new Switch(act);
        blur.setText("Размытие фона (для читаемости)");
        blur.setTextColor(0xFFC6D3E4);
        blur.setTextSize(13.5f);
        blur.setChecked(prefs.blur);
        blur.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton bv, boolean v) {
                prefs.blur = v;
                prefs.save(act);
                if (act instanceof MainActivity) ((MainActivity) act).applyPrefs();
            }
        });
        c.addView(blur);
        TextView hint = new TextView(act);
        hint.setText("Медиа-фон затемняется автоматически, чтобы цифры читались. Поддерживаются PNG, JPG, WEBP, GIF, MP4, WEBM и др.");
        hint.setTextSize(11.5f);
        hint.setTextColor(0xFF5E7694);
        hint.setPadding(0, dp(6), 0, 0);
        c.addView(hint);
        body.addView(c);

        // background colors
        LinearLayout colCard = card();
        colCard.addView(rowLabel("Цвет фона", Prefs.colorToHex(prefs.baseColor())));
        final Button[] bgPresets = {
                pill("Ночь"), pill("Сталь"), pill("Вино"), pill("Лес"), pill("Закат"), pill("Бумага"), pill("Уголь")
        };
        final int[] presetCols = {0xFF07090F, 0xFF1A2433, 0xFF2A0F18, 0xFF0A2018, 0xFF2B1226, 0xFFF2EFE8, 0xFF000000};
        final String[] preset2 = {"#141B2A", "#24354A", "#4A1625", "#123528", "#3A1A32", "#E3DED2", "#141414"};
        for (int i = 0; i < bgPresets.length; i++) {
            final int col = presetCols[i];
            final String c2 = preset2[i];
            bgPresets[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    prefs.bgColor = Prefs.colorToHex(col);
                    prefs.bgColor2 = c2;
                    prefs.save(act);
                    if (act instanceof MainActivity) ((MainActivity) act).applyPrefs();
                }
            });
        }
        colCard.addView(pills(bgPresets));
        final Button exact = pill("Задать цвет фона вручную");
        exact.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ColorPicker.pick(act, prefs.baseColor(), new ColorPicker.Cb() {
                    @Override public void onColor(int color) {
                        prefs.bgColor = Prefs.colorToHex(color);
                        prefs.save(act);
                        if (act instanceof MainActivity) ((MainActivity) act).applyPrefs();
                    }
                });
            }
        });
        colCard.addView(exact);
        body.addView(colCard);
    }

    private void pickBg(final String type) {
        String mime = "image".equals(type) ? "image/*" : "video".equals(type) ? "video/*" : "image/*";
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.setType(mime);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        if (act instanceof MainActivity) {
            ((MainActivity) act).pendingBgType = type;
        }
        try {
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            act.startActivityForResult(Intent.createChooser(i, "Выберите файл фона"), MainActivity.REQ_BG);
        } catch (Exception e) {
            Help.toast(act, "Не нашлось приложения для выбора файлов");
        }
    }

    private static int indexOf(String[] a, String v) {
        for (int i = 0; i < a.length; i++) if (a[i].equals(v)) return i;
        return 0;
    }

    // ------------------------------------------------------------------ colors
    private void buildColors(LinearLayout body) {
        body.addView(section("ЦВЕТ ИНТЕРФЕЙСА", "Основной и вторичный акцент: кнопки, шкалы, свечение."));
        LinearLayout c = card();
        c.addView(rowLabel("Основной цвет", Prefs.colorToHex(th.accent)));
        Button pick = pill("Выбрать цвет");
        pick.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ColorPicker.pick(act, prefs.uiColor, new ColorPicker.Cb() {
                    @Override public void onColor(int color) {
                        prefs.uiColor = color;
                        prefs.save(act);
                        if (act instanceof MainActivity) ((MainActivity) act).applyPrefs();
                    }
                });
            }
        });
        c.addView(pick);
        c.addView(rowLabel("Вторичный цвет", Prefs.colorToHex(th.accent2)));
        Button pick2 = pill("Выбрать вторичный");
        pick2.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ColorPicker.pick(act, prefs.uiColor2, new ColorPicker.Cb() {
                    @Override public void onColor(int color) {
                        prefs.uiColor2 = color;
                        prefs.save(act);
                        if (act instanceof MainActivity) ((MainActivity) act).applyPrefs();
                    }
                });
            }
        });
        c.addView(pick2);

        final Button[] schemes = {
                pill("Неон"), pill("Кибер"), pill("Лава"), pill("Лёд"), pill("Мята"), pill("Закат"), pill("Магма"), pill("Океан")
        };
        final String[][] cols = {
                {"#22E3FF", "#8A5CFF"}, {"#FF00C8", "#00FFC8"}, {"#FF5A1F", "#FFD400"},
                {"#7FD8FF", "#3D6BFF"}, {"#38FFB0", "#14C8FF"}, {"#FF7A59", "#C94FFF"},
                {"#FF2E63", "#FF9E00"}, {"#4FD1C5", "#3182CE"}
        };
        for (int i = 0; i < schemes.length; i++) {
            final String a1 = cols[i][0], a2 = cols[i][1];
            schemes[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    prefs.uiColor = Prefs.parseColor(a1, 0xFF22E3FF);
                    prefs.uiColor2 = Prefs.parseColor(a2, 0xFF8A5CFF);
                    prefs.save(act);
                    if (act instanceof MainActivity) ((MainActivity) act).applyPrefs();
                    Help.toast(act, "Схема применена");
                }
            });
        }
        c.addView(pills(schemes));
        final Switch glow = new Switch(act);
        glow.setText("Неоновое свечение интерфейса");
        glow.setTextSize(13.5f);
        glow.setTextColor(0xFFC6D3E4);
        glow.setChecked(prefs.glow);
        glow.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton bv, boolean v) {
                prefs.glow = v;
                prefs.save(act);
                if (act instanceof MainActivity) ((MainActivity) act).applyPrefs();
            }
        });
        c.addView(glow);
        body.addView(c);
    }

    // ------------------------------------------------------------------ fx
    private void buildFx(LinearLayout body) {
        body.addView(section("ЖИВАЯ КРАСКА ОТ СКОРОСТИ", "Чем быстрее едешь — тем сильнее перекрашивается фон или стрелка."));
        LinearLayout c = card();
        final Button[] modes = {pill("Выкл"), pill("Стрелка"), pill("Фон"), pill("Всё вместе")};
        final String[] ids = {"off", "arrow", "bg", "both"};
        for (int i = 0; i < modes.length; i++) {
            final String id = ids[i];
            modes[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    prefs.fxMode = id;
                    prefs.save(act);
                    mark(modes, indexOf(ids, id));
                    if (act instanceof MainActivity) ((MainActivity) act).applyPrefs();
                }
            });
        }
        mark(modes, indexOf(ids, prefs.fxMode));
        c.addView(modes2pills(modes));
        c.addView(rowLabel("Оттенок", Fx.label(prefs.fxPalette)));
        final Button[] pals = {pill("Радуга"), pill("Огонь"), pill("Лёд"), pill("Токсик"), pill("Кэнди")};
        final String[] pids = {"rgb", "heat", "ice", "toxic", "candy"};
        for (int i = 0; i < pals.length; i++) {
            final String id = pids[i];
            pals[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    prefs.fxPalette = id;
                    prefs.save(act);
                    mark(pals, indexOf(pids, id));
                    if (act instanceof MainActivity) ((MainActivity) act).applyPrefs();
                }
            });
        }
        mark(pals, indexOf(pids, prefs.fxPalette));
        c.addView(pills(pals));

        final TextView s1v = rowLabel("Старт перекраски", prefs.fxThreshold + " км/ч");
        SeekBar s1 = new SeekBar(act);
        s1.setMax(200);
        s1.setProgress(Math.min(200, prefs.fxThreshold));
        s1.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int v, boolean from) {
                prefs.fxThreshold = Math.max(1, Math.min(v, prefs.fxFull - 5));
                s1v.setText("Старт перекраски  ·  " + prefs.fxThreshold + " км/ч");
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { }
            @Override public void onStopTrackingTouch(SeekBar sb) {
                prefs.save(act);
                if (act instanceof MainActivity) ((MainActivity) act).applyPrefs();
            }
        });
        c.addView(s1v);
        c.addView(s1);

        final TextView s2v = rowLabel("Полная перекраска", prefs.fxFull + " км/ч");
        SeekBar s2 = new SeekBar(act);
        s2.setMax(350);
        s2.setProgress(Math.min(350, prefs.fxFull));
        s2.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int v, boolean from) {
                prefs.fxFull = Math.max(prefs.fxThreshold + 5, v);
                s2v.setText("Полная перекраска  ·  " + prefs.fxFull + " км/ч");
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { }
            @Override public void onStopTrackingTouch(SeekBar sb) {
                prefs.save(act);
                if (act instanceof MainActivity) ((MainActivity) act).applyPrefs();
            }
        });
        c.addView(s2v);
        c.addView(s2);
        body.addView(c);
    }

    private HorizontalScrollView modes2pills(Button[] buttons) {
        return pills(buttons);
    }

    // ------------------------------------------------------------------ dial scale
    private void buildDial(LinearLayout body) {
        body.addView(section("ШКАЛА", "Максимум шкалы для всех интерфейсов."));
        LinearLayout c = card();
        final TextView v = rowLabel("Максимум шкалы", prefs.maxSpeed + " км/ч");
        SeekBar sb = new SeekBar(act);
        sb.setMax(360 - 40);
        sb.setProgress(prefs.maxSpeed - 40);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int prog, boolean from) {
                prefs.maxSpeed = 40 + prog;
                v.setText("Максимум шкалы  ·  " + prefs.maxSpeed + " км/ч");
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) {
                prefs.save(act);
                if (act instanceof MainActivity) ((MainActivity) act).applyPrefs();
                refreshPreview(false);
            }
        });
        c.addView(v);
        c.addView(sb);
        body.addView(c);
    }

    // ------------------------------------------------------------------ measurement
    private void buildMeasure(LinearLayout body) {
        body.addView(section("ИЗМЕРЕНИЕ", "Источник скорости и единицы."));
        LinearLayout c = card();
        c.addView(rowLabel("Источник", null));
        final Button[] b = {pill("Авто"), pill("GPS"), pill("Интернет")};
        final String[] ids = {"auto", "gps", "net"};
        for (int i = 0; i < b.length; i++) {
            final String id = ids[i];
            b[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    prefs.source = id;
                    prefs.save(act);
                    mark(b, indexOf(ids, id));
                    if (act instanceof MainActivity) ((MainActivity) act).refreshSource();
                }
            });
        }
        mark(b, indexOf(ids, prefs.source));
        c.addView(pills(b));
        c.addView(rowLabel("Единицы", null));
        final Button[] un = {pill("км/ч"), pill("миль/ч")};
        final String[] uids = {"0", "1"};
        for (int i = 0; i < un.length; i++) {
            final int val = i;
            un[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    prefs.units = val;
                    prefs.save(act);
                    mark(un, val);
                    if (act instanceof MainActivity) ((MainActivity) act).applyPrefs();
                }
            });
        }
        mark(un, prefs.units);
        c.addView(pills(un));
        final Switch sm = new Switch(act);
        sm.setText("Сглаживание скачков GPS");
        sm.setTextSize(13.5f);
        sm.setTextColor(0xFFC6D3E4);
        sm.setChecked(prefs.smooth);
        sm.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton bv, boolean v) {
                prefs.smooth = v;
                prefs.save(act);
                if (act instanceof MainActivity) ((MainActivity) act).applyPrefs();
            }
        });
        c.addView(sm);
        body.addView(c);
    }

    // ------------------------------------------------------------------ data
    private void buildData(LinearLayout body) {
        body.addView(section("ДАННЫЕ", "Сброс поездки и очистка истории."));
        LinearLayout c = card();
        Button sReset = pill("Сбросить поездку");
        sReset.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (act instanceof MainActivity) ((MainActivity) act).resetTrip();
                Help.toast(act, "Поездка сброшена");
            }
        });
        Button sClear = pill("Очистить историю");
        sClear.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(act)
                        .setTitle("Очистить историю?")
                        .setMessage("Будут удалены все сохранённые поездки и точки трека.")
                        .setPositiveButton("Удалить", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                if (act instanceof MainActivity) ((MainActivity) act).clearHistory();
                                Help.toast(act, "История очищена");
                            }
                        })
                        .setNegativeButton("Отмена", null)
                        .show();
            }
        });
        c.addView(sReset);
        c.addView(sClear);
        body.addView(c);
    }

    // ------------------------------------------------------------------ about
    private void buildAbout(LinearLayout body) {
        body.addView(section("О ПРИЛОЖЕНИИ", null));
        LinearLayout c = card();
        TextView t = new TextView(act);
        t.setText("ARENA SPEEDO 1.0\n20 интерфейсов · GPS + интернет + датчики\n" +
                "Фон: картинка/GIF/видео, кастомизация цвета и живая перекраска от скорости.");
        t.setTextSize(12);
        t.setTextColor(0xFF7F92AC);
        t.setLineSpacing(4, 1f);
        c.addView(t);
        Button guide = pill("Как работает точность GPS");
        guide.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Help.text(act, "Точность GPS", "• Включите геолокацию Android и режим «Высокая точность».\n" +
                        "• HP-GPS: спидометр запрашивает обновления до 4 раз в секунду.\n" +
                        "• Спутники: чем больше, тем стабильнее скорость. Смотрите счётчик на экране.\n" +
                        "• В помещении GPS нет — приложение автоматически перейдёт на интернет-измерение " +
                        "или акселерометр.\n" +
                        "• Медиа-фон не влияет на точность, но может снижать плавность на слабых устройствах.");
            }
        });
        c.addView(guide);
        body.addView(c);
    }

    // ------------------------------------------------------------------ accuracy mode
    private void buildAccuracy(LinearLayout body) {
        body.addView(section("ТОЧНОСТЬ", "Быстрые настройки, влияющие на замер скорости."));
        LinearLayout c = card();
        boolean gpsOn = Help.locationEnabled(act);
        TextView t = new TextView(act);
        t.setText(gpsOn ? "● Геолокация Android включена" : "○ Геолокация Android выключена");
        t.setTextColor(gpsOn ? 0xFF3BE38F : 0xFFFFB020);
        t.setTextSize(14);
        c.addView(t);
        Button open = pill("Открыть настройки геолокации");
        open.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Help.openLocationSettings(act); }
        });
        c.addView(open);
        body.addView(c);

        LinearLayout hc = card();
        TextView h = new TextView(act);
        h.setText("HP-GPS (высокая частота)\nЗапрос позиции до ~4 Гц с фильтрацией скачков и мёртвой зоной ниже 1.2 км/ч. " +
                "Сглаживание можно отключить в разделе «Измерение».");
        h.setTextSize(12);
        h.setTextColor(0xFF7F92AC);
        h.setLineSpacing(3, 1f);
        hc.addView(h);
        body.addView(hc);
    }
}
