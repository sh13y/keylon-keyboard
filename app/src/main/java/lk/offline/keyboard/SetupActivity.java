package lk.offline.keyboard;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class SetupActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setFitsSystemWindows(true);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad * 3, pad, pad);

        TextView info = new TextView(this);
        info.setText("1. Enable the keyboard.\n2. Choose it.\n3. Try it below.\n\n"
                + "No internet permission. Nothing you type is saved or sent.\n\n"
                + "Sinhala typing: ammaa → අම්මා, mama → මම, sinhala → සින්හල, six → සිං");
        box.addView(info);

        Button enable = new Button(this);
        enable.setText("Enable keyboard");
        enable.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        box.addView(enable);

        Button choose = new Button(this);
        choose.setText("Choose keyboard");
        choose.setOnClickListener(v ->
                ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).showInputMethodPicker());
        box.addView(choose);

        EditText test = new EditText(this);
        test.setHint("Type here");
        box.addView(test);
        setContentView(box);
    }
}
