package uz.unnarsx.cherrygram.core.ui.glass;

import android.animation.ValueAnimator;
import android.os.Build;
import android.view.animation.Interpolator;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LiteMode;
import org.telegram.messenger.SharedConfig;

import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;

/** Motion policy shared by touch feedback, selection, progress and fragment travel. */
public final class IosGlassMotion {
    private IosGlassMotion() {}

    /** Rate-limit only a moving reflection; list scrolling, native ripples and controls keep their refresh rate. */
    public static final class LightClock {
        private long last = Long.MIN_VALUE;
        private float value;

        public float sample(float next) { return sample(next, System.nanoTime()); }

        float sample(float next, long now) {
            if (last == Long.MIN_VALUE || now - last >= 16_666_667L) {
                value = next;
                last = now;
            }
            return value;
        }

        public void reset() { last = Long.MIN_VALUE; }
    }

    public static boolean motionAllowed() {
        return SharedConfig.animationsEnabled() && !LiteMode.isPowerSaverApplied() &&
                (Build.VERSION.SDK_INT >= 26 ? ValueAnimator.areAnimatorsEnabled() : AndroidUtilities.getAnimatorDurationScale() > 0f);
    }

    public static boolean showsMovingLight() {
        return IosGlassSurface.glareMode() == CherrygramAppearanceConfig.GLARE_EFFECTS_DEFAULT && motionAllowed();
    }

    // Axes take slightly different paths under pressure but reach exactly the caller's original scale.
    static float compress(float t, boolean lateral) {
        float remaining = 1f - t;
        float p = 1f - remaining * remaining * remaining;
        return lateral ? p - .48f * p * (1f - p) : p;
    }

    static float relax(float t, float tension) {
        float remaining = 1f - t;
        float spring = Math.max(0f, Math.min(1.6f, tension));
        return 1f + remaining * remaining * (spring * t - remaining);
    }

    /** Resolve on playback, not at view construction: cached buttons survive appearance changes. */
    public static Interpolator pressCurve(Interpolator stock, boolean lateral) {
        return t -> !IosGlassSurface.enabled() ? stock.getInterpolation(t) : motionAllowed() ? compress(t, lateral) : 1f;
    }

    public static Interpolator releaseCurve(Interpolator stock, float tension) {
        return t -> !IosGlassSurface.enabled() ? stock.getInterpolation(t) : motionAllowed() ? relax(t, tension) : 1f;
    }
}
