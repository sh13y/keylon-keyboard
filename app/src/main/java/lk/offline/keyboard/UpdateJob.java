package lk.offline.keyboard;

import android.app.job.JobParameters;
import android.app.job.JobService;

/** Once a day, asks GitHub whether a newer build exists and shows a notification if so. */
public class UpdateJob extends JobService {
    @Override public boolean onStartJob(JobParameters params) {
        new Thread(() -> {
            try {
                Updater.Release r = Updater.check(this);
                if (r != null) Updater.notifyUpdate(this, r);
            } catch (Exception offline) {
                // no connection or no release yet: try again tomorrow
            }
            jobFinished(params, false);
        }).start();
        return true;
    }

    @Override public boolean onStopJob(JobParameters params) { return false; }
}
