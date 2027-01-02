package in.sweetstop;

import android.Manifest;
import android.app.AppOpsManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Process;
import android.provider.Settings;
import android.util.Log;

/**
 * Turns screen reading on and off. Payment apps rightly refuse to run while another app can read the
 * screen, so it is really switched off, not hidden, whenever a delivery app isn't in front.
 */
final class Reading {
    private Reading() {}

    /** Both are granted once from a computer. Without them, screen reading stays on all the time. */
    static boolean automatic(Context c) {
        return c.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED
                && canSeeFrontApp(c);
    }

    static boolean canSeeFrontApp(Context c) {
        return c.getSystemService(AppOpsManager.class).checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(), c.getPackageName()) == AppOpsManager.MODE_ALLOWED;
    }

    static void set(Context c, boolean on) {
        if (on == GuardService.enabled(c)) return;
        String me = new ComponentName(c, GuardService.class).flattenToString();
        String now = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        String next = Services.change(now, me, on);
        try {
            Settings.Secure.putString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, next);
            Settings.Secure.putInt(c.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, next.isEmpty() ? 0 : 1);
        } catch (SecurityException e) {
            Log.w("SweetStop", "Not allowed to switch screen reading", e);
        }
    }
}
