package lk.offline.keyboard;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Text shortcuts: type gm and space, get "Good morning!". Saved on this phone only. */
public final class Shortcuts {
    private Shortcuts() {}

    public static final class Item {
        public final String keys, text;
        public Item(String keys, String text) { this.keys = keys; this.text = text; }
    }

    private static final String[][] FIRST = {
        {"kk", "Keylon Keyboard"}, {"gm", "Good morning!"}, {"gn", "Good night!"},
        {"mk", "මොකද කරන්නෙ?"}, {"bs", "බුදු සරණයි!"}, {"js", "ජේසු පිහිටයි!"}
    };

    private static List<Item> items;

    private static List<Item> load(Context c) {
        if (items != null) return items;
        List<Item> list = new ArrayList<>();
        String saved = Prefs.get(c).getString("shortcuts", null);
        if (saved == null) {
            for (String[] f : FIRST) list.add(new Item(f[0], f[1]));
        } else {
            try {
                JSONArray a = new JSONArray(saved);
                for (int i = 0; i < a.length(); i++) list.add(new Item(a.getJSONArray(i).getString(0), a.getJSONArray(i).getString(1)));
            } catch (JSONException damaged) {
                list.clear();
            }
        }
        return items = list;
    }

    public static List<Item> all(Context c) { return Collections.unmodifiableList(load(c)); }

    /** The full text for these letters, or null. Capitals do not matter. */
    public static String find(Context c, String keys) {
        for (Item i : load(c)) if (i.keys.equalsIgnoreCase(keys)) return i.text;
        return null;
    }

    /** Adds a shortcut, or replaces the one given in old. */
    public static void put(Context c, Item old, Item item) {
        List<Item> list = load(c);
        int at = list.indexOf(old);
        list.removeIf(i -> i != old && i.keys.equalsIgnoreCase(item.keys));
        if (at >= 0) list.set(list.indexOf(old), item); else list.add(item);
        save(c);
    }

    public static void remove(Context c, Item item) {
        load(c).remove(item);
        save(c);
    }

    private static void save(Context c) {
        JSONArray a = new JSONArray();
        for (Item i : items) a.put(new JSONArray().put(i.keys).put(i.text));
        Prefs.get(c).edit().putString("shortcuts", a.toString()).apply();
    }

    /** Reads them again, after a backup was restored. */
    static void reload() { items = null; }
}
