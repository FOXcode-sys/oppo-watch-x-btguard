package com.btguard.watch;

import android.view.MotionEvent;
import android.view.View;

/** Rubber-band drag past either end of a scrolling view, springing back on release. */
final class Rubber {
    private float lastY;
    private float pull;

    /** Returns true while the drag is consumed by the rubber band. */
    boolean onTouch(View v, MotionEvent e) {
        float y = e.getRawY();
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            v.animate().cancel();
            pull = v.getTranslationY() / 0.35f;
        } else if (action == MotionEvent.ACTION_MOVE) {
            float dy = y - lastY;
            boolean atEdge = dy > 0 ? !v.canScrollVertically(-1) : !v.canScrollVertically(1);
            if (pull != 0 || atEdge) {
                float next = pull + dy;
                pull = pull != 0 && next * pull < 0 ? 0 : next;
                v.setTranslationY(pull * 0.35f);
                lastY = y;
                return pull != 0;
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            pull = 0;
            v.animate().translationY(0).setDuration(500).setInterpolator(Spring.INSTANCE).start();
        }
        lastY = y;
        return false;
    }
}
