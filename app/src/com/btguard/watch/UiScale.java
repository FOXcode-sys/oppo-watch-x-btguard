package com.btguard.watch;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.util.DisplayMetrics;

/** Scales all dp/sp-based UI in this app by wrapping each activity's base context. */
final class UiScale {
    private UiScale() {
    }

    static Context wrap(Context base, int percent) {
        if (percent == 100) {
            return base;
        }
        Resources resources = base.getResources();
        Configuration configuration = new Configuration(resources.getConfiguration());
        DisplayMetrics metrics = resources.getDisplayMetrics();
        configuration.densityDpi = Math.max(80, Math.round(metrics.densityDpi * percent / 100f));
        return base.createConfigurationContext(configuration);
    }
}
