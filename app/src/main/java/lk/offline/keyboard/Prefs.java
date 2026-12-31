package lk.offline.keyboard;

import android.content.Context;
import android.content.SharedPreferences;

/** Settings. Nothing you type is kept here. */
public final class Prefs {
    private Prefs() {}

    private static boolean ready;

    public static synchronized SharedPreferences get(Context c) {
        SharedPreferences p = c.getSharedPreferences("settings", Context.MODE_PRIVATE);
        if (!ready) {
            upgrade(c, p);
            ready = true;
        }
        return p;
    }

    /** Settings saved by builds before the redesign keep their meaning. */
    private static void upgrade(Context c, SharedPreferences p) {
        if (p.getInt("version", 0) >= 1) return;
        SharedPreferences.Editor e = p.edit().putInt("version", 1);
        if (p.contains("theme")) {
            String[] names = {"dark", "black", "light", "neon"};
            e.putString("look", names[Math.max(0, Math.min(3, p.getInt("theme", 0)))]).remove("theme");
        }
        if (!p.getBoolean("autoCap", true)) e.putBoolean("capFirst", false).putBoolean("capStop", false);
        e.remove("autoCap");
        WordLearner.moveFrom(c, p, e);
        e.apply();
    }
}
