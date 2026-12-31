package lk.offline.keyboard;

import android.graphics.Outline;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** How to type every Sinhala letter. It is made from the tables the keyboard itself uses, so it can not be wrong about them. */
public class GuidePage extends Page {
    private static final String ALPHABET = "කඛගඝඟචඡජඣඤඥඦටඨඩඪණඬතථදධනඳපඵබභමඹයරලවශෂසහළෆ";
    static final String[] TO_TRY = {"ammaa", "suba udhaeesanak", "gedhara yanavaa", "kohomadha", "sthuthiyi", "shrii lankaava", "gnaanaya", "prashnaya", "saamaanya", "gangaa", "sangiithaya", "kruthiya"};
    private static final Pattern LETTERS = Pattern.compile("[A-Za-z]+");

    private EditText field;
    private TextView result, others;
    private Lexicon words;

    @Override String title() { return "Guide"; }

    @Override void fill() {
        addField();

        heading("How Singlish works");
        rule("ammaa", "Write a word the way it sounds.");
        rule("aa", "Double a vowel to make it long.");
        rule("tha", "Add h for the soft letters: t ට, th ත, d ඩ, dh ද. Forgot it? gedara is still ගෙදර.");
        rule("Na", "Capitals are the other letter with the same sound: n න, N ණ, l ල, L ළ.");
        rule("ganga", "One spelling can mean several words. Keylon looks it up in its dictionary and shows the others above the keys.");

        heading("Vowels");
        List<String[]> cells = new ArrayList<>(), signs = new ArrayList<>();
        for (String[] v : Translit.VOWELS) {
            join(cells, v[1], v[0]);
            if (!v[2].isEmpty()) join(signs, "ක" + v[2], "k" + v[0]);
        }
        grid(cells, 4);

        heading("Vowel signs on ක");
        signs.add(0, new String[] {"ක", "ka"});
        signs.add(0, new String[] {"ක්", "k"});
        grid(signs, 4);

        heading("Consonants");
        cells = new ArrayList<>();
        for (String letter : ALPHABET.split("")) for (String[] c : Translit.CONSONANTS) if (c[1].equals(letter)) join(cells, letter, c[0]);
        grid(cells, 4);

        heading("Signs and joined letters");
        cells = new ArrayList<>();
        for (String[] s : Translit.SIGNS) join(cells, s[1], s[0]);
        for (String s : new String[] {"kra", "kya", "rya", "kru", "ksha"}) cells.add(new String[] {read(s), s});
        grid(cells, 4);
        note("Every letter also waits on its key: hold the key, or slide it up for the small letter.");

        heading("Words to try");
        for (String w : TO_TRY) {
            LinearLayout row = row(w, null, Ui.text(this, sinhala(w), 18, accent, 600), () -> { field.setText(w); field.setSelection(w.length()); });
            row.setMinimumHeight(px(50));
            row.setTag(w);
        }

        heading("Wijesekara");
        note("The standard Sri Lankan keyboard, with three keys moved to fit a phone: ත, ල and ග. Type ෙ before its letter. Switch it on in Settings.");
        picture(false);
        note("With shift:");
        picture(true);
        gap(28);

        new Thread(() -> {
            Lexicon l = KeyboardService.readLexicon(this);
            runOnUiThread(() -> { words = l; showResult(); reread(); });
        }).start();
    }

    // ---- the field to try it in ----

