package ro.leo.systemtests;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class ChooserFixtureActivity extends Activity {
    static final String MIME_TYPE = "application/vnd.leo.keypad-fixture";
    static final String PAYLOAD = "KeyShell chooser fixture";
    static volatile Intent received;
    private TextView label;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        label = new TextView(this);
        content.addView(label);
        addAction(content, "Share", true);
        addAction(content, "Open with", false);
        setContentView(content);
    }

    @Override
    public void onResume() {
        super.onResume();
        Intent last = received;
        label.setText(last == null ? PAYLOAD : PAYLOAD + "\n" + last.getAction());
    }

    private void addAction(LinearLayout parent, String text, final boolean share) {
        Button action = new Button(this);
        action.setText(text);
        action.setOnClickListener(new android.view.View.OnClickListener() {
            public void onClick(android.view.View view) { open(share); }
        });
        parent.addView(action);
    }

    void open(boolean share) {
        received = null;
        Intent target = new Intent(share ? Intent.ACTION_SEND : Intent.ACTION_VIEW)
                .setType(MIME_TYPE)
                .setPackage(getPackageName())
                .putExtra(Intent.EXTRA_TEXT, PAYLOAD);
        startActivity(share ? Intent.createChooser(target, "Keypad share test") : target);
    }

    public static final class Receiver extends Activity {
        @Override
        public void onCreate(Bundle state) {
            super.onCreate(state);
            received = getIntent();
            finish();
        }
    }
}
