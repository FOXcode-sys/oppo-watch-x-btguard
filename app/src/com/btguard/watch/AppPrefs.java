package com.btguard.watch;

import android.content.Context;
import android.content.SharedPreferences;

final class AppPrefs {
    static final int DEFAULT_HOLD_SECONDS = 10;
    static final int MIN_HOLD_SECONDS = 1;
    static final int MAX_HOLD_SECONDS = 30;

    private static final String PREFS = "settings";
    private static final String KEY_HOLD_SECONDS = "hold_seconds";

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
}
