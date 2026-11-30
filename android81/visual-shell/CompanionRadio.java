package ro.leo.visual;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import ro.leo.i18n.L;

/** Admin radio management edits the shared library, without starting a stream. */
final class CompanionRadio {
    static JSONObject snapshot(Context context) throws Exception {
        synchronized (PocketStore.class) {
            JSONArray rows = new JSONArray();
            for (RadioCatalog.Station station : RadioLibrary.stations(context)) {
                rows.put(new JSONObject().put("name", station.name).put("url", station.url)
                        .put("countryCode", station.country).put("country", RadioCatalog.countryName(station.country))
                        .put("genreId", station.genre).put("genre", RadioCatalog.genreName(station.genre))
                        .put("detail", L.t(station.category)).put("personal", !station.builtIn)
                        .put("favorite", RadioLibrary.favorite(context, station.url)));
            }
            return new JSONObject().put("catalogCount", RadioCatalog.stations(context).size())
                    .put("stations", rows);
        }
    }

    static JSONObject update(Context context, JSONObject data) throws Exception {
        String action = CompanionServer.string(data, "action");
        switch (action) {
            case "add":
                CompanionModel.exact(data, "action", "name", "url");
                RadioLibrary.save(context, null, CompanionServer.string(data, "name"),
                        CompanionServer.string(data, "url"));
                break;
            case "edit":
                CompanionModel.exact(data, "action", "oldUrl", "name", "url");
                RadioLibrary.save(context, CompanionServer.string(data, "oldUrl"),
                        CompanionServer.string(data, "name"), CompanionServer.string(data, "url"));
                break;
            case "delete":
                CompanionModel.exact(data, "action", "url");
                RadioLibrary.delete(context, CompanionServer.string(data, "url"));
                break;
            case "favorite":
                CompanionModel.exact(data, "action", "url", "favorite");
                RadioLibrary.setFavorite(context, CompanionServer.string(data, "url"),
                        CompanionModel.bool(data, "favorite"));
                break;
            default:
                throw new IllegalArgumentException("Invalid radio action");
        }
        return snapshot(context);
    }

    private CompanionRadio() {}
}
