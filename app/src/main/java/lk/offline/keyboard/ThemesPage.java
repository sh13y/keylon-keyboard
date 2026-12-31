package lk.offline.keyboard;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.graphics.Outline;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** The theme gallery, with a small keyboard on top that shows the chosen theme. */
public class ThemesPage extends Page {
    private static final int PHOTO = 1;
    private final List<ThemeCard> cards = new ArrayList<>();
    private KeyboardView preview;
    private FrameLayout stage;
    private String chosen;

    @Override String title() { return "Themes"; }

    @Override void fill() {
        if (stage == null) {
            stage = new FrameLayout(this);
            FrameLayout clip = new FrameLayout(this);
            clip.setClipToOutline(true);
            clip.setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), px(16)); }
            });
            preview = new KeyboardView(this, null);
            preview.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            clip.addView(preview);
            int w = Math.min(px(270), getResources().getDisplayMetrics().widthPixels * 2 / 3);
            stage.addView(clip, new FrameLayout.LayoutParams(w, Ui.WRAP, Gravity.CENTER_HORIZONTAL));
            stage.setPadding(0, px(4), 0, px(12));
            top.addView(stage, wide());
        }
        box.removeAllViews();
        cards.clear();
        Theme now = Theme.current(this);
        chosen = now.id;
        preview.show(now, Layouts.SINGLISH);
        List<Theme> all = Theme.all(this);
        for (String group : Theme.GROUPS) {
            List<Theme> these = new ArrayList<>();
            boolean open = group.equals("LED") || group.equals("Special") || group.equals("Pictures");
            for (Theme t : all) if (t.group.equals(group)) { these.add(t); if (these.size() > 3) open |= t.id.equals(chosen); }
            LinearLayout grid = Ui.column(this);
            TextView more = head(group, !open);
            box.addView(grid, wide());
            cards(grid, open ? these : these.subList(0, 3));
            if (group.equals("LED")) colours(grid, "led", Theme.CYAN, new int[] {Theme.CYAN, 0xFFFF3B6B, 0xFF39FF14, 0xFFFFD60A, 0xFFB967FF, 0xFFFF7A00, 0xFFFFFFFF});
            if (more != null) more.setOnClickListener(v -> { more.setVisibility(View.GONE); grid.removeAllViews(); cards(grid, these); });
        }
        if (chosen.equals("picture-" + Theme.PHOTO)) {
            gap(12);
            slider("photoDim", 30, 0, 80, 5, "Darken the photo", v -> v + "%");
            row("Choose another photo", "The photo stays on this phone", null, this::pickPhoto);
        }
        head("App colour", false);
        LinearLayout own = Ui.column(this);
        box.addView(own, wide());
        colours(own, "accent", Theme.GOLD, Ui.ACCENTS);
        gap(36);
    }

    private TextView head(String s, boolean more) {
        LinearLayout row = Ui.line(this);
        row.setPadding(px(SIDE), px(22), px(14), px(8));
        TextView t = Ui.text(this, s, 18.5f, 0xFFE4E4E4, 600);
        t.setAccessibilityHeading(true);
        row.addView(t, Ui.size(0, Ui.WRAP, 1));
        TextView m = null;
        if (more) {
            m = Ui.text(this, "View more  ›", 17, accent, 600);
            m.setPadding(px(10), px(6), px(10), px(6));
            m.setBackground(Ui.touch(null, px(12)));
            m.setContentDescription("View more: " + s);
            row.addView(m);
        }
        box.addView(row, wide());
        return m;
    }

    private void cards(LinearLayout grid, List<Theme> themes) {
        LinearLayout row = null;
        for (int i = 0; i < (themes.size() + 2) / 3 * 3; i++) {
            if (i % 3 == 0) {
                row = Ui.line(this);
                row.setPadding(px(SIDE - 5), 0, px(SIDE - 5), 0);
                grid.addView(row, wide());
            }
            LinearLayout.LayoutParams p = Ui.size(0, Ui.WRAP, 1);
            p.setMargins(px(5), px(5), px(5), px(5));
            if (i >= themes.size()) { row.addView(new View(this), p); continue; }
            Theme t = themes.get(i);
            boolean follows = t.id.equals("classic") || t.id.equals("cupertino");
            ThemeCard card = new ThemeCard(this, t, follows ? t : null);
            card.chosen = t.id.equals(chosen);
            card.setOnClickListener(v -> choose(t));
            cards.add(card);
            row.addView(card, p);
        }
    }

    private void choose(Theme t) {
        boolean photo = t.id.equals("picture-" + Theme.PHOTO), was = chosen.equals("picture-" + Theme.PHOTO);
        if (photo && !Pictures.photo(this).exists()) { pickPhoto(); return; }
        prefs.edit().putString("look", t.id).apply();
        chosen = t.id;
        preview.show(t, Layouts.SINGLISH);
        for (ThemeCard c : cards) if (c.chosen != c.theme.id.equals(chosen)) { c.chosen = !c.chosen; c.invalidate(); }
        if (photo != was) keepPlace(this::fill);
    }

    private void keepPlace(Runnable change) {
        int y = scroll.getScrollY();
        change.run();
        scroll.post(() -> scroll.scrollTo(0, y));
    }

    @Override void changed(String key) { preview.show(Theme.current(this), Layouts.SINGLISH); }

    /** Round colour buttons. */
    private void colours(LinearLayout to, String key, int normal, int[] colours) {
        LinearLayout row = Ui.line(this);
        row.setPadding(px(SIDE - 4), px(8), px(SIDE), px(4));
        int now = prefs.getInt(key, normal);
        for (int colour : colours) {
            View dot = new View(this);
            android.graphics.drawable.GradientDrawable d = Ui.round(colour, px(18));
            if (colour == now) d.setStroke(px(3), 0xFFFFFFFF);
            dot.setBackground(new android.graphics.drawable.InsetDrawable(d, px(5)));
            dot.setContentDescription((colour == now ? "Chosen colour " : "Colour ") + String.format("#%06X", colour & 0xFFFFFF));
            dot.setAccessibilityDelegate(Ui.asButton());
            dot.setOnClickListener(v -> {
                prefs.edit().putInt(key, colour).apply();
                if (key.equals("accent")) recreate(); else keepPlace(this::fill);
            });
            row.addView(dot, Ui.size(px(44), px(44), 0));
        }
        to.addView(row, wide());
    }

    // ---- the user's photo ----

    private void pickPhoto() {
        try {
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), PHOTO);
        } catch (ActivityNotFoundException none) {
            note("This phone has no app to choose a photo with.");
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PHOTO || result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        new Thread(() -> {
            boolean ok = savePhoto(uri);
            runOnUiThread(() -> {
                if (!ok) { Ui.sheet(this, "This photo can not be opened", (b, d) -> b.addView(Ui.button(this, "OK", true, d::dismiss))); return; }
                prefs.edit().putString("look", "picture-" + Theme.PHOTO).putLong("photoTime", System.currentTimeMillis()).apply();
                keepPlace(this::fill);
            });
        }).start();
    }

    /** A copy in the size of the keyboard, so the original can be deleted. */
    private boolean savePhoto(Uri uri) {
        try {
            Bitmap b = ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(), uri), (decoder, info, source) -> {
                float scale = Math.min(1, 1440f / Math.min(info.getSize().getWidth(), info.getSize().getHeight()));
                decoder.setTargetSize(Math.max(1, Math.round(info.getSize().getWidth() * scale)), Math.max(1, Math.round(info.getSize().getHeight() * scale)));
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            });
            try (OutputStream out = new FileOutputStream(Pictures.photo(this))) { b.compress(Bitmap.CompressFormat.JPEG, 88, out); }
            return true;
        } catch (IOException | RuntimeException unreadable) {
            return false;
        }
    }
}
