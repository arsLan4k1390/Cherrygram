package uz.unnarsx.cherrygram.core.ui.glass;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.Shape;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.utils.glass.GlassEngine;

import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;

/**
 * Light on a glass surface without a backdrop source. Drawn over the original fill, below text,
 * icons and the ripple. Does not capture a window, create a layer, or put a blur on its children.
 * Keep one per owner: scrolling and resizing a surface with the same tint reuse the shader.
 */
public final class IosGlassSurface {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix matrix = new Matrix();
    private LinearGradient light;
    private int lightColor;
    private float lightDepth, lightX, lightY;
    private Path corners;
    private float[] radii;

    public static boolean enabled() {
        return GlassEngine.peekGlassSettings().iosStyle;
    }

    /** The appearance setting can change while the owning view or its cached nine-patch stays alive. */
    public static int glareMode() {
        return enabled() ? CherrygramAppearanceConfig.INSTANCE.getGlareEffectsType() : CherrygramAppearanceConfig.GLARE_EFFECTS_DISABLE;
    }

    public static int themedTint(int surface, Theme.ResourcesProvider provider) {
        return IosGlassMaterial.reflectionTint(surface, Theme.getColor(Theme.key_featuredStickers_addButton, provider));
    }

    public void draw(Canvas canvas, float left, float top, float right, float bottom, float topRadius,
                     float bottomRadius, int tint, float visibility) {
        draw(canvas, left, top, right - left, bottom - top, topRadius, bottomRadius, null, tint, visibility);
    }

    private void draw(Canvas canvas, float x, float y, float w, float h, float topRadius, float bottomRadius,
                      Shape shape, int tint, float visibility) {
        int alpha = Math.round((tint >>> 24) * Math.min(1f, visibility));
        if (alpha <= 0 || w <= 1 || h <= 1) return;
        int glare = glareMode();
        if (glare == CherrygramAppearanceConfig.GLARE_EFFECTS_DISABLE) return;
        float stroke = Math.min(AndroidUtilities.dpf2(.9f), Math.min(w, h) / 2f);
        if (shape == null && topRadius != bottomRadius) {
            if (corners == null) {
                corners = new Path();
                radii = new float[8];
            }
            radii[0] = radii[1] = radii[2] = radii[3] = topRadius;
            radii[4] = radii[5] = radii[6] = radii[7] = bottomRadius;
            corners.rewind();
            corners.addRoundRect(0, 0, w, h, radii, Path.Direction.CW);
        }
        canvas.save();
        canvas.translate(x, y);
        setLight(glare, tint, h, 0, 0, alpha);
        if (glare != CherrygramAppearanceConfig.GLARE_EFFECTS_STROKE) {
            paint.setStyle(Paint.Style.FILL);
            paint.setAlpha(Math.round(alpha * .23f));
            drawShape(canvas, shape, w, h, topRadius, bottomRadius);
            paint.setAlpha(alpha);
        }
        // Keep the entire stroke inside the original shape (including asymmetric popup corners).
        canvas.translate(stroke * .5f, stroke * .5f);
        canvas.scale((w - stroke) / w, (h - stroke) / h);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        drawShape(canvas, shape, w, h, topRadius, bottomRadius);
        canvas.restore();
    }

    private IosGlassMotion.LightClock travelClock;
    private LinearGradient travellingBand;
    private int travellingTint;

    /** A short-lived reflection driven by the owner's transition; never start a second clock. */
    public void drawTravel(Canvas canvas, float left, float top, float right, float bottom, float radius,
                           int tint, float progress, float opacity) {
        float w = right - left, h = bottom - top;
        if (progress <= 0f || progress >= 1f || w <= 1f || h <= 1f || opacity <= 0f ||
                !IosGlassMotion.showsMovingLight()) return;
        if (travelClock == null) travelClock = new IosGlassMotion.LightClock();
        progress = travelClock.sample(progress);
        if (travellingBand == null || tint != travellingTint) {
            travellingTint = tint;
            int front = IosGlassMaterial.highlight(tint), back = IosGlassMaterial.shade(tint);
            travellingBand = new LinearGradient(0, 0, 1, 0, new int[]{front & 0xffffff, front, back, back & 0xffffff},
                    new float[]{0f, .42f, .56f, 1f}, Shader.TileMode.CLAMP);
        }
        float band = Math.max(AndroidUtilities.dpf2(2), w * .38f);
        float skew = Math.min(.18f, band * .65f / h);
        matrix.setScale(band, 1);
        matrix.postSkew(-skew, 0);
        matrix.postTranslate(-band + progress * (w + band + skew * h), 0);
        travellingBand.setLocalMatrix(matrix);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(travellingBand);
        paint.setAlpha(Math.round((tint >>> 24) * opacity * 4f * progress * (1f - progress)));
        canvas.save();
        canvas.translate(left, top);
        canvas.drawRoundRect(0, 0, w, h, radius, radius, paint);
        canvas.restore();
    }

