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