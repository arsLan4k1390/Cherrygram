package org.telegram.ui.Components.blur3;

import android.graphics.Rect;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;

import java.lang.ref.WeakReference;
import java.util.ArrayList;

/**
 * Cherrygram: касания и прокрутка для «Liquid Glass». Сюда приходит {@code dispatchTouchEvent} активити и прокрутка
 * из {@code GlassEngine}; стекло спрашивает здесь, есть ли для него рябь, и читает фазу блика, едущего при скролле.
 */
public final class LiquidGlassTouch {

    private LiquidGlassTouch() {}

    /* Прокрутка: фаза блика, что едет по кромке, пока содержимое движется под стеклом */

    private static float scrollPhase;

    /** Смещение прокрутки содержимого под стеклом (px). */
    public static void onScroll(int dx, int dy) {
        if (dx == 0 && dy == 0) return;
        scrollPhase = wrap((scrollPhase + (dx + dy) * LiquidGlassConfig.highlightSpeed));
    }

    /** Фаза в радианах, всегда в [-PI, PI): переполнения float нет, свет не «прыгает». */
    public static float scrollPhase() {
        return scrollPhase;
    }

    private static float wrap(float a) {
        final float twoPi = (float) (Math.PI * 2);
        return (float) Math.IEEEremainder(a, twoPi);
    }

    /* Касание: рябь расходится от точки, где нажали, по стеклу, на котором нажали */

    private static final ArrayList<WeakReference<View>> views = new ArrayList<>();
    private static final ArrayList<WeakReference<BlurredBackgroundDrawable>> drawables = new ArrayList<>();
    private static final Rect rect = new Rect();

    /** Стекло запоминает, на каком view оно лежит: только по нему придёт рябь. */
    public static void register(@Nullable View view, @NonNull BlurredBackgroundDrawable drawable) {
        if (view == null) return;
        views.add(new WeakReference<>(view));
        drawables.add(new WeakReference<>(drawable));
    }

    private static @Nullable View rippleView;
    private static float rippleX, rippleY;
    private static long rippleStart;
    private static boolean ticking;

    /**
     * Рябь для стекла на {@code view}: {@code out} получает x, y (px экрана) и ход 0..1; false, когда ряби нет.
     */
    public static boolean rippleFor(@Nullable View view, float[] out) {
        if (view == null || rippleView != view) return false;
        final long t = SystemClock.elapsedRealtime() - rippleStart;
        final float progress = t / (float) Math.max(1L, LiquidGlassConfig.rippleDurationMs);
        if (progress >= 1f) return false;
        out[0] = rippleX;
        out[1] = rippleY;
        out[2] = progress;
        return true;
    }

    /** Из {@code Activity.dispatchTouchEvent}: нажатие на стекле запускает рябь. */
    public static void onTouch(@NonNull MotionEvent ev) {
        if (ev.getActionMasked() != MotionEvent.ACTION_DOWN) return;
        final int x = (int) ev.getRawX(), y = (int) ev.getRawY();
        View best = null;
        long bestArea = Long.MAX_VALUE;
        for (int i = views.size() - 1; i >= 0; i--) {
            final View v = views.get(i).get();
            // убираем мёртвые ссылки (стекло ушло вместе со своим экраном)
            if (v == null || drawables.get(i).get() == null) {
                views.remove(i);
                drawables.remove(i);
                continue;
            }
            if (v.getVisibility() != View.VISIBLE || !v.isAttachedToWindow()) continue;
            if (!v.getGlobalVisibleRect(rect) || !rect.contains(x, y)) continue;
            final long area = (long) rect.width() * rect.height();
            if (area < bestArea) {   // самое маленькое стекло под пальцем — самое верхнее
                bestArea = area;
                best = v;
            }
        }
        if (best == null) return;
        rippleView = best;
        rippleX = x;
        rippleY = y;
        rippleStart = SystemClock.elapsedRealtime();
        invalidateDrawables(best);
        if (!ticking) {
            ticking = true;
            AndroidUtilities.runOnUIThread(tick, 16);
        }
    }

    private static final Runnable tick = new Runnable() {
        @Override
        public void run() {
            final View view = rippleView;
            final long t = SystemClock.elapsedRealtime() - rippleStart;
            if (view == null || t >= LiquidGlassConfig.rippleDurationMs) {
                ticking = false;
                rippleView = null;
                if (view != null) {
                    invalidateDrawables(view);   // последний кадр — без кольца
                }
                return;
            }
            invalidateDrawables(view);
            AndroidUtilities.runOnUIThread(this, 16);
        }
    };

    private static void invalidateDrawables(@NonNull View view) {
        for (int i = 0, N = views.size(); i < N; i++) {
            if (views.get(i).get() == view) {
                final BlurredBackgroundDrawable d = drawables.get(i).get();
                if (d != null) {
                    d.onRippleFrame();
                }
            }
        }
    }
}
