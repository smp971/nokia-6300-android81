package ro.leo.visual;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.PowerManager;
import android.text.InputType;
import android.widget.EditText;
import java.util.LinkedHashMap;
import java.util.Map;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import java.util.ArrayList;
import java.util.List;
import ro.leo.i18n.L;

public final class StreamRadioActivity extends PocketActivity {
    private List<RadioCatalog.Station> library = new ArrayList<>();
    private String country = "", genre = "", query = "";
    private boolean personalOnly;
    private final List<RadioCatalog.Station> rows = new ArrayList<>();
    private boolean directory, listRequested, favoritesOnly, connecting;
    private int selected = -1;
    private RadioFace face;
    private String requested = "";
    private final BroadcastReceiver playback = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (RadioLibrary.CHANGED.equals(action)) {
                if (directory || showingPlayer()) home();
                return;
            }
            if (Intent.ACTION_SCREEN_OFF.equals(action)) {
                if (face != null) face.spectrum.release();
                return;
            }
            if ("ro.leo.visual.MUSIC_CHANGED".equals(action)) connecting = false;
            updatePlaybackUi();
        }
    };

    @Override protected void onCreate(Bundle state) {
        if (state != null) {
            selected = state.getInt("station", -1);
            listRequested = state.getBoolean("directory");
            favoritesOnly = state.getBoolean("favorites");
            personalOnly = state.getBoolean("personal");
            country = state.getString("country", "");
            genre = state.getString("genre", "");
            query = state.getString("query", "");
        }
        super.onCreate(state);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
    }

    @Override protected void onStart() {
        super.onStart();
        IntentFilter events = new IntentFilter("ro.leo.visual.MUSIC_CHANGED");
        events.addAction(RadioLibrary.CHANGED);
        events.addAction(Intent.ACTION_SCREEN_ON);
        events.addAction(Intent.ACTION_SCREEN_OFF);
        registerReceiver(playback, events);
        updatePlaybackUi();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("station", selected);
        state.putBoolean("directory", listRequested);
        state.putBoolean("favorites", favoritesOnly);
        state.putBoolean("personal", personalOnly);
        state.putString("country", country);
        state.putString("genre", genre);
        state.putString("query", query);
    }

    @Override protected void onResume() {
        super.onResume();
        if (directory || showingPlayer()) updatePlaybackUi();
    }

    @Override protected void onPause() {
        if (face != null) face.spectrum.release();
        super.onPause();
    }

    @Override protected void onStop() {
        unregisterReceiver(playback);
        super.onStop();
    }

    @Override protected void render() throws Exception {
        RadioCatalog.Station previous = selectedStation();
        String url = previous == null ? activeUrl() : previous.url;
        directory = false;
        library = RadioLibrary.stations(this);
        rows.clear();
        for (RadioCatalog.Station station : library) {
            if (favoritesOnly && !favorite(station) || personalOnly && station.builtIn) continue;
            if (!country.isEmpty() && !station.country.equals(country)) continue;
            if (!genre.isEmpty() && !station.genre.equals(genre)) continue;
            if (!query.isEmpty() && !GlobalSearchActivity.matches(station.name, query)) continue;
            rows.add(station);
        }
        int match = stationIndex(url);
        if (match >= 0) selected = match;
        selected = Math.max(0, Math.min(selected, rows.size() - 1));
        if (!listRequested) {
            showPlayer();
            return;
        }

        ArrayList<String> labels = new ArrayList<>();
        for (RadioCatalog.Station row : rows) {
            String detail = row.builtIn ? RadioCatalog.countryName(row.country) + " · " : "";
            labels.add(row.name + (favorite(row) ? " ★" : "") + "\n" + detail + L.t(row.category));
        }
        directory = true;
        String title = favoritesOnly ? L.t("Favorite radio") : personalOnly ? L.t("Posturile mele")
                : !country.isEmpty() ? RadioCatalog.countryName(country)
                : !genre.isEmpty() ? RadioCatalog.genreName(genre) : L.t("Posturi");
        list(title + " · " + rows.size(), labels, selected,
                new Choice() { public void pick(int index) { toggle(index); } }, L.t("Opțiuni"),
                new Runnable() { public void run() { showOptions(); } });
        RadioSources.insert(this, true, new Runnable() { public void run() { openFm(); } });
        back = new Runnable() { public void run() { showPlayer(); } };
        updatePlaybackUi();
    }

    private void showPlayer() {
        directory = false;
        listRequested = false;
        begin(L.t("Radio Internet"));
        face = new RadioFace();
        root.addView(face, new LinearLayout.LayoutParams(-1, 0, 1));
        left = new Runnable() { public void run() { showOptions(); } };
        updatePlaybackUi();
        face.requestFocus();
    }

    private void showDirectory() {
        listRequested = true;
        home();
    }

    @Override void onListSelection(String title, int index) {
        if (directory) {
            selected = index;
            updatePlaybackUi();
        }
    }

    @Override String emptyMessage(String title) {
        return directory ? L.t("Niciun post pentru această selecție") : super.emptyMessage(title);
    }

    @Override boolean stableRowIcons() { return true; }

    @Override Drawable rowIcon(String title, int index) { return new AppBadge("Radio Internet", dp(20)); }

    private RadioCatalog.Station selectedStation() {
        return selected >= 0 && selected < rows.size() ? rows.get(selected) : null;
    }

    private String activeUrl() {
        PlaybackService player = PlaybackService.instance;
        return player == null ? "" : player.radioUrl();
    }

    private int stationIndex(String url) {
        if (!url.isEmpty()) {
            for (int i = 0; i < rows.size(); i++) if (rows.get(i).url.equals(url)) return i;
        }
        return -1;
    }

    private RadioCatalog.Station stationForUrl(String url) {
        if (!url.isEmpty()) for (RadioCatalog.Station station : library) {
            if (station.url.equals(url)) return station;
        }
        return null;
    }

    private boolean showingPlayer() {
        return face != null && face.getParent() == root;
    }

    private void updatePlaybackUi() {
        if (isFinishing() || root == null) return;
        RadioCatalog.Station station = selectedStation();
        String active = activeUrl();
        if (showingPlayer()) {
            boolean stop = !active.isEmpty() || connecting;
            footer(L.t("Opțiuni"), stop ? L.t("Oprește") : station == null ? L.t("Posturi") : L.t("Ascultă"),
                L.t("Înapoi"));
            PlaybackService player = PlaybackService.instance;
            boolean interactive = ((PowerManager) getSystemService(POWER_SERVICE)).isInteractive();
            face.spectrum.update(uiActive && interactive && !active.isEmpty() && player != null
                    && player.playing() ? player.audioSession() : 0);
            face.invalidate();
        } else if (directory) {
            footer(L.t("Opțiuni"), station == null ? "" : L.t(station.url.equals(active) ? "Oprește" : "Ascultă"),
                L.t("Înapoi"));
        }
    }

    private void toggle(int index) {
        if (index < 0 || index >= rows.size()) return;
        selected = index;
        RadioCatalog.Station station = rows.get(index);
        if (station.url.equals(activeUrl())) stopRadio();
        else startStation(station);
        showPlayer();
    }

    private void togglePlayer() {
        if (!activeUrl().isEmpty()) {
            stopRadio();
        } else if (!connecting) {
            RadioCatalog.Station station = selectedStation();
            if (station == null) showDirectory();
            else startStation(station);
        }
    }

    private void stepStation(int direction) {
        if (rows.isEmpty() || connecting) return;
        int current = stationIndex(activeUrl());
        selected = CircularNavigation.step(current < 0 ? selected : current, direction, rows.size());
        if (!activeUrl().isEmpty() && selected != current) startStation(rows.get(selected));
        else updatePlaybackUi();
    }

    private void startStation(RadioCatalog.Station station) {
        requested = station.url;
        connecting = true;
        startForegroundService(new Intent(this, PlaybackService.class)
                .setData(Uri.parse(station.url)).putExtra("title", station.name)
                .putExtra(PlaybackService.EXTRA_RADIO, true));
        updatePlaybackUi();
    }

    private void stopRadio() {
        PlaybackService player = PlaybackService.instance;
        if (player == null || player.radioUrl().isEmpty()) return;
        requested = "";
        connecting = false;
        player.stopPlayback();
        updatePlaybackUi();
    }

    private final class RadioFace extends View {
        private final RadioSpectrum spectrum = new RadioSpectrum(this);
        private final MediaPanel panel = new MediaPanel(StreamRadioActivity.this);
        private final MediaPanel.State state = new MediaPanel.State();
        private final AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);

        RadioFace() {
            super(StreamRadioActivity.this);
            setFocusableInTouchMode(true);
            state.internet = true;
        }

        void changeVolume(int direction) {
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0);
            state.refreshVolume();
            invalidate();
        }

        @Override protected void onDetachedFromWindow() {
            spectrum.release();
            super.onDetachedFromWindow();
        }

        @Override protected void onDraw(Canvas canvas) {
            PlaybackService player = PlaybackService.instance;
            String active = activeUrl();
            RadioCatalog.Station station = connecting || active.isEmpty()
                    ? selectedStation() : stationForUrl(active);
            state.stationColor = station == null ? palette.accent : station.color;
            state.stationMark = station == null ? "NET" : station.mark;
            if (!connecting && !active.isEmpty()) state.title = PlaybackService.title;
            else state.title = station == null ? L.t("Niciun post favorit") : station.name;
            state.detail = station == null ? L.t("Radio Internet") : L.t(station.category);
            state.canStop = !active.isEmpty() || connecting;
            state.playing = !active.isEmpty() && player != null && player.playing();
            if (connecting) state.status = L.t("Se conectează…");
            else if (state.playing) state.status = L.t("În direct");
            else if (!active.isEmpty() || (station != null && station.url.equals(requested) && player == null)) {
                state.status = PlaybackService.state;
            } else state.status = L.t("Oprit");
            state.signal = "";
            state.spectrumLabel = spectrum.label();
            state.spectrum = spectrum.bands();
            state.readVolume(audio);
            panel.draw(canvas, getWidth(), getHeight(), palette, state);
        }
    }

    private boolean favorite(RadioCatalog.Station station) {
        return RadioLibrary.favorite(this, station.url);
    }

    private void showOptions() {
        RadioCatalog.Station active = directory ? null : stationForUrl(activeUrl());
        RadioCatalog.Station station = active == null ? selectedStation() : active;
        ArrayList<String> labels = new ArrayList<>();
        ArrayList<Runnable> actions = new ArrayList<>();
        addOption(labels, actions, directory ? "Player radio" : "Posturi", new Runnable() { public void run() {
            if (directory) showPlayer(); else showDirectory();
        }});
        addOption(labels, actions, "Caută post", new Runnable() { public void run() { search(); } });
        addOption(labels, actions, "După țară", new Runnable() { public void run() { chooseGroup(true); } });
        addOption(labels, actions, "După gen", new Runnable() { public void run() { chooseGroup(false); } });
        addOption(labels, actions, "Favorite radio", new Runnable() { public void run() {
            clearFilters(); favoritesOnly = true; showDirectory();
        }});
        addOption(labels, actions, "Posturile mele", new Runnable() { public void run() {
            clearFilters(); personalOnly = true; showDirectory();
        }});
        addOption(labels, actions, "Toate posturile", new Runnable() { public void run() {
            clearFilters(); showDirectory();
        }});
        if (station != null) {
            addOption(labels, actions, favorite(station) ? "Elimină favoritul" : "Adaugă la favorite", new Runnable() { public void run() {
                try { RadioLibrary.setFavorite(StreamRadioActivity.this, station.url, !favorite(station)); }
                catch (Exception failure) { problem(failure); }
            }});
            addOption(labels, actions, "Piesa curentă · ICY", new Runnable() { public void run() { readMetadata(station); } });
            if (!station.builtIn) {
                addOption(labels, actions, "Editează postul", new Runnable() { public void run() { editStation(station); } });
                addOption(labels, actions, "Șterge postul", new Runnable() { public void run() { delete(station); } });
            }
        }
        if (PlaybackService.instance != null && !PlaybackService.instance.radioUrl().isEmpty()) {
            addOption(labels, actions, "Oprește radioul", new Runnable() { public void run() { stopRadio(); } });
        }
        addOption(labels, actions, "Adaugă post", new Runnable() { public void run() { editStation(null); } });
        addOption(labels, actions, "Media curentă", new Runnable() { public void run() {
            startActivity(new Intent(StreamRadioActivity.this, NowPlayingActivity.class));
        }});
        addOption(labels, actions, "Radio FM", new Runnable() { public void run() { openFm(); } });
        addOption(labels, actions, "Info / Ajutor", new Runnable() { public void run() {
            ContextHelp.open(StreamRadioActivity.this, "StreamRadioActivity");
        }});
        options(L.t("Opțiuni"), labels.toArray(new String[0]), new Choice() { public void pick(int index) { actions.get(index).run(); } });
    }

    private void addOption(List<String> labels, List<Runnable> actions, String label, Runnable action) {
        labels.add(L.t(label));
        actions.add(action);
    }

    private void readMetadata(RadioCatalog.Station station) {
        directory = false;
        String[] info = {""};
        job(L.t("Citesc metadatele radio"), new Work() { public void run() throws Exception {
            info[0] = IcyMetadata.sample(station.url);
        }}, new Runnable() { public void run() { page(station.name, L.t(info[0]), goHome(), "", null); }});
        back = goHome();
    }

    private void clearFilters() {
        favoritesOnly = personalOnly = false;
        country = genre = query = "";
        selected = -1;
        rows.clear();
    }

    private void chooseGroup(final boolean byCountry) {
        LinkedHashMap<String, Integer> counts = new LinkedHashMap<>();
        for (RadioCatalog.Station station : library) {
            String key = byCountry ? station.country : station.genre;
            if (!key.isEmpty()) counts.put(key, counts.getOrDefault(key, 0) + 1);
        }
        ArrayList<String> keys = new ArrayList<>(counts.keySet());
        ArrayList<String> labels = new ArrayList<>();
        for (Map.Entry<String, Integer> group : counts.entrySet()) {
            String label = byCountry ? RadioCatalog.countryName(group.getKey()) : RadioCatalog.genreName(group.getKey());
            labels.add(label + " · " + group.getValue());
        }
        options(L.t(byCountry ? "După țară" : "După gen"), labels.toArray(new String[0]), new Choice() {
            public void pick(int index) {
                clearFilters();
                if (byCountry) country = keys.get(index);
                else genre = keys.get(index);
                showDirectory();
            }
        });
    }

    private void search() {
        directory = false;
        LinearLayout form = fields(L.t("Caută post"));
        final EditText term = field(form, L.t("Nume sau cifre T9"), query, InputType.TYPE_CLASS_TEXT);
        left = new Runnable() { public void run() {
            clearFilters();
            query = term.getText().toString().trim();
            showDirectory();
        }};
        back = goHome();
        footer(L.t("Caută"), "", L.t("Șterge"));
        term.requestFocus();
    }

    private void editStation(final RadioCatalog.Station station) {
        directory = false;
        edit(L.t(station == null ? "Post nou" : "Editează postul"),
                new String[]{L.t("Nume"), L.t("Adresă directă MP3 / AAC")},
                new String[]{station == null ? "" : station.name, station == null ? "https://" : station.url},
                new Saved() { public void save(String[] values) throws Exception {
                    String url = RadioLibrary.save(StreamRadioActivity.this,
                            station == null ? null : station.url, values[0], values[1]);
                    clearFilters();
                    personalOnly = true;
                    showDirectory();
                    int index = stationIndex(url);
                    if (index >= 0) {
                        selected = index;
                        home();
                    }
                }}, goHome());
    }

    private void delete(final RadioCatalog.Station station) {
        remove(L.t("Ștergi postul?"), new Runnable() { public void run() {
            try { RadioLibrary.delete(StreamRadioActivity.this, station.url); }
            catch (Exception failure) { problem(failure); }
        }});
    }

    private void openFm() {
        if (getIntent().getBooleanExtra(FmActivity.FROM_OTHER_SOURCE, false)) finish();
        else startActivity(new Intent(this, FmActivity.class).putExtra(FmActivity.FROM_OTHER_SOURCE, true));
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (isJackNavigationNoise(event)) return true;
        if (showingPlayer() && dispatchPlayerKey(event)) return true;
        if (directory && event.getKeyCode() == KeyEvent.KEYCODE_POUND) {
            if (event.getAction() == KeyEvent.ACTION_UP) openFm();
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    private boolean dispatchPlayerKey(KeyEvent event) {
        int key = event.getKeyCode();
        boolean pressed = event.getAction() == KeyEvent.ACTION_DOWN;
        switch (key) {
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (pressed) face.changeVolume(key == KeyEvent.KEYCODE_DPAD_UP ? 1 : -1);
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_4:
            case KeyEvent.KEYCODE_6:
                if (pressed && event.getRepeatCount() == 0) {
                    stepStation(key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_4 ? -1 : 1);
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_5:
                if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) togglePlayer();
                return true;
            case KeyEvent.KEYCODE_POUND:
                if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) showDirectory();
                return true;
            default:
                return false;
        }
    }
}
