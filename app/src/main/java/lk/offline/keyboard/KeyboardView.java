package lk.offline.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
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
            TOOL = 100, TAB = 200, CLIP = 300, PIN = 400, FONT = 500, STICKER = 600;

    static final int LETTERS = 0, SYMBOL_PAGE = 1, EMOJI_PAGE = 2, EDIT_PAGE = 3, NUM_PAGE = 4, CLIP_PAGE = 5, SEARCH_PAGE = 6, FONT_PAGE = 7, STICKER_PAGE = 8;

    private static final float W = 1440, H = 940, BAR = 168, FIRST = 186, PITCH = 191, KEY_W = 126, KEY_H = 150, COLUMN = 144,
            NUMBER_ROW = 132, QUERY_ROW = 128, LIST_TOP = 172, LIST_BOTTOM = 744;

    private final Listener listener;                // null: this is only a picture of the keyboard
    private final Feedback feedback;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final Rect ink = new Rect();
    private final SparseArray<Drawable> icons = new SparseArray<>();
    private final ColorMatrixColorFilter grey;

    // settings
    private Theme theme;
    private Typeface emojiFont;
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
    private int toolPage;

    // what is on the screen
    private final List<Key> keys = new ArrayList<>(), list = new ArrayList<>(), strip = new ArrayList<>();
    private float kx = 1, ky = 1, u = 1, left;
    private float[] rows = {0};
    private int keysHeight, inset;
    private float listHeight, scroll, stripWidth, stripX;
    private float[] sections = {};
    private List<String> clips = new ArrayList<>(), recentEmoji = new ArrayList<>();
    private String flash;
    private long flashUntil;

    KeyboardView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        feedback = new Feedback(context);
        text.setTextAlign(Paint.Align.CENTER);
        scroller = new OverScroller(context);
        ColorMatrix m = new ColorMatrix();
        m.setSaturation(0);
        grey = new ColorMatrixColorFilter(m);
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
        scroll = 0;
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
        stripX = 0;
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
            case EDIT_PAGE: buildBar(); buildEdit(); break;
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
                add(8 + i * w, 16, w - 10, 136).label(s.equals("\u200D") ? "ZWJ" : s, s.length() == 1 ? 36 : 56).code(JOIN);
            }
            add(W - 110, 0, 110, BAR).code(TOOL + Tool.JOINED.ordinal()).icon(R.drawable.ic_close).flat();
        } else if (stripOpen()) {
            add(0, 0, 96, BAR).code(CLOSE_STRIP).icon(R.drawable.ic_next).flat();
            float x = 0, room = W - 104, wide = 0;
            float[] widths = new float[suggestions.size()];
            for (int i = 0; i < widths.length; i++) {
                Suggestion s = suggestions.get(i);
                text.setTypeface(s.main ? Typeface.DEFAULT_BOLD : null);
                text.setTextSize(58 * u);
                widths[i] = Math.max(150, Math.min(620, text.measureText(shown(s)) / kx + 76));
                wide += widths[i];
            }
            text.setTypeface(null);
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
                        .icon(t == Tool.PRIVATE && incognito ? R.drawable.ic_private_on : t.icon).flat().on(isOn(t));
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
                Key k = add(from[r] + i * COLUMN, top + r * PITCH, KEY_W, KEY_H).label(letter, 88).more(Layouts.more(layout, r, i, numberRow, shift > 0));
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
        add(x, y, w, KEY_H).code(SHIFT).icon(shift == 0 ? R.drawable.ic_shift : shift == 1 ? R.drawable.ic_shift_on : R.drawable.ic_caps).flat().special().on(shift == 2);
    }

    private void bottomRow(float y) {
        boolean search = page == SEARCH_PAGE, letters = page == LETTERS || search;
        Key mode = add(20, y, 184, KEY_H).flat().special();
        if (search || !letters) mode.code(ABC).label("ABC", 54);
        else if (numeric) mode.code(NUMPAD).label("123", 54);
        else mode.code(SYMBOLS).icon(R.drawable.ic_symbols);
        if (emojiKey) add(212, y, 150, KEY_H).code(EMOJI).icon(R.drawable.ic_smile).flat().special().more(new String[] {",", "’", "\"", ":", ";", "!", "?"});
        else add(212, y, 150, KEY_H).label(",", 70).flat().special().more(new String[] {"’", "\"", ":", ";", "!", "?"});
        float x = 369;
        if (layouts.size() > 1) {
            add(x, y, KEY_W, KEY_H).code(LANG).label(Layouts.BADGE[nextLayout()], nextLayout() == Layouts.WIJESEKARA ? 46 : 54);
            x += COLUMN;
        }
        add(x, y, 1071 - x, KEY_H).code(SPACE).label(Layouts.NAME[layout], 54);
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
            float y = 180 + r * 188;
            for (int i = r == 3 ? 1 : 0; i < 4; i++) {
                Key k = i == 0 ? add(9, y, 230, 166) : add(257 + (i - 1) * 314, y, 296, 166);
                k.label(n[r][i], i > 0 && r < 3 || i == 2 ? 92 : 72);
                if (i == 0) k.more(more[r]).special();
            }
        }
        delete(1201, 180, 230, 166).cap = true;
        Key space = add(1201, 368, 230, 166).code(SPACE).label("␣", 72).special();
        add(1201, 556, 230, 166).label(phone ? "." : "=", 72).special();
        add(1201, 744, 230, 166).code(ENTER).icon(enterIcon()).special();
        add(9, 744, 230, 166).code(ABC).label("ABC", 54).special();
        space.hint = null;
    }

    private void buildEdit() {
        int[][] codes = {{E_HOME, E_UP, E_END, E_ALL}, {E_LEFT, E_SELECT, E_RIGHT, E_COPY}, {E_UNDO, E_DOWN, E_REDO, E_CUT}};
        int[][] icon = {{0, R.drawable.ic_up, 0, R.drawable.ic_select_all}, {R.drawable.ic_left, R.drawable.ic_select, R.drawable.ic_right, R.drawable.ic_copy},
                {R.drawable.ic_undo, R.drawable.ic_down, R.drawable.ic_redo, R.drawable.ic_cut}};
        String[][] label = {{"Home", "", "End", "All"}, {"", "Select", "", "Copy"}, {"Undo", "", "Redo", "Cut"}};
        for (int r = 0; r < 3; r++)
            for (int i = 0; i < 4; i++)
                add(9 + i * 358 + (i == 3 ? 12 : 0), FIRST + r * PITCH, i == 3 ? 336 : 342, 168).code(codes[r][i]).icon(icon[r][i]).label(label[r][i], label[r][i].isEmpty() ? 88 : 46)
                        .on(codes[r][i] == E_SELECT && selecting);
        listButtons("Space");
        add(1095, FIRST + 3 * PITCH, 336, KEY_H).code(E_PASTE).icon(R.drawable.ic_paste).label("Paste", 46);
        keys.removeIf(k -> k.code == ENTER);
    }

    /** The bottom row of the pages with a list. */
    private void listButtons(String middle) {
        float y = FIRST + 3 * PITCH;
        add(20, y, 220, KEY_H).code(ABC).label("ABC", 54).flat().special();
        add(300, y, 540, KEY_H).code(SPACE).label(middle, 50);
        delete(880, y, 184, KEY_H);
        add(1236, y, 184, KEY_H).code(ENTER).icon(enterIcon()).flat().special();
    }

    private void title(String s, float y) {
        Key k = place(list, 0, 0, W, 1).code(TITLE).label(s, 42).flat();
        k.r.set(left + 24 * u, y, getWidth(), y + 84 * u);
    }

    private void header(String s) { add(40, 0, 900, BAR).code(TITLE).label(s, 58).flat(); }

    /** @return the bottom of a grid of cells */
    private float cell(int i, int columns, float top, float height, float gap, Key[] made) {
        float w = (getWidth() - left - padRight * getResources().getDisplayMetrics().density) / columns, x = left + i % columns * w, y = top + i / columns * height;
        made[0] = new Key(x + gap, y + gap, x + w - gap, y + height - gap);
        list.add(made[0]);
        return top + (i / columns + 1) * height;
    }

    private int columns(float width) { return Math.max(1, Math.round((getWidth() - left) / (width * u))); }

    private void buildEmoji() {
        add(0, 0, 130, BAR).code(FIND).icon(R.drawable.ic_search).flat();
        int n = Emoji.TABS.length, columns = columns(180);
        float w = (W - 130) / n, y = 0;
        sections = new float[n];
        Key[] made = {null};
        List<String> recent = recentEmoji;
        for (int g = 0; g < n; g++) {
            add(130 + g * w, 0, w, BAR).code(TAB + g).label(Emoji.TABS[g], 58).flat();
            sections[g] = y;
            int size = g == 0 ? recent.size() : Emoji.group(g).size();
            if (size == 0) continue;
            title(Emoji.TITLES[g], y);
            y += 84 * u;
            float end = y;
            for (int i = 0; i < size; i++) {
                end = cell(i, columns, y, 150 * u, 8 * u, made);
                made[0].flat().label(g == 0 ? recent.get(i) : Emoji.group(g).get(i).emoji, 92).code = EMOJI;
            }
            y = end + 10 * u;
        }
        listHeight = y;
        listButtons("Space");
    }

    private void buildClips() {
        header("Clipboard");
        clips = Clips.all(getContext());
        if (!clips.isEmpty()) add(1240, 0, 200, BAR).code(CLIP_CLEAR).icon(R.drawable.ic_trash).flat();
        Key[] made = {null};
        text.setTypeface(null);
        for (int i = 0; i < clips.size(); i++) {
            listHeight = cell(i, columns(720), 6 * u, 236 * u, 10 * u, made);
            Key k = made[0].code(CLIP + i), pin;
            String clip = clips.get(i).trim();
            text.setTextSize(44 * u);
            text.setTextAlign(Paint.Align.LEFT);
            k.block = StaticLayout.Builder.obtain(clip, 0, Math.min(300, clip.length()), new TextPaint(text), (int) (k.r.width() - 136 * u))
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL).setMaxLines(3).setEllipsize(TextUtils.TruncateAt.END).setIncludePad(false).build();
            text.setTextAlign(Paint.Align.CENTER);
            boolean pinned = Clips.isPinned(getContext(), clips.get(i));
            list.add(pin = new Key(k.r.right - 116 * u, k.r.top, k.r.right, k.r.top + 116 * u).code(PIN + i).icon(pinned ? R.drawable.ic_pinned : R.drawable.ic_pin).flat().on(pinned));
            pin.size = 56;
        }
        listButtons("Space");
    }

    private void buildFonts() {
        header("Stylish fonts");
        Key[] made = {null};
        for (int i = 0; i < EnglishFonts.count(); i++) {
            listHeight = cell(i, columns(480), 6 * u, 160 * u, 9 * u, made);
            made[0].code(FONT + i).label(EnglishFonts.preview(i), 54).on(i == fontStyle).hint = EnglishFonts.name(i);
        }
        listButtons("Space");
    }

    private void buildStickers() {
        header("Stickers");
        add(840, 24, 580, 120).code(STICKER_TEXT).label("Make one from my text", 44);
        Key[] made = {null};
        for (int i = 0; i < Stickers.count(); i++) {
            listHeight = cell(i, columns(480), 6 * u, 300 * u, 10 * u, made);
            made[0].code(STICKER + i);
        }
        listButtons("Space");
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
            c.clipRect(0, LIST_TOP * ky, getWidth(), LIST_BOTTOM * ky);
            c.translate(0, LIST_TOP * ky - scroll);
            float from = scroll - 10, to = scroll + (LIST_BOTTOM - LIST_TOP) * ky + 10;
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
        if (k.cap || pressed) {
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
            c.translate(k.r.left + 26 * u, k.r.top + 24 * u);
            k.block.getPaint().setColor(colour);
            k.block.draw(c);
            c.restore();
            return;
        }
        if (k.code >= STICKER) { Stickers.draw(c, k.code - STICKER, k.r); return; }
        if (k.code == TITLE) {
            text.setTextAlign(Paint.Align.LEFT);
            text.setTypeface(Ui.font(getContext(), 600));
            text.setAlpha(k.cap || !list.isEmpty() && k.size < 50 ? 170 : 255);
            label(c, k.label, k.r.left + (k.cap ? 40 * u : 0), cy, k.size, k.r.width() - 200 * u);
            text.setTextAlign(Paint.Align.CENTER);
            text.setTypeface(null);
            text.setAlpha(255);
            return;
        }
        if (k.code >= TAB && k.code < CLIP) { drawTab(c, k, cx, cy); return; }
        if (k.code == SPACE && mode == Mode.LANGUAGE) { drawLanguages(c, k); return; }
        if (k.icon != 0) {
            boolean below = !k.label.isEmpty();                       // icon with a name under it
            if (!below) icon(c, k.icon, cx, cy, k.size == 70 ? 66 : k.size, colour);
            else {
                icon(c, k.icon, cx, cy - 22 * u, 56, colour);
                label(c, k.label, cx, cy + 44 * u, 38, k.r.width() * 0.9f);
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
            label(c, k.label, cx, cy + (k.label.equals(".") ? -6 * u : 0), k.size, room * (emoji ? 1.2f : 0.92f));
            text.setTypeface(null);
        }
        if (k.hint != null) {
            text.setColor(colour);
            text.setAlpha(k.on ? 255 : 205);
            if (k.on) text.setTypeface(Typeface.DEFAULT_BOLD);
            boolean comma = k.hint.equals(",");                          // so small that it needs help
            label(c, k.hint, k.r.right - 29 * u, k.r.top + (comma ? 22 : 28) * u, k.on ? 50 : comma ? 60 : 40, 60 * u);
            text.setTypeface(null);
            text.setAlpha(255);
        }
    }

    /** Text centred on a point, made smaller if it is wider than most. */
    private void label(Canvas c, String s, float x, float y, float size, float most) {
        if (s.equals("ර\u0DCA\u200D")) s += "ක";                   // the hook of a repaya says little without a letter under it
        text.setTextSize(size * u);
        float w = text.measureText(s);
        if (w > most) text.setTextSize(size * u * most / w);
        float base = y + text.getTextSize() * 0.355f;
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

    private void drawTab(Canvas c, Key k, float cx, float cy) {
        int now = 0;
        for (int g = 0; g < sections.length; g++) if (sections[g] <= scroll + 90 * u) now = g;
        boolean active = k.code == TAB + now;
        text.setTypeface(emojiFont);
        if (!active) { text.setColorFilter(grey); text.setAlpha(130); }
        label(c, k.label, cx, cy, k.size, k.r.width());
        text.setColorFilter(null);
        text.setAlpha(255);
        text.setTypeface(null);
        if (!active) return;
        fill.setColor(theme.accent);
        c.drawRoundRect(cx - 34 * u, k.r.bottom - 16 * u, cx + 34 * u, k.r.bottom - 8 * u, 4 * u, 4 * u, fill);
    }

    private void drawStrip(Canvas c, long ms) {
        c.save();
        boolean words = page != SEARCH_PAGE;
        c.clipRect(words ? left + 104 * kx : 0, 0, getWidth(), BAR * ky);
        c.translate(-stripX, 0);
        for (int i = 0; i < strip.size(); i++) {
            Key k = strip.get(i);
            if (k == down) {
                box.set(k.r);
                box.inset(8 * u, 14 * u);
                theme.drawKey(c, box, u, getWidth(), true, true, ms);
            }
            text.setColor(colour(k, ms));
            text.setTypeface(k.on ? Typeface.DEFAULT_BOLD : words ? null : emojiFont);
            if (words && suggestions.get(i).kind == Suggestion.TYPED) text.setAlpha(170);
            label(c, k.label, k.r.centerX(), k.r.centerY(), k.size, k.r.width() - 40 * u);
            if (words && i > 0) {
                fill.setColor(Theme.alpha(theme.textAt(k.r.left, getWidth(), ms), 60));
                c.drawRect(k.r.left - 1.5f * u, k.r.centerY() - 34 * u, k.r.left + 1.5f * u, k.r.centerY() + 34 * u, fill);
            }
        }
        text.setTypeface(null);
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
        text.setTypeface(null);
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
        text.setTypeface(null);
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
        float h = 164 * u, y = (down.r.top + (list.contains(down) ? LIST_TOP * ky - scroll : 0)) - 12 * u - h;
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
            text.setTypeface(emoji ? emojiFont : null);
            label(c, choices[i], x, y + h / 2, emoji ? 88 : 78, cellW * 0.86f);
        }
        text.setTypeface(null);
    }

    // ---- lists ----

    private final OverScroller scroller;
    private VelocityTracker tracker;

    private float mostScroll() { return Math.max(0, listHeight - (LIST_BOTTOM - LIST_TOP) * ky); }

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
    private enum Mode { NONE, KEY, LIST, STRIP, TOOLS, NUMBERS, CHOOSE, CURSOR, LANGUAGE, DONE }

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
        if (down == null || moved) return;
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
            Clips.remove(getContext(), clips.get(code - CLIP), System.currentTimeMillis());
            mode = Mode.DONE;
            flash("Clip deleted");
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
        if (!list.isEmpty() && y >= LIST_TOP * ky && y < LIST_BOTTOM * ky) {
            boolean flying = !scroller.isFinished();               // a touch only stops a list that is moving
            scroller.forceFinished(true);
            mode = Mode.LIST;
            down = flying ? null : find(list, x, y - LIST_TOP * ky + scroll, 1);
            tracker = VelocityTracker.obtain();
            tracker.addMovement(e);
        } else if (!strip.isEmpty() && y < BAR * ky && (page == SEARCH_PAGE || x > left + 100 * kx)) {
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
        if (!moved && Math.max(Math.abs(dx), Math.abs(dy)) > (mode == Mode.LIST || mode == Mode.STRIP ? 24 : 60) * u) {
            moved = true;
            handler.removeCallbacks(longPress);
            if (mode == Mode.KEY) handler.removeCallbacks(repeat);
            invalidate();
        }
        switch (mode) {
            case LIST:
                if (moved) { down = null; scrollTo(scroll + lastY - y); }
                break;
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
        else if (code == CLIP_CLEAR) { Clips.clear(System.currentTimeMillis()); refresh(); }
        else if (code >= STICKER) listener.onSticker(code - STICKER);
        else if (code == STICKER_TEXT) listener.onSticker(-1);
        else if (code >= FONT) {
            fontStyle = code - FONT;
            if (sinhala() && layouts.contains(Layouts.ENGLISH)) setLayout(Layouts.ENGLISH);
            setPage(LETTERS);
        } else if (code >= PIN) { Clips.togglePin(getContext(), clips.get(code - PIN)); refresh(); }
        else if (code >= CLIP) listener.onClip(clips.get(code - CLIP));
        else if (code >= TAB) { scroller.forceFinished(true); scrollTo(sections[code - TAB]); }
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
