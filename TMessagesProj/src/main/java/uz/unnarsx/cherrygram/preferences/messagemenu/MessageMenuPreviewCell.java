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
import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AnimatedTextView;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;

import java.util.List;

import uz.unnarsx.cherrygram.chats.ui.MessageMenuHelper;
import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;

@SuppressLint("ViewConstructor")
public class MessageMenuPreviewCell extends FrameLayout {

    public static final int MODE_TRIGGER = 0;
    public static final int MODE_INLINE = 1;

    public static final int TRIGGER_HEIGHT = 176;
    public static final int INLINE_HEIGHT = 340;

    public interface Delegate {
        void onOpenMenu(MessageMenuPreviewCell cell, MessageMenuDemoBubbleView bubble);
    }

    private final int mode;
    private final int currentAccount;
    private final Theme.ResourcesProvider resourcesProvider;

    private final MessageMenuDemoBubbleView bubble;
    private HintPill hintView;
    private TextView badgeView;
    private Delegate delegate;

    private ScrollView menuScroll;
    private LinearLayout menuHolder;
    private MessageMenuDemoViews.Menu menu;

    private boolean forceLongPress;
    private boolean pressed;
    private boolean longPressFired;
    private final Runnable longPressRunnable = this::fireLongPress;

    private final RectF clipRect = new RectF();
    private final Path clipPath = new Path();
    private final Paint fallbackPaint = new Paint();

    public MessageMenuPreviewCell(Context context, int mode, int currentAccount, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        this.mode = mode;
        this.currentAccount = currentAccount;
        this.resourcesProvider = resourcesProvider;
        setWillNotDraw(false);
        setClipChildren(true);

        final String text = getString(mode == MODE_TRIGGER ? R.string.CP_MsgMenuPreview_Message : R.string.CP_MsgMenuPreview_ItemsMessage);
        bubble = new MessageMenuDemoBubbleView(context, text, resourcesProvider);
        bubble.setMaxBubbleWidth(MessageMenuDemoBubbleView.defaultMaxWidth());

        if (mode == MODE_TRIGGER) {
            addView(bubble, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.RIGHT | Gravity.TOP, 0, 46, 22 - 8, 0));
            bubble.setOnTouchListener(this::onBubbleTouch);
            bubble.setOnClickListener(v -> open());

            hintView = new HintPill(context);
            addView(hintView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 26, Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM, 8, 0, 8, 22));

