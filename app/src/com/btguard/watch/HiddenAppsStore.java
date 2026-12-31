package com.btguard.watch;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

final class HiddenAppsStore {
    private static final String PREFS = "hidden_apps";
    private static final String KEY_PACKAGES = "packages";
    private static final String LABEL_PREFIX = "label:";
    private static final String COMPONENT_PREFIX = "launch:";

    private HiddenAppsStore() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static synchronized Set<String> getHidden(Context context) {
        Set<String> stored = prefs(context).getStringSet(KEY_PACKAGES, null);
        return stored == null ? new HashSet<String>() : new HashSet<String>(stored);
    }

    static synchronized boolean isHidden(Context context, String pkg) {
        return getHidden(context).contains(pkg);
    }

    static synchronized void add(Context context, String pkg, String label, String launchComponent) {
        Set<String> hidden = getHidden(context);
        hidden.add(pkg);
        SharedPreferences.Editor editor = prefs(context).edit();
        editor.putStringSet(KEY_PACKAGES, hidden);
        if (label != null) {
            editor.putString(LABEL_PREFIX + pkg, label);
        }
        if (launchComponent != null) {
            editor.putString(COMPONENT_PREFIX + pkg, launchComponent);
        }
        editor.commit();
    }

    static synchronized void remove(Context context, String pkg) {
        Set<String> hidden = getHidden(context);
        if (hidden.remove(pkg)) {
            prefs(context).edit()
                    .putStringSet(KEY_PACKAGES, hidden)
                    .remove(LABEL_PREFIX + pkg)
                    .remove(COMPONENT_PREFIX + pkg)
                    .commit();
        }
    }

    static synchronized String getLabel(Context context, String pkg) {
        return prefs(context).getString(LABEL_PREFIX + pkg, null);
    }

    static synchronized String getLaunchComponent(Context context, String pkg) {
        return prefs(context).getString(COMPONENT_PREFIX + pkg, null);
    }

    static synchronized void clear(Context context) {
        prefs(context).edit().clear().commit();
    }
}
