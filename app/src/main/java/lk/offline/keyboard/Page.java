package lk.offline.keyboard;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/** A screen of the app: dark, a back arrow and a title on top, and rows that scroll below it. */
abstract class Page extends Activity {
    static final int SIDE = 24;

    SharedPreferences prefs;
    int accent;
    FrameLayout frame;              // the whole screen, for buttons that float
    LinearLayout top, box;          // above the scrolling part; inside it
    ScrollView scroll;

    abstract String title();
    abstract void fill();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = Prefs.get(this);
        accent = Ui.accent(this);
        frame = new FrameLayout(this);
        frame.setBackgroundColor(Ui.NIGHT);
        LinearLayout column = Ui.column(this);
        top = Ui.column(this);
        if (title() != null) top.addView(titleBar());
        column.addView(top);
        scroll = new ScrollView(this);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        box = Ui.column(this);
        scroll.addView(box, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        column.addView(scroll, Ui.size(Ui.MATCH, 0, 1));
        frame.addView(column, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        setContentView(frame);
        edgeToEdge(frame);
        fill();
    }

    int px(float dp) { return Ui.px(this, dp); }

    /** The background runs behind the status and navigation bars; the content keeps clear of them and of the keyboard. */
    @SuppressWarnings("deprecation")
    void edgeToEdge(View v) {
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        else v.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        if (Build.VERSION.SDK_INT >= 29) getWindow().setNavigationBarContrastEnforced(false);
        v.setOnApplyWindowInsetsListener((view, in) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets b = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                view.setPadding(b.left, b.top, b.right, b.bottom);
            } else {
                view.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(), in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom());
            }
            return in;
        });
    }

    private View titleBar() {
        LinearLayout bar = Ui.line(this);
        bar.setPadding(px(12), px(10), px(SIDE), px(10));
        ImageView back = Ui.icon(this, R.drawable.ic_back, 0xFFFFFFFF, 48);
        back.setPadding(px(11), px(11), px(11), px(11));
        back.setBackground(Ui.touch(null, px(24)));
        back.setContentDescription("Back");
        back.setOnClickListener(v -> finish());
        bar.addView(back);
        TextView t = Ui.text(this, title(), 23, 0xFFFFFFFF, 600);
        t.setPadding(px(10), 0, 0, px(1));
        t.setAccessibilityHeading(true);
        bar.addView(t);
        return bar;
    }

    // ---- rows ----

    LinearLayout.LayoutParams wide() { return Ui.size(Ui.MATCH, Ui.WRAP, 0); }

    void gap(float dp) { box.addView(new View(this), Ui.size(1, px(dp), 0)); }

    void divider() {
        View v = new View(this);
        v.setBackgroundColor(Ui.LINE);
        LinearLayout.LayoutParams p = Ui.size(Ui.MATCH, Math.max(1, px(1)), 0);
        p.setMargins(px(SIDE), px(16), px(SIDE), px(16));
        box.addView(v, p);
    }

    TextView heading(String s) {
        TextView t = Ui.text(this, s, 19, 0xFFE4E4E4, 600);
        t.setPadding(px(SIDE), px(24), px(SIDE), px(12));
        t.setAccessibilityHeading(true);
        box.addView(t);
        return t;
    }

    TextView note(String s) {
        TextView t = Ui.text(this, s, 15, Ui.DIM, 500);
        t.setLineSpacing(0, 1.12f);
        t.setPadding(px(SIDE), px(6), px(SIDE), px(12));
        box.addView(t);
        return t;
    }

    /** Title and subtitle, with room for something on the right. */
    LinearLayout row(String title, String subtitle, View right, Runnable click) {
        LinearLayout row = Ui.line(this), words = Ui.column(this);
        row.setMinimumHeight(px(58));
        row.setPadding(px(SIDE), px(11), px(SIDE), px(11));
        words.addView(Ui.text(this, title, 17.5f, Ui.TEXT, 500));
        if (subtitle != null) {
            TextView s = Ui.text(this, subtitle, 14.5f, Ui.DIM, 500);
            s.setPadding(0, px(2), px(16), 0);
            s.setTag("subtitle");
            words.addView(s);
        }
        row.addView(words, Ui.size(0, Ui.WRAP, 1));
        if (right != null) row.addView(right);
        if (click != null) {
            row.setBackground(Ui.touch(null, 0));
            row.setOnClickListener(v -> click.run());
        }
        box.addView(row, wide());
        return row;
    }

    static void subtitle(View row, String s) { ((TextView) row.findViewWithTag("subtitle")).setText(s); }

    /** An on/off setting. */
    Switch toggle(String key, boolean normal, String title, String subtitle) {
        Switch s = newSwitch(prefs.getBoolean(key, normal));
        s.setOnCheckedChangeListener((v, on) -> { prefs.edit().putBoolean(key, on).apply(); changed(key); });
        s.setContentDescription(title);
        row(title, subtitle, s, s::toggle);
        return s;
    }

    /** Called when a switch or slider was moved. */
    void changed(String key) {}

    Switch newSwitch(boolean on) {
        Switch s = new Switch(this);
        GradientDrawable track = Ui.round(0xFFFFFFFF, px(12)), thumb = Ui.round(Ui.NIGHT, px(12));
        track.setSize(px(44), px(24));
        thumb.setSize(px(24), px(24));
        thumb.setStroke(px(8), 0);                             // keeps the knob away from the edge
        s.setTrackDrawable(track);
        s.setTrackTintList(new ColorStateList(new int[][] {{android.R.attr.state_checked}, {}}, new int[] {accent, 0xFF8E8E8E}));
        s.setThumbDrawable(thumb);
        s.setThumbTintList(null);
        s.setSwitchMinWidth(px(44));
        s.setBackground(null);
        s.setShowText(false);
        s.setChecked(on);
        return s;
    }

    interface Shown { String as(int value); }

    /** A number setting. The value stands on the right, the slider below. */
    void slider(String key, int normal, int from, int to, int step, String title, Shown shown) {
        LinearLayout all = Ui.column(this), head = Ui.line(this);
        all.setPadding(px(SIDE), px(12), px(SIDE), px(8));
        all.setClipToPadding(false);                           // the knob may stand on the end of the line
        TextView value = Ui.text(this, shown.as(prefs.getInt(key, normal)), 15, Ui.DIM, 500);
        head.addView(Ui.text(this, title, 17.5f, Ui.TEXT, 500), Ui.size(0, Ui.WRAP, 1));
        head.addView(value);
        all.addView(head);
        SeekBar bar = new SeekBar(this);
        bar.setMax((to - from) / step);
        bar.setProgress((prefs.getInt(key, normal) - from) / step);
        bar.setProgressTintList(ColorStateList.valueOf(accent));
        bar.setThumbTintList(ColorStateList.valueOf(accent));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(0xFF6A6A6A));
        bar.setContentDescription(title);
        bar.setPadding(px(8), px(12), px(8), px(12));
        bar.setSplitTrack(false);
        bar.setBackground(null);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int at, boolean byHand) {
                int v = from + at * step;
                value.setText(shown.as(v));
                if (byHand) { prefs.edit().putInt(key, v).apply(); changed(key); }
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        LinearLayout.LayoutParams p = wide();
        p.setMargins(-px(8), 0, -px(8), 0);
        all.addView(bar, p);
        box.addView(all, wide());
    }

    /** The round button at the bottom right. */
    ImageView floating(int icon, String name, Runnable click) {
        ImageView b = Ui.icon(this, icon, Ui.NIGHT, 62);
        b.setPadding(px(18), px(18), px(18), px(18));
        b.setBackground(Ui.touch(Ui.round(accent, px(31)), px(31)));
        b.setElevation(px(6));
        b.setContentDescription(name);
        b.setOnClickListener(v -> click.run());
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(px(62), px(62), Gravity.BOTTOM | Gravity.END);
        p.setMargins(0, 0, px(SIDE), px(SIDE));
        frame.addView(b, p);
        box.setPadding(0, 0, 0, px(110));
        return b;
    }
}
