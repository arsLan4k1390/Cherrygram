package org.telegram.ui.ActionBar;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LightingColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.NinePatchDrawable;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.SharedConfig;
import org.telegram.utils.wallpaper.drawable.MotionBackgroundDrawable;
import org.telegram.ui.Components.blur3.utils.NinePatchBuilder;

import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;

import java.nio.ByteBuffer;
import java.util.Arrays;

public class MessageDrawable extends Drawable {

    private Shader gradientShader;
    private int currentBackgroundHeight;
    public Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Paint selectedPaint;
    private int currentColor;
    private int currentGradientColor1;
    private int currentGradientColor2;
    private int currentGradientColor3;
    private boolean currentAnimateGradient;

    private RectF rect = new RectF();
    private Matrix matrix = new Matrix();
    private int currentType;
    public boolean isSelected;
    private Path path;

    public Path getPath() {
        return path;
    }

    private Rect backupRect = new Rect();

    private Theme.ResourcesProvider resourcesProvider;
    private final boolean isOut;

    private int topY;
    private boolean isTopNear;
    private boolean isBottomNear;
    private boolean botButtonsBottom;
    public boolean themePreview;

    public static MotionBackgroundDrawable[] motionBackground = new MotionBackgroundDrawable[3];

    public Integer overrideColor = null;
    public boolean shadow = true;
    private int[] currentShadowDrawableRadius = new int[]{-1, -1, -1, -1};
    private Bitmap[] shadowDrawableBitmap = new Bitmap[4];
    private Drawable[] shadowDrawable = new Drawable[4];
    private int[] shadowDrawableColor = new int[]{0xffffffff, 0xffffffff, 0xffffffff, 0xffffffff};

    private int[][] currentBackgroundDrawableRadius = new int[][]{
            {-1, -1, -1, -1},
            {-1, -1, -1, -1},
            {-1, -1, -1, -1},
            {-1, -1, -1, -1}
    };
    private Drawable[][] backgroundDrawable = new Drawable[4][4];
    private int[][] backgroundDrawableColor = new int[][]{
            {0xffffffff, 0xffffffff, 0xffffffff, 0xffffffff},
            {0xffffffff, 0xffffffff, 0xffffffff, 0xffffffff},
            {0xffffffff, 0xffffffff, 0xffffffff, 0xffffffff},
            {0xffffffff, 0xffffffff, 0xffffffff, 0xffffffff}
    };

    public static final int TYPE_TEXT = 0;
    public static final int TYPE_MEDIA = 1;
    public static final int TYPE_PREVIEW = 2;

    Drawable transitionDrawable;
    int transitionDrawableColor;
    private int alpha;
    private boolean drawFullBubble;

    public MessageDrawable crossfadeFromDrawable;
    public float crossfadeProgress;
    public boolean isCrossfadeBackground;
    public boolean lastDrawWithShadow;
    private Bitmap crosfadeFromBitmap;
    private Shader crosfadeFromBitmapShader;

    PathDrawParams pathDrawCacheParams;
    private int overrideRoundRadius;
    private float overrideRounding;
    public boolean forceInvalidatePath;

    public MessageDrawable(int type, boolean out, boolean selected) {
        this(type, out, selected, null);
    }

    /** TYPE_MEDIA bubbles have no tail inset: the body spans the bounds minus the padding on both sides */
    public boolean isMediaType() {
        return currentType == TYPE_MEDIA;
    }

    public MessageDrawable(int type, boolean out, boolean selected, Theme.ResourcesProvider resourcesProvider) {
        super();
        this.resourcesProvider = resourcesProvider;
        isOut = out;
        currentType = type;
        isSelected = selected;
        path = new Path();
        selectedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        alpha = 255;
    }

    // compact mode: incoming bubbles are not drawn, outgoing ones are a solid tint without gradient or shadow
    // the cached bubble bitmap is rendered through draw(), and must not be left empty by compact mode
    private boolean renderingBackgroundCache;

    private boolean isCompact() {
        return Theme.isCompactMode(resourcesProvider) && currentType != TYPE_PREVIEW && overrideColor == null;
    }

    private int getCompactOutColor() {
        int color = getColor(Theme.key_chat_compact_outBackground);
        if (isSelected) {
            color = ColorUtils.setAlphaComponent(color, Math.min(0xFF, Color.alpha(color) * 2));
        }
        return ColorUtils.compositeColors(color, getColor(Theme.key_chat_compact_background));
    }

    public boolean hasGradient() {
        return gradientShader != null && Theme.shouldDrawGradientIcons;
    }

    public void applyMatrixScale() {
        if (gradientShader instanceof BitmapShader) {
            if (isCrossfadeBackground && crosfadeFromBitmap != null) {
                int num = currentType == TYPE_PREVIEW ? 1 : 0;
                float scaleW = (crosfadeFromBitmap.getWidth() / (float) motionBackground[num].getBounds().width());
                float scaleH = (crosfadeFromBitmap.getHeight() / (float) motionBackground[num].getBounds().height());
                float scale = 1.0f / Math.min(scaleW, scaleH);
                matrix.postScale(scale, scale);
            } else {
                int num;
                if (themePreview) {
                    num = 2;
                } else {
                    num = currentType == TYPE_PREVIEW ? 1 : 0;
                }
                Bitmap bitmap = motionBackground[num].getBitmap();
                float scaleW = (bitmap.getWidth() / (float) motionBackground[num].getBounds().width());
                float scaleH = (bitmap.getHeight() / (float) motionBackground[num].getBounds().height());
                float scale = 1.0f / Math.min(scaleW, scaleH);
                matrix.postScale(scale, scale);
            }
        }
    }

    public Shader getGradientShader() {
        return gradientShader;
    }

    public Matrix getMatrix() {
        return matrix;
    }

    protected int getColor(int key) {
        if (currentType == TYPE_PREVIEW) {
            return Theme.getColor(key);
        }
        if (resourcesProvider != null) {
            return resourcesProvider.getColor(key);
        }
        return Theme.getColor(key);
    }

    protected int getCurrentColor(int key) {
        if (currentType == TYPE_PREVIEW) {
            return Theme.getColor(key);
        }
        return resourcesProvider != null ? resourcesProvider.getCurrentColor(key) : Theme.getCurrentColor(key);
    }

    public void setBotButtonsBottom(boolean botButtonsBottom) {
        this.botButtonsBottom = botButtonsBottom;
    }