    private void addField() {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.round(Ui.CARD, px(22)));
        card.setPadding(px(20), px(14), px(20), px(14));
        result = Ui.text(this, "", 27, accent, 600);
        result.setMaxLines(3);
        others = Ui.text(this, "", 15, Ui.DIM, 500);
        others.setSingleLine();
        field = Ui.field(this, "Try it: write Sinhala with English letters", "");
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);          // starts on the English keys, without capitals
        ((LinearLayout.LayoutParams) field.getLayoutParams()).bottomMargin = px(10);
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable e) { showResult(); }
        });
        card.addView(field);
        card.addView(result);
        card.addView(others);
        LinearLayout.LayoutParams p = wide();
        p.setMargins(px(SIDE), px(4), px(SIDE), px(8));
        top.addView(card, p);
        showResult();
    }

    private void showResult() {
        String typed = field.getText().toString();
        boolean empty = typed.trim().isEmpty();
        result.setText(sinhala(empty ? "mama gedhara yanavaa" : typed));
        result.setAlpha(empty ? 0.5f : 1);
        String last = typed.substring(typed.lastIndexOf(' ') + 1), chosen = sinhala(last);
        StringBuilder more = new StringBuilder();
        int n = 0;
        if (LETTERS.matcher(last).matches())
            for (String r : Translit.readings(last)) if (!r.equals(chosen) && n++ < 4) more.append(more.length() == 0 ? "or  " : ",  ").append(r);
        others.setText(empty ? "mama gedhara yanavaa" : more.toString());
        others.setVisibility(others.length() == 0 ? View.GONE : View.VISIBLE);
    }

    private String read(String typed) {
        List<String> all = Translit.readings(typed);
        return words == null ? all.get(0) : words.pick(all, Collections.emptySet(), Translit.careful(typed));
    }

    /** Each word on its own; everything that is not a Latin letter stays. */
    private String sinhala(String typed) {
        Matcher m = LETTERS.matcher(typed);
        StringBuffer out = new StringBuffer();
        while (m.find()) m.appendReplacement(out, Matcher.quoteReplacement(read(m.group())));
        return m.appendTail(out).toString();
    }

    /** The examples again, now with the dictionary. */
    private void reread() {
        for (String w : TO_TRY) {
            LinearLayout row = box.findViewWithTag(w);
            ((TextView) row.getChildAt(1)).setText(sinhala(w));
        }
        for (String w : new String[] {"ammaa", "ganga"}) ((TextView) box.findViewWithTag("rule " + w)).setText(sinhala(w));
    }

    // ---- building blocks ----

    private void rule(String typed, String why) {
        LinearLayout row = Ui.line(this), sample = Ui.column(this);
        row.setPadding(px(SIDE), px(9), px(SIDE), px(9));
        sample.setGravity(Gravity.CENTER);
        sample.setBackground(Ui.round(Ui.CARD, px(16)));
        sample.setPadding(px(6), px(8), px(6), px(9));
        TextView letter = Ui.text(this, read(typed), 21, Ui.TEXT, 600), keys = Ui.text(this, typed, 14.5f, accent, 700);
        letter.setTag("rule " + typed);
        letter.setGravity(Gravity.CENTER);
        keys.setGravity(Gravity.CENTER);
        sample.addView(letter);
        sample.addView(keys);
        row.addView(sample, Ui.size(px(92), Ui.WRAP, 0));
        TextView t = Ui.text(this, why, 16, 0xFFD6D6D6, 500);
        t.setLineSpacing(0, 1.1f);
        t.setPadding(px(16), 0, 0, 0);
        row.addView(t, Ui.size(0, Ui.WRAP, 1));
        box.addView(row, wide());
    }

    /** One cell for each Sinhala letter, with every spelling once: Kh is the same as kh. */
    private static void join(List<String[]> cells, String letter, String keys) {
        for (String[] c : cells) {
            if (!c[0].equals(letter)) continue;
            String[] have = c[1].split("  ");
            for (String h : have) if (h.toLowerCase(Locale.ROOT).equals(keys.toLowerCase(Locale.ROOT)) && keys.length() > 1) return;
            if (c[1].length() + keys.length() < 9) c[1] += "  " + keys;
            return;
        }
        cells.add(new String[] {letter, keys});
    }

    private void grid(List<String[]> cells, int columns) {
        LinearLayout line = null;
        for (int i = 0; i < (cells.size() + columns - 1) / columns * columns; i++) {
            if (i % columns == 0) {
                line = Ui.line(this);
                line.setGravity(Gravity.FILL_VERTICAL);
                line.setPadding(px(SIDE - 4), 0, px(SIDE - 4), 0);
                box.addView(line, wide());
            }
            LinearLayout.LayoutParams p = Ui.size(0, px(82), 1);
            p.setMargins(px(4), px(4), px(4), px(4));
            line.addView(i < cells.size() ? cell(cells.get(i)) : new View(this), p);
        }
    }

    private View cell(String[] c) {
        LinearLayout l = Ui.column(this);
        l.setGravity(Gravity.CENTER);
        l.setPadding(px(2), px(2), px(2), px(4));
        TextView letter = Ui.text(this, c[0], 26, Ui.TEXT, 600), keys = Ui.text(this, c[1], 15, accent, 700);
        letter.setGravity(Gravity.CENTER);
        keys.setGravity(Gravity.CENTER);
        keys.setSingleLine();
        l.addView(letter);
        l.addView(keys);
        l.setBackground(Ui.touch(Ui.round(Ui.CARD, px(16)), px(16)));
        l.setOnClickListener(v -> field.getText().insert(Math.max(0, field.getSelectionStart()), c[1].split("  ")[0]));
        return l;
    }

    private void picture(boolean shifted) {
        KeyboardView v = new KeyboardView(this, null);
        v.show(Theme.byId(this, "dark"), Layouts.WIJESEKARA);
        if (shifted) v.tapShift();
        v.setContentDescription(shifted ? "Wijesekara keyboard with shift" : "Wijesekara keyboard");
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline o) { o.setRoundRect(0, 0, view.getWidth(), view.getHeight(), px(18)); }
        });
        v.setClipToOutline(true);
        LinearLayout.LayoutParams p = wide();
        p.setMargins(px(SIDE), px(4), px(SIDE), px(8));
        box.addView(v, p);
    }
}
