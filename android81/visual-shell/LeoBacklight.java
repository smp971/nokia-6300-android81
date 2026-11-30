package ro.leo.visual;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.database.ContentObserver;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** The Leo Oreo image does not deliver Android's requested level to the LCD. */
final class LeoBacklight {
    private static final String NODE = "/sys/class/leds/lcd-backlight/brightness";
    private static final String ROOT_HELPER = "/system/bin/leo-su";
    private static final String ENABLED = "lcd-brightness";
    private final Context context;
    private final SharedPreferences preferences;
    private final PowerManager power;
    private final ScheduledThreadPoolExecutor worker = new ScheduledThreadPoolExecutor(1);
    private ScheduledFuture<?> pending;

    static LeoBacklight forDevice(Context context) {
        if (Build.VERSION.SDK_INT != 27 || !"leo".equals(Build.DEVICE)
                || !new File(ROOT_HELPER).canExecute() || !new File(NODE).canRead()) return null;
        return new LeoBacklight(context);
    }

    private LeoBacklight(Context context) {
        this.context = context;
        preferences = context.getSharedPreferences("quick-settings", Context.MODE_PRIVATE);
        power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        worker.setRemoveOnCancelPolicy(true);
        worker.setKeepAliveTime(5, TimeUnit.SECONDS);
        worker.allowCoreThreadTimeOut(true);

        ContentObserver observer = new ContentObserver(new Handler(Looper.getMainLooper())) {
            public void onChange(boolean selfChange) { schedule(75); }
        };
        ContentResolver settings = context.getContentResolver();
        settings.registerContentObserver(Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS),
                false, observer);
        settings.registerContentObserver(Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS_MODE),
                false, observer);
        IntentFilter display = new IntentFilter(Intent.ACTION_SCREEN_ON);
        display.addAction(Intent.ACTION_SCREEN_OFF);
        context.registerReceiver(new BroadcastReceiver() {
            public void onReceive(Context ignored, Intent intent) {
                if (Intent.ACTION_SCREEN_ON.equals(intent.getAction())) schedule(500);
                else cancel();
            }
        }, display);
        schedule(500);
    }

    void enableManualControl() {
        if (!preferences.getBoolean(ENABLED, false)) preferences.edit().putBoolean(ENABLED, true).apply();
        schedule(75);
    }

    private void cancel() {
        if (pending != null) {
            pending.cancel(false);
            pending = null;
        }
    }

    private void schedule(long delayMillis) {
        cancel();
        if (preferences.getBoolean(ENABLED, false) && power.isInteractive()) {
            pending = worker.schedule(new Runnable() {
                public void run() { applySavedBrightness(); }
            }, delayMillis, TimeUnit.MILLISECONDS);
        }
    }

    private void applySavedBrightness() {
        ContentResolver settings = context.getContentResolver();
        if (!power.isInteractive() || !preferences.getBoolean(ENABLED, false)
                || Settings.System.getInt(settings, Settings.System.SCREEN_BRIGHTNESS_MODE, 0)
                    != Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL) return;
        int saved = Settings.System.getInt(settings, Settings.System.SCREEN_BRIGHTNESS, -1);
        if (saved < 0) return;
        int level = Math.max(13, Math.min(255, saved));
        // A zero level belongs to the kernel's blanking path. Leave it asleep.
        String command = "read current < " + NODE + " || exit 1; "
                + "[ \"$current\" -gt 0 ] || exit 0; [ \"$current\" -eq " + level
                + " ] || printf '%s\\n' " + level + " > " + NODE;
        Process process = null;
        try {
            process = new ProcessBuilder(ROOT_HELPER, "-c", command).redirectErrorStream(true).start();
            if (!process.waitFor(2, TimeUnit.SECONDS) || process.exitValue() != 0) {
                Log.w("LeoBacklight", "LCD brightness write failed");
            }
        } catch (IOException failure) {
            Log.w("LeoBacklight", "LCD brightness helper unavailable", failure);
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        } finally {
            if (process != null) process.destroy();
        }
    }
}
