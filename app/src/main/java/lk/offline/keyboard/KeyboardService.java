package lk.offline.keyboard;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.inputmethodservice.InputMethodService;
import android.os.PersistableBundle;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.InputMethodSubtype;
import android.widget.Toast;

/**
 * The keyboard never logs or sends typed text. Optional repeated-word learning is local and can be paused with incognito.
 */
public class KeyboardService extends InputMethodService implements KeyboardView.Listener {

    private KeyboardView view;
    private final StringBuilder word = new StringBuilder();   // Singlish letters of the current word
    private boolean password, noCompose, incognito;

    private final ClipboardManager.OnPrimaryClipChangedListener clipListener = this::remember;
    private final SharedPreferences.OnSharedPreferenceChangeListener learningListener = (prefs, key) -> {
        if (key != null && (key.equals("learnWords") || key.startsWith("learned."))) updateWordSuggestions();
    };

    @Override public void onCreate() {
        super.onCreate();
        Updater.schedule(this);      // the daily check survives a phone restart
        Prefs.get(this).registerOnSharedPreferenceChangeListener(learningListener);
        ((ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE)).addPrimaryClipChangedListener(clipListener);
    }

    @Override public void onDestroy() {
        ((ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE)).removePrimaryClipChangedListener(clipListener);
        Prefs.get(this).unregisterOnSharedPreferenceChangeListener(learningListener);
        super.onDestroy();
    }

