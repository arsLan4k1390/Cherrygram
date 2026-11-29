package uz.unnarsx.cherrygram.profile;

import android.content.Context;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.Stars.ProfileGiftsView;

/** Keep Telegram's gift model, animation, hit bounds and click destination. A horizontal swipe rotates the slots. */
public final class CGProfileGiftsView extends ProfileGiftsView {
    private final Rect visible = new Rect();
    private final int[] origin = new int[2];
    private boolean interactive = true, tracking, dragged;
    private float startX, startY;
    private final int slop;

    public CGProfileGiftsView(Context context, int account, long dialog, View avatar,
                              ProfileActivity.AvatarImageView image, Theme.ResourcesProvider colors) {
        super(context, account, dialog, avatar, image, colors);
        slop = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    @Override public void setActive(boolean active) {
        if (!active) cancelTracking();
        super.setActive(active);
        interactive = active;
    }

    private void cancelTracking() {
        if (!tracking) return;
        long now = SystemClock.uptimeMillis();
        MotionEvent cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0, 0, 0);
        super.onTouchEvent(cancel);
        cancel.recycle();
        tracking = false;
    }

    @Override protected void onDetachedFromWindow() {
        cancelTracking();
        super.onDetachedFromWindow();
    }

    public boolean isInCarouselZoneOnScreen(float x, float y) {
        if (!interactive || !isShown() || expandProgress >= 1f || collapseProgress <= 0f) return false;
        getLocationOnScreen(origin);
        float localX = x - origin[0], localY = y - origin[1];
        return getLocalVisibleRect(visible) && visible.contains((int) localX, (int) localY) && getGiftUnder(localX, localY) != null;
    }

    boolean dispatchFromScreen(MotionEvent event) {
        int action = event.getActionMasked();
        final float x = event.getRawX(), y = event.getRawY();
        if (action == MotionEvent.ACTION_DOWN) {
            cancelTracking();
            tracking = isInCarouselZoneOnScreen(x, y);
            dragged = false;
            startX = x;
            startY = y;
        }
        if (!tracking) return false;
        getLocationOnScreen(origin);
        MotionEvent local = MotionEvent.obtain(event);
        local.setLocation(x - origin[0], y - origin[1]);
        if (!dragged && (Math.abs(x - startX) > slop || Math.abs(y - startY) > slop || event.getPointerCount() > 1)) {
            dragged = true;
            local.setAction(MotionEvent.ACTION_CANCEL);
            super.onTouchEvent(local);
        } else if (!dragged) {
            super.onTouchEvent(local);
        }
        local.recycle();
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            tracking = false;
            float dx = x - startX;
            if (action == MotionEvent.ACTION_UP && dragged && Math.abs(dx) > slop * 2 && Math.abs(dx) > Math.abs(y - startY)) {
                int slots = Math.min(maxCount, 6);
                if (slots > 1) for (Gift gift : gifts) {
                    if (gift.position >= 0 && gift.position < slots) gift.position = (gift.position + (dx > 0 ? 1 : slots - 1)) % slots;
                }
                invalidate();
            }
        }
        return true;
    }
}
