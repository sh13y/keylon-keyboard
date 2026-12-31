package lk.offline.keyboard;

import android.widget.EditText;
import android.widget.ImageView;

import java.util.List;

/** Your own words: names, places and slang the keyboard should know. */
public class DictionaryPage extends Page {
    @Override String title() { return "Dictionary"; }

    @Override void fill() {
        show();
        floating(R.drawable.ic_add, "Add a word", this::add);
    }

    private void show() {
        box.removeAllViews();
        toggle("learnWords", false, "Learn repeated words", "Off by default. Private mode pauses it. Saved on this phone only.");
        divider();
        List<String> words = WordLearner.all(this);
        if (words.isEmpty()) note("No words of your own yet. Add names, places or slang, and Keylon suggests them and picks them first. The 40,000 most used Sinhala words are built in.");
        else {
            heading(words.size() == 1 ? "1 word" : words.size() + " words");
            for (String w : words) {
                ImageView x = Ui.icon(this, R.drawable.ic_close, 0xFFB0B0B0, 44);
                x.setPadding(px(12), px(12), px(12), px(12));
                x.setBackground(Ui.touch(null, px(22)));
                x.setContentDescription("Delete " + w);
                x.setOnClickListener(v -> { WordLearner.remove(this, w); show(); });
                row(w, null, x, null);
            }
            divider();
            row("Delete all words", null, null, () -> Ui.ask(this, "Delete all words?", "The words you added and the ones Keylon learned are deleted from this phone.", "Delete",
                    () -> { WordLearner.clear(this); show(); }));
        }
        gap(110);
    }

    private void add() {
        Ui.sheet(this, "Add a word", (panel, sheet) -> {
            EditText word = Ui.field(this, "Word or name", "");
            panel.addView(word);
            panel.addView(Ui.button(this, "Add", true, () -> {
                String w = word.getText().toString().trim();
                if (w.contains(" ") || !WordLearner.add(this, w)) { word.setError("One word with at least two letters"); return; }
                sheet.dismiss();
                show();
            }), wide());
        });
    }
}
