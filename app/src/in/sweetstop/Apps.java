package in.sweetstop;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** The delivery apps to watch: package name to display name. */
final class Apps {
    private static final String[] NAMES = {"swiggy", "instamart", "zomato", "blinkit", "zepto"};
    private Apps() {}

    static Map<String, String> find(Context c) {
        Map<String, String> apps = new LinkedHashMap<>();
        apps.put("in.swiggy.android", "Swiggy");
        apps.put("com.application.zomato", "Zomato");
        apps.put("com.grofers.customerapp", "Blinkit");
        apps.put("com.zeptoconsumerapp", "Zepto");
        // Also picks up a separate Instamart app, whatever its ID is.
        Intent launch = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo r : c.getPackageManager().queryIntentActivities(launch, 0)) {
            String label = String.valueOf(r.loadLabel(c.getPackageManager()));
            for (String n : NAMES)
                if (label.toLowerCase(Locale.ROOT).contains(n)) apps.putIfAbsent(r.activityInfo.packageName, label);
        }
        return apps;
    }
}
