package uz.unnarsx.cherrygram.core.ui.glass;

/** Android adaptation of Telegram iOS regular (legible) and clear (floating controls) materials. */
public enum IosGlassMaterial {
    REGULAR(194, 212), CLEAR(157, 179),
    /** Optical edge only. A translucent badge, date or photo scrim must not become a solid panel. */
    OVERLAY(0, 0);

    private final int lightAlpha, darkAlpha;

    IosGlassMaterial(int lightAlpha, int darkAlpha) {
        this.lightAlpha = lightAlpha;
        this.darkAlpha = darkAlpha;
    }

    public int tint(int original, boolean dark, boolean canSampleBackdrop) {
        int alpha = original >>> 24;
        // Preserve deliberately invisible and opaque surfaces, including per-chat no-blur overrides.
        if (this == OVERLAY || alpha == 0 || alpha == 255) return original;
        return (original & 0x00ffffff) | ((canSampleBackdrop ? (dark ? darkAlpha : lightAlpha) : (dark ? 235 : 226)) << 24);
    }

    /** Neutral glass picks up a little local accent; a colored control keeps its own hue. Keeps the fill alpha. */
    public static int reflectionTint(int surface, int accent) {
        int r = (surface >> 16) & 255, g = (surface >> 8) & 255, b = surface & 255;
        int chroma = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
        int amount = Math.max(0, 52 - chroma) * (accent >>> 24) / 255;
        return mix(surface, accent, amount, surface >>> 24);
    }

    // The front and back edges of the same material, not a white stroke in both themes.
    public static int highlight(int tint) {
        return isDark(tint) ? mix(tint, 0xffffff, 143, 157) : mix(tint, 0xffffff, 184, 196);
    }

    public static int shade(int tint) {
        return isDark(tint) ? mix(tint, 0xffffff, 62, 96) : mix(tint, 0, 137, 91);
    }

    /** Flatten a pressed live lens in four small steps; don't rebuild a RenderEffect for every subpixel of bounce. */
    public static float lensIndex(float pressure) {
        return 1.43f - .045f * Math.round(Math.max(0f, Math.min(1f, pressure)) * 4f);
    }

    /** Shimmer colors can be translucent or even invisible. Never change their coverage. */
    public static int glint(int color) {
        return mix(color, 0xffffff, isDark(color) ? 82 : 108, color >>> 24);
    }

    private static boolean isDark(int color) {
        return (((color >> 16) & 255) * 54 + ((color >> 8) & 255) * 183 + (color & 255) * 19) < 128 * 256;
    }

    private static int mix(int from, int to, int amount, int alpha) {
        int rest = 255 - amount;
        int r = (((from >> 16) & 255) * rest + ((to >> 16) & 255) * amount + 127) / 255;
        int g = (((from >> 8) & 255) * rest + ((to >> 8) & 255) * amount + 127) / 255;
        int b = ((from & 255) * rest + (to & 255) * amount + 127) / 255;
        return (alpha << 24) | (r << 16) | (g << 8) | b;
    }
}
