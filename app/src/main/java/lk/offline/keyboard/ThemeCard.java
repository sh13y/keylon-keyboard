package lk.offline.keyboard;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** A small picture of a theme. The chosen one has a ring and a tick. */
final class ThemeCard extends View {
    private static final ExecutorService painter = Executors.newSingleThreadExecutor();

    final Theme theme;
    private final Theme other;              // the dark half of a theme that follows the phone
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path shape = new Path();
    private final RectF r = new RectF();
    private Bitmap picture;
    private boolean asked;
    boolean chosen;

    ThemeCard(Context c, Theme theme, Theme other) {
        super(c);
        this.theme = theme;
        this.other = other;
        setContentDescription(theme.name + " theme");
        setAccessibilityDelegate(Ui.asButton());
    }

    @Override protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        setMeasuredDimension(width, width * 3 / 4);
    }

    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        float round = Ui.px(getContext(), 20), u = w / 400f;
        r.set(0, 0, w, h);
        shape.rewind();
        shape.addRoundRect(r, round, round, Path.Direction.CW);
        c.save();
        c.clipPath(shape);
        long ms = SystemClock.uptimeMillis();
        float[] rows = {0, h * 0.2f, h * 0.4f, h * 0.6f, h * 0.8f};
        if (theme.picture != null) drawPicture(c, w, h);
        else theme.drawBack(getContext(), c, w, h, rows, ms);
        if (other != null) {
            c.drawColor(0xFFE0E0E0);
            p.setColor(0xFF272727);
            c.drawRect(w / 2f, 0, w, h, p);
        }
        c.restore();
        p.setTypeface(Ui.font(getContext(), 600));
        if (other != null) {                                    // a dark pill with the name over the two halves
            p.setTextSize(52 * u);
            p.setTextAlign(Paint.Align.CENTER);
            float half = p.measureText(theme.name) / 2 + 34 * u;
            p.setColor(0xFF1B1B1B);
            c.drawRoundRect(w / 2f - half, h / 2f - 47 * u, w / 2f + half, h / 2f + 47 * u, 47 * u, 47 * u, p);
            p.setColor(0xFFF0F0F0);
            c.drawText(theme.name, w / 2f, h / 2f + 18 * u, p);
        } else if (theme.group.equals("LED") || theme.group.equals("Special")) {
            p.setTextSize(56 * u);
            p.setTextAlign(Paint.Align.LEFT);
            String[] words = theme.name.split(" ");
            for (int i = 0; i < words.length; i++) {
                float x = 62 * u, y = h / 2f + (i - (words.length - 1) / 2f) * 66 * u + 19 * u;
                if (words[i].equals("RGB")) {
                    int[] rgb = {0xFFFF5A5A, 0xFF4CE06B, 0xFF4FA8FF};
                    for (int k = 0; k < 3; k++) {
                        p.setColor(rgb[k]);
                        c.drawText("RGB", k, k + 1, x, y, p);
                        x += p.measureText("RGB", k, k + 1);
                    }
                } else {
                    p.setColor(theme.rgb ? 0xFFBDBDBD : theme.text);
                    c.drawText(words[i], x, y, p);
                }
            }
        }
        boolean hidden = theme.back[0] == 0xFF000000 && theme.picture == null;       // black on black needs an edge
        if (chosen || hidden) {
            float line = (chosen ? 3 : 1) * getResources().getDisplayMetrics().density;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(line);
            p.setColor(chosen ? Ui.accent(getContext()) : 0xFF303030);
            r.inset(line / 2, line / 2);
            c.drawRoundRect(r, round, round, p);
            p.setStyle(Paint.Style.FILL);
        }
        if (chosen) {
            float d = 34 * u, x = w - 60 * u, y = h - 60 * u;
            p.setColor(Ui.accent(getContext()));
            c.drawCircle(x, y, d, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(9 * u);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(Ui.NIGHT);
            c.drawLine(x - 14 * u, y + 1 * u, x - 4 * u, y + 11 * u, p);
            c.drawLine(x - 4 * u, y + 11 * u, x + 15 * u, y - 10 * u, p);
            p.setStyle(Paint.Style.FILL);
        }
        if (theme.moving() && isShown()) postInvalidateDelayed(66);
    }

    private void drawPicture(Canvas c, int w, int h) {
        if (picture != null) c.drawBitmap(picture, null, r, p);
        else {
            c.drawColor(Ui.CARD);
            boolean none = theme.picture.equals(Theme.PHOTO) && !Pictures.photo(getContext()).exists();
            if (none) {
                android.graphics.drawable.Drawable d = getContext().getDrawable(R.drawable.ic_photo);
                int half = w / 9;
                d.setTint(0xFFD0D0D0);
                d.setBounds(w / 2 - half, h / 2 - half - w / 22, w / 2 + half, h / 2 + half - w / 22);
                d.draw(c);
                p.setColor(0xFFD0D0D0);
                p.setTypeface(Ui.font(getContext(), 600));
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(w * 0.105f);
                c.drawText("Your photo", w / 2f, h * 0.84f, p);
            } else if (!asked) {
                asked = true;
                painter.execute(() -> {
                    Bitmap b = Pictures.make(getContext(), theme.picture, w, h);
                    post(() -> { picture = b; invalidate(); });
                });
            }
        }
    }
}
