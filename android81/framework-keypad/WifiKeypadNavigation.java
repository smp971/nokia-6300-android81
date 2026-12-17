package com.android.settings.wifi;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Fragment;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Build;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import java.util.ArrayList;

/** Nokia keypad handling scoped to the Android Wi-Fi list and its own editor. */
public final class WifiKeypadNavigation {
    private int consumed = -1;

    private static boolean enabled(Context context) {
        return "leo".equals(Build.DEVICE)
                && com.android.internal.policy.LeoKeypadNavigation.enabled(context);
    }

    public static boolean useNativeList(Activity activity, KeyEvent event) {
        if (!enabled(activity)) return false;
        int key = event.getKeyCode();
        if (key != KeyEvent.KEYCODE_DPAD_DOWN && key != KeyEvent.KEYCODE_DPAD_UP
                && key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT
                && key != KeyEvent.KEYCODE_DPAD_CENTER && key != KeyEvent.KEYCODE_ENTER) return false;
        int content = activity.getResources().getIdentifier("main_content", "id", "com.android.settings");
        Fragment fragment = activity.getFragmentManager().findFragmentById(content);
        return fragment != null && "com.android.settings.wifi.WifiSettings".equals(fragment.getClass().getName());
    }

    public static void attach(final AlertDialog dialog) {
        if (!enabled(dialog.getContext())) return;
        final WifiKeypadNavigation navigation = new WifiKeypadNavigation();
        dialog.setOnKeyListener(new DialogInterface.OnKeyListener() {
            public boolean onKey(DialogInterface owner, int key, KeyEvent event) {
                return navigation.key(dialog, key, event);
            }
        });
    }

    private boolean key(AlertDialog dialog, int key, KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_UP && key == consumed) {
            consumed = -1;
            return true;
        }
        if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
        if (key == KeyEvent.KEYCODE_MENU) {
            consumed = key;
            Button submit = dialog.getButton(DialogInterface.BUTTON_POSITIVE);
            if (event.getRepeatCount() == 0 && submit != null && submit.isShown() && submit.isEnabled()) {
                submit.performClick();
            }
            return true;
        }
        if (key != KeyEvent.KEYCODE_DPAD_UP && key != KeyEvent.KEYCODE_DPAD_DOWN) return false;
        View root = dialog.getWindow().getDecorView();
        ArrayList<View> controls = new ArrayList<>();
        collect(root, controls);
        int current = controls.indexOf(root.findFocus());
        int next = key == KeyEvent.KEYCODE_DPAD_UP
                ? (current < 0 ? controls.size() - 1 : current - 1) : current + 1;
        consumed = key;
        if (next >= 0 && next < controls.size()) controls.get(next).requestFocus();
        return true;
    }

    private static void collect(View view, ArrayList<View> controls) {
        if (!view.isShown() || !view.isEnabled()) return;
        if (view instanceof EditText || view instanceof Spinner
                || view instanceof CheckBox || view instanceof Button) {
            if (view.isFocusable()) controls.add(view);
        } else if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) collect(group.getChildAt(i), controls);
        }
    }
}
