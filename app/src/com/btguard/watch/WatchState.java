package com.btguard.watch;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

/**
 * Remembers the hidden app which has been temporarily un-hidden and launched.
 * The accessibility service uses this to re-hide it after the user leaves it.
 */
final class WatchState {
    private static final String PREFS = "watch_state";
    private static final String KEY_ACTIVE = "active_package";
    private static final String KEY_SEEN = "target_seen";
    private static final String KEY_TIME = "launch_time";

    private static boolean loaded;
    private static String activePackage;
    private static boolean targetSeen;
    private static long launchTime;

    private WatchState() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static void ensureLoaded(Context context) {
        if (loaded) {
            return;
        }
        SharedPreferences prefs = prefs(context);
        activePackage = prefs.getString(KEY_ACTIVE, null);
        targetSeen = prefs.getBoolean(KEY_SEEN, false);
        launchTime = prefs.getLong(KEY_TIME, 0L);
        loaded = true;
    }

    static synchronized void beginLaunch(Context context, String pkg) {
        ensureLoaded(context);
        activePackage = pkg;
        targetSeen = false;
        launchTime = SystemClock.elapsedRealtime();
        save(context);
    }

    static synchronized void markSeen(Context context) {
        ensureLoaded(context);
        if (activePackage == null) {
            return;
        }
        targetSeen = true;
        save(context);
    }

    static synchronized String getActive(Context context) {
        ensureLoaded(context);
        return activePackage;
    }

    static synchronized boolean isSeen(Context context) {
        ensureLoaded(context);
        return targetSeen;
    }

    static synchronized long getLaunchTime(Context context) {
        ensureLoaded(context);
        return launchTime;
    }

    static synchronized void clear(Context context) {
        ensureLoaded(context);
        if (activePackage == null && !targetSeen && launchTime == 0L) {
            return;
        }
        activePackage = null;
        targetSeen = false;
        launchTime = 0L;
        prefs(context).edit()
                .remove(KEY_ACTIVE)
                .remove(KEY_SEEN)
                .remove(KEY_TIME)
                .commit();
    }

    private static void save(Context context) {
        prefs(context).edit()
                .putString(KEY_ACTIVE, activePackage)
                .putBoolean(KEY_SEEN, targetSeen)
                .putLong(KEY_TIME, launchTime)
                .commit();
    }
}
