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

package uz.unnarsx.cherrygram.profile;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LightingColorFilter;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.Utilities;

public class CGProfileAvatarEffectsLayout extends FrameLayout implements CGProfileMusicBeat.Listener, NotificationCenter.NotificationCenterDelegate {

    private static final int[] PLAYER_EVENTS = {
            NotificationCenter.messagePlayingDidStart,
            NotificationCenter.messagePlayingPlayStateChanged,
            NotificationCenter.messagePlayingDidReset
    };

    private static final int TOUCH_NONE = 0, TOUCH_BUBBLE = 1, TOUCH_CAROUSEL_MAYBE = 2, TOUCH_CAROUSEL = 3;

    private int currentAccount;
    private CGProfileGiftsView giftsView;
    private View avatarView, storyView, avatarContainer, patternView;
    private Utilities.Callback<Boolean> onPlayingChanged;
    private View foregroundAnchor;

    private int touchMode = TOUCH_NONE;
    private boolean cancellingProfileTouch;

    private final Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint storyDimPaint = new Paint();
    private float storyRingDim;
    private final RectF avatarBounds = new RectF();

    private boolean active, playing;
    private float amplitude;
    private long lastSampleTime, lastFrameTime;
    private float level, heldPeak, holdTime, presence;

    public CGProfileAvatarEffectsLayout(Context context) {
        super(context);
        haloPaint.setShader(new RadialGradient(0f, 0f, 1f,
                new int[]{0x75E2F0FF, 0x45E2F0FF, 0x16D9E9FF, 0x00D9E9FF},
                new float[]{0f, 0.45f, 0.72f, 1f}, Shader.TileMode.CLAMP));
    }

    public void setGiftsView(int currentAccount, CGProfileGiftsView giftsView, View avatarView, View avatarContainer, View storyView, View patternView, Utilities.Callback<Boolean> onPlayingChanged) {
        this.currentAccount = currentAccount;
        this.giftsView = giftsView;
        this.avatarView = avatarView;
        this.avatarContainer = avatarContainer;
        this.storyView = storyView;
        this.patternView = patternView;
        this.onPlayingChanged = onPlayingChanged;
        setActive(isAttachedToWindow() && getWindowVisibility() == VISIBLE);
    }

    public void applyPatternPulse(Canvas canvas, View target) {
        if (giftsView == null || level <= 0f || presence <= 0f) return;
        final float scale = 1f + 0.08f * level * presence;
        canvas.scale(scale, scale, getX() + avatarBounds.centerX() - target.getX(), getY() + avatarBounds.centerY() - target.getY());
    }

    public void setStoryRingDim(float dim) {
        if (storyRingDim == dim) return;
        storyRingDim = dim;
        final int channel = Math.round(255 * (1f - dim));
        storyDimPaint.setColorFilter(dim > 0 ? new LightingColorFilter(Color.rgb(channel, channel, channel), 0) : null);
        invalidate();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        setActive(visibility == VISIBLE);
    }

    @Override
    protected void onDetachedFromWindow() {
        touchMode = TOUCH_NONE;
        super.onDetachedFromWindow();
    }

    private void setActive(boolean active) {
        active &= giftsView != null;
        if (this.active == active) return;
        this.active = active;
        final NotificationCenter center = NotificationCenter.getInstance(currentAccount);
        for (int event : PLAYER_EVENTS) {
            if (active) center.addObserver(this, event);
            else center.removeObserver(this, event);
        }
        if (!active) {
            level = heldPeak = holdTime = presence = amplitude = 0f;
            lastSampleTime = lastFrameTime = 0;
            giftsView.setMusicLevel(0f, 0f);
        }
        updatePlayback();
        if (active) {
            onPlayingChanged.run(playing);
        }
        invalidate();
    }

    private void updatePlayback() {
        final MediaController player = MediaController.getInstance();
        final MessageObject message = player.getPlayingMessageObject();
        final boolean playing = active && message != null && message.currentAccount == currentAccount && message.isMusic()
                && !player.isMessagePaused() && !player.isDownloadingCurrentMessage();
        if (this.playing == playing) return;
        this.playing = playing;
        if (playing) {
            CGProfileMusicBeat.addListener(this);
        } else {
            CGProfileMusicBeat.removeListener(this);
            amplitude = 0f;
            lastSampleTime = 0;
        }
        if (active) onPlayingChanged.run(playing);
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        updatePlayback();
        postInvalidateOnAnimation();
    }

    @Override
    public void onMusicBeat(float level) {
        if (!playing) return;
        if (level > amplitude + 0.25f) giftsView.onMusicBeat(level);
        amplitude = level;
        lastSampleTime = SystemClock.uptimeMillis();
        postInvalidateOnAnimation();
    }

