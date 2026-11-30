package ro.leo.visual;

/** Project the positive-frequency bins onto twelve display bands. */
final class AudioSpectrum {
    static final int BANDS = 12;

    static void read(byte[] fft, float[] levels) {
        int bins = fft.length / 2 - 2;
        int scale = levels.length * levels.length;
        for (int i = 0; i < levels.length; i++) {
            int low = 1 + i * i * bins / scale;
            int high = Math.max(low + 1, 1 + (i + 1) * (i + 1) * bins / scale);
            double peak = 0;
            for (int bin = low; bin < high && 2 * bin + 1 < fft.length; bin++) {
                peak = Math.max(peak, Math.hypot(fft[2 * bin], fft[2 * bin + 1]));
            }
            levels[i] = (float) Math.min(1, Math.log1p(peak) / Math.log(128));
        }
    }

    private AudioSpectrum() {}
}
