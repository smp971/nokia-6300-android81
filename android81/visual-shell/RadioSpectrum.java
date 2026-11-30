package ro.leo.visual;

import android.media.audiofx.Visualizer;
import android.view.View;
import java.util.Arrays;
import ro.leo.i18n.L;

/** FFT from the active Internet radio playback session. Lives with the player view. */
final class RadioSpectrum {
    private final View view;
    private final float[] values = new float[AudioSpectrum.BANDS];
    private Visualizer capture;
    private int session;
    private boolean received, unavailable;

    RadioSpectrum(View view) {
        this.view = view;
    }

    void update(int wanted) {
        if (wanted == session) return;
        release();
        if (wanted <= 0) return;
        session = wanted;
        try {
            capture = new Visualizer(wanted);
            requireSuccess(capture.setCaptureSize(256));
            requireSuccess(capture.setDataCaptureListener(new Visualizer.OnDataCaptureListener() {
                @Override public void onFftDataCapture(Visualizer source, byte[] fft, int rate) {
                    if (source != capture) return;
                    AudioSpectrum.read(fft, values);
                    received = true;
                    view.postInvalidateOnAnimation();
                }

                @Override public void onWaveFormDataCapture(Visualizer source, byte[] data, int rate) {}
            }, Math.min(8000, Visualizer.getMaxCaptureRate()), false, true));
            requireSuccess(capture.setEnabled(true));
        } catch (RuntimeException unavailableRoute) {
            release();
            session = wanted;
            unavailable = true;
        }
    }

    private static void requireSuccess(int result) {
        if (result != Visualizer.SUCCESS) throw new IllegalStateException("Audio spectrum unavailable");
    }

    float[] bands() { return values; }

    String label() {
        if (unavailable) return L.t("Spectru indisponibil");
        return L.t(received ? "Spectru · live" : "Spectru · în așteptare");
    }

    void release() {
        Visualizer previous = capture;
        capture = null;
        if (previous != null) {
            try { previous.release(); } catch (RuntimeException ignored) {}
        }
        session = 0;
        received = unavailable = false;
        Arrays.fill(values, 0);
    }
}
