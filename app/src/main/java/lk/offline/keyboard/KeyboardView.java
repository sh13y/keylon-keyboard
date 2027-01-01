package lk.offline.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.SparseArray;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.widget.OverScroller;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The whole keyboard, drawn on one canvas. Positions are given in units: the keyboard is 1440 units wide on every phone.
 * It draws and it notices touches. What a touch does to the text is up to its {@link Listener}.
 */
public class KeyboardView extends View {

    interface Listener {
        void onLetter(String letter);               // a letter key: goes through Sinhala composing
        void onText(String text);                   // a sign, a digit, an emoji
        void onKey(int code);
        void onCursor(int right, int down);
        void onSuggestion(Suggestion chosen);
        void onClip(String text);
        void onSticker(int number);
    }

    static final int SHIFT = 1, DELETE = 2, SYMBOLS = 3, EMOJI = 4, LANG = 5, SPACE = 6, ENTER = 8, ABC = 9, PAGE = 10, NUMPAD = 11, NEW_LINE = 12, PICKER = 13,
            DELETE_WORD = 20, DELETE_ALL = 21, PASTE_LAST = 22, RESTORE = 23, VOICE = 24,
            E_LEFT = 30, E_RIGHT = 31, E_UP = 32, E_DOWN = 33, E_HOME = 34, E_END = 35, E_ALL = 36, E_COPY = 37, E_CUT = 38, E_PASTE = 39, E_SELECT = 40, E_UNDO = 41, E_REDO = 42,
            FIND = 50, CLIP_CLEAR = 51, CLOSE_STRIP = 52, CLEAR_QUERY = 53, TITLE = 54, STICKER_TEXT = 55, JOIN = 56, NUMBER = 57,
            CLIP_SWITCH = 58, CLIP_DELETE = 59, SHOW_EMOJI = 60, SHOW_STICKERS = 61,
            TOOL = 100, TAB = 200, CLIP = 300, PIN = 400, FONT = 500, STICKER = 600;

    static final int LETTERS = 0, SYMBOL_PAGE = 1, EMOJI_PAGE = 2, EDIT_PAGE = 3, NUM_PAGE = 4, CLIP_PAGE = 5, SEARCH_PAGE = 6, FONT_PAGE = 7, STICKER_PAGE = 8;

    private static final float W = 1440, H = 950, BAR = 178, FIRST = 196, PITCH = 191, KEY_W = 126, KEY_H = 150, COLUMN = 144,
            NUMBER_ROW = 132, QUERY_ROW = 128, TAB_W = 159.2f, GAP = 38, LINE = 79.2f;

    private final Listener listener;                // null: this is only a picture of the keyboard
    private final Feedback feedback;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final Rect ink = new Rect();
    private final SparseArray<Drawable> icons = new SparseArray<>();
    private final Typeface sans, bold;

    private static final int[] TABS = {R.drawable.ic_tab_clock, R.drawable.ic_tab_smileys, R.drawable.ic_tab_people, R.drawable.ic_tab_nature, R.drawable.ic_tab_food,
            R.drawable.ic_tab_travel, R.drawable.ic_tab_activity, R.drawable.ic_tab_objects, R.drawable.ic_tab_signs, R.drawable.ic_tab_flags};

    /** Shown among the clips until the first one was held down. */
    private static final String[][] TIPS = {
        {"Everything you copy is kept here. Tap it to write it again.", "Hold a clip down to pin it or to delete it.", "Pinned clips stay on top and are saved on this phone."},
        {"ඔබ copy කරන හැම දෙයක්ම මෙතන තියෙනවා. ආයෙත් ලියන්න එක tap කරන්න.", "Clip එකක් ඔබාගෙන ඉන්න: pin කරන්න හෝ මකන්න පුළුවන්.", "Pin කළ clips උඩින්ම තියෙනවා, phone එකේ save වෙනවා."}
    };

    // settings
    private Theme theme;
    private Typeface emojiFont;
    private boolean emojiPack;
    private float gapX, gapY;
    private int height = 100, padLeft, padRight, padBottom, longPressMs = 250;
    private boolean numberRow, rowOfEmoji, popups = true, emojiKey = true;
    private Set<String> off = Collections.emptySet();               // gestures that are switched off
    private List<Tool> bar = new ArrayList<>();
    private final List<Integer> layouts = new ArrayList<>();

    // state
    private int page = LETTERS, symbolPage, layout = Layouts.ENGLISH, shift, fontStyle, action = EditorInfo.IME_ACTION_DONE;
    private boolean manualShift, numeric, phone, secret, incognito, joined, selecting;
    private long lastShiftTap;
    private String typed = "", query = "";
    private List<Suggestion> suggestions = Collections.emptyList();
    private boolean stripClosed;
    private int toolPage, group;
    private String held;                                             // the clip that shows its two buttons

    // what is on the screen
    private final List<Key> keys = new ArrayList<>(), list = new ArrayList<>(), strip = new ArrayList<>();
    private float kx = 1, ky = 1, u = 1, left;
    private float[] rows = {0};
    private int keysHeight, inset;
    private float listTop, listBottom, listHeight, scroll, stripWidth, stripX;
    private List<String> clips = new ArrayList<>(), recentEmoji = new ArrayList<>();
    private String flash;
    private long flashUntil;

