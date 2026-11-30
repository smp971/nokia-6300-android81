package ro.leo.visual;

import android.content.Context;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;
import ro.leo.i18n.L;

/** Bundled direct streams. The directory can be opened without a network request. */
final class RadioCatalog {
    private static final String[] GENRES = {
        "hits", "news", "culture", "classical", "folk", "rock", "dance", "retro", "jazz", "chill", "world"
    };
    private static final String[] LABELS = {
        "Hituri", "Știri", "Cultură", "Clasică", "Folclor", "Rock",
        "Dance / Electronică", "Retro", "Jazz", "Relaxare", "Muzică din lume"
    };
    private static final int[] COLORS = {
        0xffef91b9, 0xffdb7778, 0xffbba1ee, 0xffedbd71, 0xff9acb8d, 0xfff0a17d,
        0xff68cbe0, 0xffbd9def, 0xff83b3ff, 0xff79cabc, 0xffefa87d
    };
    private static List<Station> bundled;

    static final class Station {
        final String name, url, category, mark, country, genre;
        final int color;
        final boolean builtIn;

        Station(String name, String url, String category, String mark, String country, String genre,
                int color, boolean builtIn) {
            this.name = name;
            this.url = url;
            this.category = category;
            this.mark = mark;
            this.country = country;
            this.genre = genre;
            this.color = color;
            this.builtIn = builtIn;
        }

        static Station personal(String name, String url) {
            return new Station(name, url, "Post personal", "NET", "", "", 0xff8cd4e1, false);
        }
    }

    static synchronized List<Station> stations(Context context) throws Exception {
        if (bundled != null) return bundled;
        try (InputStream input = context.getAssets().open("radio-catalog.json")) {
            JSONArray data = new JSONArray(new String(PocketStore.bytes(input, 65536), StandardCharsets.UTF_8));
            ArrayList<Station> result = new ArrayList<>(data.length());
            for (int i = 0; i < data.length(); i++) {
                JSONObject entry = data.getJSONObject(i);
                String country = entry.getString("country");
                String genre = entry.getString("genre");
                int index = genreIndex(genre);
                int color = COLORS[index];
                if (entry.has("color")) color = 0xff000000 | Integer.parseInt(entry.getString("color"), 16);
                result.add(new Station(entry.getString("name"), PocketStore.url(entry.getString("url")),
                        entry.optString("category", LABELS[index]), entry.optString("mark", country),
                        country, genre, color, true));
            }
            bundled = Collections.unmodifiableList(result);
            return bundled;
        }
    }

    private static int genreIndex(String genre) {
        for (int i = 0; i < GENRES.length; i++) if (GENRES[i].equals(genre)) return i;
        throw new IllegalArgumentException("Invalid radio genre: " + genre);
    }

    static String genreName(String genre) {
        return genre.isEmpty() ? L.t("Post personal") : L.t(LABELS[genreIndex(genre)]);
    }

    static String countryName(String code) {
        return code.isEmpty() ? "" : new Locale("", code).getDisplayCountry(L.locale());
    }

    private RadioCatalog() {}
}
