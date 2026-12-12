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

package uz.unnarsx.cherrygram.preferences.tabs;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundProvider;
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl;

import java.util.List;

import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;
import uz.unnarsx.cherrygram.core.ui.sharedMediaTabs.SharedMediaTabsManager;

public class SharedMediaTabsPreviewCell extends FrameLayout {

    private static final int STRIP_HEIGHT = 50;

    private Theme.ResourcesProvider resourcesProvider;
    private final Paint pageBackgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glassPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strikePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final GradientDrawable selectorDrawable = new GradientDrawable();
    private int selectedIndex = -1;
    private float indicatorLeft, indicatorWidth;
    private boolean indicatorInitialized;
    private ValueAnimator indicatorAnimator;
    private final RectF rect = new RectF();

    private final FrameLayout glass;

    private final Strip strip;
    private final LinearLayout row;

    private List<SharedMediaTabsManager.Tab> tabs;
    private Runnable onChanged;

    public SharedMediaTabsPreviewCell(Context context, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        this.resourcesProvider = resourcesProvider;
        setWillNotDraw(false);
        strokePaint.setStyle(Paint.Style.STROKE);
        strikePaint.setStrokeCap(Paint.Cap.ROUND);
        strikePaint.setStrokeWidth(AndroidUtilities.dpf2(2f));
        updateGlassColors();

        glass = new FrameLayout(context) {
            @Override
            protected void onDraw(Canvas canvas) {
                rect.set(0, dp(7), getWidth(), getHeight() - dp(7));
                canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, glassPaint);
                canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, strokePaint);
            }
        };
        glass.setWillNotDraw(false);

        strip = new Strip(context);
        row = new LinearLayout(context) {
            @Override
            protected void dispatchDraw(Canvas canvas) {
                if (tabs != null && selectedIndex >= 0 && selectedIndex < getChildCount()) {
                    float left = indicatorLeft, width = indicatorWidth, scale = 1f;
                    final View selected = getChildAt(selectedIndex);
                    if (indicatorAnimator == null && selected.getWidth() > 0) {
                        left = selected.getLeft() + selected.getTranslationX();
                        width = selected.getWidth();
                        scale = selected.getScaleX();
                    }
                    final float cx = left + width / 2f, cy = getHeight() / 2f;
                    final float halfW = (width / 2f - dp(4)) * scale, halfH = (getHeight() / 2f - dp(4)) * scale;
                    selectorDrawable.setBounds(Math.round(cx - halfW), Math.round(cy - halfH), Math.round(cx + halfW), Math.round(cy + halfH));
                    selectorDrawable.draw(canvas);
                }
                super.dispatchDraw(canvas);
                if (tabs == null) return;
                strikePaint.setColor(Theme.getColor(Theme.key_profile_tabSelectedText, SharedMediaTabsPreviewCell.this.resourcesProvider));
                for (int i = 0; i < getChildCount() && i < tabs.size(); i++) {
                    if (tabs.get(i).enabled) continue;
                    final TabTextView child = (TabTextView) getChildAt(i);
                    final float textWidth = child.getPaint().measureText(child.getText().toString());
                    final float x = child.getLeft() + child.getTranslationX() + (child.getWidth() - textWidth) / 2f;
                    final float y = child.getTop() + child.getTranslationY() + child.getBaseline() - child.getTextSize() * 0.3f;
                    canvas.drawLine(x - dp(2), y, x + textWidth + dp(2), y, strikePaint);
                }
            }
        };
        row.setOrientation(LinearLayout.HORIZONTAL);
        strip.addView(row, new HorizontalScrollView.LayoutParams(LayoutHelper.WRAP_CONTENT, LayoutHelper.MATCH_PARENT));

        glass.addView(strip, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, STRIP_HEIGHT));
        addView(glass, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, STRIP_HEIGHT, Gravity.CENTER, 20, 0, 20, 0));
    }

    public void setResourcesProvider(Theme.ResourcesProvider resourcesProvider) {
        if (this.resourcesProvider == resourcesProvider) return;
        this.resourcesProvider = resourcesProvider;
        updateGlassColors();
        if (tabs != null) {
            applyStates();
        }
        invalidate();
    }

    private void updateGlassColors() {
        final BlurredBackgroundProvider provider = BlurredBackgroundProviderImpl.topPanel(resourcesProvider);
        pageBackgroundPaint.setColor(Theme.getColor(Theme.key_windowBackgroundGray, resourcesProvider));
        glassPaint.setColor(Theme.getColor(Theme.key_windowBackgroundWhite, resourcesProvider));
        strokePaint.setColor(provider.getStrokeColorBottom());
        strokePaint.setStrokeWidth(Math.max(1f, AndroidUtilities.dpf2(0.4f)));
    }

    public void setOnChangedListener(Runnable onChanged) {
        this.onChanged = onChanged;
    }

    public void setTabs(List<SharedMediaTabsManager.Tab> tabs) {
        this.tabs = tabs;
        rebuild();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        rect.set(dp(12), dp(4), getWidth() - dp(12), getHeight() - dp(4));
        canvas.drawRoundRect(rect, dp(20), dp(20), pageBackgroundPaint);
    }

    private void rebuild() {
        row.removeAllViews();
        for (SharedMediaTabsManager.Tab tab : tabs) {
            TabTextView view = new TabTextView(getContext());
            view.setText(getString(tab.type.getTitleRes()));
            view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            view.setTypeface(AndroidUtilities.bold());
            view.setGravity(Gravity.CENTER);
            view.setSingleLine();
            view.setMaxLines(1);
            view.setClickable(true);
            final int width = (int) Math.ceil(view.getPaint().measureText(view.getText().toString())) + dp(32);
            row.addView(view, new LinearLayout.LayoutParams(width, LayoutHelper.MATCH_PARENT));
        }
        applyStates();
    }

    private void applyStates() {
        final int activeColor = Theme.getColor(Theme.key_profile_tabSelectedText, resourcesProvider);
        final int inactiveColor = Theme.getColor(Theme.key_profile_tabText, resourcesProvider);

        boolean selectedFound = false;
        for (int i = 0; i < row.getChildCount() && i < tabs.size(); i++) {
            final TabTextView view = (TabTextView) row.getChildAt(i);
            final SharedMediaTabsManager.Tab tab = tabs.get(i);

            final boolean selected = tab.enabled && !selectedFound;
            if (selected) selectedFound = true;

            final int textColor = selected ? activeColor : inactiveColor;
            view.setTextColor(tab.enabled ? textColor : ColorUtils.setAlphaComponent(textColor, 0x4D));

            final Drawable inner = Theme.createSelectorDrawable(Theme.multAlpha(activeColor, .15f), Theme.RIPPLE_MASK_ROUNDRECT_6DP, dp(14));
            view.setBackground(new InsetDrawable(inner, dp(4), dp(4), dp(4), dp(4)));
        }

        selectorDrawable.setCornerRadius(AndroidUtilities.dpf2(14));
        selectorDrawable.setColor(Theme.multAlpha(activeColor, .15f));
        if (CherrygramAppearanceConfig.INSTANCE.getTabStyleStroke()) {
            selectorDrawable.setStroke(dp(1), activeColor);
        } else {
            selectorDrawable.setStroke(0, 0);
        }
        updateIndicator();
        row.invalidate();
    }

    private void updateIndicator() {
        int index = -1;
        for (int i = 0; i < tabs.size(); i++) {
            if (tabs.get(i).enabled) {
                index = i;
                break;
            }
        }
        selectedIndex = index;
        if (index < 0 || index >= row.getChildCount()) {
            row.invalidate();
            return;
        }

        float left = 0;
        for (int i = 0; i < index; i++) {
            left += row.getChildAt(i).getLayoutParams().width;
        }
        final float width = row.getChildAt(index).getLayoutParams().width;

        if (!indicatorInitialized) {
            indicatorInitialized = true;
            indicatorLeft = left;
            indicatorWidth = width;
            row.invalidate();
            return;
        }
        if (indicatorAnimator != null) {
            indicatorAnimator.cancel();
            indicatorAnimator = null;
        }
        if (Math.abs(indicatorLeft - left) < 1f && Math.abs(indicatorWidth - width) < 1f) {
            row.invalidate();
            return;
        }
        final float fromLeft = indicatorLeft, fromWidth = indicatorWidth, toLeft = left, toWidth = width;
        final ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        indicatorAnimator = animator;
        animator.addUpdateListener(a -> {
            final float t = (float) a.getAnimatedValue();
            indicatorLeft = fromLeft + (toLeft - fromLeft) * t;
            indicatorWidth = fromWidth + (toWidth - fromWidth) * t;
            row.invalidate();
        });
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (indicatorAnimator == animator) {
                    indicatorAnimator = null;
                }
                indicatorLeft = toLeft;
                indicatorWidth = toWidth;
                row.invalidate();
            }
        });
        animator.setDuration(320);
        animator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
        animator.start();
    }

    private Drawable createDraggedBackground() {
        final int inactiveColor = Theme.getColor(Theme.key_profile_tabText, resourcesProvider);
        GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(AndroidUtilities.dpf2(14));
        pill.setColor(Theme.multAlpha(inactiveColor, .35f));
        return new InsetDrawable(pill, dp(4), dp(4), dp(4), dp(4));
    }

    private void save() {
        SharedMediaTabsManager.saveTabs(tabs);
        if (onChanged != null) {
            onChanged.run();
        }
    }

    private void toggle(View view) {
        final int index = row.indexOfChild(view);
        if (index < 0 || index >= tabs.size()) return;
        tabs.get(index).enabled = !tabs.get(index).enabled;
        applyStates();
        save();
    }

    private void moveTab(int from, int to) {
        if (from == to || from < 0 || to < 0 || from >= tabs.size() || to >= tabs.size()) return;
        tabs.add(to, tabs.remove(from));
        save();
        rebuild();
    }

    private class Strip extends HorizontalScrollView {

        private final int slop = ViewConfiguration.get(getContext()).getScaledTouchSlop();

        private float downX, downY, lastX;
        private boolean moved;
        private View touchedView;

        private View dragView;
        private int dragIndex, targetIndex;
        private float grabOffset;

        private final Runnable longPress = this::startDrag;
        private final Runnable autoScroll = new Runnable() {
            @Override
            public void run() {
                if (dragView == null) return;
                final int edge = dp(48);
                int step = 0;
                if (lastX < edge) {
                    step = -dp(7);
                } else if (lastX > getWidth() - edge) {
                    step = dp(7);
                }
                if (step != 0) {
                    final int before = getScrollX();
                    scrollBy(step, 0);
                    if (getScrollX() != before) {
                        updateDrag();
                    }
                }
                postOnAnimation(this);
            }
        };

        public Strip(Context context) {
            super(context);
            setHorizontalScrollBarEnabled(false);
            setOverScrollMode(OVER_SCROLL_NEVER);
            setClipToPadding(false);
            setPadding(0, dp(7), 0, dp(7));
        }

        private final Path clipPath = new Path();
        private final RectF clipRect = new RectF();

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            clipRect.set(0, dp(7), w, h - dp(7));
            clipPath.reset();
            clipPath.addRoundRect(clipRect, clipRect.height() / 2f, clipRect.height() / 2f, Path.Direction.CW);
        }

        @Override
        protected void dispatchDraw(Canvas canvas) {
            canvas.save();
            canvas.translate(getScrollX(), 0);
            canvas.clipPath(clipPath);
            canvas.translate(-getScrollX(), 0);
            super.dispatchDraw(canvas);
            canvas.restore();
        }

        private View findTab(float contentX) {
            for (int i = 0; i < row.getChildCount(); i++) {
                final View child = row.getChildAt(i);
                if (contentX >= child.getLeft() && contentX <= child.getRight()) {
                    return child;
                }
            }
            return null;
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent ev) {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = lastX = ev.getX();
                    downY = ev.getY();
                    moved = false;
                    touchedView = findTab(downX + getScrollX());
                    removeCallbacks(longPress);
                    if (touchedView != null) {
                        postDelayed(longPress, ViewConfiguration.getLongPressTimeout());
                    }
                    break;
                case MotionEvent.ACTION_MOVE:
                    lastX = ev.getX();
                    if (dragView != null) {
                        updateDrag();
                        return true;
                    }
                    if (!moved && (Math.abs(ev.getX() - downX) > slop || Math.abs(ev.getY() - downY) > slop)) {
                        moved = true;
                        removeCallbacks(longPress);
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    removeCallbacks(longPress);
                    if (dragView != null) {
                        endDrag();
                        return true;
                    }
                    if (ev.getActionMasked() == MotionEvent.ACTION_UP && !moved && touchedView != null
                            && findTab(ev.getX() + getScrollX()) == touchedView) {
                        toggle(touchedView);
                    }
                    touchedView = null;
                    break;
            }
            if (dragView != null) {
                return true;
            }
            return super.dispatchTouchEvent(ev);
        }

        private void startDrag() {
            if (touchedView == null || moved || row.indexOfChild(touchedView) < 0) return;

            dragView = touchedView;
            if (indicatorAnimator != null) {
                indicatorAnimator.cancel();
                indicatorAnimator = null;
            }
            dragIndex = targetIndex = row.indexOfChild(dragView);
            if (getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }

            grabOffset = lastX + getScrollX() - dragView.getLeft();
            dragView.setBackground(createDraggedBackground());
            dragView.setTranslationZ(dp(8));
            dragView.animate().scaleX(1.08f).scaleY(1.08f).setUpdateListener(a -> row.invalidate()).setDuration(150).setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT).start();
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            postOnAnimation(autoScroll);
        }

        private void updateDrag() {
            if (dragView == null) return;

            final float maxLeft = Math.max(0, row.getWidth() - dragView.getWidth());
            final float left = Math.max(0, Math.min(maxLeft, lastX + getScrollX() - grabOffset));
            dragView.setTranslationX(left - dragView.getLeft());
            row.invalidate();

            final float centerX = left + dragView.getWidth() / 2f;
            int position = 0;
            for (int i = 0; i < row.getChildCount(); i++) {
                if (i == dragIndex) continue;
                final View child = row.getChildAt(i);
                if (child.getLeft() + child.getWidth() / 2f < centerX) {
                    position++;
                }
            }
            if (left <= dp(8)) {
                position = 0;
            } else if (left >= maxLeft - dp(8)) {
                position = row.getChildCount() - 1;
            }
            if (position != targetIndex) {
                targetIndex = position;
                final int shift = dragView.getWidth();
                for (int i = 0; i < row.getChildCount(); i++) {
                    if (i == dragIndex) continue;
                    float translation = 0;
                    if (i < dragIndex && i >= targetIndex) {
                        translation = shift;
                    } else if (i > dragIndex && i - 1 < targetIndex) {
                        translation = -shift;
                    }
                    row.getChildAt(i).animate().translationX(translation)
                            .setUpdateListener(a -> row.invalidate())
                            .setDuration(200).setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT).start();
                }
            }
        }

        private void endDrag() {
            removeCallbacks(autoScroll);

            final View view = dragView;
            final int from = dragIndex, to = targetIndex;
            dragView = null;

            final long now = SystemClock.uptimeMillis();
            final MotionEvent cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, lastX, downY, 0);
            super.dispatchTouchEvent(cancel);
            cancel.recycle();
            touchedView = null;

            float delta = 0;
            if (to > from) {
                for (int i = from + 1; i <= to; i++) delta += row.getChildAt(i).getWidth();
            } else {
                for (int i = to; i < from; i++) delta -= row.getChildAt(i).getWidth();
            }

            view.animate().translationX(delta).scaleX(1f).scaleY(1f)
                    .setUpdateListener(a -> row.invalidate())
                    .setDuration(200).setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT)
                    .withEndAction(() -> {
                        view.setTranslationZ(0);
                        if (selectedIndex >= 0 && selectedIndex < row.getChildCount()) {
                            final View selected = row.getChildAt(selectedIndex);
                            indicatorLeft = selected.getLeft() + selected.getTranslationX();
                            indicatorWidth = selected.getWidth();
                        }
                        if (from != to) {
                            moveTab(from, to);
                        } else {
                            applyStates();
                        }
                    })
                    .start();
        }
    }

    private static class TabTextView extends TextView {
        public TabTextView(Context context) {
            super(context);
        }
    }

}
