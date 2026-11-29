package uz.unnarsx.cherrygram.profile;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.Stars.ProfileGiftsView;

import java.util.function.Consumer;

import uz.unnarsx.cherrygram.core.ui.glass.IosGlassMotion;

/** Local rotation of real collectibles; never changes server order, pinning, status or ownership. */
public final class CGProfileGiftsView extends ProfileGiftsView {
    private final Rect visible = new Rect();
    private final int[] origin = new int[2];
    private final int slop;
    private boolean dragging;
    private int dragDirection;
    private MotionEvent down;
    private float offset, startOffset;
    private ValueAnimator settling;

    public CGProfileGiftsView(Context context, int account, long dialog, View avatar,
                              ProfileActivity.AvatarImageView image, Theme.ResourcesProvider colors) {
        super(context, account, dialog, avatar, image, colors);
        slop = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    @Override protected boolean hasCollectibleCarousel() { return true; }
    @Override protected float getSlotOffset() { return offset; }

    private void stopSettling() {
        ValueAnimator old = settling;
        settling = null;
        if (old != null) old.cancel();
    }

    private void settle(int target, boolean animate) {
        stopSettling();
        if (!animate || offset == target || !isAttachedToWindow() || !IosGlassMotion.motionAllowed()) {
            offset = ProfileGiftOrbit.wrapped(target);
            invalidate();
            return;
        }
        settling = ValueAnimator.ofFloat(offset, target);
        settling.setDuration(220);
        settling.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
        settling.addUpdateListener(a -> { offset = (float) a.getAnimatedValue(); invalidate(); });
        settling.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator a) {
                if (a != settling) return;
                settling = null;
                offset = ProfileGiftOrbit.wrapped(target);
                invalidate();
            }
        });
        settling.start();
    }

    private void endTracking() {
        cancelGiftPress();
        if (down != null) { down.recycle(); down = null; }
        dragging = false;
    }

    @Override public void setActive(boolean active) {
        if (!active) {
            endTracking();
            settle(Math.round(offset), false);
        }
        super.setActive(active);
    }

    @Override protected void onDetachedFromWindow() {
        endTracking();
        settle(Math.round(offset), false);
        super.onDetachedFromWindow();
    }

    public boolean ownsGesture(MotionEvent event) { return down != null && event.getDownTime() == down.getDownTime(); }

    public boolean isInCarouselZoneOnScreen(float x, float y) { return hitOnScreen(x, y) != null; }

    private Gift hitOnScreen(float x, float y) {
        if (!isShown()) return null;
        getLocationOnScreen(origin);
        float localX = x - origin[0], localY = y - origin[1];
        if (!getLocalVisibleRect(visible) || !visible.contains((int) localX, (int) localY)) return null;
        return getGiftUnder(localX, localY);
    }

    // The profile root routes gift taps explicitly; a handed-off DOWN belongs to scroll/zoom,
    // even if normal child hit testing happens to reach this view again.
    @Override public boolean onTouchEvent(MotionEvent event) { return false; }

    private void forwardTap(MotionEvent event) {
        getLocationOnScreen(origin);
        MotionEvent local = MotionEvent.obtain(event);
        local.setLocation(event.getRawX() - origin[0], event.getRawY() - origin[1]);
        super.onTouchEvent(local);
        local.recycle();
    }

    boolean dispatchFromScreen(MotionEvent event, Consumer<MotionEvent> replayDown) {
        int action = event.getActionMasked();
        float x = event.getRawX(), y = event.getRawY();
        if (action == MotionEvent.ACTION_DOWN) {
            endTracking();
            Gift hit = hitOnScreen(x, y);
            if (hit == null) return false;
            dragDirection = ProfileGiftOrbit.dragDirection(hit.position, offset);
            stopSettling(); // a new drag starts at the displayed, possibly fractional position
            down = MotionEvent.obtain(event);
            startOffset = offset;
            forwardTap(event);
            return true;
        }
        if (down == null) return false;
        if (action == MotionEvent.ACTION_CANCEL) {
            endTracking();
            settle(Math.round(startOffset), true);
            return true;
        }
        float dx = x - down.getRawX(), dy = y - down.getRawY();
        if (event.getPointerCount() > 1 || !dragging && Math.abs(dy) > slop && Math.abs(dy) >= Math.abs(dx)) {
            // The list/zoom recognizer needs its original DOWN before the root passes it this event.
            MotionEvent original = down;
            down = null;
            endTracking();
            settle(Math.round(startOffset), true);
            try { replayDown.accept(original); } finally { original.recycle(); }
            return false;
        }
        if (!dragging && Math.abs(dx) > slop) {
            dragging = true;
            cancelGiftPress();
        }
        if (dragging) {
            float stepWidth = Math.max(AndroidUtilities.dp(48), getWidth() * .22f);
            offset = ProfileGiftOrbit.drag(startOffset, dx * dragDirection, slop, stepWidth);
            invalidate();
        } else {
            forwardTap(event);
        }
        if (action == MotionEvent.ACTION_UP) {
            endTracking();
            settle(Math.round(offset), true);
        }
        return true;
    }
}
