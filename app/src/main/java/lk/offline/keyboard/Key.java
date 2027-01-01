package lk.offline.keyboard;

import android.graphics.RectF;
import android.text.StaticLayout;

/** One key, or anything else on the keyboard that can be touched. */
final class Key {
    final RectF r;                 // in pixels; for keys in a list, from the top of the list
    int code;                      // 0: types its label
    String label = "";
    String hint;                   // small letter in the corner
    String[] more;                 // what a long press offers
    int icon;                      // a drawable in place of the label
    boolean cap = true;            // has the shape of a key
    boolean special;               // shift, delete ...: some themes colour them differently
    boolean card;                  // a plain shape with rounder corners: a clip
    boolean on;                    // switched on, chosen
    float size = 70;               // of the text, in units
    StaticLayout block;            // several lines of text, for a clip

    Key(float left, float top, float right, float bottom) { r = new RectF(left, top, right, bottom); }

    Key label(String text, float size) { label = text; this.size = size; return this; }
    Key size(float units) { size = units; return this; }
    Key icon(int drawable) { icon = drawable; return this; }
    Key code(int c) { code = c; return this; }
    Key flat() { cap = false; return this; }
    Key special() { special = true; return this; }
    Key on(boolean chosen) { on = chosen; return this; }
    Key more(String[] choices) {
        more = choices == null || choices.length == 0 ? null : choices;
        hint = more == null ? null : more[0];
        return this;
    }
}
