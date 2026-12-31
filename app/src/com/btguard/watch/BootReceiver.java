package com.btguard.watch;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.Set;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }
        final Context app = context.getApplicationContext();
        WatchState.clear(app);

        final Set<String> hidden = HiddenAppsStore.getHidden(app);
        if (hidden.isEmpty() || !DeviceOwnerHelper.isDeviceOwner(app)) {
            return;
        }

        final PendingResult pending = goAsync();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    for (String pkg : hidden) {
                        DeviceOwnerHelper.hideApp(app, pkg);
                    }
                } finally {
                    pending.finish();
                }
            }
        }, "btguard-boot-hide").start();
    }
}
