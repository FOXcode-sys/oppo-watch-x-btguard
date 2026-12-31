package com.btguard.watch;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.TextView;

public class MainActivity extends BaseActivity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView titleView;
    private boolean pressing;
    private float downX;
    private float downY;
    private int touchSlop;

    private final Runnable holdRunnable = new Runnable() {
        @Override
        public void run() {
            if (!pressing) {
                return;
            }
            pressing = false;
            if (titleView != null) {
                titleView.setPressed(false);
                titleView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            }
            startActivity(new Intent(MainActivity.this, VaultActivity.class));
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        titleView = (TextView) findViewById(R.id.tv_bt);
        touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        titleView.setHapticFeedbackEnabled(true);
        titleView.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        pressing = true;
                        downX = event.getRawX();
                        downY = event.getRawY();
                        v.setPressed(true);
                        handler.removeCallbacks(holdRunnable);
                        long holdMs = AppPrefs.getHoldSeconds(MainActivity.this) * 1000L;
                        handler.postDelayed(holdRunnable, holdMs);
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (pressing) {
                            float dx = event.getRawX() - downX;
                            float dy = event.getRawY() - downY;
                            if (dx * dx + dy * dy > (float) touchSlop * touchSlop) {
                                cancelHold(v);
                            }
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        cancelHold(v);
                        return true;
                    default:
                        return true;
                }
            }
        });
    }

    private void cancelHold(View view) {
        pressing = false;
        handler.removeCallbacks(holdRunnable);
        if (view != null) {
            view.setPressed(false);
        }
    }

    @Override
    protected void onPause() {
        cancelHold(titleView);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(holdRunnable);
        super.onDestroy();
    }
}
