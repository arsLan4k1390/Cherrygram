package uz.unnarsx.cherrygram.profile;

import android.media.AudioFormat;

import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.Assert.*;

public class CGProfileMusicBeatTest {
    @Test public void peakMeterReadsSignedPcmWithoutMovingThePlayerBuffer() {
        CGProfileMusicBeat meter = new CGProfileMusicBeat();
        meter.configure(48000, 2, AudioFormat.ENCODING_PCM_16BIT);
        ByteBuffer pcm = ByteBuffer.allocate(8004).order(ByteOrder.LITTLE_ENDIAN);
        pcm.position(2).limit(8002);
        pcm.putShort(4, Short.MIN_VALUE); // right channel only
        ByteBuffer shared = pcm.asReadOnlyBuffer().order(ByteOrder.BIG_ENDIAN);
        assertEquals(1f, meter.consume(shared), 0f);
        assertEquals(2, shared.position());
        assertEquals(8002, shared.limit());
        assertEquals(ByteOrder.BIG_ENDIAN, shared.order());
        pcm.putShort(4, (short) 0);
        assertEquals(0f, meter.consume(shared), 0f);
    }

    @Test public void shortOrUnsupportedAudioDoesNotEmitSpuriousBeats() {
        CGProfileMusicBeat meter = new CGProfileMusicBeat();
        ByteBuffer pcm = ByteBuffer.allocate(32);
        meter.configure(48000, 2, AudioFormat.ENCODING_PCM_16BIT);
        assertEquals(-1f, meter.consume(pcm), 0f);
        meter.configure(48000, 2, AudioFormat.ENCODING_PCM_FLOAT);
        assertEquals(-1f, meter.consume(ByteBuffer.allocate(16000)), 0f);
        assertEquals(-1f, meter.consume(null), 0f);
    }
}
