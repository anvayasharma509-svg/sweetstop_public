package in.sweetstop;

import android.app.job.JobParameters;
import android.app.job.JobService;

/** Every 15 minutes, restarts the watcher if the phone or a person has stopped it. */
public class Checkup extends JobService {
    @Override public boolean onStartJob(JobParameters p) {
        Store s = new Store(this);
        if (!Reading.automatic(this)) { if (s.takeWatching()) Alerts.turnedOff(this, s); return false; }
        Watcher.start(this);
        return false;
    }

    @Override public boolean onStopJob(JobParameters p) { return false; }
}
