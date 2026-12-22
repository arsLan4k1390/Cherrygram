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
import static org.telegram.messenger.AndroidUtilities.dpf2;
import static org.telegram.messenger.AndroidUtilities.lerp;
import static org.telegram.ui.Stars.StarsController.findAttribute;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.annotation.NonNull;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.browser.Browser;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AnimatedEmojiDrawable;
import org.telegram.ui.Components.AnimatedFloat;
import org.telegram.ui.Components.ButtonBounce;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.Stars.ProfileGiftsView;
import org.telegram.ui.Stars.StarsController;

import java.util.ArrayList;

import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;

public class CGProfileGiftsView extends ProfileGiftsView {

    private static final float BUBBLE_RADIUS_DP = 25;

    private final int currentAccount;
    private final long dialogId;
    private final View avatarContainer;
    private final ProfileActivity.AvatarImageView avatarImage;

    private final Path bubblePath = new Path();
    private final Paint glassPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sparklePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF avatarBounds = new RectF();

    private final Path lightClipPath = new Path();
    private final RectF lightOval = new RectF();
    private final Paint lightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix lightMatrix = new Matrix();
    private final float[] lightTransform = {1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f};

    private final ArrayList<GiftItem> gifts = new ArrayList<>();
    private final ArrayList<GiftItem> drawOrder = new ArrayList<>();

    private boolean active = true;
    private float actionBarProgress;
    private float expandY, maxExpandY;
    private long lastFrameTime;
    private float orbitTime;
    private float spinAngle, spinVelocity;
    private float carouselRadiusX, carouselRadiusY;
    private float carouselDownX, carouselDownY, carouselLastAngle;
    private long carouselLastTime;
    private boolean carouselDragging;
    private final int[] locationOnScreen = new int[2];
    private float musicLevel, musicPresence;
    private float drawCenterX, drawCenterY;

    private GiftItem pressedGift;
    private VelocityTracker velocityTracker;
    private int pointerId = -1;
    private float downX, downY, grabX, grabY;
    private boolean dragging;

