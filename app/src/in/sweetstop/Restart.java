package in.sweetstop;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Starts watching again after a restart or an update. */
public class Restart extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) { Watcher.start(c); }
}
