package lk.offline.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One file with your settings, theme, shortcuts, own words and pinned clips. You choose where it goes, for example Google
 * Drive. Clipboard history is not in it, and Keylon itself sends it nowhere.
 */
final class Backup {
    private Backup() {}

    private static final String FORMAT = "keylon-backup";
    private static final long DAY = 24L * 60 * 60 * 1000;
    /** Only true on this phone. */
    private static final Set<String> LOCAL = new HashSet<>();
    static {
        for (String key : new String[] {"backupFile", "backupTime", "backupName", "backupAuto", "version", "emojiFont", "ownFont", "photoTime", "askedToNotify"}) LOCAL.add(key);
    }

    static String write(Context c) throws JSONException {
        JSONObject settings = new JSONObject();
        for (Map.Entry<String, ?> e : Prefs.get(c).getAll().entrySet()) {
            if (LOCAL.contains(e.getKey())) continue;
            Object v = e.getValue();
            settings.put(e.getKey(), v instanceof Set ? new JSONArray((Set<?>) v) : v);
        }
        return new JSONObject().put("format", FORMAT).put("version", 1).put("settings", settings)
                .put("words", new JSONArray(WordLearner.save(c))).toString(1);
    }

    /** Replaces the settings and words on this phone. Throws if the file is not a Keylon backup; nothing is changed then. */
    static void read(Context c, String json) throws JSONException {
        JSONObject all = new JSONObject(json);
        if (!FORMAT.equals(all.optString("format"))) throw new JSONException("Not a Keylon backup");
        JSONObject settings = all.getJSONObject("settings");
        JSONArray saved = all.getJSONArray("words");
        List<String> words = new ArrayList<>();
        for (int i = 0; i < saved.length(); i++) words.add(saved.getString(i));
        SharedPreferences p = Prefs.get(c);
        SharedPreferences.Editor e = p.edit();
        for (String key : p.getAll().keySet()) if (!LOCAL.contains(key)) e.remove(key);
        for (java.util.Iterator<String> i = settings.keys(); i.hasNext(); ) {
            String key = i.next();
            Object v = settings.get(key);
            if (LOCAL.contains(key)) continue;
            if (v instanceof Boolean) e.putBoolean(key, (Boolean) v);
            else if (v instanceof Number) e.putInt(key, ((Number) v).intValue());
            else if (v instanceof String) e.putString(key, (String) v);
            else if (v instanceof JSONArray) {
                Set<String> set = new HashSet<>();
                for (int k = 0; k < ((JSONArray) v).length(); k++) set.add(((JSONArray) v).getString(k));
                e.putStringSet(key, set);
            }
        }
        e.apply();
        WordLearner.restore(c, words);
        Shortcuts.reload();
        Clips.reload();
        Emoji.reload();
    }

    static void save(Context c, Uri file, String backup) throws IOException {
        byte[] bytes = backup.getBytes(StandardCharsets.UTF_8);
        try (OutputStream out = c.getContentResolver().openOutputStream(file, "wt")) {
            if (out == null) throw new IOException("The file can not be opened");
            out.write(bytes);
        }
        Prefs.get(c).edit().putLong("backupTime", System.currentTimeMillis()).apply();
    }

    /** The text of a backup file, for {@link #read}. */
    static String load(Context c, Uri file) throws IOException {
        ByteArrayOutputStream all = new ByteArrayOutputStream();
        try (InputStream in = c.getContentResolver().openInputStream(file)) {
            if (in == null) throw new IOException("The file can not be opened");
            byte[] buffer = new byte[16384];
            for (int n; (n = in.read(buffer)) > 0; ) {
                all.write(buffer, 0, n);
                if (all.size() > 5_000_000) throw new IOException("This is not a Keylon backup");
            }
        }
        return new String(all.toByteArray(), StandardCharsets.UTF_8);
    }

    /** Called when the keyboard closes: with automatic backup on, writes the chosen file again, once a day at most. */
    static void changed(Context context) {
        Context c = context.getApplicationContext();
        SharedPreferences p = Prefs.get(c);
        String file = p.getString("backupFile", null);
        if (file == null || !p.getBoolean("backupAuto", false) || System.currentTimeMillis() - p.getLong("backupTime", 0) < DAY) return;
        String backup;
        try { backup = write(c); } catch (JSONException impossible) { return; }
        new Thread(() -> {
            try {
                save(c, Uri.parse(file), backup);
            } catch (IOException | RuntimeException unreachable) {
                // no connection or the file is gone: the Backup screen shows the date of the last one
            }
        }, "backup").start();
    }
}