    public CGProfileGiftsView(Context context, int currentAccount, long dialogId, @NonNull View avatarContainer, ProfileActivity.AvatarImageView avatarImage, Theme.ResourcesProvider resourcesProvider) {
        super(context, currentAccount, dialogId, avatarContainer, avatarImage, resourcesProvider);
        this.currentAccount = currentAccount;
        this.dialogId = dialogId;
        this.avatarContainer = avatarContainer;
        this.avatarImage = avatarImage;

        glassPaint.setShader(new RadialGradient(-0.38f, -0.55f, 1.65f,
                new int[]{0x55FFFFFF, 0x10FFFFFF, 0x00FFFFFF, 0x30FFFFFF},
                new float[]{0f, 0.25f, 0.65f, 1f}, Shader.TileMode.CLAMP));
        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(0.035f);
        rimPaint.setShader(new LinearGradient(-1f, -1f, 1f, 1f,
                new int[]{0xEEFFFFFF, 0x35FFFFFF, 0xBBDAB8FF, 0xA0FFFFFF},
                new float[]{0f, 0.4f, 0.75f, 1f}, Shader.TileMode.CLAMP));
        sparklePaint.setColor(Color.WHITE);
        sparklePaint.setStrokeWidth(0.012f);
        lightPaint.setStyle(Paint.Style.STROKE);
        lightPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    public void setActive(boolean f) {
        super.setActive(f);
        active = f;
        lastFrameTime = 0;
        if (!f) cancelTouch();
        invalidate();
    }

    @Override
    public void setActionBarActionMode(float progress) {
        actionBarProgress = progress;
        super.setActionBarActionMode(progress);
    }

    @Override
    public void setBounds(float left, float right, float cy, boolean animated, int maxExpandY) {
        this.maxExpandY = maxExpandY + cy;
        super.setBounds(left, right, cy, animated, maxExpandY);
    }

    @Override
    public void setExpandCoords(float y) {
        expandY = y;
        super.setExpandCoords(y);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (getParent() instanceof View) ((View) getParent()).invalidate();
    }

    void setMusicLevel(float level, float presence) {
        if (musicLevel == level && musicPresence == presence) return;
        musicLevel = level;
        musicPresence = presence;
        invalidate();
    }

    void onMusicBeat(float strength) {
        final float visibility = getMusicVisibility();
        if (visibility <= 0f || !isSettled()) return;
        final float speed = dp(150) * strength * visibility;
        for (GiftItem gift : gifts) {
            final CGGiftBubble bubble = gift.bubble;
            if (bubble.dragging) continue;
            final float distance = (float) Math.hypot(bubble.x, bubble.y);
            bubble.kick(distance > 1f ? bubble.x / distance : 0f, distance > 1f ? bubble.y / distance : -1f, speed, strength);
        }
        invalidate();
    }

    float getMusicVisibility() {
        if (!active || !isShown()) return 0f;
        return Utilities.clamp01((collapseProgress - 0.5f) / 0.4f) * (1f - expandProgress) * (1f - actionBarProgress);
    }

    @Override
    protected void onAttachedToWindow() {
        for (GiftItem gift : gifts) {
            gift.emojiDrawable.addView(this);
        }
        super.onAttachedToWindow();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        cancelTouch();
        lastFrameTime = 0;
        for (GiftItem gift : gifts) {
            gift.emojiDrawable.removeView(this);
            gift.bubble.reset();
        }
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        lastFrameTime = 0;
        if (visibility != VISIBLE) cancelTouch();
        else invalidate();
    }

    @Override
    public void update() {
        if (CherrygramAppearanceConfig.INSTANCE.getDisablePremiumStatuses() || !MessagesController.getInstance(currentAccount).config.enableGiftsInProfile.get()) {
            cancelTouch();
            for (GiftItem gift : gifts) {
                gift.emojiDrawable.removeView(this);
            }
            gifts.clear();
            invalidate();
            return;
        }

        final int maxCount = Math.max(0, Math.min(12, MessagesController.getInstance(currentAccount).config.stargiftsPinnedToTopLimit.get()));
        final ArrayList<GiftItem> oldGifts = new ArrayList<>(gifts);
        gifts.clear();

        final TLRPC.EmojiStatus emojiStatus;
        if (dialogId >= 0) {
            final TLRPC.User user = MessagesController.getInstance(currentAccount).getUser(dialogId);
            emojiStatus = user == null ? null : user.emoji_status;
        } else {
            final TLRPC.Chat chat = MessagesController.getInstance(currentAccount).getChat(-dialogId);
            emojiStatus = chat == null ? null : chat.emoji_status;
        }
        final long statusGiftId = emojiStatus instanceof TLRPC.TL_emojiStatusCollectible ? ((TLRPC.TL_emojiStatusCollectible) emojiStatus).collectible_id : 0;
        final StarsController.GiftsList list = StarsController.getInstance(currentAccount).getProfileGiftsList(dialogId);
        if (list != null) {
            for (int i = 0; i < list.gifts.size() && gifts.size() < maxCount; i++) {
                final TL_stars.SavedStarGift savedGift = list.gifts.get(i);
                if (!savedGift.unsaved && savedGift.pinned_to_top && savedGift.gift instanceof TL_stars.TL_starGiftUnique) {
                    final GiftItem gift = new GiftItem((TL_stars.TL_starGiftUnique) savedGift.gift);
                    if (gift.id != statusGiftId && findGift(gifts, gift.id) == null) {
                        gifts.add(gift);
                    }
                }
            }
        }

        for (int i = 0; i < gifts.size(); i++) {
            final GiftItem g = gifts.get(i);
            final GiftItem oldGift = findGift(oldGifts, g.id);
            if (oldGift != null) {
                g.copy(oldGift);
                g.bubble.setSlot(g.id, i, gifts.size());
                continue;
            }
            g.bubble = new CGGiftBubble(g.id, i, gifts.size());
            g.gradientPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            g.gradientPaint.setShader(new RadialGradient(-0.25f, -0.35f, 1.45f,
                    new int[]{Theme.multAlpha(g.color, 0.45f), Theme.multAlpha(g.color, 0.70f), Theme.multAlpha(g.color, 0.95f)},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            g.glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            g.glowPaint.setShader(new RadialGradient(0f, 0f, 1.45f,
                    new int[]{Theme.multAlpha(g.color, 0.35f), Theme.multAlpha(g.color, 0.12f), Theme.multAlpha(g.color, 0f)},
                    new float[]{0f, 0.65f, 1f}, Shader.TileMode.CLAMP));
            g.musicGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            g.musicGlowPaint.setShader(new RadialGradient(0f, 0f, 1f,
                    new int[]{Theme.multAlpha(g.color, 0.65f), Theme.multAlpha(g.color, 0.30f), Theme.multAlpha(g.color, 0f)},
                    new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
            final int bright = Color.rgb(
                    (Color.red(g.color) * 2 + 255) / 3,
                    (Color.green(g.color) * 2 + 255) / 3,
                    (Color.blue(g.color) * 2 + 255) / 3);
            g.lightGradient = new LinearGradient(0f, 0f, 1f, 0f,
                    new int[]{Theme.multAlpha(g.color, 0f), Theme.multAlpha(g.color, 0.8f), Theme.multAlpha(bright, 0.85f), Theme.multAlpha(g.color, 0f)},
                    new float[]{0f, 0.35f, 0.65f, 1f}, Shader.TileMode.CLAMP);
            if (g.document != null) {
                g.emojiDrawable = AnimatedEmojiDrawable.make(currentAccount, AnimatedEmojiDrawable.CACHE_TYPE_MESSAGES, g.document);
            } else {
                g.emojiDrawable = AnimatedEmojiDrawable.make(currentAccount, AnimatedEmojiDrawable.CACHE_TYPE_MESSAGES, g.documentId);
            }
            g.animatedFloat = new AnimatedFloat(this, 0, 320, null);
            g.animatedFloat.force(0.0f);
            if (isAttachedToWindow()) {
                g.emojiDrawable.addView(this);
            }
        }

        for (GiftItem g : oldGifts) {
            if (findGift(gifts, g.id) == null) {
                g.emojiDrawable.removeView(this);
            }
        }
        if (pressedGift != null) {
            final GiftItem pressed = findGift(gifts, pressedGift.id);
            if (pressed == null) {
                cancelTouch();
            } else {
                pressed.bounce.setPressed(pressedGift.bounce.isPressed());
                pressedGift = pressed;
            }
        }
        invalidate();
    }

    private static GiftItem findGift(ArrayList<GiftItem> items, long id) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).id == id) return items.get(i);
        }
        return null;
    }

    private boolean canDrawBubbles() {
        return active && isShown() && getAlpha() > 0f && !gifts.isEmpty()
                && expandProgress < 1f && collapseProgress > 0f && expandY > 0f;
    }

    private boolean isSettled() {
        return collapseProgress >= 0.8f && expandProgress <= 0.1f && actionBarProgress <= 0.1f;
    }

    @Override
    protected void dispatchDraw(@NonNull Canvas canvas) {
        if (!canDrawBubbles()) {
            lastFrameTime = 0;
            for (GiftItem gift : gifts) {
                gift.drawAlpha = 0f;
                gift.bounds.setEmpty();
            }
            return;
        }

        final float realX = avatarContainer.getX();
        final float realY = avatarContainer.getY();
        final float realW = avatarContainer.getWidth() * avatarContainer.getScaleX();
        final float realH = avatarContainer.getHeight() * avatarContainer.getScaleY();

        final float sz = dpf2(96);
        final float ax = Math.min(realX, (getWidth() - sz) / 2f);
        final float ay = Math.max(realY, (maxExpandY - sz) / 2f);
        final float aw = Math.max(realW, sz);
        final float ah = Math.max(realH, sz);

        final float acx = ax + aw / 2.0f;
        final float acy = ay + ah / 2.0f;
        final float realCX = realX + realW / 2.0f;
        final float realCY = realY + realH / 2.0f;
        avatarBounds.set(realX, realY, realX + realW, realY + realH);
        drawCenterX = acx;
        drawCenterY = acy;

        final float closedAlpha = Utilities.clamp01((expandY - (AndroidUtilities.statusBarHeight + ActionBar.getCurrentActionBarHeight())) / dp(50));
        final long now = SystemClock.uptimeMillis();
        final float dt = lastFrameTime == 0 ? 0f : Math.min(0.05f, (now - lastFrameTime) / 1000f);
        lastFrameTime = now;
        orbitTime += dt;
        if (!carouselDragging) {
            spinAngle += spinVelocity * dt;
            spinVelocity *= (float) Math.exp(-dt / 0.7f);
            if (Math.abs(spinVelocity) < 0.01f) spinVelocity = 0f;
        }
        final float radius = dp(BUBBLE_RADIUS_DP);
        final float orbitX = Math.max(radius, Math.min(dp(125), Math.min(acx, getWidth() - acx) - radius - dp(8)));
        final float orbitY = Math.min(dp(56), ah * 0.52f + dp(8));
        carouselRadiusX = orbitX;
        carouselRadiusY = orbitY;
        final float maxVelocity = dp(1800);

        for (GiftItem gift : gifts) {
            gift.bubble.approachSlot(dt, false);
            gift.bubble.sampleOrbit(orbitTime, spinAngle, orbitX, orbitY);
            gift.bubble.resolveDepth();
            gift.bubble.update(0f, radius, false);
        }
        final boolean spinning = carouselDragging || spinVelocity != 0f;
        final boolean collide = isSettled() && !spinning;
        float remaining = dt;
        while (remaining > 0.000001f) {
            final float step = Math.min(remaining, 1f / 240f);
            remaining -= step;
            for (GiftItem gift : gifts) {
                gift.bubble.update(step, radius, spinning);
                gift.bubble.resolveDepth();
                gift.bubble.limitVelocity(maxVelocity);
            }
            if (collide) {
                for (int i = 0; i < gifts.size(); i++) {
                    final CGGiftBubble a = gifts.get(i).bubble;
                    for (int j = i + 1; j < gifts.size(); j++) {
                        final CGGiftBubble b = gifts.get(j).bubble;
                        a.collideWith(b, radius * a.orbitScale * a.scale, radius * b.orbitScale * b.scale, maxVelocity);
                    }
                }
            }
            for (GiftItem gift : gifts) {
                final float edge = radius * gift.bubble.orbitScale * gift.bubble.scale * 1.3f;
                gift.bubble.constrain(edge - acx, getWidth() - edge - acx, Math.min(edge, expandY / 2f) - acy, expandY - edge - acy);
            }
        }

        final float musicScale = 1f + 0.15f * musicLevel * getMusicVisibility();
        final float frontness = Utilities.clamp01((collapseProgress - 0.25f) / 0.25f) * (1f - expandProgress);
        drawOrder.clear();
        for (GiftItem gift : gifts) {
            final CGGiftBubble bubble = gift.bubble;
            final float enter = gift.animatedFloat.set(1.0f);

            final float collapse = isOpening ? collapseProgress : Math.min(enter, collapseProgress);
            final float spread = CubicBezierInterpolator.EASE_OUT_QUINT.getInterpolation(collapse);
            gift.drawX = lerp(realCX, acx + bubble.x, spread);
            gift.drawY = lerp(realCY, acy + bubble.y, spread);
            gift.drawScale = lerp(0.3f, 1f, spread) * lerp(0.5f, 1f, enter) * bubble.orbitScale * musicScale;
            gift.drawAlpha = enter * (1f - expandProgress) * (1f - actionBarProgress) * closedAlpha;
            gift.front = bubble.depth >= 0f ? frontness : 0f;
            final float hitRadius = radius * gift.drawScale * bubble.scale * (1f + bubble.stretch) * CGGiftBubble.HIT_RADIUS;
            gift.bounds.set(gift.drawX - hitRadius, gift.drawY - hitRadius, gift.drawX + hitRadius, gift.drawY + hitRadius);
            int index = 0;
            while (index < drawOrder.size() && drawOrder.get(index).bubble.depth < bubble.depth) index++;
            drawOrder.add(index, gift);
        }

        drawLayer(canvas, false);
        if (closedAlpha > 0f) {
            postInvalidateOnAnimation();
        }
    }

    public void drawForeground(Canvas canvas, float avatarScale) {
        if (!canDrawBubbles()) return;
        final int save = canvas.save();
        canvas.scale(avatarScale, avatarScale, avatarBounds.centerX(), avatarBounds.centerY());
        drawAvatarLight(canvas);
        canvas.restoreToCount(save);
        drawLayer(canvas, true);
    }

    private void drawAvatarLight(Canvas canvas) {
        if (expandProgress > 0.1f || collapseProgress < 0.8f) return;
        final float scale = avatarContainer.getScaleX();
        final float width = avatarContainer.getWidth() * scale;
        final float height = avatarContainer.getHeight() * avatarContainer.getScaleY();
        if (width <= 0f || height <= 0f) return;
        final float cx = avatarContainer.getX() + width / 2f;
        final float cy = avatarContainer.getY() + height / 2f;
        final boolean hasStories = avatarImage.hasStories;
        final float photoRadius = width / 2f - (hasStories ? dpf2(3.5f) * scale : 0f);
        final float ringRadius = width / 2f - dpf2(4f) * scale + dpf2(2.66f + 2.23f / 2);

        final int save = canvas.save();
        canvas.clipRect(0f, 0f, getWidth(), expandY);
        lightClipPath.rewind();
        lightClipPath.addCircle(cx, cy, photoRadius, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(lightClipPath);
        drawRimLight(canvas, cx, cy, photoRadius, false);
        canvas.restore();
        if (hasStories) {
            drawRimLight(canvas, cx, cy, ringRadius, true);
        }
        lightPaint.setShader(null);
        canvas.restoreToCount(save);
    }

    private void drawRimLight(Canvas canvas, float cx, float cy, float radius, boolean ring) {
        final float reach = dp(45);
        final float baseAlpha = getAlpha() * avatarContainer.getAlpha();
        lightOval.set(cx - radius, cy - radius, cx + radius, cy + radius);
        for (GiftItem gift : drawOrder) {
            final float dx = gift.drawX - cx;
            final float dy = gift.drawY - cy;
            final float bubbleRadius = dp(BUBBLE_RADIUS_DP) * gift.drawScale * gift.bubble.scale;
            final float edgeDistance = (float) Math.hypot(dx, dy) - radius - bubbleRadius;
            if (edgeDistance > reach) continue;
            float proximity = 1f - Math.max(0f, edgeDistance) / reach;
            proximity *= proximity;
            final float opacity = gift.drawAlpha * baseAlpha * proximity;
            if (opacity <= 0.01f) continue;

            final float angle = (float) Math.atan2(dy, dx);
            final float halfSweep = 36f + 8f * proximity;
            final float radians = (float) Math.toRadians(halfSweep);
            final float start = (float) Math.toDegrees(angle) - halfSweep;
            final float x1 = cx + radius * (float) Math.cos(angle - radians);
            final float y1 = cy + radius * (float) Math.sin(angle - radians);
            final float x2 = cx + radius * (float) Math.cos(angle + radians);
            final float y2 = cy + radius * (float) Math.sin(angle + radians);
            lightTransform[0] = x2 - x1;
            lightTransform[1] = y1 - y2;
            lightTransform[2] = x1;
            lightTransform[3] = y2 - y1;
            lightTransform[4] = x2 - x1;
            lightTransform[5] = y1;
            lightMatrix.setValues(lightTransform);
            gift.lightGradient.setLocalMatrix(lightMatrix);
            lightPaint.setShader(gift.lightGradient);

            if (ring) {
                lightPaint.setStrokeWidth(dpf2(6f));
                lightPaint.setAlpha((int) (255 * 0.3f * opacity));
                canvas.drawArc(lightOval, start, halfSweep * 2f, false, lightPaint);
                lightPaint.setStrokeWidth(dpf2(2.5f));
                lightPaint.setAlpha((int) (255 * 0.9f * opacity));
                canvas.drawArc(lightOval, start, halfSweep * 2f, false, lightPaint);
                lightPaint.setStrokeWidth(dpf2(1f));
                lightPaint.setAlpha((int) (255 * 0.6f * opacity));
                canvas.drawArc(lightOval, start, halfSweep * 2f, false, lightPaint);
            } else {
                lightPaint.setStrokeWidth(dpf2(4.5f));
                lightPaint.setAlpha((int) (255 * 0.35f * opacity));
                canvas.drawArc(lightOval, start, halfSweep * 2f, false, lightPaint);
                lightPaint.setStrokeWidth(dpf2(2.4f));
                lightPaint.setAlpha((int) (255 * 0.7f * opacity));
                canvas.drawArc(lightOval, start, halfSweep * 2f, false, lightPaint);
                lightPaint.setStrokeWidth(dpf2(1f));
                lightPaint.setAlpha((int) (255 * 0.5f * opacity));
                canvas.drawArc(lightOval, start, halfSweep * 2f, false, lightPaint);
            }
        }
    }

    private void drawLayer(Canvas canvas, boolean foreground) {
        canvas.save();
        canvas.clipRect(0, 0, getWidth(), expandY);
        for (GiftItem gift : drawOrder) {
            final float share = foreground ? gift.front : 1f - gift.front;
            if (share > 0f) {
                gift.draw(canvas, gift.drawAlpha * share * (foreground ? getAlpha() : 1f));
            }
        }
        canvas.restore();
    }

    private GiftItem findGiftUnder(float x, float y) {
        if (!canDrawBubbles() || !isSettled() || y > expandY) return null;
        for (int i = drawOrder.size() - 1; i >= 0; --i) {
            final GiftItem gift = drawOrder.get(i);
            if (gift.drawAlpha < 0.1f || !gift.bounds.contains(x, y)) continue;
            if (gift.front < 0.5f && avatarBounds.contains(x, y)) continue;
            if (Math.hypot(x - gift.drawX, y - gift.drawY) <= gift.bounds.width() / 2f) return gift;
        }
        return null;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        final int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            cancelTouch();
            pressedGift = findGiftUnder(event.getX(), event.getY());
            if (pressedGift == null) return false;
            pointerId = event.getPointerId(0);
            downX = event.getX();
            downY = event.getY();
            grabX = downX - pressedGift.drawX;
            grabY = downY - pressedGift.drawY;
            pressedGift.bounce.setPressed(true);
            velocityTracker = VelocityTracker.obtain();
            velocityTracker.addMovement(event);
            getParent().requestDisallowInterceptTouchEvent(true);
            invalidate();
            return true;
        }
        if (pressedGift == null) return false;
        if (!canDrawBubbles() || expandProgress > 0.1f || collapseProgress < 0.8f) {
            cancelTouch();
            return true;
        }
        velocityTracker.addMovement(event);
        final int pointerIndex = event.findPointerIndex(pointerId);
        if (action == MotionEvent.ACTION_CANCEL || pointerIndex < 0 ||
                action == MotionEvent.ACTION_POINTER_UP && event.getPointerId(event.getActionIndex()) == pointerId) {
            cancelTouch();
        } else if (action == MotionEvent.ACTION_MOVE) {
            final float x = event.getX(pointerIndex);
            final float y = event.getY(pointerIndex);
            if (!dragging && Math.hypot(x - downX, y - downY) > ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
                dragging = true;
                pressedGift.bounce.setPressed(false);
            }
            if (dragging) pressedGift.bubble.dragTo(x - drawCenterX - grabX, y - drawCenterY - grabY);
            invalidate();
        } else if (action == MotionEvent.ACTION_UP) {
            final GiftItem gift = pressedGift;
            final boolean clicked = !dragging;
            if (!clicked) {
                velocityTracker.computeCurrentVelocity(1000, dp(1400));
                gift.bubble.release(velocityTracker.getXVelocity(pointerId), velocityTracker.getYVelocity(pointerId), dp(1400));
            }
            cancelTouch();
            if (clicked) {
                performClick();
                Browser.openUrl(getContext(), "https://t.me/nft/" + gift.slug);
            }
            invalidate();
        }
        return true;
    }

    private boolean isInCarouselZone(float x, float y) {
        if (!canDrawBubbles() || !isSettled() || y > expandY || carouselRadiusX <= 0f || carouselRadiusY <= 0f) return false;
        if (findGiftUnder(x, y) != null) return true;
        if (avatarBounds.contains(x, y)) return false;
        final float r = (float) Math.hypot((x - drawCenterX) / carouselRadiusX, (y - drawCenterY) / carouselRadiusY);
        return r < 2.6f;
    }

    public boolean isInCarouselZoneOnScreen(float rawX, float rawY) {
        getLocationOnScreen(locationOnScreen);
        return isInCarouselZone(rawX - locationOnScreen[0], rawY - locationOnScreen[1]);
    }

    private float carouselTouchAngle(float x, float y) {
        return (float) Math.atan2((y - drawCenterY) / carouselRadiusY, (x - drawCenterX) / carouselRadiusX);
    }

    boolean onCarouselDown(MotionEvent event) {
        if (!isInCarouselZone(event.getX(), event.getY())) return false;
        carouselDownX = event.getX();
        carouselDownY = event.getY();
        return true;
    }

    int checkCarouselStart(MotionEvent event) {
        final float dx = event.getX() - carouselDownX;
        final float dy = event.getY() - carouselDownY;
        if (Math.hypot(dx, dy) < ViewConfiguration.get(getContext()).getScaledTouchSlop()) return 0;
        if (Math.abs(dx) <= Math.abs(dy)) return -1;
        carouselDragging = true;
        spinVelocity = 0f;
        carouselLastAngle = carouselTouchAngle(carouselDownX, carouselDownY);
        carouselLastTime = event.getEventTime();
        getParent().requestDisallowInterceptTouchEvent(true);
        return 1;
    }

    void onCarouselTouch(MotionEvent event) {
        final int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_MOVE) {
            final float angle = carouselTouchAngle(event.getX(), event.getY());
            final float delta = (float) Math.atan2(Math.sin(angle - carouselLastAngle), Math.cos(angle - carouselLastAngle));
            spinAngle += delta;
            final float dt = (event.getEventTime() - carouselLastTime) / 1000f;
            if (dt > 0f) {
                spinVelocity = lerp(spinVelocity, delta / dt, 0.5f);
            }
            carouselLastAngle = angle;
            carouselLastTime = event.getEventTime();
            invalidate();
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            carouselDragging = false;
            if (event.getEventTime() - carouselLastTime > 80) spinVelocity = 0f;
            spinVelocity = Math.max(-12f, Math.min(12f, spinVelocity));
            getParent().requestDisallowInterceptTouchEvent(false);
            invalidate();
        }
    }

