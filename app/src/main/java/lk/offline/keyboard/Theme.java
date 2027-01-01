package lk.offline.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.ArrayList;
import java.util.List;

/** A look for the keyboard. Every theme is drawn by code: no image files, nothing to download. */
final class Theme {
    /** RAISED has an edge below the key, FLAT is see-through, STROKE is an outline, GLOW shines, NONE is only a letter. */
    enum Keys { RAISED, FLAT, STROKE, GLOW, NONE }

    static final String PHOTO = "photo";
    static final int GOLD = 0xFFFFB627, CYAN = 0xFF00EEFF;

    final String id, name, group;
    int[] back = {0xFF000000};       // background, top to bottom
    int[] back2;                     // moving gradients fade between back and back2
    boolean bands;                   // back holds one plain colour for each row
    boolean rgb;                     // colours run along the keys
    String picture;                  // a drawing in Pictures, or PHOTO
    int dim;                         // how much darker the photo is made, 0-100
    Keys keys = Keys.FLAT;
    int top, bottom, edge, down;     // key: colour at the top and bottom, the edge below it, while pressed
    int special;                     // key colour of shift, delete ...; 0 = no shape
    int text, accent;
    float radius = 34;               // in 1/1440 of the keyboard's width

    private Theme(String id, String name, String group) { this.id = id; this.name = name; this.group = group; }

    // ---- the list ----

    static final String[] GROUPS = {"Special", "LED", "Gradient rows", "Gradient", "Colours", "Pastel rows", "Pastel", "Pictures", "Moving gradient"};

    private static final Object[][] ROWS = {
        {"Lagoon", 0xFF008B8B, 0xFF004B4B}, {"Raspberry", 0xFFFF0066, 0xFF85003A}, {"Olive", 0xFF5A8400, 0xFF2C4200},
        {"Violet", 0xFF7B2FF7, 0xFF35106F}, {"Ocean", 0xFF0077C8, 0xFF003358}, {"Ember", 0xFFF06000, 0xFF7A2E00},
        {"Tea", 0xFF2E8B57, 0xFF0E3B22}, {"Cocoa", 0xFF8D5A3B, 0xFF3B2216}, {"Slate", 0xFF546E7A, 0xFF1F2A30}
    }, GRADIENTS = {
        {"Mint sky", 0xFFB8F0A0, 0xFF6FCBFF}, {"Reef", 0xFF00C9A7, 0xFF0092B4}, {"Candy", 0xFFCDEBF8, 0xFFF08FC0},
        {"Sunset", 0xFFFFA64D, 0xFFD6336C}, {"Grape", 0xFF8E54E9, 0xFF4776E6}, {"Night", 0xFF2B3260, 0xFF0B0D17},
        {"Rose", 0xFFF9A8B8, 0xFFB84C73}, {"Lime", 0xFFE3F56A, 0xFF4FC46A}, {"Honey", 0xFFFFE29A, 0xFFFF9F43}
    }, COLOURS = {
        {"Ruby", 0xFFAD1352}, {"Aqua", 0xFF80DEEA}, {"Peach", 0xFFFFCC99}, {"Indigo", 0xFF4527A0}, {"Forest", 0xFF1B5E3A}, {"Blue", 0xFF0D5C9E},
        {"Maroon", 0xFF7B1530}, {"Saffron", 0xFFF2A324}, {"Graphite", 0xFF37474F}
    }, PASTEL_ROWS = {
        {"Pink", 0xFFF79AC4, 0xFFFFB8E0}, {"Mint", 0xFF9CDD9B, 0xFFC2FFC4}, {"Lilac", 0xFFCFA3F7, 0xFFDDC1FF},
        {"Sky", 0xFF9CCBF5, 0xFFC9E6FF}, {"Butter", 0xFFEFDA80, 0xFFFFF3B8}, {"Coral", 0xFFF7AFA0, 0xFFFFD3C9}
    }, PASTELS = {
        {"Blush", 0xFFF3C9E0}, {"Dew", 0xFFD6F2DC}, {"Iris", 0xFFC9D8FC}, {"Sand", 0xFFEFE3D8}, {"Lavender", 0xFFDCCFF7}, {"Lemon", 0xFFF9F3B0}
    }, MOVING = {
        {"Orchid", 0xFF7D3C6E, 0xFF8B1480, 0xFF4A2CA8, 0xFF1B1F9C}, {"Lava", 0xFFB35A38, 0xFFC24A1E, 0xFFD97706, 0xFFB91C1C},
        {"Deep", 0xFF4A2A86, 0xFF3B2A9C, 0xFF0E2BA8, 0xFF0A6BB2}, {"Spring", 0xFF14B39A, 0xFFCBFF70, 0xFF2BC0E4, 0xFFEAECC6},
        {"Dusk", 0xFFFFA860, 0xFFC95FA8, 0xFFF857A6, 0xFFFF7858}, {"River", 0xFF4F9C8A, 0xFF35596B, 0xFF2F7D92, 0xFF23405E}
    };

