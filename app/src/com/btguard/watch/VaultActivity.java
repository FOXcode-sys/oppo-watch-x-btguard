package com.btguard.watch;

import android.app.Dialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class VaultActivity extends BaseActivity {
    private static final String TAG = "BTGuard";

    private ListView hiddenList;
    private ListView manageList;
    private TextView hiddenEmpty;
    private TextView manageButton;
    private TextView doneButton;
    private LinearLayout listSection;
    private LinearLayout manageSection;
    private TextView restoreFooter;
    private TextView exitFooter;

    private HiddenListAdapter hiddenAdapter;
    private ManageAdapter manageAdapter;

    private final List<AppEntry> hiddenEntries = new ArrayList<AppEntry>();
    private final List<AppEntry> manageEntries = new ArrayList<AppEntry>();

    private ExecutorService executor;
    private boolean manageMode;
    private boolean busy;
    private boolean destroyed;
    private boolean screenReceiverRegistered;
    private Dialog activeDialog;

    private final BroadcastReceiver screenOffReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent != null && Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
                dismissCurrentDialog();
                finish();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vault);

        executor = Executors.newSingleThreadExecutor();
        registerReceiver(screenOffReceiver, new IntentFilter(Intent.ACTION_SCREEN_OFF));
        screenReceiverRegistered = true;

        listSection = (LinearLayout) findViewById(R.id.section_list);
        manageSection = (LinearLayout) findViewById(R.id.section_manage);
        hiddenList = (ListView) findViewById(R.id.list_hidden);
        hiddenEmpty = (TextView) findViewById(R.id.empty_hidden);
        manageButton = (TextView) findViewById(R.id.btn_manage);
        TextView settingsButton = (TextView) findViewById(R.id.btn_settings);
        doneButton = (TextView) findViewById(R.id.btn_done);
        manageList = (ListView) findViewById(R.id.list_manage);

        hiddenAdapter = new HiddenListAdapter(this, hiddenEntries);
        manageAdapter = new ManageAdapter(this, manageEntries);

        hiddenList.setAdapter(hiddenAdapter);
        hiddenList.setEmptyView(hiddenEmpty);
        hiddenList.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < hiddenAdapter.getCount()) {
                    onHiddenAppClicked(hiddenAdapter.getItem(position));
                }
            }
        });

        manageButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openManage();
            }
        });
        settingsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(VaultActivity.this, SettingsActivity.class));
            }
        });
        doneButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showListMode();
            }
        });

        LayoutInflater inflater = LayoutInflater.from(this);
        restoreFooter = (TextView) inflater.inflate(R.layout.item_footer_restore, manageList, false);
        exitFooter = (TextView) inflater.inflate(R.layout.item_footer_exit, manageList, false);
        manageList.addFooterView(restoreFooter, null, false);
        manageList.addFooterView(exitFooter, null, false);
        manageList.setAdapter(manageAdapter);
        manageList.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < manageAdapter.getCount()) {
                    onManageAppClicked(manageAdapter.getItem(position));
                }
            }
        });
        restoreFooter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmRestoreAll();
            }
        });
        exitFooter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmExitDeviceOwner();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (manageMode) {
            loadManageApps();
        } else {
            loadHiddenApps();
        }
    }

    @Override
    protected void onStop() {
        dismissCurrentDialog();
        super.onStop();
        if (!isChangingConfigurations()) {
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        dismissCurrentDialog();
        if (screenReceiverRegistered) {
            screenReceiverRegistered = false;
            try {
                unregisterReceiver(screenOffReceiver);
            } catch (Throwable ignored) {
            }
        }
        if (executor != null) {
            executor.shutdownNow();
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (manageMode) {
            showListMode();
        } else {
            super.onBackPressed();
        }
    }

    private void openManage() {
        if (!DeviceOwnerHelper.isDeviceOwner(this)) {
            showDeviceOwnerDialog();
            return;
        }
        enterManage();
    }

    private void enterManage() {
        manageMode = true;
        listSection.setVisibility(View.GONE);
        manageSection.setVisibility(View.VISIBLE);
        Spring.enter(manageSection);
        updateManageFooters();
        loadManageApps();
    }

    private void showListMode() {
        manageMode = false;
        manageSection.setVisibility(View.GONE);
        listSection.setVisibility(View.VISIBLE);
        Spring.enter(listSection);
        loadHiddenApps();
    }

    private void showDeviceOwnerDialog() {
        showWatchDialog(
                R.string.no_device_owner_title,
                R.string.no_device_owner_message,
                R.string.dialog_close,
                0,
                null);
    }

    private void showWatchDialog(
            int titleRes,
            int messageRes,
            int positiveRes,
            int negativeRes,
            final Runnable onPositive) {
        dismissCurrentDialog();
        final Dialog dialog = WatchDialog.show(
                this, titleRes, messageRes, positiveRes, onPositive, negativeRes);
        activeDialog = dialog;
        dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface d) {
                if (activeDialog == dialog) {
                    activeDialog = null;
                }
            }
        });
    }

    private void dismissCurrentDialog() {
        if (activeDialog != null) {
            Dialog dialog = activeDialog;
            activeDialog = null;
            dialog.dismiss();
        }
    }

    private void loadHiddenApps() {
        final Context app = getApplicationContext();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    PackageManager pm = app.getPackageManager();
                    Set<String> hidden = HiddenAppsStore.getHidden(app);
                    final List<AppEntry> loaded = new ArrayList<AppEntry>();
                    for (String pkg : hidden) {
                        loaded.add(buildHiddenEntry(app, pm, pkg));
                    }
                    final Collator collator = Collator.getInstance(Locale.CHINA);
                    Collections.sort(loaded, new Comparator<AppEntry>() {
                        @Override
                        public int compare(AppEntry a, AppEntry b) {
                            return collator.compare(a.label, b.label);
                        }
                    });
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (destroyed || isFinishing()) {
                                return;
                            }
                            hiddenEntries.clear();
                            hiddenEntries.addAll(loaded);
                            hiddenAdapter.notifyDataSetChanged();
                        }
                    });
                } catch (Throwable t) {
                    Log.e(TAG, "loadHiddenApps failed", t);
                }
            }
        });
    }

    private void loadManageApps() {
        final Context app = getApplicationContext();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    PackageManager pm = app.getPackageManager();
                    Set<String> hiddenSet = HiddenAppsStore.getHidden(app);
                    Set<String> blocked = buildBlockedPackages(app, pm);
                    Map<String, AppEntry> map = new LinkedHashMap<String, AppEntry>();

                    List<ResolveInfo> launcherActivities = pm.queryIntentActivities(
                            new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
                    for (ResolveInfo info : launcherActivities) {
                        if (info.activityInfo == null) {
                            continue;
                        }
                        String pkg = info.activityInfo.packageName;
                        if (blocked.contains(pkg) || map.containsKey(pkg)) {
                            continue;
                        }
                        map.put(pkg, buildEntry(app, pm, info, hiddenSet.contains(pkg)));
                    }
                    for (String pkg : hiddenSet) {
                        if (map.containsKey(pkg) || blocked.contains(pkg)) {
                            continue;
                        }
                        map.put(pkg, buildHiddenEntry(app, pm, pkg));
                    }

                    final List<AppEntry> loaded = new ArrayList<AppEntry>(map.values());
                    final Collator collator = Collator.getInstance(Locale.CHINA);
                    Collections.sort(loaded, new Comparator<AppEntry>() {
                        @Override
                        public int compare(AppEntry a, AppEntry b) {
                            if (a.hidden != b.hidden) {
                                return a.hidden ? -1 : 1;
                            }
                            return collator.compare(a.label, b.label);
                        }
                    });
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (destroyed || isFinishing()) {
                                return;
                            }
                            manageEntries.clear();
                            manageEntries.addAll(loaded);
                            manageAdapter.notifyDataSetChanged();
                            updateManageFooters();
                        }
                    });
                } catch (Throwable t) {
                    Log.e(TAG, "loadManageApps failed", t);
                }
            }
        });
    }

    private AppEntry buildHiddenEntry(Context app, PackageManager pm, String pkg) {
        String label = HiddenAppsStore.getLabel(app, pkg);
        String launchComponent = HiddenAppsStore.getLaunchComponent(app, pkg);
        Drawable icon = null;
        try {
            ApplicationInfo info = pm.getApplicationInfo(
                    pkg,
                    PackageManager.MATCH_UNINSTALLED_PACKAGES
                            | PackageManager.MATCH_DISABLED_COMPONENTS);
            if (label == null) {
                label = pm.getApplicationLabel(info).toString();
            }
            icon = pm.getApplicationIcon(info);
        } catch (Throwable ignored) {
        }
        if (icon == null) {
            icon = pm.getDefaultActivityIcon();
        }
        if (label == null) {
            label = pkg;
        }
        return new AppEntry(pkg, label, icon, true, launchComponent);
    }

    private AppEntry buildEntry(Context app, PackageManager pm, ResolveInfo info, boolean hidden) {
        String pkg = info.activityInfo.packageName;
        String label = null;
        Drawable icon = null;
        try {
            CharSequence loadedLabel = info.loadLabel(pm);
            if (loadedLabel != null) {
                label = loadedLabel.toString();
            }
            icon = info.loadIcon(pm);
        } catch (Throwable ignored) {
        }
        if (icon == null) {
            icon = pm.getDefaultActivityIcon();
        }
        if (label == null) {
            label = pkg;
        }
        String launchComponent = new ComponentName(pkg, info.activityInfo.name).flattenToString();
        return new AppEntry(pkg, label, icon, hidden, launchComponent);
    }

    private Set<String> buildBlockedPackages(Context app, PackageManager pm) {
        Set<String> blocked = new HashSet<String>();
        blocked.add(app.getPackageName());
        blocked.add("android");
        blocked.add("com.android.systemui");
        blocked.add("com.android.settings");
        blocked.add("com.heytap.wearable.settings");
        blocked.add("com.android.packageinstaller");
        blocked.add("com.google.android.packageinstaller");
        blocked.add("com.android.permissioncontroller");
        blocked.add("com.google.android.permissioncontroller");
        blocked.add("com.android.bluetooth");
        blocked.add("com.android.phone");
        blocked.add("com.android.server.telecom");
        blocked.add("com.android.emergency");
        blocked.add("com.heytap.wearable.dialer");
        blocked.add("com.heytap.wearable.launcher");

        try {
            Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
            List<ResolveInfo> homes = pm.queryIntentActivities(home, 0);
            for (ResolveInfo info : homes) {
                if (info.activityInfo != null) {
                    blocked.add(info.activityInfo.packageName);
                }
            }
        } catch (Throwable ignored) {
        }
        return blocked;
    }

    private void updateManageFooters() {
        if (restoreFooter == null || exitFooter == null) {
            return;
        }
        restoreFooter.setVisibility(
                HiddenAppsStore.getHidden(this).isEmpty() ? View.GONE : View.VISIBLE);
        exitFooter.setVisibility(
                DeviceOwnerHelper.isDeviceOwner(this) ? View.VISIBLE : View.GONE);
    }

    private void onHiddenAppClicked(final AppEntry entry) {
        if (entry == null || busy) {
            return;
        }
        if (!DeviceOwnerHelper.isDeviceOwner(this)) {
            showDeviceOwnerDialog();
            return;
        }
        if (!AccessibilityHelper.isEnabled(this)) {
            showAccessibilityDialog();
            return;
        }
        if (!AppWatchService.isConnected()) {
            showAccessibilityUnavailableDialog();
            return;
        }
        launchHiddenApp(entry);
    }

    private void showAccessibilityDialog() {
        showWatchDialog(
                R.string.no_accessibility_title,
                R.string.no_accessibility_message,
                R.string.dialog_open,
                R.string.dialog_cancel,
                new Runnable() {
                    @Override
                    public void run() {
                        AccessibilityHelper.openSettings(VaultActivity.this);
                    }
                });
    }

    private void showAccessibilityUnavailableDialog() {
        showWatchDialog(
                R.string.accessibility_unavailable_title,
                R.string.accessibility_unavailable_message,
                R.string.dialog_close,
                0,
                null);
    }

    private void launchHiddenApp(final AppEntry entry) {
        busy = true;
        final Context app = getApplicationContext();
        final String pkg = entry.packageName;
        final String label = entry.label;
        executor.execute(new Runnable() {
            @Override
            public void run() {
                boolean shown = DeviceOwnerHelper.showApp(app, pkg);
                Intent launchIntent = null;
                if (shown) {
                    String launchComponent = entry.launchComponent;
                    if (launchComponent != null) {
                        ComponentName component = ComponentName.unflattenFromString(launchComponent);
                        if (component != null) {
                            launchIntent = new Intent(Intent.ACTION_MAIN);
                            launchIntent.addCategory(Intent.CATEGORY_LAUNCHER);
                            launchIntent.setComponent(component);
                        }
                    }
                    for (int i = 0; launchIntent == null && i < 5; i++) {
                        launchIntent = app.getPackageManager().getLaunchIntentForPackage(pkg);
                        if (launchIntent == null) {
                            try {
                                Thread.sleep(100L);
                            } catch (InterruptedException e) {
                                Thread.currentThread().interrupt();
                                break;
                            }
                        }
                    }
                }
                final boolean finalShown = shown;
                final Intent finalIntent = launchIntent;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (destroyed || isFinishing()) {
                            return;
                        }
                        if (!finalShown || finalIntent == null) {
                            if (finalShown) {
                                DeviceOwnerHelper.hideApp(VaultActivity.this, pkg);
                            }
                            busy = false;
                            Toast.makeText(VaultActivity.this,
                                    getString(R.string.toast_launch_failed, label),
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        if (!AppWatchService.isConnected()) {
                            DeviceOwnerHelper.hideApp(VaultActivity.this, pkg);
                            busy = false;
                            showAccessibilityUnavailableDialog();
                            return;
                        }
                        WatchState.beginLaunch(VaultActivity.this, pkg);
                        finalIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                        try {
                            startActivity(finalIntent);
                            busy = false;
                            finish();
                        } catch (Throwable t) {
                            WatchState.clear(VaultActivity.this);
                            DeviceOwnerHelper.hideApp(VaultActivity.this, pkg);
                            busy = false;
                            Toast.makeText(VaultActivity.this,
                                    getString(R.string.toast_launch_failed, label),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                });
            }
        });
    }

    private void onManageAppClicked(final AppEntry entry) {
        if (entry == null || busy) {
            return;
        }
        if (!DeviceOwnerHelper.isDeviceOwner(this)) {
            showDeviceOwnerDialog();
            return;
        }
        if (entry.hidden) {
            boolean ok = DeviceOwnerHelper.showApp(this, entry.packageName);
            if (ok) {
                HiddenAppsStore.remove(this, entry.packageName);
                if (entry.packageName.equals(WatchState.getActive(this))) {
                    WatchState.clear(this);
                }
                entry.hidden = false;
                manageAdapter.notifyDataSetChanged();
                updateManageFooters();
                Toast.makeText(this, getString(R.string.toast_restored, entry.label),
                        Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, getString(R.string.toast_restore_failed, entry.label),
                        Toast.LENGTH_SHORT).show();
            }
        } else {
            boolean ok = DeviceOwnerHelper.hideApp(this, entry.packageName);
            if (ok) {
                HiddenAppsStore.add(this, entry.packageName, entry.label, entry.launchComponent);
                entry.hidden = true;
                manageAdapter.notifyDataSetChanged();
                updateManageFooters();
                Toast.makeText(this, getString(R.string.toast_hidden, entry.label),
                        Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, getString(R.string.toast_hide_failed, entry.label),
                        Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void confirmRestoreAll() {
        if (HiddenAppsStore.getHidden(this).isEmpty()) {
            return;
        }
        showWatchDialog(
                R.string.restore_all_title,
                R.string.restore_all_message,
                R.string.dialog_ok,
                R.string.dialog_cancel,
                new Runnable() {
                    @Override
                    public void run() {
                        restoreAll();
                    }
                });
    }

    private void restoreAll() {
        if (busy) {
            return;
        }
        busy = true;
        final Context app = getApplicationContext();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                Set<String> hidden = HiddenAppsStore.getHidden(app);
                boolean allOk = DeviceOwnerHelper.restoreAll(app, hidden);
                WatchState.clear(app);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        if (destroyed || isFinishing()) {
                            return;
                        }
                        updateManageFooters();
                        if (manageMode) {
                            loadManageApps();
                        } else {
                            loadHiddenApps();
                        }
                        Toast.makeText(VaultActivity.this,
                                allOk ? R.string.toast_all_restored : R.string.toast_some_restore_failed,
                                Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void confirmExitDeviceOwner() {
        showWatchDialog(
                R.string.exit_owner_title,
                R.string.exit_owner_message,
                R.string.dialog_ok,
                R.string.dialog_cancel,
                new Runnable() {
                    @Override
                    public void run() {
                        exitDeviceOwner();
                    }
                });
    }

    private void exitDeviceOwner() {
        if (busy) {
            return;
        }
        busy = true;
        final Context app = getApplicationContext();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                Set<String> hidden = HiddenAppsStore.getHidden(app);
                boolean allOk = DeviceOwnerHelper.restoreAll(app, hidden);
                if (!allOk) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            busy = false;
                            Toast.makeText(VaultActivity.this,
                                    R.string.toast_some_restore_failed,
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                    return;
                }
                DeviceOwnerHelper.clearDeviceOwner(app);
                final boolean stillOwner = DeviceOwnerHelper.isDeviceOwner(app);
                if (!stillOwner) {
                    HiddenAppsStore.clear(app);
                    WatchState.clear(app);
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        if (destroyed || isFinishing()) {
                            return;
                        }
                        if (!stillOwner) {
                            Toast.makeText(VaultActivity.this,
                                    R.string.toast_owner_exited,
                                    Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            Toast.makeText(VaultActivity.this,
                                    R.string.toast_owner_exit_failed,
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                });
            }
        });
    }
}
