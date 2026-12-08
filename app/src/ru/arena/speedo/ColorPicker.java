package ru.arena.speedo;

import android.app.Activity;

/** Convenience entry point for the HSV color picker. */
public final class ColorPicker {
    private ColorPicker() {}

    public interface Cb { void onColor(int color); }

    public static void pick(Activity a, int current, final Cb cb) {
        ColorPickerDialog.show(a, current, new ColorPickerDialog.Cb() {
            @Override public void onColor(int color) { cb.onColor(color); }
        });
    }
}