    static List<Theme> all(Context c) {
        SharedPreferences p = Prefs.get(c);
        int own = p.getInt("accent", GOLD), led = p.getInt("led", CYAN);
        boolean night = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        List<Theme> list = new ArrayList<>();
        String g = GROUPS[0];
        list.add(night ? dark("classic", "Classic", g) : light("classic", "Classic", g));
        list.add(cupertino(night));
        list.add(dark("dark", "Classic dark", g));
        list.add(light("light", "Classic light", g));
        list.add(new Theme("black", "Black", g).back(0xFF000000).raised(0xFF2E2E2E, 0xFF1F1F1F, 0xFF000000, 0xFF555555, 0xFFF0F0F0));
        Theme neon = new Theme("neon", "Neon", g).back(0xFF0B0B16).raised(0xFF1D1D36, 0xFF151528, 0xFFB03CFF, 0xFF35356A, 0xFF5CFFE1);
        neon.accent = 0xFFFF6BE8;
        list.add(neon);

        Theme t = led("rgb", "Animated RGB", Keys.STROKE, 0xFFFFFFFF);
        t.rgb = true;
        list.add(t);
        list.add(led("glow", "Shadow LED", Keys.GLOW, led));
        list.add(led("stroke", "Stroke LED", Keys.STROKE, led));
        list.add(led("led", "Simple LED", Keys.NONE, led));

        for (Object[] r : ROWS) {
            t = new Theme("rows-" + r[0], (String) r[0], GROUPS[2]).back(0, 0, 0, 0, 0);
            for (int i = 0; i < 5; i++) t.back[i] = blend((int) r[1], (int) r[2], i / 4f);
            t.bands = true;
            list.add(t.seeThrough());
        }
        for (Object[] r : GRADIENTS) list.add(new Theme("gradient-" + r[0], (String) r[0], GROUPS[3]).back((int) r[1], (int) r[2]).seeThrough());
        for (Object[] r : COLOURS) list.add(new Theme("colour-" + r[0], (String) r[0], GROUPS[4]).back((int) r[1]).seeThrough());
        for (Object[] r : PASTEL_ROWS) {
            t = new Theme("soft-" + r[0], (String) r[0], GROUPS[5]).back((int) r[1], (int) r[2], (int) r[2], (int) r[2], (int) r[1]);
            t.bands = true;
            list.add(t.seeThrough());
        }
        for (Object[] r : PASTELS) list.add(new Theme("pastel-" + r[0], (String) r[0], GROUPS[6]).back((int) r[1]).seeThrough());
        for (String name : Pictures.NAMES) list.add(picture(name, name));
        for (Object[] r : MOVING) {
            t = new Theme("moving-" + r[0], (String) r[0], GROUPS[8]).back((int) r[1], (int) r[2]);
            t.back2 = new int[] {(int) r[3], (int) r[4]};
            list.add(t.seeThrough());
        }
        t = picture(PHOTO, "Your photo");
        t.dim = p.getInt("photoDim", 30);
        list.add(t);
        for (Theme each : list) if (each.accent == 0) each.accent = contrast(own, each.middle()) >= 2.6 ? own : each.text;
        return list;
    }

    static Theme byId(Context c, String id) {
        List<Theme> all = all(c);
        for (Theme t : all) if (t.id.equals(id)) return t;
        return all.get(0);
    }

    static Theme current(Context c) { return byId(c, Prefs.get(c).getString("look", "classic")); }

    private static Theme dark(String id, String name, String group) {
        return new Theme(id, name, group).back(0xFF313131).raised(0xFF6B6B6B, 0xFF505050, 0xFF141414, 0xFF8C8C8C, 0xFFF2F2F2);
    }

