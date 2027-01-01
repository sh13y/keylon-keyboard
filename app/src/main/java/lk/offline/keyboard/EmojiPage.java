package lk.offline.keyboard;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

/** How the emoji look on the keyboard: like the phone's own, like those of a pack to download, or like those of a font file. */
public class EmojiPage extends Page {
    private static final String FACE = "😍";
    private static final String[] SAMPLES = {"😀", "😂", "😎", "🥺", "😭", "🙏", "👍", "🔥", "❤️", "🎉", "🐘", "🌴", "☕", "🍛", "🏏", "🛺", "💃", "🇱🇰"};
    private static final long MOST = 60_000_000;
    private static final int PICTURE = 44;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<EmojiPacks.Pack, Tile> tiles = new HashMap<>();
    private boolean downloading;

    @Override protected void onCreate(Bundle state) {
        EmojiPacks.tidy(this);
        super.onCreate(state);
    }

    @Override String title() { return "Emoji Styles"; }

    @Override void fill() {
        box.removeAllViews();
        tiles.clear();
        String now = prefs.getString("emojiFont", "");
        EmojiPacks.Pack chosen = EmojiPacks.chosen(this);
        boolean own = !now.isEmpty() && chosen == null;
        LinearLayout[] line = {null};
        add(line, new Tile(face(null), "Default", now.isEmpty() ? "In use" : "This phone", now.isEmpty(), () -> use("")));
        for (EmojiPacks.Pack p : EmojiPacks.ALL) {
            ImageView picture = new ImageView(this);
            picture.setImageResource(p.picture);
            boolean ready = EmojiPacks.ready(this, p);
            Tile t = new Tile(picture, p.name, p == chosen ? "In use" : ready ? "Downloaded" : p.size(), p == chosen, () -> tap(p));
            t.setOnLongClickListener(v -> { about(p); return true; });
            tiles.put(p, t);
            add(line, t);
        }
        boolean kept = Ui.emojiFile(this).exists();
        View picture = kept ? face(Ui.font(Ui.emojiFile(this))) : Ui.icon(this, R.drawable.ic_add, 0xFFBDBDBD, PICTURE);
        add(line, new Tile(picture, "Your font", own ? now : kept ? "Tap to use" : "Choose a file", own, () -> { if (kept && !own) use(prefs.getString("ownFont", "My emoji font")); else choose(); }));
        if (line[0].getChildCount() == 1) line[0].addView(new View(this), Ui.size(0, 1, 1));
        showProgress();

        LinearLayout card = Ui.column(this), row = null;
        card.setBackground(Ui.round(Ui.CARD, px(22)));
        card.setPadding(px(10), px(12), px(10), px(12));
        for (int i = 0; i < SAMPLES.length; i++) {
            if (i % 6 == 0) card.addView(row = Ui.line(this), wide());
            TextView t = emoji(chosen == null ? SAMPLES[i] : EmojiPacks.face(SAMPLES[i]), 30, Ui.emojiFont(this));
            row.addView(t, Ui.size(0, px(54), 1));
        }
        LinearLayout.LayoutParams p = wide();
        p.setMargins(px(SIDE), px(14), px(SIDE), px(10));
        box.addView(card, p);
        note("This is how emoji look on your keyboard. Your friends see the emoji of their own phone.");
        toggle("allEmoji", false, "Enable full emoji set", "Display emojis not supported by your device");
        gap(24);
    }

    private void add(LinearLayout[] line, Tile t) {
        if (line[0] == null || line[0].getChildCount() == 2) {
            line[0] = Ui.line(this);
            line[0].setPadding(px(12), 0, px(12), 0);
            box.addView(line[0], wide());
        }
        line[0].addView(t, Ui.size(0, px(82), 1));
    }