    private void cancelTouch() {
        if (pressedGift != null) {
            pressedGift.bounce.setPressed(false);
            pressedGift.bubble.dragging = false;
            pressedGift = null;
        }
        if (velocityTracker != null) {
            velocityTracker.recycle();
            velocityTracker = null;
        }
        pointerId = -1;
        dragging = false;
        carouselDragging = false;
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
    }

    private final class GiftItem {
        final long id;
        final TLRPC.Document document;
        final long documentId;
        final int color;
        final String slug;

        Paint gradientPaint, glowPaint, musicGlowPaint;
        LinearGradient lightGradient;
        AnimatedEmojiDrawable emojiDrawable;
        AnimatedFloat animatedFloat;
        CGGiftBubble bubble;

        final RectF bounds = new RectF();
        final ButtonBounce bounce = new ButtonBounce(CGProfileGiftsView.this);
        float drawX, drawY, drawScale, drawAlpha;
        float front;

        GiftItem(TL_stars.TL_starGiftUnique gift) {
            id = gift.id;
            document = gift.getDocument();
            documentId = document == null ? 0 : document.id;
            final TL_stars.starGiftAttributeBackdrop backdrop = findAttribute(gift.attributes, TL_stars.starGiftAttributeBackdrop.class);
            color = backdrop == null ? 0xFF8E7BCE : backdrop.center_color | 0xFF000000;
            slug = gift.slug;
        }

