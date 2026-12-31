package lk.offline.keyboard;

import android.view.View;
import android.widget.LinearLayout;

/** Height, paddings and gaps, with the keyboard below changing along. */
public class ResizePage extends Page {
    private KeyboardView preview;

    @Override String title() { return "Resize keyboard"; }

    @Override void fill() {
        box.removeAllViews();
        slider("height", 100, 70, 140, 5, "Height", v -> v + "%");
        slider("padLeft", 0, 0, 120, 4, "Space on the left", v -> v + "dp");
        slider("padRight", 0, 0, 120, 4, "Space on the right", v -> v + "dp");
        slider("padBottom", 0, 0, 60, 2, "Space at the bottom", v -> v + "dp");
        slider("gapX", 8, 0, 24, 1, "Gap between keys", String::valueOf);
        slider("gapY", 8, 0, 24, 1, "Gap between rows", String::valueOf);
        row("Reset", "Back to the normal size", null, () -> {
            prefs.edit().remove("height").remove("padLeft").remove("padRight").remove("padBottom").remove("gapX").remove("gapY").apply();
            fill();
            changed("height");
        });
        if (preview != null) return;
        preview = new KeyboardView(this, null);
        preview.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        preview.show(null, Layouts.SINGLISH);
        ((LinearLayout) scroll.getParent()).addView(preview, wide());
    }

    @Override void changed(String key) { preview.applySettings(prefs); }
}
