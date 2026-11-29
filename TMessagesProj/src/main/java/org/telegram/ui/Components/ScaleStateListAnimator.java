package org.telegram.ui.Components;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.StateListAnimator;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Interpolator;
import android.view.animation.OvershootInterpolator;

import uz.unnarsx.cherrygram.core.ui.glass.IosGlassMotion;

public class ScaleStateListAnimator {

    private static final Interpolator STOCK_PRESS = new AccelerateDecelerateInterpolator();
    private static final Interpolator PRESS_X = IosGlassMotion.pressCurve(STOCK_PRESS, true);
    private static final Interpolator PRESS_Y = IosGlassMotion.pressCurve(STOCK_PRESS, false);

    public static void apply(View view) {
        apply(view, .1f, 1.5f);
    }

    public static void apply(View view, float scale, float tension) {
        if (view == null) {
            return;
        }

        AnimatorSet pressedAnimator = new AnimatorSet();
        ObjectAnimator x = ObjectAnimator.ofFloat(view, View.SCALE_X, 1f - scale);
        ObjectAnimator y = ObjectAnimator.ofFloat(view, View.SCALE_Y, 1f - scale);
        x.setInterpolator(PRESS_X);
        y.setInterpolator(PRESS_Y);
        pressedAnimator.playTogether(x, y);
        pressedAnimator.setDuration(80);

        AnimatorSet defaultAnimator = new AnimatorSet();
        defaultAnimator.playTogether(
                ObjectAnimator.ofFloat(view, View.SCALE_X, 1f),
                ObjectAnimator.ofFloat(view, View.SCALE_Y, 1f)
        );
        defaultAnimator.setInterpolator(IosGlassMotion.releaseCurve(new OvershootInterpolator(tension), tension));
        defaultAnimator.setDuration(350);

        StateListAnimator scaleStateListAnimator = new StateListAnimator();

        scaleStateListAnimator.addState(new int[]{android.R.attr.state_pressed}, pressedAnimator);
        scaleStateListAnimator.addState(new int[0], defaultAnimator);

        view.setStateListAnimator(scaleStateListAnimator);
    }

    public static void reset(View view) {
        view.setStateListAnimator(null);
    }

}
