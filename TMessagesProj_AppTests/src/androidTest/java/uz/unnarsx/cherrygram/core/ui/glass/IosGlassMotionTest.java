package uz.unnarsx.cherrygram.core.ui.glass;

import org.junit.Test;

import static org.junit.Assert.*;

public class IosGlassMotionTest {
    @Test public void compressionIsContinuousAndBothAxesMeetAtTheOriginalScale() {
        for (boolean lateral : new boolean[]{true, false}) {
            float last = 0f;
            assertEquals(0f, IosGlassMotion.compress(0f, lateral), 0f);
            for (int i = 1; i <= 100; i++) {
                float p = IosGlassMotion.compress(i / 100f, lateral);
                assertTrue(p >= last && p <= 1f);
                last = p;
            }
            assertEquals(1f, last, 0f);
        }
        assertTrue(IosGlassMotion.compress(.3f, true) < IosGlassMotion.compress(.3f, false));
    }

    @Test public void releaseIsBoundedEvenForButtonsWithLargeCustomTension() {
        for (float tension : new float[]{0f, 1.5f, 5f, 40f}) {
            assertEquals(0f, IosGlassMotion.relax(0f, tension), 0f);
            assertEquals(1f, IosGlassMotion.relax(1f, tension), 0f);
            for (int i = 0; i <= 100; i++) {
                float p = IosGlassMotion.relax(i / 100f, tension);
                assertTrue(p >= 0f && p <= 1.1f);
                if (tension == 0f) assertTrue(p <= 1f);
            }
        }
    }

    @Test public void liveLensHasBoundedOpticalStatesAndRestoresTheExactRestingIndex() {
        float last = IosGlassMaterial.lensIndex(0f);
        assertEquals(1.43f, last, 0f);
        int changes = 0;
        for (int i = 0; i <= 100; i++) {
            float index = IosGlassMaterial.lensIndex(i / 100f);
            if (index != last) { assertTrue(last - index > .01f); changes++; }
            last = index;
        }
        assertEquals(4, changes);
        assertTrue(last > 1f);
        assertEquals(last, IosGlassMaterial.lensIndex(1.2f), 0f);
        assertEquals(1.43f, IosGlassMaterial.lensIndex(-.1f), 0f);
    }

    @Test public void shimmerCrestPreservesCallerOpacityIncludingInvisibleStops() {
        for (int alpha = 0; alpha <= 255; alpha++) {
            int c = alpha << 24 | 0x2061b0;
            int lit = IosGlassMaterial.glint(c);
            assertEquals(alpha, lit >>> 24);
            assertTrue((lit & 0xff) > ((lit >> 8) & 0xff));
            assertTrue((lit & 0xff) >= (c & 0xff));
        }
    }
}
