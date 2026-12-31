package lk.offline.keyboard;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import java.io.File;
import java.util.Random;

/** Wallpapers for the keyboard, painted by code so they weigh nothing, and the user's own photo. */
final class Pictures {
    private Pictures() {}

    static final String[] NAMES = {"Tea hills", "Sigiriya", "Palm beach", "Deep sea", "Network", "Meteors", "Neon cells", "Blue smoke", "Stardust"};

    // the one behind the keyboard is kept; small ones in the theme gallery are kept by their cards
    private static Bitmap last;
    private static String lastKey;

    static File photo(Context c) { return new File(c.getFilesDir(), "photo.jpg"); }

    /** The picture in this size, or null if there is no photo yet. */
    static synchronized Bitmap get(Context c, String name, int w, int h) {
        if (w <= 0 || h <= 0) return null;
        String key = name + w + "x" + h + (name.equals(Theme.PHOTO) ? photo(c).lastModified() : "");
        if (!key.equals(lastKey) || last == null) {
            last = make(c, name, w, h);
            lastKey = key;
        }
        return last;
    }

    static Bitmap make(Context c, String name, int w, int h) {
        Bitmap source = null;
        if (name.equals(Theme.PHOTO)) {
            source = BitmapFactory.decodeFile(photo(c).getPath());
            if (source == null) return null;
        }
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(b);
        if (source != null) {
            float scale = Math.max((float) w / source.getWidth(), (float) h / source.getHeight());
            float left = (w - source.getWidth() * scale) / 2, top = (h - source.getHeight() * scale) / 2;
            canvas.drawBitmap(source, null, new RectF(left, top, left + source.getWidth() * scale, top + source.getHeight() * scale),
                    new Paint(Paint.FILTER_BITMAP_FLAG));
            source.recycle();
        } else {
            new Painter(canvas, w, h).paint(name);
        }
        return b;
    }

    /** Works in parts of the width and height, so the same drawing fits a keyboard and a small card. */
    private static final class Painter {
        final Canvas c;
        final float w, h, s;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        final Random random = new Random(7);

        Painter(Canvas c, int w, int h) { this.c = c; this.w = w; this.h = h; s = Math.max(w, h * 1.4f); }

        float any(float from, float to) { return from + random.nextFloat() * (to - from); }

