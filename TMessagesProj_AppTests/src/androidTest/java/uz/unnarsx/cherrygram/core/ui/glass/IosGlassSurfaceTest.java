package uz.unnarsx.cherrygram.core.ui.glass;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;

import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.telegram.ui.ActionBar.MessageDrawable;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.utils.glass.GlassEngine;

import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;

import static org.junit.Assert.*;

/** Software path: the same drawable survives a style change and ThemeBind-style in-place recoloring. */
public class IosGlassSurfaceTest {
    private static Bitmap render(Drawable drawable) {
        return render(drawable, 120, 48);
    }

    private static Bitmap render(Drawable drawable, int w, int h) {
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        drawable.setBounds(0, 0, w, h);
        drawable.draw(new Canvas(bitmap));
        return bitmap;
    }

    private static void setStyle(boolean enabled) {
        CherrygramAppearanceConfig.INSTANCE.setIosGlass(enabled);
        GlassEngine.getCurrentGlassSettings();
    }

    @Test public void neutralButtonRereadsItsLocalAccentButSaturatedFillKeepsItsHue() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            class Accent implements Theme.ResourcesProvider {
                int color;
                @Override public int getColor(int key) { return color; }
                @Override public boolean isCompactMode() { return false; }
            }
            Accent local = new Accent();
            boolean original = CherrygramAppearanceConfig.INSTANCE.getIosGlass();
            int glare = CherrygramAppearanceConfig.INSTANCE.getGlareEffectsType();
            try {
                setStyle(true);
                CherrygramAppearanceConfig.INSTANCE.setGlareEffectsType(CherrygramAppearanceConfig.GLARE_EFFECTS_DEFAULT);
                Drawable neutral = Theme.createGlassButtonDrawable(12, 12, 0xffdddddd, local);
                Drawable green = Theme.createGlassButtonDrawable(12, 12, 0xff29956b, local);
                local.color = 0xffed304f;
                Bitmap warm = render(neutral), firstGreen = render(green);
                local.color = 0xff086fde;
                assertFalse(warm.sameAs(render(neutral)));
                assertTrue(firstGreen.sameAs(render(green)));
            } finally {
                CherrygramAppearanceConfig.INSTANCE.setGlareEffectsType(glare);
                setStyle(original);
            }
        });
    }

    @Test public void bubbleCacheRespondsToStyleAndGlareWithoutRecoloringTheCenter() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            boolean original = CherrygramAppearanceConfig.INSTANCE.getIosGlass();
            int glare = CherrygramAppearanceConfig.INSTANCE.getGlareEffectsType();
            try {
                MessageDrawable bubble = new MessageDrawable(MessageDrawable.TYPE_TEXT, true, false);
                bubble.overrideColor = 0xff32875d;
                bubble.shadow = false;
                setStyle(false);
                Bitmap flat = render(bubble, 320, 160);
                assertEquals((int) bubble.overrideColor, flat.getPixel(160, 80));
                setStyle(true);
                CherrygramAppearanceConfig.INSTANCE.setGlareEffectsType(CherrygramAppearanceConfig.GLARE_EFFECTS_DEFAULT);
                Bitmap glass = render(bubble, 320, 160);
                assertFalse(flat.sameAs(glass));
                assertEquals(flat.getPixel(160, 80), glass.getPixel(160, 80));
                assertEquals(0, glass.getPixel(0, 0));
                CherrygramAppearanceConfig.INSTANCE.setGlareEffectsType(CherrygramAppearanceConfig.GLARE_EFFECTS_DISABLE);
                assertTrue(flat.sameAs(render(bubble, 320, 160)));
            } finally {
                CherrygramAppearanceConfig.INSTANCE.setGlareEffectsType(glare);
                setStyle(original);
            }
        });
    }

    @Test public void filledSelectorTracksColorAndNeverPaintsItsMaskOrTransparentHitArea() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            boolean original = CherrygramAppearanceConfig.INSTANCE.getIosGlass();
            int glare = CherrygramAppearanceConfig.INSTANCE.getGlareEffectsType();
            try {
                CherrygramAppearanceConfig.INSTANCE.setGlareEffectsType(CherrygramAppearanceConfig.GLARE_EFFECTS_DEFAULT);
                setStyle(false);
                int red = 0xffbb2445, teal = 0xff169781;
                RippleDrawable selector = (RippleDrawable) Theme.createSimpleSelectorRoundRectDrawable(16, red, 0x33000000);
                Drawable mask = selector.findDrawableByLayerId(android.R.id.mask);
                assertNotNull(mask);
                Bitmap flat = render(selector);
                assertEquals(red, flat.getPixel(60, 24));

                setStyle(true);
                Bitmap glass = render(selector);
                assertFalse(flat.sameAs(glass));
                assertEquals(0, glass.getPixel(0, 0));
                int center = glass.getPixel(60, 24);
                assertTrue(Color.red(center) > Color.green(center));
                Theme.setSelectorDrawableColor(selector, teal, false);
                center = render(selector).getPixel(60, 24);
                assertTrue(Color.green(center) > Color.red(center));
                assertSame(mask, selector.findDrawableByLayerId(android.R.id.mask));

                Theme.setSelectorDrawableColor(selector, Color.TRANSPARENT, false);
                assertTrue(Bitmap.createBitmap(120, 48, Bitmap.Config.ARGB_8888).sameAs(render(selector)));
                Theme.setSelectorDrawableColor(selector, red, false);
                setStyle(false);
                assertTrue(flat.sameAs(render(selector)));
            } finally {
                CherrygramAppearanceConfig.INSTANCE.setGlareEffectsType(glare);
                setStyle(original);
            }
        });
    }
}
