package lk.offline.keyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.WindowInsets;
import android.widget.OverScroller;

import java.util.ArrayList;
import java.util.List;

import android.content.SharedPreferences;

/** The whole keyboard, drawn on one canvas. Coordinates use a 1440 x 940 design grid. */
public class KeyboardView extends View {

    public interface Listener {
        void onText(String text);       // symbols, emoji, long-press characters
        void onLetter(char letter);
        void onKey(int code);
        void onCursor(int steps);
        void onLigature(String text);
        void onSuggestion(String text);
        void onWordSuggestion(String text);
        void onClip(String text);
    }

    public static final int SHIFT = 1, DELETE = 2, SYMBOLS = 3, EMOJI = 4, LANG = 5, SPACE = 6,
            PERIOD = 7, ENTER = 8, ABC = 9, PAGE = 10,
            T_HOME = 20, T_LOCK = 21, T_EDIT = 23, T_AUTOCAP = 24, T_CLIP = 25, T_MIC = 26,
            E_LEFT = 30, E_RIGHT = 31, E_UP = 32, E_DOWN = 33, E_HOME = 34, E_END = 35,
            E_ALL = 36, E_COPY = 37, E_CUT = 38, E_PASTE = 39,
            LIGATURE = 40, SUGGEST = 41, DISMISS = 42, NUMPAD = 43, FIND = 44, CLIP_CLEAR = 45, NUMBER = 46,
            WORD_SUGGEST = 47;
    private static final int TAB = 100, CLIP = 200, PIN = 300, FONT_STYLE_BASE = 500;

    public static final int PHONETIC = 0, WIJESEKARA = 1, ENGLISH = 2;
    private static final String[] BADGE = {"සි", "විජේ", "EN"};
    private static final String[] NAME = {"සිංහල", "විජේසේකර", "ENGLISH"};

    public static final int LETTERS = 0, SYMBOL_PAGE = 1, EMOJI_PAGE = 2, EDIT_PAGE = 3, NUM_PAGE = 4,
            CLIP_PAGE = 5, SEARCH_PAGE = 6, FONT_PAGE = 7;

    private static final float W = 1440f, H = 940f;
    private static final int ACCENT = 0xFF4FC3F7;
    // theme colours: background, text, key top, key bottom, pressed, shadow
    private static final int[][] THEMES = {
        {0xFF313131, 0xFFF0F0F0, 0xFF6B6B6B, 0xFF505050, 0xFF808080, 0xFF141414},   // Classic
        {0xFF000000, 0xFFF0F0F0, 0xFF2E2E2E, 0xFF1F1F1F, 0xFF555555, 0xFF000000},   // Black
        {0xFFDDE1E6, 0xFF202124, 0xFFFFFFFF, 0xFFF4F5F7, 0xFFBFC5CC, 0xFF9AA0A6},   // Light
        {0xFF0B0B16, 0xFF5CFFE1, 0xFF1D1D36, 0xFF151528, 0xFF35356A, 0xFFB03CFF}    // Neon
    };
    private int BG, FG, KEY_TOP, KEY_BOTTOM, KEY_DOWN, SHADOW;
    private float gapX = 0, gapY = 0;

    private static final class Key {
        final RectF r;
        String label, hint;
        int code;          // 0 = types its label
        boolean cap;       // draws a raised key background
        Key(float x, float y, float w, float h) { r = new RectF(x, y, x + w, y + h); }
    }

    private final Listener listener;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Key> keys = new ArrayList<>();

    private int page = LETTERS, symbolPage = 0, emojiGroup = 0;

    // emoji page: one continuous, pixel-smooth list of all categories
    private static final float GRID_TOP = 160, GRID_BOTTOM = 750, CELL_W = 180, CELL_H = 147, SECTION_GAP = 30;
    private static final int GREEN = 0xFF25D366;
    private final OverScroller scroller;
    private final ColorMatrixColorFilter grey;
    private Typeface emojiFont;            // null = the phone's own emoji
    private VelocityTracker tracker;
    private String[][] emojiGroups;        // snapshot, so recents don't jump while typing
    private float[] sectionTop;
    private float emojiY, maxEmojiY, gridStartY, gridLastY;
    private int gridPointer = -1;
    private boolean gridDragging;
    private String gridPressed;
    private int shift = 0;                 // 0 off, 1 once, 2 caps lock
    private boolean manualShift;
    private long lastShiftTap;
    private boolean autoCap = true, ligatures = false, numericField = false, numberRow = false, incognito;
    private int fontStyle;
    private int layout = ENGLISH;
    private final List<Integer> layouts = new ArrayList<>();
    private List<String> wordSuggestions = new ArrayList<>();
    private String suggestion, query = "";
    private int clipScroll = 0;
    private float sx = 1, sy = 1;
    private int bottomInset = 0;

    private Key down;
    private int pointer = -1;
    private float startX, startY, lastX;
    private boolean consumed;

    private static final String[][] SYMBOLS_1 = {
        {"1","2","3","4","5","6","7","8","9","0"},
        {"@","#","රු","_","&","-","+","(",")","/"},
        {"*","\"","'",":",";","!","?"}
    };
    private static final String[][] SYMBOLS_2 = {
        {"~","`","|","•","√","π","÷","×","¶","∆"},
        {"£","¢","€","¥","^","°","=","{","}","\\"},
        {"%","©","®","™","✓","[","]"}
    };