            badgeView = new TextView(context);
            badgeView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
            badgeView.setTypeface(AndroidUtilities.bold());
            badgeView.setText(getString(R.string.ProfileBotPreviewTab));
            badgeView.setPadding(dp(7), dp(2), dp(7), dp(3));
            badgeView.setVisibility(GONE);
            addView(badgeView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP, 22, 20, 0, 0));
        } else {
            menuScroll = new ScrollView(context) {
                @Override
                public boolean onInterceptTouchEvent(MotionEvent ev) {
                    if (ev.getAction() == MotionEvent.ACTION_DOWN && (canScrollVertically(1) || canScrollVertically(-1))) {
                        getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    return super.onInterceptTouchEvent(ev);
                }
            };
            menuScroll.setVerticalScrollBarEnabled(false);
            menuScroll.setVerticalFadingEdgeEnabled(true);
            menuScroll.setFadingEdgeLength(dp(24));
            menuScroll.setOverScrollMode(OVER_SCROLL_NEVER);
            menuHolder = new LinearLayout(context);
            menuHolder.setOrientation(LinearLayout.VERTICAL);
            menuHolder.addView(bubble, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.RIGHT, 0, 20, 14 - 8, 0));
            menuScroll.addView(menuHolder, new ScrollView.LayoutParams(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            addView(menuScroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.TOP, 8, 0, 8, 8));
            rebuildInlineMenu();
        }
        updateColors();
        updateHint(false);
    }

    public void setDelegate(Delegate delegate) {
        this.delegate = delegate;
    }

    public void setPreviewBadgeVisible(boolean visible) {
        if (badgeView != null) badgeView.setVisibility(visible ? VISIBLE : GONE);
    }

    public void setForceLongPress(boolean force) {
        if (forceLongPress != force) {
            forceLongPress = force;
            updateHint(true);
        }
    }

    private boolean openByLongPress() {
        return forceLongPress || CherrygramMessagesConfig.INSTANCE.getMsgMenuOpenByLongPress();
    }

    public void updateHint(boolean animated) {
        if (hintView == null) return;
        hintView.setText(getString(openByLongPress() ? R.string.CP_MsgMenuPreview_Hold : R.string.CP_MsgMenuPreview_Tap), animated);
    }

    public void bounce() {
        bubble.animate().cancel();
        bubble.setPivotX(bubble.getWidth());
        bubble.setPivotY(bubble.getHeight());
        bubble.animate().scaleX(1.06f).scaleY(1.06f).setDuration(160).setInterpolator(CubicBezierInterpolator.EASE_OUT).withEndAction(() ->
                bubble.animate().scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(CubicBezierInterpolator.EASE_OUT_BACK).start()
        ).start();
        if (hintView != null) AndroidUtilities.shakeViewSpring(hintView, 3);
    }

    public void updateColors() {
        if (hintView != null) {
            hintView.updateColors();
        }
        if (badgeView != null) {
            badgeView.setTextColor(0xffffffff);
            badgeView.setBackground(Theme.createRoundRectDrawable(dp(10), Theme.getColor(Theme.key_cgGradient2, resourcesProvider)));
        }
        invalidate();
    }

    private boolean onBubbleTouch(View v, MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                pressed = true;
                longPressFired = false;
                getParent().requestDisallowInterceptTouchEvent(true);
                bubble.setPivotX(bubble.getWidth());
                bubble.setPivotY(bubble.getHeight());
                if (openByLongPress()) {
                    bubble.animate().cancel();
                    bubble.animate().scaleX(0.94f).scaleY(0.94f).setDuration(MessageMenuHelper.LONG_PRESS_DURATION).setInterpolator(CubicBezierInterpolator.EASE_OUT).start();
                }
                AndroidUtilities.runOnUIThread(longPressRunnable, MessageMenuHelper.LONG_PRESS_DURATION);
                return true;
            }
            case MotionEvent.ACTION_MOVE -> {
                if (pressed && (ev.getX() < -dp(16) || ev.getY() < -dp(16) || ev.getX() > v.getWidth() + dp(16) || ev.getY() > v.getHeight() + dp(16))) {
                    cancelPress();
                }
                return true;
            }
            case MotionEvent.ACTION_UP -> {
                if (!pressed) return true;
                pressed = false;
                AndroidUtilities.cancelRunOnUIThread(longPressRunnable);
                if (longPressFired) return true;
                releaseScale();
                if (openByLongPress()) {
                    hintWrongGesture();
                } else {
                    v.performClick();
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL -> {
                cancelPress();
                return true;
            }
        }
        return false;
    }

    private void cancelPress() {
        pressed = false;
        AndroidUtilities.cancelRunOnUIThread(longPressRunnable);
        releaseScale();
    }

    private void releaseScale() {
        bubble.animate().cancel();
        bubble.animate().scaleX(1f).scaleY(1f).setDuration(180).setInterpolator(CubicBezierInterpolator.EASE_OUT_BACK).start();
    }

    private void fireLongPress() {
        if (!pressed) return;
        longPressFired = true;
        pressed = false;
        if (openByLongPress()) {
            open();
        } else {
            releaseScale();
            hintWrongGesture();
        }
    }

    private void hintWrongGesture() {
        if (hintView != null) AndroidUtilities.shakeViewSpring(hintView, 3);
        bubble.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
    }

    public void open() {
        bubble.animate().cancel();
        if (delegate != null) {
            delegate.onOpenMenu(this, bubble);
        } else {
            bubble.setScaleX(1f);
            bubble.setScaleY(1f);
        }
    }

    public void rebuildInlineMenu() {
        if (mode != MODE_INLINE) return;
        if (menu != null) menuHolder.removeView(menu.view);
        final List<MessageMenuItemsModel.DemoItem> items = MessageMenuItemsModel.buildFullMenu();
        menu = MessageMenuDemoViews.createMenu(getContext(), currentAccount, items,
                MessageMenuItemsModel.compactActive() ? MessageMenuItemsModel.buildCompactRow() : null,
                resourcesProvider, null);
        final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT);
        lp.gravity = Gravity.RIGHT;
        lp.rightMargin = dp(14) - menu.padding.right;
        lp.topMargin = dp(8) - menu.padding.top;
        lp.bottomMargin = dp(12) - menu.padding.bottom;
        menuHolder.addView(menu.view, lp);
        applyVisibility();
        requestLayout();
    }

    private void applyVisibility() {
        if (menu == null) return;
        for (ActionBarMenuSubItem cell : menu.cells) {
            final MessageMenuItemsModel.DemoItem item = (MessageMenuItemsModel.DemoItem) cell.getTag();
            final boolean visible = MessageMenuItemsModel.isDemoItemVisible(item);
            if (cell instanceof MessageMenuDemoViews.CollapsibleSubItem collapsible) {
                collapsible.setVisibleNow(visible);
            } else {
                cell.setVisibility(visible ? VISIBLE : GONE);
            }
        }
    }

    public void onItemToggled(String key) {
        if (mode != MODE_INLINE || menu == null) return;
        if (MessageMenuItemsModel.compactActive() && MessageMenuItemsModel.isCompactRowKey(key)) {
            rebuildInlineMenu();
            if (menu.compactRow != null) {
                final View row = menu.compactRow;
                row.post(() -> {
                    scrollIntoView(row);
                    MessageMenuDemoViews.flash(row, resourcesProvider);
                });
            }
            return;
        }
        final ActionBarMenuSubItem cell = menu.cellsByKey.get(key);
        if (!(cell instanceof MessageMenuDemoViews.CollapsibleSubItem collapsible)) {
            applyVisibility();
            return;
        }
        final boolean visible = MessageMenuItemsModel.isDemoItemVisible((MessageMenuItemsModel.DemoItem) cell.getTag());
        collapsible.animateVisible(visible, null);
        if (visible) {
            cell.post(() -> {
                scrollIntoView(cell);
                MessageMenuDemoViews.flash(cell, resourcesProvider);
            });
        }
    }

    private void scrollIntoView(View view) {
        final Rect r = new Rect(0, 0, view.getWidth(), view.getHeight());
        menuHolder.offsetDescendantRectToMyCoords(view, r);
        final int height = Math.max(view.getHeight(), dp(48));
        final int visibleTop = menuScroll.getScrollY();
        final int visibleHeight = menuScroll.getHeight();
        if (r.top < visibleTop || r.top + height > visibleTop + visibleHeight) {
            menuScroll.smoothScrollTo(0, Math.max(0, r.top - visibleHeight / 2 + height / 2));
        }
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        clipRect.set(dp(8), 0, getWidth() - dp(8), getHeight() - dp(8));
        clipPath.rewind();
        clipPath.addRoundRect(clipRect, dp(16), dp(16), Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clipPath);
        drawWallpaper(canvas, clipRect, resourcesProvider, fallbackPaint);
        canvas.restore();
        if (Theme.wallpaperLoadTask != null) invalidate();
    }

    @Override
    protected void dispatchDraw(@NonNull Canvas canvas) {
        canvas.save();
        canvas.clipPath(clipPath);
        super.dispatchDraw(canvas);
        canvas.restore();
    }

    public static void drawWallpaper(Canvas canvas, RectF bounds, Theme.ResourcesProvider resourcesProvider, Paint fallbackPaint) {
        final Drawable drawable = Theme.getCachedWallpaperNonBlocking();
        final int left = (int) bounds.left, top = (int) bounds.top, width = (int) bounds.width(), height = (int) bounds.height();
        if (drawable == null) {
            fallbackPaint.setColor(Theme.getColor(Theme.key_windowBackgroundGray, resourcesProvider));
            canvas.drawRect(bounds, fallbackPaint);
            return;
        }
        if (drawable instanceof BitmapDrawable bitmapDrawable) {
            bitmapDrawable.setFilterBitmap(true);
            canvas.save();
            canvas.translate(left, top);
            if (bitmapDrawable.getTileModeX() == Shader.TileMode.REPEAT) {
                final float scale = 2.0f / AndroidUtilities.density;
                canvas.scale(scale, scale);
                drawable.setBounds(0, 0, (int) Math.ceil(width / scale), (int) Math.ceil(height / scale));
            } else {
                final float scale = Math.max((float) width / drawable.getIntrinsicWidth(), (float) height / drawable.getIntrinsicHeight());
                final int w = (int) Math.ceil(drawable.getIntrinsicWidth() * scale);
                final int h = (int) Math.ceil(drawable.getIntrinsicHeight() * scale);
                final int x = (width - w) / 2;
                final int y = (height - h) / 2;
                drawable.setBounds(x, y, x + w, y + h);
            }
            drawable.draw(canvas);
            canvas.restore();
        } else {
            drawable.setBounds(left, top, left + width, top + height);
            drawable.draw(canvas);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        AndroidUtilities.cancelRunOnUIThread(longPressRunnable);
        pressed = false;
    }

    private class HintPill extends View {
        private final AnimatedTextView.AnimatedTextDrawable text = new AnimatedTextView.AnimatedTextDrawable(true, true, false);
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF pill = new RectF();

        HintPill(Context context) {
            super(context);
            text.setCallback(this);
            text.setAnimationProperties(.35f, 0, 320, CubicBezierInterpolator.EASE_OUT_QUINT);
            text.setTextSize(dp(13));
            text.setTypeface(AndroidUtilities.bold());
            text.setGravity(Gravity.CENTER_HORIZONTAL);
            text.setEllipsizeByGradient(true);
            updateColors();
        }

        void setText(CharSequence value, boolean animated) {
            text.setText(value, animated && isAttachedToWindow());
            invalidate();
        }

        void updateColors() {
            text.setTextColor(Theme.getColor(Theme.key_chat_serviceText, resourcesProvider));
            bgPaint.setColor(Theme.getColor(Theme.key_chat_serviceBackground, resourcesProvider));
            invalidate();
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            final float w = Math.min(getWidth(), text.getCurrentWidth() + dp(20));
            pill.set((getWidth() - w) / 2f, 0, (getWidth() + w) / 2f, getHeight());
            canvas.drawRoundRect(pill, getHeight() / 2f, getHeight() / 2f, bgPaint);
            text.setBounds(0, 0, getWidth(), getHeight());
            text.draw(canvas);
        }

        @Override
        protected boolean verifyDrawable(@NonNull Drawable who) {
            return who == text || super.verifyDrawable(who);
        }
    }

}