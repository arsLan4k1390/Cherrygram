package ru.stuffygram.messenger.profile;

import java.nio.ByteBuffer;

/** No-op audio beat detector when the optional profile music effects are not bundled. */
public class CGProfileMusicBeat {

    public static final long DISPATCH_DELAY_MS = 0L;

    public void configure(int sampleRateHz, int channelCount, int encoding) {
        // Optional beat analysis is disabled.
    }

    public float consume(ByteBuffer buffer) {
        return -1f;
    }

    public static boolean hasListeners() {
        return false;
    }

    public static void dispatch(float beat) {
        // There are no profile-music listeners in the fallback.
    }
}
