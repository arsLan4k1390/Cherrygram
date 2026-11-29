package uz.unnarsx.cherrygram.core.ui.glass;

import android.graphics.Canvas;
import android.view.View;

import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;

/** One shared-backdrop strip. Only the real title is scaled, never its menu, subtitle or hit targets. */
public final class IosGlassHeader extends RecyclerView.OnScrollListener implements View.OnAttachStateChangeListener {
    private static final float EXPANDED = 1.38f;
    private final BlurredBackgroundDrawable backdrop;
    private final View titles;
    private final int travel = AndroidUtilities.dp(64);
    private final SpringAnimation spring;
    private float collapsed, target;
    private View alternateTitles;

    public void setAlternateTitles(View v) { alternateTitles = v; }

    public IosGlassHeader(BlurredBackgroundDrawable backdrop, View titles) {
        this.backdrop = backdrop;
        this.titles = titles;
        spring = new SpringAnimation(new FloatValueHolder(0));
        spring.setSpring(new SpringForce(0).setDampingRatio(.86f).setStiffness(510f));
        spring.setMinimumVisibleChange(.001f);
        spring.addUpdateListener((animation, value, velocity) -> setProgress(value));
        titles.addOnAttachStateChangeListener(this);
    }

    @Override
    public void onScrolled(RecyclerView list, int dx, int dy) {
        RecyclerView.LayoutManager manager = list.getLayoutManager();
        if (manager == null) return;
        boolean reverse = manager instanceof LinearLayoutManager && ((LinearLayoutManager) manager).getReverseLayout();
        View first = manager.findViewByPosition(0);
        // Chat history can be bottom anchored; a restored list can start several pages from its edge.
        int distance = !list.canScrollVertically(reverse ? 1 : -1) ? 0 : first == null ? travel : reverse
                ? manager.getDecoratedBottom(first) - (list.getHeight() - list.getPaddingBottom())
                : list.getPaddingTop() - manager.getDecoratedTop(first);
        setDistance(distance);
    }

    public void setDistance(int px) {
        float next = fraction(px, travel);
        if (target == next) return;
        target = next;
        if (titles.isAttachedToWindow() && IosGlassMotion.motionAllowed()) {
            if (!spring.isRunning()) spring.setStartValue(collapsed);
            spring.animateToFinalPosition(target);
        } else {
            spring.cancel();
            setProgress(target);
        }
    }

    static float fraction(int distance, int travel) {
        return Math.max(0f, Math.min(1f, distance / (float) Math.max(1, travel)));
    }

    private void setProgress(float value) {
        collapsed = value;
        titles.invalidate();
        if (alternateTitles != null) alternateTitles.invalidate();
    }

    public void draw(Canvas canvas, int width, int height, int alpha) {
        backdrop.setBounds(0, 0, width, height);
        backdrop.setAlpha(alpha);
        backdrop.draw(canvas);
    }

    public float titleScale() {
        return 1f + (EXPANDED - 1f) * (1f - Math.max(0f, Math.min(1f, collapsed)));
    }

    public static int titleWidth(int available) {
        return Math.max(0, (int) (available / EXPANDED));
    }

    /** Compose with Telegram's own translations/scales instead of replacing its animation properties. */
    public void transformTitle(Canvas canvas, View title) {
        float scale = titleScale();
        float textHeight = title.getHeight() - title.getPaddingTop() - title.getPaddingBottom();
        canvas.scale(scale, scale, title.getX() + title.getWidth() * .5f,
                title.getY() + title.getPaddingTop() + textHeight * .62f);
    }

    @Override public void onViewAttachedToWindow(View v) {}
    @Override public void onViewDetachedFromWindow(View v) {
        spring.cancel();
        setProgress(target);
    }
}
