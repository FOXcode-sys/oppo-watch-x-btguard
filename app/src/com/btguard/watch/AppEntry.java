package com.btguard.watch;

import android.graphics.drawable.Drawable;

final class AppEntry {
    final String packageName;
    final String label;
    final Drawable icon;
    final String launchComponent;
    boolean hidden;

    AppEntry(String packageName, String label, Drawable icon, boolean hidden, String launchComponent) {
        this.packageName = packageName;
        this.label = label == null || label.length() == 0 ? packageName : label;
        this.icon = icon;
        this.hidden = hidden;
        this.launchComponent = launchComponent;
    }
}
