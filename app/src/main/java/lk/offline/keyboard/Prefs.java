package lk.offline.keyboard;

import android.content.Context;
import android.content.SharedPreferences;

/** The only thing written to disk: your own settings choices. Never any typed or copied text. */
public final class Prefs {
    private Prefs() {}

    public static SharedPreferences get(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }
}
