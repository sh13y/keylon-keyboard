package lk.offline.keyboard;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

/** Setup and settings screen. */
public class SetupActivity extends Activity {
    private static final String[] THEMES = {"Classic", "Black", "Light", "Neon"};
    private LinearLayout box;
    private SharedPreferences prefs;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = Prefs.get(this);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        text("1. Enable the keyboard.  2. Choose it.  3. Try it below.");
        button("Enable keyboard", v -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        button("Choose keyboard", v ->
                ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).showInputMethodPicker());
        EditText test = new EditText(this);
        test.setHint("Type here");
        box.addView(test);

        text("\nLayouts (the language key moves between the ticked ones)");
        check("phonetic", "Sinhala phonetic (Singlish)", true);
        check("wijesekara", "Sinhala Wijesekara", false);
        check("english", "English", true);

        Button theme = new Button(this);
        theme.setText("Theme: " + THEMES[prefs.getInt("theme", 0)]);
        theme.setOnClickListener(v -> {
            int next = (prefs.getInt("theme", 0) + 1) % THEMES.length;
            prefs.edit().putInt("theme", next).apply();
            theme.setText("Theme: " + THEMES[next]);
        });
        box.addView(theme);

        slider("gapX", "Side gap between keys");
        slider("gapY", "Gap between rows");

        button("Clear clipboard history", v -> Clips.clear());
        text("Changes apply the next time the keyboard opens.\n"
                + "No internet permission. Only these settings are saved.");

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.addView(box);
        setContentView(scroll);
    }

    private void text(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        box.addView(t);
    }

    private void button(String label, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(click);
        box.addView(b);
    }

    private void check(String key, String label, boolean def) {
        CheckBox c = new CheckBox(this);
        c.setText(label);
        c.setChecked(prefs.getBoolean(key, def));
        c.setOnCheckedChangeListener((b, on) -> prefs.edit().putBoolean(key, on).apply());
        box.addView(c);
    }

    private void slider(String key, String label) {
        text("\n" + label);
        SeekBar bar = new SeekBar(this);
        bar.setMax(24);
        bar.setProgress(prefs.getInt(key, 8));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int value, boolean user) {
                if (user) prefs.edit().putInt(key, value).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        box.addView(bar);
    }
}
