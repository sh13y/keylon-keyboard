package lk.offline.keyboard;

import android.content.Intent;
import android.view.View;
import android.widget.LinearLayout;

/** Every setting of the keyboard. */
public class SettingsPage extends Page {
    private static final String[] METHODS = {"Singlish", "Wijesekara", "Both"};
    private static final String[] ABOUT = {
        "Type it the way it sounds: ammaa gives අම්මා", "The Sri Lankan standard keyboard", "The language key goes through all of them"
    };
    private Feedback sound;

    @Override String title() { return "Settings"; }

    @Override void fill() {
        sound = new Feedback(this);
        choice("Sinhala typing method", METHODS, ABOUT, method(), i -> prefs.edit().putBoolean("phonetic", i != 1).putBoolean("wijesekara", i != 0).apply());
        toggle("english", true, "English keyboard", null);
        toggle("autoCorrect", false, "Sinhala auto-correction", "Auto-correct Sinhala spellings (Beta). Backspace undoes it.");
        toggle("learnWords", false, "Learn repeated words", "For suggestions. Saved on this phone only.");
        divider();

        row("Resize keyboard", "Adjust keyboard height & paddings", null, () -> startActivity(new Intent(this, ResizePage.class)));
        toggle("numberRow", false, "Number & emoji row", "Slide the row sideways to switch between them");
        toggle("clipOn", true, "Clipboard history", "Keep what you copy, to paste it again later");
        toggle("clipExpire", false, "Auto-clear clipboard", "Delete unpinned clips after a day");
        divider();

        toggle("popup", true, "Popup on key-press", null);
        slider("longPress", 250, 150, 700, 25, "Key long press delay", v -> v + "ms");
        toggle("emojiKey", true, "Dedicated emoji key", null);
        divider();

        emoji = row("Emoji style", EmojiPacks.chosenName(this), null, () -> startActivity(new Intent(this, EmojiPage.class)));
        toggle("allEmoji", false, "Enable full emoji set", "Display emojis not supported by your device");
        divider();

        slider("volume", 100, 0, 100, 5, "Key-press sound volume", v -> v + "%");
        choice("Key-press sound", Feedback.SOUNDS, null, prefs.getInt("sound", 0), i -> { prefs.edit().putInt("sound", i).apply(); tryIt(); });
        slider("vibrate", 0, 0, 60, 2, "Vibrate on key-press", v -> v == 0 ? "Disabled" : v + "ms");
        divider();

        toggle("capFirst", true, "Capitalize first letter", null);
        toggle("capStop", true, "Capitalize after full-stop", null);
        toggle("spaceAfter", true, "Space after punctuation", null);
        toggle("doubleSpace", true, "Double space period", "Double tap space-bar to add a period with space");
        gap(24);
    }

    private LinearLayout emoji;

    @Override protected void onResume() {
        super.onResume();
        subtitle(emoji, EmojiPacks.chosenName(this));          // another style may have been chosen meanwhile
    }

    private int method() { return !prefs.getBoolean("wijesekara", false) ? 0 : prefs.getBoolean("phonetic", true) ? 2 : 1; }

    private void choice(String title, String[] names, String[] details, int now, Ui.Chosen chosen) {
        int[] current = {now};
        LinearLayout[] row = {null};
        row[0] = row(title, names[now], null, () -> Ui.choose(this, title, names, details, current[0], i -> {
            current[0] = i;
            subtitle(row[0], names[i]);
            chosen.at(i);
        }));
    }

    @Override void changed(String key) { if (key.equals("volume") || key.equals("vibrate")) tryIt(); }

    private final Runnable play = () -> sound.key(0);

    private void tryIt() {
        sound.apply(prefs);
        View v = getWindow().getDecorView();
        v.removeCallbacks(play);
        v.postDelayed(play, 200);                              // a new sound needs a moment to load
    }

    @Override protected void onDestroy() {
        sound.close();
        super.onDestroy();
    }
}