    /** Adds the current clip to the in-memory history, unless it is marked sensitive. */
    private void remember() {
        if (password) return;
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = cm.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) return;
        PersistableBundle extras = clip.getDescription().getExtras();
        if (extras != null && extras.getBoolean("android.content.extra.IS_SENSITIVE")) return;
        CharSequence text = clip.getItemAt(0).getText();
        if (text != null) Clips.add(text.toString());
    }

    @Override public View onCreateInputView() {
        view = new KeyboardView(this, this);
        return view;
    }

    @Override public boolean onEvaluateFullscreenMode() { return false; }

    @Override public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        word.setLength(0);
        int cls = info.inputType & InputType.TYPE_MASK_CLASS;
        int variation = info.inputType & InputType.TYPE_MASK_VARIATION;
        password = cls == InputType.TYPE_CLASS_TEXT && (variation == InputType.TYPE_TEXT_VARIATION_PASSWORD
                || variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                || variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD);
        noCompose = password || cls != InputType.TYPE_CLASS_TEXT
                || variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                || variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
                || variation == InputType.TYPE_TEXT_VARIATION_URI;
        boolean numeric = cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE
                || cls == InputType.TYPE_CLASS_DATETIME;
        view.applySettings(Prefs.get(this));
        view.setIncognito(incognito);
        view.setNumericField(numeric);
        view.setPage(numeric ? KeyboardView.NUM_PAGE : KeyboardView.LETTERS);
        remember();
        updateShift();
        updateWordSuggestions();
    }

    @Override public void onFinishInput() {
        super.onFinishInput();
        word.setLength(0);
    }

    @Override public void onUpdateSelection(int oldStart, int oldEnd, int newStart, int newEnd,
                                            int candidatesStart, int candidatesEnd) {
        super.onUpdateSelection(oldStart, oldEnd, newStart, newEnd, candidatesStart, candidatesEnd);
        // The user tapped elsewhere while a word was being composed.
        if (word.length() > 0 && (newStart != candidatesEnd || newEnd != candidatesEnd)) finishWord();
        updateShift();
        updateSuggestion();
        updateWordSuggestions();
    }

    private boolean composing() { return view.sinhala() && !noCompose; }

    private String convert() {
        return view.layout() == KeyboardView.WIJESEKARA
                ? Wijesekara.convert(word.toString()) : Translit.convert(word.toString());
    }

    private void updateSuggestion() {
        if (view == null) return;
        InputConnection ic = getCurrentInputConnection();
        CharSequence before = password || ic == null ? null : ic.getTextBeforeCursor(48, 0);
        view.setSuggestion(before == null ? null : Calc.suggest(before.toString()));
    }

    private boolean canLearnWords() {
        return !incognito && !password && !noCompose && Prefs.get(this).getBoolean("learnWords", false);
    }

    private static String trailingWord(CharSequence text) {
        if (text == null) return "";
        int end = text.length();
        int start = end;
        while (start > 0) {
            int cp = Character.codePointBefore(text, start);
            int kind = Character.getType(cp);
            if (!Character.isLetterOrDigit(cp) && kind != Character.NON_SPACING_MARK
                    && kind != Character.COMBINING_SPACING_MARK) break;
            start -= Character.charCount(cp);
        }
        return text.subSequence(start, end).toString();
    }

    private void updateWordSuggestions() {
        if (view == null) return;
        if (!canLearnWords()) {
            view.setWordSuggestions(null);
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        CharSequence before = ic == null ? null : ic.getTextBeforeCursor(64, 0);
        view.setWordSuggestions(WordLearner.suggest(this, trailingWord(before)));
    }

    private void learnLastWord(CharSequence before) {
        if (canLearnWords()) WordLearner.learn(this, trailingWord(before));
    }

    private void finishWord() {
        if (word.length() == 0) return;
        word.setLength(0);
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.finishComposingText();
    }

    private void updateShift() {
        if (view == null || view.sinhala()) return;
        EditorInfo info = getCurrentInputEditorInfo();
        InputConnection ic = getCurrentInputConnection();
        boolean on = view.autoCap() && !view.sinhala() && !password && info != null && ic != null
                && info.inputType != InputType.TYPE_NULL && ic.getCursorCapsMode(info.inputType) != 0;
        view.setAutoShift(on);
    }

    private void commit(String s) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        finishWord();
        ic.commitText(s, 1);
        updateWordSuggestions();
    }

    @Override public void onText(String text) {
        commit(text);
        updateShift();
        updateSuggestion();
        updateWordSuggestions();
    }

    @Override public void onLetter(char letter) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (composing()) {
            word.append(letter);
            ic.setComposingText(convert(), 1);
            view.consumeShift();
        } else {
            String typed = view.layout() == KeyboardView.ENGLISH
                    ? EnglishFonts.apply(String.valueOf(letter), view.fontStyle()) : String.valueOf(letter);
            ic.commitText(typed, 1);
            view.consumeShift();
            updateShift();
        }
        updateWordSuggestions();
    }

    @Override public void onLigature(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (composing() && view.layout() == KeyboardView.WIJESEKARA) {
            word.append(text);
            ic.setComposingText(convert(), 1);
        } else {
            commit(text);
        }
        updateWordSuggestions();
    }

    @Override public void onSuggestion(String text) { if (text != null) commit(text); }

    @Override public void onWordSuggestion(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || text == null) return;
        String current = trailingWord(ic.getTextBeforeCursor(64, 0));
        if (current.isEmpty()) return;
        finishWord();
        ic.deleteSurroundingText(current.length(), 0);
        ic.commitText(text, 1);
        updateWordSuggestions();
    }

    @Override public void onClip(String text) { commit(text); }

    @Override public void onCursor(int steps) {
        finishWord();
        int code = steps > 0 ? KeyEvent.KEYCODE_DPAD_RIGHT : KeyEvent.KEYCODE_DPAD_LEFT;
        for (int i = 0; i < Math.abs(steps); i++) sendDownUpKeyEvents(code);
    }

    private void delete() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (word.length() > 0) {
            word.setLength(word.length() - 1);
            ic.setComposingText(convert(), 1);
            if (word.length() == 0) ic.finishComposingText();
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);   // safe with emoji and selections
        }
        updateWordSuggestions();
    }

    private void space() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        finishWord();
        CharSequence before = password ? null : ic.getTextBeforeCursor(2, 0);
        if (before != null) learnLastWord(ic.getTextBeforeCursor(64, 0));
        if (!noCompose && before != null && before.length() == 2 && before.charAt(1) == ' '
                && Character.isLetterOrDigit(before.charAt(0))) {
            ic.deleteSurroundingText(1, 0);       // double space gives ". "
            ic.commitText(". ", 1);
        } else {
            ic.commitText(" ", 1);
        }
        updateWordSuggestions();
    }

    private void enter() {
        InputConnection ic = getCurrentInputConnection();
        EditorInfo info = getCurrentInputEditorInfo();
        if (ic == null || info == null) return;
        learnLastWord(ic.getTextBeforeCursor(64, 0));
        finishWord();
        int action = info.imeOptions & EditorInfo.IME_MASK_ACTION;
        if ((info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0
                && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(action);
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);
        }
    }

    private void menu(int id) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        finishWord();
        ic.performContextMenuAction(id);
    }

    private void move(int keyCode) {
        finishWord();
        sendDownUpKeyEvents(keyCode);
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    /** Hands over to a voice keyboard already installed on the phone. We never record audio. */
    private void voice() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        for (InputMethodInfo info : imm.getEnabledInputMethodList()) {
            for (InputMethodSubtype sub : imm.getEnabledInputMethodSubtypeList(info, true)) {
                if ("voice".equals(sub.getMode())) {
                    finishWord();
                    switchInputMethod(info.getId());
                    return;
                }
            }
        }
        finishWord();
        toast("Choose or enable a voice keyboard in the keyboard picker");
        imm.showInputMethodPicker();
    }

    private void picker() {
        ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).showInputMethodPicker();
    }

    @Override public void onKey(int code) {
        switch (code) {
            case KeyboardView.SHIFT: view.cycleShift(); return;
            case KeyboardView.DELETE: delete(); break;
            case KeyboardView.SPACE: space(); break;
            case -KeyboardView.SPACE: picker(); break;
            case KeyboardView.PERIOD: commit("."); break;
            case KeyboardView.ENTER: enter(); break;
            case KeyboardView.SYMBOLS: finishWord(); view.setPage(KeyboardView.SYMBOL_PAGE); break;
            case KeyboardView.EMOJI: finishWord(); view.setPage(KeyboardView.EMOJI_PAGE); break;
            case KeyboardView.ABC: view.setPage(KeyboardView.LETTERS); break;
            case KeyboardView.NUMPAD: finishWord(); view.setPage(KeyboardView.NUM_PAGE); break;
            case KeyboardView.LANG:
                finishWord(); view.toggleLanguage(); break;
            case KeyboardView.T_HOME:
                finishWord();
                startActivity(new Intent(this, SetupActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
                break;
            case KeyboardView.T_LOCK:
                incognito = !incognito;
                view.setIncognito(incognito);
                updateWordSuggestions();
                toast(incognito ? "Incognito on: typed words will not be learned"
                        : "Incognito off: word learning follows Settings");
                break;
            case KeyboardView.T_EDIT:
                finishWord();
                view.setPage(view.page() == KeyboardView.EDIT_PAGE ? KeyboardView.LETTERS : KeyboardView.EDIT_PAGE);
                break;
            case KeyboardView.T_AUTOCAP:
                if (view.sinhala()) {
                    view.toggleLigatures();        // joined-letter bar in Sinhala layouts
                } else {
                    finishWord();
                    view.setPage(KeyboardView.FONT_PAGE);
                }
                break;
            case KeyboardView.T_CLIP:
                finishWord();
                remember();
                view.setPage(view.page() == KeyboardView.CLIP_PAGE ? KeyboardView.LETTERS : KeyboardView.CLIP_PAGE);
                break;
            case KeyboardView.T_MIC: voice(); break;
            case KeyboardView.E_LEFT: move(KeyEvent.KEYCODE_DPAD_LEFT); break;
            case KeyboardView.E_RIGHT: move(KeyEvent.KEYCODE_DPAD_RIGHT); break;
            case KeyboardView.E_UP: move(KeyEvent.KEYCODE_DPAD_UP); break;
            case KeyboardView.E_DOWN: move(KeyEvent.KEYCODE_DPAD_DOWN); break;
            case KeyboardView.E_HOME: move(KeyEvent.KEYCODE_MOVE_HOME); break;
            case KeyboardView.E_END: move(KeyEvent.KEYCODE_MOVE_END); break;
            case KeyboardView.E_ALL: menu(android.R.id.selectAll); break;
            case KeyboardView.E_COPY: menu(android.R.id.copy); break;
            case KeyboardView.E_CUT: menu(android.R.id.cut); break;
            case KeyboardView.E_PASTE: menu(android.R.id.paste); break;
        }
        updateShift();
        updateSuggestion();
        updateWordSuggestions();
    }
}