        void sky(int... colours) {
            p.setShader(new LinearGradient(0, 0, 0, h, colours, null, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);
        }

        void light(float x, float y, float r, int colour) {
            p.setShader(new RadialGradient(x, y, r, colour, colour & 0xFFFFFF, Shader.TileMode.CLAMP));
            c.drawCircle(x, y, r, p);
            p.setShader(null);
        }

        void dots(int n, float top, float bottom, float small, float big, int colour) {
            for (int i = 0; i < n; i++) {
                p.setColor(Theme.alpha(colour, (int) any(40, 235)));
                c.drawCircle(any(0, w), any(top, bottom) * h, any(small, big) * s, p);
            }
        }

        void paint(String name) {
            switch (name) {
                case "Tea hills": teaHills(); break;
                case "Sigiriya": sigiriya(); break;
                case "Palm beach": palmBeach(); break;
                case "Deep sea": deepSea(); break;
                case "Network": network(); break;
                case "Meteors": meteors(); break;
                case "Neon cells": cells(); break;
                case "Blue smoke": smoke(); break;
                default: sky(0xFF050000, 0xFF120003, 0xFF6E0410); dots(420, 0, 1, 0.0006f, 0.0022f, 0xFFFF5A4D);
            }
        }

        /** A ridge: the sum of three waves. */
        float ridge(float x, float base, float height, int seed) {
            double t = x / w * Math.PI * 2;
            return h * (float) (base - height * (0.5 * Math.sin(t * 0.8 + seed * 1.7) + 0.3 * Math.sin(t * 1.7 + seed * 2.9) + 0.12 * Math.sin(t * 3.4 + seed)));
        }

        void hill(float base, float height, int seed, int colour, float shift) {
            Path path = new Path();
            path.moveTo(0, h);
            for (int i = 0; i <= 60; i++) path.lineTo(w * i / 60, ridge(w * i / 60, base, height, seed) + shift);
            path.lineTo(w, h);
            path.close();
            p.setColor(colour);
            c.drawPath(path, p);
        }

        void teaHills() {
            sky(0xFF2D4F6B, 0xFFF2AC6C, 0xFFBFD8A8, 0xFF7FB58A);
            light(w * 0.72f, h * 0.2f, s * 0.3f, 0xCCFFF4D0);
            p.setColor(0xFFFFF7DD);
            c.drawCircle(w * 0.72f, h * 0.2f, s * 0.045f, p);
            int[] greens = {0xFF9CC79C, 0xFF6FAE7C, 0xFF45915C, 0xFF2A7345, 0xFF17532F};
            for (int k = 0; k < greens.length; k++) {
                float base = 0.34f + k * 0.15f;
                hill(base, 0.1f, k + 1, greens[k], 0);
                if (k < 2) continue;
                p.setStyle(Paint.Style.STROKE);                  // the rows of tea bushes follow the hill
                p.setStrokeWidth(s * 0.0035f);
                p.setColor(Theme.blend(greens[k], 0xFF0A2E18, 0.28f));
                for (int row = 1; row < 7; row++) {
                    Path path = new Path();
                    for (int i = 0; i <= 60; i++) {
                        float x = w * i / 60, y = ridge(x, base, 0.1f * (1 - row * 0.08f), k + 1) + row * h * 0.03f;
                        if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
                    }
                    c.drawPath(path, p);
                }
                p.setStyle(Paint.Style.FILL);
            }
        }

        void sigiriya() {
            sky(0xFF1B1440, 0xFF5B2A6E, 0xFFC2506A, 0xFFFFA45C);
            dots(60, 0, 0.35f, 0.0006f, 0.0018f, 0xFFFFFFFF);
            light(w * 0.24f, h * 0.62f, s * 0.42f, 0x99FFD28A);
            p.setColor(0xFFFFE2A6);
            c.drawCircle(w * 0.24f, h * 0.6f, s * 0.05f, p);
            hill(0.8f, 0.05f, 2, 0xFF6D2F5C, 0);
            float[] rock = {0.44f,1, 0.47f,0.72f, 0.485f,0.5f, 0.5f,0.36f, 0.53f,0.315f, 0.6f,0.3f, 0.66f,0.285f, 0.72f,0.295f, 0.76f,0.32f,
                0.785f,0.4f, 0.79f,0.52f, 0.81f,0.66f, 0.85f,0.8f, 0.88f,1};
            Path path = new Path();
            path.moveTo(rock[0] * w, rock[1] * h);
            for (int i = 2; i < rock.length; i += 2) path.lineTo(rock[i] * w, rock[i + 1] * h);
            path.close();
            p.setShader(new LinearGradient(0.44f * w, 0, 0.86f * w, 0, 0xFF7A3550, 0xFF24122E, Shader.TileMode.CLAMP));
            c.drawPath(path, p);
            p.setShader(null);
            for (int k = 0; k < 2; k++) {                        // jungle
                p.setColor(k == 0 ? 0xFF2A1236 : 0xFF150A1E);
                for (float x = -0.02f; x < 1.03f; x += 0.02f)
                    c.drawCircle(x * w, h * (0.9f + 0.09f * k + any(-0.03f, 0.03f)), s * any(0.022f, 0.04f), p);
                c.drawRect(0, h * (0.92f + 0.07f * k), w, h, p);
            }
        }

        void palmBeach() {
            sky(0xFF2B2A5E, 0xFF9B3E73, 0xFFF2705B, 0xFFFFC56B);
            float sea = 0.62f * h, x = 0.62f * w;
            light(x, sea, s * 0.4f, 0xAAFFE0A0);
            p.setColor(0xFFFFEDBE);
            c.drawArc(new RectF(x - s * 0.08f, sea - s * 0.08f, x + s * 0.08f, sea + s * 0.08f), 180, 180, true, p);
            p.setShader(new LinearGradient(0, sea, 0, h, 0xFFB5486A, 0xFF1C1B45, Shader.TileMode.CLAMP));
            c.drawRect(0, sea, w, h, p);
            p.setShader(null);
            for (int i = 0; i < 26; i++) {                       // the sun on the water
                float y = sea + (h - sea) * i / 26, half = s * any(0.015f, 0.09f) * (1 - i / 40f);
                p.setColor(Theme.alpha(0xFFFFE3A3, 150 - i * 5));
                c.drawRoundRect(new RectF(x - half, y, x + half, y + h * 0.007f), h, h, p);
            }
            palm(0.13f * w, 1.02f * h, 0.24f * w, 0.24f * h);
            palm(0.03f * w, 1.02f * h, 0.07f * w, 0.44f * h);
        }

        void palm(float x0, float y0, float x1, float y1) {
            p.setColor(0xFF120D26);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(s * 0.011f);
            Path trunk = new Path();
            trunk.moveTo(x0, y0);
            trunk.quadTo(x0 + (x1 - x0) * 0.1f, (y0 + y1) / 2, x1, y1);
            c.drawPath(trunk, p);
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 9; i++) {
                double a = Math.PI * (-1.12 + i * 0.155);
                float dx = (float) Math.cos(a) * s * 0.13f, dy = (float) Math.sin(a) * s * 0.075f;
                Path leaf = new Path();
                leaf.moveTo(x1, y1);
                leaf.quadTo(x1 + dx * 0.6f, y1 + dy * 1.6f - s * 0.012f, x1 + dx, y1 + dy + s * 0.05f);
                leaf.quadTo(x1 + dx * 0.55f, y1 + dy * 1.1f + s * 0.014f, x1, y1);
                c.drawPath(leaf, p);
            }
            for (int i = 0; i < 3; i++) c.drawCircle(x1 + (i - 1) * s * 0.011f, y1 + s * 0.012f, s * 0.008f, p);
        }

