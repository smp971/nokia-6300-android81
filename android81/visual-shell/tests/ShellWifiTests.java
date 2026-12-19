package ro.leo.visual;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ListView;
import java.util.Arrays;
import java.util.List;

/** Covers Wi-Fi screen updates with synthetic scan results and an unsent password. */
public final class ShellWifiTests extends Instrumentation {
    private static final String OPEN = "[ESS]";
    private static final String PSK = "[WPA2-PSK-CCMP][ESS]";
    private ConnectivityActivity page;
    private int checks;

    @Override public void onCreate(Bundle args) {
        super.onCreate(args);
        start();
    }

    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            runChecks();
            result.putString("result", "PASS " + checks + " KeyShell Wi-Fi checks");
        } catch (Throwable failure) {
            result.putString("error", android.util.Log.getStackTraceString(failure));
        } finally {
            if (page != null) ui(new Runnable() {
                public void run() { page.finish(); }
            });
        }
        finish(result.containsKey("error") ? Activity.RESULT_CANCELED : Activity.RESULT_OK, result);
    }

    private void runChecks() throws Exception {
        page = (ConnectivityActivity) startActivitySync(new Intent(getTargetContext(), ConnectivityActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("kind", "wifi"));
        ScanResult open = network("Fixture Alpha", OPEN, -30);
        ScanResult psk = network("Fixture Alpha", PSK, -65);
        ScanResult weaker = network("Fixture Alpha", PSK, -80);
        ScanResult other = network("Fixture Beta", "[RSN-OWE-CCMP][ESS]", -45);
        List<ScanResult> scan = Arrays.asList(open, psk, weaker, other);

        render("Fixture connection", scan);
        ListView first = list();
        check(first.getCount() == 8, "one row per network name and security");
        check(row(first, 5).contains("Fixture Alpha") && row(first, 6).contains("Fixture Beta")
                && row(first, 7).endsWith("WPA/WPA2"), "distinct networks are sorted by signal");
        ui(new Runnable() { public void run() { first.setSelection(7); } });

        render("Fixture refreshed", scan);
        check(list() == first && first.getSelectedItemPosition() == 7,
                "status updates preserve the view and selection");
        psk.level = -20;
        render("Fixture refreshed", scan);
        ListView reordered = list();
        check(reordered.getSelectedItemPosition() == 5 && row(reordered, 5).endsWith("WPA/WPA2"),
                "selection follows the secured network when its position changes");

        render("Fixture refreshed", Arrays.asList(open, other));
        check(list().getSelectedItemPosition() == 2, "a missing network returns focus to scan");
        render("Fixture refreshed", scan);
        ui(new Runnable() {
            public void run() {
                ListView list = list();
                list.performItemClick(null, 5, list.getAdapter().getItemId(5));
            }
        });
        View focus = page.getCurrentFocus();
        check(focus instanceof EditText, "opening a protected network puts focus in the editor");
        final EditText password = (EditText) focus;
        check(password.getTransformationMethod() instanceof PasswordTransformationMethod,
                "the focused editor masks the password");
        check(password.getImeOptions() == (EditorInfo.IME_ACTION_DONE
                | EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING), "OK submits the password field");
        check(!password.isSaveEnabled(), "the password field is excluded from saved view state");
        ui(new Runnable() {
            public void run() {
                password.onEditorAction(EditorInfo.IME_ACTION_DONE);
                password.setText("fixture-secret");
                callActivityOnPause(page);
                callActivityOnResume(page);
            }
        });
        check(page.getCurrentFocus() == password && "fixture-secret".contentEquals(password.getText()),
                "foreground changes preserve the pending password");
    }

    private static ScanResult network(String name, String capabilities, int level) throws Exception {
        ScanResult scan = ScanResult.class.getConstructor().newInstance();
        scan.SSID = name;
        scan.capabilities = capabilities;
        scan.level = level;
        return scan;
    }

    private void render(final String status, final List<ScanResult> scan) {
        ui(new Runnable() {
            public void run() { page.renderWifi(WifiManager.WIFI_STATE_ENABLED, status, scan); }
        });
    }

    private ListView list() {
        for (int i = 0; i < page.root.getChildCount(); i++) {
            View child = page.root.getChildAt(i);
            if (child instanceof ListView) return (ListView) child;
        }
        throw new AssertionError("Wi-Fi list missing");
    }

    private static String row(ListView list, int index) {
        return list.getItemAtPosition(index).toString();
    }

    private void ui(Runnable action) {
        runOnMainSync(action);
        waitForIdleSync();
    }

    private void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
        checks++;
    }
}
