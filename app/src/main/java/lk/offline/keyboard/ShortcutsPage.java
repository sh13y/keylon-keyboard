package lk.offline.keyboard;

import android.text.InputFilter;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Text shortcuts: a few letters that become a whole sentence. */
public class ShortcutsPage extends Page {
    @Override String title() { return "Text Shortcuts"; }

    @Override void fill() {
        show();
        floating(R.drawable.ic_add, "New shortcut", () -> edit(null));
    }

    private void show() {
        box.removeAllViews();
        for (Shortcuts.Item i : Shortcuts.all(this)) {
            LinearLayout row = row(i.text, i.keys, null, () -> edit(i));
            row.setMinimumHeight(px(76));
            ((TextView) row.findViewWithTag("subtitle")).setTextSize(16);
        }
        if (Shortcuts.all(this).isEmpty()) note("No shortcuts yet. Add one with the round button.");
        divider();
        toggle("expand", true, "Expand on space", "Type gm and space, get “Good morning!”. Backspace undoes it.");
        gap(110);
    }

    private void edit(Shortcuts.Item old) {
        Ui.sheet(this, old == null ? "New shortcut" : "Edit shortcut", (panel, sheet) -> {
            EditText keys = Ui.field(this, "Shortcut, for example gm", old == null ? "" : old.keys), text = Ui.field(this, "Full text", old == null ? "" : old.text);
            keys.setFilters(new InputFilter[] {new InputFilter.LengthFilter(20), (s, from, to, d, a, b) -> s.toString().contains(" ") ? s.toString().replace(" ", "") : null});
            keys.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);      // starts in English, no capitals
            text.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            text.setMaxLines(5);
            text.setFilters(new InputFilter[] {new InputFilter.LengthFilter(1000)});
            panel.addView(text);
            panel.addView(keys);
            LinearLayout buttons = Ui.line(this);
            if (old != null) {
                buttons.addView(Ui.button(this, "Delete", false, () -> { Shortcuts.remove(this, old); sheet.dismiss(); show(); }), Ui.size(0, Ui.WRAP, 1));
                buttons.addView(new View(this), Ui.size(px(12), 1, 0));
            }
            buttons.addView(Ui.button(this, "Save", true, () -> {
                String k = keys.getText().toString().trim(), t = text.getText().toString().trim();
                if (t.isEmpty()) { text.setError("Write the full text"); return; }
                if (k.isEmpty()) { keys.setError("Write the shortcut"); return; }
                Shortcuts.put(this, old, new Shortcuts.Item(k, t));
                sheet.dismiss();
                show();
            }), Ui.size(0, Ui.WRAP, 1));
            panel.addView(buttons, wide());
        });
    }
}