    KeyboardView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        feedback = new Feedback(context);
        text.setTextAlign(Paint.Align.CENTER);
        sans = Ui.keyFont(context, 400);
        bold = Ui.keyFont(context, 600);
        text.setTypeface(sans);
        scroller = new OverScroller(context);
        applySettings(Prefs.get(context));
    }

    // ---- settings and state ----

    void applySettings(SharedPreferences p) {
        theme = Theme.current(getContext());
        gapX = p.getInt("gapX", 8) - 8;
        gapY = p.getInt("gapY", 8) - 8;
        height = p.getInt("height", 100);
        padLeft = p.getInt("padLeft", 0);
        padRight = p.getInt("padRight", 0);
        padBottom = p.getInt("padBottom", 0);
        numberRow = p.getBoolean("numberRow", false);
        rowOfEmoji = p.getBoolean("rowOfEmoji", false);
        popups = p.getBoolean("popup", true);
        longPressMs = p.getInt("longPress", 250);
        emojiKey = p.getBoolean("emojiKey", true);
        off = p.getStringSet("gesturesOff", Collections.emptySet());
        bar = Tool.bar(p);
        emojiFont = Ui.emojiFont(getContext());
        emojiPack = EmojiPacks.chosen(getContext()) != null;
        layouts.clear();
        if (p.getBoolean("phonetic", true)) layouts.add(Layouts.SINGLISH);
        if (p.getBoolean("wijesekara", false)) layouts.add(Layouts.WIJESEKARA);
        if (p.getBoolean("english", true)) layouts.add(Layouts.ENGLISH);
        if (layouts.isEmpty()) layouts.add(Layouts.ENGLISH);
        if (!layouts.contains(layout)) layout = layouts.get(0);
        if (listener != null) feedback.apply(p);
        requestLayout();
        refresh();
    }

    /** For the pictures of the keyboard in the app. */
    void show(Theme t, int layout) {
        if (t != null) theme = t;
        this.layout = layout;
        refresh();
    }

    void refresh() {
        build();
        invalidate();
    }

    void setPage(int p) {
        cancelTouch();
        scroller.forceFinished(true);
        page = p;
        symbolPage = 0;
        scroll = stripX = 0;
        group = 0;
        held = null;
        query = "";
        selecting = false;
        if (p == EMOJI_PAGE || p == SEARCH_PAGE) recentEmoji = Emoji.recent(getContext());      // a copy: they must not jump while you tap
        if (p != STICKER_PAGE) Stickers.free();
        refresh();
    }

    int page() { return page; }
    int layout() { return layout; }
    Theme theme() { return theme; }
    boolean sinhala() { return layout != Layouts.ENGLISH; }
    boolean offers(int l) { return layouts.contains(l); }

    void setLayout(int l) {
        if (!layouts.contains(l)) return;
        layout = l;
        shift = 0;
        manualShift = false;
        refresh();
    }

    void switchLayout(int step) {
        int n = layouts.size(), at = layouts.indexOf(layout);
        setLayout(layouts.get(((at + step) % n + n) % n));
    }

    private int nextLayout() { return layouts.get((layouts.indexOf(layout) + 1) % layouts.size()); }

    void setField(boolean numeric, boolean phone, boolean secret, int action) {
        this.numeric = numeric;
        this.phone = phone;
        this.secret = secret;
        this.action = action;
        typed = "";
        suggestions = Collections.emptyList();
        stripClosed = false;
    }

    void setIncognito(boolean on) { incognito = on; refresh(); }
    boolean incognito() { return incognito; }
    int fontStyle() { return fontStyle; }
    boolean selecting() { return selecting; }
    void toggleJoined() { joined = !joined; refresh(); }
    void toggleSelecting() { selecting = !selecting; refresh(); }

    /** @param typed the letters of the unfinished Sinhala word: keys that would combine with them show the result */
    void setSuggestions(List<Suggestion> next, String typed) {
        if (next.equals(suggestions) && typed.equals(this.typed)) return;
        if (!typed.equals(this.typed) && !typed.isEmpty()) stripClosed = false;
        suggestions = next;
        this.typed = typed;
        if (page != EMOJI_PAGE) stripX = 0;
        refresh();
    }

    /** Shows a short message on the keys. */
    void flash(String message) {
        flash = message;
        flashUntil = SystemClock.uptimeMillis() + 1100;
        invalidate();
    }

    // ---- shift ----

    void tapShift() {
        long now = SystemClock.uptimeMillis();
        if (shift == 2) shift = 0;
        else if (now - lastShiftTap <= 400) shift = 2;
        else shift = shift == 1 ? 0 : 1;
        manualShift = true;
        lastShiftTap = shift == 0 && now - lastShiftTap <= 400 ? 0 : now;
        refresh();
    }

    void capsLock() { shift = shift == 2 ? 0 : 2; manualShift = true; refresh(); }

    void consumeShift() {
        manualShift = false;
        lastShiftTap = 0;
        if (shift == 1) { shift = 0; refresh(); }
    }

    void setAutoShift(boolean on) {
        if (!manualShift && shift != 2 && shift != (on ? 1 : 0)) {
            shift = on ? 1 : 0;
            refresh();
        }
    }

    boolean capsLocked() { return shift == 2; }

    // ---- size ----

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        DisplayMetrics m = getResources().getDisplayMetrics();
        float natural = width / W * units() * height / 100f, most = m.heightPixels * (m.widthPixels > m.heightPixels ? 0.56f : 0.62f);
        keysHeight = Math.round(listener == null ? natural : Math.min(natural, most));
        setMeasuredDimension(width, keysHeight + Math.round(padBottom * m.density) + inset);
    }

    private float units() { return H + (numberRow ? NUMBER_ROW : 0); }

    @Override public WindowInsets onApplyWindowInsets(WindowInsets insets) {
        int b = insets.getSystemWindowInsetBottom();
        if (b != inset) { inset = b; requestLayout(); }
        return insets;
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) { build(); }

    // ---- building the page ----

    private Key place(List<Key> to, float x, float y, float w, float h) {
        Key k = new Key(left + x * kx, y * ky, left + (x + w) * kx, (y + h) * ky);
        to.add(k);
        return k;
    }

    private Key add(float x, float y, float w, float h) { return place(keys, x, y, w, h); }
    private Key delete(float x, float y, float w, float h) { return add(x, y, w, h).code(DELETE).icon(R.drawable.ic_delete).flat().special(); }

    private void build() {
        if (getWidth() == 0 && keysHeight == 0) return;
        float density = getResources().getDisplayMetrics().density;
        left = padLeft * density;
        kx = Math.max(1, getWidth() - left - padRight * density) / W;
        u = Math.min(kx, keysHeight / units());
        float extra = page == LETTERS && numberRow ? NUMBER_ROW : page == SEARCH_PAGE ? QUERY_ROW : 0;
        ky = keysHeight / (H + extra);
        rows = extra == 0 ? new float[5] : new float[6];
        for (int i = 1; i < rows.length; i++)
            rows[i] = (extra > 0 && i == 1 ? BAR + 2 : FIRST + extra - 20 + (i - (extra > 0 ? 2 : 1)) * PITCH) * ky;
        keys.clear();
        list.clear();
        strip.clear();
        listHeight = 0;
        listTop = BAR;
        listBottom = H;
        switch (page) {
            case LETTERS:
                buildBar();
                if (numberRow) buildNumberRow();
                buildLetters(FIRST + extra);
                bottomRow(FIRST + extra + 3 * PITCH);
                break;
            case SEARCH_PAGE: buildSearch(FIRST + extra); break;
            case SYMBOL_PAGE: buildBar(); buildSymbols(); break;
            case NUM_PAGE: buildBar(); buildNumpad(); break;
            case EDIT_PAGE: buildEdit(); break;
            case EMOJI_PAGE: buildEmoji(); break;
            case CLIP_PAGE: buildClips(); break;
            case FONT_PAGE: buildFonts(); break;
            case STICKER_PAGE: buildStickers(); break;
        }
        scroll = Math.max(0, Math.min(scroll, mostScroll()));
        if (down != null) down = same(down);
    }

    /** The key at the same place after the page was built again: the finger may still be on it. */
    private Key same(Key old) {
        for (List<Key> l : Arrays.asList(keys, list, strip))
            for (Key k : l) if (k.r.equals(old.r) && k.code == old.code) return k;
        return old;
    }

    private boolean stripOpen() {
        return !stripClosed && !suggestions.isEmpty() && (page == LETTERS || page == SYMBOL_PAGE || page == NUM_PAGE);
    }

    private boolean joinedOpen() { return joined && sinhala() && page == LETTERS; }

    private void buildBar() {
        if (joinedOpen()) {
            int n = Layouts.JOINED.length;
            float w = (W - 120) / n;
            for (int i = 0; i < n; i++) {
                String s = Layouts.JOINED[i];
                add(8 + i * w, 21, w - 10, 136).label(s.equals("\u200D") ? "ZWJ" : s, s.length() == 1 ? 36 : 56).code(JOIN);
            }
            add(W - 110, 0, 110, BAR).code(TOOL + Tool.JOINED.ordinal()).icon(R.drawable.ic_close).flat();
        } else if (stripOpen()) {
            add(0, 0, 96, BAR).code(CLOSE_STRIP).icon(R.drawable.ic_next).flat();
            float x = 0, room = W - 104, wide = 0;
            float[] widths = new float[suggestions.size()];
            for (int i = 0; i < widths.length; i++) {
                Suggestion s = suggestions.get(i);
                text.setTypeface(s.main ? bold : sans);
                text.setTextSize(58 * u);
                widths[i] = Math.max(150, Math.min(620, text.measureText(shown(s)) / kx + 76));
                wide += widths[i];
            }
            text.setTypeface(sans);
            float more = Math.max(0, room - wide) / widths.length;
            for (int i = 0; i < widths.length; i++) {
                Suggestion s = suggestions.get(i);
                place(strip, 104 + x, 8, widths[i] + more, BAR - 16).label(shown(s), 58).code(i).flat().on(s.main);
                x += widths[i] + more;
            }
            stripWidth = (x - room) * kx;
        } else {
            for (int i = 0; i < Tool.COLUMNS; i++) {
                Tool t = bar.get((twoPages() ? toolPage : 0) * Tool.COLUMNS + i);
                if (t != null) add(98 + i * 207 - 100, 0, 200, BAR).code(TOOL + t.ordinal())
                        .icon(t == Tool.PRIVATE && incognito ? R.drawable.ic_private_on : t.icon).size(78).flat().on(isOn(t));
            }
        }
    }

    private static String shown(Suggestion s) {
        return s.kind == Suggestion.SUM ? "=  " + s.text.replaceFirst("^ = ", "") : s.kind == Suggestion.TYPED ? "“" + s.text + "”" : s.text.replace('\n', ' ');
    }

    private boolean twoPages() {
        for (int i = Tool.COLUMNS; i < Tool.SLOTS; i++) if (bar.get(i) != null) return true;
        return false;
    }

    private boolean isOn(Tool t) {
        return t == Tool.PRIVATE && incognito || t == Tool.FONTS && fontStyle > 0 && !sinhala() || t == Tool.JOINED && joined;
    }

    private void buildNumberRow() {
        List<String> recent = rowOfEmoji ? Emoji.recent(getContext()) : null;
        for (int i = 0; i < 10; i++) {
            String s = recent == null ? String.valueOf((i + 1) % 10) : i < recent.size() ? recent.get(i) : null;
            if (s == null) continue;
            Key k = add(9 + i * COLUMN, BAR + 8, KEY_W, NUMBER_ROW - 24).label(s, recent == null ? 62 : 70).code(NUMBER);
            if (recent == null) k.more(Layouts.symbolMore(s)); else k.flat();
            k.hint = null;
        }
    }

    private void buildLetters(float top) {
        if (layout == Layouts.WIJESEKARA) {
            String[][] w = shift > 0 ? Wijesekara.SHIFTED : Wijesekara.KEYS;
            float pitch = W / 11;
            for (int r = 0; r < 3; r++)
                for (int i = 0; i < w[r].length; i++) {
                    Key k = r < 2 ? add(9 + i * COLUMN, top + r * PITCH, KEY_W, KEY_H) : add((i + 1) * pitch + 6, top + 2 * PITCH, pitch - 12, KEY_H);
                    k.label(w[r][i], 74).more(Layouts.more(layout, r, i, numberRow, shift > 0));
                }
            shiftKey(6, top + 2 * PITCH, pitch - 12);
            delete(10 * pitch + 6, top + 2 * PITCH, pitch - 12, KEY_H);
            return;
        }
        float[] from = {9, 81, 225};
        for (int r = 0; r < 3; r++)
            for (int i = 0; i < Layouts.LATIN[r].length(); i++) {
                String letter = Layouts.LATIN[r].substring(i, i + 1);
                if (shift > 0) letter = letter.toUpperCase(Locale.ROOT);
                Key k = add(from[r] + i * COLUMN, top + r * PITCH, KEY_W, KEY_H).label(letter, 86).more(Layouts.more(layout, r, i, numberRow, shift > 0));
                if (layout != Layouts.SINGLISH) continue;
                String meaning = Translit.meaning(letter);           // z has none: it waits for its partner, zg = ඟ
                if (meaning != null) { k.hint = meaning; k.more = first(meaning, k.more); }
                String combined = typed.isEmpty() ? null : Translit.combination(typed, letter);
                if (combined != null) { k.hint = combined; k.on = true; }
            }
        shiftKey(20, top + 2 * PITCH, 184);
        delete(1236, top + 2 * PITCH, 184, KEY_H);
    }

    /** The choices with this one in front. */
    private static String[] first(String wanted, String[] all) {
        Set<String> set = new LinkedHashSet<>();
        set.add(wanted);
        Collections.addAll(set, all);
        return set.toArray(new String[0]);
    }

    private void shiftKey(float x, float y, float w) {
        add(x, y, w, KEY_H).code(SHIFT).icon(shift == 0 ? R.drawable.ic_shift : shift == 1 ? R.drawable.ic_shift_on : R.drawable.ic_caps).size(shift == 2 ? 72 : 84).flat().special().on(shift == 2);
    }

    private void bottomRow(float y) {
        boolean search = page == SEARCH_PAGE, letters = page == LETTERS || search;
        Key mode = add(20, y, 184, KEY_H).flat().special();
        if (search || !letters) mode.code(ABC).label("ABC", 54);
        else if (numeric) mode.code(NUMPAD).label("123", 54);
        else mode.code(SYMBOLS).icon(R.drawable.ic_symbols);
        if (emojiKey) add(212, y, 150, KEY_H).code(EMOJI).icon(R.drawable.ic_smile).size(73).flat().special().more(new String[] {",", "’", "\"", ":", ";", "!", "?"});
        else add(212, y, 150, KEY_H).label(",", 70).flat().special().more(new String[] {"’", "\"", ":", ";", "!", "?"});
        float x = 369;
        if (layouts.size() > 1) {
            add(x, y, KEY_W, KEY_H).code(LANG).label(Layouts.BADGE[nextLayout()], nextLayout() == Layouts.WIJESEKARA ? 46 : 54);
            x += COLUMN;
        }
        add(x, y, 1071 - x, KEY_H).code(SPACE).label(Layouts.NAME[layout], 56);
        add(1085, y, 140, KEY_H).label(".", 80).flat().special().more(Layouts.period(sinhala()));
        add(1236, y, 184, KEY_H).code(ENTER).icon(enterIcon()).flat().special();
    }

    private int enterIcon() {
        switch (page == SEARCH_PAGE ? EditorInfo.IME_ACTION_DONE : action) {
            case EditorInfo.IME_ACTION_SEARCH: return R.drawable.ic_search;
            case EditorInfo.IME_ACTION_SEND: return R.drawable.ic_send;
            case EditorInfo.IME_ACTION_GO: case EditorInfo.IME_ACTION_NEXT: return R.drawable.ic_go;
            case EditorInfo.IME_ACTION_DONE: return R.drawable.ic_done;
            default: return R.drawable.ic_newline;
        }
    }

    private void buildSymbols() {
        String[][] s = symbolPage == 0 ? Layouts.SYMBOLS_1 : Layouts.SYMBOLS_2;
        for (int r = 0; r < 3; r++)
            for (int i = 0; i < s[r].length; i++)
                add((r == 2 ? 225 : 9) + i * COLUMN, FIRST + r * PITCH, KEY_W, KEY_H).label(s[r][i], 72).more(Layouts.symbolMore(s[r][i]));
        add(20, FIRST + 2 * PITCH, 184, KEY_H).code(PAGE).label(symbolPage == 0 ? "1/2" : "2/2", 54).flat().special();
        delete(1236, FIRST + 2 * PITCH, 184, KEY_H);
        bottomRow(FIRST + 3 * PITCH);
    }

    private void buildNumpad() {
        String[][] n = {{"+", "1", "2", "3"}, {"-", "4", "5", "6"}, {phone ? "(" : "*", "7", "8", "9"}, {"", phone ? "*" : ".", "0", phone ? "#" : ","}};
        String[][] more = {{"±"}, {"–", "—"}, phone ? new String[] {")"} : new String[] {"/", "(", ")", "%"}, null};
        for (int r = 0; r < 4; r++) {
            float y = 190 + r * 188;
            for (int i = r == 3 ? 1 : 0; i < 4; i++) {
                Key k = i == 0 ? add(9, y, 230, 166) : add(257 + (i - 1) * 314, y, 296, 166);
                k.label(n[r][i], i > 0 && r < 3 || i == 2 ? 92 : 72);
                if (i == 0) k.more(more[r]).special();
            }
        }
        delete(1201, 190, 230, 166).cap = true;
        Key space = add(1201, 378, 230, 166).code(SPACE).label("␣", 72).special();
        add(1201, 566, 230, 166).label(phone ? "." : "=", 72).special();
        add(1201, 754, 230, 166).code(ENTER).icon(enterIcon()).special();
        add(9, 754, 230, 166).code(ABC).label("ABC", 54).special();
        space.hint = null;
    }

    /** The top of a page that has no toolbar: a way back, and what this is. */
    private void header(String s) {
        back();
        add(172, 0, 1020, BAR).code(TITLE).label(s, 72).flat();
    }

    private void back() { add(0, 0, 158, BAR).code(ABC).icon(R.drawable.ic_back_circle).size(76).flat(); }

    private void buildEdit() {
        header("Text Editor");
        edit(0, 260, 212, E_UP, R.drawable.ic_step_up, "");
        edit(1, 24, 212, E_LEFT, R.drawable.ic_step_left, "");
        edit(1, 260, 212, E_SELECT, 0, "Select").on(selecting);
        edit(1, 498, 212, E_RIGHT, R.drawable.ic_step_right, "");
        edit(2, 260, 212, E_DOWN, R.drawable.ic_step_down, "");
        edit(3, 24, 326, E_HOME, R.drawable.ic_step_home, "");
        edit(3, 382, 328, E_END, R.drawable.ic_step_end, "");
        edit(0, 770, 306, E_COPY, 0, "COPY");
        edit(0, 1108, 306, E_CUT, 0, "CUT");
        edit(1, 770, 306, E_PASTE, 0, "PASTE");
        edit(1, 1108, 306, E_ALL, 0, "Select All");
        edit(2, 770, 306, E_UNDO, 0, "UNDO");
        edit(2, 1108, 306, E_REDO, 0, "REDO");
        delete(770, FIRST + 3 * PITCH, 306, KEY_H);
        add(1108, FIRST + 3 * PITCH, 306, KEY_H).code(ENTER).icon(enterIcon()).flat().special();
    }

    private Key edit(int row, float x, float w, int code, int icon, String name) {
        return add(x, FIRST + row * PITCH, w, KEY_H).code(code).icon(icon).label(name, icon == 0 ? 56 : 84);
    }

    /** The bottom row of the emoji and the stickers. */
    private void emojiRow() {
        float y = FIRST + 3 * PITCH;
        add(20, y, 172, KEY_H).code(ABC).label("A", 80).flat().special();
        add(446, y + 11, 257, 128).code(SHOW_EMOJI).label("Emojis", 56).flat();
        add(711, y + 11, 276, 128).code(SHOW_STICKERS).label("Stickers", 56).flat();
        delete(1236, y, 184, KEY_H);
    }

    /** The place for the keys, in pixels. */
    private float room() { return getWidth() - left - padRight * getResources().getDisplayMetrics().density; }

    private int columns(float width) { return Math.max(1, Math.round(room() / (width * u))); }

    /** One place in a grid that fills the width. */
    private Key cell(int i, int columns, float side, float top, float height, float gap) {
        float w = (room() - 2 * side) / columns, x = left + side + i % columns * w, y = top + i / columns * height;
        Key k = new Key(x + gap, y + gap, x + w - gap, y + height - gap);
        list.add(k);
        listHeight = Math.max(listHeight, y + height);
        return k;
    }

    private void buildEmoji() {
        back();
        listBottom = 764;
        place(strip, TAB_W, 0, TAB_W, BAR).code(FIND).icon(R.drawable.ic_search).size(84);
        for (int g = 0; g < TABS.length; g++) place(strip, (g + 2) * TAB_W, 0, TAB_W, BAR).code(TAB + g).icon(TABS[g]).size(76);
        stripWidth = ((TABS.length + 2) * TAB_W - W) * kx;
        int size = group == 0 ? recentEmoji.size() : Emoji.group(group).size(), columns = columns(180);
        for (int i = 0; i < size; i++)
            cell(i, columns, 18 * u, -10 * u, 175.5f * u, 8 * u).flat().label(group == 0 ? recentEmoji.get(i) : Emoji.group(group).get(i).emoji, 91).code = EMOJI;
        emojiRow();
    }

    /** Shows another group of emoji and brings its tab into view. */
    private void openGroup(int g) {
        if (g < 0 || g >= TABS.length) return;
        group = g;
        scroller.forceFinished(true);
        scroll = 0;
        float x = (g + 2) * TAB_W * kx, side = 0.6f * TAB_W * kx;
        stripX = Math.max(x + TAB_W * kx + side - W * kx, Math.min(x - TAB_W * kx - side, stripX));
        stripX = Math.max(0, Math.min(Math.max(0, stripWidth), stripX));
        refresh();
    }

    private void buildClips() {
        SharedPreferences p = Prefs.get(getContext());
        boolean keeping = p.getBoolean("clipOn", true);
        header(keeping ? "Clipboard : ON" : "Clipboard : OFF");
        add(1230, 0, 200, BAR).code(CLIP_SWITCH).flat().on(keeping);
        clips = Clips.all(getContext());
        if (held != null && !clips.contains(held)) held = null;
        float[] bottom = new float[columns(720)];
        Arrays.fill(bottom, (FIRST - BAR) * u);
        boolean loose = false;
        for (int i = 0; i < clips.size(); i++) {
            String clip = clips.get(i);
            boolean pinned = Clips.isPinned(getContext(), clip);
            loose |= !pinned;
            Key k = card(clip, bottom, pinned).code(CLIP + i);
            if (clip.equals(held)) {
                k.block = null;
                half(k, 0).code(PIN + i).icon(pinned ? R.drawable.ic_pin : R.drawable.ic_pinned).label(pinned ? "Unpin" : "Pin", 56);
                half(k, 1).code(CLIP_DELETE).icon(R.drawable.ic_trash).label("Delete", 56);
            } else if (pinned) {
                Key pin = new Key(k.r.right - 100 * u, k.r.top, k.r.right, k.r.top + 100 * u).code(PIN + i).icon(R.drawable.ic_pinned).size(65).flat();
                list.add(pin);
            }
        }
        if (clips.isEmpty() || !p.getBoolean("clipHeld", false)) for (String tip : TIPS[sinhala() ? 1 : 0]) card(tip, bottom, false).code(TITLE);
        for (float b : bottom) listHeight = Math.max(listHeight, b);
        if (loose) {
            list.add(new Key(left + GAP * u, listHeight, left + room() - GAP * u, listHeight + 130 * u).code(CLIP_CLEAR).label(Clips.isPinned(getContext(), clips.get(0)) ? "Delete all that are not pinned" : "Delete all", 50).flat());
            listHeight += 130 * u + GAP * u;
        }
    }

    /** A card as high as its text, in the shortest column. */
    private Key card(String s, float[] bottom, boolean pin) {
        int at = 0;
        for (int i = 1; i < bottom.length; i++) if (bottom[i] < bottom[at] - 1) at = i;
        float gap = GAP * u, w = (room() - gap * (bottom.length + 1)) / bottom.length, x = left + gap + at * (w + gap);
        TextPaint p = new TextPaint(text);
        p.setTypeface(sans);
        p.setTextSize(56 * u);
        p.setTextAlign(Paint.Align.LEFT);
        Paint.FontMetricsInt m = p.getFontMetricsInt();
        s = s.trim();
        StaticLayout block = StaticLayout.Builder.obtain(s, 0, Math.min(400, s.length()), p, Math.max(1, (int) (w - (pin ? 130 : 62) * u)))
                .setLineSpacing(LINE * u - (m.descent - m.ascent), 1).setMaxLines(6).setEllipsize(TextUtils.TruncateAt.END).setIncludePad(false).build();
        Key k = new Key(x, bottom[at], x + w, bottom[at] + (58.4f + LINE * block.getLineCount()) * u);
        k.block = block;
        k.card = true;
        list.add(k);
        bottom[at] = k.r.bottom + gap;
        return k;
    }

    /** The left or the right half of a clip, as a button. */
    private Key half(Key k, int side) {
        float middle = k.r.centerX();
        Key h = new Key(side == 0 ? k.r.left : middle, k.r.top, side == 0 ? middle : k.r.right, k.r.bottom).flat();
        list.add(h);
        return h;
    }

    private void buildFonts() {
        header("Stylish Fonts");
        for (int i = 0; i < EnglishFonts.count(); i++)
            cell(i, columns(480), 14 * u, 9 * u, 172 * u, 9 * u).code(FONT + i).label(EnglishFonts.preview(i), 54).on(i == fontStyle).hint = EnglishFonts.name(i);
        listHeight += 20 * u;
    }

    private void buildStickers() {
        header("Stickers");
        listBottom = 764;
        add(800, 26, 602, 126).code(STICKER_TEXT).label("Make one from my text", 46);
        for (int i = 0; i < Stickers.count(); i++) cell(i, columns(480), 14 * u, 6 * u, 300 * u, 10 * u).code(STICKER + i);
        emojiRow();
    }

    private void buildSearch(float top) {
        List<String> found = query.trim().isEmpty() ? recentEmoji : found();
        for (int i = 0; i < found.size() && i < 60; i++) place(strip, i * 170, 0, 170, BAR).label(found.get(i), 92).code(EMOJI).flat();
        stripWidth = (Math.min(60, found.size()) * 170 - W) * kx;
        if (found.isEmpty()) add(0, 0, W, BAR).code(TITLE).label("Nothing found", 50).flat();
        add(24, BAR + 6, W - 48, QUERY_ROW - 22).code(TITLE).label(query.isEmpty() ? "Search emoji:  smile, tea, අලියා" : query, 52);
        if (!query.isEmpty()) add(W - 170, BAR + 6, 146, QUERY_ROW - 22).code(CLEAR_QUERY).icon(R.drawable.ic_close).flat();
        buildLetters(top);
        bottomRow(top + 3 * PITCH);
    }

    /** English words are searched as typed. With a Sinhala keyboard the Sinhala readings are searched as well. */
    private List<String> found() {
        if (query.trim().isEmpty()) return Collections.emptyList();
        if (layout == Layouts.WIJESEKARA) return Emoji.search(Wijesekara.convert(query));
        Set<String> all = new LinkedHashSet<>(Emoji.search(query));
        if (layout == Layouts.SINGLISH) for (String s : Translit.readings(query)) all.addAll(Emoji.search(s.endsWith("\u0DCA") ? s.substring(0, s.length() - 1) : s));
        return new ArrayList<>(all);
    }

    // ---- drawing ----

    @Override protected void onDraw(Canvas c) {
        long ms = SystemClock.uptimeMillis();
        theme.drawBack(getContext(), c, getWidth(), getHeight(), rows, ms);
        boolean blank = mode == Mode.CURSOR;
        if (!list.isEmpty()) {
            c.save();
            c.clipRect(0, listTop * ky, getWidth(), listBottom * ky);
            c.translate(mode == Mode.PAGES ? slide : 0, listTop * ky - scroll);
            float from = scroll - 10, to = scroll + (listBottom - listTop) * ky + 10;
            for (Key k : list) if (k.r.bottom > from && k.r.top < to) draw(c, k, ms);
            c.restore();
        }
        if (!strip.isEmpty()) drawStrip(c, ms);
        c.save();
        for (Key k : keys) {
            boolean tool = k.r.bottom <= BAR * ky + 1;
            if (blank && !tool) continue;
            float slide = tool && k.code >= TOOL && k.code < TAB ? toolSlide : k.code == NUMBER ? numberSlide : 0;
            c.translate(slide, 0);
            draw(c, k, ms);
            c.translate(-slide, 0);
        }
        c.restore();
        if (blank) drawCursorPad(c);
        else if (mode == Mode.CHOOSE) drawChoices(c);
        else if (popups && !secret && mode == Mode.KEY && down != null && !moved && down.code == 0 && page != NUM_PAGE) drawPopup(c);
        if (flash != null && ms < flashUntil) drawFlash(c, (flashUntil - ms) / 250f);
        if (theme.moving() && isShown() || flash != null && ms < flashUntil) postInvalidateDelayed(40);
    }

    private int colour(Key k, long ms) { return k.on ? theme.accent : theme.textAt(k.r.centerX(), getWidth(), ms); }

    private void draw(Canvas c, Key k, long ms) {
        boolean pressed = k == down && mode != Mode.NONE && mode != Mode.DONE && k.code != TITLE;
        float cx = k.r.centerX(), cy = k.r.centerY(), room = k.r.width();
        if (k.card) {
            fill.setColor(pressed ? theme.down : theme.card());
            c.drawRoundRect(k.r, 54 * u, 54 * u, fill);
        } else if (k.code == SHOW_EMOJI || k.code == SHOW_STICKERS) {
            if (pressed || k.code == (page == EMOJI_PAGE ? SHOW_EMOJI : SHOW_STICKERS)) {
                fill.setColor(theme.card());
                c.drawRoundRect(k.r, k.r.height() / 2, k.r.height() / 2, fill);
            }
        } else if (k.cap || pressed) {
            box.set(k.r);
            if (k.cap && list.isEmpty()) box.inset(Math.min(gapX * kx, box.width() * 0.3f), Math.min(gapY * ky, box.height() * 0.3f));
            else if (!k.cap) box.inset(Math.max(0, (box.width() - 170 * u) / 2), Math.max(0, (box.height() - 150 * u) / 2));
            if (k.cap) room = box.width();
            theme.drawKey(c, box, u, getWidth(), k.special, pressed, ms);
        }
        int colour = colour(k, ms);
        text.setColor(colour);
        if (k.block != null) {
            c.save();
            c.translate(k.r.left + 36 * u, k.r.top + 91.5f * u - k.block.getLineBaseline(0));
            k.block.getPaint().setColor(k.code == TITLE ? Theme.alpha(colour, 190) : colour);
            k.block.draw(c);
            c.restore();
            return;
        }
        if (k.card) return;
        if (k.code >= STICKER) { Stickers.draw(c, k.code - STICKER, k.r); return; }
        if (k.code == CLIP_SWITCH) { drawSwitch(c, k, theme.textAt(cx, getWidth(), ms)); return; }
        if (k.code == TITLE) {
            text.setTextAlign(Paint.Align.LEFT);
            text.setAlpha(k.cap ? 170 : 255);
            label(c, k.label, k.r.left + (k.cap ? 40 * u : 0), cy, k.size, k.r.width() - (k.cap ? 200 * u : 0));
            text.setTextAlign(Paint.Align.CENTER);
            text.setAlpha(255);
            return;
        }
        if (k.code == SPACE && mode == Mode.LANGUAGE) { drawLanguages(c, k); return; }
        if (k.icon != 0) {
            if (k.label.isEmpty()) icon(c, k.icon, cx, cy, k.size == 70 ? 84 : k.size, colour);
            else {                                                     // an icon with a name beside it
                text.setTextSize(k.size * u);
                float half = text.measureText(k.label) / 2;
                icon(c, k.icon, cx - half - 10 * u, cy, 66, colour);
                label(c, k.label, cx + 38 * u, cy, k.size, k.r.width());
            }
        } else if (k.code == FONT || k.code > FONT && k.code < STICKER) {
            label(c, k.label, cx, cy - 16 * u, k.size, k.r.width() * 0.88f);
            text.setAlpha(170);
            label(c, k.hint, cx, cy + 40 * u, 32, k.r.width() * 0.9f);
            text.setAlpha(255);
            return;
        } else if (!k.label.isEmpty()) {
            boolean emoji = k.code == EMOJI || k.code == NUMBER && rowOfEmoji;
            boolean letter = k.code == 0 && k.on;                     // a key that combines: only its hint is coloured
            if (letter) text.setColor(theme.textAt(cx, getWidth(), ms));
            if (emoji) text.setTypeface(emojiFont);
            label(c, emoji ? face(k.label) : k.label, cx, cy + (k.label.equals(".") ? -6 * u : 0), k.size, room * (emoji ? 1.2f : 0.92f));
            text.setTypeface(sans);
        }
        if (k.hint != null) {
            text.setColor(colour);
            text.setAlpha(k.on ? 255 : 205);
            if (k.on) text.setTypeface(bold);
            boolean comma = k.hint.equals(",");                          // so small that it needs help
            label(c, k.hint, k.r.right - 29 * u, k.r.top + (comma ? 22 : 28) * u, k.on ? 50 : comma ? 60 : 40, 60 * u);
            text.setTypeface(sans);
            text.setAlpha(255);
        }
    }

    private String face(String emoji) { return emojiPack ? EmojiPacks.face(emoji) : emoji; }

    /** Text centred on a point, made smaller if it is wider than most. */
    private void label(Canvas c, String s, float x, float y, float size, float most) {
        if (s.equals("ර\u0DCA\u200D")) s += "ක";                   // the hook of a repaya says little without a letter under it
        text.setTextSize(size * u);
        float w = text.measureText(s);
        if (w > most) text.setTextSize(size * u * most / w);
        float base = y + text.getTextSize() * 0.3635f;
        if (!s.isEmpty() && s.charAt(0) >= '\u0DCA' && s.charAt(0) <= '\u0DDF') {      // a sign reaches far above or below its dotted circle
            text.getTextBounds(s, 0, s.length(), ink);
            base = y - ink.exactCenterY();
        }
        c.drawText(s, x, base, text);
    }

    private void icon(Canvas c, int id, float x, float y, float size, int colour) {
        Drawable d = icons.get(id);
        if (d == null) {
            d = getContext().getDrawable(id).mutate();
            icons.put(id, d);
        }
        int half = Math.round(size * u / 2);
        d.setBounds(Math.round(x) - half, Math.round(y) - half, Math.round(x) + half, Math.round(y) + half);
        d.setTint(colour);
        d.draw(c);
    }

    private void drawSwitch(Canvas c, Key k, int colour) {
        float x = k.r.centerX(), y = k.r.centerY(), half = 64 * u;
        fill.setColor(theme.card());
        c.drawRoundRect(x - half, y - half / 2, x + half, y + half / 2, half / 2, half / 2, fill);
        fill.setColor(k.on ? colour : Theme.alpha(colour, 130));
        c.drawCircle(x + (k.on ? half / 2 : -half / 2), y, 20.5f * u, fill);
    }

    /** The tabs of the emoji page. The search and the open group stand on a circle. */
    private void drawTab(Canvas c, Key k, long ms) {
        float x = k.r.centerX(), y = k.r.centerY();
        if (k.code == FIND || k.code == TAB + group || k == down) {
            fill.setColor(k == down ? theme.down : theme.card());
            c.drawCircle(x, y, 65 * u, fill);
        }
        icon(c, k.icon, x, y, k.size, theme.textAt(x - stripX, getWidth(), ms));
    }

    /** How much of the bar stays in place at the left of a strip. */
    private float stripLeft() { return page == SEARCH_PAGE ? 0 : page == EMOJI_PAGE ? TAB_W : 104; }

    private void drawStrip(Canvas c, long ms) {
        c.save();
        boolean words = stripOpen();
        c.clipRect(stripLeft() == 0 ? 0 : left + stripLeft() * kx, 0, getWidth(), BAR * ky);
        c.translate(-stripX, 0);
        for (int i = 0; i < strip.size(); i++) {
            Key k = strip.get(i);
            if (k.icon != 0) { drawTab(c, k, ms); continue; }
            if (k == down) {
                box.set(k.r);
                box.inset(8 * u, 14 * u);
                theme.drawKey(c, box, u, getWidth(), true, true, ms);
            }
            text.setColor(colour(k, ms));
            text.setTypeface(k.on ? bold : words ? sans : emojiFont);
            if (words && suggestions.get(i).kind == Suggestion.TYPED) text.setAlpha(170);
            label(c, words ? k.label : face(k.label), k.r.centerX(), k.r.centerY(), k.size, k.r.width() - 40 * u);
            if (words && i > 0) {
                fill.setColor(Theme.alpha(theme.textAt(k.r.left, getWidth(), ms), 60));
                c.drawRect(k.r.left - 1.5f * u, k.r.centerY() - 34 * u, k.r.left + 1.5f * u, k.r.centerY() + 34 * u, fill);
            }
        }
        text.setTypeface(sans);
        c.restore();
    }

    private void drawLanguages(Canvas c, Key k) {
        int n = layouts.size(), at = layouts.indexOf(layout);
        c.save();
        c.clipRect(k.r);
        for (int step = -1; step <= 1; step++) {
            if (n == 2 && step == (slide > 0 ? 1 : -1)) continue;
            label(c, Layouts.NAME[layouts.get(((at + step) % n + n) % n)], k.r.centerX() + slide + step * k.r.width(), k.r.centerY(), 54, k.r.width() * 0.8f);
        }
        c.restore();
    }

    private void bubble(Canvas c, RectF r, float round) {
        fill.setColor(theme.light() ? 0xFFFFFFFF : theme.back[0] == 0xFF000000 && theme.picture == null ? 0xFF333336 : theme.picture != null ? 0xFF2E353C : Theme.blend(theme.bottomColour(), 0xFFFFFFFF, 0.26f));
        fill.setShadowLayer(16 * u, 0, 6 * u, 0x66000000);
        c.drawRoundRect(r, round, round, fill);
        fill.clearShadowLayer();
    }

    private void drawPopup(Canvas c) {
        float w = Math.max(down.r.width(), 150 * u), h = 168 * u, bottom = down.r.top - 10 * u, x = Math.max(w / 2 + 4 * u, Math.min(getWidth() - w / 2 - 4 * u, down.r.centerX()));
        if (bottom - h < 2 * u) bottom = h + 2 * u;
        box.set(x - w / 2, bottom - h, x + w / 2, bottom);
        bubble(c, box, 34 * u);
        text.setColor(theme.light() ? 0xFF1B1B1D : theme.textAt(x, getWidth(), SystemClock.uptimeMillis()));
        label(c, down.label, x, box.centerY(), 104, w * 0.9f);
    }

    private void drawCursorPad(Canvas c) {
        int colour = theme.textAt(lastX, getWidth(), SystemClock.uptimeMillis());
        int[] alpha = {40, 70, 200};
        float[] size = {120, 98, 76};
        for (int i = 0; i < 3; i++) {
            fill.setColor(Theme.alpha(colour, alpha[i]));
            c.drawCircle(lastX, Math.max(BAR * ky + 120 * u, lastY), size[i] * u, fill);
        }
        text.setColor(colour);
        text.setAlpha(150);
        text.setTypeface(Ui.font(getContext(), 500));
        label(c, "Slide to move the cursor", getWidth() / 2f, (BAR + 210) * ky, 46, getWidth());
        text.setTypeface(sans);
        text.setAlpha(255);
    }

    private void drawFlash(Canvas c, float strength) {
        int a = (int) (255 * Math.max(0, Math.min(1, strength)));
        text.setTypeface(Ui.font(getContext(), 600));
        text.setTextSize(48 * u);
        float half = text.measureText(flash) / 2 + 44 * u, x = getWidth() / 2f, y = (BAR + 60) * ky;
        fill.setColor(Theme.alpha(0xFF101010, a * 230 / 255));
        c.drawRoundRect(x - half, y - 48 * u, x + half, y + 48 * u, 48 * u, 48 * u, fill);
        text.setColor(Theme.alpha(0xFFFFFFFF, a));
        label(c, flash, x, y, 48, half * 2);
        text.setTypeface(sans);
        text.setAlpha(255);
    }

    // ---- long-press choices ----

    private String[] choices;
    private int choice;
    private float choiceLeft, cellW;
    private boolean fromRight;

    private void openChoices(String[] all) {
        choices = all.length > 10 ? Arrays.copyOf(all, 10) : all;
        choice = 0;
        cellW = Math.min(136 * u, getWidth() / (choices.length + 0.4f));
        float x = down.r.centerX(), w = cellW * choices.length;
        fromRight = x > getWidth() / 2f;                      // open towards the middle, the first choice right above the finger
        choiceLeft = fromRight ? x + cellW / 2 - w : x - cellW / 2;
        choiceLeft = Math.max(10 * u, Math.min(getWidth() - w - 10 * u, choiceLeft));
        mode = Mode.CHOOSE;
    }

    private void drawChoices(Canvas c) {
        float h = 164 * u, y = (down.r.top + (list.contains(down) ? listTop * ky - scroll : 0)) - 12 * u - h;
        if (y < 6 * u) y = 6 * u;
        box.set(choiceLeft - 8 * u, y, choiceLeft + cellW * choices.length + 8 * u, y + h);
        bubble(c, box, 38 * u);
        boolean emoji = down.code == EMOJI && page == EMOJI_PAGE;
        for (int i = 0; i < choices.length; i++) {
            float x = choiceLeft + cellW * ((fromRight ? choices.length - 1 - i : i) + 0.5f);
            if (i == choice) {
                fill.setColor(theme.accent == theme.text ? 0xFF4A90E2 : theme.accent);
                c.drawRoundRect(x - cellW / 2 + 4 * u, y + 10 * u, x + cellW / 2 - 4 * u, y + h - 10 * u, 30 * u, 30 * u, fill);
            }
            text.setColor(i == choice ? (Theme.luminance(fill.getColor()) > 0.4 ? 0xFF1B1B1D : 0xFFFFFFFF) : theme.light() ? 0xFF1B1B1D : 0xFFFFFFFF);
            text.setTypeface(emoji ? emojiFont : sans);
            label(c, emoji ? face(choices[i]) : choices[i], x, y + h / 2, emoji ? 88 : 78, cellW * 0.86f);
        }
        text.setTypeface(sans);
    }

    // ---- lists ----

    private final OverScroller scroller;
    private VelocityTracker tracker;

    private float mostScroll() { return Math.max(0, listHeight - (listBottom - listTop) * ky); }

    private void scrollTo(float y) {
        scroll = Math.max(0, Math.min(mostScroll(), y));
        invalidate();
    }

    @Override public void computeScroll() {
        if (!list.isEmpty() && scroller.computeScrollOffset()) {
            scrollTo(scroller.getCurrY());
            postInvalidateOnAnimation();
        }
    }

    // ---- touch ----

    /** What the finger is doing. */
    private enum Mode { NONE, KEY, LIST, PAGES, STRIP, TOOLS, NUMBERS, CHOOSE, CURSOR, LANGUAGE, DONE }

    private Mode mode = Mode.NONE;
    private int pointer = -1;
    private Key down;
    private float startX, startY, lastX, lastY, slide, toolSlide, numberSlide, cursorX, cursorY;
    private long startTime;
    private boolean moved;

    boolean gesture(String name) { return !off.contains(name); }

    private final Runnable repeat = new Runnable() {
        @Override public void run() {
            if (down == null) return;
            mode = Mode.DONE;
            listener.onKey(down.code);
            handler.postDelayed(this, 50);
        }
    };

    private static boolean repeats(int code) {
        return code == DELETE || code >= E_LEFT && code <= E_DOWN || code >= TOOL + Tool.LEFT.ordinal() && code <= TOOL + Tool.DOWN.ordinal();
    }

    private final Runnable longPress = this::longPress;

    private void longPress() {
        if (down == null || moved || mode == Mode.STRIP) return;
        int code = down.code;
        if (page == SEARCH_PAGE && code != 0) return;
        if (repeats(code)) { feedback.strong(); repeat.run(); return; }
        if (code == EMOJI && page == EMOJI_PAGE) {
            List<String> versions = Emoji.versions(down.label);
            if (versions.isEmpty()) return;
            openChoices(versions.toArray(new String[0]));
        } else if (down.more != null) openChoices(down.more);
        else if (code == SPACE && gesture("cursor")) {
            mode = Mode.CURSOR;
            cursorX = lastX;
            cursorY = lastY;
        } else if (code == LANG) done(PICKER);
        else if (code == ENTER) done(NEW_LINE);
        else if (code == SYMBOLS) done(NUMPAD);
        else if (code >= CLIP && code < PIN) {
            held = clips.get(code - CLIP);
            Prefs.get(getContext()).edit().putBoolean("clipHeld", true).apply();
            mode = Mode.DONE;
            refresh();
        } else if (code >= TOOL && code < TAB) { flash(Tool.values()[code - TOOL].title); mode = Mode.DONE; }
        else return;
        feedback.strong();
        invalidate();
    }

    private void done(int code) {
        mode = Mode.DONE;
        listener.onKey(code);
    }

    private static Key find(List<Key> in, float x, float y, float far) {
        Key best = null;
        float nearest = far * far;                             // forgives taps in the gaps between keys
        for (Key k : in) {
            if (k.code == TITLE) continue;
            float dx = Math.max(0, Math.max(k.r.left - x, x - k.r.right)), dy = Math.max(0, Math.max(k.r.top - y, y - k.r.bottom)), d = dx * dx + dy * dy;
            if (d < nearest || d == 0) { nearest = d; best = k; }       // the last one is on top
        }
        return best;
    }

    private void cancelTouch() {
        handler.removeCallbacks(repeat);
        handler.removeCallbacks(longPress);
        if (tracker != null) { tracker.recycle(); tracker = null; }
        down = null;
        pointer = -1;
        mode = Mode.NONE;
        slide = toolSlide = numberSlide = 0;
        invalidate();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (listener == null) return false;
        int i = e.getActionIndex();
        if (tracker != null) tracker.addMovement(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN:
                if (mode != Mode.NONE) end(lastX, lastY, e.getEventTime());      // fast typing: the next finger finishes the key before
                begin(e, e.getX(i), e.getY(i), e.getPointerId(i));
                break;
            case MotionEvent.ACTION_MOVE: {
                int p = e.findPointerIndex(pointer);
                if (p >= 0 && mode != Mode.NONE) move(e.getX(p), e.getY(p));
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                if (e.getPointerId(i) == pointer) end(e.getX(i), e.getY(i), e.getEventTime());
                break;
            case MotionEvent.ACTION_CANCEL:
                cancelTouch();
                break;
        }
        return true;
    }

    private void begin(MotionEvent e, float x, float y, int id) {
        pointer = id;
        startX = lastX = x;
        startY = lastY = y;
        startTime = e.getEventTime();
        moved = false;
        if ((!list.isEmpty() || page == EMOJI_PAGE) && y >= listTop * ky && y < listBottom * ky) {
            boolean flying = !scroller.isFinished();               // a touch only stops a list that is moving
            scroller.forceFinished(true);
            mode = Mode.LIST;
            down = flying ? null : find(list, x, y - listTop * ky + scroll, 1);
            tracker = VelocityTracker.obtain();
            tracker.addMovement(e);
        } else if (!strip.isEmpty() && y < BAR * ky && x >= (stripLeft() == 0 ? 0 : left + stripLeft() * kx)) {
            mode = Mode.STRIP;
            down = find(strip, x + stripX, y, 20 * u);
        } else {
            down = find(keys, x, y, 100 * u);
            mode = down == null ? Mode.NONE : down.code == NUMBER ? Mode.NUMBERS : down.code >= TOOL && down.code < TAB ? Mode.TOOLS : Mode.KEY;
        }
        if (down == null) { invalidate(); return; }
        if (mode != Mode.LIST) feedback.key(down.code);
        if (mode == Mode.KEY && repeats(down.code) && page != SEARCH_PAGE) {
            listener.onKey(down.code);
            handler.postDelayed(repeat, 400);
        } else {
            handler.postDelayed(longPress, mode == Mode.LIST ? 400 : longPressMs);
        }
        invalidate();
    }

    private void move(float x, float y) {
        float dx = x - startX, dy = y - startY;
        boolean starts = !moved && Math.max(Math.abs(dx), Math.abs(dy)) > (mode == Mode.LIST || mode == Mode.STRIP ? 24 : 60) * u;
        if (starts) {
            moved = true;
            handler.removeCallbacks(longPress);
            if (mode == Mode.KEY) handler.removeCallbacks(repeat);
            invalidate();
        }
        switch (mode) {
            case LIST:
                if (starts && page == EMOJI_PAGE && Math.abs(dx) > 1.3f * Math.abs(dy)) {
                    mode = Mode.PAGES;
                    down = null;
                    slide = dx;
                    invalidate();
                } else if (moved) { down = null; scrollTo(scroll + lastY - y); }
                break;
            case PAGES: slide = dx; invalidate(); break;
            case STRIP:
                if (moved) {
                    down = null;
                    stripX = Math.max(0, Math.min(Math.max(0, stripWidth), stripX + lastX - x));
                    invalidate();
                }
                break;
            case TOOLS:
                if (moved && twoPages()) { toolSlide = dx; invalidate(); }
                break;
            case NUMBERS:
                if (moved) { numberSlide = dx; invalidate(); }
                break;
            case CHOOSE: {
                int n = Math.round(dx / cellW) * (fromRight ? -1 : 1);
                int next = dy > 220 * u ? -1 : Math.max(0, Math.min(choices.length - 1, n));
                if (next != choice) { choice = next; invalidate(); }
                break;
            }
            case CURSOR: {
                int right = (int) ((x - cursorX) / (42 * u)), below = (int) ((y - cursorY) / (110 * u));
                cursorX += right * 42 * u;
                cursorY += below * 110 * u;
                lastX = x;
                lastY = y;
                if (right != 0 || below != 0) listener.onCursor(right, below);
                invalidate();
                break;
            }
            case LANGUAGE: slide = dx; invalidate(); break;
            case KEY:
                if (moved && down.code == SPACE && Math.abs(dx) > Math.abs(dy) && page != NUM_PAGE) {
                    if (gesture("language") && layouts.size() > 1 && (page == LETTERS || page == SEARCH_PAGE)) { mode = Mode.LANGUAGE; slide = dx; }
                    else if (page != SEARCH_PAGE) { mode = Mode.CURSOR; cursorX = startX; cursorY = y; }
                }
                break;
            default:
        }
        lastX = x;
        lastY = y;
    }

    private void end(float x, float y, long time) {
        Mode was = mode;
        Key k = down;
        float dx = x - startX, dy = y - startY, sliding = slide, tools = toolSlide, numbers = numberSlide;
        int velocity = 0;
        if (was == Mode.LIST && moved && tracker != null) {
            tracker.computeCurrentVelocity(1000);
            velocity = (int) -tracker.getYVelocity(pointer);
        }
        boolean far = moved, quick = time - startTime < 700;
        cancelTouch();
        switch (was) {
            case LIST:
                if (far) {
                    scroller.fling(0, (int) scroll, 0, velocity, 0, 0, 0, (int) mostScroll());
                    postInvalidateOnAnimation();
                } else if (k != null) { feedback.key(k.code); tap(k); }
                break;
            case PAGES: if (Math.abs(sliding) > 170 * u) openGroup(group + (sliding < 0 ? 1 : -1)); break;
            case STRIP: if (!far && k != null) tapStrip(k); break;
            case TOOLS:
                if (Math.abs(tools) > 140 * u) { toolPage ^= 1; refresh(); }
                else if (!far) tap(k);
                break;
            case NUMBERS:
                if (Math.abs(numbers) > 140 * u) {
                    rowOfEmoji = !rowOfEmoji;
                    Prefs.get(getContext()).edit().putBoolean("rowOfEmoji", rowOfEmoji).apply();
                    refresh();
                } else if (!far) tap(k);
                break;
            case CHOOSE: if (choice >= 0) choose(k, choices[choice]); break;
            case LANGUAGE: if (Math.abs(sliding) > 130 * u) { if (page == SEARCH_PAGE) switchLayout(sliding < 0 ? 1 : -1); else listener.onKey(sliding < 0 ? LANG : -LANG); } break;
            case KEY: if (!far || !swipe(k, dx, dy, quick)) if (!repeats(k.code) || page == SEARCH_PAGE) tap(k); break;
            default:
        }
    }

    /** Returns true if the movement was a gesture and not a slightly careless tap. */
    private boolean swipe(Key k, float dx, float dy, boolean quick) {
        boolean sideways = Math.abs(dx) > 1.4f * Math.abs(dy), upright = Math.abs(dy) > 1.4f * Math.abs(dx);
        if (upright && dy < -105 * u) {
            if (k.code == DELETE && page != SEARCH_PAGE && gesture("deleteAll")) { listener.onKey(DELETE_ALL); feedback.strong(); return true; }
            if (k.code == SPACE && page != SEARCH_PAGE && gesture("voice")) { listener.onKey(VOICE); return true; }
            if (k.code == SHIFT && gesture("caps")) { capsLock(); feedback.strong(); return true; }
            if (k.more != null && gesture("second")) { choose(k, k.more[0]); return true; }
        }
        if (page == SEARCH_PAGE || k.code != 0 || !quick) return false;
        if (sideways && dx < -230 * u && gesture("deleteWord")) { listener.onKey(DELETE_WORD); feedback.strong(); return true; }
        if (sideways && dx > 230 * u && gesture("paste")) { listener.onKey(PASTE_LAST); feedback.strong(); return true; }
        if (upright && dy > 200 * u && gesture("restore")) { listener.onKey(RESTORE); feedback.strong(); return true; }
        return false;
    }

    /** A long-press choice, or the small letter of a key that was slid up. */
    private void choose(Key k, String s) {
        if (page == SEARCH_PAGE) { type(s); return; }
        if (k.code == EMOJI && page == EMOJI_PAGE) { emoji(s); return; }
        int cp = s.codePointAt(0);
        boolean letter = page == LETTERS && k.code == 0 && !s.equals("෴") && (Character.isLetter(cp) || cp >= 0x0D80 && cp <= 0x0DFF || cp == 0x200D);
        if (letter) listener.onLetter(s); else listener.onText(s);
        consumeShift();
    }

    private void emoji(String s) {
        if (!incognito) Emoji.used(getContext(), s);
        listener.onText(s);
    }

    private void tapStrip(Key k) {
        if (page == SEARCH_PAGE) emoji(k.label);
        else if (page == EMOJI_PAGE) tap(k);
        else if (k.code < suggestions.size()) listener.onSuggestion(suggestions.get(k.code));
    }

    private void tap(Key k) {
        int code = k.code;
        if (page == SEARCH_PAGE && searchKey(k)) return;
        if (code == 0 || code == JOIN) {
            if (code == JOIN) listener.onLetter(k.label.equals("ZWJ") ? "\u200D" : k.label);
            else if (page == LETTERS && !k.label.equals(".") && !k.label.equals(",")) listener.onLetter(k.label);
            else listener.onText(k.label);
        } else if (code == NUMBER) { if (rowOfEmoji) emoji(k.label); else listener.onText(k.label); }
        else if (code == EMOJI && page == EMOJI_PAGE) emoji(k.label);
        else if (code == PAGE) { symbolPage ^= 1; refresh(); }
        else if (code == CLOSE_STRIP) { stripClosed = true; refresh(); }
        else if (code == FIND) setPage(SEARCH_PAGE);
        else if (code == SHOW_EMOJI || code == SHOW_STICKERS) {
            int to = code == SHOW_EMOJI ? EMOJI_PAGE : STICKER_PAGE;
            if (page != to) setPage(to);
        } else if (code == CLIP_SWITCH) {
            Prefs.get(getContext()).edit().putBoolean("clipOn", !k.on).apply();
            refresh();
        } else if (code == CLIP_DELETE) { if (held != null) Clips.remove(getContext(), held, System.currentTimeMillis()); refresh(); }
        else if (code == CLIP_CLEAR) { held = null; Clips.clear(System.currentTimeMillis()); refresh(); }
        else if (code >= STICKER) listener.onSticker(code - STICKER);
        else if (code == STICKER_TEXT) listener.onSticker(-1);
        else if (code >= FONT) {
            fontStyle = code - FONT;
            if (sinhala() && layouts.contains(Layouts.ENGLISH)) setLayout(Layouts.ENGLISH);
            setPage(LETTERS);
        } else if (code >= PIN) { held = null; Clips.togglePin(getContext(), clips.get(code - PIN)); refresh(); }
        else if (code >= CLIP) {
            String clip = clips.get(code - CLIP);
            if (held == null) listener.onClip(clip);
            held = null;                                           // the first tap only puts the two buttons away
            refresh();
        } else if (code >= TAB) openGroup(code - TAB);
        else listener.onKey(code);
    }

    // ---- emoji search: the keys write into the search field, not into the app ----

    private void type(String s) {
        query += s;
        stripX = 0;
        consumeShift();
        refresh();
    }

    private boolean searchKey(Key k) {
        switch (k.code) {
            case 0: type(k.label.equals(".") || k.label.equals(",") ? "" : k.label); return true;
            case SPACE: type(" "); return true;
            case DELETE:
                if (!query.isEmpty()) query = query.substring(0, query.length() - Math.max(1, Wijesekara.lastKey(query)));
                stripX = 0;
                refresh();
                return true;
            case CLEAR_QUERY: query = ""; refresh(); return true;
            case SHIFT: tapShift(); return true;
            case LANG: switchLayout(1); return true;
            case ENTER: case EMOJI: setPage(EMOJI_PAGE); return true;
            default: return false;
        }
    }

    @Override protected void onDetachedFromWindow() {
        cancelTouch();
        scroller.forceFinished(true);
        feedback.close();
        super.onDetachedFromWindow();
    }
}
