package uz.unnarsx.cherrygram.profile;

import android.content.Context;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.messenger.LiteMode;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;

import java.util.function.Consumer;

public class CGProfileAvatarEffectsLayout extends FrameLayout implements CGProfileMusicBeat.Listener, NotificationCenter.NotificationCenterDelegate {
    public interface PlaybackListener { void changed(boolean playing); }
    private CGProfileGiftsView gifts;
    private View pattern, stories;
    private PlaybackListener listener;
    private int account;
    private long dialog, lastBeat;
    private float level;
    private boolean observing, playing;
    private static final int[] EVENTS = { NotificationCenter.messagePlayingDidStart, NotificationCenter.messagePlayingPlayStateChanged, NotificationCenter.messagePlayingDidReset };

    public CGProfileAvatarEffectsLayout(Context context) { super(context); }

    public void bind(int account, long dialog, CGProfileGiftsView gifts, View stories, View pattern, PlaybackListener listener) {
        unobserve();
        this.account = account;
        this.dialog = dialog;
        this.gifts = gifts;
        this.stories = stories;
        this.pattern = pattern;
        this.listener = listener;
        observe();
    }

    public boolean dispatchGiftTouch(MotionEvent event, Consumer<MotionEvent> replayDown) {
        return gifts != null && gifts.dispatchFromScreen(event, replayDown);
    }
    public void setStoryRingDim(float dim) { if (stories != null) stories.setAlpha(1f - Math.min(.4f, dim)); }

    public void applyPatternPulse(Canvas canvas, View host) {
        if (!playing || level == 0) return;
        float decay = Math.max(0f, 1f - (SystemClock.uptimeMillis() - lastBeat) / 180f);
        if (decay > 0) {
            float scale = 1f + .026f * level * decay;
            canvas.scale(scale, scale, host.getWidth() * .5f, host.getHeight() * .35f);
            host.postInvalidateOnAnimation();
        }
    }

    @Override public void onBeat(float value) {
        if (!playing || !isShown() || !LiteMode.isEnabled(LiteMode.FLAG_CHAT_BACKGROUND)) return;
        level = value;
        lastBeat = SystemClock.uptimeMillis();
        pattern.invalidate();
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); observe(); }
    @Override protected void onDetachedFromWindow() { unobserve(); super.onDetachedFromWindow(); }

    private void observe() {
        if (observing || listener == null || !isAttachedToWindow()) return;
        observing = true;
        for (int event : EVENTS) NotificationCenter.getInstance(account).addObserver(this, event);
        updatePlayback();
    }

    private void unobserve() {
        if (!observing) return;
        observing = false;
        for (int event : EVENTS) NotificationCenter.getInstance(account).removeObserver(this, event);
        CGProfileMusicBeat.unsubscribe(this);
        level = 0;
    }

    @Override public void didReceivedNotification(int id, int eventAccount, Object... args) { updatePlayback(); }

    private void updatePlayback() {
        MediaController player = MediaController.getInstance();
        MessagesController.SavedMusicList list = player.currentSavedMusicList;
        MessageObject track = player.getPlayingMessageObject();
        boolean active = track != null && track.currentAccount == account && !player.isMessagePaused()
                && list != null && list.currentAccount == account && list.dialogId == dialog && list.list.contains(track);
        if (active) CGProfileMusicBeat.subscribe(this); else CGProfileMusicBeat.unsubscribe(this);
        if (playing != active) {
            playing = active;
            if (!playing) level = 0;
            listener.changed(active);
            pattern.invalidate();
        }
    }
}