    private static Theme light(String id, String name, String group) {
        return new Theme(id, name, group).back(0xFFD5D8DD).raised(0xFFFFFFFF, 0xFFF7F8FA, 0xFF9AA0A8, 0xFFB9BFC8, 0xFF1D1F22);
    }

    private static Theme cupertino(boolean night) {
        Theme t = new Theme("cupertino", "Cupertino", GROUPS[0]);
        if (night) t.back(0xFF2A2A2C).raised(0xFF6C6C6E, 0xFF6C6C6E, 0xFF161617, 0xFF4A4A4C, 0xFFFFFFFF).special = 0xFF464648;
        else t.back(0xFFD1D4DB).raised(0xFFFFFFFF, 0xFFFFFFFF, 0xFF8A8D93, 0xFFB4B8C1, 0xFF000000).special = 0xFFACB1BC;
        t.radius = 22;
        return t;
    }

    private static Theme led(String id, String name, Keys keys, int colour) {
        Theme t = new Theme(id, name, GROUPS[1]).back(0xFF000000);
        t.keys = keys;
        t.top = t.bottom = 0xFF0B0B0B;
        t.edge = t.text = t.accent = colour;
        t.accent = blend(colour, 0xFFFFFFFF, 0.55f);
        t.down = colour & 0xFFFFFF | 0x55000000;
        return t;
    }

    private static Theme picture(String picture, String name) {
        Theme t = new Theme("picture-" + picture, name, GROUPS[7]);
        t.picture = picture;
        t.top = 0x66101418;
        t.bottom = 0x7A101418;
        t.edge = 0x30000000;
        t.down = 0x88FFFFFF;
        t.text = 0xFFFFFFFF;
        return t;
    }

    private Theme back(int... colours) { back = colours; return this; }

    private Theme raised(int top, int bottom, int edge, int down, int text) {
        keys = Keys.RAISED;
        this.top = top; this.bottom = bottom; this.edge = edge; this.down = down; this.text = text;
        return this;
    }

    /** White see-through keys, with black or white letters: whichever can be read. */
    private Theme seeThrough() {
        boolean bright = light();
        text = bright ? 0xFF1B1B1D : 0xFFFFFFFF;
        top = bright ? 0xB8FFFFFF : 0x38FFFFFF;
        bottom = bright ? 0x9CFFFFFF : 0x2AFFFFFF;
        edge = bright ? 0x30000000 : 0x38000000;
        down = bright ? 0x40000000 : 0x78FFFFFF;
        return this;
    }

    boolean moving() { return rgb || back2 != null; }
    boolean light() { return picture == null && luminance(middle()) > 0.26; }      // above this, black letters read better than white

    private int middle() {
        if (picture != null) return 0xFF20262C;
        int m = back.length > 1 ? blend(back[0], back[back.length - 1], 0.5f) : back[0];
        return back2 == null ? m : blend(m, blend(back2[0], back2[1], 0.5f), 0.5f);
    }

    /** The colour next to the phone's navigation buttons. */
    int bottomColour() { return picture != null ? 0xFF000000 : back[back.length - 1]; }

    /** One plain colour for things that are not keys: clips, the circle around a tab. */
    int card() { return keys == Keys.RAISED || keys == Keys.FLAT ? blend(top, bottom, 0.5f) : alpha(text, 44); }

    // ---- colour ----

    static int blend(int a, int b, float t) {
        int out = 0;
        for (int s = 0; s < 32; s += 8) out |= Math.round((a >>> s & 255) * (1 - t) + (b >>> s & 255) * t) << s;
        return out;
    }

    static int alpha(int colour, int alpha) { return colour & 0xFFFFFF | alpha << 24; }

