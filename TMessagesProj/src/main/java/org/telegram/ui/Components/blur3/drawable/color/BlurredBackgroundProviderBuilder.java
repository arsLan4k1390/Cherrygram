package org.telegram.ui.Components.blur3.drawable.color;

import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.os.Build;
import androidx.annotation.ColorInt;
import org.telegram.utils.glass.GlassEngine;
import org.telegram.utils.glass.GlassSettings;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Stories.DarkThemeResourceProvider;

import uz.unnarsx.cherrygram.core.ui.glass.IosGlassMaterial;
import uz.unnarsx.cherrygram.core.ui.glass.IosGlassSurface;

public class BlurredBackgroundProviderBuilder implements BlurredBackgroundProvider {
    private final Theme.ResourcesProvider resourcesProvider;

    public BlurredBackgroundProviderBuilder(Theme.ResourcesProvider resourcesProvider) {
        this.resourcesProvider = resourcesProvider;
        setShadowLayer(dpf2(1), 0, dpf2(1 / 3f));
        setStrokeWidth(dpf2(1), dpf2(2 / 3f));
    }

    public interface ColorProvider {
        int getColor(Theme.ResourcesProvider resourcesProvider, boolean isDark);
    }

    private IosGlassMaterial material;

    @Override public boolean isIosPanel() {
        return material == IosGlassMaterial.CLEAR || material == IosGlassMaterial.REGULAR;
    }

    @Override public int staticPanelColor(int fill) {
        return material != null ? material.tint(fill, isDark(), false) : fill;
    }

    public BlurredBackgroundProviderBuilder setIosMaterial(IosGlassMaterial material) {
        this.material = material;
        return this;
    }

    private ColorProvider shadowColor;
    private ColorProvider strokeColorTop;
    private ColorProvider strokeColorBottom;
    private ColorProvider backgroundColor;
    private float strokeWidthTop, strokeWidthBottom, shadowRadius, shadowDx, shadowDy;

    public BlurredBackgroundProviderBuilder setShadowColor(@ColorInt int light, @ColorInt int dark) {
        shadowColor = create(light, dark);
        return this;
    }

    public BlurredBackgroundProviderBuilder setStrokeColorTop(@ColorInt int light, @ColorInt int dark) {
        strokeColorTop = create(light, dark);
        return this;
    }

    public BlurredBackgroundProviderBuilder setStrokeColorBottom(@ColorInt int light, @ColorInt int dark) {
        strokeColorBottom = create(light, dark);
        return this;
    }

    public BlurredBackgroundProviderBuilder setBackgroundColor(ColorProvider colorProvider) {
        backgroundColor = colorProvider;
        return this;
    }

    public BlurredBackgroundProviderBuilder setShadowColor(ColorProvider colorProvider) {
        shadowColor = colorProvider;
        return this;
    }

    public BlurredBackgroundProviderBuilder setStrokeColorTop(ColorProvider colorProvider) {
        strokeColorTop = colorProvider;
        return this;
    }

    public BlurredBackgroundProviderBuilder setStrokeColorBottom(ColorProvider colorProvider) {
        strokeColorBottom = colorProvider;
        return this;
    }

    public BlurredBackgroundProviderBuilder setShadowLayer(float radius, float dx, float dy) {
        shadowRadius = radius;
        shadowDx = dx;
        shadowDy = dy;
        return this;
    }

    public BlurredBackgroundProviderBuilder setStrokeWidth(float top, float bottom) {
        strokeWidthTop = top;
        strokeWidthBottom = bottom;
        return this;
    }



    @Override
    public int getShadowColor() {
        return get(shadowColor, 0);
    }

    @Override
    public int getBackgroundColor() {
        final int base = get(backgroundColor, 0);
        if (material == null) return base;
        final GlassSettings settings = GlassEngine.peekGlassSettings();
        return settings.iosStyle ? material.tint(base, isDark(), settings.isBlurEnabled && Build.VERSION.SDK_INT >= 31) : base;
    }

    @Override
    public int getStrokeColorTop() {
        if (material != null && IosGlassSurface.enabled()) return IosGlassMaterial.highlight(reflectionTint());
        return get(strokeColorTop, 0);
    }

    @Override
    public int getStrokeColorBottom() {
        if (material != null && IosGlassSurface.enabled()) return IosGlassMaterial.shade(reflectionTint());
        return get(strokeColorBottom, 0);
    }

    private int reflectionTint() {
        return IosGlassSurface.themedTint(get(backgroundColor, 0), resourcesProvider);
    }

    @Override
    public float getStrokeWidthTop() {
        return strokeWidthTop;
    }

    @Override
    public float getStrokeWidthBottom() {
        return strokeWidthBottom;
    }

    @Override
    public float getShadowRadius() {
        return shadowRadius;
    }

    @Override
    public float getShadowDx() {
        return shadowDx;
    }

    @Override
    public float getShadowDy() {
        return shadowDy;
    }


    public BlurredBackgroundProvider build() {
        return this;
    }

    private int get(ColorProvider provider, int defaultValue) {
        return provider != null ? provider.getColor(resourcesProvider, isDark()) : defaultValue;
    }

    private boolean isDark() {
        return (resourcesProvider instanceof DarkThemeResourceProvider) ||
            (resourcesProvider != null ? resourcesProvider.isDark() : Theme.isCurrentThemeDark());
    }

    private static ColorProvider create(@ColorInt int colorInLightMode, @ColorInt int colorInDarkMode) {
        return (p, idDark) -> (idDark ? colorInDarkMode : colorInLightMode);
    }
}