    public void setTop(int top, int backgroundWidth, int backgroundHeight, boolean topNear, boolean bottomNear) {
        setTop(top, backgroundWidth, backgroundHeight, backgroundHeight, 0, 0, topNear, bottomNear);
    }

    public void setTop(int top, int backgroundWidth, int backgroundHeight, int heightOffset, int blurredViewTopOffset, int blurredViewBottomOffset, boolean topNear, boolean bottomNear) {
        if (crossfadeFromDrawable != null) {
            crossfadeFromDrawable.setTop(top, backgroundWidth, backgroundHeight, heightOffset, blurredViewTopOffset, blurredViewBottomOffset, topNear, bottomNear);
        }
        int color;
        int gradientColor1;
        int gradientColor2;
        int gradientColor3;
        boolean animatedGradient;
        if (overrideColor != null) {
            color = overrideColor;
            gradientColor1 = 0;
            gradientColor2 = 0;
            gradientColor3 = 0;
            animatedGradient = false;
        } else if (isOut && isCompact()) {
            color = getCompactOutColor();
            gradientColor1 = 0;
            gradientColor2 = 0;
            gradientColor3 = 0;
            animatedGradient = false;
        } else if (isOut) {
            color = getColor(isSelected ? Theme.key_chat_outBubbleSelected : Theme.key_chat_outBubble);
            gradientColor1 = getCurrentColor(Theme.key_chat_outBubbleGradient1);
            gradientColor2 = getCurrentColor(Theme.key_chat_outBubbleGradient2);
            gradientColor3 = getCurrentColor(Theme.key_chat_outBubbleGradient3);
            animatedGradient = getCurrentColor(Theme.key_chat_outBubbleGradientAnimated) != 0;
        } else {
            color = getColor(isSelected ? Theme.key_chat_inBubbleSelected : Theme.key_chat_inBubble);
            gradientColor1 = 0;
            gradientColor2 = 0;
            gradientColor3 = 0;
            animatedGradient = false;
        }
        if (gradientColor1 != 0) {
            color = getColor(Theme.key_chat_outBubble);
        }
        int num = 0;
        if (themePreview) {
            num = 2;
        } else {
            num = currentType == TYPE_PREVIEW ? 1 : 0;
        }
        if (!isCrossfadeBackground && gradientColor2 != 0 && animatedGradient && motionBackground[num] != null) {
            int[] colors = motionBackground[num].getColors();
            currentColor = colors[0];
            currentGradientColor1 = colors[1];
            currentGradientColor2 = colors[2];
            currentGradientColor3 = colors[3];
        }
        if (isCrossfadeBackground && gradientColor2 != 0 && animatedGradient) {
            if (backgroundHeight != currentBackgroundHeight || crosfadeFromBitmapShader == null || currentColor != color || currentGradientColor1 != gradientColor1 || currentGradientColor2 != gradientColor2 || currentGradientColor3 != gradientColor3 || currentAnimateGradient != animatedGradient) {
                if (crosfadeFromBitmap == null) {
                    crosfadeFromBitmap = Bitmap.createBitmap(60, 80, Bitmap.Config.ARGB_8888);
                    crosfadeFromBitmap.setHasAlpha(false);
                    crosfadeFromBitmapShader = new BitmapShader(crosfadeFromBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                }
                if (motionBackground[num] == null) {
                    motionBackground[num] = new MotionBackgroundDrawable();
                    if (currentType != TYPE_PREVIEW) {
                        motionBackground[num].setPostInvalidateParent(true);
                    }
                }
                motionBackground[num].setColors(color, gradientColor1, gradientColor2, gradientColor3, crosfadeFromBitmap);
                crosfadeFromBitmapShader.setLocalMatrix(matrix);
            }
            gradientShader = crosfadeFromBitmapShader;
            paint.setShader(gradientShader);
            paint.setColor(0xffffffff);
            currentColor = color;
            currentAnimateGradient = animatedGradient;
            currentGradientColor1 = gradientColor1;
            currentGradientColor2 = gradientColor2;
            currentGradientColor3 = gradientColor3;
        } else if (gradientColor1 != 0 && (gradientShader == null || backgroundHeight != currentBackgroundHeight || currentColor != color || currentGradientColor1 != gradientColor1 || currentGradientColor2 != gradientColor2 || currentGradientColor3 != gradientColor3 || currentAnimateGradient != animatedGradient)) {
            if (gradientColor2 != 0 && animatedGradient) {
                if (motionBackground[num] == null) {
                    motionBackground[num] = new MotionBackgroundDrawable();
                    if (currentType != TYPE_PREVIEW) {
                        motionBackground[num].setPostInvalidateParent(true);
                    }
                }
                motionBackground[num].setColors(color, gradientColor1, gradientColor2, gradientColor3);
                gradientShader = motionBackground[num].getBitmapShader();
            } else {
                if (gradientColor2 != 0) {
                    if (gradientColor3 != 0) {
                        int[] colors = new int[]{gradientColor3, gradientColor2, gradientColor1, color};
                        gradientShader = new LinearGradient(0, blurredViewTopOffset, 0, backgroundHeight, colors, null, Shader.TileMode.CLAMP);
                    } else {
                        int[] colors = new int[]{gradientColor2, gradientColor1, color};
                        gradientShader = new LinearGradient(0, blurredViewTopOffset, 0, backgroundHeight, colors, null, Shader.TileMode.CLAMP);
                    }
                } else {
                    int[] colors = new int[]{gradientColor1, color};
                    gradientShader = new LinearGradient(0, blurredViewTopOffset, 0, backgroundHeight, colors, null, Shader.TileMode.CLAMP);
                }
            }
            paint.setShader(gradientShader);
            currentColor = color;
            currentAnimateGradient = animatedGradient;
            currentGradientColor1 = gradientColor1;
            currentGradientColor2 = gradientColor2;
            currentGradientColor3 = gradientColor3;
            paint.setColor(0xffffffff);
        } else if (gradientColor1 == 0) {
            if (gradientShader != null) {
                gradientShader = null;
                paint.setShader(null);
            }
            paint.setColor(color);
        }
        if (gradientShader instanceof BitmapShader) {
            motionBackground[num].setBounds(0, blurredViewTopOffset, backgroundWidth, backgroundHeight - heightOffset);
        }
        currentBackgroundHeight = backgroundHeight;

        topY = top - (gradientShader instanceof BitmapShader ? heightOffset : 0);
        isTopNear = topNear;
        isBottomNear = bottomNear;
    }

    public void setTopBottomNear(boolean topNear, boolean bottomNear) {
        isTopNear = topNear;
        isBottomNear = bottomNear;
    }

    public int getTopY() {
        return topY;
    }

    private int dp(float value) {
        if (currentType == TYPE_PREVIEW) {
            return (int) Math.ceil(3 * value);
        } else {
            return AndroidUtilities.dp(value);
        }
    }

    public Paint getPaint() {
        return paint;
    }

    public Drawable[] getShadowDrawables() {
        return shadowDrawable;
    }

    public Drawable getBackgroundDrawable() {
        cgCheckBubbleSettings();
        int newRad;
        if (overrideRoundRadius != 0) {
            newRad = overrideRoundRadius;
        } else if (overrideRounding > 0) {
            newRad = 0;
        } else {
            newRad = dp(SharedConfig.bubbleRadius);
        }
        int idx;
        if (isTopNear && isBottomNear) {
            idx = 3;
        } else if (isTopNear) {
            idx = 2;
        } else if (isBottomNear) {
            idx = 1;
        } else {
            idx = 0;
        }
        int idx2;
        if (isSelected && botButtonsBottom) {
            idx2 = 3;
        } else if (isSelected) {
            idx2 = 1;
        } else if (botButtonsBottom) {
            idx2 = 2;
        } else {
            idx2 = 0;
        }
        int color;
        if (overrideColor != null) {
            color = overrideColor;
        } else if (isOut && isCompact()) {
            color = getCompactOutColor();
        } else if (isSelected) {
            color = getColor(isOut ? Theme.key_chat_outBubbleSelected : Theme.key_chat_inBubbleSelected);
        } else {
            color = getColor(isOut ? Theme.key_chat_outBubble : Theme.key_chat_inBubble);
        }

        boolean drawWithShadow = shadow && gradientShader == null && !isSelected && !isCrossfadeBackground && !isCompact();
        int shadowColor = getColor(isOut ? Theme.key_chat_outBubbleShadow : Theme.key_chat_inBubbleShadow);
        final int cgOutset = cgGetTailOutset();
        if (lastDrawWithShadow != drawWithShadow || currentBackgroundDrawableRadius[idx2][idx] != newRad || (drawWithShadow && shadowDrawableColor[idx] != shadowColor) || backgroundDrawableColor[idx2][idx] != color || cgBackgroundOutset[idx2][idx] != cgOutset) {
            currentBackgroundDrawableRadius[idx2][idx] = newRad;
            cgBackgroundOutset[idx2][idx] = cgOutset;
            renderingBackgroundCache = true;
            try {
                Bitmap bitmap = Bitmap.createBitmap(dp(50) + cgOutset, dp(40), Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(bitmap);
                final int cgWidth = cgPrepareTailBitmap(canvas, bitmap, cgOutset);

                backupRect.set(getBounds());

                if (drawWithShadow) {
                    shadowDrawableColor[idx] = shadowColor;

                    Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

                    LinearGradient gradientShader = new LinearGradient(0, 0, 0, dp(40), new int[]{0x155F6569, 0x295F6569}, null, Shader.TileMode.CLAMP);
                    shadowPaint.setShader(gradientShader);
                    shadowPaint.setColorFilter(new PorterDuffColorFilter(shadowColor, PorterDuff.Mode.MULTIPLY));

                    shadowPaint.setShadowLayer(2, 0, 1, 0xffffffff);
                    if (AndroidUtilities.density > 1) {
                        setBounds(-1, -1, cgWidth + 1, bitmap.getHeight() + 1);
                    } else {
                        setBounds(0, 0, cgWidth, bitmap.getHeight());
                    }
                    draw(canvas, shadowPaint);

                    if (AndroidUtilities.density > 1) {
                        shadowPaint.setColor(0);
                        shadowPaint.setShadowLayer(0, 0, 0, 0);
                        shadowPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
                        setBounds(0, 0, cgWidth, bitmap.getHeight());
                        draw(canvas, shadowPaint);
                    }
                }

                Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                shadowPaint.setColor(color);
                setBounds(0, 0, cgWidth, bitmap.getHeight());
                draw(canvas, shadowPaint);
                if (cgHasStroke()) draw(canvas, cgGetStrokePaint(color, 255));

                backgroundDrawable[idx2][idx] = new NinePatchDrawable(bitmap, getByteBuffer(bitmap.getWidth() / 2 - 1, bitmap.getWidth() / 2 + 1, bitmap.getHeight() / 2 - 1, bitmap.getHeight() / 2 + 1, color).array(), new Rect(), null);
                setBounds(backupRect);
            } catch (Throwable ignore) {

            }
            renderingBackgroundCache = false;
        }
        lastDrawWithShadow = drawWithShadow;
        backgroundDrawableColor[idx2][idx] = color;
        return backgroundDrawable[idx2][idx];
    }

    public Drawable getTransitionDrawable(int color) {
        if (transitionDrawable == null) {
            Bitmap bitmap = Bitmap.createBitmap(dp(50), dp(40), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);

            backupRect.set(getBounds());

            Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            shadowPaint.setColor(0xffffffff);
            setBounds(0, 0, bitmap.getWidth(), bitmap.getHeight());
            draw(canvas, shadowPaint);

            transitionDrawable = new NinePatchDrawable(bitmap, getByteBuffer(bitmap.getWidth() / 2 - 1, bitmap.getWidth() / 2 + 1, bitmap.getHeight() / 2 - 1, bitmap.getHeight() / 2 + 1, Color.WHITE).array(), new Rect(), null);
            setBounds(backupRect);
        }
        if (transitionDrawableColor != color) {
            transitionDrawableColor = color;
            transitionDrawable.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.MULTIPLY));
        }

        return transitionDrawable;
    }

