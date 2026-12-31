package com.btguard.watch;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;

abstract class BaseActivity extends Activity {
    private int appliedScalePercent = AppPrefs.DEFAULT_UI_SCALE_PERCENT;

    @Override
    protected void attachBaseContext(Context newBase) {
        appliedScalePercent = AppPrefs.getUiScalePercent(newBase);
        super.attachBaseContext(UiScale.wrap(newBase, appliedScalePercent));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.prepare(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (AppPrefs.getUiScalePercent(this) != appliedScalePercent) {
            // MainActivity may have stayed alive behind Settings while the size changed.
            recreate();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            Ui.prepare(this);
        }
    }
}
