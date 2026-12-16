package ro.leo.systemtests;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.KeyEvent;

/** Drive the system choosers from an independent app using synthetic targets only. */
public final class ChooserTests extends NativeSystemUiTests {
    private static final String TEST_APP = "ro.leo.systemtests";

    @Override
    public void onStart() {
        Bundle result = new Bundle();
        AccessibilityServiceInfo info = automation().getServiceInfo();
        int flags = info.flags;
        ChooserFixtureActivity fixture = null;
        try {
            info.flags |= AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS;
            automation().setServiceInfo(info);
            shell("input keyevent 224");
            fixture = (ChooserFixtureActivity) startActivitySync(
                    new Intent(getTargetContext(), ChooserFixtureActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            ChooserFixtureActivity caller = fixture;
            ChooserFixtureActivity.received = null;
            open(caller, true);
            check(waitText("android", "Keypad test A"), "native Share displays the fixture targets");
            key(KeyEvent.KEYCODE_DPAD_DOWN);
            capture("native-share-focus.png");
            key(KeyEvent.KEYCODE_DPAD_RIGHT);
            capture("native-share-next.png");
            key(KeyEvent.KEYCODE_DPAD_CENTER);
            verifyDelivery(Intent.ACTION_SEND);

            ChooserFixtureActivity.received = null;
            open(caller, false);
            check(waitText("android", "Keypad test A"), "native Open with displays the fixture targets");
            key(KeyEvent.KEYCODE_DPAD_DOWN);
            capture("native-resolver-focus.png");
            key(KeyEvent.KEYCODE_BACK);
            check(waitText(TEST_APP, ChooserFixtureActivity.PAYLOAD), "Back returns to the caller");
            check(ChooserFixtureActivity.received == null, "Back launches no target");

            open(caller, false);
            check(waitText("android", "Keypad test A"), "Open with can be reopened after Back");
            key(KeyEvent.KEYCODE_DPAD_DOWN);
            key(KeyEvent.KEYCODE_DPAD_CENTER);
            if (ChooserFixtureActivity.received == null) {
                // Oreo permits confirming the checked row with a second
                // explicit OK, equivalent to the native Just once action.
                key(KeyEvent.KEYCODE_DPAD_CENTER);
            }
            verifyDelivery(Intent.ACTION_VIEW);
            result.putString("result", "PASS " + checks + " native chooser checks");
        } catch (Throwable failure) {
            result.putString("error", android.util.Log.getStackTraceString(failure));
            try { capture("native-chooser-failure.png"); } catch (Exception ignored) { }
        } finally {
            if (fixture != null) {
                ChooserFixtureActivity caller = fixture;
                runOnMainSync(new Runnable() {
                    public void run() { caller.finish(); }
                });
            }
            info.flags = flags;
            automation().setServiceInfo(info);
        }
        finish(result.containsKey("error") ? Activity.RESULT_CANCELED : Activity.RESULT_OK, result);
    }

    private void open(final ChooserFixtureActivity caller, final boolean share) {
        runOnMainSync(new Runnable() {
            public void run() { caller.open(share); }
        });
    }

    private void verifyDelivery(String action) {
        for (int i = 0; i < 30 && ChooserFixtureActivity.received == null; i++) {
            SystemClock.sleep(100);
        }
        Intent received = ChooserFixtureActivity.received;
        check(received != null && action.equals(received.getAction()), "OK launches a native target");
        check(ChooserFixtureActivity.PAYLOAD.equals(received.getStringExtra(Intent.EXTRA_TEXT)),
                "Android forwards the original payload");
    }
}
