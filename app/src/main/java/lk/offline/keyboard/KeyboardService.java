package lk.offline.keyboard;

import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.inputmethodservice.InputMethodService;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PersistableBundle;
import android.os.SystemClock;
import android.text.InputType;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputContentInfo;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.InputMethodSubtype;

import java.io.IOException;
import java.io.InputStream;
import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Turns key presses into text. It never logs or sends what you type. Learning repeated words is optional, stays on the phone
 * and pauses in private mode.
 */
public class KeyboardService extends InputMethodService implements KeyboardView.Listener {

    private static volatile Lexicon lexicon;                  // Sinhala words; null until they are read
    private static final long DOUBLE_SPACE = 1000, SAME_DELETE = 3000;
    private static final int SHIFTED = KeyEvent.META_SHIFT_ON | KeyEvent.META_SHIFT_LEFT_ON;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private KeyboardView view;
    private SharedPreferences prefs;

    // the unfinished word
    private final StringBuilder word = new StringBuilder();   // the keys pressed for it
    private String shown = "";                                // how they read now
    private String leave = "";                                // corrected once, and brought back by the user: hands off

    // the text field
    private boolean secret, prose, quiet, incognito;          // a password; normal text; the app asked not to learn; private mode
    private int selStart, selEnd;
    private long lastEdit, lastSpace;
    private boolean soft;                                     // the space before the cursor was added by the keyboard

    /** What one backspace brings back: the word as it was before a space, a correction or a shortcut. */
    private static final class Back {
        final String keys, text, committed;
        Back(String keys, String text, String committed) { this.keys = keys; this.text = text; this.committed = committed; }
    }
    private Back back;

    private final StringBuilder gone = new StringBuilder();   // deleted last: a swipe down brings it back
    private String wordBefore = "";                           // the unfinished word before the last backspace
    private long goneAt, wordBeforeAt;

    private final ClipboardManager.OnPrimaryClipChangedListener clipListener = () -> rememberClip(true);
    private static final List<String> NOT_SETTINGS = Arrays.asList("recentEmoji", "pins", "layout", "rowOfEmoji", "shortcuts", "version", "backupTime", "clipHeld");
    private final SharedPreferences.OnSharedPreferenceChangeListener settingsListener = (p, key) -> {
        if (view == null || NOT_SETTINGS.contains(key)) return;
        if ("allEmoji".equals(key) || "emojiFont".equals(key)) loadWords();
        if (isInputViewShown()) { view.applySettings(prefs); paintNavigationBar(); }     // the app's own test field is open
    };

    // ---- life ----

    @Override public void onCreate() {
        super.onCreate();
        prefs = Prefs.get(this);
        Updater.schedule(this);                               // the daily check survives a phone restart
        prefs.registerOnSharedPreferenceChangeListener(settingsListener);
        getSystemService(ClipboardManager.class).addPrimaryClipChangedListener(clipListener);
        loadWords();
    }

    /** Reads the dictionary and the emoji list in the background; typing works meanwhile. */
    private void loadWords() {
        new Thread(() -> {
            if (lexicon == null) lexicon = readLexicon(this);
            Emoji.load(this, Ui.emojiFont(this), prefs.getBoolean("allEmoji", false));
            handler.post(() -> { if (view != null) view.refresh(); });
        }, "words").start();
    }

