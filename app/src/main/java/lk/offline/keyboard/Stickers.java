package lk.offline.keyboard;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.SparseArray;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/** Word stickers, drawn on the phone: ready-made greetings, or whatever you have just typed. */
final class Stickers {
    private Stickers() {}

    static final int SIZE = 512;
    private static final String[][] ALL = {
        {"ආයුබෝවන්", "🙏"}, {"සුබ උදෑසනක්", "🌅"}, {"සුබ රාත්‍රියක්", "🌙"}, {"සුබ උපන්දිනයක්", "🎂"}, {"බොහොම ස්තූතියි", "💐"},
        {"ජයවේවා!", "🏆"}, {"හරි හරි", "👍"}, {"මරු!", "🔥"}, {"අනේ…", "🥺"}, {"එළම තමයි", "😎"}, {"කොහොමද?", "👋"}, {"ආදරෙයි", "❤️"},
        {"හිනා ගියා", "🤣"}, {"තේ එකක් බොමුද?", "☕"}, {"බුදු සරණයි", "🪷"}, {"දෙවි පිහිටයි", "🕊️"}, {"සුබ අලුත් අවුරුද්දක්", "🪔"},
        {"ලංකාවට ජය!", "🇱🇰"}, {"Good luck!", "🍀"}, {"Thank you!", "💛"}, {"On my way", "🛺"}
    };
    private static final int[] COLOURS = {0xFFE8455A, 0xFFF28C1E, 0xFF5B5BD6, 0xFFD6409F, 0xFF12A594, 0xFFC99700, 0xFF2B8A3E, 0xFFE5484D, 0xFF3E8BD9};

    private static final SparseArray<Bitmap> small = new SparseArray<>();

    static int count() { return ALL.length; }

    /** Draws a small one into its place on the sticker page. */
    static void draw(Canvas c, int i, RectF r) {
        int size = (int) Math.min(r.width(), r.height());
        if (size <= 0) return;
        Bitmap b = small.get(i);
        if (b == null || b.getWidth() != size) {
            b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            paint(new Canvas(b), size, ALL[i][0], ALL[i][1], COLOURS[i % COLOURS.length]);
            small.put(i, b);
        }
        c.drawBitmap(b, r.centerX() - size / 2f, r.centerY() - size / 2f, null);
    }

    static void free() { small.clear(); }

    private static void paint(Canvas c, int size, String words, String emoji, int colour) {
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        float top = emoji == null ? 0.06f * size : 0.4f * size, room = size * 0.94f - top;
        StaticLayout text;
        float letter = size * (emoji == null ? 0.3f : 0.24f);
        do {                                                       // as big as fits
            p.setTextSize(letter);
            text = StaticLayout.Builder.obtain(words, 0, words.length(), p, (int) (size * 0.9f)).setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setIncludePad(false).setLineSpacing(0, 0.96f).build();
            letter *= 0.92f;
        } while (letter > size * 0.05f && (text.getHeight() > room || widest(words, p) > size * 0.88f));
        c.save();
        c.rotate(-4, size / 2f, size / 2f);
        if (emoji != null) {
            TextPaint e = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            e.setTextAlign(Paint.Align.CENTER);
            e.setTextSize(size * 0.32f);
            c.drawText(emoji, size / 2f, size * 0.36f, e);
        }
        c.translate(size * 0.05f, top + (room - text.getHeight()) / 2);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(size * 0.06f);
        p.setColor(0xFFFFFFFF);
        p.setShadowLayer(size * 0.012f, 0, size * 0.008f, 0x66000000);
        text.draw(c);
        p.clearShadowLayer();
        p.setStyle(Paint.Style.FILL);
        p.setColor(colour);
        text.draw(c);
        c.restore();
    }

    private static float widest(String words, Paint p) {
        float most = 0;
        for (String w : words.split("\\s+")) most = Math.max(most, p.measureText(w));
        return most;
    }

    static File folder(Context c) { return new File(c.getCacheDir(), "stickers"); }

    /** Saves a sticker as a picture another app may read. @param own the user's own words when number is -1 */
    static Uri make(Context c, int number, String own) {
        Bitmap b = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        if (number >= 0) paint(new Canvas(b), SIZE, ALL[number][0], ALL[number][1], COLOURS[number % COLOURS.length]);
        else paint(new Canvas(b), SIZE, own, null, COLOURS[Math.abs(own.hashCode() % COLOURS.length)]);
        File folder = folder(c);
        folder.mkdirs();
        File[] old = folder.listFiles();
        long now = System.currentTimeMillis();
        if (old != null) for (File f : old) if (now - f.lastModified() > 60L * 60 * 1000) f.delete();
        File file = new File(folder, now + ".png");
        try (OutputStream out = new FileOutputStream(file)) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (IOException full) {
            return null;
        }
        return Uri.parse("content://" + StickerProvider.AUTHORITY + "/" + file.getName());
    }
}
