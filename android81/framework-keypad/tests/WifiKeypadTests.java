package ro.leo.systemtests;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import com.android.settings.wifi.WifiKeypadNavigation;
import java.util.concurrent.atomic.AtomicInteger;

/** Drive the real Android Wi-Fi settings without saving a test network. */
public final class WifiKeypadTests extends NativeSystemUiTests {
    @Override
    public void onStart() {
        Bundle result = new Bundle();
        AccessibilityServiceInfo info = automation().getServiceInfo();
        int flags = info.flags;
        try {
            info.flags |= AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;
            automation().setServiceInfo(info);
            shell("input keyevent 224");
            shell("am start -W -f 0x10008000 -a " + Settings.ACTION_WIFI_SETTINGS);
            check(root("com.android.settings") != null, "native Wi-Fi settings opens");
            String addNetwork = settingsText("wifi_add_network", "Add network");
            boolean reached = false;
            for (int i = 0; i < 32; i++) {
                AccessibilityNodeInfo selection = focused();
                if (findText(selection, addNetwork, new int[]{0}) != null) {
                    reached = true;
                    break;
                }
                key(KeyEvent.KEYCODE_DPAD_DOWN);
            }
            check(reached, "D-pad scrolls to the native Add network row");
            key(KeyEvent.KEYCODE_DPAD_CENTER);
            check(field("ssid") != null && field("security") != null, "OK opens the native Wi-Fi form");
            moveTo("ssid");
            key(KeyEvent.KEYCODE_2);
            key(KeyEvent.KEYCODE_3);
            check(field("ssid").getText() != null && field("ssid").getText().length() >= 2,
                    "the numeric keypad enters SSID text");
            moveTo("security");
            key(KeyEvent.KEYCODE_DPAD_CENTER);
            key(KeyEvent.KEYCODE_DPAD_DOWN);
            key(KeyEvent.KEYCODE_DPAD_DOWN);
            key(KeyEvent.KEYCODE_DPAD_CENTER);
            check(field("password") != null, "OK selects a security mode requiring a password");
            moveTo("password");
            check(field("password").isPassword(), "password remains masked in Android");
            for (int digit = KeyEvent.KEYCODE_2; digit <= KeyEvent.KEYCODE_9; digit++) key(digit);
            AccessibilityNodeInfo password = field("password");
            check(password.getText() != null && password.getText().length() >= 8,
                    "the keypad enters all eight test password characters");
            AccessibilityNodeInfo save = field("button1");
            check(save != null && save.isEnabled(), "Android validates the form and enables Save");
            moveTo("button1");
            capture("native-wifi-keypad.png");
            key(KeyEvent.KEYCODE_BACK);
            if (field("ssid") != null) key(KeyEvent.KEYCODE_BACK);
            check(field("ssid") == null, "Back cancels without saving a network");
            testSubmitShortcut();
            result.putString("result", "PASS " + checks + " native Wi-Fi keypad checks");
        } catch (Throwable failure) {
            result.putString("error", android.util.Log.getStackTraceString(failure));
        } finally {
            try { shell("input keyevent 3"); } catch (Exception ignored) { }
            info.flags = flags;
            automation().setServiceInfo(info);
        }
        finish(result.containsKey("error") ? Activity.RESULT_CANCELED : Activity.RESULT_OK, result);
    }

    private void testSubmitShortcut() {
        final Activity fixture = startActivitySync(new Intent(getTargetContext(), KeypadFixtureActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        final AtomicInteger submits = new AtomicInteger();
        final AlertDialog[] dialog = new AlertDialog[1];
        try {
            runOnMainSync(new Runnable() {
                public void run() {
                    dialog[0] = new AlertDialog.Builder(fixture).setTitle("Keypad Wi-Fi submit test")
                            .setPositiveButton("Connect", new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface owner, int which) {
                                    submits.incrementAndGet();
                                }
                            }).create();
                    dialog[0].show();
                    WifiKeypadNavigation.attach(dialog[0]);
                    dialog[0].getButton(DialogInterface.BUTTON_POSITIVE).setEnabled(false);
                }
            });
            key(KeyEvent.KEYCODE_MENU);
            check(submits.get() == 0, "left softkey respects Android's disabled submit button");
            runOnMainSync(new Runnable() {
                public void run() {
                    dialog[0].getButton(DialogInterface.BUTTON_POSITIVE).setEnabled(true);
                }
            });
            key(KeyEvent.KEYCODE_MENU);
            check(submits.get() == 1, "left softkey invokes the native submit action once");
        } finally {
            runOnMainSync(new Runnable() {
                public void run() { fixture.finish(); }
            });
        }
    }

    private String settingsText(String name, String fallback) throws Exception {
        android.content.res.Resources resources = getTargetContext().getPackageManager()
                .getResourcesForApplication("com.android.settings");
        int id = resources.getIdentifier(name, "string", "com.android.settings");
        return id == 0 ? fallback : resources.getString(id);
    }

    private AccessibilityNodeInfo focused() {
        AccessibilityNodeInfo page = automation().getRootInActiveWindow();
        return page == null ? null : page.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
    }

    private AccessibilityNodeInfo field(String suffix) {
        AccessibilityNodeInfo root = automation().getRootInActiveWindow();
        if (root == null) return null;
        for (String pkg : new String[]{"com.android.settings", "android"}) {
            for (AccessibilityNodeInfo node : root.findAccessibilityNodeInfosByViewId(pkg + ":id/" + suffix)) {
                if (node.isVisibleToUser()) return node;
            }
        }
        return null;
    }

    private void moveTo(String id) {
        for (int i = 0; i < 10; i++) {
            AccessibilityNodeInfo node = field(id);
            if (node != null && node.isFocused()) {
                check(true, "D-pad reaches " + id);
                return;
            }
            key(KeyEvent.KEYCODE_DPAD_DOWN);
        }
        check(false, "D-pad reaches " + id);
    }
}
