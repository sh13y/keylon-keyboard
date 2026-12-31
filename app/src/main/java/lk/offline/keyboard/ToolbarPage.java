package lk.offline.keyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** Puts tools on the bar above the keys: tap one below to add it, tap it on the bar to take it off. */
public class ToolbarPage extends Page {
    private List<Tool> bar;
    private LinearLayout slots;

    @Override String title() { return "Customize Toolbar"; }

    @Override void fill() {
        bar = Tool.bar(prefs);
        slots = Ui.column(this);
        slots.setBackgroundColor(0xFF373737);
        slots.setPadding(px(10), px(8), px(10), px(8));
        LinearLayout.LayoutParams p = wide();
        p.topMargin = px(8);
        top.addView(slots, p);
        show();
        floating(R.drawable.ic_done, "Done", this::finish);
    }

    private void show() {
        slots.removeAllViews();
        box.removeAllViews();
        LinearLayout row = null;
        for (int i = 0; i < Tool.SLOTS; i++) {
            if (i % Tool.COLUMNS == 0) {
                row = Ui.line(this);
                slots.addView(row, wide());
            }
            Tool t = bar.get(i);
            int at = i;
            FrameLayout cell = new FrameLayout(this);
            View v = t == null ? new Empty(this) : Ui.icon(this, t.icon, i == 0 ? 0xFF8A8A8A : 0xFFFFFFFF, 24);
            cell.addView(v, new FrameLayout.LayoutParams(px(24), px(24), Gravity.CENTER));
            if (t != null && i > 0) {
                cell.setBackground(Ui.touch(null, px(14)));
                cell.setContentDescription("Remove " + t.title);
                cell.setOnClickListener(x -> { bar.set(at, null); save(); });
            } else cell.setContentDescription(t == null ? "Empty place" : "Keylon, always here");
            row.addView(cell, Ui.size(0, px(48), 1));
        }
        note("Tap a tool to add it. Tap it on the bar to take it off. The second row shows when you slide the bar sideways.");
        Tool[] all = Tool.values();
        for (int i = 1; i < (all.length + 2) / 4 * 4 + 1; i++) {
            if ((i - 1) % 4 == 0) {
                row = Ui.line(this);
                row.setGravity(Gravity.TOP);
                row.setPadding(px(10), 0, px(10), 0);
                box.addView(row, wide());
            }
            row.addView(i < all.length ? tool(all[i]) : new View(this), Ui.size(0, i < all.length ? Ui.WRAP : 1, 1));
        }
    }

    private View tool(Tool t) {
        boolean used = bar.contains(t);
        int colour = used ? 0xFF7C7C7C : 0xFFFFFFFF;
        LinearLayout c = Ui.column(this);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setPadding(px(4), px(14), px(4), px(12));
        ImageView i = Ui.icon(this, t.icon, colour, 26);
        c.addView(i);
        TextView name = Ui.text(this, t.title, 14, colour, 600);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, px(9), 0, 0);
        name.setMinLines(2);
        c.addView(name);
        c.setBackground(Ui.touch(null, px(16)));
        c.setContentDescription(t.title + (used ? ", on the bar" : ""));
        c.setOnClickListener(v -> {
            int at = used ? bar.indexOf(t) : bar.indexOf(null);
            if (at < 0) return;                                   // the bar is full
            bar.set(at, used ? null : t);
            save();
        });
        return c;
    }

    private void save() {
        Tool.save(prefs, bar);
        show();
    }

    /** An empty place: a dashed circle. */
    private static final class Empty extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Empty(Context c) {
            super(c);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xFFDADADA);
        }
        @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
            float dash = (float) (Math.PI * w * 0.88f / 28);
            p.setPathEffect(new DashPathEffect(new float[] {dash, dash}, 0));
            p.setStrokeWidth(w * 0.065f);
        }
        @Override protected void onDraw(Canvas c) {
            float half = getWidth() / 2f;
            c.drawCircle(half, half, half * 0.88f, p);
        }
    }
}
