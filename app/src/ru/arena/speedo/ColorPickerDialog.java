package ru.arena.speedo;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** DIY HSV color picker with live preview and manual hex entry. */
public final class ColorPickerDialog extends Dialog {

    public interface Cb { void onColor(int color); }

    private final Activity act;
    private float hue;
    private float sat = 1f;
    private float val = 1f;
    private final int preset;
    private final Cb cb;

    private SatValView sv;
    private HueView hueBar;
    private View preview;
    private EditText hex;
    private boolean hexUpdating;

    private ColorPickerDialog(Activity a, int start, Cb cb) {
        super(a, android.R.style.Theme_DeviceDefault_NoActionBar);
        this.act = a;
        this.preset = start;
        this.cb = cb;
        float[] hsv = new float[3];
        android.graphics.Color.colorToHSV(start, hsv);
        hue = hsv[0]; sat = hsv[1]; val = hsv[2];
        if (sat < 0.15f && val > 0.15f) sat = 1f;
        if (val < 0.15f) val = 1f;
        build();
    }

    public static void show(Activity a, int start, Cb cb) {
        new ColorPickerDialog(a, start, cb).show();
    }

    private int dp(float v) { return Math.round(v * act.getResources().getDisplayMetrics().density); }

    private void build() {
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(0xFF0A0D14);
        col.setPadding(dp(18), dp(16), dp(18), dp(20));

        LinearLayout head = new LinearLayout(act);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = new TextView(act);
        t.setText("Цвет");
        t.setTextSize(20);
        t.setTextColor(0xFFFFFFFF);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        head.addView(t, tp);
        preview = new View(act);
        GradientDrawable pg = new GradientDrawable();
        pg.setCornerRadius(dp(10));
        pg.setStroke(dp(2), 0x55FFFFFF);
        preview.setBackground(pg);
        head.addView(preview, new LinearLayout.LayoutParams(dp(46), dp(46)));
        col.addView(head);

        sv = new SatValView(act);
        LinearLayout.LayoutParams svp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(210));
        svp.topMargin = dp(14);
        col.addView(sv, svp);

        LinearLayout mid = new LinearLayout(act);
        mid.setOrientation(LinearLayout.HORIZONTAL);
        mid.setGravity(Gravity.CENTER_VERTICAL);
        mid.setPadding(0, dp(12), 0, dp(4));
        TextView h = new TextView(act);
        h.setText("#");
        h.setTextColor(0xFF8FA3BF);
        h.setTextSize(16);
        mid.addView(h);
        hex = new EditText(act);
        hex.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        hex.setTextColor(0xFFFFFFFF);
        hex.setTextSize(16);
        hex.setSingleLine(true);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        hex.setMinWidth(dp(90));
        mid.addView(hex, hp);
        col.addView(mid);

