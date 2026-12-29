package lk.offline.keyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;

import java.util.ArrayList;
import java.util.List;

/** The whole keyboard, drawn on one canvas. Coordinates use a 1440 x 940 design grid. */
public class KeyboardView extends View {

    public interface Listener {
        void onText(String text);       // symbols, emoji, long-press characters
        void onLetter(char letter);
        void onKey(int code);
        void onCursor(int steps);
    }

    public static final int SHIFT = 1, DELETE = 2, SYMBOLS = 3, EMOJI = 4, LANG = 5, SPACE = 6,
            PERIOD = 7, ENTER = 8, ABC = 9, PAGE = 10,
            T_HIDE = 20, T_LOCK = 21, T_TRANSLATE = 22, T_EDIT = 23, T_AUTOCAP = 24, T_CLIP = 25, T_MIC = 26,
            E_LEFT = 30, E_RIGHT = 31, E_UP = 32, E_DOWN = 33, E_HOME = 34, E_END = 35,
            E_ALL = 36, E_COPY = 37, E_CUT = 38, E_PASTE = 39;

    public static final int LETTERS = 0, SYMBOL_PAGE = 1, EMOJI_PAGE = 2, EDIT_PAGE = 3;

    private static final float W = 1440f, H = 940f;
    private static final int BG = 0xFF313131, FG = 0xFFF0F0F0, KEY_TOP = 0xFF6B6B6B,
            KEY_BOTTOM = 0xFF505050, KEY_DOWN = 0xFF808080, SHADOW = 0xFF141414, ACCENT = 0xFF4FC3F7;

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

    private int page = LETTERS, symbolPage = 0, emojiGroup = 0, emojiScroll = 0;
    private int shift = 0;                 // 0 off, 1 once, 2 caps lock
    private boolean manualShift;
    private boolean sinhala = false, autoCap = true;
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

    private static final String[] EMOJI_GROUPS = {
        "😀 😃 😄 😁 😆 😅 🤣 😂 🙂 🙃 😉 😊 😇 🥰 😍 🤩 😘 😗 😚 😙 😋 😛 😜 🤪 😝 🤑 🤗 🤭 🤫 🤔 🤐 🤨 😐 😑 😶 😏 😒 🙄 😬 😌 😔 😪 🤤 😴 😷 🤒 🤕 🤢 🤮 🤧 🥵 🥶 🥴 😵 🤯 🤠 🥳 😎 🤓 🧐 😕 😟 🙁 😮 😯 😲 😳 🥺 😦 😧 😨 😰 😥 😢 😭 😱 😖 😣 😞 😓 😩 😫 🥱 😤 😡 😠 🤬",
        "👍 👎 👌 ✌️ 🤞 🤟 🤘 🤙 👈 👉 👆 👇 ☝️ ✋ 🤚 🖐️ 🖖 👋 💪 🙏 👏 🙌 👐 🤲 🤝 ✊ 👊 🤛 🤜 ✍️ 💅 👀 👄 🧠 👶 🧒 👦 👧 🧑 👨 👩 🧓 👴 👵",
        "❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 💕 💞 💓 💗 💖 💘 💝 💯 ✨ ⭐ 🌟 🔥 💥 💫 🎉 🎊 🎂 🎁 🎈 🏆 ✅ ❌ ❓ ❗ ⚠️ 🔔 💤 💬",
        "🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🐘 🐔 🐧 🐦 🦆 🦅 🦉 🐝 🦋 🐌 🐞 🐢 🐍 🐙 🐠 🐬 🐳 🌸 🌹 🌺 🌻 🌼 🌷 🌱 🌴 🌳 🍀 🍁 🌞 🌝 🌚 🌧️ ⛈️ 🌈 🌊",
        "🍏 🍎 🍐 🍊 🍋 🍌 🍉 🍇 🍓 🍒 🍑 🥭 🍍 🥥 🥝 🍅 🥑 🥦 🥒 🌶️ 🌽 🥕 🍞 🧀 🍳 🥞 🍗 🍔 🍟 🍕 🌭 🥪 🌮 🍜 🍝 🍛 🍚 🍣 🍤 🍦 🍩 🍪 🍰 🍫 🍬 ☕ 🍵 🥤 🍹 🍺",
        "🚗 🚕 🚌 🚓 🚑 🚒 🚚 🚜 🏍️ 🛵 🚲 🛺 🚂 🚆 ✈️ 🚀 🚁 ⛵ 🚢 🏠 🏡 🏢 🏥 🏫 ⛪ 🛕 🕌 🏖️ 🏝️ ⛰️ ⚽ 🏀 🏏 🏐 🎾 🏸 🎮 🎲 🎸 🎧 📱 💻 📷 📺 ⏰ 💡 💰 💳 📚 ✏️ 🔒 🔑"
    };
    private static final String[] EMOJI_TABS = {"😀", "👍", "❤️", "🐶", "🍎", "🚗"};
    private final String[][] emoji = new String[EMOJI_GROUPS.length][];

