package in.sweetstop;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;
import java.util.Map;

/** Notices which app is in front, and has the screen read only while it is a delivery app. */
public class Watcher extends Service {
    private static final long EVERY_MS = 500;
    private static final int CHECKUP = 1;
    /** The page in front when it was last checked, for carts that were already open. */
    static volatile String frontPage = "";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable check = this::check;
    private Map<String, String> apps;
    private UsageStatsManager usage;
    private PowerManager power;
    private String front = "";
    private long since, appsAt;

    static void start(Context c) {
        if (!Reading.automatic(c)) return;
        // Scheduling it again restarts it, and it calls this method, so that would loop without end.
        JobScheduler jobs = c.getSystemService(JobScheduler.class);
        if (jobs.getPendingJob(CHECKUP) == null) jobs.schedule(new JobInfo.Builder(CHECKUP,
                new ComponentName(c, Checkup.class)).setPeriodic(15 * 60_000L).setPersisted(true).build());
        try {
            c.startForegroundService(new Intent(c, Watcher.class));
        } catch (RuntimeException e) {
            Log.w("SweetStop", "Could not start watching", e);
        }
    }

    @Override public void onCreate() {
        usage = getSystemService(UsageStatsManager.class);
        power = getSystemService(PowerManager.class);
        NotificationManager n = getSystemService(NotificationManager.class);
        n.createNotificationChannel(new NotificationChannel("on", "SweetStop is on", NotificationManager.IMPORTANCE_MIN));
        startForeground(1, new Notification.Builder(this, "on").setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentTitle("SweetStop is on").setContentText("Reads the screen only in delivery apps.")
                .setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
                        PendingIntent.FLAG_IMMUTABLE)).build());
        since = System.currentTimeMillis() - 6 * 60 * 60_000L;
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        handler.removeCallbacks(check);
        handler.post(check);
        return START_STICKY;
    }

    private void check() {
        handler.postDelayed(check, EVERY_MS);
        Store store = new Store(this);
        if (!Reading.automatic(this)) {
            // Someone took a permission away, which stops SweetStop working.
            if (store.takeWatching()) Alerts.turnedOff(this, store);
            handler.removeCallbacks(check);
            stopSelf();
            return;
        }
        store.watching();
        if (!power.isInteractive()) return;
        long now = System.currentTimeMillis();
        if (apps == null || now - appsAt > 60_000) { apps = Apps.find(this); appsAt = now; }
        // A busy phone can report an app change many seconds late, under the time it really happened. Missing one
        // would leave the screen being read in a payment app, so always look back over the last two minutes.
        UsageEvents events = usage.queryEvents(Math.min(since, now), now + 1000);
        UsageEvents.Event e = new UsageEvents.Event();
        while (events != null && events.hasNextEvent()) {
            events.getNextEvent(e);
            if (e.getEventType() != UsageEvents.Event.MOVE_TO_FOREGROUND) continue;
            front = e.getPackageName();
            frontPage = e.getClassName() == null ? "" : e.getClassName();
        }
        since = now - 120_000;
        // Opening SweetStop from the cover keeps things as they are.
        if (front.equals(getPackageName())) return;
        Reading.set(this, apps.containsKey(front));
    }

    @Override public void onDestroy() { handler.removeCallbacks(check); }

    @Override public IBinder onBind(Intent i) { return null; }
}
