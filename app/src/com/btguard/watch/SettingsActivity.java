package com.btguard.watch;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public class SettingsActivity extends BaseActivity {
    private LinearLayout settingsSection;
    private LinearLayout aboutSection;
    private TextView holdValue;
    private TextView minusButton;
    private TextView plusButton;
    private TextView uiScaleValue;
    private TextView uiScaleMinusButton;
    private TextView uiScalePlusButton;

    private boolean aboutMode;
    private boolean screenReceiverRegistered;

    private final BroadcastReceiver screenOffReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent != null && Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
                finish();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        settingsSection = (LinearLayout) findViewById(R.id.section_settings);
        aboutSection = (LinearLayout) findViewById(R.id.section_about);
        holdValue = (TextView) findViewById(R.id.tv_hold_value);
        minusButton = (TextView) findViewById(R.id.btn_minus);
        plusButton = (TextView) findViewById(R.id.btn_plus);
        uiScaleValue = (TextView) findViewById(R.id.tv_ui_scale_value);
        uiScaleMinusButton = (TextView) findViewById(R.id.btn_scale_minus);
        uiScalePlusButton = (TextView) findViewById(R.id.btn_scale_plus);

        registerReceiver(screenOffReceiver, new IntentFilter(Intent.ACTION_SCREEN_OFF));
        screenReceiverRegistered = true;

        minusButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                adjustHold(-1);
            }
        });
        plusButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                adjustHold(1);
            }
        });
        uiScaleMinusButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                adjustUiScale(-1);
            }
        });
        uiScalePlusButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                adjustUiScale(1);
            }
        });

        TextView aboutButton = (TextView) findViewById(R.id.btn_about);
        aboutButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAbout();
            }
        });
        TextView settingsBack = (TextView) findViewById(R.id.btn_settings_back);
        settingsBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                backToVault();
            }
        });
        TextView aboutBack = (TextView) findViewById(R.id.btn_about_back);
        aboutBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSettings();
            }
        });

        updateHoldValue();
        updateUiScaleValue();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateHoldValue();
        updateUiScaleValue();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (!isChangingConfigurations()) {
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        if (screenReceiverRegistered) {
            screenReceiverRegistered = false;
            try {
                unregisterReceiver(screenOffReceiver);
            } catch (Throwable ignored) {
            }
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (aboutMode) {
            showSettings();
        } else {
            backToVault();
        }
    }

    /** Returns to the previous screen: the hidden-app list. */
    private void backToVault() {
        startActivity(new Intent(this, VaultActivity.class));
        finish();
    }

    private void adjustHold(int delta) {
        int current = AppPrefs.getHoldSeconds(this);
        int next = AppPrefs.clamp(current + delta);
        if (next == current) {
            return;
        }
        AppPrefs.setHoldSeconds(this, next);
        updateHoldValue();
        if (holdValue != null) {
            holdValue.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
    }

    private void updateHoldValue() {
        int seconds = AppPrefs.getHoldSeconds(this);
        holdValue.setText(getString(R.string.settings_hold_value, seconds));

        boolean canDecrease = seconds > AppPrefs.MIN_HOLD_SECONDS;
        boolean canIncrease = seconds < AppPrefs.MAX_HOLD_SECONDS;
        minusButton.setEnabled(canDecrease);
        minusButton.setAlpha(canDecrease ? 1f : 0.35f);
        plusButton.setEnabled(canIncrease);
        plusButton.setAlpha(canIncrease ? 1f : 0.35f);
    }

    private void adjustUiScale(int delta) {
        int current = AppPrefs.getUiScalePercent(this);
        int next = AppPrefs.clampUiScale(current + delta * AppPrefs.UI_SCALE_STEP);
        if (next == current) {
            return;
        }
        AppPrefs.setUiScalePercent(this, next);
        updateUiScaleValue();
        if (uiScaleValue != null) {
            uiScaleValue.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
    }

    private void updateUiScaleValue() {
        int percent = AppPrefs.getUiScalePercent(this);
        uiScaleValue.setText(getString(R.string.settings_ui_scale_value, percent));

        boolean canDecrease = percent > AppPrefs.MIN_UI_SCALE_PERCENT;
        boolean canIncrease = percent < AppPrefs.MAX_UI_SCALE_PERCENT;
        uiScaleMinusButton.setEnabled(canDecrease);
        uiScaleMinusButton.setAlpha(canDecrease ? 1f : 0.35f);
        uiScalePlusButton.setEnabled(canIncrease);
        uiScalePlusButton.setAlpha(canIncrease ? 1f : 0.35f);
    }

    private void showAbout() {
        aboutMode = true;
        settingsSection.setVisibility(View.GONE);
        aboutSection.setVisibility(View.VISIBLE);
        Spring.enter(aboutSection);
    }

    private void showSettings() {
        aboutMode = false;
        aboutSection.setVisibility(View.GONE);
        settingsSection.setVisibility(View.VISIBLE);
        Spring.enter(settingsSection);
        updateHoldValue();
        updateUiScaleValue();
    }
}