    public KeyboardView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        for (int i = 0; i < EMOJI_GROUPS.length; i++) emoji[i] = EMOJI_GROUPS[i].split(" ");
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        text.setTextAlign(Paint.Align.CENTER);
        build();
    }

    // ---- state ----

    public void setPage(int p) {
        cancelTouch();
        page = p;
        symbolPage = 0;
        emojiScroll = 0;
        build();
        invalidate();
    }

    public int page() { return page; }
    public boolean sinhala() { return sinhala; }
    public void toggleLanguage() { sinhala = !sinhala; shift = 0; manualShift = false; build(); invalidate(); }
    public boolean autoCap() { return autoCap; }
    public void toggleAutoCap() { autoCap = !autoCap; if (!autoCap && shift == 1) shift = 0; invalidate(); }
    public boolean shifted() { return shift > 0; }
    public void cycleShift() { shift = (shift + 1) % 3; manualShift = shift != 0; invalidate(); }
    public void consumeShift() { manualShift = false; if (shift == 1) { shift = 0; invalidate(); } }
    public void setAutoShift(boolean on) {
        if (!manualShift && shift != 2 && shift != (on ? 1 : 0)) { shift = on ? 1 : 0; invalidate(); }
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
        int[] tools = {T_HIDE, T_LOCK, T_TRANSLATE, T_EDIT, T_AUTOCAP, T_CLIP, T_MIC};
        float[] tx = {98, 305, 513, 719, 926, 1133, 1340};
        for (int i = 0; i < tools.length; i++) add(tx[i] - 100, 0, 200, 160, "", null, tools[i], false);
        if (page == LETTERS) buildLetters();
        else if (page == SYMBOL_PAGE) buildSymbols();
        else if (page == EMOJI_PAGE) buildEmoji();
        else buildEdit();
    }

    private void buildLetters() {
        String[] rows = {"QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM"};
        String[] hints = {"1234567890", "@#_&-+=()", "*\"':;!?"};
        float[] left = {9, 80, 224};
        float[] top = {186, 377, 568};
        for (int r = 0; r < 3; r++)
            for (int i = 0; i < rows[r].length(); i++)
                add(left[r] + i * 144, top[r], 126, 150, rows[r].substring(i, i + 1),
                        hints[r].substring(i, i + 1), 0, true);
        add(20, 568, 184, 150, "", null, SHIFT, false);
        add(1234, 568, 196, 150, "", null, DELETE, false);
        bottomRow("#", SYMBOLS);
    }

    private void bottomRow(String modeLabel, int modeCode) {
        add(20, 759, 180, 150, modeLabel, null, modeCode, false);
        add(212, 759, 146, 150, "", ",", EMOJI, false);
        add(368, 759, 126, 150, sinhala ? "EN" : "සි", null, LANG, true);
        add(512, 759, 557, 150, sinhala ? "සිංහල" : "ENGLISH", null, SPACE, true);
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

    private void buildEmoji() {
        String[] group = emoji[emojiGroup];
        for (int i = emojiScroll * 8; i < group.length && i < (emojiScroll + 4) * 8; i++) {
            int n = i - emojiScroll * 8;
            add(n % 8 * 180, 160 + n / 8 * 147, 180, 147, group[i], null, 0, false);
        }
        add(0, 759, 180, 150, "ABC", null, ABC, false);
        for (int i = 0; i < EMOJI_TABS.length; i++)
            add(180 + i * 180, 759, 180, 150, EMOJI_TABS[i], null, 100 + i, false);
        add(1260, 759, 180, 150, "", null, DELETE, false);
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
        for (Key k : keys) draw(canvas, k);
        canvas.restore();
    }

    private void draw(Canvas c, Key k) {
        boolean pressed = k == down;
        float cx = k.r.centerX(), cy = k.r.centerY();
        if (k.cap) {
            fill.setShader(null);
            fill.setColor(SHADOW);
            RectF s = new RectF(k.r.left, k.r.top + 6, k.r.right, k.r.bottom + 6);
            c.drawRoundRect(s, 34, 34, fill);
            fill.setColor(pressed ? KEY_DOWN : 0xFFFFFFFF);
            if (!pressed) fill.setShader(new LinearGradient(0, k.r.top, 0, k.r.bottom,
                    KEY_TOP, KEY_BOTTOM, Shader.TileMode.CLAMP));
            c.drawRoundRect(k.r, 34, 34, fill);
            fill.setShader(null);
        } else if (pressed) {
            fill.setColor(0xFF4A4A4A);
            c.drawRoundRect(k.r, 34, 34, fill);
        }

        text.setColor(FG);
        fill.setColor(FG);
        line.setColor(FG);
        line.setStrokeWidth(8);

        if (k.code >= T_HIDE && k.code <= T_MIC) { drawTool(c, k.code, cx, 80); return; }

        switch (k.code) {
            case SHIFT: {
                if (shift == 2) line.setColor(ACCENT);
                if (shift == 1) line.setStrokeWidth(14);
                poly(c, 82, 643, 107, 618, 132, 643);
                poly(c, 107, 620, 107, 670);
                if (shift == 2) poly(c, 82, 686, 132, 686);
                break;
            }
            case DELETE: {
                float x = page == LETTERS || page == SYMBOL_PAGE ? 1330 : cx;
                poly(c, x - 2, cy - 25, x - 27, cy, x - 2, cy + 25);
                poly(c, x - 25, cy, x + 25, cy);
                break;
            }
            case ENTER:
                poly(c, 1303, 835, 1320, 853, 1355, 818);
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
                label(c, k.label, cx, 855, 58);
                break;
            default: {
                boolean letter = page == LETTERS && k.code == 0;
                String s = k.label;
                if (letter && sinhala && shift == 0) s = s.toLowerCase();   // case changes the sound
                float size = letter ? 88 : page == EMOJI_PAGE ? 88 : k.label.length() > 2 && page != SYMBOL_PAGE ? 54 : 70;
                if (k.code >= 100 && k.code - 100 == emojiGroup) {
                    fill.setColor(ACCENT);
                    c.drawRect(k.r.left + 40, k.r.bottom - 12, k.r.right - 40, k.r.bottom - 4, fill);
                }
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
            case T_HIDE:
                c.drawArc(new RectF(x - 27, y - 27, x + 27, y + 27), 180, 295, false, line);
                line.setStrokeWidth(13);
                poly(c, x + 2, y - 5, x - 10, y + 25);
                break;
            case T_LOCK:
                c.drawArc(new RectF(x - 13, y - 29, x + 13, y - 1), 180, 180, false, line);
                poly(c, x - 13, y - 15, x - 13, y - 6);
                poly(c, x + 13, y - 15, x + 13, y - 6);
                c.drawRoundRect(new RectF(x - 25, y - 11, x + 25, y + 32), 8, 8, fill);
                fill.setColor(BG);
                c.drawCircle(x, y + 11, 6, fill);
                break;
            case T_TRANSLATE:
                line.setStrokeWidth(6);
                poly(c, x - 30, y - 20, x + 10, y - 20);
                poly(c, x - 10, y - 28, x - 10, y - 20);
                poly(c, x + 1, y - 20, x - 8, y - 2, x - 25, y + 15);
                poly(c, x - 18, y - 9, x - 8, y + 3, x, y + 9);
                line.setStrokeWidth(7);
                poly(c, x + 2, y + 27, x + 17, y - 6, x + 30, y + 27);
                poly(c, x + 8, y + 15, x + 25, y + 15);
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
                fill.setColor(autoCap ? FG : 0xFF777777);
                c.drawCircle(x, y, 32, fill);
                line.setColor(BG);
                line.setStrokeWidth(7);
                poly(c, x - 13, y + 14, x, y - 16, x + 13, y + 14);
                poly(c, x - 7, y + 4, x + 7, y + 4);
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
        if (down.hint != null) KeyboardView.this.listener.onText(down.hint);
        else if (down.code == SHIFT) { shift = 2; invalidate(); }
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
        if (down.code == DELETE || down.code >= E_LEFT && down.code <= E_DOWN) {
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
        if (k.code == 0) {
            if (page == LETTERS) {
                char c = k.label.charAt(0);
                listener.onLetter(shift > 0 ? c : Character.toLowerCase(c));
            } else {
                listener.onText(k.label);
            }
        } else if (k.code == PAGE) {
            symbolPage ^= 1; build();
        } else if (k.code >= 100) {
            emojiGroup = k.code - 100; emojiScroll = 0; build();
        } else {
            listener.onKey(k.code);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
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
                } else if (page == EMOJI_PAGE && y > 160 && y < 750) {
                    if (Math.abs(y - startY) > 50) {   // a swipe is not a tap
                        handler.removeCallbacks(longPress);
                        consumed = true;
                    }
                    int rows = (int) ((down.r.centerY() - y) / 147);
                    int max = Math.max(0, (emoji[emojiGroup].length + 7) / 8 - 4);
                    int next = Math.max(0, Math.min(max, emojiScroll + rows));
                    if (next != emojiScroll) {
                        handler.removeCallbacks(longPress);
                        emojiScroll = next;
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
        super.onDetachedFromWindow();
    }
}