    static double luminance(int colour) {
        double[] c = new double[3];
        for (int i = 0; i < 3; i++) {
            double v = (colour >> i * 8 & 255) / 255.0;
            c[i] = v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * c[2] + 0.7152 * c[1] + 0.0722 * c[0];
    }

    /** WCAG contrast, 1 to 21. */
    static double contrast(int a, int b) {
        double x = luminance(a), y = luminance(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    // ---- drawing ----

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint plain = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private final RectF box = new RectF();
    private final Matrix place = new Matrix();
    private final float[] hsv = {0, 0.75f, 1};
    private Shader keyShade, backShade, backShade2;
    private int shadeHeight;

    /** @param rows where each row of keys begins, for the themes with a colour for each row */
    void drawBack(Context c, Canvas canvas, int w, int h, float[] rows, long ms) {
        if (picture != null) {
            Bitmap b = Pictures.get(c, picture, w, h);
            if (b == null) canvas.drawColor(0xFF20262C);
            else {
                box.set(0, 0, w, h);
                canvas.drawBitmap(b, null, box, plain);
            }
            if (dim > 0) canvas.drawColor(alpha(0, dim * 255 / 100));
            if (shadeHeight != h) {
                shadeHeight = h;
                backShade = new LinearGradient(0, 0, 0, h * 0.26f, 0x78000000, 0, Shader.TileMode.CLAMP);
            }
            fill.setColor(0xFF000000);
            fill.setShader(backShade);                              // the toolbar can be read on any sky
            canvas.drawRect(0, 0, w, h * 0.26f, fill);
            fill.setShader(null);
            return;
        }
        if (bands) {
            fill.setShader(null);
            for (int i = 0; i < rows.length; i++) {
                fill.setColor(back[Math.min(back.length - 1, Math.max(0, i - (rows.length - back.length)))]);
                canvas.drawRect(0, i == 0 ? 0 : rows[i], w, i + 1 < rows.length ? rows[i + 1] : h, fill);
            }
            return;
        }
        if (back.length == 1) { canvas.drawColor(back[0]); return; }
        if (shadeHeight != h) {
            shadeHeight = h;
            backShade = new LinearGradient(0, 0, 0, h, back, null, Shader.TileMode.CLAMP);
            backShade2 = back2 == null ? null : new LinearGradient(0, 0, 0, h, back2, null, Shader.TileMode.CLAMP);
        }
        fill.setColor(0xFF000000);
        fill.setShader(backShade);
        canvas.drawRect(0, 0, w, h, fill);
        if (backShade2 != null) {
            fill.setShader(backShade2);
            fill.setAlpha((int) (127.5 + 127.5 * Math.sin(ms / 2600.0)));
            canvas.drawRect(0, 0, w, h, fill);
            fill.setAlpha(255);
        }
        fill.setShader(null);
    }

    /** @param u size of one unit, 1/1440 of the width; @param w the keyboard's width */
    void drawKey(Canvas canvas, RectF r, float u, float w, boolean isSpecial, boolean pressed, long ms) {
        float round = Math.min(radius * u, Math.min(r.width(), r.height()) / 2);
        boolean shape = !isSpecial || special != 0;
        if (!shape || keys == Keys.NONE) {
            if (pressed) {
                fill.setShader(null);
                fill.setColor(down);
                canvas.drawRoundRect(r, round, round, fill);
            }
            return;
        }
        int glow = rgb ? textAt(r.centerX(), w, ms) : edge;
        if (keys == Keys.GLOW || rgb) {
            fill.setShader(null);
            fill.setColor(top);
            fill.setShadowLayer(20 * u, 0, 0, alpha(glow, rgb ? 150 : 230));
            canvas.drawRoundRect(r, round, round, fill);
            fill.clearShadowLayer();
        } else if (keys != Keys.STROKE) {
            box.set(r);
            box.offset(0, (keys == Keys.RAISED ? 6 : 4) * u);
            fill.setShader(null);
            fill.setColor(edge);
            if (keys == Keys.RAISED) canvas.drawRoundRect(box, round, round, fill);
        }
        if (pressed || keys == Keys.STROKE || keys == Keys.GLOW) {
            fill.setShader(null);
            fill.setColor(pressed ? down : top);
        } else if (isSpecial) {
            fill.setShader(null);
            fill.setColor(special);
        } else {
            if (keyShade == null) keyShade = new LinearGradient(0, 0, 0, 1, top, bottom, Shader.TileMode.CLAMP);
            place.setScale(1, r.height());
            place.postTranslate(0, r.top);
            keyShade.setLocalMatrix(place);
            fill.setColor(0xFF000000);
            fill.setShader(keyShade);
        }
        canvas.drawRoundRect(r, round, round, fill);
        fill.setShader(null);
        if (keys == Keys.STROKE) {
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeWidth(4 * u);
            line.setColor(glow);
            canvas.drawRoundRect(r, round, round, line);
        }
    }

    /** Letter colour at this place: on the RGB theme the colours run from left to right. */
    int textAt(float x, float w, long ms) {
        if (!rgb) return text;
        float hue = (x / w * 260 - ms / 14f) % 360;
        hsv[0] = hue < 0 ? hue + 360 : hue;
        return Color.HSVToColor(hsv);
    }
}
