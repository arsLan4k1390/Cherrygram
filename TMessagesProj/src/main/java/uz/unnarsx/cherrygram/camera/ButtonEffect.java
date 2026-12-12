/**
 * This is the source code of Cherrygram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 */

package uz.unnarsx.cherrygram.camera;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.RelativeLayout;

import androidx.core.content.res.ResourcesCompat;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.Components.CubicBezierInterpolator;

@SuppressLint("ViewConstructor")
public class ButtonEffect extends RelativeLayout {

    final private ImageView imageView;
    private ValueAnimator toggleAnimation;
    private boolean isSelected = false;
    private boolean reachedHalf = false;
    private float currAn = 0f;
    final public int cameraType;

    @SuppressLint("ClickableViewAccessibility")
    public ButtonEffect(Context context, int camera_type) {
        super(context);
        cameraType = camera_type;
        imageView = new ImageView(context);
        imageView.setClickable(true);
        imageView.setOnTouchListener((View view, MotionEvent motionEvent) -> {
            if (motionEvent.getAction() == MotionEvent.ACTION_UP && !isSelected) {
                onItemClick(this, cameraType);
            }
            return false;
        });
        imageView.setImageBitmap(getIcon());

        LayoutParams layoutParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
        layoutParams.addRule(RelativeLayout.CENTER_IN_PARENT);
        imageView.setLayoutParams(layoutParams);
        addView(imageView);
    }

    private Bitmap getIcon() {
        int w = AndroidUtilities.dp(50);
        Bitmap bmp = Bitmap.createBitmap(w, w, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);

        Drawable d = ResourcesCompat.getDrawable(getResources(), getIconRes(cameraType), getContext().getTheme());
        if (d != null) {
            d.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_ATOP);
            int s = (w * 60) / 100;
            int x = (w >> 1) - (s >> 1);
            int y = (w >> 1) - (s >> 1);
            d.setBounds(x, y, x + s, y + s);
            d.draw(canvas);
        }

        if (isSelected) {
            Paint levelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            levelPaint.setColor(Color.WHITE);
            levelPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_OUT));
            int s2 = ((w * 80) / 100) >> 1;
            int x2 = (w >> 1);
            int y2 = (w >> 1);
            canvas.drawCircle(x2, y2, s2, levelPaint);
        }

        return bmp;
    }

    private int getIconRes(int icon) {
        return switch (icon) {
            case CameraXController.CAMERA_HDR -> R.drawable.camera_hdr;
            case CameraXController.CAMERA_NIGHT -> R.drawable.camera_moon_solar;
            case CameraXController.CAMERA_AUTO -> R.drawable.magic_stick_filled_solar;
            case CameraXController.CAMERA_WIDE -> R.drawable.camera_panorama_solar;
            case CameraXController.CAMERA_ASPECT_RATIO_SELECTOR -> R.drawable.camera_aspect_ratio_solar;
            default -> R.drawable.instant_camera_attach_solar;
        };
    }

    public void toggleButton(boolean enabled, boolean animated) {
        isSelected = enabled;
        if (!animated) {
            imageView.setImageBitmap(getIcon());
        } else {
            currAn = toggleAnimation != null ? 2f - currAn : 0;
            reachedHalf = false;
            if (toggleAnimation != null) {
                toggleAnimation.cancel();
            }
            imageView.animate().setListener(null).cancel();
            float timeAnimation = (2f - currAn) / 2f;
            toggleAnimation = ValueAnimator.ofFloat(currAn, 2f);
            toggleAnimation.addUpdateListener(valueAnimator -> {
                float v = (float) valueAnimator.getAnimatedValue();
                currAn = v;
                float rAn;
                if (v > 1f) {
                    if (!reachedHalf) {
                        reachedHalf = true;
                        imageView.setImageBitmap(getIcon());
                    }
                    rAn = v - 1f;
                } else {
                    rAn = 1f - v;
                }
                imageView.setScaleX(rAn);
                imageView.setScaleY(rAn);
            });
            toggleAnimation.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    super.onAnimationEnd(animation);
                    toggleAnimation = null;
                    imageView.setScaleX(1f);
                    imageView.setScaleY(1f);
                }
            });
            toggleAnimation.setDuration(Math.round(300 * timeAnimation));
            toggleAnimation.setInterpolator(CubicBezierInterpolator.DEFAULT);
            toggleAnimation.start();
        }
    }

    protected void onItemClick(ButtonEffect buttonEffect, int camera_type) {
    }
}
