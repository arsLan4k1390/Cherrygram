package ru.stuffygram.messenger.profile;

import android.content.Context;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

/**
 * Compile-safe profile effects container used when Cherrygram's optional profile effects
 * implementation is not included. It remains a normal FrameLayout; the unavailable effects
 * and gesture interception are intentionally disabled.
 */
public class CGProfileAvatarEffectsLayout extends FrameLayout {

    public interface OnMusicPlayingListener {
        void onMusicPlaying(boolean playing);
    }

    public CGProfileAvatarEffectsLayout(Context context) {
        super(context);
    }

    public void applyPatternPulse(Canvas canvas, View profileHeader) {
        // Optional avatar pattern pulse is unavailable in this fallback.
    }

    public boolean dispatchGiftTouch(MotionEvent event) {
        return false;
    }

    public void setGiftsView(
            int currentAccount,
            CGProfileGiftsView giftsView,
            View avatarGooey,
            View avatarContainer,
            View storyView,
            View topView,
            OnMusicPlayingListener musicPlayingListener
    ) {
        // Optional gift-carousel and profile-music coordination are disabled.
    }

    public void setStoryRingDim(float dim) {
        // No custom story-ring layer is installed by the fallback.
    }
}