    static Lexicon readLexicon(android.content.Context c) {
        if (lexicon != null) return lexicon;
        try (InputStream in = c.getAssets().open("si.words")) {
            return Lexicon.read(in);
        } catch (IOException missing) {
            return null;                                      // the first reading is used then
        }
    }

    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        getSystemService(ClipboardManager.class).removePrimaryClipChangedListener(clipListener);
        prefs.unregisterOnSharedPreferenceChangeListener(settingsListener);
        super.onDestroy();
    }

    @Override public View onCreateInputView() {
        view = new KeyboardView(this, this);
        view.setLayout(prefs.getInt("layout", view.layout()));
        return view;
    }

    @Override public boolean onEvaluateFullscreenMode() { return false; }

    @Override public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        finishWord();                                          // some apps start the same field again in the middle of a word
        forget();
        selStart = info.initialSelStart;
        selEnd = info.initialSelEnd;
        int kind = info.inputType & InputType.TYPE_MASK_CLASS, variation = info.inputType & InputType.TYPE_MASK_VARIATION;
        boolean text = kind == InputType.TYPE_CLASS_TEXT, number = kind == InputType.TYPE_CLASS_NUMBER, phone = kind == InputType.TYPE_CLASS_PHONE;
        boolean numeric = number || phone || kind == InputType.TYPE_CLASS_DATETIME;
        secret = text && (variation == InputType.TYPE_TEXT_VARIATION_PASSWORD || variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                || variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD) || number && variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD;
        boolean address = text && (variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS || variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
                || variation == InputType.TYPE_TEXT_VARIATION_URI);
        prose = text && !secret && !address;
        quiet = (info.imeOptions & EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0;
        view.applySettings(prefs);
        view.setIncognito(incognito || quiet);
        view.setField(numeric, phone, secret, action(info));
        if (!restarting) view.setLayout(address || secret ? Layouts.ENGLISH : prefs.getInt("layout", view.layout()));     // addresses start in English
        int page = view.page();
        if (!restarting || numeric != (page == KeyboardView.NUM_PAGE)) view.setPage(numeric ? KeyboardView.NUM_PAGE : KeyboardView.LETTERS);
        if (prefs.getBoolean("clipExpire", false)) Clips.expire(System.currentTimeMillis());
        rememberClip(false);
        paintNavigationBar();
        look();
    }

    @Override public void onFinishInputView(boolean finishing) {
        super.onFinishInputView(finishing);
        forget();
        Backup.changed(this);
    }

    /** The word is over and nothing can be brought back: another field, or the keyboard was closed. */
    private void forget() {
        word.setLength(0);
        shown = leave = "";
        back = null;
        soft = false;
        gone.setLength(0);
        lastSpace = 0;
    }

    /** The phone's navigation buttons get the colour of the keyboard. */
    private void paintNavigationBar() {
        Window w = getWindow() == null ? null : getWindow().getWindow();
        if (w == null) return;
        w.setNavigationBarColor(view.theme().bottomColour());
        if (Build.VERSION.SDK_INT >= 29) w.setNavigationBarContrastEnforced(false);
        View decor = w.getDecorView();
        int flags = decor.getSystemUiVisibility() & ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        decor.setSystemUiVisibility(view.theme().light() ? flags | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : flags);
    }

    @Override public void onUpdateSelection(int oldStart, int oldEnd, int newStart, int newEnd, int wordStart, int wordEnd) {
        super.onUpdateSelection(oldStart, oldEnd, newStart, newEnd, wordStart, wordEnd);
        selStart = newStart;
        selEnd = newEnd;
        if (word.length() > 0 && (newStart != wordEnd || newEnd != wordEnd)) finishWord();       // the user tapped somewhere else
        if (SystemClock.uptimeMillis() - lastEdit > 500) { soft = false; back = null; }
        later();
    }

    // ---- suggestions and capitals: worked out once after every change ----

    private final Runnable look = this::look;

    private void later() {
        handler.removeCallbacks(look);
        handler.post(look);
    }

    private void look() {
        InputConnection ic = getCurrentInputConnection();
        if (view == null || ic == null) return;
        String before = secret ? "" : text(ic.getTextBeforeCursor(64, 0));
        updateShift(ic, before);
        view.setSuggestions(suggest(before), view.layout() == Layouts.SINGLISH ? word.toString() : "");
    }

    private static String text(CharSequence s) { return s == null ? "" : s.toString(); }

    private void updateShift(InputConnection ic, String before) {
        EditorInfo info = getCurrentInputEditorInfo();
        boolean on = false;
        if (!view.sinhala() && !secret && info != null && info.inputType != InputType.TYPE_NULL && ic.getCursorCapsMode(info.inputType) != 0) {
            boolean start = before.trim().isEmpty() || before.endsWith("\n");
            on = prefs.getBoolean(start ? "capFirst" : "capStop", true);
        }
        view.setAutoShift(on);
    }

    private List<Suggestion> suggest(String before) {
        List<Suggestion> out = new ArrayList<>();
        if (secret) return out;
        Set<String> seen = new HashSet<>();
        if (word.length() == 0) {
            String sum = Calc.suggest(before);
            if (sum != null) { out.add(new Suggestion(sum, Suggestion.SUM, true)); return out; }
            String last = TextTools.lastWord(before);
            if (last.isEmpty() || !prose) return out;
            String full = Shortcuts.find(this, last);
            if (full != null) add(out, seen, full, Suggestion.SHORTCUT, prefs.getBoolean("expand", true) && !last.equals(leave));
            for (String w : WordLearner.suggest(this, last)) add(out, seen, w, Suggestion.WORD, false);
            return out;
        }
        String keys = word.toString(), full = prose ? Shortcuts.find(this, keys) : null, better = full == null ? correction() : null;
        boolean expands = full != null && prefs.getBoolean("expand", true) && !shown.equals(leave);
        if (full != null) add(out, seen, full, Suggestion.SHORTCUT, expands);
        if (better != null) add(out, seen, better, Suggestion.WORD, true);
        add(out, seen, shown, Suggestion.WORD, !expands && better == null);
        Lexicon words = lexicon;
        boolean latin = view.layout() == Layouts.SINGLISH;
        if (latin) {
            List<String> readings = Translit.readings(keys), rest = new ArrayList<>();
            if (!readings.contains(shown)) add(out, seen, readings.get(0), Suggestion.WORD, false);          // the letters exactly as typed
            for (String r : readings) if (words != null && words.uses(r) > 0) add(out, seen, r, Suggestion.WORD, false); else rest.add(r);
            for (String r : WordLearner.suggest(this, shown)) add(out, seen, r, Suggestion.WORD, false);
            if (words != null) for (String w : words.alike(readings, 3)) add(out, seen, w, Suggestion.WORD, false);
            for (int i = 0; i < rest.size() && i < 2; i++) add(out, seen, rest.get(i), Suggestion.WORD, false);
        } else {
            for (String r : WordLearner.suggest(this, shown)) add(out, seen, r, Suggestion.WORD, false);
            if (words != null) for (String w : words.alike(Collections.singletonList(shown), 2)) add(out, seen, w, Suggestion.WORD, false);
        }
        if (words != null) for (String w : words.complete(shown, 5)) add(out, seen, w, Suggestion.WORD, false);
        if (latin && keys.chars().allMatch(c -> c < 0x80)) add(out, seen, keys, Suggestion.TYPED, false);
        return out;
    }

    private static void add(List<Suggestion> to, Set<String> seen, String text, int kind, boolean main) {
        if (seen.add(text)) to.add(new Suggestion(text, kind, main));
    }

    /** The usual spelling of the unfinished word if auto-correction is on and it looks misspelled, else null. */
    private String correction() {
        Lexicon words = lexicon;
        if (words == null || !prose || !prefs.getBoolean("autoCorrect", false) || shown.equals(leave) || WordLearner.known(this).contains(shown)) return null;
        return words.correct(shown);
    }

    // ---- writing ----

    /** Sinhala is composed everywhere except in passwords and number fields. */
    private boolean composing() {
        EditorInfo info = getCurrentInputEditorInfo();
        return view.sinhala() && !secret && info != null && (info.inputType & InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_TEXT;
    }

    private String read(String keys) {
        if (view.layout() == Layouts.WIJESEKARA) return Wijesekara.convert(keys);
        List<String> readings = Translit.readings(keys);
        Lexicon words = lexicon;
        return words == null ? readings.get(0) : words.pick(readings, WordLearner.known(this), Translit.careful(keys));
    }

    private void compose(InputConnection ic) {
        shown = word.length() == 0 ? "" : read(word.toString());
        ic.setComposingText(shown, 1);
        if (word.length() == 0) ic.finishComposingText();
    }

    private void edited() {
        lastEdit = SystemClock.uptimeMillis();
        later();
    }

    @Override public void onLetter(String letter) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        back = null;
        soft = false;
        if (composing()) {
            ic.beginBatchEdit();
            if (word.length() == 0) adopt(ic, letter);
            word.append(letter);
            compose(ic);
            ic.endBatchEdit();
        } else {
            ic.commitText(view.layout() == Layouts.ENGLISH ? EnglishFonts.apply(letter, view.fontStyle()) : letter, 1);
        }
        view.consumeShift();
        edited();
    }

    /** A vowel typed right after a finished consonant belongs to it: ම and then aa is මා, not මආ. */
    private void adopt(InputConnection ic, String letter) {
        if (view.layout() != Layouts.SINGLISH || selStart != selEnd || "aeiouAEIOUR".indexOf(letter.charAt(0)) < 0) return;
        CharSequence before = ic.getTextBeforeCursor(2, 0);
        char open = TextTools.openConsonant(before);
        if (open == 0) return;
        ic.deleteSurroundingText(before.charAt(before.length() - 1) == open ? 1 : 2, 0);
        word.append(open);
    }

    /**
     * Ends a word with a space or a sign. Before a space, a text shortcut becomes its full text. If auto-correction is on, a
     * misspelled word gets its usual spelling. One backspace brings back what was typed.
     */
    private void endWord(InputConnection ic, String after) {
        String keys = word.toString();
        String was = keys.isEmpty() ? prose ? TextTools.lastWord(ic.getTextBeforeCursor(64, 0)) : "" : shown;
        String better = after.equals(" ") && prose && !was.isEmpty() && !was.equals(leave) && prefs.getBoolean("expand", true)
                ? Shortcuts.find(this, keys.isEmpty() ? was : keys) : null;
        boolean shortcut = better != null;
        if (!shortcut && !keys.isEmpty()) better = correction();
        ic.beginBatchEdit();
        if (keys.isEmpty() && shortcut) ic.deleteSurroundingText(was.length(), 0);
        String text = (better != null ? better : keys.isEmpty() ? "" : was) + after;
        ic.commitText(text, 1);
        ic.endBatchEdit();
        back = keys.isEmpty() && !shortcut ? null : new Back(keys, was, text);
        if (!shortcut) learn(better == null ? was : better);
        word.setLength(0);
        shown = leave = "";
    }

    /** Ends the word exactly as it stands. */
    private void finishWord() {
        if (word.length() == 0) return;
        word.setLength(0);
        shown = leave = "";
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.finishComposingText();
    }

    private void learn(String w) {
        if (prose && !quiet && !incognito && prefs.getBoolean("learnWords", false)) WordLearner.learn(this, w);
    }

    private void space() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        long now = SystemClock.uptimeMillis();
        String before = secret || word.length() > 0 ? "" : text(ic.getTextBeforeCursor(2, 0));
        boolean after = before.endsWith(" ");
        if (soft && after) {                                    // there is one already
            soft = false;
            lastSpace = 0;
        } else if (after && prose && before.length() == 2 && now - lastSpace < DOUBLE_SPACE && prefs.getBoolean("doubleSpace", true) && TextTools.endsWord(before.charAt(0))) {
            ic.beginBatchEdit();
            ic.deleteSurroundingText(1, 0);
            ic.commitText(". ", 1);
            ic.endBatchEdit();
            back = null;
            lastSpace = 0;
        } else {
            endWord(ic, " ");
            lastSpace = now;
        }
        edited();
    }

    @Override public void onText(String s) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        boolean stop = ".,!?;:෴".contains(s), closes = stop || ")]}”’…\"'".contains(s);
        Back corrected = null;
        if (word.length() > 0) {
            endWord(ic, "");
            if (!back.committed.equals(back.text)) corrected = back;
        } else if (stop && prose) learn(TextTools.lastWord(ic.getTextBeforeCursor(64, 0)));
        ic.beginBatchEdit();
        if (soft && closes && text(ic.getTextBeforeCursor(1, 0)).equals(" ")) ic.deleteSurroundingText(1, 0);
        soft = false;
        boolean space = stop && prose && prefs.getBoolean("spaceAfter", true) && wantsSpace(text(ic.getTextBeforeCursor(48, 0))) && !text(ic.getTextAfterCursor(1, 0)).startsWith(" ");
        boolean styled = view.layout() == Layouts.ENGLISH && view.fontStyle() > 0 && s.length() == 1 && s.charAt(0) < 0x7F && Character.isLetterOrDigit(s.charAt(0));
        String text = (styled ? EnglishFonts.apply(s, view.fontStyle()) : s) + (space ? " " : "");
        ic.commitText(text, 1);
        ic.endBatchEdit();
        back = corrected == null ? null : new Back(corrected.keys, corrected.text, corrected.committed + text);
        soft = space;
        edited();
    }

    /** A space follows a sign after a word, but not in 3.14, 10:30, www.site.lk or a@b.lk. */
    private static boolean wantsSpace(String before) {
        if (before.isEmpty()) return false;
        char last = before.charAt(before.length() - 1);
        if (Character.isDigit(last) || !TextTools.endsWord(last) && ".!?".indexOf(last) < 0) return false;
        String token = before.substring(Math.max(before.lastIndexOf(' '), before.lastIndexOf('\n')) + 1).toLowerCase(Locale.ROOT);
        return !token.startsWith("www") && !token.startsWith("http") && token.indexOf('@') < 0 && token.indexOf('/') < 0;
    }

    @Override public void onSuggestion(Suggestion s) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        back = null;
        ic.beginBatchEdit();
        if (s.kind == Suggestion.SUM) {
            ic.commitText(s.text, 1);
        } else {
            if (word.length() == 0) ic.deleteSurroundingText(TextTools.lastWord(ic.getTextBeforeCursor(64, 0)).length(), 0);
            soft = !text(ic.getTextAfterCursor(1, 0)).startsWith(" ");
            ic.commitText(s.text + (soft ? " " : ""), 1);
            if (s.kind == Suggestion.WORD) learn(s.text);
        }
        ic.endBatchEdit();
        word.setLength(0);
        shown = leave = "";
        edited();
    }

    private void write(String s) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        finishWord();
        back = null;
        soft = false;
        ic.commitText(s, 1);
        edited();
    }

    @Override public void onClip(String text) {
        write(text);
        view.setPage(KeyboardView.LETTERS);
    }

    // ---- deleting ----

    private void delete() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        soft = false;
        if (bringBack(ic)) { edited(); return; }
        if (word.length() > 0) {
            wordBefore = shown;
            wordBeforeAt = SystemClock.uptimeMillis();
            word.setLength(word.length() - Math.max(1, Wijesekara.lastKey(word)));
            compose(ic);
        } else {
            CharSequence before = secret || selStart != selEnd ? null : ic.getTextBeforeCursor(32, 0);
            int n = TextTools.lastUnit(before);
            if (selStart != selEnd && !secret) keep(text(ic.getSelectedText(0)));
            else if (before != null && before.length() > 0) keep(before.subSequence(n > 0 ? before.length() - n : lastCharacter(before), before.length()).toString());
            if (n > 0) ic.deleteSurroundingText(n, 0); else sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);       // the app knows best about emoji and selections
        }
        edited();
    }

    /** Where the last visible character begins: an emoji can be ten characters long. */
    private static int lastCharacter(CharSequence s) {
        int cp = Character.codePointBefore(s, s.length());
        if (cp < 0x2000) return s.length() - 1;
        BreakIterator i = BreakIterator.getCharacterInstance();
        i.setText(s.toString());
        i.last();
        return Math.max(0, i.previous());
    }

    /** Right after a space, a correction or a shortcut, backspace undoes just that, and the word can be typed on. */
    private boolean bringBack(InputConnection ic) {
        Back b = back;
        back = null;
        if (b == null || selStart != selEnd || !text(ic.getTextBeforeCursor(b.committed.length(), 0)).equals(b.committed)) return false;
        ic.beginBatchEdit();
        ic.deleteSurroundingText(b.committed.length(), 0);
        if (b.keys.isEmpty()) {
            ic.commitText(b.text, 1);
        } else {
            word.append(b.keys);
            shown = b.text;
            ic.setComposingText(shown, 1);
        }
        ic.endBatchEdit();
        leave = b.committed.startsWith(b.text) ? "" : b.text;
        return true;
    }

    private void keep(String deleted) {
        long now = SystemClock.uptimeMillis();
        if (now - goneAt > SAME_DELETE) gone.setLength(0);
        gone.insert(0, deleted);
        goneAt = now;
    }

    private void deleteWord() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        back = null;
        if (word.length() > 0) {
            keep(shown);
            word.setLength(0);
            compose(ic);
        } else {
            String before = text(ic.getTextBeforeCursor(200, 0));
            int n = TextTools.wordLength(before);
            if (n == 0) return;
            if (!secret) keep(before.substring(before.length() - n));
            ic.deleteSurroundingText(n, 0);
        }
        edited();
    }

    private void deleteAll() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        long now = SystemClock.uptimeMillis();
        String unfinished = shown, whole = now - wordBeforeAt < 1500 ? wordBefore : shown;       // the slide began with one backspace
        finishWord();
        back = null;
        String selected = text(ic.getSelectedText(0)), middle = now - goneAt < 1500 ? selected + gone : selected;
        StringBuilder all = new StringBuilder(middle);
        ic.beginBatchEdit();
        if (!selected.isEmpty()) ic.commitText("", 1);
        for (int i = 0; i < 40; i++) {
            String before = text(ic.getTextBeforeCursor(5000, 0)), after = text(ic.getTextAfterCursor(5000, 0));
            if (before.isEmpty() && after.isEmpty()) break;
            ic.deleteSurroundingText(before.length(), after.length());
            if (i == 0 && before.endsWith(unfinished)) before = before.substring(0, before.length() - unfinished.length()) + whole;
            all.insert(0, before).append(after);
        }
        ic.endBatchEdit();
        if (all.length() > 0) {
            gone.setLength(0);
            if (!secret) keep(all.toString());
            view.flash(!secret && view.gesture("restore") ? "Deleted. Swipe down to undo" : "Deleted");
        }
        edited();
    }

    private void restore() {
        if (gone.length() == 0) { undo(false); return; }
        String text = gone.toString();
        gone.setLength(0);
        write(text);
        view.flash("Brought back");
    }

    /** The app's own undo, the same as Ctrl+Z on a computer. */
    private void undo(boolean again) {
        finishWord();
        back = null;
        key(KeyEvent.KEYCODE_Z, KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON | (again ? SHIFTED : 0));
        edited();
    }

    // ---- moving ----

    private void key(int code, int meta) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        press(ic, KeyEvent.ACTION_DOWN, code, meta);
        press(ic, KeyEvent.ACTION_UP, code, meta);
    }

    private static void press(InputConnection ic, int action, int code, int meta) {
        long now = SystemClock.uptimeMillis();
        ic.sendKeyEvent(new KeyEvent(now, now, action, code, 0, meta, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, KeyEvent.FLAG_SOFT_KEYBOARD | KeyEvent.FLAG_KEEP_TOUCH_MODE));
    }

    /** Arrow keys at the end of the text would jump to another field or button, so they stop there. */
    private void move(int code) {
        InputConnection ic = getCurrentInputConnection();
        EditorInfo info = getCurrentInputEditorInfo();
        if (ic == null || info == null) return;
        finishWord();
        if (info.inputType != InputType.TYPE_NULL) {
            boolean back = code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_MOVE_HOME;
            CharSequence next = back ? ic.getTextBeforeCursor(1, 0) : ic.getTextAfterCursor(1, 0);
            if (next != null && next.length() == 0 && selStart == selEnd) return;
        }
        boolean select = view.selecting();                     // text fields only select when they see the shift key itself go down
        if (select) press(ic, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SHIFT_LEFT, SHIFTED);
        key(code, select ? SHIFTED : 0);
        if (select) press(ic, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SHIFT_LEFT, 0);
    }

    @Override public void onCursor(int right, int down) {
        for (int i = 0; i < Math.abs(right); i++) move(right > 0 ? KeyEvent.KEYCODE_DPAD_RIGHT : KeyEvent.KEYCODE_DPAD_LEFT);
        for (int i = 0; i < Math.abs(down); i++) move(down > 0 ? KeyEvent.KEYCODE_DPAD_DOWN : KeyEvent.KEYCODE_DPAD_UP);
    }

    private void menu(int id) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        finishWord();
        ic.performContextMenuAction(id);
        edited();
    }

    /** What the enter key does in this field; IME_ACTION_NONE stands for a new line. */
    private static int action(EditorInfo info) {
        int action = info.imeOptions & EditorInfo.IME_MASK_ACTION;
        boolean line = (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0 || action == EditorInfo.IME_ACTION_UNSPECIFIED;
        return line ? EditorInfo.IME_ACTION_NONE : action;
    }

    private void enter(boolean newLine) {
        InputConnection ic = getCurrentInputConnection();
        EditorInfo info = getCurrentInputEditorInfo();
        if (ic == null || info == null) return;
        if (word.length() > 0) learn(shown);
        else if (prose) learn(TextTools.lastWord(ic.getTextBeforeCursor(64, 0)));
        finishWord();
        back = null;
        if (soft && text(ic.getTextBeforeCursor(1, 0)).equals(" ")) ic.deleteSurroundingText(1, 0);
        soft = false;
        if (newLine) ic.commitText("\n", 1);
        else if (info.actionLabel != null && info.actionId != 0) ic.performEditorAction(info.actionId);
        else if (action(info) != EditorInfo.IME_ACTION_NONE) ic.performEditorAction(action(info));
        else sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);
        edited();
    }

    // ---- clipboard ----

    /** Adds the current clip to the history, unless it is marked sensitive or the keyboard is in private mode. */
    private void rememberClip(boolean now) {
        ClipData clip = getSystemService(ClipboardManager.class).getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) return;
        ClipDescription about = clip.getDescription();
        PersistableBundle extras = about.getExtras();
        if (extras != null && extras.getBoolean("android.content.extra.IS_SENSITIVE")) return;
        long copied = now ? System.currentTimeMillis() : about.getTimestamp();
        CharSequence text = clip.getItemAt(0).getText();
        if (secret || incognito || !prefs.getBoolean("clipOn", true)) Clips.skip(copied);
        else if (text != null) Clips.add(this, text.toString(), copied);
    }

    private void pasteLast() {
        ClipData clip = getSystemService(ClipboardManager.class).getPrimaryClip();
        CharSequence text = clip == null || clip.getItemCount() == 0 ? null : clip.getItemAt(0).getText();
        if (text == null) text = Clips.latest();
        if (text == null || text.length() == 0) { view.flash("Nothing copied yet"); return; }
        write(text.toString());
        view.flash("Pasted");
    }

    // ---- handing over to other apps ----

    /** Switches to a voice keyboard that is already on the phone. Keylon itself never records sound. */
    private void voice() {
        finishWord();
        InputMethodManager imm = getSystemService(InputMethodManager.class);
        for (InputMethodInfo info : imm.getEnabledInputMethodList())
            for (InputMethodSubtype sub : imm.getEnabledInputMethodSubtypeList(info, true))
                if ("voice".equals(sub.getMode())) {
                    switchInputMethod(info.getId(), sub);
                    return;
                }
        view.flash("Switch on a voice keyboard first");
        imm.showInputMethodPicker();
    }

    /** Opens the phone's own translate app with this text. Keylon does not send it anywhere itself. */
    private void translate() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || secret) return;
        finishWord();
        String text = text(ic.getSelectedText(0));
        if (text.isEmpty()) text = text(ic.getTextBeforeCursor(2000, 0)) + text(ic.getTextAfterCursor(2000, 0));
        if (text.trim().isEmpty()) { view.flash("Write or select some text first"); return; }
        Intent translate = new Intent("android.intent.action.TRANSLATE").putExtra(Intent.EXTRA_TEXT, text);
        if (getPackageManager().queryIntentActivities(translate, 0).isEmpty()) {
            translate = null;
            Intent process = new Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain");
            for (ResolveInfo app : getPackageManager().queryIntentActivities(process, 0))
                if (translate == null && app.activityInfo.exported && (app.activityInfo.packageName + app.loadLabel(getPackageManager())).toLowerCase(Locale.ROOT).contains("translat"))
                    translate = process.setClassName(app.activityInfo.packageName, app.activityInfo.name)
                            .putExtra(Intent.EXTRA_PROCESS_TEXT, text).putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true);
        }
        if (translate == null) view.flash("Install a translate app first");
        else startActivity(translate.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    @Override public void onSticker(int number) {
        InputConnection ic = getCurrentInputConnection();
        EditorInfo info = getCurrentInputEditorInfo();
        if (ic == null || info == null) return;
        boolean takes = false;
        if (info.contentMimeTypes != null)
            for (String type : info.contentMimeTypes) takes |= ClipDescription.compareMimeTypes("image/png", type);
        if (!takes) { view.flash("This app does not take stickers"); return; }
        finishWord();
        String own = number >= 0 ? null : (text(ic.getTextBeforeCursor(120, 0)) + text(ic.getTextAfterCursor(120, 0))).trim();
        if (own != null && own.isEmpty()) { view.flash("Write a few words first"); return; }
        Uri file = Stickers.make(this, number, own);
        if (file == null) return;
        boolean sent = ic.commitContent(new InputContentInfo(file, new ClipDescription("Sticker", new String[] {"image/png"})), InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION, null);
        if (!sent) view.flash("This app does not take stickers");
        else if (own != null) deleteAll();                      // the words are on the sticker now
    }

    // ---- keys ----

    private void toggle(int page) {
        finishWord();
        view.setPage(view.page() == page ? KeyboardView.LETTERS : page);
    }

    private void language(int step) {
        finishWord();
        view.switchLayout(step);
        if (prose) prefs.edit().putInt("layout", view.layout()).apply();
        look();
    }

    private void tool(Tool t) {
        switch (t) {
            case HOME:
                finishWord();
                startActivity(new Intent(this, SetupActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
                break;
            case PRIVATE:
                incognito = !incognito;
                view.setIncognito(incognito || quiet);
                view.flash(incognito ? "Private mode on: nothing is remembered" : "Private mode off");
                break;
            case TRANSLATE: translate(); break;
            case EDITOR: toggle(KeyboardView.EDIT_PAGE); break;
            case FONTS: toggle(KeyboardView.FONT_PAGE); break;
            case CLIPBOARD: rememberClip(false); toggle(KeyboardView.CLIP_PAGE); break;
            case VOICE: voice(); break;
            case EMOJIS: toggle(KeyboardView.EMOJI_PAGE); break;
            case STICKERS: toggle(KeyboardView.STICKER_PAGE); break;
            case LANGUAGE: language(1); break;
            case UNDO: undo(false); break;
            case REDO: undo(true); break;
            case LEFT: move(KeyEvent.KEYCODE_DPAD_LEFT); break;
            case RIGHT: move(KeyEvent.KEYCODE_DPAD_RIGHT); break;
            case UP: move(KeyEvent.KEYCODE_DPAD_UP); break;
            case DOWN: move(KeyEvent.KEYCODE_DPAD_DOWN); break;
            case COPY: menu(android.R.id.copy); break;
            case CUT: menu(android.R.id.cut); break;
            case PASTE: menu(android.R.id.paste); break;
            case SELECT_ALL: menu(android.R.id.selectAll); break;
            case JOINED: view.toggleJoined(); if (!view.sinhala()) view.flash("For the Sinhala keyboards"); break;
            case NUMBERS: toggle(KeyboardView.NUM_PAGE); break;
        }
    }

    @Override public void onKey(int code) {
        if (code >= KeyboardView.TOOL && code < KeyboardView.TAB) { tool(Tool.values()[code - KeyboardView.TOOL]); return; }
        switch (code) {
            case KeyboardView.SHIFT: view.tapShift(); break;
            case KeyboardView.DELETE: delete(); break;
            case KeyboardView.DELETE_WORD: deleteWord(); break;
            case KeyboardView.DELETE_ALL: deleteAll(); break;
            case KeyboardView.RESTORE: restore(); break;
            case KeyboardView.PASTE_LAST: pasteLast(); break;
            case KeyboardView.SPACE: space(); break;
            case KeyboardView.ENTER: enter(false); break;
            case KeyboardView.NEW_LINE: enter(true); break;
            case KeyboardView.PICKER: finishWord(); getSystemService(InputMethodManager.class).showInputMethodPicker(); break;
            case KeyboardView.VOICE: voice(); break;
            case KeyboardView.SYMBOLS: finishWord(); view.setPage(KeyboardView.SYMBOL_PAGE); break;
            case KeyboardView.EMOJI: finishWord(); view.setPage(KeyboardView.EMOJI_PAGE); break;
            case KeyboardView.ABC: view.setPage(KeyboardView.LETTERS); break;
            case KeyboardView.NUMPAD: finishWord(); view.setPage(KeyboardView.NUM_PAGE); break;
            case KeyboardView.LANG: language(1); break;
            case -KeyboardView.LANG: language(-1); break;
            case KeyboardView.E_LEFT: move(KeyEvent.KEYCODE_DPAD_LEFT); break;
            case KeyboardView.E_RIGHT: move(KeyEvent.KEYCODE_DPAD_RIGHT); break;
            case KeyboardView.E_UP: move(KeyEvent.KEYCODE_DPAD_UP); break;
            case KeyboardView.E_DOWN: move(KeyEvent.KEYCODE_DPAD_DOWN); break;
            case KeyboardView.E_HOME: move(KeyEvent.KEYCODE_MOVE_HOME); break;
            case KeyboardView.E_END: move(KeyEvent.KEYCODE_MOVE_END); break;
            case KeyboardView.E_SELECT: view.toggleSelecting(); break;
            case KeyboardView.E_UNDO: undo(false); break;
            case KeyboardView.E_REDO: undo(true); break;
            case KeyboardView.E_ALL: menu(android.R.id.selectAll); break;
            case KeyboardView.E_COPY: menu(android.R.id.copy); break;
            case KeyboardView.E_CUT: menu(android.R.id.cut); break;
            case KeyboardView.E_PASTE: menu(android.R.id.paste); break;
        }
        later();
    }
}
