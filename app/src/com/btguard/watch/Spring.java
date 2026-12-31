package com.btguard.watch;

import android.animation.TimeInterpolator;
import android.view.View;

/** Damped spring curve: overshoots, then settles. */
final class Spring implements TimeInterpolator {
    static final Spring INSTANCE = new Spring();

    @Override
    public float getInterpolation(float t) {
        return t >= 1f ? 1f : (float) (1 - Math.exp(-6 * t) * Math.cos(10 * t));
    }

    static void enter(View v) {
        v.animate().cancel();
        v.setScaleX(0.85f);
        v.setScaleY(0.85f);
        v.setAlpha(0f);
        v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(500).setInterpolator(INSTANCE).start();
    }
}
