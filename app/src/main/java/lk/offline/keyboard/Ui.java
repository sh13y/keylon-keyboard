package lk.offline.keyboard;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.InputType;
import android.util.SparseArray;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;

/** Colours, type and small building blocks shared by the screens of the app. */
final class Ui {
    private Ui() {}

    static final int NIGHT = 0xFF151515, CARD = 0xFF202020, LINE = 0xFF343434, TEXT = 0xFFF2F2F2, DIM = 0xFF9E9E9E;
    static final int[] ACCENTS = {Theme.GOLD, 0xFFFF4081, 0xFFFF7043, 0xFF66D17A, 0xFF35C9C1, 0xFF4FA8FF, 0xFFA78BFA};
    static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    static int accent(Context c) { return Prefs.get(c).getInt("accent", Theme.GOLD); }
    static int px(Context c, float dp) { return Math.round(dp * c.getResources().getDisplayMetrics().density); }

    // ---- type ----

    private static final SparseArray<Typeface> fonts = new SparseArray<>(), keyFonts = new SparseArray<>();

    /** Urbanist in this weight. Sinhala letters come from the phone's own font. */
    static Typeface font(Context c, int weight) { return font(c, fonts, "urbanist.ttf", weight); }

    /** Inter: the letters on the keys. */
    static Typeface keyFont(Context c, int weight) { return font(c, keyFonts, "inter.ttf", weight); }

    private static synchronized Typeface font(Context c, SparseArray<Typeface> made, String file, int weight) {
        Typeface t = made.get(weight);
        if (t == null) {
            t = new Typeface.Builder(c.getAssets(), file).setFontVariationSettings("'wght' " + weight).setWeight(weight).build();
            if (t == null) t = weight >= 600 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT;
            made.put(weight, t);
        }
        return t;
    }

    private static Typeface emoji;
    private static String emojiKey;

    /** The user's own emoji font. */
    static File emojiFile(Context c) { return new File(c.getFilesDir(), "emoji.ttf"); }

    /** Null if Android can not read the file. */
    static Typeface font(File f) {
        try {
            return Typeface.createFromFile(f);
        } catch (RuntimeException unreadable) {
            return null;
        }
    }

    /** The emoji the user chose, or null for the phone's own. */
    static synchronized Typeface emojiFont(Context c) {
        if (Prefs.get(c).getString("emojiFont", "").isEmpty()) return null;
        EmojiPacks.Pack pack = EmojiPacks.chosen(c);
        File f = pack == null ? emojiFile(c) : EmojiPacks.file(c, pack);
        String key = f.getName() + f.lastModified();
        if (!key.equals(emojiKey)) {
            emoji = f.exists() ? font(f) : null;
            emojiKey = key;
        }
        return emoji;
    }

    // ---- views ----

