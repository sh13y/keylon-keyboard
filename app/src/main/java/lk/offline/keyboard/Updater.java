package lk.offline.keyboard;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * The ONLY file that uses the network. It reads the latest GitHub release and downloads its APK, and it downloads an emoji
 * pack when you tap one. It has no access to the keyboard: nothing you type or copy is ever passed to it.
 */
public final class Updater {
    private Updater() {}

    private static final String LATEST = "https://api.github.com/repos/sh13y/keylon-keyboard/releases/latest";
    private static final String APK_NAME = "keylon.apk";
    private static final int JOB = 1;

    public static final class Release {
        public final int version;
        public final String url, notes;
        Release(int version, String url, String notes) { this.version = version; this.url = url; this.notes = notes; }
    }

    public static int installed(Context c) throws Exception {
        return (int) c.getPackageManager().getPackageInfo(c.getPackageName(), 0).getLongVersionCode();
    }

    private static HttpURLConnection open(String address) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(address).openConnection();
        h.setConnectTimeout(15000);
        h.setReadTimeout(30000);
        h.setRequestProperty("User-Agent", "Keylon-updater");
        if (h.getResponseCode() != 200) {
            int code = h.getResponseCode();
            h.disconnect();
            throw new IOException("GitHub answered " + code);
        }
        return h;
    }

    /** Returns the newer release, or null if this is the latest. Call off the main thread. */
    public static Release check(Context c) throws Exception {
        HttpURLConnection h = open(LATEST);
        try (InputStream in = h.getInputStream()) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int n; (n = in.read(buffer)) > 0; ) bytes.write(buffer, 0, n);
            JSONObject json = new JSONObject(bytes.toString("UTF-8"));
            int version = Integer.parseInt(json.getString("tag_name").replaceFirst("^v", ""));
            if (version <= installed(c)) return null;
            JSONArray assets = json.getJSONArray("assets");
            for (int i = 0; i < assets.length(); i++) {
                JSONObject a = assets.getJSONObject(i);
                if (APK_NAME.equals(a.getString("name")))
                    return new Release(version, a.getString("browser_download_url"), json.optString("body"));
            }
            return null;
        } finally {
            h.disconnect();
        }
    }

    interface Progress {
        /** @return false to stop */
        boolean more(int bytes);
    }

    /** Downloads one file, for {@link EmojiPacks}. Call off the main thread. */
    static void download(String address, OutputStream out, Progress progress) throws IOException {
        HttpURLConnection h = open(address);
        try (InputStream in = h.getInputStream()) {
            byte[] buffer = new byte[65536];
            for (int n; (n = in.read(buffer)) > 0; ) {
                out.write(buffer, 0, n);
                if (!progress.more(n)) return;
            }
        } finally {
            h.disconnect();
        }
    }

    /** Streams the APK into Android's installer, which only accepts it if the signature matches. */
    public static void downloadAndInstall(Context c, Release release) throws Exception {
        PackageInstaller installer = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params =
                new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(c.getPackageName());
        int id = installer.createSession(params);
        boolean committed = false;
        HttpURLConnection h = null;
        try (PackageInstaller.Session session = installer.openSession(id)) {
            h = open(release.url);
            long length = h.getContentLengthLong();
            try (InputStream in = h.getInputStream(); OutputStream out = session.openWrite(APK_NAME, 0, length)) {
                byte[] buffer = new byte[65536];
                long total = 0;
                for (int n; (n = in.read(buffer)) > 0; total += n) out.write(buffer, 0, n);
                if (length > 0 && total != length) throw new IOException("Download was cut off");
                session.fsync(out);
            }
            PendingIntent result = PendingIntent.getBroadcast(c, id, new Intent(c, InstallReceiver.class),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
            session.commit(result.getIntentSender());
            committed = true;
        } finally {
            if (h != null) h.disconnect();
            if (!committed) installer.abandonSession(id);
        }
    }

    /** Turns the daily background check on or off to match the setting. */
    public static void schedule(Context c) {
        JobScheduler jobs = c.getSystemService(JobScheduler.class);
        if (!Prefs.get(c).getBoolean("updates", true)) {
            jobs.cancel(JOB);
        } else if (jobs.getPendingJob(JOB) == null) {
            jobs.schedule(new JobInfo.Builder(JOB, new ComponentName(c, UpdateJob.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(24L * 60 * 60 * 1000)
                    .build());
        }
    }

    public static void notifyUpdate(Context c, Release release) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(
                new NotificationChannel("updates", "App updates", NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, SetupActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        nm.notify(1, new Notification.Builder(c, "updates")
                .setSmallIcon(R.drawable.ic_update)
                .setContentTitle("Keylon update available")
                .setContentText("Build " + release.version + " is ready. Tap to update.")
                .setContentIntent(open)
                .setAutoCancel(true)
                .build());
    }
}
