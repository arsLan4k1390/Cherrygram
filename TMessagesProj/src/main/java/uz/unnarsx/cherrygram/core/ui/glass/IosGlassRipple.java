package uz.unnarsx.cherrygram.core.ui.glass;

import android.animation.ValueAnimator;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.Shape;
import android.os.Build;
import android.view.animation.DecelerateInterpolator;

import org.telegram.messenger.AndroidUtilities;

/** The system still owns the actual ripple, its layers, focus states, tinting and hotspot. */
public class IosGlassRipple extends RippleDrawable {
    /** Draw the same outline with two different paints; never recolor or rasterize the native mask. */
    public static abstract class Mask extends Drawable {
        private static final Paint WHITE = new Paint(Paint.ANTI_ALIAS_FLAG);
        static { WHITE.setColor(Color.WHITE); }
        public abstract void drawMask(Canvas canvas, Paint paint);
        @Override public void draw(Canvas canvas) { drawMask(canvas, WHITE); }
        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(ColorFilter filter) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    private ColorStateList colors;
    private boolean pressed;
    private float hotX = Float.NaN, hotY = Float.NaN;
    private int layerAlpha = 255;
    private Light light;

    public IosGlassRipple(ColorStateList color, Drawable content, Drawable mask) {
        super(color, content, mask);
        colors = color;
    }

    public float pressProgress() { return light == null ? 0f : light.progress; }

    @Override public void setColor(ColorStateList color) {
        super.setColor(color);
        colors = color;
        if (light != null) light.color = color.getColorForState(getState(), color.getDefaultColor());
    }

    @Override public void setAlpha(int alpha) {
        super.setAlpha(alpha);
        layerAlpha = alpha;
    }

    @Override public void setHotspot(float x, float y) {
        super.setHotspot(x, y);
        hotX = x;
        hotY = y;
        if (light != null && light.progress > 0) invalidateSelf();
    }

    @Override protected boolean onStateChange(int[] state) {
        boolean changed = super.onStateChange(state);
        boolean enabled = false, down = false;
        for (int attr : state) {
            if (attr == android.R.attr.state_enabled) enabled = true;
            if (attr == android.R.attr.state_pressed) down = true;
        }
        down &= enabled;
        if (pressed != down) {
            pressed = down;
            if (isVisible() && getCallback() != null && colors != null && IosGlassMotion.showsMovingLight()) {
                if (down) {
                    int color = colors.getColorForState(state, colors.getDefaultColor());
                    if (Color.alpha(color) != 0 && supportsPressLight(findDrawableByLayerId(android.R.id.mask))) {
                        if (light == null) light = new Light();
                        light.color = color;
                        light.animate(1f);
                    } else if (light != null) light.clear();
                } else if (light != null) light.animate(0f);
            } else if (light != null) light.clear();
            changed = true;
        }
        return changed;
    }

    @Override public void jumpToCurrentState() {
        super.jumpToCurrentState();
        if (light != null) { light.animator.cancel(); light.progress = pressed ? 1f : 0f; invalidateSelf(); }
    }

    @Override public boolean setVisible(boolean visible, boolean restart) {
        if (!visible) {
            if (light != null) light.clear();
            pressed = false;
            hotX = hotY = Float.NaN;
        }
        return super.setVisible(visible, restart);
    }

    @Override public void draw(Canvas canvas) {
        super.draw(canvas);
        if (light == null || light.progress <= 0 || !isVisible() || layerAlpha == 0) return;
        if (!IosGlassMotion.showsMovingLight()) { light.clear(); return; }
        light.draw(canvas);
    }

    private boolean supportsPressLight(Drawable mask) {
        if (mask == null) return getNumberOfLayers() == 0;
        // A subclass can override draw() or add a second mask; only replay geometry we actually know.
        return mask instanceof Mask || mask.getClass() == ShapeDrawable.class || mask.getClass() == ColorDrawable.class;
    }

    // Allocated only for a press. No animation runs while held or idle; no new view, layer or screenshot.
    private final class Light {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Matrix matrix = new Matrix();
        final Rect hotspot = new Rect();
        final ValueAnimator animator = new ValueAnimator();
        RadialGradient shader;
        final IosGlassMotion.LightClock clock = new IosGlassMotion.LightClock();
        float progress;
        boolean engaged;
        int color, lastTint;