        void deepSea() {
            sky(0xFF27B0D8, 0xFF0A5DA8, 0xFF052C72, 0xFF020C36, 0xFF010518);
            p.setMaskFilter(new BlurMaskFilter(Math.max(1, s * 0.012f), BlurMaskFilter.Blur.NORMAL));
            for (int i = 0; i < 11; i++) {
                float x = w * (0.18f + i * 0.055f), spread = (i - 5) * w * 0.075f, half = w * any(0.006f, 0.022f), deep = h * any(0.55f, 0.95f);
                Path ray = new Path();
                ray.moveTo(x - half, -h * 0.05f);
                ray.lineTo(x + half, -h * 0.05f);
                ray.lineTo(x + spread + half * 3.5f, deep);
                ray.lineTo(x + spread - half * 3.5f, deep);
                ray.close();
                p.setShader(new LinearGradient(0, 0, 0, deep, 0x55D8FBFF, 0x00D8FBFF, Shader.TileMode.CLAMP));
                c.drawPath(ray, p);
            }
            p.setShader(null);
            p.setMaskFilter(null);
            dots(70, 0.1f, 1, 0.0007f, 0.003f, 0xFFA9E8FF);
        }

        void network() {
            sky(0xFF050102, 0xFF0A0203);
            light(w * 0.5f, h * 0.48f, s * 0.4f, 0x66B0101C);
            int n = 90;
            float[] x = new float[n], y = new float[n];
            for (int i = 0; i < n; i++) {
                x[i] = w * (0.5f + (float) random.nextGaussian() * 0.24f);
                y[i] = h * (0.5f + (float) random.nextGaussian() * 0.27f);
            }
            p.setStrokeWidth(Math.max(1, s * 0.0013f));
            float reach = s * 0.105f;
            for (int i = 0; i < n; i++) {
                for (int k = 0; k < i; k++) {
                    float d = (float) Math.hypot(x[i] - x[k], y[i] - y[k]);
                    if (d > reach) continue;
                    p.setColor(Theme.alpha(0xFFFF3B3B, (int) (190 * (1 - d / reach))));
                    c.drawLine(x[i], y[i], x[k], y[k], p);
                }
                light(x[i], y[i], s * 0.009f, 0xAAFF4040);
                p.setColor(0xFFFF9A8A);
                c.drawCircle(x[i], y[i], s * any(0.0012f, 0.003f), p);
            }
        }