    private TextView emoji(String s, float size, Typeface font) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Ui.TEXT);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, size);
        t.setTypeface(font);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        return t;
    }

    private View face(Typeface font) { return emoji(FACE, 37, font); }

    // ---- packs ----

    private void tap(EmojiPacks.Pack p) {
        if (EmojiPacks.percent(p) >= 0) EmojiPacks.stop(p);
        else if (p == EmojiPacks.chosen(this)) about(p);
        else if (EmojiPacks.ready(this, p)) { EmojiPacks.use(this, p); fill(); }
        else { EmojiPacks.download(this, p); showProgress(); }
    }

    /** Whose emoji these are, and a way to get the space back. */
    private void about(EmojiPacks.Pack p) {
        boolean ready = EmojiPacks.ready(this, p);
        Ui.sheet(this, p.name + " emoji", (b, d) -> {
            TextView t = Ui.text(this, p.about + "\n\nDownloaded from " + Uri.parse(p.url).getHost() + ", " + p.size() + ".", 16, Ui.DIM, 500);
            t.setLineSpacing(0, 1.12f);
            t.setPadding(0, 0, 0, px(18));
            b.addView(t);
            LinearLayout buttons = Ui.line(this);
            if (ready) {
                buttons.addView(Ui.button(this, "Delete download", false, () -> { d.dismiss(); EmojiPacks.delete(this, p); fill(); }), Ui.size(0, Ui.WRAP, 1));
                buttons.addView(new View(this), Ui.size(px(12), 1, 0));
            }
            buttons.addView(Ui.button(this, "OK", true, d::dismiss), Ui.size(0, Ui.WRAP, 1));
            b.addView(buttons, wide());
        });
    }

    /** Looks at the downloads a few times a second, as long as there are any. */
    private void showProgress() {
        handler.removeCallbacks(look);
        for (Map.Entry<EmojiPacks.Pack, Tile> e : tiles.entrySet()) {
            int percent = EmojiPacks.percent(e.getKey());
            if (percent >= 0) e.getValue().progress(percent);
        }
        downloading = EmojiPacks.busy();
        if (downloading) handler.postDelayed(look, 150);
    }

    private final Runnable look = this::look;

    private int waiting;

    private void look() {
        int n = 0;
        for (EmojiPacks.Pack p : EmojiPacks.ALL) if (EmojiPacks.percent(p) >= 0) n++;
        if (n < waiting || n == 0) {                              // one of them has ended
            waiting = n;
            fill();
            String problem = EmojiPacks.problem();
            if (problem != null) say("Not downloaded", problem);
        } else {
            waiting = n;
            showProgress();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (box.getChildCount() > 0 && (downloading || EmojiPacks.busy())) look();
    }

    @Override protected void onPause() {
        handler.removeCallbacks(look);
        super.onPause();
    }

    /** One style: its picture, its name, and how big it is or how far it is. */
    private final class Tile extends LinearLayout {
        private final View picture;
        private final Ring ring;
        private final TextView detail;

        Tile(View picture, String name, String detail, boolean on, Runnable click) {
            super(EmojiPage.this);
            this.picture = picture;
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(px(12), 0, px(4), 0);
            FrameLayout frame = new FrameLayout(getContext());
            frame.addView(picture, new FrameLayout.LayoutParams(px(PICTURE), px(PICTURE), Gravity.CENTER));
            frame.addView(ring = new Ring(getContext(), accent), new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
            addView(frame, Ui.size(px(PICTURE + 8), px(PICTURE + 8), 0));
            LinearLayout words = Ui.column(getContext());
            words.setPadding(px(7), 0, 0, 0);
            TextView title = Ui.text(getContext(), name, 17.5f, on ? accent : Ui.TEXT, 600);
            title.setSingleLine();
            this.detail = Ui.text(getContext(), detail, 14, Ui.DIM, 600);
            this.detail.setSingleLine();
            this.detail.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
            words.addView(title);
            words.addView(this.detail);
            addView(words, Ui.size(0, Ui.WRAP, 1));
            setBackground(Ui.touch(null, px(20)));
            setOnClickListener(v -> click.run());
            setAccessibilityDelegate(Ui.asButton());
        }

        void progress(int percent) {
            picture.setAlpha(0.35f);
            ring.show(percent);
            detail.setText(percent + "%, tap to stop");
        }
    }

    /** The part of a circle that is done. */
    private static final class Ring extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int colour;
        private int percent = -1;

        Ring(Context c, int colour) {
            super(c);
            this.colour = colour;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
        }

        void show(int percent) { this.percent = percent; invalidate(); }

        @Override protected void onDraw(Canvas c) {
            if (percent < 0) return;
            float line = getWidth() * 0.07f, half = line / 2 + 1;
            p.setStrokeWidth(line);
            p.setColor(0xFF3A3A3A);
            c.drawOval(half, half, getWidth() - half, getHeight() - half, p);
            p.setColor(colour);
            c.drawArc(half, half, getWidth() - half, getHeight() - half, -90, Math.max(8, percent * 3.6f), false, p);
        }
    }

    // ---- the user's own font file ----

    private void choose() {
        try {
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 1);
        } catch (ActivityNotFoundException none) {
            say("No file app", "This phone has no app to choose a file with.");
        }
    }

    private void use(String name) {
        prefs.edit().putString("emojiFont", name).putString("ownFont", name.isEmpty() ? prefs.getString("ownFont", "My emoji font") : name).apply();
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