        Light() {
            animator.setInterpolator(new DecelerateInterpolator());
            animator.addUpdateListener(a -> {
                float value = (float) a.getAnimatedValue();
                float next = value == 0f || value == 1f ? value : clock.sample(value);
                if (next != progress) { progress = next; invalidateSelf(); }
            });
        }

        void clear() { animator.cancel(); engaged = false; progress = 0f; invalidateSelf(); }

        void animate(float target) {
            animator.cancel();
            clock.reset();
            if (target == 0f) {
                if (!engaged) return;
                // Even a DOWN/UP within one frame gets a short visible release.
                engaged = false;
                progress = Math.max(progress, .24f);
            } else {
                engaged = true;
            }
            if (progress == target) return;
            animator.setFloatValues(progress, target);
            animator.setDuration(target == 0f ? (IphoneMotion.enabled() ? 220 : 200) : 120);
            animator.start();
        }

        void draw(Canvas canvas) {
            Drawable mask = findDrawableByLayerId(android.R.id.mask);
            if (!supportsPressLight(mask)) return; // e.g. an image serving as an implicit mask
            Rect b = mask == null ? getBounds() : mask.getBounds();
            if (b.isEmpty() || getColorFilter() != null || mask != null && mask.getColorFilter() != null) return;
            int alpha = layerAlpha;
            if (mask instanceof ShapeDrawable) {
                Paint maskPaint = ((ShapeDrawable) mask).getPaint();
                if (maskPaint.getShader() != null || maskPaint.getStyle() != Paint.Style.FILL || maskPaint.getColorFilter() != null ||
                        maskPaint.getXfermode() != null || maskPaint.getPathEffect() != null || maskPaint.getMaskFilter() != null) return;
                alpha = Math.min(alpha, mask.getAlpha()) * maskPaint.getAlpha() / 255;
            } else if (mask instanceof ColorDrawable) {
                alpha = Math.min(alpha, Color.alpha(((ColorDrawable) mask).getColor()));
            }
            alpha = Math.round(alpha * (Color.alpha(color) / 255f) * progress);
            if (alpha == 0) return;
            int tint = IosGlassSurface.themedTint(color, null);
            if (shader == null || tint != lastTint) {
                lastTint = tint;
                int rim = IosGlassMaterial.shade(tint) & 0xffffff;
                shader = new RadialGradient(0, 0, 1, new int[]{IosGlassMaterial.highlight(tint) | 0xff000000,
                        rim | 0x18000000, rim | 0x64000000, rim}, new float[]{0, .62f, .82f, 1}, Shader.TileMode.CLAMP);
                paint.setShader(shader);
            }
            getHotspotBounds(hotspot);
            float x = Float.isNaN(hotX) ? hotspot.exactCenterX() : hotX;
            float y = Float.isNaN(hotY) ? hotspot.exactCenterY() : hotY;
            float radius = Math.min(AndroidUtilities.dp(112), Math.max(b.width(), b.height())) * (.40f + .48f * progress);
            float left = mask instanceof ShapeDrawable ? b.left : 0, top = mask instanceof ShapeDrawable ? b.top : 0;
            matrix.setScale(radius, radius * .8f);
            matrix.postTranslate(Math.min(b.right, Math.max(b.left, x)) - left, Math.min(b.bottom, Math.max(b.top, y)) - top);
            shader.setLocalMatrix(matrix);
            paint.setAlpha(alpha);
            canvas.save();
            canvas.clipRect(b);
            if (mask instanceof Mask) {
                ((Mask) mask).drawMask(canvas, paint);
            } else if (mask instanceof ShapeDrawable) {
                canvas.translate(left, top);
                Shape shape = ((ShapeDrawable) mask).getShape();
                if (shape != null) shape.draw(canvas, paint);
            } else if (mask instanceof ColorDrawable) {
                canvas.drawRect(b, paint);
            } else {
                // Borderless native ripples stay unbounded; only the added light is kept inside the button.
                float r = Math.min(hotspot.width(), hotspot.height()) / 2f;
                if (Build.VERSION.SDK_INT >= 23 && getRadius() >= 0) r = Math.min(r, getRadius());
                canvas.drawCircle(hotspot.exactCenterX(), hotspot.exactCenterY(), r, paint);
            }
            canvas.restore();
        }
    }
}
