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

package uz.unnarsx.cherrygram.preferences.messagemenu;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import androidx.annotation.NonNull;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;
import java.util.List;

import uz.unnarsx.cherrygram.chats.ui.AnimUtils;
import uz.unnarsx.cherrygram.chats.ui.MessageMenuHelper;

public class MessageMenuDemoOverlay {

    private static final float OPEN_RESPONSE = 0.42f, OPEN_DAMPING = 0.82f;
    private static final float CLOSE_RESPONSE = 0.32f, CLOSE_DAMPING = 1f;
    private static final float MENU_START_SCALE = 0.45f, REACTIONS_START_SCALE = 0.4f;
    private static final float MENU_DELAY = 0.015f, REACTIONS_DELAY = 0.035f;
    private static final float OPEN_BLUR_TIME = 0.28f;
    private static final float CLOSE_MENU_FADE_END = 0.45f;
    private static final float CLOSE_BLUR_END = 0.55f;
    private static final float BLUR_DIM = 0.10f;
    private static final float BLUR_RADIUS_PX = 95f;

    public static class Options {
        public boolean compact;
    }

    public interface Callback {
        void onClosed();
    }

    private final Activity activity;
    private final MessageMenuDemoBubbleView origin;
    private final Options options;
    private final Callback callback;
    private final Theme.ResourcesProvider resourcesProvider;
    private final int currentAccount;
    private final boolean nativeBlur;
    private final ViewGroup decor;
    private final ArrayList<View> blurTargets = new ArrayList<>();
    private int appliedBlurStep = -1;

    private RootView root;
    private MessageMenuDemoBubbleView copy;
    private MessageMenuDemoViews.ReactionsBar reactions;
    private MessageMenuDemoViews.Menu menu;
    private final Rect menuPadding = new Rect();

    private Bitmap blurBitmap;
    private final Paint blurPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Paint dimPaint = new Paint();

    private final float[] start = new float[2];
    private final float startScale;
    private ValueAnimator animator;
    private boolean closing, closed;
    private float curTravel, curMenu, curReactions, curBlur;
    private float curScale = 1f, closeFromScale = 1f, closeFromTravel = 1f;

    public static MessageMenuDemoOverlay show(
            Activity activity, int currentAccount, MessageMenuDemoBubbleView origin,
            Options options, Theme.ResourcesProvider resourcesProvider, Callback callback
    ) {
        if (activity == null || origin == null || !origin.isAttachedToWindow()) return null;
        final MessageMenuDemoOverlay overlay = new MessageMenuDemoOverlay(activity, currentAccount, origin, options, resourcesProvider, callback);
        overlay.attach();
        return overlay;
    }

    private MessageMenuDemoOverlay(Activity activity, int currentAccount, MessageMenuDemoBubbleView origin, Options options, Theme.ResourcesProvider resourcesProvider, Callback callback) {
        this.activity = activity;
        this.decor = (ViewGroup) activity.getWindow().getDecorView();
        this.currentAccount = currentAccount;
        this.origin = origin;
        this.options = options == null ? new Options() : options;
        this.callback = callback;
        this.resourcesProvider = resourcesProvider;
        this.nativeBlur = MessageMenuHelper.useNativeBlur();
        this.startScale = origin.getScaleX();
        if (!nativeBlur) {
            final float originAlpha = origin.getAlpha();
            origin.setAlpha(0f);
            try {
                blurBitmap = AndroidUtilities.makeBlurBitmap(decor, 12f, 12);
            } catch (Throwable ignore) {
                blurBitmap = null;
            } finally {
                origin.setAlpha(originAlpha);
            }
        }
    }

