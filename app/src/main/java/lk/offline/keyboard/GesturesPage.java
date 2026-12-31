package lk.offline.keyboard;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Switch;

import java.util.HashSet;
import java.util.Set;

/** Shows what sliding on the keys does. Every gesture has its own switch. */
public class GesturesPage extends Page {
    // {name, English, Sinhala}
    private static final String[][] ALL = {
        {"language", "Change language", "භාෂාව මාරු කිරීමට space key එක මත slide කරන්න"},
        {"cursor", "Move the cursor", "Cursor එක move කිරීමට space key එක long press කර slide කරන්න"},
        {"deleteWord", "Delete a word", "Cursor එකට කලින් තිබෙන වචනය මැකීමට swipe left කරන්න"},
        {"paste", "Paste", "අන්තිමට copy කළ text එක paste කිරීමට swipe right කරන්න"},
        {"restore", "Bring back", "Delete කළ වචන ආපසු ගැනීමට (Undo) swipe down කරන්න"},
        {"second", "Second letter", "Key එකක secondary key එක type කිරීමට ඒ මත slide up කරන්න"},
        {"deleteAll", "Delete everything", "සියලුම text එකවර මැකීමට backspace key එක මත slide up කරන්න"},
        {"voice", "Voice typing", "Voice type කිරීමට space key එක මත slide up කරන්න"},
        {"caps", "Caps lock", "Caps lock කිරීමට shift key එක මත slide up කරන්න"}
    };

    @Override String title() { return "Gestures"; }

    @Override void fill() {
        int w = Math.min(px(200), getResources().getDisplayMetrics().widthPixels * 45 / 100);
        Bitmap keys = keyboard(w);
        for (int i = 0; i < ALL.length; i++) {
            String[] g = ALL[i];
            if (i > 0) divider(); else gap(8);
            LinearLayout row = Ui.line(this), words = Ui.column(this);
            row.setPadding(px(SIDE), px(4), px(SIDE), px(4));
            row.addView(new Picture(this, g[0], keys), Ui.size(w, keys.getHeight(), 0));
            words.setPadding(px(18), 0, 0, 0);
            LinearLayout head = Ui.line(this);
            Switch s = newSwitch(!off().contains(g[0]));
            s.setContentDescription(g[1]);
            s.setOnCheckedChangeListener((v, on) -> {
                Set<String> off = new HashSet<>(off());
                if (on) off.remove(g[0]); else off.add(g[0]);
                prefs.edit().putStringSet("gesturesOff", off).apply();
            });
            words.addView(Ui.text(this, g[1], 17, Ui.TEXT, 600));
            android.widget.TextView t = Ui.text(this, g[2], 14.5f, 0xFFB8B8B8, 500);
            t.setPadding(0, px(3), 0, px(7));
            words.addView(t);
            LinearLayout.LayoutParams p = Ui.size(Ui.WRAP, Ui.WRAP, 0);
            p.gravity = Gravity.START;
            words.addView(s, p);
            row.addView(words, Ui.size(0, Ui.WRAP, 1));
            box.addView(row, wide());
        }
        gap(28);
    }

    private Set<String> off() { return prefs.getStringSet("gesturesOff", new HashSet<>()); }

    /** The light keyboard, small. */
    private Bitmap keyboard(int w) {
        KeyboardView v = new KeyboardView(this, null);
        v.show(Theme.byId(this, "light"), Layouts.SINGLISH);
        v.measure(View.MeasureSpec.makeMeasureSpec(w * 2, View.MeasureSpec.EXACTLY), 0);
        v.layout(0, 0, w * 2, v.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(w, v.getMeasuredHeight() / 2, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.scale(0.5f, 0.5f);
        v.draw(c);
        return b;
    }

    private static final class Picture extends View {
        private final String gesture;
        private final Bitmap keys;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Path shape = new Path();

        Picture(Context c, String gesture, Bitmap keys) {
            super(c);
            this.gesture = gesture;
            this.keys = keys;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), round = Ui.px(getContext(), 16);
            shape.rewind();
            shape.addRoundRect(0, 0, w, h, round, round, Path.Direction.CW);
            c.save();
            c.clipPath(shape);
            c.drawBitmap(keys, 0, 0, p);
            if (gesture.equals("cursor")) {
                p.setColor(0xFFD5D8DD);
                c.drawRect(0, h * 0.19f, w, h, p);
                int[] shade = {0xFF8A8A8A, 0xFF5E5E5E, 0xFF333333};
                for (int i = 0; i < 3; i++) {
                    p.setColor(shade[i]);
                    c.drawCircle(w * 0.6f, h * 0.65f, w * (0.155f - i * 0.022f), p);
                }
            } else {
                float k = w;
                switch (gesture) {
                    case "language": arrow(c, 0.5f * w, 0.88f * h, 0.27f * w, 0.88f * h, k); arrow(c, 0.58f * w, 0.88f * h, 0.83f * w, 0.88f * h, k); break;
                    case "deleteWord": arrow(c, 0.66f * w, 0.5f * h, 0.32f * w, 0.5f * h, k); break;
                    case "paste": arrow(c, 0.34f * w, 0.5f * h, 0.68f * w, 0.5f * h, k); break;
                    case "restore": arrow(c, 0.5f * w, 0.24f * h, 0.5f * w, 0.76f * h, k); break;
                    case "second": arrow(c, 0.45f * w, 0.52f * h, 0.45f * w, 0.17f * h, k); break;
                    case "deleteAll": arrow(c, 0.925f * w, 0.72f * h, 0.925f * w, 0.36f * h, k); break;
                    case "voice": arrow(c, 0.55f * w, 0.9f * h, 0.55f * w, 0.54f * h, k); break;
                    default: arrow(c, 0.075f * w, 0.72f * h, 0.075f * w, 0.36f * h, k);
                }
            }
            c.restore();
        }

        /** A thick arrow that fades in from its tail. */
        private void arrow(Canvas c, float x0, float y0, float x1, float y1, float w) {
            float length = (float) Math.hypot(x1 - x0, y1 - y0), half = w * 0.045f, wide = w * 0.105f, tip = w * 0.105f;
            c.save();
            c.translate(x0, y0);
            c.rotate((float) Math.toDegrees(Math.atan2(y1 - y0, x1 - x0)));
            Path a = new Path();
            a.moveTo(0, -half);
            a.lineTo(length - tip, -half);
            a.lineTo(length - tip, -wide);
            a.lineTo(length, 0);
            a.lineTo(length - tip, wide);
            a.lineTo(length - tip, half);
            a.lineTo(0, half);
            a.close();
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeWidth(w * 0.018f);
            p.setStyle(Paint.Style.FILL_AND_STROKE);
            p.setColor(0xFF000000);
            p.setShader(new LinearGradient(0, 0, length, 0, new int[] {0x00101010, 0xAA101010, 0xFF101010}, null, Shader.TileMode.CLAMP));
            c.drawPath(a, p);
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            c.restore();
        }
    }
}
