package lk.offline.keyboard;

import android.content.Context;
import android.content.SharedPreferences;

/** Stores settings and the optional on-device learned-word list. */
public final class Prefs {
    private Prefs() {}

    public static SharedPreferences get(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }
}
