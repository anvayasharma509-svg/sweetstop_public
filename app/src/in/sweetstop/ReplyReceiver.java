package in.sweetstop;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;

/**
 * Hears incoming texts. Anything not from the two contacts, or not answering an open request, is
 * dropped here without being stored or shown.
 */
public class ReplyReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(i.getAction())) return;
        SmsMessage[] parts = Telephony.Sms.Intents.getMessagesFromIntent(i);
        if (parts == null || parts.length == 0 || parts[0] == null) return;
        Store s = new Store(c);
        String from = parts[0].getOriginatingAddress();
        String key = s.contact(from);
        if (key == null) return;
        StringBuilder body = new StringBuilder();
        for (SmsMessage m : parts) if (m != null && m.getMessageBody() != null) body.append(m.getMessageBody());
        switch (s.answer(key, body.toString())) {
            case ALLOW_SWEETS:
                Alerts.send(c, s, "SweetStop: a YES came from the number ending " + end(from)
                        + ". Sweets are allowed for 15 minutes.");
                break;
            case OPEN_SETTINGS:
                Alerts.send(c, s, "SweetStop: unlocked by the number ending " + end(from)
                        + ". It won't message you until it's locked again. You'll get a text when it is.");
                break;
            default:
        }
    }

    private static String end(String n) { return n.substring(Math.max(0, n.length() - 4)); }
}
