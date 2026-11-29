package uz.unnarsx.cherrygram.core.ui.glass;

import org.junit.Test;
import org.telegram.utils.glass.GlassSettings;

import static org.junit.Assert.*;

public class IosGlassMaterialTest {
    @Test public void tintPreservesPaletteAndLegibilityWithoutBackdrop() {
        int base = 0x903c6a80;
        assertEquals(0xff3c6a80, IosGlassMaterial.CLEAR.tint(base, true, false));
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

    @Test public void styleChangesInvalidateTheMaterialSnapshot() {
        GlassSettings before = new GlassSettings(true, true, false);
        GlassSettings after = new GlassSettings(true, true, true);
        assertNotEquals(before, after);
        assertEquals(after, new GlassSettings(true, true, true));
    }
}