    private void updateMusicFrame() {
        updatePlayback();
        final long now = SystemClock.uptimeMillis();
        final float dt = lastFrameTime == 0 ? 1f / 60f : Math.min((now - lastFrameTime) / 1000f, 0.05f);
        lastFrameTime = now;

        final float target = playing ? 1f : 0f;
        presence += (target - presence) * (1f - (float) Math.exp(-dt / (playing ? 0.22f : 0.28f)));
        if (Math.abs(target - presence) < 0.001f) presence = target;

        final float sample = playing && now - lastSampleTime < 350 ? amplitude : 0f;
        if (!playing) {
            heldPeak = holdTime = 0f;
        } else if (sample > heldPeak) {
            heldPeak = sample;
            holdTime = 0.07f;
        } else {
            holdTime = Math.max(0f, holdTime - dt);
            if (holdTime == 0f) heldPeak = sample;
        }
        final float previousLevel = level;
        level += (heldPeak - level) * (1f - (float) Math.exp(-dt / (heldPeak > level ? 0.045f : 0.20f)));
        if (heldPeak == 0f && level < 0.001f) level = 0f;
        if (level != previousLevel) patternView.invalidate();

        giftsView.setMusicLevel(level, presence);
        if (presence != target || level > 0f || playing) postInvalidateOnAnimation();
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        if (giftsView != null) {
            if (active) updateMusicFrame();
            final float x = avatarView.getX() + avatarContainer.getX();
            final float y = avatarView.getY() + avatarContainer.getY();
            final float width = avatarContainer.getWidth() * avatarContainer.getScaleX();
            final float height = avatarContainer.getHeight() * avatarContainer.getScaleY();
            avatarBounds.set(x, y, x + width, y + height);
            foregroundAnchor = storyView != null && indexOfChild(storyView) > indexOfChild(avatarView) ? storyView : avatarView;

            final float alpha = presence * giftsView.getMusicVisibility() * avatarView.getAlpha() * (0.12f + 0.88f * level);
            final float radius = Math.min(width, height) / 2f;
            if (alpha > 0.001f && radius > 0f) {
                final float size = radius * (1.35f + 0.95f * level);
                haloPaint.setAlpha(Math.round(255f * alpha));
                canvas.save();
                canvas.translate(avatarBounds.centerX(), avatarBounds.centerY());
                canvas.scale(size, size);
                canvas.drawCircle(0f, 0f, 1f, haloPaint);
                canvas.restore();
            }
        }
        super.dispatchDraw(canvas);
    }

    @Override
    protected boolean drawChild(Canvas canvas, View child, long drawingTime) {
        if (giftsView == null || child != avatarView && child != storyView) {
            return super.drawChild(canvas, child, drawingTime);
        }
        final float scale = 1f + 0.09f * level * giftsView.getMusicVisibility();
        final int save = canvas.save();
        canvas.scale(scale, scale, avatarBounds.centerX(), avatarBounds.centerY());
        if (child == storyView && storyRingDim > 0 && giftsView.expandProgress <= 0f) {
            final float pad = dp(12);
            canvas.saveLayer(avatarBounds.left - pad, avatarBounds.top - pad, avatarBounds.right + pad, avatarBounds.bottom + pad, storyDimPaint);
        }
        final boolean result = super.drawChild(canvas, child, drawingTime);
        canvas.restoreToCount(save);
        if (child == foregroundAnchor) {
            giftsView.drawForeground(canvas, scale);
        }
        return result;
    }

    public boolean dispatchGiftTouch(MotionEvent event) {
        if (giftsView == null || cancellingProfileTouch) return false;
        final int action = event.getActionMasked();
        if (action != MotionEvent.ACTION_DOWN && touchMode == TOUCH_NONE) return false;
        final float dx = getScrollX() - getX();
        final float dy = getScrollY() - getY();
        event.offsetLocation(dx, dy);
        boolean consumed = false;
        if (action == MotionEvent.ACTION_DOWN) {
            if (giftsView.onTouchEvent(event)) {
                touchMode = TOUCH_BUBBLE;
                consumed = true;
            } else {
                touchMode = giftsView.onCarouselDown(event) ? TOUCH_CAROUSEL_MAYBE : TOUCH_NONE;
            }
        } else if (touchMode == TOUCH_BUBBLE) {
            giftsView.onTouchEvent(event);
            consumed = true;
        } else {
            if (touchMode == TOUCH_CAROUSEL_MAYBE && action == MotionEvent.ACTION_MOVE) {
                final int start = giftsView.checkCarouselStart(event);
                if (start > 0) {
                    touchMode = TOUCH_CAROUSEL;
                    event.offsetLocation(-dx, -dy);
                    cancelProfileTouch(event);
                    event.offsetLocation(dx, dy);
                } else if (start < 0) {
                    touchMode = TOUCH_NONE;
                }
            }
            if (touchMode == TOUCH_CAROUSEL) {
                giftsView.onCarouselTouch(event);
                consumed = true;
            }
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            touchMode = TOUCH_NONE;
        }
        event.offsetLocation(-dx, -dy);
        return consumed;
    }

    private void cancelProfileTouch(MotionEvent event) {
        final MotionEvent cancel = MotionEvent.obtain(event);
        cancel.setAction(MotionEvent.ACTION_CANCEL);
        cancellingProfileTouch = true;
        ((View) getParent()).dispatchTouchEvent(cancel);
        cancellingProfileTouch = false;
        cancel.recycle();
    }

}