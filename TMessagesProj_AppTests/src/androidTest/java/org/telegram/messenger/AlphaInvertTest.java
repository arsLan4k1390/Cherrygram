package org.telegram.messenger;

import android.graphics.Bitmap;
import android.graphics.Color;

import org.junit.Test;

import java.nio.ByteBuffer;

import static org.junit.Assert.*;

/** Run against both build variants (with and without -PcherryRustPixels=true). */
public class AlphaInvertTest {
    @Test public void jniHandlesBothBitmapFormats() {
        for (Bitmap.Config format : new Bitmap.Config[]{Bitmap.Config.ALPHA_8, Bitmap.Config.ARGB_8888}) {
            Bitmap src = Bitmap.createBitmap(5, 3, format);
            Bitmap dst = Bitmap.createBitmap(5, 3, Bitmap.Config.ARGB_8888);
            try {
                ByteBuffer bytes = ByteBuffer.allocate(src.getByteCount());
                for (int y = 0; y < src.getHeight(); y++) {
                    for (int x = 0; x < src.getWidth(); x++) {
                        int alpha = (y * src.getWidth() + x) * 17;
                        if (format == Bitmap.Config.ALPHA_8) bytes.put(y * src.getRowBytes() + x, (byte) alpha);
                        else src.setPixel(x, y, Color.argb(alpha, 60, 70, 80));
                    }
                }
                if (format == Bitmap.Config.ALPHA_8) src.copyPixelsFromBuffer(bytes);
                assertTrue(Utilities.applyAlphaInvert(src, dst, 127));
                for (int y = 0; y < dst.getHeight(); y++) {
                    for (int x = 0; x < dst.getWidth(); x++) {
                        int alpha = (y * dst.getWidth() + x) * 17;
                        assertEquals(Color.argb(255 - alpha * 127 / 255, 0, 0, 0), dst.getPixel(x, y));
                    }
                }
                assertFalse(Utilities.applyAlphaInvert(dst, dst, 255));
            } finally {
                src.recycle();
                dst.recycle();
            }
        }
    }
}
