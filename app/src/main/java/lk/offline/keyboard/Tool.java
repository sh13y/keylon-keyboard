package lk.offline.keyboard;

import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** The tools for the bar above the keys, in the order of the Toolbar screen. */
enum Tool {
    HOME("home", "Keylon", R.drawable.ic_logo),
    PRIVATE("private", "Private Mode", R.drawable.ic_private),
    TRANSLATE("translate", "Translator", R.drawable.ic_translate),
    EDITOR("editor", "Text Editor", R.drawable.ic_editor),
    FONTS("fonts", "Stylish Fonts", R.drawable.ic_fonts),
    CLIPBOARD("clipboard", "Clipboard", R.drawable.ic_clipboard),
    VOICE("voice", "Voice Typing", R.drawable.ic_voice),
    EMOJIS("emoji", "Emojis", R.drawable.ic_emoji),
    STICKERS("stickers", "Stickers", R.drawable.ic_stickers),
    LANGUAGE("language", "Language", R.drawable.ic_language),
    UNDO("undo", "Undo", R.drawable.ic_undo),
    REDO("redo", "Redo", R.drawable.ic_redo),
    LEFT("left", "Cursor Left", R.drawable.ic_left),
    RIGHT("right", "Cursor Right", R.drawable.ic_right),
    UP("up", "Cursor Up", R.drawable.ic_up),
    DOWN("down", "Cursor Down", R.drawable.ic_down),
    COPY("copy", "Copy", R.drawable.ic_copy),
    CUT("cut", "Cut", R.drawable.ic_cut),
    PASTE("paste", "Paste", R.drawable.ic_paste),
    SELECT_ALL("all", "Select All", R.drawable.ic_select_all),
    JOINED("joined", "Joined Letters", R.drawable.ic_joined),
    NUMBERS("numbers", "Number Pad", R.drawable.ic_numpad);

    static final int COLUMNS = 7, SLOTS = 14;
    private static final String FIRST = "home,private,translate,editor,fonts,clipboard,voice";

    final String id, title;
    final int icon;

    Tool(String id, String title, int icon) { this.id = id; this.title = title; this.icon = icon; }

    /** The two rows of the bar. An empty place is null; the first one is always the way into the app. */
    static List<Tool> bar(SharedPreferences p) {
        List<Tool> bar = new ArrayList<>();
        for (String id : p.getString("toolbar", FIRST).split(",", -1)) {
            Tool found = null;
            for (Tool t : values()) if (t.id.equals(id) && !bar.contains(t)) found = t;
            if (bar.size() < SLOTS) bar.add(found);
        }
        while (bar.size() < SLOTS) bar.add(null);
        bar.set(0, HOME);
        return bar;
    }

    static void save(SharedPreferences p, List<Tool> bar) {
        StringBuilder ids = new StringBuilder();
        for (Tool t : bar) ids.append(ids.length() == 0 && t == HOME ? "" : ",").append(t == null ? "" : t.id);
        p.edit().putString("toolbar", ids.toString()).apply();
    }
}
