package lk.offline.keyboard;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

/**
 * Clipboard history and pins. History lives in memory only and is gone when Android stops the keyboard. Pinned clips are
 * saved on this phone, because a pin that disappears is not much of a pin.
 */
public final class Clips {
    private Clips() {}

    private static final int MAX = 30, MAX_LENGTH = 5000;
    private static final long DAY = 24L * 60 * 60 * 1000;

    private static final List<String> recent = new ArrayList<>();
    private static final List<Long> times = new ArrayList<>();
    private static List<String> pinned;
    private static long ignoreUpTo;

    private static List<String> pins(Context c) {
        if (pinned == null) {
            pinned = new ArrayList<>();
            try {
                JSONArray a = new JSONArray(Prefs.get(c).getString("pins", "[]"));
                for (int i = 0; i < a.length(); i++) pinned.add(a.getString(i));
            } catch (JSONException damaged) {
                pinned.clear();
            }
        }
        return pinned;
    }

    private static void savePins(Context c) {
        Prefs.get(c).edit().putString("pins", new JSONArray(pins(c)).toString()).apply();
    }

    /** @param time when it was copied: a clip that was already cleared does not come back */
    public static void add(Context c, String s, long time) {
        if (s == null || s.trim().isEmpty() || s.length() > MAX_LENGTH || time <= ignoreUpTo || pins(c).contains(s)) return;
        int old = recent.indexOf(s);
        if (old == 0) return;
        if (old > 0) { recent.remove(old); times.remove(old); }
        recent.add(0, s);
        times.add(0, time);
        while (recent.size() > MAX) { recent.remove(MAX); times.remove(MAX); }
    }

    /** What was copied up to now is never added: it was copied in private mode. */
    public static void skip(long time) { ignoreUpTo = Math.max(ignoreUpTo, time); }

    public static void togglePin(Context c, String s) {
        if (pins(c).remove(s)) {
            recent.add(0, s);
            times.add(0, System.currentTimeMillis());
        } else if (pinned.size() < MAX) {
            forget(s);
            pinned.add(0, s);
        }
        savePins(c);
    }

    public static boolean isPinned(Context c, String s) { return pins(c).contains(s); }

    /** Pinned clips first, then the newest. */
    public static List<String> all(Context c) {
        List<String> list = new ArrayList<>(pins(c));
        list.addAll(recent);
        return list;
    }

    public static String latest() { return recent.isEmpty() ? null : recent.get(0); }

    private static void forget(String s) {
        int i = recent.indexOf(s);
        if (i >= 0) { recent.remove(i); times.remove(i); }
    }

    public static void remove(Context c, String s, long now) {
        skip(now);
        forget(s);
        if (pins(c).remove(s)) savePins(c);
    }

    /** Clears history; pinned clips stay. */
    public static void clear(long now) {
        skip(now);
        recent.clear();
        times.clear();
    }

    /** Drops clips older than a day. */
    public static void expire(long now) {
        for (int i = recent.size() - 1; i >= 0; i--)
            if (now - times.get(i) > DAY) {
                skip(times.get(i));
                recent.remove(i);
                times.remove(i);
            }
    }

    static void reload() { pinned = null; }
}