        hueBar = new HueView(act);
        col.addView(hueBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(26)));

        LinearLayout presets = gridPresets();
        col.addView(presets);

        LinearLayout buttons = new LinearLayout(act);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.END);
        buttons.setPadding(0, dp(10), 0, 0);
        TextView cancel = new TextView(act);
        cancel.setText("Отмена");
        cancel.setTextColor(0xFF8FA3BF);
        cancel.setTextSize(15);
        cancel.setPadding(dp(14), dp(10), dp(14), dp(10));
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { dismiss(); }
        });
        TextView ok = new TextView(act);
        ok.setText("Готово");
        ok.setTextColor(0xFF22E3FF);
        ok.setTextSize(15);
        ok.setPadding(dp(14), dp(10), dp(6), dp(10));
        ok.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                cb.onColor(current());
                dismiss();
            }
        });
        buttons.addView(cancel);
        buttons.addView(ok);
        col.addView(buttons);

        hex.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                if (hexUpdating) return;
                String v = s.toString().trim();
                if (v.length() != 6) return;
                try {
                    int col = 0xFF000000 | Integer.parseInt(v, 16);
                    float[] hsv = new float[3];
                    android.graphics.Color.colorToHSV(col, hsv);
                    hue = hsv[0]; sat = hsv[1]; val = hsv[2];
                    sync(false);
                } catch (Exception ignored) { }
            }
        });
        setContentView(col);
        Window w = getWindow();
        if (w != null) {
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
        }
        sync(true);
    }

    private LinearLayout gridPresets() {
        int[] palette = {
            0xFFFFFFFF, 0xFF000000, 0xFF22E3FF, 0xFF8A5CFF, 0xFFFF2E63, 0xFFFFC400,
            0xFF3BE38F, 0xFF00E676, 0xFF38A8FF, 0xFFFF7A59, 0xFFFF3D9A, 0xFF4FD1C5
        };
        LinearLayout wrap = new LinearLayout(act);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(0, dp(12), 0, 0);
        LinearLayout row = null;
        for (int i = 0; i < palette.length; i++) {
            if (i % 6 == 0) {
                row = new LinearLayout(act);
                row.setOrientation(LinearLayout.HORIZONTAL);
                wrap.addView(row);
            }
            final int col = palette[i];
            View sw = new View(act);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(col);
            g.setStroke(dp(1), 0x33FFFFFF);
            sw.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(30), 1f);
            lp.leftMargin = dp(3);
            lp.rightMargin = dp(3);
            lp.topMargin = dp(3);
            lp.bottomMargin = dp(3);
            sw.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    float[] hsv = new float[3];
                    android.graphics.Color.colorToHSV(col, hsv);
                    hue = hsv[0]; sat = hsv[1]; val = hsv[2];
                    if (sat < 0.1f && val > 0.9f) sat = 0f;
                    sync(true);
                }
            });
            row.addView(sw, lp);
        }
        return wrap;
    }

    private int current() {
        int c = android.graphics.Color.HSVToColor(new float[]{hue, sat, val});
        return 0xFF000000 | c;
    }

    private void sync(boolean updateHex) {
        preview.getBackground().setColorFilter(current(), android.graphics.PorterDuff.Mode.SRC_IN);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(10));
        g.setColor(current());
        g.setStroke(dp(2), 0x55FFFFFF);
        preview.setBackground(g);
        if (updateHex) {
            hexUpdating = true;
            hex.setText(String.format("%06X", current() & 0xFFFFFF));
            hexUpdating = false;
        }
        sv.invalidate();
        hueBar.invalidate();
    }

    // ------------------------------------------------------------- inner views
    private final class SatValView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        SatValView(android.content.Context c) { super(c); }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            int hueCol = android.graphics.Color.HSVToColor(new float[]{hue, 1f, 1f});
            p.setShader(new android.graphics.LinearGradient(0, 0, w, 0, 0xFFFFFFFF, hueCol,
                    android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            p.setShader(new android.graphics.LinearGradient(0, 0, 0, h, 0x00000000, 0xFF000000,
                    android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);
            float x = sat * w, y = (1f - val) * h;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(2));
            p.setColor(0xFFFFFFFF);
            c.drawCircle(x, y, dp(9), p);
            p.setColor(0x88000000);
            c.drawCircle(x, y, dp(11), p);
            r.set(0, 0, w, h);
            p.setColor(0x33FFFFFF);
            p.setStrokeWidth(dp(1));
            c.drawRoundRect(r, dp(12), dp(12), p);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) {
                sat = U.clamp(e.getX() / getWidth(), 0f, 1f);
                val = U.clamp(1f - e.getY() / getHeight(), 0f, 1f);
                sync(true);
                return true;
            }
            return super.onTouchEvent(e);
        }
    }

    private final class HueView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        HueView(android.content.Context c) { super(c); }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            int[] cols = new int[7];
            for (int i = 0; i < 7; i++) cols[i] = android.graphics.Color.HSVToColor(new float[]{i * 60f % 360, 1f, 1f});
            p.setShader(new android.graphics.LinearGradient(0, 0, w, 0, cols, null,
                    android.graphics.Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(0, 0, w, h), dp(13), dp(13), p);
            p.setShader(null);
            float x = (hue / 360f) * w;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(3));
            p.setColor(0xFFFFFFFF);
            c.drawCircle(x, h / 2f, dp(10), p);
            p.setColor(0x66000000);
            c.drawCircle(x, h / 2f, dp(13), p);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) {
                hue = U.clamp(e.getX() / getWidth(), 0f, 0.999f) * 360f;
                sync(true);
                return true;
            }
            return super.onTouchEvent(e);
        }
    }
}
