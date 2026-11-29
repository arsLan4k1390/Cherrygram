package uz.unnarsx.cherrygram.core.ui.glass;

import android.graphics.Canvas;
import android.os.Build;
import android.view.View;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundColorProvider;
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl;
import org.telegram.utils.glass.GlassEngine;
import org.telegram.utils.glass.GlassSettings;
import org.telegram.utils.glass.source.GlassSourceRenderNode;

/** A colored control on an existing screen capture, not a new capture of the control's parent. */
public final class IosGlassControl implements BlurredBackgroundColorProvider {
    private final View owner;
    private final BlurredBackgroundDrawableViewFactory factory;
    private final int account;
    private final Theme.ResourcesProvider resources;
    private BlurredBackgroundDrawable drawable;
    private int fill;
    private float radius = -1;

    public IosGlassControl(View owner, BlurredBackgroundDrawableViewFactory factory, int account, Theme.ResourcesProvider resources) {
        this.owner = owner;
        this.factory = factory;
        this.account = account;
        this.resources = resources;
    }

    /** False means draw the original fill (including its alpha/filter) and the no-backdrop material. */
    public boolean draw(Canvas canvas, float left, float top, float right, float bottom, float radius, int color) {
        float pressure = owner.getBackground() instanceof IosGlassRipple ? ((IosGlassRipple) owner.getBackground()).pressProgress() : 0f;
        return draw(canvas, left, top, right, bottom, radius, color, pressure);
    }

    public boolean draw(Canvas canvas, float left, float top, float right, float bottom, float radius, int color, float pressure) {
        GlassSettings settings = GlassEngine.peekGlassSettings();
        if (!settings.iosStyle || !settings.isBlurEnabled || Build.VERSION.SDK_INT < 31 || (color >>> 24) != 255
                || !(factory.getSource() instanceof GlassSourceRenderNode) || !BlurredBackgroundProviderImpl.checkBlurEnabled(account, resources)) {
            // The engine must not continue reserving a capture area for a now-flat control.
            hide();
            return false;
        }
        if (!canvas.isHardwareAccelerated()) return false;
        if (drawable == null) {
            fill = color;
            drawable = factory.create(owner, this).allowIosLiquidGlassEffect();
        } else if (fill != color) {
            fill = color;
            drawable.updateColors();
        }
        if (this.radius != radius) {
            this.radius = radius;
            drawable.setRadius(radius);
        }
        drawable.setIosPressProgress(pressure);
        drawable.setBounds(Math.round(left), Math.round(top), Math.round(right), Math.round(bottom));
        drawable.draw(canvas);
        return true;
    }

    public void hide() {
        if (drawable != null && !drawable.getBounds().isEmpty()) drawable.setBounds(0, 0, 0, 0);
    }

    @Override public int getBackgroundColor() {
        // Stronger than a panel: keep the icon legible over moving rows or wallpaper.
        return (fill & 0xffffff) | 0xdf000000;
    }

    @Override public int getStrokeColorTop() {
        return IosGlassMaterial.highlight(IosGlassSurface.themedTint(fill, resources));
    }

    @Override public int getStrokeColorBottom() {
        return IosGlassMaterial.shade(IosGlassSurface.themedTint(fill, resources));
    }

    @Override public int getShadowColor() {
        return 0;
    }
}
