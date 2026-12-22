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

package uz.unnarsx.cherrygram.camera.roundvideo;

import android.media.MediaCodec;
import android.media.MediaFormat;
import android.os.Bundle;

import org.telegram.messenger.FileLog;

public class RoundVideoBitrateLimiter {

    private static final long WINDOW_US = 1_000_000;
    private static final int UNKNOWN_AUDIO_BITRATE = 256_000;
    private static final int MAX_COPIED_AUDIO_BITRATE = 160_000;

    private final int maxBitrate;
    private final long durationUs;
    private final long maxVideoBytes;

    private int bitrate;
    private float excess = 1f;

    private long firstFrameUs = -1;
    private long windowStartUs;
    private long windowBytes;
    private long writtenBytes;

    public RoundVideoBitrateLimiter(int bitrate, long durationUs, MediaFormat audioFormat) {
        this.bitrate = maxBitrate = bitrate;
        this.durationUs = durationUs;
        maxVideoBytes = RoundVideoCrop.MAX_FILE_SIZE * 95 / 100 - (audioFormat != null ? getAudioBitrate(audioFormat) : 0) / 8 * durationUs / 1_000_000;
    }

    public static boolean needEncodeAudio(MediaFormat format) {
        return getAudioBitrate(format) > MAX_COPIED_AUDIO_BITRATE && format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) <= 2;
    }

    private static int getAudioBitrate(MediaFormat format) {
        return format.containsKey(MediaFormat.KEY_BIT_RATE) ? format.getInteger(MediaFormat.KEY_BIT_RATE) : UNKNOWN_AUDIO_BITRATE;
    }

    public void onFrameEncoded(MediaCodec encoder, int size, long timeUs) {
        if (firstFrameUs < 0) {
            firstFrameUs = windowStartUs = timeUs;
        }
        long windowUs = timeUs - windowStartUs;
        if (windowUs >= WINDOW_US) {
            float windowBitrate = windowBytes * 8f * 1_000_000 / windowUs;
            excess = Math.max(1f, (excess + windowBitrate / bitrate) / 2f);

            long leftUs = Math.max(WINDOW_US, durationUs - (timeUs - firstFrameUs));
            float allowedBitrate = Math.max(0, maxVideoBytes - writtenBytes) * 8f * 1_000_000 / leftUs;
            int newBitrate = (int) Math.max(maxBitrate / 5f, Math.min(maxBitrate, allowedBitrate / excess));
            if (Math.abs(newBitrate - bitrate) > bitrate / 50) {
                bitrate = newBitrate;
                try {
                    Bundle params = new Bundle();
                    params.putInt(MediaCodec.PARAMETER_KEY_VIDEO_BITRATE, bitrate);
                    encoder.setParameters(params);
                } catch (Exception e) {
                    FileLog.e(e);
                }
            }
            windowStartUs = timeUs;
            windowBytes = 0;
        }
        windowBytes += size;
        writtenBytes += size;
    }

}
