package uz.unnarsx.cherrygram.core.ui.glass;

/** Android adaptation of Telegram iOS regular (legible) and clear (floating controls) materials. */
public enum IosGlassMaterial {
    REGULAR(194, 212), CLEAR(157, 179);

    private final int lightAlpha, darkAlpha;

    IosGlassMaterial(int lightAlpha, int darkAlpha) {
        this.lightAlpha = lightAlpha;
        this.darkAlpha = darkAlpha;
    }

    public int tint(int original, boolean dark, boolean canSampleBackdrop) {
        int alpha = original >>> 24;
        // Preserve deliberately invisible and opaque surfaces, including per-chat no-blur overrides.
        if (alpha == 0 || alpha == 255) return original;
        return (original & 0x00ffffff) | ((canSampleBackdrop ? (dark ? darkAlpha : lightAlpha) : 255) << 24);
    }
}