    /** The native selection owns the fill, CLEAR mask and glyph. Light it before the mask/glyph. */
    public void drawSelection(Canvas canvas, float cx, float cy, float radius, float corner, Paint fill,
                              Theme.ResourcesProvider provider, float progress) {
        if (fill.getShader() != null || fill.getColorFilter() != null || fill.getXfermode() != null ||
                fill.getStyle() != Paint.Style.FILL || fill.getAlpha() == 0) return;
        draw(canvas, cx - radius, cy - radius, cx + radius, cy + radius, corner, corner,
                themedTint(fill.getColor(), provider), progress);
    }

    /** The bubble already has a direction, tail and joined corners. Light its exact edge, not a pill over it. */
    public void drawPathEdge(Canvas canvas, Path path, Rect bounds, int tint, float visibility) {
        int glare = glareMode();
        int alpha = Math.round((tint >>> 24) * Math.min(1f, visibility));
        if (glare == CherrygramAppearanceConfig.GLARE_EFFECTS_DISABLE || alpha <= 0 || bounds.isEmpty()) return;
        setLight(glare, tint, bounds.height(), bounds.left, bounds.top, alpha);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(AndroidUtilities.dpf2(.85f));
        canvas.drawPath(path, paint);
    }

    private void setLight(int glare, int tint, float height, float x, float y, int alpha) {
        if (glare == CherrygramAppearanceConfig.GLARE_EFFECTS_STROKE) {
            int shade = IosGlassMaterial.shade(tint);
            paint.setShader(null);
            paint.setColor(shade);
            paint.setAlpha((shade >>> 24) * alpha / 255);
        } else {
            int rgb = tint & 0xffffff;
            if (light == null || lightColor != rgb) {
                lightColor = rgb;
                light = new LinearGradient(0, 0, .32f, 1f, IosGlassMaterial.highlight(rgb),
                        IosGlassMaterial.shade(rgb), Shader.TileMode.CLAMP);
                lightDepth = 0;
            }
            float depth = Math.min(height, AndroidUtilities.dpf2(72));
            if (depth != lightDepth || x != lightX || y != lightY) {
                lightDepth = depth;
                lightX = x;
                lightY = y;
                matrix.setScale(depth, depth);
                matrix.postTranslate(x, y);
                light.setLocalMatrix(matrix);
            }
            paint.setShader(light);
            paint.setAlpha(alpha);
        }
    }

    private void drawShape(Canvas canvas, Shape shape, float w, float h, float top, float bottom) {
        if (shape != null) shape.draw(canvas, paint);
        else if (top == bottom) canvas.drawRoundRect(0, 0, w, h, top, top, paint);
        else canvas.drawPath(corners, paint);
    }

    /** Remains a ShapeDrawable: ThemeBind and selector recoloring can still edit its paint in place. */
    public static final class Button extends ShapeDrawable {
        private IosGlassSurface surface;
        private final IosGlassControl circleBackdrop;
        private final Theme.ResourcesProvider resourcesProvider;

        public Button(Shape shape, int color) {
            this(shape, color, null, null);
        }

        /** The optional live source is used only for circular FABs, in their own view coordinates. */
        public Button(Shape shape, int color, Theme.ResourcesProvider resourcesProvider, IosGlassControl circleBackdrop) {
            super(shape);
            this.resourcesProvider = resourcesProvider;
            this.circleBackdrop = circleBackdrop;
            getPaint().setColor(color);
        }

        @Override
        public void draw(Canvas canvas) {
            // ShapeDrawable skips onDraw entirely for a transparent paint or drawable.
            if (circleBackdrop != null && (getAlpha() == 0 || getPaint().getAlpha() == 0)) circleBackdrop.hide();
            super.draw(canvas);
        }

        @Override
        protected void onDraw(Shape shape, Canvas canvas, Paint fill) {
            // ShapeDrawable passes its modulated paint, including drawable alpha. Don't replace
            // a caller's shader, color filter, transparent hit area, or outline-only background.
            final boolean plain = fill.getStyle() == Paint.Style.FILL && fill.getShader() == null && fill.getColorFilter() == null && fill.getXfermode() == null;
            if (circleBackdrop != null) {
                if (!plain) circleBackdrop.hide();
                else if (circleBackdrop.draw(canvas, 0, 0, shape.getWidth(), shape.getHeight(),
                        Math.min(shape.getWidth(), shape.getHeight()) / 2f, fill.getColor())) return;
            }
            super.onDraw(shape, canvas, fill);
            if (!plain || fill.getAlpha() == 0 || !enabled()) return;
            if (surface == null) surface = new IosGlassSurface();
            surface.draw(canvas, 0, 0, shape.getWidth(), shape.getHeight(), 0, 0, shape, themedTint(fill.getColor(), resourcesProvider), 1f);
        }
    }
}
