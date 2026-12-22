/**
 * This is the source code of Cherrygram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 */

package uz.unnarsx.cherrygram.profile;

import androidx.media3.common.C;

import java.nio.ByteBuffer;
import java.util.concurrent.CopyOnWriteArrayList;

public final class CGProfileMusicBeat {

    public static final int DISPATCH_DELAY_MS = 500;

    private static final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();

    private float[] previous, high, low1, low2, low3, low4;
    private int channels, sampleBytes, windowSize, windowFrames, cooldown;
    private boolean floatingPoint, armed;
    private float highCoefficient, lowCoefficient;
    private float fast, average, peak, pulse;
    private double energy;

    public static void addListener(Listener listener) {
        listeners.addIfAbsent(listener);
    }

    public static void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    public static boolean hasListeners() {
        return !listeners.isEmpty();
    }

    public static void dispatch(float level) {
        final float clamped = Float.isFinite(level) ? Math.max(0f, Math.min(1f, level)) : 0f;
        for (Listener listener : listeners) {
            listener.onMusicBeat(clamped);
        }
    }

    public void configure(int sampleRate, int channelCount, int encoding) {
        switch (encoding) {
            case C.ENCODING_PCM_8BIT: sampleBytes = 1; break;
            case C.ENCODING_PCM_16BIT: sampleBytes = 2; break;
            case C.ENCODING_PCM_24BIT: sampleBytes = 3; break;
            case C.ENCODING_PCM_32BIT:
            case C.ENCODING_PCM_FLOAT: sampleBytes = 4; break;
            default: sampleBytes = 0; break;
        }
        floatingPoint = encoding == C.ENCODING_PCM_FLOAT;
        channels = sampleRate > 0 && channelCount > 0 && channelCount <= 8 ? channelCount : 0;

        final int rate = Math.max(1, sampleRate);
        windowSize = Math.max(1, rate / 100);
        highCoefficient = (float) Math.exp(-2 * Math.PI * 30 / rate);
        lowCoefficient = 1f - (float) Math.exp(-2 * Math.PI * 160 / rate);
        previous = new float[channels];
        high = new float[channels];
        low1 = new float[channels];
        low2 = new float[channels];
        low3 = new float[channels];
        low4 = new float[channels];
        windowFrames = cooldown = 0;
        energy = 0;
        fast = average = pulse = 0f;
        peak = 0.03f;
        armed = true;
    }

    public float consume(ByteBuffer buffer) {
        final int frameSize = channels * sampleBytes;
        if (frameSize == 0) return -1f;
        float strongest = -1f;
        final int end = buffer.limit() - frameSize;
        for (int position = buffer.position(); position <= end; position += frameSize) {
            double frameEnergy = 0;
            for (int channel = 0; channel < channels; channel++) {
                final int offset = position + channel * sampleBytes;
                int value = 0;
                for (int b = 0; b < sampleBytes; b++) {
                    value |= (buffer.get(offset + b) & 255) << (b * 8);
                }
                float sample;
                if (floatingPoint) sample = Float.intBitsToFloat(value);
                else if (sampleBytes == 1) sample = (value - 128) / 128f;
                else sample = (value << (32 - sampleBytes * 8)) / 2147483648f;
                if (!Float.isFinite(sample)) sample = 0f;
                sample = Math.max(-1f, Math.min(1f, sample));

                high[channel] = highCoefficient * (high[channel] + sample - previous[channel]);
                previous[channel] = sample;
                low1[channel] += lowCoefficient * (high[channel] - low1[channel]);
                low2[channel] += lowCoefficient * (low1[channel] - low2[channel]);
                low3[channel] += lowCoefficient * (low2[channel] - low3[channel]);
                low4[channel] += lowCoefficient * (low3[channel] - low4[channel]);
                frameEnergy += low4[channel] * low4[channel];
            }
            energy += frameEnergy / channels;
            if (++windowFrames == windowSize) {
                strongest = Math.max(strongest, finishWindow());
                energy = 0;
                windowFrames = 0;
            }
        }
        return strongest;
    }

    private float finishWindow() {
        final float rms = (float) Math.sqrt(energy / windowSize);
        final float previousFast = fast;
        fast += (rms - fast) * 0.5f;
        average += (fast - average) * 0.04f;
        peak = Math.max(fast, peak * 0.995f);
        pulse *= 0.90f;
        if (pulse < 0.001f) pulse = 0f;
        if (cooldown > 0) cooldown--;
        if (fast < Math.max(0.003f, average * 1.1f)) armed = true;
        if (armed && cooldown == 0 && fast > Math.max(0.0045f, average * 1.5f)
                && fast - previousFast > Math.max(0.0008f, peak * 0.025f)) {
            pulse = Math.min(1f, 0.65f + (fast - average) / Math.max(0.02f, peak));
            cooldown = 13;
            armed = false;
        }
        return pulse;
    }

    public interface Listener {
        void onMusicBeat(float level);
    }

}