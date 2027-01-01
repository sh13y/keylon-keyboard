package lk.offline.keyboard;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The version, updates, privacy, and whom to thank. */
public class AboutPage extends Page {
    private TextView status, button;
    private Updater.Release found;

    static String version(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException impossible) {
            return "";
        }
    }

    @Override String title() { return "About"; }

    @Override void fill() {
        LinearLayout head = Ui.column(this);
        head.setGravity(Gravity.CENTER_HORIZONTAL);
        head.setPadding(0, px(14), 0, px(22));
        head.addView(Ui.icon(this, R.drawable.ic_logo, accent, 88));
        TextView name = Ui.text(this, "Keylon Keyboard", 24, Ui.TEXT, 700);
        TextView number = Ui.text(this, "Version " + version(this), 15.5f, Ui.DIM, 500);
        name.setPadding(0, px(10), 0, px(2));
        name.setGravity(Gravity.CENTER);
        number.setGravity(Gravity.CENTER);
        head.addView(name);
        head.addView(number);
        box.addView(head, wide());

        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.round(Ui.CARD, px(22)));
        card.setPadding(px(20), px(18), px(20), px(20));
        status = Ui.text(this, "", 16, 0xFFD6D6D6, 500);
        status.setPadding(0, 0, 0, px(14));
        card.addView(status);
        card.addView(button = Ui.button(this, "Check for updates", true, () -> { if (found == null) check(); else install(); }), wide());
        LinearLayout.LayoutParams p = wide();
        p.setMargins(px(SIDE), 0, px(SIDE), px(12));
        box.addView(card, p);
        toggle("updates", true, "Check for updates daily", "Keylon tells you when a new version is out");
        check();

        heading("Privacy");
        note("Keylon never sends what you type anywhere. There are no ads, and nothing is counted or tracked.");
        note("The internet is used for two things: to look for a new version on GitHub and download it, and to download emoji packs when you tap one.");
        note("Saved on this phone: your settings, shortcuts, pinned clips, recent emoji and the words you add. If you switch learning on, words you repeat are saved too, but not in private mode. The clipboard history is not saved.");
        note("Voice typing and translating open other apps of your phone, which have their own rules.");

        heading("Thanks to");
        row("Sinhala words", "From the word list of the National Languages Processing Centre, University of Moratuwa, shortened and corrected. CC BY 4.0", null, null);
        row("Urbanist and Inter fonts", "The Urbanist Project Authors, The Inter Project Authors. SIL Open Font License 1.1", null, null);
        row("Icons of the emoji groups", "Material Icons by Google. Apache License 2.0", null, null);
        row("Emoji packs", "Noto Color Emoji by Google and Blobmoji by Constantin A., SIL Open Font License 1.1. Fluent Emoji by Microsoft, MIT License. Twemoji by Twitter, Inc and other contributors, CC BY 4.0. OpenMoji by HfG Schwäbisch Gmünd, CC BY-SA 4.0", null, null);
        row("Emoji list", "Unicode, Inc. Unicode License v3", null, null);
        divider();
        row("Source code", "github.com/sh13y/keylon-keyboard", null, () -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/sh13y/keylon-keyboard")));
            } catch (ActivityNotFoundException noBrowser) {
                // the address is on the screen
            }
        });
        gap(24);
    }

    @Override void changed(String key) { if (key.equals("updates")) Updater.schedule(this); }

    private void busy(String text) {
        status.setText(text);
        button.setVisibility(View.GONE);
    }

    private void ready(String text) {
        status.setText(text);
        button.setText(found == null ? "Check for updates" : "Download and install");
        button.setVisibility(View.VISIBLE);
    }

    private void check() {
        busy("Looking for updates…");
        new Thread(() -> {
            String text;
            Updater.Release r = null;
            try {
                r = Updater.check(this);
                text = r == null ? "You have the latest version." : "Build " + r.version + " is out.\n" + r.notes.trim();
            } catch (Exception e) {
                text = "Could not look for updates. Is the phone online?";
            }
            Updater.Release release = r;
            String shown = text;
            runOnUiThread(() -> { found = release; ready(shown); });
        }).start();
    }

    private void install() {
        if (!getPackageManager().canRequestPackageInstalls()) {
            ready("Allow Keylon to install updates, then come back and tap again.");
            startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName())));
            return;
        }
        busy("Downloading…");
        Updater.Release release = found;
        new Thread(() -> {
            String text = "Downloaded. Confirm the install when Android asks.";
            try {
                Updater.downloadAndInstall(getApplicationContext(), release);
            } catch (Exception e) {
                text = "The update failed: " + e.getMessage();
            }
            String shown = text;
            runOnUiThread(() -> ready(shown));
        }).start();
    }
}
