package io.github.nisceneauto;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.util.Log;

/** Switches {@link PowerMenuCloser} back on (needs WRITE_SECURE_SETTINGS, granted over ADB). */
public class Rearm extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String me = new ComponentName(context, PowerMenuCloser.class).flattenToString();
        ContentResolver cr = context.getContentResolver();
        try {
            String list = Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (list == null || list.isEmpty() || "null".equals(list)) list = me;
            else if (!list.contains(me)) list = list + ":" + me;
            Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, list);
            Settings.Secure.putInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 1);
            Log.i(PowerMenuCloser.TAG, "Re-enabled (" + intent.getAction() + ")");
        } catch (SecurityException e) {
            Log.w(PowerMenuCloser.TAG, "Run: adb shell pm grant " + context.getPackageName()
                    + " android.permission.WRITE_SECURE_SETTINGS");
        }
    }
}
