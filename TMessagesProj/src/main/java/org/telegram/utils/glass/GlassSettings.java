package org.telegram.utils.glass;

import java.util.Objects;

public class GlassSettings {

    public final boolean isBlurEnabled;
    public final boolean isLiquidGlassEnabled;

    public final boolean iosStyle;

    public GlassSettings(boolean isBlurEnabled, boolean isLiquidGlassEnabled, boolean iosStyle) {
        this.iosStyle = iosStyle;
        this.isBlurEnabled = isBlurEnabled;
        this.isLiquidGlassEnabled = isLiquidGlassEnabled;
    }

    public static GlassSettings resolve(GlassSettings previous, boolean ios, int sdk, boolean powerSaver,
                                        boolean blurPref, boolean lensPref) {
        boolean blur = blurPref && (!ios || sdk >= 31 && !powerSaver);
        boolean liquid = lensPref && (!ios || sdk >= 33 && !powerSaver && blur);
        if (previous != null && previous.iosStyle == ios && previous.isBlurEnabled == blur && previous.isLiquidGlassEnabled == liquid) {
            return previous;
        }
        return new GlassSettings(blur, liquid, ios);
    }

    /** The stock profile used the filtered photo even with blur off. The iOS fallback does not need it. */
    public boolean allowsCapture(boolean stockRequiresBackdrop) {
        return isBlurEnabled || stockRequiresBackdrop && !iosStyle;
    }

    /** Stock lenses keep their original policy; an iOS lens never refracts a disabled backdrop. */
    public boolean allowsRefraction(boolean stockLens, boolean iosLens) {
        return isLiquidGlassEnabled && (!iosStyle || isBlurEnabled) && (stockLens || iosStyle && iosLens);
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof GlassSettings)) {
            return false;
        }

        GlassSettings settings = (GlassSettings) object;
        return isBlurEnabled == settings.isBlurEnabled
                && isLiquidGlassEnabled == settings.isLiquidGlassEnabled && iosStyle == settings.iosStyle;
    }

    @Override
    public int hashCode() {
        return Objects.hash(isBlurEnabled, isLiquidGlassEnabled, iosStyle);
    }
}