package lk.offline.keyboard;

import java.util.ArrayList;
import java.util.List;

/** Clipboard history and pins. Held in memory only: gone when Android stops the keyboard. */
public final class Clips {
    private Clips() {}

    private static final int MAX = 20;
    private static final List<String> recent = new ArrayList<>();
    private static final List<String> pinned = new ArrayList<>();

    public static void add(String s) {
        if (s == null || s.trim().isEmpty() || s.length() > 5000 || pinned.contains(s)) return;
        recent.remove(s);
        recent.add(0, s);
        while (recent.size() > MAX) recent.remove(recent.size() - 1);
    }

    public static void togglePin(String s) {
        if (pinned.remove(s)) add(s);
        else if (pinned.size() < MAX) { recent.remove(s); pinned.add(0, s); }
    }

    public static boolean isPinned(String s) { return pinned.contains(s); }

    public static List<String> all() {
        List<String> list = new ArrayList<>(pinned);
        list.addAll(recent);
        return list;
    }

    /** Clears history; pinned items stay. */
    public static void clear() { recent.clear(); }
}
