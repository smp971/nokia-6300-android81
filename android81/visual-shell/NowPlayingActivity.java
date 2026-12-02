package ro.leo.visual;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.media.AudioManager;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import ro.leo.i18n.L;

/** A keypad view of the existing players. Changing tabs does not change the audio source. */
public final class NowPlayingActivity extends LeoActivity {
    private static final int MUSIC = 0, INTERNET = 1, FM = 2, SOURCE_COUNT = 3;
    private static final String[] TABS = L.array(new String[]{"Muzică", "Internet", "Radio FM"});
    private final MusicTransport transport = new MusicTransport();
    private final KeyRelease keys = new KeyRelease();
    private List<RadioCatalog.Station> stations = Collections.emptyList();
    private int source;
    private boolean chosen, preview, previewPlaying;
    private int previewVolume = 6;
    private Dashboard face;
    private LinearLayout tabs;

    private final ScreenTicker ticker = new ScreenTicker(this, new ScreenTicker.Work() {
        @Override public long refresh() {
            updatePanel();
            PlaybackService playing = music();
            return !preview && source == MUSIC && playing != null && playing.playing() ? 1000 : -1;
        }
    }, new Runnable() {
        @Override public void run() { if (face != null) face.spectrum.release(); }
    });

    private final BroadcastReceiver changes = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (RadioLibrary.CHANGED.equals(intent.getAction())) {
                if (source == INTERNET) loadStations();
            } else if (!chosen && !preview) {
                int active = activeSource();
                if (active >= 0 && active != source) {
                    selectSource(active);
                    return;
                }
            }
            ticker.refresh();
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        preview = getIntent().getBooleanExtra("preview", false);
        if (state == null) {
            source = preview ? MUSIC : Math.max(MUSIC, activeSource());
        } else {
            // Legacy saved state used 0 for Music and 1 for FM.
            source = state.getInt("mediaTab", state.getInt("source", 0) == 1 ? FM : MUSIC);
            chosen = state.getBoolean("mediaTabChosen", true);
        }
        begin(L.t("Acum se redă"));
        face = new Dashboard();
        tabs = KeypadTabs.create(this, TABS, source, new Choice() {
            @Override public void pick(int index) { chooseSource(index); }
        }, new Runnable() {
            @Override public void run() { face.requestFocus(); }
        });
        styleTabs();
        root.addView(tabs, new LinearLayout.LayoutParams(-1, -2));
        root.addView(face, new LinearLayout.LayoutParams(-1, 0, 1));
        left = new Runnable() { @Override public void run() { menu(); } };
        updatePanel();
        face.requestFocus();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("mediaTab", source);
        state.putBoolean("mediaTabChosen", chosen);
    }

    @Override protected void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter("ro.leo.visual.MUSIC_CHANGED");
        filter.addAction(FmService.CHANGED);
        filter.addAction(RadioLibrary.CHANGED);
        registerReceiver(changes, filter);
        int active = chosen || preview ? -1 : activeSource();
        if (active >= 0 && active != source) selectSource(active);
        else if (source == INTERNET) loadStations();
        ticker.start();
    }

    @Override protected void onPause() {
        keys.reset();
        transport.reset();
        ticker.stop();
        unregisterReceiver(changes);
        super.onPause();
    }

    @Override void onAppearanceChanged() {
        face.panel.appearance();
        face.invalidate();
    }

    private static PlaybackService music() {
        PlaybackService player = PlaybackService.instance;
        return player != null && player.radioUrl().isEmpty() ? player : null;
    }

    private static PlaybackService internet() {
        PlaybackService player = PlaybackService.instance;
        return player != null && !player.radioUrl().isEmpty() ? player : null;
    }

    private static int activeSource() {
        if (internet() != null) return INTERNET;
        PlaybackService player = music();
        if (player != null && player.playing()) return MUSIC;
        if (FmService.playing || FmService.starting) return FM;
        return -1;
    }

    private void chooseSource(int index) {
        chosen = true;
        selectSource(index);
    }

    private void selectSource(int index) {
        if (source != index) {
            transport.reset();
            source = index;
            if (source == INTERNET) loadStations();
            face.state.refreshVolume();
            styleTabs();
        }
        face.requestFocus();
        ticker.refresh();
    }

    private void styleTabs() {
        for (int i = 0; i < tabs.getChildCount(); i++) {
            TextView tab = (TextView) tabs.getChildAt(i);
            boolean selected = i == source;
            tab.setSelected(selected);
            tab.setHorizontallyScrolling(false);
            UiTypography.fit(tab, 12, selected ? 19 : 16);
            UiChrome.tab(tab, palette, selected, dp(1));
        }
    }

    private void loadStations() {
        if (preview) return;
        try { stations = RadioLibrary.stations(this); }
        catch (Exception unavailable) { stations = Collections.emptyList(); }
    }

    private int stationIndex(String url) {
        for (int i = 0; i < stations.size(); i++) if (stations.get(i).url.equals(url)) return i;
        return -1;
    }

    private void openSource(boolean directory) {
        if (preview) { notice(L.t("DEMO · fără redare audio")); return; }
        Intent target;
        if (source == INTERNET) {
            target = new Intent(this, StreamRadioActivity.class)
                    .putExtra(StreamRadioActivity.EXTRA_DIRECTORY, directory);
        } else if (source == FM) {
            target = new Intent(this, FmActivity.class);
        } else if (directory || music() == null) {
            target = new Intent(this, MusicLibraryActivity.class);
        } else {
            target = new Intent(this, MediaActivity.class).putExtra("now", true);
        }
        startActivity(target);
    }

    private void toggle() {
        if (preview) {
            previewPlaying = !previewPlaying;
        } else if (source == FM) {
            if (FmService.playing || FmService.starting) stopService(new Intent(this, FmService.class));
            else openSource(false);
        } else if (source == INTERNET) {
            PlaybackService player = internet();
            if (player == null) openSource(true);
            else player.stopPlayback();
        } else {
            PlaybackService player = music();
            if (player == null) openSource(true);
            else player.toggle();
        }
        ticker.refresh();
    }

    private void stopSource() {
        if (preview) previewPlaying = false;
        else if (source == FM) stopService(new Intent(this, FmService.class));
        else {
            PlaybackService player = source == INTERNET ? internet() : music();
            if (player != null) player.stopPlayback();
        }
        ticker.refresh();
    }

    private void step(boolean next) {
        if (preview) return;
        if (source == FM) {
            if (FmService.instance != null && FmService.playing) FmService.instance.seek(next);
            else notice(L.t("Pornește radioul din player"));
        } else if (source == INTERNET) {
            PlaybackService player = internet();
            if (player == null || stations.isEmpty()) { openSource(true); return; }
            int current = stationIndex(player.radioUrl());
            int delta = next ? 1 : -1;
            int index = current < 0 ? (next ? 0 : stations.size() - 1)
                    : KeypadTabs.next(current, delta, stations.size());
            if (index != current) PlaybackService.playRadio(this, stations.get(index));
        } else {
            PlaybackService player = music();
            if (player != null) player.next(next);
            else notice(L.t("Alege o piesă din bibliotecă"));
        }
    }

    private void volume(int direction) {
        if (preview) previewVolume = Math.max(0, Math.min(10, previewVolume + direction));
        else if (source == FM) {
            if (FmService.instance != null) FmService.instance.setVolume(FmService.volume + direction * 2);
            else notice(L.t("Pornește radioul pentru volum FM"));
        } else {
            face.audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0);
            face.state.refreshVolume();
        }
        face.invalidate();
    }

    private String action() {
        if (preview) return L.t(previewPlaying ? "Pauză" : "Redă");
        if (source == FM) return L.t(FmService.playing || FmService.starting ? "Oprește" : "Radio FM");
        if (source == INTERNET) return L.t(internet() == null ? "Posturi" : "Oprește");
        PlaybackService player = music();
        return L.t(player == null ? "Bibliotecă" : player.playing() ? "Pauză" : "Redă");
    }

    private void updatePanel() {
        PlaybackService player = source == INTERNET && !preview && uiActive ? internet() : null;
        face.spectrum.update(player != null && player.playing() ? player.audioSession() : 0);
        footer(L.t("Opțiuni"), action(), L.t("Înapoi"));
        face.invalidate();
    }

    private void menu() {
        ArrayList<String> labels = new ArrayList<>();
        ArrayList<Runnable> actions = new ArrayList<>();
        addAction(labels, actions, "Deschide playerul", new Runnable() {
            @Override public void run() { openSource(false); }
        });
        if (source != FM) addAction(labels, actions, source == INTERNET ? "Posturi" : "Bibliotecă", new Runnable() {
            @Override public void run() { openSource(true); }
        });
        addAction(labels, actions, source == MUSIC ? "Piesa anterioară" : "Postul anterior", new Runnable() {
            @Override public void run() { step(false); }
        });
        addAction(labels, actions, source == MUSIC ? "Piesa următoare" : "Postul următor", new Runnable() {
            @Override public void run() { step(true); }
        });
        addAction(labels, actions, "Oprește sursa", new Runnable() {
            @Override public void run() { stopSource(); }
        });
        labels.add(ContextHelp.label());
        actions.add(new Runnable() {
            @Override public void run() { ContextHelp.open(NowPlayingActivity.this, "NowPlayingActivity"); }
        });
        options(TABS[source], labels.toArray(new String[0]), new Choice() {
            @Override public void pick(int index) { actions.get(index).run(); }
        });
    }

    private static void addAction(List<String> labels, List<Runnable> actions, String label, Runnable action) {
        labels.add(L.t(label));
        actions.add(action);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (isJackNavigationNoise(event)) return true;
        int key = event.getKeyCode();
        if (source == MUSIC && transport.seekKey(event, preview ? null : music())) {
            face.invalidate();
            return true;
        }
        switch (key) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_STAR:
                if (keys.accept(event)) chooseSource(KeypadTabs.next(source,
                        key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1, SOURCE_COUNT));
                return true;
            case KeyEvent.KEYCODE_POUND:
                if (keys.accept(event)) openSource(source == INTERNET);
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                if (keys.accept(event)) toggle();
                return true;
            case KeyEvent.KEYCODE_5:
                if (keys.accept(event)) {
                    if (source == MUSIC) stopSource();
                    else toggle();
                }
                return true;
            case KeyEvent.KEYCODE_4:
            case KeyEvent.KEYCODE_6:
                if (keys.accept(event)) step(key == KeyEvent.KEYCODE_6);
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (event.getAction() == KeyEvent.ACTION_DOWN)
                    volume(key == KeyEvent.KEYCODE_DPAD_UP ? 1 : -1);
                return true;
            default:
                return super.dispatchKeyEvent(event);
        }
    }

    private final class Dashboard extends View {
        private final MediaPanel panel = new MediaPanel(NowPlayingActivity.this);
        private final MediaPanel.State state = new MediaPanel.State();
        private final RadioSpectrum spectrum = new RadioSpectrum(this);
        private final AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);

        Dashboard() {
            super(NowPlayingActivity.this);
            setFocusableInTouchMode(true);
            state.bodyOnly = true;
        }

        @Override protected void onDraw(Canvas canvas) {
            state.radio = source == FM;
            state.internet = source == INTERNET;
            state.spectrum = state.internet ? spectrum.bands() : null;
            state.spectrumLabel = state.internet ? spectrum.label() : "";
            state.signal = "";
            state.cover = null;
            if (state.radio) readFm();
            else if (state.internet) readInternet();
            else readMusic();
            if (preview) readPreview();
            panel.draw(canvas, getWidth(), getHeight(), palette, state);
        }

        private void readMusic() {
            if (music() != null) {
                state.readMusic(audio);
                return;
            }
            state.playing = false;
            state.title = L.t("Nicio piesă aleasă");
            state.artist = "";
            state.status = L.t("Oprit");
            state.detail = L.t("Bibliotecă");
            state.position = state.duration = 0;
            state.readVolume(audio);
        }

        private void readInternet() {
            PlaybackService player = internet();
            int index = player == null ? -1 : stationIndex(player.radioUrl());
            RadioCatalog.Station station = index < 0 ? null : stations.get(index);
            state.stationColor = station == null ? palette.accent : station.color;
            state.stationMark = station == null ? "NET" : station.mark;
            state.title = player == null ? L.t("Alege un post") : PlaybackService.title;
            state.detail = station == null ? L.t("Radio Internet") : L.t(station.category);
            state.canStop = player != null;
            state.playing = player != null && player.playing();
            state.status = state.playing ? L.t("În direct")
                    : player == null ? L.t("Oprit") : PlaybackService.state;
            state.readVolume(audio);
        }

        private void readFm() {
            state.title = FmService.stationName.isEmpty() ? L.t("Radio FM") : FmService.stationName;
            state.detail = String.format(Locale.ROOT, "%.1f MHz", FmService.frequency / 1000f);
            state.status = FmService.state;
            state.signal = FmService.scanning ? L.t("Scanare în curs")
                    : FmService.seeking ? L.t("Caută postul…")
                    : FmService.signal <= -128 ? L.t("Semnal indisponibil")
                    : L.t("Semnal · ") + FmService.signal + " dBm";
            state.playing = FmService.playing;
            state.volume = FmService.volume;
            state.volumeMax = 100;
        }

        private void readPreview() {
            state.playing = state.canStop = previewPlaying;
            if (source == MUSIC) {
                state.title = L.t("Lumini de seară");
                state.artist = "Sesiuni";
                state.detail = L.t("Piesa ") + "1 / 1";
                state.position = 85000;
                state.duration = 233000;
            } else if (source == INTERNET) state.title = L.t("Radio Internet");
            else {
                state.title = "RADIO FM";
                state.detail = "101.3 MHz";
                state.signal = L.t("Semnal · demonstrație");
            }
            state.status = L.t("DEMO · fără redare");
            state.volume = source == FM ? previewVolume * 10 : previewVolume;
            state.volumeMax = source == FM ? 100 : 10;
        }
    }
}