        void meteors() {
            sky(0xFF01020A, 0xFF040A24, 0xFF081440);
            dots(90, 0, 1, 0.0005f, 0.0013f, 0xFFBFD0FF);
            p.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 0; i < 30; i++) {
                float x = any(0, 1.1f) * w, y = any(0, 1) * h, length = s * any(0.05f, 0.15f), dx = length * 0.62f, dy = length * 0.78f;
                p.setStrokeWidth(s * any(0.0012f, 0.0034f));
                p.setShader(new LinearGradient(x - dx, y - dy, x, y, 0x003A5BFF, 0xFF9DB6FF, Shader.TileMode.CLAMP));
                c.drawLine(x - dx, y - dy, x, y, p);
                p.setShader(null);
                light(x, y, s * 0.008f, 0xCCDDE6FF);
            }
        }

        /** Fills a small picture with a colour for each point and stretches it: soft, and quick to make. */
        void soft(int columns, int rows, Shade shade) {
            int[] pixels = new int[columns * rows];
            for (int y = 0; y < rows; y++)
                for (int x = 0; x < columns; x++) pixels[y * columns + x] = shade.at((x + 0.5f) / columns, (y + 0.5f) / rows);
            Bitmap b = Bitmap.createBitmap(pixels, columns, rows, Bitmap.Config.ARGB_8888);
            c.drawBitmap(b, null, new RectF(0, 0, w, h), new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG));
        }

        interface Shade { int at(float x, float y); }

        void cells() {
            float[] cx = new float[26], cy = new float[26];
            for (int i = 0; i < cx.length; i++) { cx[i] = any(-0.05f, 1.05f) * 1.5f; cy[i] = any(-0.05f, 1.05f); }
            soft(300, 200, (x, y) -> {
                float a = 9, b = 9;                                // the two nearest centres: walls are where they are equally far
                for (int i = 0; i < cx.length; i++) {
                    float d = (float) Math.hypot(cx[i] - x * 1.5f, cy[i] - y);
                    if (d < a) { b = a; a = d; } else if (d < b) b = d;
                }
                double wall = Math.exp(-(b - a) * 26) + 0.10 * Math.exp(-(b - a) * 5);
                double r = 0.5 + 0.5 * Math.sin(x * 5 + 0.4), g = 0.5 + 0.5 * Math.sin(x * 4 - y * 3 + 2.4), bl = 0.5 + 0.5 * Math.sin(y * 4 - x * 3 + 4);
                return 0xFF000000 | shade(wall * (0.25 + r)) << 16 | shade(wall * (0.15 + g)) << 8 | shade(wall * (0.35 + bl));
            });
        }

        int shade(double v) { return (int) (255 * Math.max(0, Math.min(1, v))); }

        void smoke() {
            soft(320, 210, (x, y) -> {
                float warp = noise(x * 4, y * 3, 5) * 1.6f;
                float n = noise(x * 5 + warp, y * 4 - warp, 11) * 0.6f + noise(x * 11 + warp * 2, y * 9, 23) * 0.3f + noise(x * 24, y * 20 + warp, 31) * 0.15f;
                float band = (float) Math.exp(-Math.pow((y - 0.55 - 0.18 * Math.sin(x * 5)) * 2.6, 2));
                double v = Math.max(0, (n - 0.36) * 2.4) * band;
                return 0xFF000000 | shade(v * v * 0.9 + v * 0.18 * x) << 16 | shade(v * 0.62) << 8 | shade(0.05 + v * 1.25);
            });
        }

        float noise(float x, float y, int seed) {
            int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
            float fx = x - ix, fy = y - iy;
            fx = fx * fx * (3 - 2 * fx);
            fy = fy * fy * (3 - 2 * fy);
            float a = hash(ix, iy, seed) * (1 - fx) + hash(ix + 1, iy, seed) * fx, b = hash(ix, iy + 1, seed) * (1 - fx) + hash(ix + 1, iy + 1, seed) * fx;
            return a * (1 - fy) + b * fy;
        }

        float hash(int x, int y, int seed) {
            int n = x * 374761393 + y * 668265263 + seed * 1274126177;
            n = (n ^ n >> 13) * 1274126177;
            return ((n ^ n >> 16) & 0xFFFF) / 65535f;
        }
    }
}
