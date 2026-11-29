package uz.unnarsx.cherrygram.core.ui.glass;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.utils.glass.GlassEngine;

/** Catches light along the moving selector, without capturing the tab icons or allocating on each frame. */
public final class IosTabLens {
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int cachedHeight;
    private boolean cachedDark;

    public void draw(Canvas canvas, float left, float top, float width, float height, boolean dark, float visibility) {
        if (!GlassEngine.peekGlassSettings().iosStyle || height < 2 || width < 2 || visibility <= 0) return;
        int h = Math.round(height);
        if (cachedHeight != h || cachedDark != dark) {
            cachedHeight = h;
            cachedDark = dark;
            rim.setStyle(Paint.Style.STROKE);
            rim.setStrokeWidth(AndroidUtilities.dpf2(.8f));
            rim.setShader(new LinearGradient(0, 0, h * .32f, h,
                    dark ? 0x79FFFFFF : 0xBFFFFFFF, dark ? 0x19FFFFFF : 0x26142140, Shader.TileMode.CLAMP));
        }
        rim.setAlpha(Math.round(255 * Math.min(visibility, 1)));
        float inset = rim.getStrokeWidth() / 2;
        float radius = Math.min(width, height) / 2 - inset;
        canvas.save();
        canvas.translate(left, top);
        canvas.drawRoundRect(inset, inset, width - inset, height - inset, radius, radius, rim);
        canvas.restore();
    }
}
