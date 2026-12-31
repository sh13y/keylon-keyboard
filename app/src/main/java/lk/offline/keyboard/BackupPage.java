package lk.offline.keyboard;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.text.format.DateFormat;
import android.widget.Switch;

import org.json.JSONException;

import java.io.IOException;
import java.util.Date;

/** Saves everything to one file in a place you choose, such as Google Drive, and reads it back. */
public class BackupPage extends Page {
    private static final int CREATE = 1, OPEN = 2;
    private boolean automatic;                                   // the file is being chosen because automatic backup was switched on

    @Override String title() { return "Backup"; }

    @Override void fill() {
        box.removeAllViews();
        String file = prefs.getString("backupFile", null), name = prefs.getString("backupName", "");
        long last = prefs.getLong("backupTime", 0);
        Switch s = newSwitch(file != null && prefs.getBoolean("backupAuto", false));
        s.setContentDescription("Automatic backup");
        s.setOnCheckedChangeListener((v, on) -> {
            if (on && file == null) { automatic = true; s.setChecked(false); create(); return; }
            prefs.edit().putBoolean("backupAuto", on).apply();
        });
        row("Automatic backup", "Dictionary, shortcuts, pinned clips, settings & theme, once a day", s, s::toggle);
        divider();
        row("Backup place", file == null ? "Not chosen yet. Google Drive works too" : name, null, this::create);
        row("Backup now", last == 0 ? "Start a new backup" : "Last backup: " + DateFormat.getMediumDateFormat(this).format(new Date(last)) + ", " + DateFormat.getTimeFormat(this).format(new Date(last)), null,
                () -> { if (file == null) create(); else save(Uri.parse(file)); });
        row("Restore previous backup", "Choose a backup file", null, () -> open(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), OPEN));
        divider();
        note("The file goes only to the place you choose. Keylon does not send it anywhere itself. The clipboard history and your photo are not in it.");
    }

    private void create() {
        String day = DateFormat.format("yyyy-MM-dd", new Date()).toString();
        open(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE, "keylon-backup-" + day + ".json"), CREATE);
    }

    private void open(Intent i, int request) {
        try {
            startActivityForResult(i, request);
        } catch (ActivityNotFoundException none) {
            say("No file app", "This phone has no app to choose a file with.");
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) { automatic = false; return; }
        Uri uri = data.getData();
        if (request == OPEN) { restore(uri); return; }
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } catch (SecurityException once) {
            automatic = false;                                   // this place can only be written now, not every day
        }
        prefs.edit().putString("backupFile", uri.toString()).putString("backupName", name(uri)).putBoolean("backupAuto", automatic || prefs.getBoolean("backupAuto", false)).apply();
        automatic = false;
        save(uri);
    }

    private String name(Uri uri) {
        try (Cursor c = getContentResolver().query(uri, new String[] {OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst() && c.getString(0) != null) return c.getString(0);
        } catch (RuntimeException unknown) {
            // the place does not tell names
        }
        return "keylon-backup.json";
    }

    private void save(Uri uri) {
        String backup;
        try { backup = Backup.write(this); } catch (JSONException impossible) { return; }
        new Thread(() -> {
            String problem = null;
            try {
                Backup.save(this, uri, backup);
            } catch (IOException | RuntimeException e) {
                problem = e.getMessage() == null ? "The file can not be written." : e.getMessage();
            }
            String shown = problem;
            runOnUiThread(() -> {
                if (isFinishing()) return;
                fill();
                if (shown == null) say("Backup saved", name(uri));
                else say("Not saved", shown + "\nChoose the place again under “Backup place”.");
            });
        }).start();
    }

    private void restore(Uri uri) {
        Ui.ask(this, "Restore this backup?", "It replaces the settings, theme, shortcuts, words and pinned clips on this phone.", "Restore", () -> new Thread(() -> {
            String text = null;
            try { text = Backup.load(this, uri); } catch (IOException | RuntimeException unreadable) { /* told below */ }
            String backup = text;
            runOnUiThread(() -> { if (!isFinishing()) apply(backup); });
        }).start());
    }

    private void apply(String backup) {
        if (backup == null) { say("Not restored", "The file can not be read. Nothing was changed."); return; }
        try {
            Backup.read(this, backup);
        } catch (JSONException other) {
            say("Not restored", "This file is not a Keylon backup. Nothing was changed.");
            return;
        }
        accent = Theme.current(this).accent;
        fill();
        say("Backup restored", "Everything is back.");
    }

    private void say(String title, String text) {
        Ui.sheet(this, title, (b, d) -> {
            android.widget.TextView t = Ui.text(this, text, 16, Ui.DIM, 500);
            t.setPadding(0, 0, 0, px(18));
            b.addView(t);
            b.addView(Ui.button(this, "OK", true, d::dismiss));
        });
    }
}