    public MotionBackgroundDrawable getMotionBackgroundDrawable() {
        if (themePreview) {
            return motionBackground[2];
        }
        return motionBackground[currentType == TYPE_PREVIEW ? 1 : 0];
    }

    public Drawable getShadowDrawable() {
        if (isCrossfadeBackground || isCompact()) {
            return null;
        }
        if (gradientShader == null && !isSelected && crossfadeFromDrawable == null) {
            return null;
        }
        cgCheckBubbleSettings();
        int newRad = dp(SharedConfig.bubbleRadius);
        int idx;
        if (isTopNear && isBottomNear) {
            idx = 3;
        } else if (isTopNear) {
            idx = 2;
        } else if (isBottomNear) {
            idx = 1;
        } else {
            idx = 0;
        }
        boolean forceSetColor = false;
        final int cgOutset = cgGetTailOutset();
        if (currentShadowDrawableRadius[idx] != newRad || cgShadowOutset[idx] != cgOutset) {
            currentShadowDrawableRadius[idx] = newRad;
            cgShadowOutset[idx] = cgOutset;
            if (shadowDrawableBitmap[idx] != null) {
                shadowDrawableBitmap[idx].recycle();
            }
            try {
                Bitmap bitmap = Bitmap.createBitmap(dp(50) + cgOutset, dp(40), Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(bitmap);
                final int cgWidth = cgPrepareTailBitmap(canvas, bitmap, cgOutset);

                Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

                LinearGradient gradientShader = new LinearGradient(0, 0, 0, dp(40), new int[]{0x155F6569, 0x295F6569}, null, Shader.TileMode.CLAMP);
                shadowPaint.setShader(gradientShader);

                shadowPaint.setShadowLayer(2, 0, 1, 0xffffffff);
                if (AndroidUtilities.density > 1) {
                    setBounds(-1, -1, cgWidth + 1, bitmap.getHeight() + 1);
                } else {
                    setBounds(0, 0, cgWidth, bitmap.getHeight());
                }
                draw(canvas, shadowPaint);

                int centralColorHint = NinePatchBuilder.NO_COLOR;
                if (AndroidUtilities.density > 1) {
                    centralColorHint = NinePatchBuilder.TRANSPARENT_COLOR;
                    shadowPaint.setColor(0);
                    shadowPaint.setShadowLayer(0, 0, 0, 0);
                    shadowPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
                    setBounds(0, 0, cgWidth, bitmap.getHeight());
                    draw(canvas, shadowPaint);
                }

                shadowDrawableBitmap[idx] = bitmap;
                shadowDrawable[idx] = new NinePatchDrawable(bitmap, getByteBuffer(bitmap.getWidth() / 2 - 1, bitmap.getWidth() / 2 + 1, bitmap.getHeight() / 2 - 1, bitmap.getHeight() / 2 + 1, centralColorHint).array(), new Rect(), null);
                shadowDrawable[idx] = cgWrapTailOutset(shadowDrawable[idx], cgOutset);
                forceSetColor = true;
            } catch (Throwable ignore) {

            }
        }
        int color = getColor(isOut ? Theme.key_chat_outBubbleShadow : Theme.key_chat_inBubbleShadow);
        if (shadowDrawable[idx] != null && (shadowDrawableColor[idx] != color || forceSetColor)) {
            shadowDrawable[idx].setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.MULTIPLY));
            shadowDrawableColor[idx] = color;
        }
        return shadowDrawable[idx];
    }

    @Override
    protected void finalize() throws Throwable {
        super.finalize();

        for (Bitmap bitmap : shadowDrawableBitmap) {
            if (bitmap != null) {
                bitmap.recycle();
            }
        }
        Arrays.fill(shadowDrawableBitmap, null);
        Arrays.fill(shadowDrawable, null);
        Arrays.fill(currentShadowDrawableRadius, -1);
    }

    private static ByteBuffer getByteBuffer(int x1, int x2, int y1, int y2, int centralColorHint) {
        return NinePatchBuilder.createNinePatchChunk(x1, x2, y1, y2, 0, 0, 0, 0, centralColorHint);
    }

    public void drawCached(Canvas canvas, PathDrawParams patchDrawCacheParams, Paint paintToUse) {
        this.pathDrawCacheParams = patchDrawCacheParams;
        if (crossfadeFromDrawable != null) {
            crossfadeFromDrawable.pathDrawCacheParams = patchDrawCacheParams;
        }
        draw(canvas, paintToUse);
        this.pathDrawCacheParams = null;
        if (crossfadeFromDrawable != null) {
            crossfadeFromDrawable.pathDrawCacheParams = null;
        }
    }

    public void drawCached(Canvas canvas, PathDrawParams patchDrawCacheParams) {
        drawCached(canvas, patchDrawCacheParams, null);
    }

    @Override
    public void draw(Canvas canvas) {
        if (crossfadeFromDrawable != null) {
            crossfadeFromDrawable.draw(canvas);
            setAlpha((int) (255 * crossfadeProgress));
            draw(canvas, null);
            setAlpha(255);
        } else {
            draw(canvas, null);
        }
    }

    public void draw(Canvas canvas, Paint paintToUse) {
        if (!isOut && isCompact() && !renderingBackgroundCache) {
            return;
        }
        Rect bounds = getBounds();
        if (paintToUse == null && paint.getStyle() == Paint.Style.FILL && gradientShader == null && overrideRoundRadius == 0 && overrideRounding <= 0) {
            Drawable background = getBackgroundDrawable();
            if (background != null) {
                cgSetBackgroundBounds(background, bounds);
                background.draw(canvas);
                return;
            }
        }

        int padding = dp(2);
        int rad;
        int nearRad;
        if (overrideRoundRadius != 0) {
            rad = overrideRoundRadius;
            nearRad = overrideRoundRadius;
        } else if (overrideRounding > 0) {
            rad = AndroidUtilities.lerp(dp(SharedConfig.bubbleRadius), Math.min(bounds.width(), bounds.height()) / 2, overrideRounding);
            nearRad = AndroidUtilities.lerp(dp(Math.min(6, SharedConfig.bubbleRadius)), Math.min(bounds.width(), bounds.height()) / 2, overrideRounding);
        } else if (currentType == TYPE_PREVIEW) {
            rad = dp(6);
            nearRad = dp(6);
        } else {
            rad = dp(SharedConfig.bubbleRadius);
            nearRad = dp(Math.min(6, SharedConfig.bubbleRadius));
        }
        int smallRad = dp(6);

        Paint p = paintToUse == null ? paint : paintToUse;

        if (paintToUse == null && gradientShader != null) {
            matrix.reset();
            applyMatrixScale();
            matrix.postTranslate(0, -topY);
            gradientShader.setLocalMatrix(matrix);
        }

        int top = Math.max(bounds.top, 0);
        boolean drawFullBottom, drawFullTop;
        if (pathDrawCacheParams != null && bounds.height() < currentBackgroundHeight) {
            drawFullBottom = true;
            drawFullTop = true;
        } else {
            drawFullBottom = true; //currentType == TYPE_MEDIA ? topY + bounds.bottom - smallRad * 2 < currentBackgroundHeight : topY + bounds.bottom - rad < currentBackgroundHeight;
            drawFullTop = true; // topY + rad * 2 >= 0;
        }
        Path path;
        boolean invalidatePath;
        if (pathDrawCacheParams != null) {
            path = pathDrawCacheParams.path;
            invalidatePath = pathDrawCacheParams.invalidatePath(bounds, drawFullBottom, drawFullTop);
        } else {
            path = this.path;
            invalidatePath = true;
        }
        if (invalidatePath || overrideRoundRadius != 0) {
            generatePath(path, bounds, padding, rad, smallRad, nearRad, top, drawFullBottom, drawFullTop, paintToUse != null);
        }

        canvas.drawPath(path, p);
        if (gradientShader != null && isSelected && paintToUse == null) {
            int color = getColor(Theme.key_chat_outBubbleGradientSelectedOverlay);
            selectedPaint.setColor(ColorUtils.setAlphaComponent(color, (int) (Color.alpha(color) * alpha / 255f)));
            canvas.drawPath(path, selectedPaint);
        }
        if (paintToUse == null && cgHasStroke()) {
            canvas.drawPath(path, cgGetStrokePaint(getColor(isOut ? (isSelected ? Theme.key_chat_outBubbleSelected : Theme.key_chat_outBubble) : (isSelected ? Theme.key_chat_inBubbleSelected : Theme.key_chat_inBubble)), alpha));
        }
    }

    public Path makePath() {
        return makePath(pathDrawCacheParams);
    }

    public Path makePath(PathDrawParams pathDrawCacheParams) {
        Rect bounds = getBounds();
        int padding = dp(2);
        int rad;
        int nearRad;
        if (overrideRoundRadius != 0) {
            rad = overrideRoundRadius;
            nearRad = overrideRoundRadius;
        } else if (overrideRounding > 0) {
            rad = AndroidUtilities.lerp(dp(SharedConfig.bubbleRadius), Math.min(bounds.width(), bounds.height()) / 2, overrideRounding);
            nearRad = AndroidUtilities.lerp(dp(Math.min(6, SharedConfig.bubbleRadius)), Math.min(bounds.width(), bounds.height()) / 2, overrideRounding);
        } else if (currentType == TYPE_PREVIEW) {
            rad = dp(6);
            nearRad = dp(6);
        } else {
            rad = dp(SharedConfig.bubbleRadius);
            nearRad = dp(Math.min(6, SharedConfig.bubbleRadius));
        }
        int smallRad = dp(6);
        int top = Math.max(bounds.top, 0);
        boolean drawFullBottom, drawFullTop;
        if (pathDrawCacheParams != null && bounds.height() < currentBackgroundHeight) {
            drawFullBottom = true;
            drawFullTop = true;
        } else {
            drawFullBottom = currentType == TYPE_MEDIA ? topY + bounds.bottom - smallRad * 2 < currentBackgroundHeight : topY + bounds.bottom - rad < currentBackgroundHeight;
            drawFullTop = topY + rad * 2 >= 0;
        }
        Path path;
        boolean invalidatePath;
        if (pathDrawCacheParams != null) {
            path = pathDrawCacheParams.path;
            invalidatePath = pathDrawCacheParams.invalidatePath(bounds, drawFullBottom, drawFullTop);
        } else {
            path = this.path;
            invalidatePath = true;
        }
        if (invalidatePath || overrideRoundRadius != 0) {
            generatePath(path, bounds, padding, rad, smallRad, nearRad, top, drawFullBottom, drawFullTop, true);
        }
        return path;
    }

    private void generatePath(Path path, Rect bounds, int padding, int rad, int smallRad, int nearRad, int top, boolean drawFullBottom, boolean drawFullTop, boolean customPaint) {
        path.rewind();
        int heightHalf = (bounds.height() - padding) >> 1;
        if (rad > heightHalf) {
            rad = heightHalf;
        }
        if (isOut) {
            // LEFT-BOTTOM <- RIGHT-BOTTOM
            if (drawFullBubble || currentType == TYPE_PREVIEW || customPaint || drawFullBottom) {
                int radToUse = botButtonsBottom ? nearRad : rad;
                if (cgMoveToTail(path, bounds, padding, rad, nearRad)) {

                } else if (currentType == TYPE_MEDIA) {
                    path.moveTo(bounds.right - dp(8) - radToUse, bounds.bottom - padding);
                } else {
                    path.moveTo(bounds.right - dp(2.6f), bounds.bottom - padding);
                }
                path.lineTo(bounds.left + padding + radToUse, bounds.bottom - padding);
                rect.set(bounds.left + padding, bounds.bottom - padding - radToUse * 2, bounds.left + padding + radToUse * 2, bounds.bottom - padding);
                path.arcTo(rect, 90, 90, false);
            } else {
                path.moveTo(bounds.right - dp(8), top - topY + currentBackgroundHeight);
                path.lineTo(bounds.left + padding, top - topY + currentBackgroundHeight);
            }
            if (drawFullBubble || currentType == TYPE_PREVIEW || customPaint || drawFullTop) {
                // LEFT-BOTTOM -> LEFT-TOP
                path.lineTo(bounds.left + padding, bounds.top + padding + rad);
                rect.set(bounds.left + padding, bounds.top + padding, bounds.left + padding + rad * 2, bounds.top + padding + rad * 2);
                path.arcTo(rect, 180, 90, false);

                // LEFT-TOP -> RIGHT-TOP
                int radToUse = isTopNear ? nearRad : rad;
                if (currentType == TYPE_MEDIA) {
                    path.lineTo(bounds.right - padding - radToUse, bounds.top + padding);
                    rect.set(bounds.right - padding - radToUse * 2, bounds.top + padding, bounds.right - padding, bounds.top + padding + radToUse * 2);
                } else {
                    path.lineTo(bounds.right - dp(8) - radToUse, bounds.top + padding);
                    rect.set(bounds.right - dp(8) - radToUse * 2, bounds.top + padding, bounds.right - dp(8), bounds.top + padding + radToUse * 2);
                }
                path.arcTo(rect, 270, 90, false);
            } else {
                // LEFT-BOTTOM -> LEFT-TOP
                path.lineTo(bounds.left + padding, top - topY - dp(2));

                // LEFT-TOP -> RIGHT-TOP
                if (currentType == TYPE_MEDIA) {
                    path.lineTo(bounds.right - padding, top - topY - dp(2));
                } else {
                    path.lineTo(bounds.right - dp(8), top - topY - dp(2));
                }
            }
            // RIGHT-TOP -> RIGHT-BOTTOM
            if (currentType == TYPE_MEDIA) {
                if (cgLineToTail(path, bounds, padding, rad, nearRad)) {

                } else if (customPaint || drawFullBottom) {
                    int radToUse = isBottomNear ? nearRad : rad;

                    path.lineTo(bounds.right - padding, bounds.bottom - padding - radToUse);
                    rect.set(bounds.right - padding - radToUse * 2, bounds.bottom - padding - radToUse * 2, bounds.right - padding, bounds.bottom - padding);
                    path.arcTo(rect, 0, 90, false);
                } else {
                    path.lineTo(bounds.right - padding, top - topY + currentBackgroundHeight);
                }
            } else {
                if (drawFullBubble || currentType == TYPE_PREVIEW || customPaint || drawFullBottom) {
                    if (!cgLineToTail(path, bounds, padding, rad, nearRad)) {
                        path.lineTo(bounds.right - dp(8), bounds.bottom - padding - smallRad - dp(3));
                        rect.set(bounds.right - dp(8), bounds.bottom - padding - smallRad * 2 - dp(9), bounds.right - dp(7) + smallRad * 2, bounds.bottom - padding - dp(1));
                        path.arcTo(rect, 180, -83, false);
                    }
                } else {
                    path.lineTo(bounds.right - dp(8), top - topY + currentBackgroundHeight);
                }
            }
        } else {
            if (drawFullBubble || currentType == TYPE_PREVIEW || customPaint || drawFullBottom) {
                int radToUse = botButtonsBottom ? nearRad : rad;

                if (cgMoveToTail(path, bounds, padding, rad, nearRad)) {

                } else if (currentType == TYPE_MEDIA) {
                    path.moveTo(bounds.left + dp(8) + radToUse, bounds.bottom - padding);
                } else {
                    path.moveTo(bounds.left + dp(2.6f), bounds.bottom - padding);
                }
                path.lineTo(bounds.right - padding - radToUse, bounds.bottom - padding);
                rect.set(bounds.right - padding - radToUse * 2, bounds.bottom - padding - radToUse * 2, bounds.right - padding, bounds.bottom - padding);
                path.arcTo(rect, 90, -90, false);
            } else {
                path.moveTo(bounds.left + dp(8), top - topY + currentBackgroundHeight);
                path.lineTo(bounds.right - padding, top - topY + currentBackgroundHeight);
            }
            if (drawFullBubble || currentType == TYPE_PREVIEW || customPaint || drawFullTop) {
                path.lineTo(bounds.right - padding, bounds.top + padding + rad);
                rect.set(bounds.right - padding - rad * 2, bounds.top + padding, bounds.right - padding, bounds.top + padding + rad * 2);
                path.arcTo(rect, 0, -90, false);

                int radToUse = isTopNear ? nearRad : rad;
                if (currentType == TYPE_MEDIA) {
                    path.lineTo(bounds.left + padding + radToUse, bounds.top + padding);
                    rect.set(bounds.left + padding, bounds.top + padding, bounds.left + padding + radToUse * 2, bounds.top + padding + radToUse * 2);
                } else {
                    path.lineTo(bounds.left + dp(8) + radToUse, bounds.top + padding);
                    rect.set(bounds.left + dp(8), bounds.top + padding, bounds.left + dp(8) + radToUse * 2, bounds.top + padding + radToUse * 2);
                }
                path.arcTo(rect, 270, -90, false);
            } else {
                path.lineTo(bounds.right - padding, top - topY - dp(2));
                if (currentType == TYPE_MEDIA) {
                    path.lineTo(bounds.left + padding, top - topY - dp(2));
                } else {
                    path.lineTo(bounds.left + dp(8), top - topY - dp(2));
                }
            }
            if (currentType == TYPE_MEDIA) {
                if (cgLineToTail(path, bounds, padding, rad, nearRad)) {

                } else if (customPaint || drawFullBottom) {
                    int radToUse = isBottomNear || botButtonsBottom ? nearRad : rad;

                    path.lineTo(bounds.left + padding, bounds.bottom - padding - radToUse);
                    rect.set(bounds.left + padding, bounds.bottom - padding - radToUse * 2, bounds.left + padding + radToUse * 2, bounds.bottom - padding);
                    path.arcTo(rect, 180, -90, false);
                } else {
                    path.lineTo(bounds.left + padding, top - topY + currentBackgroundHeight);
                }
            } else {
                if (drawFullBubble || currentType == TYPE_PREVIEW || customPaint || drawFullBottom) {
                    if (!cgLineToTail(path, bounds, padding, rad, nearRad)) {
                        path.lineTo(bounds.left + dp(8), bounds.bottom - padding - smallRad - dp(3));
                        rect.set(bounds.left + dp(7) - smallRad * 2, bounds.bottom - padding - smallRad * 2 - dp(9), bounds.left + dp(8), bounds.bottom - padding - dp(1));
                        path.arcTo(rect, 0, 83, false);
                    }
                } else {
                    path.lineTo(bounds.left + dp(8), top - topY + currentBackgroundHeight);
                }
            }
        }
        path.close();
    }

    public void setDrawFullBubble(boolean drawFullBuble) {
        this.drawFullBubble = drawFullBuble;
    }

    @Override
    public void setAlpha(int alpha) {
        if (this.alpha != alpha || this.paint.getAlpha() != alpha) {
            this.alpha = alpha;
            paint.setAlpha(alpha);
            if (isOut) {
                selectedPaint.setAlpha((int) (Color.alpha(getColor(Theme.key_chat_outBubbleGradientSelectedOverlay)) * (alpha / 255.0f)));
            }
        }
        if (gradientShader == null) {
            Drawable background = getBackgroundDrawable();
            if (background.getAlpha() != alpha) {
                background.setAlpha(alpha);
            }
        }
    }

    @Override
    public void setColorFilter(int color, PorterDuff.Mode mode) {

    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {

    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSPARENT;
    }

    @Override
    public void setBounds(int left, int top, int right, int bottom) {
        super.setBounds(left, top, right, bottom);
        if (crossfadeFromDrawable != null) {
            crossfadeFromDrawable.setBounds(left, top, right, bottom);
        }
    }

    public void setRoundRadius(int radius) {
        this.overrideRoundRadius = radius;
    }

    public void setRoundingRadius(float rounding) {
        this.overrideRounding = rounding;
    }

    public void setResourceProvider(Theme.ResourcesProvider resourcesProvider) {
        this.resourcesProvider = resourcesProvider;
    }

    public static class PathDrawParams {
        Path path = new Path();
        Rect lastRect = new Rect();
        boolean lastDrawFullTop;
        boolean lastDrawFullBottom;
        int cgSettingsVersion = -1;

        public boolean invalidatePath(Rect bounds, boolean drawFullBottom, boolean drawFullTop) {
            boolean invalidate = lastRect.isEmpty() || lastRect.top != bounds.top || lastRect.bottom != bounds.bottom || lastRect.right != bounds.right || lastRect.left != bounds.left || lastDrawFullTop != drawFullTop || lastDrawFullBottom != drawFullBottom || !drawFullTop || !drawFullBottom || cgSettingsVersion != cgGlobalSettingsVersion;
            cgSettingsVersion = cgGlobalSettingsVersion;
            lastDrawFullTop = drawFullTop;
            lastDrawFullBottom = drawFullBottom;
            lastRect.set(bounds);
            return invalidate;
        }

        public Path getPath() {
            return path;
        }
    }

    /** Cherrygram start */
    private boolean cgTailStarted;
    private static int cgTailStyle = CherrygramMessagesConfig.INSTANCE.getBubbleTailStyle();
    private static int cgStrokeWidth = CherrygramMessagesConfig.INSTANCE.getBubbleStroke() ? CherrygramMessagesConfig.INSTANCE.getBubbleStrokeWidth() : 0;
    private static int cgStrokeColorIn = CherrygramMessagesConfig.INSTANCE.getBubbleStrokeColorIn();
    private static int cgStrokeColorOut = CherrygramMessagesConfig.INSTANCE.getBubbleStrokeColorOut();
    private static int cgGlobalSettingsVersion;
    private static int cgTailFromStyle;
    private static float cgTailProgress = 1f;
    private int cgSettingsVersion;

    private Paint cgStrokePaint;
    private static final ColorFilter CG_STROKE_DARKEN = new LightingColorFilter(0xD1D1D1, 0);
    private static final ColorFilter CG_STROKE_LIGHTEN = new LightingColorFilter(0xCCCCCC, 0x333333);
    private final int[][] cgBackgroundOutset = new int[4][4];
    private final int[] cgShadowOutset = new int[4];
    private final Path cgFullPath = new Path();
    private final float[] cgTail = new float[14];
    private final float[] cgTailFrom = new float[14];

    public static void cgReloadBubbleSettings() {
        cgTailStyle = CherrygramMessagesConfig.INSTANCE.getBubbleTailStyle();
        cgStrokeWidth = CherrygramMessagesConfig.INSTANCE.getBubbleStroke() ? CherrygramMessagesConfig.INSTANCE.getBubbleStrokeWidth() : 0;
        cgStrokeColorIn = CherrygramMessagesConfig.INSTANCE.getBubbleStrokeColorIn();
        cgStrokeColorOut = CherrygramMessagesConfig.INSTANCE.getBubbleStrokeColorOut();
        cgGlobalSettingsVersion++;
    }

    public static void cgSetTailMorph(int fromStyle, float progress) {
        cgTailFromStyle = fromStyle;
        cgTailProgress = progress;
        cgGlobalSettingsVersion++;
    }

    private void cgCheckBubbleSettings() {
        if (cgSettingsVersion != cgGlobalSettingsVersion) {
            cgSettingsVersion = cgGlobalSettingsVersion;
            for (int[] radius : currentBackgroundDrawableRadius) {
                Arrays.fill(radius, -1);
            }
            Arrays.fill(currentShadowDrawableRadius, -1);
            transitionDrawable = null;
            transitionDrawableColor = 0;
        }
    }

    private boolean cgHasStroke() {
        return cgStrokeWidth > 0 && currentType != TYPE_PREVIEW && overrideColor == null && !isCompact();
    }

    private Paint cgGetStrokePaint(int bubbleColor, int alpha) {
        if (cgStrokePaint == null) {
            cgStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            cgStrokePaint.setStyle(Paint.Style.STROKE);
            cgStrokePaint.setStrokeJoin(Paint.Join.ROUND);
        }
        int color = isOut ? cgStrokeColorOut : cgStrokeColorIn;
        final boolean gradient = color == 0 && gradientShader != null && !renderingBackgroundCache;
        if (gradient) {
            color = 0xFFFFFFFF;
            cgStrokePaint.setShader(gradientShader);
            cgStrokePaint.setColorFilter(cgGetGradientBrightness() > 0.5f ? CG_STROKE_DARKEN : CG_STROKE_LIGHTEN);
        } else {
            cgStrokePaint.setShader(null);
            cgStrokePaint.setColorFilter(null);
            if (color == 0) {
                bubbleColor = ColorUtils.setAlphaComponent(bubbleColor, 0xFF);
                color = ColorUtils.compositeColors(AndroidUtilities.computePerceivedBrightness(bubbleColor) > 0.5f ? 0x2E000000 : 0x33FFFFFF, bubbleColor);
            }
        }
        cgStrokePaint.setStrokeWidth(AndroidUtilities.dpf2(cgStrokeWidth / 4f));
        cgStrokePaint.setColor(color);
        cgStrokePaint.setAlpha((int) (Color.alpha(color) * alpha / 255f));
        return cgStrokePaint;
    }

    private float cgGetGradientBrightness() {
        float sum = AndroidUtilities.computePerceivedBrightness(ColorUtils.setAlphaComponent(currentColor, 0xFF));
        int count = 1;
        if (currentGradientColor1 != 0) {
            sum += AndroidUtilities.computePerceivedBrightness(ColorUtils.setAlphaComponent(currentGradientColor1, 0xFF));
            count++;
        }
        if (currentGradientColor2 != 0) {
            sum += AndroidUtilities.computePerceivedBrightness(ColorUtils.setAlphaComponent(currentGradientColor2, 0xFF));
            count++;
        }
        if (currentGradientColor3 != 0) {
            sum += AndroidUtilities.computePerceivedBrightness(ColorUtils.setAlphaComponent(currentGradientColor3, 0xFF));
            count++;
        }
        return sum / count;
    }

    private float cgDpf(float value) {
        return currentType == TYPE_PREVIEW ? 3 * value : AndroidUtilities.dpf2(value);
    }

    private float cgTailX(float edgeX, float x) {
        return isOut ? edgeX + x : edgeX - x;
    }

    private void cgFillTail(float[] p, int style, int r) {
        if (style == CherrygramMessagesConfig.BUBBLE_TAIL_NONE) {
            float s = (float) Math.sin(Math.PI / 4);
            float k = (float) (4 / 3.0 * Math.tan(Math.PI / 16));
            float mx = -r + r * s, mh = r - r * s;
            cgSet(p, mx, mh, mx, mh, 0, 0, 45, r, 0, r - k * r, mx + k * r * s, mh + k * r * s, mx, mh);
        } else if (style == CherrygramMessagesConfig.BUBBLE_TAIL_IOS) {
            float notch = Math.min(cgDpf(7.3f), r);
            float th = r > 0 ? (float) Math.toDegrees(Math.acos((r - notch) / r)) : 90;
            float ph = r - r * (float) Math.sin(Math.toRadians(th));
            cgSet(p, cgDpf(5.3f), 0, -cgDpf(4.4f), 0, cgDpf(0.94f), -0.05f * ph, th, cgDpf(8.7f), 0, cgDpf(4.6f), cgDpf(3.4f), cgDpf(0.46f), cgDpf(5.3f), 0);
        } else {
            float tip = cgDpf(5.4f);
            float third = (tip + r) / 3;
            cgSet(p, tip, 0, tip - third, 0, third, 0, 90, cgDpf(11f), 0, cgDpf(5.95f), cgDpf(2.45f), cgDpf(1.69f), cgDpf(5.71f), cgDpf(1.07f));
        }
    }

    private static void cgSet(float[] p, float... values) {
        System.arraycopy(values, 0, p, 0, p.length);
    }

    private boolean cgHasMediaTail() {
        return currentType == TYPE_MEDIA && !isBottomNear && overrideRoundRadius == 0 && overrideRounding <= 0;
    }

    private int cgGetTailOutset() {
        return cgHasMediaTail() && !(cgTailStyle == CherrygramMessagesConfig.BUBBLE_TAIL_NONE && cgTailProgress >= 1f) ? dp(6) : 0;
    }

    private int cgPrepareTailBitmap(Canvas canvas, Bitmap bitmap, int outset) {
        if (!isOut) {
            canvas.translate(outset, 0);
        }
        return bitmap.getWidth() - outset;
    }

    private Drawable cgWrapTailOutset(Drawable drawable, int outset) {
        return outset == 0 ? drawable : new InsetDrawable(drawable, isOut ? 0 : -outset, 0, isOut ? -outset : 0, 0);
    }

    private void cgSetBackgroundBounds(Drawable background, Rect bounds) {
        final int outset = cgGetTailOutset();
        background.setBounds(bounds.left - (isOut ? 0 : outset), bounds.top, bounds.right + (isOut ? outset : 0), bounds.bottom);
    }

    private float cgTailEdgeX(Rect bounds, int padding) {
        final int inset = currentType == TYPE_MEDIA ? padding : dp(8);
        return isOut ? bounds.right - inset : bounds.left + inset;
    }

    private boolean cgMoveToTail(Path path, Rect bounds, int padding, int rad, int nearRad) {
        cgTailStarted = currentType == TYPE_MEDIA ? cgGetTailOutset() > 0 : !(cgTailStyle == CherrygramMessagesConfig.BUBBLE_TAIL_TELEGRAM && cgTailProgress >= 1f);
        if (!cgTailStarted) {
            return false;
        }
        int r = isBottomNear || botButtonsBottom ? nearRad : rad;
        float[] p = cgTail;
        cgFillTail(p, cgTailStyle, r);
        if (cgTailProgress < 1f) {
            cgFillTail(cgTailFrom, cgTailFromStyle, r);
            for (int i = 0; i < p.length; i++) {
                p[i] = AndroidUtilities.lerp(cgTailFrom[i], p[i], cgTailProgress);
            }
        }
        float bottom = bounds.bottom - padding;
        float edgeX = cgTailEdgeX(bounds, padding);
        double th = Math.toRadians(p[6]);
        float px = -r + r * (float) Math.cos(th);
        float ph = r - r * (float) Math.sin(th);
        path.moveTo(cgTailX(edgeX, p[0]), bottom - p[1]);
        path.cubicTo(cgTailX(edgeX, p[2]), bottom - p[3], cgTailX(edgeX, px + p[4]), bottom - ph - p[5], cgTailX(edgeX, px), bottom - ph);
        if (p[6] < 90 && r > 0) {
            if (isOut) {
                rect.set(edgeX - r * 2, bottom - r * 2, edgeX, bottom);
                path.arcTo(rect, p[6], 90 - p[6], false);
            } else {
                rect.set(edgeX, bottom - r * 2, edgeX + r * 2, bottom);
                path.arcTo(rect, 180 - p[6], p[6] - 90, false);
            }
        }
        return true;
    }

    private boolean cgLineToTail(Path path, Rect bounds, int padding, int rad, int nearRad) {
        if (!cgTailStarted) {
            return false;
        }
        cgTailStarted = false;
        float[] p = cgTail;
        float bottom = bounds.bottom - padding;
        float edgeX = cgTailEdgeX(bounds, padding);
        path.lineTo(edgeX, bottom - Math.min(p[7], bottom - bounds.top - padding - (isTopNear ? nearRad : rad)));
        path.cubicTo(cgTailX(edgeX, p[8]), bottom - p[9], cgTailX(edgeX, p[10]), bottom - p[11], cgTailX(edgeX, p[12]), bottom - p[13]);
        path.lineTo(cgTailX(edgeX, p[0]), bottom - p[1]);
        return true;
    }

    public Path cgMakeFullPath() {
        Rect bounds = getBounds();
        int rad;
        int nearRad;
        if (overrideRoundRadius != 0) {
            rad = overrideRoundRadius;
            nearRad = overrideRoundRadius;
        } else if (overrideRounding > 0) {
            rad = AndroidUtilities.lerp(dp(SharedConfig.bubbleRadius), Math.min(bounds.width(), bounds.height()) / 2, overrideRounding);
            nearRad = AndroidUtilities.lerp(dp(Math.min(6, SharedConfig.bubbleRadius)), Math.min(bounds.width(), bounds.height()) / 2, overrideRounding);
        } else {
            rad = dp(SharedConfig.bubbleRadius);
            nearRad = dp(Math.min(6, SharedConfig.bubbleRadius));
        }
        generatePath(cgFullPath, bounds, dp(2), rad, dp(6), nearRad, Math.max(bounds.top, 0), true, true, true);
        return cgFullPath;
    }

    public static int cgGetStrokeGap() {
        return cgStrokeWidth > 0 ? (int) Math.ceil(AndroidUtilities.dpf2(cgStrokeWidth / 4f)) : 0;
    }
    /** Cherrygram finish */

}
