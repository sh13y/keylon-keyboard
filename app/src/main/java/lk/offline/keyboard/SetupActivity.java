package lk.offline.keyboard;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The first screen: everything about the keyboard in one place, and a field to try it. */
public class SetupActivity extends Page {
    private LinearLayout setup;
    private FrameLayout drawer;
    private LinearLayout panel;
    private Updater.Release found;

    @Override String title() { return null; }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Updater.schedule(this);
        if (prefs.getBoolean("updates", true)) lookForUpdate();
    }

    @Override void fill() {
        top.addView(header());
        setup = Ui.column(this);
        box.addView(setup);
        Object[][] tiles = {
            {"Themes", R.drawable.ic_themes, ThemesPage.class}, {"Settings", R.drawable.ic_settings, SettingsPage.class}, {"Guide", R.drawable.ic_guide, GuidePage.class},
            {"Backup", R.drawable.ic_backup, BackupPage.class}, {"Toolbar", R.drawable.ic_toolbar, ToolbarPage.class}, {"Gestures", R.drawable.ic_gestures, GesturesPage.class},
            {"Shortcuts", R.drawable.ic_shortcuts, ShortcutsPage.class}, {"Dictionary", R.drawable.ic_dictionary, DictionaryPage.class}, {"Resize", R.drawable.ic_resize, ResizePage.class}
        };
        LinearLayout row = null;
        for (int i = 0; i < tiles.length; i++) {
            if (i % 3 == 0) {
                row = Ui.line(this);
                row.setPadding(px(16), 0, px(16), 0);
                box.addView(row, wide());
            }
            row.addView(tile((String) tiles[i][0], (int) tiles[i][1], (Class<?>) tiles[i][2], i == 2), Ui.size(0, px(114), 1));
        }
        gap(12);

        EditText field = new EditText(this);
        field.setHint("Type here & try out keyboard");
        field.setHintTextColor(0xFF8C8C8C);
        field.setTextColor(Ui.TEXT);
        field.setTextSize(18.5f);
        field.setTypeface(Ui.font(this, 500));
        field.setBackground(null);
        field.setMaxLines(4);
        field.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        if (Build.VERSION.SDK_INT >= 29) field.setTextCursorDrawable(cursor());
        field.setPadding(px(SIDE), px(16), px(SIDE), px(18));
        ((LinearLayout) scroll.getParent()).addView(field, wide());
        addDrawer();
    }

    private android.graphics.drawable.Drawable cursor() {
        android.graphics.drawable.GradientDrawable d = Ui.round(accent, px(1));
        d.setSize(px(2), px(22));
        return d;
    }

    private View header() {
        LinearLayout bar = Ui.line(this), name = Ui.line(this);
        bar.setPadding(px(SIDE), px(22), px(12), px(20));
        ImageView logo = Ui.icon(this, R.drawable.ic_logo, accent, 50);
        logo.setPadding(0, 0, 0, px(1));
        name.addView(logo);
        LinearLayout words = Ui.column(this);
        TextView big = Ui.text(this, "Keylon", 31, accent, 700), small = Ui.text(this, "Keyboard", 17, 0xFFB9B9B9, 600);
        big.setIncludeFontPadding(false);
        small.setIncludeFontPadding(false);
        words.setPadding(px(8), 0, 0, 0);
        words.addView(big);
        words.addView(small);
        name.addView(words);
        name.setContentDescription("Keylon Keyboard");
        bar.addView(name, Ui.size(0, Ui.WRAP, 1));
        ImageView menu = Ui.icon(this, R.drawable.ic_menu, 0xFFFFFFFF, 52);
        menu.setPadding(px(10), px(10), px(10), px(10));
        menu.setBackground(Ui.touch(null, px(26)));
        menu.setContentDescription("Menu");
        menu.setOnClickListener(v -> openDrawer(true));
        bar.addView(menu);
        return bar;
    }

    private View tile(String name, int icon, Class<?> page, boolean special) {
        LinearLayout t = Ui.column(this);
        t.setGravity(Gravity.CENTER);
        int colour = special ? accent : 0xFFE8E8E8;
        ImageView i = Ui.icon(this, icon, colour, 40);
        t.addView(i);
        TextView label = Ui.text(this, name, 16.5f, colour, 600);
        label.setPadding(0, px(9), 0, 0);
        label.setSingleLine();
        label.setGravity(Gravity.CENTER);
        t.addView(label);
        t.setBackground(Ui.touch(special ? Ui.round(Theme.blend(Ui.NIGHT, accent, 0.24f), px(24)) : null, px(24)));
        t.setAccessibilityDelegate(Ui.asButton());
        t.setOnClickListener(v -> startActivity(new Intent(this, page)));
        return t;
    }

    // ---- setting up ----

    @Override protected void onResume() {
        super.onResume();
        if (accent != Ui.accent(this)) { recreate(); return; }
        showSetup();
    }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus && setup != null) showSetup();             // the keyboard picker was closed
    }

    private void showSetup() {
        InputMethodManager imm = getSystemService(InputMethodManager.class);
        boolean enabled = false;
        for (InputMethodInfo i : imm.getEnabledInputMethodList()) enabled |= i.getPackageName().equals(getPackageName());
        String now = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
        boolean chosen = now != null && now.startsWith(getPackageName() + "/");
        setup.removeAllViews();
        if (!enabled) card("Step 1 of 2", "Switch Keylon on in the phone's keyboard list.", "Open keyboard list", () -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        else if (!chosen) card("Step 2 of 2", "Choose Keylon as your keyboard.", "Choose Keylon", imm::showInputMethodPicker);
        else {
            if (found != null) card("Update ready", "Build " + found.version + " of Keylon is out.", "See the update", () -> startActivity(new Intent(this, AboutPage.class)));
            askForNotifications();
        }
    }

    private void card(String title, String text, String button, Runnable click) {
        LinearLayout c = Ui.column(this);
        c.setPadding(px(20), px(18), px(20), px(18));
        c.setBackground(Ui.round(Ui.CARD, px(22)));
        c.addView(Ui.text(this, title, 18, Ui.TEXT, 700));
        TextView t = Ui.text(this, text, 15.5f, 0xFFB4B4B4, 500);
        t.setPadding(0, px(4), 0, px(14));
        c.addView(t);
        c.addView(Ui.button(this, button, true, click), Ui.size(Ui.MATCH, Ui.WRAP, 0));
        LinearLayout.LayoutParams p = wide();
        p.setMargins(px(SIDE), 0, px(SIDE), px(16));
        setup.addView(c, p);
    }

    /** Needed for one thing: to say that an update is out. Asked once, and only after the keyboard works. */
    private void askForNotifications() {
        if (Build.VERSION.SDK_INT < 33 || !prefs.getBoolean("updates", true) || prefs.getBoolean("askedToNotify", false)
                || checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return;
        prefs.edit().putBoolean("askedToNotify", true).apply();
        requestPermissions(new String[] {android.Manifest.permission.POST_NOTIFICATIONS}, 1);
    }

    private void lookForUpdate() {
        new Thread(() -> {
            try {
                Updater.Release r = Updater.check(this);
                if (r != null) runOnUiThread(() -> { found = r; if (!isFinishing()) showSetup(); });
            } catch (Exception offline) {
                // the About screen says why when it is asked to check
            }
        }).start();
    }

    // ---- the menu ----

    private void addDrawer() {
        drawer = new FrameLayout(this);
        drawer.setBackgroundColor(0x99000000);
        drawer.setVisibility(View.GONE);
        drawer.setOnClickListener(v -> openDrawer(false));
        panel = Ui.column(this);
        panel.setBackgroundColor(0xFF1E1E1E);
        panel.setClickable(true);
        LinearLayout head = Ui.line(this);
        head.setPadding(px(22), px(26), px(16), px(24));
        head.addView(Ui.icon(this, R.drawable.ic_logo, accent, 38));
        LinearLayout words = Ui.column(this);
        words.setPadding(px(10), 0, 0, 0);
        words.addView(Ui.text(this, "Keylon", 19, Ui.TEXT, 700));
        words.addView(Ui.text(this, "Version " + AboutPage.version(this), 13.5f, Ui.DIM, 500));
        head.addView(words);
        panel.addView(head);
        item("Emoji Styles", R.drawable.ic_smile, EmojiPage.class);
        item("Theme Gallery", R.drawable.ic_themes, ThemesPage.class);
        item("Dictionary", R.drawable.ic_dictionary, DictionaryPage.class);
        item("About App", R.drawable.ic_info, AboutPage.class);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(Math.max(px(232), getResources().getDisplayMetrics().widthPixels * 58 / 100), Ui.MATCH, Gravity.START);
        drawer.addView(panel, p);
        drawer.setOnApplyWindowInsetsListener((v, in) -> { panel.setPadding(0, in.getSystemWindowInsetTop(), 0, in.getSystemWindowInsetBottom()); return in; });
        addContentView(drawer, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    }

    private void item(String name, int icon, Class<? extends Activity> page) {
        LinearLayout row = Ui.line(this);
        row.setPadding(px(22), px(15), px(16), px(15));
        row.addView(Ui.icon(this, icon, 0xFFE8E8E8, 26));
        TextView t = Ui.text(this, name, 16.5f, Ui.TEXT, 600);
        t.setPadding(px(16), 0, 0, 0);
        row.addView(t);
        row.setBackground(Ui.touch(null, 0));
        row.setOnClickListener(v -> { openDrawer(false); startActivity(new Intent(this, page)); });
        panel.addView(row, wide());
    }

    void openDrawer(boolean open) {
        float away = -panel.getLayoutParams().width;
        if (open) {
            drawer.setVisibility(View.VISIBLE);
            drawer.setAlpha(0);
            panel.setTranslationX(away);
        }
        drawer.animate().alpha(open ? 1 : 0).setDuration(200).withEndAction(() -> { if (!open) drawer.setVisibility(View.GONE); });
        panel.animate().translationX(open ? 0 : away).setDuration(220);
    }

    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() {
        if (drawer.getVisibility() == View.VISIBLE) openDrawer(false); else super.onBackPressed();
    }
}
