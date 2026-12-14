package io.github.nisceneauto;

import android.accessibilityservice.AccessibilityService;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.content.res.Resources;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;

/**
 * Closes the Shutdown/Reboot menu if nothing is selected for 15 seconds.
 *
 * On this projector the remote's power key-up is lost on wake, so the menu opens by itself and,
 * while it is open, the projector never goes back to sleep. The firmware also switches off every
 * accessibility service when the menu opens, so this service is usually unbound at that moment:
 * it then sets an alarm that switches it back on 15 s later (see {@link Rearm}) and closes the
 * menu as soon as it is connected again.
 *
 * It also turns idle sleeps into full standby. The firmware switches the light source fully off
 * only when sleep is requested explicitly (remote key, power menu, an app): that path sets the
 * board's memory mode to "standby". Android's idle and playback timeouts skip it, so the lamp
 * stays dimly on all night. When the screen goes off, this service asks for sleep explicitly.
 */
public class PowerMenuCloser extends AccessibilityService {
    static final String TAG = "PowerMenuCloser";
    static final long TIMEOUT_MS = 15_000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean menuOpen;

    private final Runnable close = new Runnable() {
        @Override
        public void run() {
            if (isPowerMenuOpen()) {
                Log.i(TAG, "No selection for 15 s, closing the power menu");
                performGlobalAction(GLOBAL_ACTION_BACK);
            }
        }
    };

    private boolean screenOffRegistered;

    private final BroadcastReceiver screenOff = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return;
            Log.i(TAG, "Screen off, requesting full standby");
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
        }
    };

    @Override
    protected void onServiceConnected() {
        Log.i(TAG, "Connected");
        if (!screenOffRegistered) {
            registerReceiver(screenOff, new IntentFilter(Intent.ACTION_SCREEN_OFF));
            screenOffRegistered = true;
        }
        // The window list is not ready the instant the service connects.
        for (long delay : new long[] {300, 1000, 2500}) handler.postDelayed(closeIfOpen, delay);
    }

    private final Runnable closeIfOpen = new Runnable() {
        @Override
        public void run() {
            if (isPowerMenuOpen()) {
                Log.i(TAG, "Power menu still open after re-enabling, closing it");
                handler.removeCallbacks(closeIfOpen);
                performGlobalAction(GLOBAL_ACTION_BACK);
            }
        }
    };

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        boolean open = isPowerMenuOpen();
        if (!open) {
            if (menuOpen) handler.removeCallbacks(close);
            menuOpen = false;
            return;
        }
        if (!menuOpen) {
            menuOpen = true;
            handler.removeCallbacks(close);
            handler.postDelayed(close, TIMEOUT_MS);
        }
    }

    @Override
    public boolean onUnbind(Intent intent) {
        Log.i(TAG, "Switched off, re-enabling in 15 s");
        handler.removeCallbacks(close);
        unregisterScreenOff();
        scheduleRearm(this);
        return super.onUnbind(intent);
    }

    static void scheduleRearm(Context context) {
        PendingIntent pi = PendingIntent.getBroadcast(context, 0,
                new Intent(context, Rearm.class), PendingIntent.FLAG_IMMUTABLE);
        AlarmManager am = context.getSystemService(AlarmManager.class);
        am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + TIMEOUT_MS, pi);
    }

    /**
     * The power menu's window has no title, so match a system window owned by "android" that shows
     * the framework's own "Power off" or "Restart" label (in whatever language the device uses).
     */
    private boolean isPowerMenuOpen() {
        try {
            for (AccessibilityWindowInfo w : getWindows()) {
                if (w.getType() != AccessibilityWindowInfo.TYPE_SYSTEM) continue;
                CharSequence title = w.getTitle();
                if (title != null && title.toString().contains("GlobalActions")) return true;
                AccessibilityNodeInfo root = w.getRoot();
                if (root == null || !"android".contentEquals(String.valueOf(root.getPackageName()))) continue;
                for (String label : powerLabels()) {
                    if (!root.findAccessibilityNodeInfosByText(label).isEmpty()) return true;
                }
            }
        } catch (RuntimeException e) {
            Log.w(TAG, "Could not read windows", e);
        }
        return false;
    }

    private static String[] powerLabels() {
        Resources r = Resources.getSystem();
        String[] names = {"global_action_power_off", "global_action_restart"};
        java.util.List<String> labels = new java.util.ArrayList<>();
        for (String n : names) {
            int id = r.getIdentifier(n, "string", "android");
            if (id != 0) labels.add(r.getString(id));
        }
        if (labels.isEmpty()) { labels.add("Power off"); labels.add("Restart"); }
        return labels.toArray(new String[0]);
    }

    private void unregisterScreenOff() {
        if (!screenOffRegistered) return;
        try { unregisterReceiver(screenOff); } catch (IllegalArgumentException ignored) { }
        screenOffRegistered = false;
    }

    @Override
    public void onDestroy() {
        unregisterScreenOff();
        super.onDestroy();
    }

    @Override
    public void onInterrupt() {
        handler.removeCallbacks(close);
    }
}
