package uz.unnarsx.cherrygram.core.ui.glass;

import android.view.animation.Interpolator;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.SharedConfig;

/** Phone presentation parameters from Telegram-iOS Display, SheetComponent and ContextUI.
 * See ports/repro-11.6.0/IPHONE.md for the pinned sources and Android-specific adaptations. */
public final class IphoneMotion {
    private IphoneMotion() {}

    public static boolean enabled() { return SharedConfig.cgIosGlass && !AndroidUtilities.isTablet(); }

    public static boolean capsule() { return enabled() && SharedConfig.cgCapsuleNavigation; }

    /** Equal widths when titles fit; otherwise apportion the available width by intrinsic title
     * widths. Carry the fractional edge so the last tab ends at the exact right inset. */
    public static void tabWidths(float[] intrinsic, int count, int available, int[] widths) {
        float total = 0, largest = 0;
        int visible = 0;
        for (int i = 0; i < count; i++) if (intrinsic[i] >= 0) {
            total += intrinsic[i]; largest = Math.max(largest, intrinsic[i]); visible++;
        }
        double edge = 0;
        int left = 0;
        boolean equal = largest * visible <= available || total == 0;
        for (int i = 0; i < count; i++) {
            if (intrinsic[i] < 0) { widths[i] = 0; continue; }
            edge += equal ? available / (double) visible : available * (intrinsic[i] / (double) total);
            int right = (int) Math.round(edge);
            widths[i] = right - left;
            left = right;
        }
    }

    public static boolean dismissSheet(float offset, float height, float downwardPxPerSec, float density) {
        return offset > 0 && (downwardPxPerSec > 300 * density || offset >= .1f * Math.max(1, height));
    }

    // AndroidX integrates SpringForce at unit mass. Swift's response is a period, not a duration in ms.
    public static final float NAV_K = stiffness(.30), TRACK_K = stiffness(.08), RELEASE_DAMPING = .85f;
    public static final float PARALLAX = .30f;
    private static float stiffness(double response) { return (float) Math.pow(2 * Math.PI / response, 2); }

    public static int dimAlpha(float topPosition) { return Math.round(25.5f * (1f - clamp(topPosition))); }
    public static float clamp(float p) { return Math.max(0, Math.min(1, p)); }

    public static final int MENU_MS = 420, MENU_FADE_MS = 50, MENU_RADIUS = 30;
    public static final int SHEET_IN_MS = 400, SHEET_OUT_MS = 250, DIM_MS = 300;
    public static int menuRadius(int stock, int tablet) { return enabled() ? MENU_RADIUS : SharedConfig.cgIosGlass ? tablet : stock; }

    // Core Animation scales a spring's settling time to the requested duration. Resolve the
    // unit step once per frame, not by advancing a fixed number of pixels per display tick.
    public static final Interpolator CONTEXT = normalizedSpring(104.0 / (2 * Math.sqrt(5 * 900)));
    public static final Interpolator SHEET = normalizedSpring(1.0);
    public static Interpolator sheetRelease(float initialVelocity) {
        // SheetComponent's 5 / 900 / 124 custom spring. Velocity is progress per second.
        final double z = 124 / (2 * Math.sqrt(5 * 900)), w = Math.sqrt(1 - z * z);
        final double b = (Math.max(0, initialVelocity) / Math.sqrt(900.0 / 5) - z) / w;
        return t -> {
            if (t <= 0 || t >= 1) return clamp(t);
            double u = t * 9.3 / z;
            return clamp((float) (1 + Math.exp(-z * u) * (-Math.cos(w * u) + b * Math.sin(w * u))));
        };
    }
    private static Interpolator normalizedSpring(double damping) {
        // Run to a ~0.1% residual before snapping to the exact endpoint.
        double horizon = 9.3 / damping;
        return t -> {
            if (t <= 0 || t >= 1) return clamp(t);
            double u = t * horizon;
            if (damping >= 1) return (float) (1 - (1 + u) * Math.exp(-u));
            double w = Math.sqrt(1 - damping * damping);
            return (float) (1 - Math.exp(-damping * u) * (Math.cos(w * u) + damping / w * Math.sin(w * u)));
        };
    }

    /** NavigationInteractivePopTracker: last three accepted pan samples, in widths/second. */
    public static final class Swipe {
        private final float width, density;
        private final float[] velocities = new float[3], accelerations = new float[3];
        private int count;
        private long previousTime, lastEvent;
        private float displacement, previousV, previousA, meanV, meanA, travel;
        private boolean changed, edgeFlick = true;

        public Swipe(float width, float density) { this.width = Math.max(1, width); this.density = density; }
        public void sample(long timeMs, float dx, float velocityPx, boolean move) {
            changed |= move;
            travel = dx;
            float p = Math.max(0, dx) / width, v = velocityPx / width;
            long elapsed = timeMs - lastEvent;
            lastEvent = timeMs;
            if (count != 0 && elapsed < 10 && !(elapsed > 1 && p != displacement)) return;
            int i = count % 3;
            float a = count == 0 ? 0 : (v - previousV) * 1000f / Math.max(1, timeMs - previousTime);
            a = Math.max(previousA - 5f, Math.min(previousA + 5f, a));
            int n = Math.min(count, 3), total = Math.min(count + 1, 3);
            meanV = (n * meanV - velocities[i] + v) / total;
            meanA = (n * meanA - accelerations[i] + a) / total;
            velocities[i] = previousV = v;
            accelerations[i] = previousA = a;
            if (count != 0 && Math.abs(meanV) < 1.5f) edgeFlick = false;
            previousTime = timeMs;
            displacement = p;
            count++;
        }
        public float target() { return clamp(travel / width); }
        public boolean finishes() {
            if (count < 3 || !changed) return changed && meanV > 0 && travel >= 10 * density;
            return target() + meanV * .35f + .5f * meanA * .35f * .35f > Math.min(.5f, 187.5f * density / width);
        }
        public float releaseVelocity(float raw) { return (count >= 3 && changed ? previousV * width : raw) * (edgeFlick ? 4.25f : 1f); }
    }
}
