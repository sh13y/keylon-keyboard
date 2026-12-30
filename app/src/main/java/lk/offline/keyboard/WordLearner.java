package lk.offline.keyboard;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Stores opt-in, on-device word counts and suggests words after repeated use. */
public final class WordLearner {
    private static final String PREFIX = "learned.";
    private static final int MAX_WORDS = 500;
    private static final int MIN_COUNT = 2;

    private WordLearner() {}

    public static void learn(Context context, String word) {
        if (word == null || word.length() < 2 || word.length() > 48 || !word.codePoints().anyMatch(Character::isLetter)) return;
        SharedPreferences prefs = Prefs.get(context);
        String key = PREFIX + word.toLowerCase(Locale.ROOT);
        String stored = prefs.getString(key, "0\n" + word);
        String[] parts = stored.split("\n", 2);
        int count;
        try {
            count = Integer.parseInt(parts[0]);
        } catch (NumberFormatException invalid) {
            count = 0;
        }
        prefs.edit().putString(key, Math.min(count + 1, 1000) + "\n" + word).apply();
        trim(prefs);
    }

    public static List<String> suggest(Context context, String prefix) {
        if (prefix == null || prefix.isEmpty()) return Collections.emptyList();
        String needle = prefix.toLowerCase(Locale.ROOT);
        List<Entry> matches = new ArrayList<>();
        for (Map.Entry<String, ?> item : Prefs.get(context).getAll().entrySet()) {
            if (!item.getKey().startsWith(PREFIX) || !(item.getValue() instanceof String)) continue;
            Entry entry = parse((String) item.getValue());
            if (entry != null && entry.count >= MIN_COUNT
                    && item.getKey().substring(PREFIX.length()).startsWith(needle)
                    && !item.getKey().substring(PREFIX.length()).equals(needle)) {
                matches.add(entry);
            }
        }
        matches.sort(Comparator.comparingInt((Entry entry) -> entry.count).reversed()
                .thenComparingInt(entry -> entry.word.length()));
        List<String> words = new ArrayList<>();
        for (int i = 0; i < matches.size() && i < 3; i++) words.add(matches.get(i).word);
        return words;
    }

    public static void clear(Context context) {
        SharedPreferences prefs = Prefs.get(context);
        SharedPreferences.Editor edit = prefs.edit();
        for (String key : prefs.getAll().keySet()) if (key.startsWith(PREFIX)) edit.remove(key);
        edit.apply();
    }

    private static void trim(SharedPreferences prefs) {
        List<Map.Entry<String, ?>> entries = new ArrayList<>();
        for (Map.Entry<String, ?> item : prefs.getAll().entrySet())
            if (item.getKey().startsWith(PREFIX) && item.getValue() instanceof String) entries.add(item);
        if (entries.size() <= MAX_WORDS) return;
        entries.sort(Comparator.comparingInt(item -> {
            Entry entry = parse((String) item.getValue());
            return entry == null ? 0 : entry.count;
        }));
        SharedPreferences.Editor edit = prefs.edit();
        for (int i = 0; i < entries.size() - MAX_WORDS; i++) edit.remove(entries.get(i).getKey());
        edit.apply();
    }

    private static Entry parse(String stored) {
        String[] parts = stored.split("\n", 2);
        if (parts.length != 2) return null;
        try {
            return new Entry(parts[1], Integer.parseInt(parts[0]));
        } catch (NumberFormatException invalid) {
            return null;
        }
    }

    private static final class Entry {
        final String word;
        final int count;

        Entry(String word, int count) {
            this.word = word;
            this.count = count;
        }
    }
}
