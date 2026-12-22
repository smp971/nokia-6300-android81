package ro.leo.visual;

import android.content.Context;
import android.provider.Settings;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.TimeZone;
import ro.leo.i18n.L;

/** Formats wall-clock times according to the Android user setting. */
final class TimeDisplay {
    private TimeDisplay() {}

    static boolean is24Hour(Context context) {
        return !"12".equals(Settings.System.getString(
                context.getContentResolver(), Settings.System.TIME_12_24));
    }

    static SimpleDateFormat formatter(Context context, String pattern) {
        if (pattern.contains("HH:mm") && !is24Hour(context)) {
            pattern = pattern.replace("HH:mm:ss", "h:mm:ss a").replace("HH:mm", "h:mm a");
        }
        return new SimpleDateFormat(pattern, L.locale());
    }

    static String format(Context context, String pattern, long millis) {
        return formatter(context, pattern).format(new Date(millis));
    }

    static String at(Context context, int hour, int minute) {
        SimpleDateFormat clock = formatter(context, "HH:mm");
        clock.setTimeZone(TimeZone.getTimeZone("UTC"));
        return clock.format(new Date((hour * 60L + minute) * 60000));
    }
}
