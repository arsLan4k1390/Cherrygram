package uz.unnarsx.cherrygram.core.ui.glass;

import android.graphics.PointF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.AlphaAnimation;
import android.view.animation.AnimationSet;
import android.view.animation.OvershootInterpolator;
import android.view.animation.ScaleAnimation;

import androidx.core.view.OneShotPreDrawListener;

import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;

/** One short-lived touch origin per window. Keyboard/accessibility opens grow from their anchor. */
public final class IosMenuMotion {
    private IosMenuMotion() {}

    private static final class Origin {
        float x, y;
        long down;
    }

    public static void remember(View source, MotionEvent ev) {
        if (!SharedConfig.cgIosGlass || ev.getActionMasked() != MotionEvent.ACTION_DOWN) return;
        View root = source.getRootView();
        Origin o = (Origin) root.getTag(R.id.cg_menu_touch_origin);
        if (o == null) root.setTag(R.id.cg_menu_touch_origin, o = new Origin());
        o.x = ev.getRawX(); o.y = ev.getRawY(); o.down = ev.getDownTime();
    }

    public static PointF screenAnchor(View anchor) {
        if (anchor == null) return null;
        int[] pos = new int[2];
        anchor.getLocationOnScreen(pos);
        Origin o = (Origin) anchor.getRootView().getTag(R.id.cg_menu_touch_origin);
        if (o != null && o.down > 0 && SystemClock.uptimeMillis() - o.down < ViewConfiguration.getLongPressTimeout() + 900L
                && o.x >= pos[0] && o.x < pos[0] + anchor.getWidth() && o.y >= pos[1] && o.y < pos[1] + anchor.getHeight()) {
            o.down = 0;
            return new PointF(o.x, o.y);
        }
        return new PointF(pos[0] + anchor.getWidth() * .5f, pos[1] + anchor.getHeight() * .5f);
    }

    /** Popup windows and their anchor have different roots. Resolve the pivot after the WM placed the popup. */
    public static void enter(View menu, PointF screenPoint) {
        if (!SharedConfig.cgIosGlass || !IosGlassMotion.motionAllowed()) return;
        OneShotPreDrawListener.add(menu, () -> {
            int[] pos = new int[2];
            menu.getLocationOnScreen(pos);
            float x = screenPoint == null ? menu.getWidth() * .5f : screenPoint.x - pos[0];
            float y = screenPoint == null ? 0 : screenPoint.y - pos[1];
            boolean phone = IphoneMotion.enabled();
            float from = phone ? .01f : .48f;
            ScaleAnimation spring = new ScaleAnimation(from, 1f, from, 1f, x, y);
            spring.setInterpolator(phone ? IphoneMotion.CONTEXT : new OvershootInterpolator(.95f));
            spring.setDuration(phone ? IphoneMotion.MENU_MS : 260);
            AlphaAnimation fade = new AlphaAnimation(phone ? 0f : .35f, 1f);
            fade.setDuration(phone ? IphoneMotion.MENU_FADE_MS : 130);
            AnimationSet set = new AnimationSet(false);
            set.addAnimation(spring);
            set.addAnimation(fade);
            menu.startAnimation(set);
        });
    }
}