    static TextView text(Context c, CharSequence s, float size, int colour, int weight) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(colour);
        t.setTypeface(font(c, weight));
        t.setIncludeFontPadding(true);
        return t;
    }

    static ImageView icon(Context c, int id, int colour, float size) {
        ImageView v = new ImageView(c);
        v.setImageResource(id);
        v.setImageTintList(ColorStateList.valueOf(colour));
        v.setLayoutParams(new LinearLayout.LayoutParams(px(c, size), px(c, size)));
        return v;
    }

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout line(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static GradientDrawable round(int colour, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(colour);
        d.setCornerRadius(radius);
        return d;
    }

    /** A background that answers a touch. */
    static Drawable touch(Drawable content, float radius) {
        return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), content, round(0xFFFFFFFF, radius));
    }

    static LinearLayout.LayoutParams size(int w, int h, float weight) { return new LinearLayout.LayoutParams(w, h, weight); }

    static TextView button(Context c, String label, boolean strong, Runnable click) {
        TextView b = text(c, label, 16, strong ? NIGHT : TEXT, 700);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(px(c, 50));
        b.setPadding(px(c, 22), 0, px(c, 22), 0);
        b.setBackground(touch(round(strong ? accent(c) : 0xFF333333, px(c, 25)), px(c, 25)));
        b.setOnClickListener(v -> click.run());
        b.setAccessibilityDelegate(asButton());
        return b;
    }

    /** Lets screen readers say "button". */
    static View.AccessibilityDelegate asButton() {
        return new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View v, android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(v, info);
                info.setClassName("android.widget.Button");
            }
        };
    }

    static EditText field(Context c, String hint, String value) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setText(value);
        e.setTextSize(17);
        e.setTextColor(TEXT);
        e.setHintTextColor(0xFF7A7A7A);
        e.setTypeface(font(c, 500));
        e.setInputType(InputType.TYPE_CLASS_TEXT);
        e.setBackground(round(0xFF2E2E2E, px(c, 14)));
        e.setPadding(px(c, 16), px(c, 14), px(c, 16), px(c, 14));
        LinearLayout.LayoutParams p = size(MATCH, WRAP, 0);
        p.bottomMargin = px(c, 12);
        e.setLayoutParams(p);
        return e;
    }

    /** A panel that slides up from the bottom, with a title. Put the content in the layout it is given. */
    interface Content { void fill(LinearLayout box, Dialog sheet); }

    static Dialog sheet(Context c, String title, Content content) {
        Dialog d = new Dialog(c, R.style.Sheet);
        LinearLayout box = column(c);
        int side = px(c, 24);
        box.setPadding(side, px(c, 22), side, px(c, 22));
        float r = px(c, 26);
        GradientDrawable back = round(0xFF242424, 0);
        back.setCornerRadii(new float[] {r, r, r, r, 0, 0, 0, 0});
        TextView head = text(c, title, 20, TEXT, 700);
        head.setPadding(0, 0, 0, px(c, 14));
        box.addView(head);
        content.fill(box, d);
        ScrollView scroll = new ScrollView(c);
        scroll.setBackground(back);
        scroll.addView(box);
        LinearLayout whole = column(c);
        whole.setGravity(Gravity.BOTTOM);
        whole.addView(scroll);
        whole.setOnClickListener(v -> d.dismiss());
        scroll.setOnClickListener(v -> { });
        box.setClickable(true);
        whole.setOnApplyWindowInsetsListener((v, in) -> {
            box.setPadding(side, px(c, 22), side, px(c, 22) + in.getSystemWindowInsetBottom());
            v.setPadding(0, in.getSystemWindowInsetTop(), 0, 0);
            return in.consumeSystemWindowInsets();
        });
        d.setContentView(whole);
        Window w = d.getWindow();
        w.setLayout(MATCH, MATCH);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        whole.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        d.show();
        return d;
    }

    interface Chosen { void at(int i); }

    /** A list to choose one thing from; the current choice has a tick. */
    static void choose(Context c, String title, String[] names, String[] details, int current, Chosen chosen) {
        sheet(c, title, (box, d) -> {
            for (int i = 0; i < names.length; i++) {
                int n = i;
                LinearLayout row = line(c), words = column(c);
                row.setPadding(px(c, 4), px(c, 13), px(c, 4), px(c, 13));
                row.setBackground(touch(null, px(c, 12)));
                words.addView(text(c, names[i], 17, i == current ? accent(c) : TEXT, 600));
                if (details != null) words.addView(text(c, details[i], 14, DIM, 500));
                row.addView(words, size(0, WRAP, 1));
                if (i == current) row.addView(icon(c, R.drawable.ic_done, accent(c), 24));
                row.setOnClickListener(v -> { d.dismiss(); chosen.at(n); });
                box.addView(row);
            }
        });
    }

    /** Asks before something is lost. */
    static void ask(Context c, String title, String question, String yes, Runnable action) {
        sheet(c, title, (box, d) -> {
            TextView t = text(c, question, 16, DIM, 500);
            t.setPadding(0, 0, 0, px(c, 20));
            box.addView(t);
            LinearLayout row = line(c);
            row.addView(button(c, "Cancel", false, d::dismiss), size(0, WRAP, 1));
            View gap = new View(c);
            row.addView(gap, size(px(c, 12), 1, 0));
            row.addView(button(c, yes, true, () -> { d.dismiss(); action.run(); }), size(0, WRAP, 1));
            box.addView(row);
        });
    }
}
