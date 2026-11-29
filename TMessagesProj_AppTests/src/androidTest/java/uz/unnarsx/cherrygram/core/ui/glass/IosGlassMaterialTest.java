package uz.unnarsx.cherrygram.core.ui.glass;

import org.junit.Test;
import org.telegram.utils.glass.GlassSettings;

import static org.junit.Assert.*;

public class IosGlassMaterialTest {
    @Test public void tintPreservesPaletteAndLegibilityWithoutBackdrop() {
        int base = 0x903c6a80;
        int floor = IosGlassMaterial.CLEAR.tint(base, true, false);
        assertEquals(base & 0xffffff, floor & 0xffffff);
        assertTrue((floor >>> 24) > 220 && (floor >>> 24) < 255);
        for (boolean dark : new boolean[]{false, true}) {
            int clear = IosGlassMaterial.CLEAR.tint(base, dark, true);
            int regular = IosGlassMaterial.REGULAR.tint(base, dark, true);
            assertEquals(base & 0xffffff, clear & 0xffffff);
            assertTrue((clear >>> 24) < (regular >>> 24));
            assertTrue((regular >>> 24) < 255);
            assertEquals(0, IosGlassMaterial.REGULAR.tint(0, dark, true));
            assertEquals(0xff617182, IosGlassMaterial.CLEAR.tint(0xff617182, dark, true));
        }
    }

    @Test public void coloredButtonsKeepTheirOwnHueAndNeutralGlassBorrowsTheLocalAccent() {
        int red = 0xffbc2840, blue = 0xff276dc2, neutral = 0x90d8d8d8;
        assertEquals(red, IosGlassMaterial.reflectionTint(red, blue));
        assertEquals(blue, IosGlassMaterial.reflectionTint(blue, red));
        int warm = IosGlassMaterial.reflectionTint(neutral, red);
        int cool = IosGlassMaterial.reflectionTint(neutral, blue);
        assertEquals(neutral >>> 24, warm >>> 24);
        assertNotEquals(warm, cool);
        assertNotEquals(IosGlassMaterial.highlight(warm), IosGlassMaterial.highlight(cool));
        assertNotEquals(IosGlassMaterial.shade(warm), IosGlassMaterial.shade(cool));
        assertNotEquals(IosGlassMaterial.highlight(red), IosGlassMaterial.shade(red));
        assertEquals(neutral, IosGlassMaterial.reflectionTint(neutral, 0));
    }

    @Test public void edgeOnlyMaterialNeverIncreasesTheOpacityOfAnOverlay() {
        for (int alpha = 0; alpha <= 255; alpha++) {
            int color = (alpha << 24) | 0x845963;
            for (boolean blur : new boolean[]{false, true}) {
                assertEquals(color, IosGlassMaterial.OVERLAY.tint(color, true, blur));
                assertEquals(color, IosGlassMaterial.OVERLAY.tint(color, false, blur));
            }
        }
    }

    @Test public void profileLensFollowsBothSwitchesWithoutChangingStockPhotoPolicy() {
        GlassSettings stock = new GlassSettings(false, true, false);
        assertTrue(stock.allowsCapture(true));
        assertFalse(stock.allowsCapture(false));
        assertFalse(stock.allowsRefraction(false, true));
        assertTrue(stock.allowsRefraction(true, false));
        for (boolean blur : new boolean[]{false, true}) {
            for (boolean liquid : new boolean[]{false, true}) {
                GlassSettings ios = new GlassSettings(blur, liquid, true);
                assertEquals(blur, ios.allowsCapture(true));
                assertEquals(blur && liquid, ios.allowsRefraction(false, true));
                assertEquals(blur && liquid, ios.allowsRefraction(true, false));
                assertFalse(ios.allowsRefraction(false, false));
            }
        }
    }

    @Test public void styleChangesInvalidateTheMaterialSnapshot() {
        GlassSettings before = new GlassSettings(true, true, false);
        GlassSettings after = new GlassSettings(true, true, true);
        assertNotEquals(before, after);
        assertEquals(after, new GlassSettings(true, true, true));
    }
}
