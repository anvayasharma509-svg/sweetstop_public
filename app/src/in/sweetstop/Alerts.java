package in.sweetstop;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telephony.SmsManager;
import android.util.Log;

final class Alerts {
    private static final long COOLDOWN_MS = 30 * 60_000L;
    private Alerts() {}

    static void blocked(Context c, Store s, String item, String app) {
        if (!s.locked() || System.currentTimeMillis() - s.lastAlert() < COOLDOWN_MS) return;
        if (item.length() > 60) item = item.substring(0, 60);
        if (send(c, s, "SweetStop: " + name(s) + " had \"" + item + "\" in the " + app
                + " cart. The pay button was blocked.") > 0) s.alertedNow();
    }

    static void turnedOff(Context c, Store s) {
        if (s.locked()) send(c, s, "SweetStop: " + name(s) + " has switched SweetStop off.");
    }

    /** Texts both contacts and opens the request they can answer. */
    static boolean ask(Context c, Store s, Replies.Ask ask, String item) {
        String what;
        if (ask == Replies.Ask.TEST) what = "This is a test for " + name(s) + ". Please reply YES to check that replies work.";
        else if (ask == Replies.Ask.SETTINGS) what = name(s) + " wants to unlock SweetStop, which stops it blocking sweets"
                + " for good. Reply UNLOCK to agree, or NO.";
        else what = name(s) + " wants to order " + (item == null ? "a sweet" : "\"" + (item.length() > 40
                ? item.substring(0, 40) : item) + "\"") + ". Reply YES within 1 hour to allow sweets for 15 minutes, or NO.";
        // Open it first: a reply can't be missed, and nobody can answer a text that was never sent.
        s.asked(ask);
        if (send(c, s, "SweetStop: " + what + " Use normal SMS, not RCS chat.") > 0) return true;
        s.asked(Replies.Ask.NONE);
        s.askAgainNow();
        return false;
    }

    static String name(Store s) { return s.get("name").isEmpty() ? "Your person" : s.get("name"); }

    /** Returns how many people it was handed to the network for. */
    static int send(Context c, Store s, String text) {
        if (c.checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) return 0;
        int sent = 0;
        for (String key : new String[] {"phone1", "phone2"}) {
            String to = s.get(key);
            if (to.isEmpty()) continue;
            try {
                SmsManager m = SmsManager.getDefault();
                m.sendMultipartTextMessage(to, null, m.divideMessage(text), null, null);
                sent++;
            } catch (RuntimeException e) {
                Log.w("SweetStop", "Could not send a message", e);
            }
        }
        return sent;
    }
}
