package ro.leo.visual;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import ro.leo.i18n.L;

/** Shared phone and browser store. The existing backup format and URL keys are retained. */
final class RadioLibrary {
    static final String CHANGED = "ro.leo.visual.RADIO_LIBRARY_CHANGED";
    private static final int PERSONAL_LIMIT = 100;

    static List<RadioCatalog.Station> stations(Context context) throws Exception {
        LinkedHashMap<String, RadioCatalog.Station> all = new LinkedHashMap<>();
        for (RadioCatalog.Station station : RadioCatalog.stations(context)) all.put(station.url, station);
        JSONArray saved = items(PocketStore.read(context, "streams"));
        for (int i = 0; i < saved.length(); i++) {
            JSONObject item = saved.getJSONObject(i);
            String url = PocketStore.url(item.getString("url"));
            all.put(url, RadioCatalog.Station.personal(item.getString("name"), url));
        }
        return new ArrayList<>(all.values());
    }

    static boolean favorite(Context context, String url) {
        return favorites(context).getBoolean(url, false);
    }

    static void setFavorite(Context context, String url, boolean favorite) throws Exception {
        synchronized (PocketStore.class) {
            boolean present = false;
            for (RadioCatalog.Station station : stations(context)) {
                if (station.url.equals(url)) { present = true; break; }
            }
            if (!present) throw new IllegalStateException(L.t("Postul nu mai există"));
            favorites(context).edit().putBoolean(url, favorite).apply();
        }
        changed(context);
    }

    // Pass null for oldUrl when adding, or the exact saved URL when editing.
    static String save(Context context, String oldUrl, String rawName, String rawUrl) throws Exception {
        String name = rawName.trim();
        if (name.isEmpty() || name.length() > 120 || name.matches("(?s).*\\p{Cntrl}.*")) {
            throw new IllegalArgumentException(L.t("Nume de post invalid"));
        }
        String url;
        try { url = PocketStore.url(rawUrl); }
        catch (IOException invalid) { throw new IllegalArgumentException(invalid.getMessage(), invalid); }
        synchronized (PocketStore.class) {
            JSONObject data = PocketStore.read(context, "streams");
            JSONArray saved = items(data);
            int index = oldUrl == null ? saved.length() : indexOf(saved, oldUrl);
            if (index < 0) throw new IllegalStateException(L.t("Postul nu mai există"));
            if (oldUrl == null && saved.length() >= PERSONAL_LIMIT)
                throw new IllegalStateException(L.t("Maximum 100 de posturi"));
            if (!url.equals(oldUrl)) {
                for (RadioCatalog.Station station : stations(context)) {
                    if (station.url.equals(url)) throw new IllegalStateException(L.t("Postul există deja"));
                }
            }
            saved.put(index, new JSONObject().put("name", name).put("url", url));
            PocketStore.write(context, "streams", data.put("stations", saved));
            if (oldUrl != null && !url.equals(oldUrl)) {
                SharedPreferences prefs = favorites(context);
                SharedPreferences.Editor edit = prefs.edit().remove(oldUrl);
                if (favorite(context, oldUrl)) edit.putBoolean(url, true);
                edit.apply();
            }
        }
        changed(context);
        return url;
    }

    static void delete(Context context, String url) throws Exception {
        synchronized (PocketStore.class) {
            JSONObject data = PocketStore.read(context, "streams");
            JSONArray saved = items(data);
            int index = indexOf(saved, url);
            if (index < 0) throw new IllegalStateException(L.t("Postul nu mai există"));
            saved.remove(index);
            PocketStore.write(context, "streams", data.put("stations", saved));
            favorites(context).edit().remove(url).apply();
        }
        changed(context);
    }

    private static JSONArray items(JSONObject data) {
        JSONArray saved = data.optJSONArray("stations");
        return saved == null ? new JSONArray() : saved;
    }

    private static int indexOf(JSONArray saved, String url) throws Exception {
        for (int i = 0; i < saved.length(); i++)
            if (PocketStore.url(saved.getJSONObject(i).getString("url")).equals(url)) return i;
        return -1;
    }

    private static SharedPreferences favorites(Context context) {
        return context.getSharedPreferences(BackupAppData.RADIO_FAVORITES, Context.MODE_PRIVATE);
    }

    private static void changed(Context context) {
        context.sendBroadcast(new Intent(CHANGED).setPackage(context.getPackageName()));
    }

    private RadioLibrary() {}
}
