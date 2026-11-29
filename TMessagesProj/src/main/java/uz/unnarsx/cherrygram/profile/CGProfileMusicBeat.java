package uz.unnarsx.cherrygram.profile;

import android.media.AudioFormat;
import java.nio.ByteBuffer;
import java.util.concurrent.CopyOnWriteArrayList;

/** Small, read-only PCM meter for the profile music visualizer. No buffers or audio leave the player. */
public final class CGProfileMusicBeat {
    interface Listener { void onBeat(float level); }
    private static final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();
    public static final long DISPATCH_DELAY_MS = 60;
    static void subscribe(Listener listener) { listeners.addIfAbsent(listener); }
    static void unsubscribe(Listener listener) { listeners.remove(listener); }
    public static boolean hasListeners() { return !listeners.isEmpty(); }
    public static void dispatch(float beat) { for (Listener l : listeners) l.onBeat(beat); }

    private long reportEveryBytes;
    private long accumulated;
    private float peak;

    public void configure(int sampleRate, int channels, int encoding) {
        reportEveryBytes = encoding == AudioFormat.ENCODING_PCM_16BIT && sampleRate > 0 && channels > 0
                ? Math.max(2L, (long) sampleRate * channels * 2 / 24) : 0;
        accumulated = 0;
        peak = 0;
    }

    public float consume(ByteBuffer pcm) {
        if (pcm == null || reportEveryBytes == 0 || pcm.remaining() < 2) return -1;
        // Absolute reads; never change position, limit or byte order on the audio sink's shared buffer.
        // Include both channels: a fixed stride can completely miss one side of a stereo mix.
        for (int p = pcm.position(); p < pcm.limit() - 1; p += 2) {
            final int sample = (pcm.get(p) & 255) | (pcm.get(p + 1) << 8);
            peak = Math.max(peak, Math.abs(sample) / 32768f);
        }
        accumulated += pcm.remaining();
        if (accumulated < reportEveryBytes) return -1;
        float result = peak;
        accumulated %= reportEveryBytes;
        peak = 0;
        return result;
    }
}
