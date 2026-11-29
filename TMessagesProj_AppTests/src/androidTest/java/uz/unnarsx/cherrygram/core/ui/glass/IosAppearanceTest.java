package uz.unnarsx.cherrygram.core.ui.glass;

import org.junit.Test;
import org.telegram.utils.glass.GlassSettings;

import static org.junit.Assert.*;

public class IosAppearanceTest {
    @Test public void resolvesAllTiersWithoutOverridingStockPreferences() {
        for (int api : new int[]{24, 30, 31, 32, 33, 36}) {
            for (boolean saver : new boolean[]{false, true}) {
                for (boolean blur : new boolean[]{false, true}) {
                    for (boolean lens : new boolean[]{false, true}) {
                        GlassSettings s = GlassSettings.resolve(null, true, api, saver, blur, lens);
                        assertEquals(api >= 31 && blur && !saver, s.allowsCapture(true));
                        assertEquals(api >= 33 && blur && lens && !saver, s.allowsRefraction(false, true));
                        assertSame(s, GlassSettings.resolve(s, true, api, saver, blur, lens));
                        GlassSettings stock = GlassSettings.resolve(s, false, api, saver, blur, lens);
                        assertNotSame(s, stock);
                        assertEquals(blur, stock.isBlurEnabled);
                        assertEquals(lens, stock.isLiquidGlassEnabled);
                    }
                }
            }
        }
    }

    @Test public void scrollNeverGrowsPastTheTitleBudget() {
        assertEquals(0f, IosGlassHeader.fraction(-7, 64), 0f);
        assertEquals(.5f, IosGlassHeader.fraction(32, 64), 0f);
        assertEquals(1f, IosGlassHeader.fraction(640, 64), 0f);
        assertEquals(0, IosGlassHeader.titleWidth(-18));
        assertTrue(IosGlassHeader.titleWidth(210) * 1.38f <= 210);
    }

    @Test public void fastDisplayDoesNotResampleTheGlintEveryFrame() {
        IosGlassMotion.LightClock clock = new IosGlassMotion.LightClock();
        assertEquals(.1f, clock.sample(.1f, 0), 0f);
        assertEquals(.1f, clock.sample(.2f, 8_333_333L), 0f);
        assertEquals(.3f, clock.sample(.3f, 16_666_667L), 0f);
        clock.reset();
        assertEquals(0f, clock.sample(0f, 17_000_000L), 0f);
    }
}
