package com.btguard.watch;

import android.content.Context;
import android.content.SharedPreferences;

final class AppPrefs {
    static final int DEFAULT_HOLD_SECONDS = 10;
    static final int MIN_HOLD_SECONDS = 1;
    static final int MAX_HOLD_SECONDS = 30;

    static final int DEFAULT_UI_SCALE_PERCENT = 100;
    static final int MIN_UI_SCALE_PERCENT = 80;
    static final int MAX_UI_SCALE_PERCENT = 120;
    static final int UI_SCALE_STEP = 5;

    private static final String PREFS = "settings";
    private static final String KEY_HOLD_SECONDS = "hold_seconds";
    private static final String KEY_UI_SCALE_PERCENT = "ui_scale_percent";

    private AppPrefs() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static int getHoldSeconds(Context context) {
        return clamp(prefs(context).getInt(KEY_HOLD_SECONDS, DEFAULT_HOLD_SECONDS));
    }

    static void setHoldSeconds(Context context, int seconds) {
        prefs(context).edit().putInt(KEY_HOLD_SECONDS, clamp(seconds)).commit();
    }

    static int clamp(int seconds) {
        return Math.max(MIN_HOLD_SECONDS, Math.min(MAX_HOLD_SECONDS, seconds));
    }

    static int getUiScalePercent(Context context) {
        return clampUiScale(prefs(context).getInt(KEY_UI_SCALE_PERCENT, DEFAULT_UI_SCALE_PERCENT));
    }

    static void setUiScalePercent(Context context, int percent) {
        prefs(context).edit().putInt(KEY_UI_SCALE_PERCENT, clampUiScale(percent)).commit();
    }

    static int clampUiScale(int percent) {
        return Math.max(MIN_UI_SCALE_PERCENT, Math.min(MAX_UI_SCALE_PERCENT, percent));
    }
}