    private void attach() {
        for (int i = 0; i < decor.getChildCount(); i++) {
            blurTargets.add(decor.getChildAt(i));
        }
        final View view = createView();
        decor.addView(view, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private View createView() {
        root = new RootView(activity);
        root.setClickable(true);
        root.setOnClickListener(v -> close());

        final ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setClipChildren(false);
        root.addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        final FrameLayout holder = new FrameLayout(activity);
        holder.setClipChildren(false);
        holder.setOnClickListener(v -> close());
        scroll.addView(holder, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final LinearLayout column = new LinearLayout(activity);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setClipChildren(false);
        column.setClipToPadding(false);
        column.setPadding(0, AndroidUtilities.statusBarHeight + dp(16), 0, AndroidUtilities.navigationBarHeight + dp(16));

        final int[] loc = new int[2];
        origin.getLocationOnScreen(loc);
        final int rightGap = Math.max(dp(8), AndroidUtilities.displaySize.x - (loc[0] + origin.getWidth()));
        holder.addView(column, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));

        reactions = new MessageMenuDemoViews.ReactionsBar(activity, currentAccount, resourcesProvider);
        for (int i = 0; i < reactions.getChildCount(); i++) {
            final View emoji = reactions.getChildAt(i);
            emoji.setBackground(Theme.createSelectorDrawable(Theme.multAlpha(Theme.getColor(Theme.key_actionBarDefaultSubmenuItem, resourcesProvider), 0.1f), Theme.RIPPLE_MASK_CIRCLE_20DP));
            emoji.setOnClickListener(v -> {
                v.animate().scaleX(1.5f).scaleY(1.5f).setDuration(160).withEndAction(this::close).start();
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            });
        }
        final LinearLayout.LayoutParams reactionsLp = LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 48, Gravity.RIGHT, 0, 0, 0, 8);
        reactionsLp.rightMargin = rightGap + MessageMenuDemoBubbleView.getTailInset();
        column.addView(reactions, reactionsLp);

        copy = new MessageMenuDemoBubbleView(activity, origin.getText(), resourcesProvider);
        copy.setMaxBubbleWidth(origin.getMaxBubbleWidth());
        copy.setOnClickListener(v -> close());
        final LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(origin.getWidth(), origin.getHeight());
        copyLp.gravity = Gravity.RIGHT;
        copyLp.rightMargin = rightGap;
        column.addView(copy, copyLp);

        final List<MessageMenuItemsModel.DemoItem> items = MessageMenuItemsModel.buildTextMessageMenu(options.compact);
        final List<MessageMenuItemsModel.CompactIcon> icons = options.compact ? MessageMenuItemsModel.buildCompactRow() : null;
        menu = MessageMenuDemoViews.createMenu(activity, currentAccount, items, icons, resourcesProvider, v -> close());
        menuPadding.set(menu.padding);
        final LinearLayout.LayoutParams menuLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        menuLp.gravity = Gravity.RIGHT;
        menuLp.rightMargin = rightGap + MessageMenuDemoBubbleView.getTailInset() - menuPadding.right;
        menuLp.topMargin = dp(8) - menuPadding.top;
        column.addView(menu.view, menuLp);

        applyState(0, 0, 0, 0, 0);
        copy.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                copy.getViewTreeObserver().removeOnPreDrawListener(this);
                startOpen();
                return true;
            }
        });
        return root;
    }

    private final int[] originLoc = new int[2], copyLoc = new int[2];

    private void updateStart() {
        if (copy == null || !copy.isLaidOut() || !origin.isAttachedToWindow()) return;
        ((View) origin.getParent()).getLocationOnScreen(originLoc);
        ((View) copy.getParent()).getLocationOnScreen(copyLoc);
        start[0] = (originLoc[0] + origin.getLeft() + origin.getTranslationX()) - (copyLoc[0] + copy.getLeft());
        start[1] = (originLoc[1] + origin.getTop() + origin.getTranslationY()) - (copyLoc[1] + copy.getTop());
    }

    private void startOpen() {
        updateStart();

        copy.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        final long duration = AnimUtils.springDuration(OPEN_RESPONSE, OPEN_DAMPING) + (long) (REACTIONS_DELAY * 1000);
        final float durationSec = duration / 1000f;
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setInterpolator(new LinearInterpolator());
        animator.setDuration(AnimUtils.getAnimDuration(duration));
        animator.addUpdateListener(a -> {
            final float t = a.getAnimatedFraction() * durationSec;
            applyState(
                    AnimUtils.spring(t, OPEN_RESPONSE, OPEN_DAMPING),
                    1f,
                    AnimUtils.spring(t - MENU_DELAY, OPEN_RESPONSE, OPEN_DAMPING),
                    AnimUtils.spring(t - REACTIONS_DELAY, OPEN_RESPONSE, OPEN_DAMPING),
                    smoothStep(t / OPEN_BLUR_TIME)
            );
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (!closing) applyState(1, 1, 1, 1, 1);
            }
        });
        animator.start();
    }

    public void close() {
        if (closing) return;
        closing = true;
        if (animator != null) {
            animator.removeAllListeners();
            animator.cancel();
        }
        final float fromTravel = curTravel, fromMenu = curMenu, fromReactions = curReactions, fromBlur = curBlur;
        closeFromScale = curScale;
        closeFromTravel = Math.max(0.0001f, curTravel);
        final long duration = AnimUtils.springDuration(CLOSE_RESPONSE, CLOSE_DAMPING);
        final float durationSec = duration / 1000f;
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setInterpolator(new LinearInterpolator());
        animator.setDuration(AnimUtils.getAnimDuration(duration));
        animator.addUpdateListener(a -> {
            final float f = a.getAnimatedFraction();
            final float q = AnimUtils.spring(f * durationSec, CLOSE_RESPONSE, CLOSE_DAMPING);
            final float fade = 1f - clamp01(f / CLOSE_MENU_FADE_END);
            applyState(
                    fromTravel * (1f - q),
                    1f,
                    fromMenu * fade,
                    fromReactions * fade,
                    fromBlur * (1f - clamp01(f / CLOSE_BLUR_END))
            );
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                finish();
            }
        });
        animator.start();
    }

    private void applyState(float travel, float cellAlpha, float menuP, float reactionsP, float blur) {
        curTravel = travel;
        curMenu = menuP;
        curReactions = reactionsP;
        curBlur = blur;
        if (copy == null) return;

        updateStart();
        final float dx = start[0] * (1f - travel);
        final float dy = start[1] * (1f - travel);

        copy.setTranslationX(dx);
        copy.setTranslationY(dy);
        copy.setPivotX(copy.getWidth());
        copy.setPivotY(copy.getHeight());
        final float scale = closing ? lerp(closeFromScale, 1f, clamp01(1f - travel / closeFromTravel)) : lerp(startScale, 1f, travel);
        curScale = scale;
        copy.setScaleX(scale);
        copy.setScaleY(scale);
        copy.setAlpha(cellAlpha);

        if (!closing && cellAlpha >= 1f && origin.getAlpha() != 0f) {
            origin.animate().cancel();
            origin.setAlpha(0f);
            origin.setScaleX(1f);
            origin.setScaleY(1f);
        }

        reactions.setPivotX(reactions.getWidth() - dp(20));
        reactions.setPivotY(reactions.getHeight());
        final float rs = lerp(REACTIONS_START_SCALE, 1f, reactionsP);
        reactions.setScaleX(rs);
        reactions.setScaleY(rs);
        reactions.setAlpha(clamp01(reactionsP));
        reactions.setTranslationX(dx);
        reactions.setTranslationY(dy);

        final View menuView = menu.view;
        menuView.setPivotX(menuView.getWidth() - menuPadding.right - dp(20));
        menuView.setPivotY(menuPadding.top);
        final float ms = lerp(MENU_START_SCALE, 1f, menuP);
        menuView.setScaleX(ms);
        menuView.setScaleY(ms);
        menuView.setAlpha(clamp01(menuP));
        menuView.setTranslationX(dx);
        menuView.setTranslationY(dy);

        if (nativeBlur) applyNativeBlur(blur);
        root.invalidate();
    }

    private void applyNativeBlur(float progress) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return;
        final int step = Math.round(clamp01(progress) * 100);
        if (step == appliedBlurStep) return;
        appliedBlurStep = step;
        final float radius = BLUR_RADIUS_PX * step / 100f;
        final RenderEffect effect = radius >= 1f ? RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.DECAL) : null;
        for (View target : blurTargets) {
            target.setRenderEffect(effect);
        }
    }

    private void cleanup() {
        if (animator != null) {
            animator.removeAllListeners();
            animator.cancel();
            animator = null;
        }
        origin.setAlpha(1f);
        origin.setScaleX(1f);
        origin.setScaleY(1f);
        if (nativeBlur) applyNativeBlur(0f);
        if (root != null) decor.removeView(root);
        if (blurBitmap != null) {
            blurBitmap.recycle();
            blurBitmap = null;
        }
    }

    private void finish() {
        if (closed) return;
        closed = true;
        cleanup();
        if (callback != null) callback.onClosed();
    }

    public void dismiss() {
        finish();
    }

    private class RootView extends FrameLayout {
        private final Rect dst = new Rect();

        RootView(Activity context) {
            super(context);
            setWillNotDraw(false);
            setClipChildren(false);
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            if (curBlur > 0f) {
                if (!nativeBlur && blurBitmap != null && !blurBitmap.isRecycled()) {
                    dst.set(0, 0, getWidth(), getHeight());
                    blurPaint.setAlpha((int) (255 * curBlur));
                    canvas.drawBitmap(blurBitmap, null, dst, blurPaint);
                }
                dimPaint.setColor(((int) (255 * BLUR_DIM * curBlur)) << 24);
                canvas.drawRect(0, 0, getWidth(), getHeight(), dimPaint);
            }
            super.onDraw(canvas);
        }
    }

    private static float lerp(float a, float b, float f) {
        return a + (b - a) * f;
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static float smoothStep(float x) {
        x = clamp01(x);
        return x * x * (3f - 2f * x);
    }

}