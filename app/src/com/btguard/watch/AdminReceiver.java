package com.btguard.watch;

import android.app.admin.DeviceAdminReceiver;
import android.content.Context;
import android.content.Intent;

public class AdminReceiver extends DeviceAdminReceiver {
    @Override
    public void onDisabled(Context context, Intent intent) {
        WatchState.clear(context);
        super.onDisabled(context, intent);
    }
}