    public KeyboardView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        text.setTextAlign(Paint.Align.CENTER);
        scroller = new OverScroller(context);
        ColorMatrix m = new ColorMatrix();
        m.setSaturation(0);
        grey = new ColorMatrixColorFilter(m);
        try {
            emojiFont = Typeface.createFromAsset(context.getAssets(), "NotoColorEmoji.ttf");
        } catch (RuntimeException e) {
            emojiFont = null;              // font file missing
        }
        setTheme(0);
        layouts.add(PHONETIC);
        layouts.add(ENGLISH);
        build();
    }

    // ---- state ----

    private void setTheme(int i) {
        int[] t = THEMES[Math.max(0, Math.min(i, THEMES.length - 1))];
        BG = t[0]; FG = t[1]; KEY_TOP = t[2]; KEY_BOTTOM = t[3]; KEY_DOWN = t[4]; SHADOW = t[5];
    }

    public void applySettings(SharedPreferences p) {
        setTheme(p.getInt("theme", 0));
        gapX = p.getInt("gapX", 8) - 8;
        gapY = p.getInt("gapY", 8) - 8;
        numberRow = p.getBoolean("numberRow", false);
        autoCap = p.getBoolean("autoCap", true);
        layouts.clear();
        if (p.getBoolean("phonetic", true)) layouts.add(PHONETIC);
        if (p.getBoolean("wijesekara", false)) layouts.add(WIJESEKARA);
        if (p.getBoolean("english", true)) layouts.add(ENGLISH);
        if (layouts.isEmpty()) layouts.add(ENGLISH);
        if (!layouts.contains(layout)) layout = layouts.get(layouts.size() - 1);
        build();
        invalidate();
    }

    public void setPage(int p) {
        cancelTouch();
        page = p;
        symbolPage = 0;
        resetGrid();
        emojiGroups = null;
        clipScroll = 0;
        query = "";
        suggestion = null;
        build();
        invalidate();
    }

    public int page() { return page; }
    public int layout() { return layout; }
    public boolean sinhala() { return layout != ENGLISH; }
    private int nextLayout() { return layouts.get((layouts.indexOf(layout) + 1) % layouts.size()); }
    public void toggleLanguage() {
        layout = nextLayout();
        shift = 0; manualShift = false; ligatures = false;
        build();
        invalidate();
        setAlpha(0.4f);
        animate().alpha(1f).setDuration(120);
    }
    public void toggleLigatures() { ligatures = !ligatures; build(); invalidate(); }
    public void setNumericField(boolean n) { numericField = n; ligatures = false; }
    public void setSuggestion(String s) {
        if (s == null ? suggestion == null : s.equals(suggestion)) return;
        suggestion = s;
        build();
        invalidate();
    }
    public void refresh() { build(); invalidate(); }
    public String query() { return query; }
    public boolean autoCap() { return autoCap; }
    public void toggleAutoCap() {
        autoCap = !autoCap;
        if (!autoCap && shift == 1) shift = 0;
        build();
        invalidate();
    }
    public void setIncognito(boolean active) { incognito = active; invalidate(); }
    public boolean incognito() { return incognito; }
    public int fontStyle() { return fontStyle; }
    public void setWordSuggestions(List<String> suggestions) {
        List<String> next = suggestions == null ? new ArrayList<>() : new ArrayList<>(suggestions);
        if (wordSuggestions.equals(next)) return;
        wordSuggestions = next;
        build();
        invalidate();
    }
    public boolean shifted() { return shift > 0; }
    public void cycleShift() {
        long now = android.os.SystemClock.uptimeMillis();
        if (shift == 2) {
            shift = 0;
            manualShift = false;
            lastShiftTap = 0;
        } else if (shift == 1 && manualShift) {
            if (now - lastShiftTap <= 400) {
                shift = 2;
            } else {
                shift = 0;
                manualShift = false;
                lastShiftTap = 0;
            }
        } else {
            shift = 1;
            manualShift = true;
            lastShiftTap = now;
        }
        build();
        invalidate();
    }
    public void consumeShift() {
        manualShift = false;
        lastShiftTap = 0;
        if (shift == 1) { shift = 0; build(); invalidate(); }
    }
    public void setAutoShift(boolean on) {
        if (!manualShift && shift != 2 && shift != (on ? 1 : 0)) {
            shift = on ? 1 : 0;
            build();
            invalidate();
        }
    }

    // ---- layout ----

    private Key add(float x, float y, float w, float h, String label, String hint, int code, boolean cap) {
        Key k = new Key(x, y, w, h);
        k.label = label; k.hint = hint; k.code = code; k.cap = cap;
        keys.add(k);
        return k;
    }

    private void build() {
        keys.clear();
        buildTopBar();
        if (page == LETTERS || page == SEARCH_PAGE) {
            if (layout == WIJESEKARA) buildWijesekara(); else buildLetters();
        } else if (page == SYMBOL_PAGE) buildSymbols();
        else if (page == EMOJI_PAGE) buildEmoji();
        else if (page == NUM_PAGE) buildNumpad();
        else if (page == CLIP_PAGE) buildClips();
        else if (page == FONT_PAGE) buildFonts();
        else buildEdit();
    }

    private static final String[] LIGATURES = {
        "\u0DCA\u200Dර", "\u0DCA\u200Dය", "ර\u0DCA\u200D", "ක\u0DCA\u200Dර", "ප\u0DCA\u200Dර",
        "ත\u0DCA\u200Dර", "න\u0DCA\u200Dද", "න\u0DCA\u200Dධ", "ණ\u0DCA\u200Dඩ", "ක\u0DCA\u200Dෂ",
        "ර\u0DCA\u200Dය", "ZWJ"
    };

    private void buildTopBar() {
        if (page == EMOJI_PAGE) {
            add(0, 0, 130, 150, "🔍", null, FIND, false);
            float w = (W - 130) / Emoji.TABS.length;
            for (int i = 0; i < Emoji.TABS.length; i++)
                add(130 + i * w, 0, w, 150, Emoji.TABS[i], null, TAB + i, false);
        } else if (page == SEARCH_PAGE) {
            List<String> found = Emoji.search(shownQuery());
            if (found.isEmpty()) add(20, 20, 1400, 125, "Type to search emoji", null, -1, false);
            for (int i = 0; i < found.size() && i < 8; i++) add(i * 180, 0, 180, 160, found.get(i), null, 0, false);
        } else if (suggestion != null) {
            add(20, 20, 1200, 125, suggestion.trim(), null, SUGGEST, true);
            add(1240, 20, 180, 125, "✕", null, DISMISS, false);
        } else if (page == FONT_PAGE) {
            add(20, 20, 1400, 125, "English styles", null, -1, false);
        } else if (page == LETTERS && !wordSuggestions.isEmpty() && !numberRow) {
            float w = W / wordSuggestions.size();
            for (int i = 0; i < wordSuggestions.size(); i++)
                add(i * w + 8, 12, w - 16, 136, wordSuggestions.get(i), null, WORD_SUGGEST, true);
        } else if (ligatures && layout != ENGLISH) {
            for (int i = 0; i < LIGATURES.length; i++)
                add(6 + i * 110, 20, 102, 125, LIGATURES[i], null, LIGATURE, true);
            add(1326, 20, 108, 125, "✕", null, T_AUTOCAP, false);
        } else if (numberRow) {
            add(4, 10, 156, 138, "", null, T_CLIP, true);
            for (int i = 0; i < 10; i++)
                add(170 + i * 127, 10, 119, 138, String.valueOf((i + 1) % 10), null, NUMBER, true);
        } else {
            int[] tools = {T_HOME, T_LOCK, T_EDIT, T_AUTOCAP, T_CLIP, T_MIC};
            float[] tx = {120, 360, 600, 840, 1080, 1320};
            for (int i = 0; i < tools.length; i++) add(tx[i] - 100, 0, 200, 160, "", null, tools[i], false);
        }
    }

    private void buildLetters() {
        String[] rows = {"QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM"};
        String[] hints = {"1234567890", "@#_&-+=()", "*\"':;!?"};
        float[] left = {9, 80, 224};
        float[] top = {186, 377, 568};
        for (int r = 0; r < 3; r++)
            for (int i = 0; i < rows[r].length(); i++) {
                char letter = rows[r].charAt(i);
                String label = String.valueOf(shift > 0 ? letter : Character.toLowerCase(letter));
                add(left[r] + i * 144, top[r], 126, 150, label,
                        hints[r].substring(i, i + 1), 0, true);
            }
        add(20, 568, 184, 150, "", null, SHIFT, false);
        add(1234, 568, 196, 150, "", null, DELETE, false);
        bottomRow(numericField ? "123" : "#", numericField ? NUMPAD : SYMBOLS);
    }

    // Wijesekara needs three more keys than QWERTY (ත, ල, ග), so it has its own columns.
    private static final String[][] WIJ = {
        {"ු","අ","ැ","ර","එ","හ","ම","ස","ද","ච"},
        {"්","ි","ා","ෙ","ට","ය","ව","න","ක","ත"},
        {"ඤ","ං","ජ","ඩ","ඉ","බ","ප","ල","ග"}
    };
    private static final String[][] WIJ_SHIFT = {
        {"ූ","උ","ෑ","ඍ","ඒ","ශ","ඹ","ෂ","ධ","ඡ"},
        {"ෟ","ී","ෘ","ෆ","ඨ","\u0DCA\u200Dය","ළු","ණ","ඛ","ථ"},
        {"ඥ","ඃ","ඣ","ඪ","ඊ","භ","ඵ","ළ","ඝ"}
    };
    private static final String[][] WIJ_HINT = {
        {"1","2","3","4","5","6","7","8","9","0"},
        {"@","#","_","&","-","+","(",")","ඳ","/"},
        {"*","ඞ","ඦ","ඬ",":",";","!","?","ඟ"}
    };

    private void buildWijesekara() {
        String[][] w = shift > 0 ? WIJ_SHIFT : WIJ;
        float pitch = W / 11;
        for (int r = 0; r < 3; r++)
            for (int i = 0; i < w[r].length; i++) {
                if (r < 2) add(9 + i * 144, 186 + r * 191, 126, 150, w[r][i], WIJ_HINT[r][i], 0, true);
                else add((i + 1) * pitch + 6, 568, pitch - 12, 150, w[r][i], WIJ_HINT[r][i], 0, true);
            }
        add(6, 568, pitch - 12, 150, "", null, SHIFT, false);
        add(10 * pitch + 6, 568, pitch - 12, 150, "", null, DELETE, false);
        bottomRow(numericField ? "123" : "#", numericField ? NUMPAD : SYMBOLS);
    }

    private void bottomRow(String modeLabel, int modeCode) {
        if (page == SEARCH_PAGE) add(20, 759, 180, 150, "ABC", null, ABC, false);
        else add(20, 759, 180, 150, modeLabel, null, modeCode, false);
        add(212, 759, 146, 150, "", ",", EMOJI, false);
        add(368, 759, 126, 150, BADGE[nextLayout()], null, LANG, true);
        add(512, 759, 557, 150, page == SEARCH_PAGE ? "🔍 " + shownQuery() : NAME[layout], null, SPACE, true);
        add(1085, 759, 140, 150, ".", "…", PERIOD, false);
        add(1234, 759, 196, 150, "", null, ENTER, false);
    }

    private void buildSymbols() {
        String[][] s = symbolPage == 0 ? SYMBOLS_1 : SYMBOLS_2;
        float[] top = {186, 377, 568};
        for (int r = 0; r < 3; r++) {
            float left = r == 2 ? 224 : 9;
            for (int i = 0; i < s[r].length; i++)
                add(left + i * 144, top[r], 126, 150, s[r][i], null, 0, true);
        }
        add(20, 568, 184, 150, symbolPage == 0 ? "1/2" : "2/2", null, PAGE, false);
        add(1234, 568, 196, 150, "", null, DELETE, false);
        bottomRow("ABC", ABC);
    }

    private void buildNumpad() {
        String[][] n = {{"1","2","3","-"}, {"4","5","6","+"}, {"7","8","9",""}, {"*","0","#","."}};
        for (int r = 0; r < 4; r++)
            for (int i = 0; i < 4; i++)
                if (!n[r][i].isEmpty()) add(9 + i * 288, 176 + r * 152, 270, 134, n[r][i], null, 0, true);
        add(873, 480, 270, 134, "", null, DELETE, true);
        add(1161, 176, 270, 134, "ABC", null, ABC, false);
        add(1161, 328, 270, 134, "?123", null, SYMBOLS, false);
        add(1161, 480, 270, 134, ",", null, 0, false);
        add(1161, 632, 270, 134, "", null, ENTER, true);
    }

    private void buildEmoji() {
        if (emojiGroups == null) loadEmoji();
        add(20, 759, 220, 150, "ABC", null, ABC, false);
        add(400, 772, 640, 124, "", null, SPACE, true);
        add(1200, 759, 220, 150, "", null, DELETE, false);
    }

    private void loadEmoji() {
        int n = Emoji.TABS.length;
        emojiGroups = new String[n][];
        sectionTop = new float[n];
        float y = 0;
        emojiGroup = -1;
        for (int g = 0; g < n; g++) {
            emojiGroups[g] = Emoji.group(g).clone();
            sectionTop[g] = y;
            int rows = (emojiGroups[g].length + 7) / 8;
            if (rows > 0) {
                y += rows * CELL_H + SECTION_GAP;
                if (emojiGroup < 0) emojiGroup = g;
            }
        }
        maxEmojiY = Math.max(0, y - SECTION_GAP - (GRID_BOTTOM - GRID_TOP));
        emojiY = 0;
    }

    private List<String> clips = new ArrayList<>();

    private void buildClips() {
        clips = Clips.all();
        for (int i = clipScroll; i < clips.size() && i < clipScroll + 4; i++) {
            float y = 170 + (i - clipScroll) * 145;
            String one = clips.get(i).replace('\n', ' ').trim();
            if (one.length() > 36) one = one.substring(0, Character.isHighSurrogate(one.charAt(35)) ? 35 : 36) + "…";
            add(9, y, 1232, 130, one, null, CLIP + i, true);
            add(1259, y, 172, 130, Clips.isPinned(clips.get(i)) ? "★" : "☆", null, PIN + i, true);
        }
        if (clips.isEmpty()) add(9, 330, 1422, 150, "Nothing copied yet", null, -1, false);
        add(20, 759, 220, 150, "ABC", null, ABC, false);
        add(512, 759, 557, 150, "Clear history", null, CLIP_CLEAR, true);
        add(1234, 759, 196, 150, "", null, ENTER, false);
    }

    private void buildEdit() {
        String[] labels = {"Home","▲","End","Select all", "◀","▼","▶","Copy"};
        int[] codes = {E_HOME, E_UP, E_END, E_ALL, E_LEFT, E_DOWN, E_RIGHT, E_COPY};
        for (int i = 0; i < 8; i++)
            add(9 + i % 4 * 360, 200 + i / 4 * 180, 342, 156, labels[i], null, codes[i], true);
        add(9, 560, 342, 156, "Cut", null, E_CUT, true);
        add(369, 560, 342, 156, "Paste", null, E_PASTE, true);
        add(20, 759, 220, 150, "ABC", null, ABC, false);
        add(512, 759, 557, 150, "SPACE", null, SPACE, true);
        add(1085, 759, 140, 150, "", null, DELETE, false);
        add(1234, 759, 196, 150, "", null, ENTER, false);
    }

    private void buildFonts() {
        for (int i = 0; i < EnglishFonts.count(); i++) {
            int col = i % 3, row = i / 3;
            add(8 + col * 480, 170 + row * 96, 464, 88, EnglishFonts.preview(i),
                    EnglishFonts.name(i), FONT_STYLE_BASE + i, true);
        }
        add(20, 759, 220, 150, "ABC", null, ABC, false);
        add(400, 759, 640, 150, EnglishFonts.name(fontStyle), null, -1, false);
        add(1200, 759, 220, 150, "", null, DELETE, false);
    }

    // ---- sizing ----

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        float natural = width * H / W;
        float max = getResources().getDisplayMetrics().heightPixels * 0.55f;   // landscape
        int height = (int) Math.min(natural, max);
        setMeasuredDimension(width, height + bottomInset);
    }

    @Override public WindowInsets onApplyWindowInsets(WindowInsets insets) {
        int b = insets.getSystemWindowInsetBottom();
        if (b != bottomInset) { bottomInset = b; requestLayout(); }
        return insets;
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        sx = w / W;
        sy = (h - bottomInset) / H;
    }

    // ---- drawing ----

    @Override protected void onDraw(Canvas canvas) {
        canvas.drawColor(BG);
        canvas.save();
        canvas.scale(sx, sy);
        if (page == EMOJI_PAGE) drawEmojiGrid(canvas);
        for (Key k : keys) {
            boolean isEmoji = page == EMOJI_PAGE && (k.code == FIND || k.code >= TAB)
                    || page == SEARCH_PAGE && k.code == 0 && k.r.top < GRID_TOP;
            text.setTypeface(isEmoji ? emojiFont : null);
            draw(canvas, k);
        }
        text.setTypeface(null);
        canvas.restore();
    }

    private void draw(Canvas c, Key k) {
        boolean pressed = k == down;
        float cx = k.r.centerX(), cy = k.r.centerY();
        if (k.cap) {
            RectF r = new RectF(k.r.left + gapX, k.r.top + gapY, k.r.right - gapX, k.r.bottom - gapY);
            fill.setShader(null);
            fill.setColor(SHADOW);
            RectF s = new RectF(r.left, r.top + 6, r.right, r.bottom + 6);
            c.drawRoundRect(s, 34, 34, fill);
            fill.setColor(pressed ? KEY_DOWN : 0xFFFFFFFF);
            if (!pressed) fill.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                    KEY_TOP, KEY_BOTTOM, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, 34, 34, fill);
            fill.setShader(null);
        } else if (pressed) {
            fill.setColor(KEY_DOWN);
            c.drawRoundRect(k.r, 34, 34, fill);
        }

        text.setColor(FG);
        fill.setColor(FG);
        line.setColor(FG);
        line.setStrokeWidth(8);

        if (k.code >= T_HOME && k.code <= T_MIC && !k.label.equals("✕")) { drawTool(c, k.code, cx, 80); return; }

        if (page == EMOJI_PAGE && k.code == FIND) {
            text.setColorFilter(grey);
            label(c, k.label, cx, cy + 20, 60);
            text.setColorFilter(null);
            return;
        }

        if (page == EMOJI_PAGE && k.code >= TAB && k.code < TAB + Emoji.TABS.length) {
            boolean active = k.code == TAB + emojiGroup;
            if (!active) { text.setColorFilter(grey); text.setAlpha(150); }
            label(c, k.label, cx, cy + 20, 60);
            text.setColorFilter(null);
            text.setAlpha(255);
            if (active) {
                fill.setColor(GREEN);
                c.drawRoundRect(new RectF(k.r.left + 16, 148, k.r.right - 16, 156), 4, 4, fill);
            }
            return;
        }

        switch (k.code == SYMBOLS && !k.label.equals("#") ? 0 : k.code) {
            case SHIFT: {
                if (shift == 2) line.setColor(ACCENT);
                if (shift == 1) line.setStrokeWidth(14);
                float x = layout == WIJESEKARA ? cx : 107;
                poly(c, x - 25, 643, x, 618, x + 25, 643);
                poly(c, x, 620, x, 670);
                if (shift == 2) poly(c, x - 25, 686, x + 25, 686);
                break;
            }
            case DELETE: {
                float x = cx;
                poly(c, x - 2, cy - 25, x - 27, cy, x - 2, cy + 25);
                poly(c, x - 25, cy, x + 25, cy);
                break;
            }
            case ENTER:
                poly(c, cx - 29, cy - 1, cx - 12, cy + 17, cx + 23, cy - 18);
                break;
            case EMOJI: {
                line.setStrokeWidth(6);
                c.drawCircle(287, 836, 27, line);
                c.drawCircle(278, 829, 4.5f, fill);
                c.drawCircle(296, 829, 4.5f, fill);
                c.drawArc(new RectF(273, 826, 301, 852), 25, 130, false, line);
                label(c, ",", 322, 802, 42);
                break;
            }
            case SYMBOLS: {
                line.setStrokeWidth(7);
                poly(c, 96, 810, 96, 862);
                poly(c, 118, 810, 118, 862);
                poly(c, 81, 825, 133, 825);
                poly(c, 81, 847, 133, 847);
                break;
            }
            case PERIOD:
                c.drawCircle(1150, 863, 5.5f, fill);
                label(c, "…", 1186, 802, 42);
                break;
            case LANG:
            case SPACE:
                label(c, k.label, cx, cy + 21, 58);
                break;
            default: {
                boolean letter = (page == LETTERS || page == SEARCH_PAGE) && k.code == 0 && cy > 160;
                if (k.code == SYMBOLS) letter = false;
                String s = k.label;
                if (letter && layout == PHONETIC && shift == 0) s = s.toLowerCase();   // case changes the sound
                float size = letter ? (layout == WIJESEKARA ? 72 : 88) : cy < 160 && k.code == 0 ? 80
                        : k.code >= CLIP && k.code < PIN ? 50 : k.code == LIGATURE ? (k.label.equals("ZWJ") ? 40 : 54)
                        : k.label.length() > 2 && page != SYMBOL_PAGE ? 54 : 70;
                label(c, s, cx, cy + size * 0.36f, size);
                if (k.hint != null) label(c, k.hint, k.r.right - 27, k.r.top + 41, 42);
            }
        }
    }

    private void label(Canvas c, String s, float x, float y, float size) {
        text.setTextSize(size);
        c.drawText(s, x, y, text);
    }

    private void poly(Canvas c, float... p) {
        Path path = new Path();
        path.moveTo(p[0], p[1]);
        for (int i = 2; i < p.length; i += 2) path.lineTo(p[i], p[i + 1]);
        c.drawPath(path, line);
    }

    private void drawTool(Canvas c, int code, float x, float y) {
        line.setStrokeWidth(9);
        switch (code) {
            case T_HOME: {
                Typeface previous = text.getTypeface();
                text.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
                label(c, "K", x, y + 22, 64);
                text.setTypeface(previous);
                break;
            }
            case T_LOCK:
                line.setColor(incognito ? GREEN : FG);
                fill.setColor(incognito ? GREEN : FG);
                if (incognito) {
                    c.drawArc(new RectF(x - 13, y - 29, x + 13, y - 1), 200, 140, false, line);
                    poly(c, x - 13, y - 11, x - 13, y - 6);
                    poly(c, x + 13, y - 24, x + 13, y - 18);
                } else {
                    c.drawArc(new RectF(x - 13, y - 29, x + 13, y - 1), 180, 180, false, line);
                    poly(c, x - 13, y - 15, x - 13, y - 6);
                    poly(c, x + 13, y - 15, x + 13, y - 6);
                }
                c.drawRoundRect(new RectF(x - 25, y - 11, x + 25, y + 32), 8, 8, fill);
                fill.setColor(BG);
                c.drawCircle(x, y + 11, 6, fill);
                break;
            case T_EDIT: {
                Path p = new Path();
                p.moveTo(x - 24, y + 13); p.lineTo(x - 24, y - 2); p.lineTo(x + 10, y - 31);
                p.lineTo(x + 24, y - 17); p.lineTo(x - 9, y + 13); p.close();
                c.drawPath(p, fill);
                fill.setColor(BG);
                c.drawCircle(x + 9, y - 17, 4, fill);
                poly(c, x - 23, y + 27, x + 23, y + 27);
                break;
            }
            case T_AUTOCAP:
                text.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
                label(c, "A", x, y + 18, 54);
                text.setTypeface(null);
                break;
            case T_CLIP:
                c.drawRoundRect(new RectF(x - 29, y - 26, x + 29, y + 32), 7, 7, fill);
                c.drawCircle(x, y - 24, 9, fill);
                line.setColor(BG);
                line.setStrokeWidth(6);
                poly(c, x - 13, y - 9, x + 13, y - 9);
                poly(c, x - 13, y + 4, x + 13, y + 4);
                poly(c, x - 13, y + 17, x + 2, y + 17);
                break;
            case T_MIC:
                c.drawRoundRect(new RectF(x - 10, y - 32, x + 10, y + 8), 10, 10, fill);
                line.setStrokeWidth(6);
                c.drawArc(new RectF(x - 20, y - 22, x + 20, y + 18), 10, 160, false, line);
                poly(c, x, y + 19, x, y + 29);
                break;
        }
    }

    // ---- emoji grid ----

    private void drawEmojiGrid(Canvas c) {
        c.save();
        c.clipRect(0, GRID_TOP, W, GRID_BOTTOM);
        text.setColor(FG);
        text.setTextSize(88);
        text.setTypeface(emojiFont);
        for (int g = 0; g < emojiGroups.length; g++) {
            float top = GRID_TOP + sectionTop[g] - emojiY;
            String[] group = emojiGroups[g];
            for (int i = 0; i < group.length; i++) {
                float y = top + i / 8 * CELL_H;
                if (y + CELL_H < GRID_TOP || y > GRID_BOTTOM) continue;
                float x = i % 8 * CELL_W;
                if (group[i] == gridPressed) {
                    fill.setColor(KEY_DOWN);
                    c.drawRoundRect(new RectF(x + 12, y + 6, x + CELL_W - 12, y + CELL_H - 6), 30, 30, fill);
                }
                c.drawText(group[i], x + CELL_W / 2, y + CELL_H / 2 + 31, text);
            }
        }
        text.setTypeface(null);
        c.restore();
    }

    private String emojiAt(float x, float y) {
        float inList = y - GRID_TOP + emojiY;
        for (int g = 0; g < emojiGroups.length; g++) {
            float local = inList - sectionTop[g];
            if (local < 0) continue;
            int i = (int) (local / CELL_H) * 8 + Math.min(7, Math.max(0, (int) (x / CELL_W)));
            if (local < (emojiGroups[g].length + 7) / 8 * CELL_H)
                return i < emojiGroups[g].length ? emojiGroups[g][i] : null;
        }
        return null;
    }

    private void scrollEmoji(float y) {
        emojiY = Math.max(0, Math.min(maxEmojiY, y));
        for (int g = 0; g < emojiGroups.length; g++)          // highlight the category in view
            if (emojiGroups[g].length > 0 && sectionTop[g] <= emojiY + CELL_H / 2) emojiGroup = g;
        invalidate();
    }

    @Override public void computeScroll() {
        if (page == EMOJI_PAGE && scroller.computeScrollOffset()) {
            scrollEmoji(scroller.getCurrY());
            postInvalidateOnAnimation();
        }
    }

    private void finishGridTap() {
        String emoji = gridPressed;
        endGrid();
        if (emoji != null) {
            Emoji.used(emoji);
            listener.onText(emoji);
        }
    }

    private void endGrid() {
        gridPointer = -1;
        gridPressed = null;
        gridDragging = false;
        if (tracker != null) { tracker.recycle(); tracker = null; }
        invalidate();
    }

    private void resetGrid() {
        scroller.forceFinished(true);
        endGrid();
    }

    /** Returns true if the event belonged to the emoji list (tap, drag or fling). */
    private boolean gridTouch(MotionEvent e) {
        if (page != EMOJI_PAGE) return false;
        int i = e.getActionIndex();
        if (tracker != null) tracker.addMovement(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                float x = e.getX(i) / sx, y = e.getY(i) / sy;
                if (y < GRID_TOP || y >= GRID_BOTTOM) { finishGridTap(); return false; }
                if (down != null) release();
                if (page != EMOJI_PAGE) return true;
                finishGridTap();
                boolean moving = !scroller.isFinished();       // a touch only stops a fling
                scroller.forceFinished(true);
                gridPointer = e.getPointerId(i);
                gridStartY = gridLastY = y;
                gridPressed = moving ? null : emojiAt(x, y);
                tracker = VelocityTracker.obtain();
                tracker.addMovement(e);
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                int p = e.findPointerIndex(gridPointer);
                if (p < 0) return false;
                float y = e.getY(p) / sy;
                if (!gridDragging && Math.abs(y - gridStartY) > 30) {
                    gridDragging = true;
                    gridPressed = null;
                }
                if (gridDragging) scrollEmoji(emojiY + gridLastY - y);
                gridLastY = y;
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                if (e.getPointerId(i) != gridPointer) return false;
                if (gridDragging && tracker != null) {
                    tracker.computeCurrentVelocity(1000);
                    int v = (int) (-tracker.getYVelocity(gridPointer) / sy);
                    scroller.fling(0, (int) emojiY, 0, v, 0, 0, 0, (int) maxEmojiY);
                    endGrid();
                    postInvalidateOnAnimation();
                } else {
                    if (gridPressed != null) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    finishGridTap();
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                resetGrid();
                return false;
        }
        return false;
    }

    // ---- touch ----

    private final Runnable repeat = new Runnable() {
        @Override public void run() {
            if (down == null) return;
            consumed = true;
            listener.onKey(down.code);
            handler.postDelayed(this, 50);
        }
    };

    private final Runnable longPress = () -> {
        if (down == null) return;
        if (down.hint != null) { if (page == SEARCH_PAGE) return; KeyboardView.this.listener.onText(down.hint); }
        else if (down.code == SPACE || down.code == LANG) KeyboardView.this.listener.onKey(-SPACE);   // keyboard picker
        else return;
        consumed = true;
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
    };

    private Key find(float x, float y) {
        Key best = null;
        float bestDistance = 40 * 40;      // forgive taps in the gaps between keys
        for (Key k : keys) {
            if (k.r.contains(x, y)) return k;
            float dx = Math.max(0, Math.max(k.r.left - x, x - k.r.right));
            float dy = Math.max(0, Math.max(k.r.top - y, y - k.r.bottom));
            float d = dx * dx + dy * dy;
            if (d < bestDistance) { bestDistance = d; best = k; }
        }
        return best;
    }

    private void cancelTouch() {
        handler.removeCallbacks(repeat);
        handler.removeCallbacks(longPress);
        down = null;
        pointer = -1;
    }

    private void press(float x, float y, int id) {
        down = find(x, y);
        pointer = id;
        startX = lastX = x;
        startY = y;
        consumed = false;
        if (down == null) return;
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        if (page != SEARCH_PAGE && (down.code == DELETE || down.code >= E_LEFT && down.code <= E_DOWN)) {
            listener.onKey(down.code);
            consumed = true;
            handler.postDelayed(repeat, 400);
        } else {
            handler.postDelayed(longPress, 350);
        }
        invalidate();
    }

    private void release() {
        Key k = down;
        boolean done = consumed;
        cancelTouch();
        invalidate();
        if (k == null || done) return;
        if (k.code == NUMBER) {
            listener.onText(k.label);
        } else if (k.code == 0) {
            if (page == SEARCH_PAGE) {
                if (k.r.centerY() < 160) { Emoji.used(k.label); listener.onText(k.label); return; }
                char c = k.label.charAt(0);
                query += layout == WIJESEKARA ? k.label
                        : String.valueOf(shift > 0 ? c : Character.toLowerCase(c));
                consumeShift();
                searchChanged();
            } else if (page == LETTERS) {
                if (layout == WIJESEKARA) {
                    for (char c : k.label.toCharArray()) listener.onLetter(c);
                } else {
                    char c = k.label.charAt(0);
                    listener.onLetter(shift > 0 ? c : Character.toLowerCase(c));
                }
            } else {
                listener.onText(k.label);
            }
        } else if (k.code == PAGE) {
            symbolPage ^= 1; build();
        } else if (k.code == LIGATURE) {
            listener.onLigature(k.label.equals("ZWJ") ? "\u200D" : k.label);
        } else if (k.code == SUGGEST) {
            String s = suggestion;
            setSuggestion(null);
            listener.onSuggestion(s);
        } else if (k.code == DISMISS) {
            setSuggestion(null);
        } else if (k.code == WORD_SUGGEST) {
            listener.onWordSuggestion(k.label);
        } else if (k.code >= FONT_STYLE_BASE && k.code < FONT_STYLE_BASE + EnglishFonts.count()) {
            fontStyle = k.code - FONT_STYLE_BASE;
            setPage(LETTERS);
        } else if (k.code == FIND) {
            setPage(SEARCH_PAGE);
        } else if (k.code == CLIP_CLEAR) {
            Clips.clear(); clipScroll = 0; build();
        } else if (k.code >= PIN) {
            if (k.code - PIN < clips.size()) Clips.togglePin(clips.get(k.code - PIN));
            build();
        } else if (k.code >= CLIP) {
            if (k.code - CLIP < clips.size()) listener.onClip(clips.get(k.code - CLIP));
        } else if (k.code >= TAB) {
            int g = k.code - TAB;
            if (emojiGroups[g].length > 0) {
                scroller.forceFinished(true);
                emojiGroup = g;
                emojiY = Math.min(maxEmojiY, sectionTop[g]);
                invalidate();
            }
        } else if (page == SEARCH_PAGE && k.code == DELETE) {
            eraseQuery();
        } else if (page == SEARCH_PAGE && k.code == SPACE) {
            query += " "; searchChanged();
        } else if (page == SEARCH_PAGE && k.code == ENTER) {
            setPage(LETTERS);
        } else if (k.code >= 0) {
            listener.onKey(k.code);
        }
    }

    private void eraseQuery() {
        if (!query.isEmpty()) { query = query.substring(0, query.length() - 1); searchChanged(); }
    }

    /** The search words as shown: English as typed, otherwise converted to Sinhala. */
    private String shownQuery() {
        if (layout == WIJESEKARA) return Wijesekara.convert(query);
        if (layout == PHONETIC && Emoji.search(query).isEmpty()) return Translit.convert(query);
        return query;
    }

    private void searchChanged() {
        build();
        invalidate();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (gridTouch(e)) return true;
        int i = e.getActionIndex();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN:
                if (down != null) release();           // fast typing: finish the previous key first
                press(e.getX(i) / sx, e.getY(i) / sy, e.getPointerId(i));
                break;
            case MotionEvent.ACTION_MOVE: {
                int p = e.findPointerIndex(pointer);
                if (p < 0 || down == null) break;
                float x = e.getX(p) / sx, y = e.getY(p) / sy;
                if (down.code == SPACE) {              // swipe on space moves the cursor
                    int steps = (int) ((x - lastX) / 45);
                    if (steps != 0 && (consumed || Math.abs(x - startX) > 70)) {
                        handler.removeCallbacks(longPress);
                        consumed = true;
                        lastX += steps * 45;
                        listener.onCursor(steps);
                    }
                } else if (page == CLIP_PAGE && y > 160 && y < 750) {
                    if (Math.abs(y - startY) > 50) {   // a swipe is not a tap
                        handler.removeCallbacks(longPress);
                        consumed = true;
                    }
                    int rows = (int) ((down.r.centerY() - y) / 145);
                    int max = Math.max(0, clips.size() - 4);
                    int next = Math.max(0, Math.min(max, clipScroll + rows));
                    if (next != clipScroll) {
                        handler.removeCallbacks(longPress);
                        clipScroll = next;
                        consumed = true;
                        build();
                        down = find(x, y);
                        invalidate();
                    }
                }
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                if (e.getPointerId(i) == pointer) release();
                break;
            case MotionEvent.ACTION_CANCEL:
                cancelTouch();
                invalidate();
                break;
        }
        return true;
    }

    @Override protected void onDetachedFromWindow() {
        cancelTouch();
        resetGrid();
        super.onDetachedFromWindow();
    }
}