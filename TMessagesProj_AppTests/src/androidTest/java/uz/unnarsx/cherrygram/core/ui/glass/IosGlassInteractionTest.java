package uz.unnarsx.cherrygram.core.ui.glass;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.OvalShape;

import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LoadingDrawable;
import org.telegram.utils.glass.GlassEngine;

import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

public class IosGlassInteractionTest {
    private static void style(boolean enabled) {
        CherrygramAppearanceConfig.INSTANCE.setIosGlass(enabled);
        GlassEngine.getCurrentGlassSettings();
    }

    private static void withMovingLight(Runnable test) {
        assumeTrue("Motion is disabled on this device", IosGlassMotion.motionAllowed());
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            boolean before = CherrygramAppearanceConfig.INSTANCE.getIosGlass();
            int glare = CherrygramAppearanceConfig.INSTANCE.getGlareEffectsType();
            try {
                style(true);
                CherrygramAppearanceConfig.INSTANCE.setGlareEffectsType(CherrygramAppearanceConfig.GLARE_EFFECTS_DEFAULT);
                test.run();
            } finally {
                CherrygramAppearanceConfig.INSTANCE.setGlareEffectsType(glare);
                style(before);
            }
        });
    }

    private static Bitmap render(Drawable d) {
        Bitmap bitmap = Bitmap.createBitmap(128, 56, Bitmap.Config.ARGB_8888);
        d.draw(new Canvas(bitmap));
        return bitmap;
    }

    private static final Drawable.Callback HOST = new Drawable.Callback() {
        public void invalidateDrawable(Drawable who) {}
        public void scheduleDrawable(Drawable who, Runnable what, long when) {}
        public void unscheduleDrawable(Drawable who, Runnable what) {}
    };

    @Test public void pressedLightStaysInsideInsetMaskAndCanBeRemovedWithoutReplacingTheRipple() {
        withMovingLight(() -> {
            Drawable d = Theme.createInsetRoundRectDrawable(0x88687182, 12f, 8, 4);
            d.setCallback(HOST);
            d.setBounds(4, 2, 124, 54);
            d.setHotspot(32, 24);
            d.setState(new int[]{android.R.attr.state_enabled, android.R.attr.state_pressed});
            d.jumpToCurrentState();
            Bitmap lit = render(d);
            style(false);
            Bitmap nativeRipple = render(d);
            assertFalse(nativeRipple.sameAs(lit));
            assertEquals(0, lit.getPixel(8, 24));   // inside the view, outside the inset mask
            assertEquals(0, lit.getPixel(12, 6));   // transparent rounded corner
            d.setState(new int[]{});
            d.jumpToCurrentState();
            d.setCallback(null);
        });
    }

    @Test public void transparentShapeMaskDoesNotAcquireAPressedHighlight() {
        withMovingLight(() -> {
            ShapeDrawable mask = new ShapeDrawable(new OvalShape());
            mask.setAlpha(0);
            IosGlassRipple d = new IosGlassRipple(ColorStateList.valueOf(0x88ff0000), null, mask);
            d.setCallback(HOST);
            d.setBounds(4, 2, 124, 54);
            d.setState(new int[]{android.R.attr.state_enabled, android.R.attr.state_pressed});
            d.jumpToCurrentState();
            Bitmap lit = render(d);
            style(false);
            assertTrue(lit.sameAs(render(d)));
            d.setState(new int[]{});
            d.jumpToCurrentState();
            d.setCallback(null);
        });
    }

    @Test public void loadingKeepsItsCustomPathAndRestoresItsOriginalShaderOnTheSameDrawable() {
        withMovingLight(() -> {
            LoadingDrawable loading = new LoadingDrawable(0x204d768b, 0xb06faff0);
            loading.setBounds(2, 2, 126, 54);
            loading.setSpeed(0f);
            Path path = new Path();
            path.moveTo(12, 48); path.lineTo(64, 4); path.lineTo(116, 48); path.close();
            loading.usePath(path);
            style(false);
            Bitmap flat = render(loading);
            style(true);
            Bitmap glass = render(loading);
            assertFalse(flat.sameAs(glass));
            assertEquals(0, glass.getPixel(16, 12));
            style(false);
            assertTrue(flat.sameAs(render(loading)));
        });
    }
}
