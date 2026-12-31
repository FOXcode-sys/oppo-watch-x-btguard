package com.btguard.watch;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;

final class DeviceOwnerHelper {
    private DeviceOwnerHelper() {
    }

    static ComponentName admin(Context context) {
        return new ComponentName(context.getApplicationContext(), AdminReceiver.class);
    }

    static DevicePolicyManager dpm(Context context) {
        return (DevicePolicyManager) context.getApplicationContext()
                .getSystemService(Context.DEVICE_POLICY_SERVICE);
    }

    static boolean isDeviceOwner(Context context) {
        try {
            DevicePolicyManager dpm = dpm(context);
            return dpm != null
                    && dpm.isDeviceOwnerApp(context.getPackageName())
                    && dpm.isAdminActive(admin(context));
        } catch (Throwable ignored) {
            return false;
        }
    }

    static boolean hideApp(Context context, String packageName) {
        try {
            DevicePolicyManager dpm = dpm(context);
            return dpm != null
                    && isDeviceOwner(context)
                    && dpm.setApplicationHidden(admin(context), packageName, true);
        } catch (Throwable ignored) {
            return false;
        }
    }

    static boolean showApp(Context context, String packageName) {
        try {
            DevicePolicyManager dpm = dpm(context);
            return dpm != null
                    && isDeviceOwner(context)
                    && dpm.setApplicationHidden(admin(context), packageName, false);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Restores every package in {@code hidden}; successful packages are removed from the set. */
    static boolean restoreAll(Context context, java.util.Set<String> hidden) {
        boolean allOk = true;
        for (String pkg : new java.util.ArrayList<String>(hidden)) {
            if (showApp(context, pkg)) {
                hidden.remove(pkg);
                HiddenAppsStore.remove(context, pkg);
            } else {
                allOk = false;
            }
        }
        return allOk;
    }

    static void clearDeviceOwner(Context context) {
        try {
            DevicePolicyManager dpm = dpm(context);
            if (dpm == null) {
                return;
            }
            if (dpm.isDeviceOwnerApp(context.getPackageName())) {
                dpm.clearDeviceOwnerApp(context.getPackageName());
            }
            try {
                dpm.removeActiveAdmin(admin(context));
            } catch (Throwable ignored) {
                // The package can still be uninstalled after device owner is cleared.
            }
        } catch (Throwable ignored) {
            // Nothing else to do; the UI reports the result by querying ownership again.
        }
    }
}
