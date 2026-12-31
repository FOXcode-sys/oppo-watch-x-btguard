package com.btguard.watch;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;

/**
 * Watches the foreground package. A hidden app is temporarily un-hidden while
 * it is being used. When the user returns to the launcher (or opens this app)
 * it is hidden again.
 */
public class AppWatchService extends AccessibilityService {
    private static final long LAUNCH_RECOVER_MS = 8000L;

    private static volatile boolean connected;

    private Handler handler;
    private String launcherPackage;
    private Runnable pendingHide;

    public static boolean isConnected() {
        return connected;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());
    }

    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        connected = true;
        launcherPackage = resolveLauncherPackage();
    }

    @Override
    public boolean onUnbind(Intent intent) {
        connected = false;
        cancelPending();
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        connected = false;
        cancelPending();
        super.onDestroy();
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return;
        }
        CharSequence packageName = event.getPackageName();
        if (packageName == null) {
            return;
        }
        final String pkg = packageName.toString();
        final Context app = getApplicationContext();
        final String active = WatchState.getActive(app);
        if (active == null) {
            return;
        }

        if (pkg.equals(active)) {
            WatchState.markSeen(app);
            cancelPending();
            return;
        }

        if (pkg.equals(launcherPackage) || pkg.equals(getPackageName())) {
            if (WatchState.isSeen(app)) {
                requestRehide(active);
            } else {
                long elapsed = SystemClock.elapsedRealtime() - WatchState.getLaunchTime(app);
                long delay = Math.max(0L, LAUNCH_RECOVER_MS - elapsed);
                schedulePendingHide(active, delay);
            }
        }
    }

    private void schedulePendingHide(final String pkg, long delayMs) {
        cancelPending();
        if (handler == null) {
            return;
        }
        pendingHide = new Runnable() {
            @Override
            public void run() {
                Context app = getApplicationContext();
                String active = WatchState.getActive(app);
                if (pkg.equals(active) && !WatchState.isSeen(app)) {
                    requestRehide(pkg);
                }
            }
        };
        handler.postDelayed(pendingHide, delayMs);
    }

    private void cancelPending() {
        if (pendingHide != null && handler != null) {
            handler.removeCallbacks(pendingHide);
        }
        pendingHide = null;
    }

    private void requestRehide(final String pkg) {
        cancelPending();
        final Context app = getApplicationContext();
        if (!HiddenAppsStore.isHidden(app, pkg)) {
            WatchState.clear(app);
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean hidden = DeviceOwnerHelper.hideApp(app, pkg);
                if (hidden) {
                    WatchState.clear(app);
                }
            }
        }, "btguard-rehide").start();
    }

    private String resolveLauncherPackage() {
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
            ResolveInfo resolveInfo = getPackageManager()
                    .resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY);
            if (resolveInfo != null && resolveInfo.activityInfo != null) {
                return resolveInfo.activityInfo.packageName;
            }
        } catch (Throwable ignored) {
        }
        return "com.heytap.wearable.launcher";
    }
}
