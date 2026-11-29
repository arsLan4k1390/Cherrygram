package uz.unnarsx.cherrygram.core.ui.glass;

import org.junit.Test;
import static org.junit.Assert.*;

public class IphoneMotionTest {
    @Test public void springAndDimUsePhoneUnits() {
        assertEquals(438.65f, IphoneMotion.NAV_K, .02f);
        assertEquals(6168.5f, IphoneMotion.TRACK_K, .1f);
        assertEquals(26, IphoneMotion.dimAlpha(-.1f));
        assertEquals(13, IphoneMotion.dimAlpha(.5f));
        assertEquals(0, IphoneMotion.dimAlpha(1.2f));
        assertEquals(0f, IphoneMotion.CONTEXT.getInterpolation(0), 0);
        assertEquals(1f, IphoneMotion.CONTEXT.getInterpolation(1), 0);
    }

    @Test public void projectionFinishesAFlickAndCancelsAReversingDrag() {
        var fast = new IphoneMotion.Swipe(390, 1);
        fast.sample(0, 5, 740, true);
        fast.sample(16, 24, 800, true);
        fast.sample(32, 35, 820, false);
        assertTrue(fast.finishes());
        assertEquals(820 * 4.25f, fast.releaseVelocity(10), .001f);
        var reverse = new IphoneMotion.Swipe(390, 1);
        reverse.sample(0, 270, -400, true);
        reverse.sample(16, 253, -600, true);
        reverse.sample(32, 242, -710, false);
        assertFalse(reverse.finishes());
        var tap = new IphoneMotion.Swipe(780, 2);
        tap.sample(0, 12, 200, true);
        assertFalse(tap.finishes());
        tap.sample(1, 800, 1500, false);
        assertEquals(1f, tap.target(), 0);
    }

    @Test public void regularTabWidthsFillExactlyAndIgnoreHiddenTabs() {
        int[] widths = new int[4];
        IphoneMotion.tabWidths(new float[]{55, -1, 55, 60}, 4, 200, widths);
        assertArrayEquals(new int[]{67, 0, 66, 67}, widths);
        IphoneMotion.tabWidths(new float[]{90, -1, 30, 30}, 4, 130, widths);
        assertArrayEquals(new int[]{78, 0, 26, 26}, widths);
        IphoneMotion.tabWidths(new float[]{-1, -1, -1, -1}, 4, 0, widths);
        assertArrayEquals(new int[4], widths);
    }

    @Test public void sheetReleaseUsesDistanceOrAPositiveDownwardFling() {
        assertFalse(IphoneMotion.dismissSheet(0, 420, 1200, 2));
        assertFalse(IphoneMotion.dismissSheet(41, 420, 580, 2));
        assertTrue(IphoneMotion.dismissSheet(15, 420, 700, 2));
        assertTrue(IphoneMotion.dismissSheet(42, 420, 0, 2));
        for (float v : new float[]{0, 1, 10, 100}) {
            var curve = IphoneMotion.sheetRelease(v);
            assertEquals(0, curve.getInterpolation(0), 0);
            assertEquals(1, curve.getInterpolation(1), 0);
            for (int i = 1; i < 100; i++) {
                float p = curve.getInterpolation(i / 100f);
                assertTrue(p >= 0 && p <= 1);
            }
        }
    }
}