        GiftItem(TLRPC.TL_emojiStatusCollectible status) {
            id = status.collectible_id;
            document = null;
            documentId = status.document_id;
            color = status.center_color | 0xFF000000;
            slug = status.slug;
        }

        void copy(GiftItem b) {
            gradientPaint = b.gradientPaint;
            glowPaint = b.glowPaint;
            musicGlowPaint = b.musicGlowPaint;
            lightGradient = b.lightGradient;
            emojiDrawable = b.emojiDrawable;
            animatedFloat = b.animatedFloat;
            bubble = b.bubble;
        }

        void draw(Canvas canvas, float alpha) {
            if (alpha <= 0.0f) return;
            final float radius = dp(BUBBLE_RADIUS_DP);
            canvas.save();
            canvas.translate(drawX, drawY);
            final float scale = drawScale * bubble.scale * bounce.getScale(0.06f);
            canvas.scale(scale, scale);

            if (musicPresence > 0f) {
                final float glowRadius = radius * (1.65f + 0.6f * musicLevel);
                musicGlowPaint.setAlpha(Math.round(255f * alpha * getMusicVisibility() * musicPresence * (0.25f + 0.75f * musicLevel)));
                canvas.save();
                canvas.scale(glowRadius, glowRadius);
                canvas.drawCircle(0f, 0f, 1f, musicGlowPaint);
                canvas.restore();
            }

            canvas.save();
            bubble.updateShape(orbitTime);
            canvas.rotate(bubble.shapeRotation(orbitTime));
            final float stretch = bubble.stretch * 0.12f;
            canvas.scale(radius / (1f + stretch * 0.65f), radius * (1f + stretch));
            glowPaint.setAlpha((int) (255 * alpha));
            canvas.drawCircle(0f, 0f, 1.45f, glowPaint);

            final float[] px = bubble.shapeX, py = bubble.shapeY;
            final int n = CGGiftBubble.POINT_COUNT;
            bubblePath.rewind();
            bubblePath.moveTo(px[0], py[0]);
            for (int i = 0; i < n; i++) {
                final int previous = (i + n - 1) % n, next = (i + 1) % n, after = (i + 2) % n;
                bubblePath.cubicTo(
                        px[i] + (px[next] - px[previous]) / 6f, py[i] + (py[next] - py[previous]) / 6f,
                        px[next] - (px[after] - px[i]) / 6f, py[next] - (py[after] - py[i]) / 6f,
                        px[next], py[next]);
            }
            bubblePath.close();
            gradientPaint.setAlpha((int) (255 * alpha));
            canvas.drawPath(bubblePath, gradientPaint);
            glassPaint.setAlpha((int) (255 * alpha));
            canvas.drawPath(bubblePath, glassPaint);

            canvas.save();
            canvas.clipPath(bubblePath);
            final float time = orbitTime;
            final float seed = (id & 1023) * 0.017f;
            for (int i = 0; i < 16; i++) {
                final float phase = seed + i * 2.399963f;
                final float angle = phase + time * (i % 2 == 0 ? 0.18f : -0.13f);
                final float distance = 0.62f + 0.23f * (0.5f + 0.5f * (float) Math.sin(phase * 1.7f + time * 0.45f));
                final float x = (float) Math.cos(angle) * distance;
                final float y = (float) Math.sin(angle) * distance;
                final float twinkle = 0.45f + 0.55f * (0.5f + 0.5f * (float) Math.sin(time * 1.9f + phase * 2f));
                final float size = (i % 4 == 0 ? 0.043f : 0.026f) * (0.8f + twinkle * 0.2f);
                sparklePaint.setAlpha((int) (45 * alpha * twinkle));
                canvas.drawCircle(x, y, size * 2.8f, sparklePaint);
                sparklePaint.setAlpha((int) (245 * alpha * twinkle));
                canvas.drawCircle(x, y, size, sparklePaint);
                if (i % 4 == 0) {
                    canvas.drawLine(x - size * 1.9f, y, x + size * 1.9f, y, sparklePaint);
                    canvas.drawLine(x, y - size * 1.9f, x, y + size * 1.9f, sparklePaint);
                }
            }
            canvas.restore();

            rimPaint.setAlpha((int) ((210f + 45f * musicLevel) * alpha));
            canvas.drawPath(bubblePath, rimPaint);
            canvas.restore();

            if (emojiDrawable != null) {
                canvas.translate(bubble.giftX, bubble.giftY);
                canvas.rotate(bubble.giftRotation);
                final int sz = dp(31);
                emojiDrawable.setBounds(-sz / 2, -sz / 2, sz / 2, sz / 2);
                emojiDrawable.setAlpha((int) (0xFF * alpha));
                emojiDrawable.draw(canvas);
            }
            canvas.restore();
        }
    }

}