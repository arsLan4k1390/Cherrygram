package uz.unnarsx.cherrygram.core.ui.glass;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Build;

import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.telegram.messenger.R;
import org.telegram.ui.Components.blur3.IosBackdropBlur;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundProviderBuilder;
import org.telegram.utils.glass.source.GlassSourceEmpty;

import uz.unnarsx.cherrygram.core.icons.icon_replaces.IosIconReplace;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

public class IosAppearanceDeviceTest {
    @Test public void outlinePackInflatesAndPreservesUnmappedIds() {
        Context c = InstrumentationRegistry.getInstrumentation().getTargetContext();
        IosIconReplace pack = new IosIconReplace();
        assertEquals(R.drawable.cg_ios_chat, pack.wrap(R.drawable.msg_viewchats));
        assertEquals(R.drawable.cg_ios_search, pack.wrap(R.drawable.outline_header_search));
        assertEquals(R.drawable.telegram_logo_2, pack.wrap(R.drawable.telegram_logo_2));
        for (Integer id : pack.getReplaces().values()) {
            Drawable d = c.getDrawable(id);
            assertNotNull(d);
            assertTrue(d.getIntrinsicWidth() > 0);
            assertEquals(d.getIntrinsicWidth(), d.getIntrinsicHeight());
        }
    }

    @Test public void capsuleUsesFillNotTheShadowGutter() {
        BlurredBackgroundDrawable d = new BlurredBackgroundDrawable(GlassSourceEmpty.INSTANCE);
        d.setColorProvider(new BlurredBackgroundProviderBuilder(null).setIosMaterial(IosGlassMaterial.REGULAR)
                .setBackgroundColor((p, dark) -> Color.WHITE).setShadowLayer(0, 0, 0).setStrokeWidth(0, 0).build());
        d.setPadding(5);
        d.useCapsuleRadius();
        d.setBounds(0, 0, 96, 50);
        Bitmap b = Bitmap.createBitmap(96, 50, Bitmap.Config.ARGB_8888);
        d.draw(new Canvas(b));
        assertEquals(0, b.getPixel(5, 5));
        assertEquals(0, b.getPixel(47, 2));
        assertTrue(Color.alpha(b.getPixel(47, 25)) > 240);
        assertFalse(d.shouldHaveDisplayList());
    }

    @Test public void compiledSeparableEffectIsReusable() {
        assumeTrue(Build.VERSION.SDK_INT >= 33);
        assertSame(IosBackdropBlur.create(2, 2, true), IosBackdropBlur.create(2, 2, true));
        assertNotNull(IosBackdropBlur.create(2, 2, false));
    }
}
