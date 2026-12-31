package lk.offline.keyboard;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/** How the emoji look on the keyboard: like the phone's own, or like those of a font file. */
public class EmojiPage extends Page {
    private static final String[] SAMPLES = {"😀", "😂", "😍", "😎", "🥺", "😭", "🙏", "👍", "🔥", "❤️", "🎉", "🐘", "🌴", "☕", "🍛", "🏏", "🛺", "🇱🇰"};
    private static final long MOST = 60_000_000;

    @Override String title() { return "Emoji Styles"; }

    @Override void fill() {
        box.removeAllViews();
        Typeface font = Ui.emojiFont(this);
        LinearLayout card = Ui.column(this), line = null;
        card.setBackground(Ui.round(Ui.CARD, px(22)));
        card.setPadding(px(10), px(12), px(10), px(12));
        for (int i = 0; i < SAMPLES.length; i++) {
            if (i % 6 == 0) card.addView(line = Ui.line(this), wide());
            TextView t = new TextView(this);
            t.setText(SAMPLES[i]);
            t.setTextColor(Ui.TEXT);
            t.setTextSize(32);
            t.setTypeface(font);
            t.setGravity(Gravity.CENTER);
            line.addView(t, Ui.size(0, px(56), 1));
        }
        LinearLayout.LayoutParams p = wide();
        p.setMargins(px(SIDE), px(8), px(SIDE), px(12));
        box.addView(card, p);
        String name = prefs.getString("emojiFont", "");
        row("Default", "The emoji of this phone", font == null ? Ui.icon(this, R.drawable.ic_done, accent, 24) : null, () -> use(""));
        if (font != null) row(name, "From your font file", Ui.icon(this, R.drawable.ic_done, accent, 24), null);
        row("Choose a font file", "Any emoji font you have, .ttf or .otf", null, () -> {
            try {
                startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 1);
            } catch (ActivityNotFoundException none) {
                say("No file app", "This phone has no app to choose a file with.");
            }
        });
        divider();
        toggle("allEmoji", false, "Enable full emoji set", "Display emojis not supported by your device");
        note("The style changes how emoji look on your keyboard. Your friends see the emoji of their own phone.");
    }

    private void use(String name) {
        prefs.edit().putString("emojiFont", name).apply();
        fill();
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        new Thread(() -> {
            String problem = null;
            File copy = new File(getFilesDir(), "emoji.new");
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (in == null) throw new IOException();
                Files.copy(in, copy.toPath(), StandardCopyOption.REPLACE_EXISTING);
                if (copy.length() > MOST) problem = "This file is too big for a font.";
                else if (!hasEmoji(copy)) problem = "This file has no emoji of its own.";
                else Files.move(copy.toPath(), Ui.emojiFile(this).toPath(), StandardCopyOption.REPLACE_EXISTING);      // the old file may be in use: replace, never overwrite
            } catch (IOException | RuntimeException e) {
                problem = "This file is not a font that Android can read.";
            }
            copy.delete();
            String shown = problem, name = name(uri);
            runOnUiThread(() -> {
                if (isFinishing()) return;
                if (shown == null) use(name); else say("Not changed", shown);
            });
        }).start();
    }

    /** A font without emoji draws the phone's own instead, so the two pictures are the same. */
    private static boolean hasEmoji(File font) {
        Typeface t = Typeface.createFromFile(font);
        return !picture(t).sameAs(picture(null));
    }

    private static Bitmap picture(Typeface t) {
        Bitmap b = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(64);
        p.setTypeface(t);
        new Canvas(b).drawText("😀", 8, 72, p);
        return b;
    }

    private String name(Uri uri) {
        try (Cursor c = getContentResolver().query(uri, new String[] {OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst() && c.getString(0) != null) return c.getString(0);
        } catch (RuntimeException unknown) {
            // the place does not tell names
        }
        return "My emoji font";
    }

    private void say(String title, String text) {
        Ui.sheet(this, title, (b, d) -> {
            TextView t = Ui.text(this, text, 16, Ui.DIM, 500);
            t.setPadding(0, 0, 0, px(18));
            b.addView(t);
            b.addView(Ui.button(this, "OK", true, d::dismiss));
        });
    }
}
