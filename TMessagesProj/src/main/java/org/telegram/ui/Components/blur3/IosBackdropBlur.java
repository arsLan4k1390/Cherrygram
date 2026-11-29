package org.telegram.ui.Components.blur3;

import android.graphics.RenderEffect;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.Build;

import androidx.annotation.RequiresApi;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.utils.glass.GlassEngine;
import org.telegram.utils.glass.GlassSettings;

/** Installed on a downsampled source band, not on each button or on the window. */
@RequiresApi(31)
public final class IosBackdropBlur {
    private IosBackdropBlur() {}

    public static boolean optical() {
        GlassSettings s = GlassEngine.peekGlassSettings();
        return Build.VERSION.SDK_INT >= 33 && s.iosStyle && s.isBlurEnabled && s.isLiquidGlassEnabled;
    }

    public static RenderEffect create(float x, float y, boolean optical) {
        if (Build.VERSION.SDK_INT >= 33 && optical) return Diffusion.create(x, y);
        return RenderEffect.createBlurEffect(x, y, Shader.TileMode.CLAMP);
    }

    @RequiresApi(33)
    private static final class Diffusion {
        // RenderEffect snapshots the uniforms. Reuse the compiled program across bands and fragments.
        private static final RuntimeShader shader = new RuntimeShader(AndroidUtilities.readRes(R.raw.cg_glass_diffusion));

        private static final android.util.LruCache<Long, RenderEffect> effects = new android.util.LruCache<>(8);

        static synchronized RenderEffect create(float x, float y) {
            long key = (long) Float.floatToIntBits(x) << 32 | (Float.floatToIntBits(y) & 0xffffffffL);
            RenderEffect cached = effects.get(key);
            if (cached != null) return cached;
            shader.setFloatUniform("axis", Math.max(.65f, x * .55f), 0f);
            RenderEffect horizontal = RenderEffect.createRuntimeShaderEffect(shader, "img");
            shader.setFloatUniform("axis", 0f, Math.max(.65f, y * .55f));
            RenderEffect vertical = RenderEffect.createRuntimeShaderEffect(shader, "img");
            RenderEffect result = RenderEffect.createChainEffect(vertical, horizontal);
            effects.put(key, result);
            return result;
        }
    }
}
