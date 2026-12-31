package lk.offline.keyboard;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Your own words: the ones you add, and, if you switch learning on, the ones you repeat. Saved on this phone only. */
public final class WordLearner {
    private static final String PREFIX = "learned.";       // where builds before the redesign kept them
    private static final int MAX_WORDS = 1000, MIN_COUNT = 2, ADDED = 1000;

    private static final class Entry {
        final String word;
        int count;
        Entry(String word, int count) { this.word = word; this.count = count; }
    }

    private static TreeMap<String, Entry> words;           // by small letters
    private static Set<String> known;                      // words used often enough to suggest

    private WordLearner() {}

    private static SharedPreferences file(Context c) { return c.getSharedPreferences("words", Context.MODE_PRIVATE); }
    private static String key(String word) { return word.toLowerCase(Locale.ROOT); }

    static void moveFrom(Context c, SharedPreferences old, SharedPreferences.Editor clean) {
        SharedPreferences.Editor e = file(c).edit();
        for (Map.Entry<String, ?> item : old.getAll().entrySet()) {
            if (!item.getKey().startsWith(PREFIX)) continue;
            Entry entry = parse(item.getValue());
            if (entry != null) e.putString(key(entry.word), entry.count + "\n" + entry.word);
            clean.remove(item.getKey());
        }
        e.apply();
        words = null;
    }

    private static Entry parse(Object stored) {
        String[] parts = String.valueOf(stored).split("\n", 2);
        try {
            return parts.length == 2 && !parts[1].isEmpty() ? new Entry(parts[1], Integer.parseInt(parts[0])) : null;
        } catch (NumberFormatException damaged) {
            return null;
        }
    }

    private static TreeMap<String, Entry> load(Context c) {
        if (words == null) {
            Prefs.get(c);                                  // moves the words of an older build here first
            words = new TreeMap<>();
            known = null;
            for (Map.Entry<String, ?> item : file(c).getAll().entrySet()) {
                Entry entry = parse(item.getValue());
                if (entry != null) words.put(item.getKey(), entry);
            }
        }
        return words;
    }

    private static boolean worthKeeping(String word) {
        return word != null && word.length() >= 2 && word.length() <= 48 && word.codePoints().anyMatch(Character::isLetter);
    }

    private static void put(Context c, String word, int more) {
        Map<String, Entry> all = load(c);
        String key = key(word);
        Entry old = all.get(key);
        Entry entry = new Entry(word, Math.min((old == null ? 0 : old.count) + more, 2 * ADDED));
        all.put(key, entry);
        SharedPreferences.Editor e = file(c).edit().putString(key, entry.count + "\n" + word);
        if (all.size() > MAX_WORDS) {                      // forget the word used least
            String least = null;
            for (Map.Entry<String, Entry> item : all.entrySet())
                if (!item.getKey().equals(key) && (least == null || item.getValue().count < all.get(least).count)) least = item.getKey();
            all.remove(least);
            e.remove(least);
        }
        e.apply();
        known = null;
    }

    public static void learn(Context c, String word) { if (worthKeeping(word)) put(c, word, 1); }

    /** A word typed into the dictionary screen. Returns false if it can not be a word. */
    public static boolean add(Context c, String word) {
        if (!worthKeeping(word)) return false;
        put(c, word, ADDED);
        return true;
    }

    public static void remove(Context c, String word) {
        load(c).remove(key(word));
        file(c).edit().remove(key(word)).apply();
        known = null;
    }

    public static void clear(Context c) {
        load(c).clear();
        file(c).edit().clear().apply();
        known = null;
    }

    /** Words used at least twice, or added by hand. */
    public static synchronized Set<String> known(Context c) {
        load(c);
        if (known == null) {
            known = new HashSet<>();
            for (Entry entry : words.values()) if (entry.count >= MIN_COUNT) known.add(entry.word);
        }
        return known;
    }

    public static List<String> suggest(Context c, String prefix) {
        if (prefix == null || prefix.isEmpty()) return Collections.emptyList();
        String key = key(prefix);
        List<Entry> found = new ArrayList<>();
        for (Map.Entry<String, Entry> item : load(c).tailMap(key, false).entrySet()) {
            if (!item.getKey().startsWith(key)) break;
            if (item.getValue().count >= MIN_COUNT) found.add(item.getValue());
        }
        found.sort((a, b) -> a.count != b.count ? b.count - a.count : a.word.length() - b.word.length());
        return texts(found.subList(0, Math.min(3, found.size())));
    }

    /** Every word, in alphabetical order. */
    public static List<String> all(Context c) { return texts(load(c).values()); }

    private static List<String> texts(Collection<Entry> entries) {
        List<String> list = new ArrayList<>();
        for (Entry e : entries) list.add(e.word);
        return list;
    }

    // ---- backup ----

    static List<String> save(Context c) {
        List<String> list = new ArrayList<>();
        for (Entry e : load(c).values()) list.add(e.count + "\n" + e.word);
        return list;
    }

    static void restore(Context c, List<String> saved) {
        clear(c);
        SharedPreferences.Editor e = file(c).edit();
        for (String s : saved) {
            Entry entry = parse(s);
            if (entry != null && worthKeeping(entry.word)) e.putString(key(entry.word), entry.count + "\n" + entry.word);
        }
        e.apply();
        words = null;
    }
}
