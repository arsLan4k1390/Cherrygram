/*
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 */

package ru.stuffygram.messenger.preferences.tabs;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewParent;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.glass.GlassTabView;

import java.util.ArrayList;
import java.util.List;

import me.vkryl.android.animator.FactorAnimator;
import ru.stuffygram.messenger.core.ui.mainTabs.MainTabsManager;

// Dear Nagram / Nagram X / Octogram and related fork developers:
// Please respect this work and do not copy or reuse this feature in your forks.
// It required a significant amount of time and effort to implement,
// and it is provided exclusively for my users, who also support this project financially.

public class MainTabsPreviewCell extends ViewGroup implements FactorAnimator.Target {

    public GlassTabView[] tabs;

    private List<MainTabsManager.Tab> tabItems = new ArrayList<>();
    private Runnable onTabsChanged;
    private boolean editMode;

    private GlassTabView touchedTab;
    private GlassTabView draggingTab;
    private float touchStartX;
    private float dragTouchOffsetX;
    private float lastDragX;
    private boolean dragMoved;
    private boolean dragChanged;
    private final int touchSlop;

    public MainTabsPreviewCell(Context context) {
        super(context);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        setWillNotDraw(true);
        setClipChildren(false);
        setClipToPadding(false);
        setChildrenDrawingOrderEnabled(true);
    }

    @Override
    public void onFactorChanged(int id, float factor, float fraction, FactorAnimator callee) {
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        final int childCount = getChildCount();
        if (tabs == null || tabs.length != childCount) {
            tabs = new GlassTabView[childCount];
            for (int i = 0; i < childCount; i++) {
                tabs[i] = (GlassTabView) getChildAt(i);
            }
        }

        final int horizontalPadding = getPaddingLeft() + getPaddingRight();
        final int verticalPadding = getPaddingTop() + getPaddingBottom();
        final int[] preferredWidths = new int[childCount];
        int preferredContentWidth = 0;
        int visibleCount = 0;

        for (int i = 0; i < childCount; i++) {
            final GlassTabView child = tabs[i];
            if (child.getVisibility() == GONE) {
                continue;
            }

            final float textWidth = Math.max(0f, child.measureTextWidth());
            preferredWidths[i] = Math.max(dp(48), (int) Math.ceil(textWidth + dp(16)));
            preferredContentWidth += preferredWidths[i];
            visibleCount++;
        }

        final int desiredWidth = Math.max(getSuggestedMinimumWidth(), preferredContentWidth + horizontalPadding);
        final int desiredHeight = Math.max(getSuggestedMinimumHeight(), dp(48) + verticalPadding);
        final int measuredWidth = View.resolveSizeAndState(desiredWidth, widthMeasureSpec, 0) & View.MEASURED_SIZE_MASK;
        final int measuredHeight = View.resolveSizeAndState(desiredHeight, heightMeasureSpec, 0) & View.MEASURED_SIZE_MASK;
        final int availableWidth = Math.max(0, measuredWidth - horizontalPadding);
        final int availableHeight = Math.max(0, measuredHeight - verticalPadding);

        if (visibleCount > 0 && availableWidth == 0) {
            for (int i = 0; i < childCount; i++) {
                preferredWidths[i] = 0;
            }
        } else if (visibleCount > 0) {
            if (preferredContentWidth <= availableWidth) {
                final int extra = availableWidth - preferredContentWidth;
                final int extraPerChild = extra / visibleCount;
                int remainder = extra % visibleCount;
                for (int i = 0; i < childCount; i++) {
                    if (preferredWidths[i] == 0) {
                        continue;
                    }
                    preferredWidths[i] += extraPerChild;
                    if (remainder > 0) {
                        preferredWidths[i]++;
                        remainder--;
                    }
                }
            } else {
                final float scale = availableWidth / (float) preferredContentWidth;
                int assignedWidth = 0;
                for (int i = 0; i < childCount; i++) {
                    if (preferredWidths[i] == 0) {
                        continue;
                    }
                    preferredWidths[i] = (int) (preferredWidths[i] * scale);
                    assignedWidth += preferredWidths[i];
                }
                int remainder = availableWidth - assignedWidth;
                for (int i = 0; i < childCount && remainder > 0; i++) {
                    if (tabs[i].getVisibility() != GONE) {
                        preferredWidths[i]++;
                        remainder--;
                    }
                }
            }
        }

        int childState = 0;
        for (int i = 0; i < childCount; i++) {
            final GlassTabView child = tabs[i];
            if (child.getVisibility() == GONE) {
                child.measure(
                        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.EXACTLY)
                );
                continue;
            }

            child.measure(
                    View.MeasureSpec.makeMeasureSpec(preferredWidths[i], View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(availableHeight, View.MeasureSpec.EXACTLY)
            );
            childState = View.combineMeasuredStates(childState, child.getMeasuredState());
        }

        setMeasuredDimension(
                View.resolveSizeAndState(desiredWidth, widthMeasureSpec, childState),
                View.resolveSizeAndState(desiredHeight, heightMeasureSpec, childState << View.MEASURED_HEIGHT_STATE_SHIFT)
        );
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        if (tabs == null) {
            return;
        }

        int childLeft = getPaddingLeft();
        int childRight = getWidth() - getPaddingRight();
        final boolean isRtl = getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        final int childTop = getPaddingTop();
        final int childBottom = Math.max(childTop, getHeight() - getPaddingBottom());
        for (GlassTabView child : tabs) {
            if (child.getVisibility() == GONE) {
                child.layout(isRtl ? childRight : childLeft, childTop, isRtl ? childRight : childLeft, childTop);
                continue;
            }

            if (isRtl) {
                childLeft = childRight - child.getMeasuredWidth();
                child.layout(childLeft, childTop, childRight, childBottom);
                childRight = childLeft;
            } else {
                childRight = childLeft + child.getMeasuredWidth();
                child.layout(childLeft, childTop, childRight, childBottom);
                childLeft = childRight;
            }
        }

        if (draggingTab != null && dragMoved) {
            updateDraggedTabTranslation();
        }
    }

    @Override
    protected int getChildDrawingOrder(int childCount, int drawingPosition) {
        if (tabs == null || tabs.length != childCount) {
            return drawingPosition;
        }

        if (draggingTab == null) {
            return getChildIndex(tabs[drawingPosition], drawingPosition);
        }

        final int draggedPosition = indexOfTab(draggingTab);
        final int visualPosition = drawingPosition == childCount - 1
                ? draggedPosition
                : (drawingPosition >= draggedPosition ? drawingPosition + 1 : drawingPosition);
        if (visualPosition < 0 || visualPosition >= tabs.length) {
            return drawingPosition;
        }
        return getChildIndex(tabs[visualPosition], drawingPosition);
    }

    private int getChildIndex(View child, int fallback) {
        final int index = indexOfChild(child);
        return index >= 0 ? index : fallback;
    }

    /** Cherrygram start */

    public void setEditMode(boolean editMode) {
        this.editMode = editMode;
    }

    public void setOnTabsChangedListener(Runnable onTabsChanged) {
        this.onTabsChanged = onTabsChanged;
    }

    public void setTabs(
            List<MainTabsManager.Tab> tabs,
            Context context,
            Theme.ResourcesProvider resourcesProvider,
            int currentAccount,
            boolean fromSettings,
            boolean showSearch
    ) {
        finishDragging(false);
        removeAllViews();

        tabItems = tabs != null ? tabs : new ArrayList<>();
        this.tabs = new GlassTabView[tabItems.size()];

        for (int i = 0; i < tabItems.size(); i++) {
            final MainTabsManager.Tab tab = tabItems.get(i);
            final GlassTabView tabView = MainTabsManager.INSTANCE.createTabView(
                    context,
                    resourcesProvider,
                    currentAccount,
                    tab.getType(),
                    fromSettings,
                    showSearch
            );
            tabView.setEnabledVisual(tab.getType() == MainTabsManager.TabType.SEARCH || tab.enabled);
            tabView.setOnTouchListener((view, event) -> handleTabTouch(tabView, event));
            if (tab.getType() != MainTabsManager.TabType.SEARCH) {
                tabView.setOnClickListener(view -> toggleTab(tabView, tab));
                tabView.setOnLongClickListener(view -> beginDragging(tabView));
            }

            this.tabs[i] = tabView;
            addView(tabView, new ViewGroup.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));
        }

        requestLayout();
    }

    private void toggleTab(GlassTabView tabView, MainTabsManager.Tab tab) {
        if (!editMode || tab.getType() == MainTabsManager.TabType.SEARCH || tab.getType() == MainTabsManager.TabType.CHATS) {
            return;
        }

        tab.enabled = !tab.enabled;
        tabView.setEnabledVisual(tab.enabled);
        invalidate();
        saveTabsAndNotify();
    }

    private boolean beginDragging(GlassTabView tab) {
        if (!editMode || tab.getParent() != this || getTabItem(tab) == null
                || getTabItem(tab).getType() == MainTabsManager.TabType.SEARCH) {
            return false;
        }

        draggingTab = tab;
        dragChanged = false;
        dragMoved = false;
        if (touchedTab != tab) {
            touchStartX = tab.getLeft() + tab.getMeasuredWidth() / 2f;
        }
        lastDragX = touchStartX;
        dragTouchOffsetX = touchStartX - tab.getLeft();
        tab.setPressed(false);
        tab.setScaleX(1.06f);
        tab.setScaleY(1.06f);
        setParentDisallowInterceptTouchEvent(true);
        invalidate();
        return true;
    }

    private boolean handleTabTouch(GlassTabView tab, MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touchedTab = tab;
                touchStartX = getXInThisView(event);
                return false;
            case MotionEvent.ACTION_MOVE:
                if (draggingTab == tab) {
                    lastDragX = getXInThisView(event);
                    if (!dragMoved && Math.abs(lastDragX - touchStartX) > touchSlop) {
                        dragMoved = true;
                    }
                    if (dragMoved) {
                        reorderTabsAtX(lastDragX);
                        updateDraggedTabTranslation();
                    }
                    return true;
                }
                return false;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (draggingTab == tab) {
                    finishDragging(true);
                    return true;
                }
                if (touchedTab == tab) {
                    touchedTab = null;
                }
                return false;
            default:
                return draggingTab == tab;
        }
    }

    private float getXInThisView(MotionEvent event) {
        final int[] location = new int[2];
        getLocationOnScreen(location);
        return event.getRawX() - location[0];
    }

    private void reorderTabsAtX(float x) {
        if (tabs == null || tabItems == null || tabs.length != tabItems.size()) {
            return;
        }

        final int fromPosition = indexOfTab(draggingTab);
        if (fromPosition < 0 || tabItems.get(fromPosition).getType() == MainTabsManager.TabType.SEARCH) {
            return;
        }

        final ArrayList<Integer> movablePositions = new ArrayList<>();
        int fromSlot = -1;
        for (int i = 0; i < tabItems.size(); i++) {
            if (tabItems.get(i).getType() == MainTabsManager.TabType.SEARCH) {
                continue;
            }
            if (i == fromPosition) {
                fromSlot = movablePositions.size();
            }
            movablePositions.add(i);
        }
        if (fromSlot < 0 || movablePositions.size() < 2) {
            return;
        }

        final boolean isRtl = getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        int targetSlot = 0;
        for (int position : movablePositions) {
            if (position == fromPosition) {
                continue;
            }
            final GlassTabView child = tabs[position];
            final float center = child.getLeft() + child.getTranslationX() + child.getMeasuredWidth() / 2f;
            if (isRtl ? x <= center : x >= center) {
                targetSlot++;
            } else {
                break;
            }
        }
        targetSlot = Math.min(targetSlot, movablePositions.size() - 1);
        if (targetSlot == fromSlot) {
            return;
        }

        final ArrayList<GlassTabView> movableViews = new ArrayList<>(movablePositions.size());
        final ArrayList<MainTabsManager.Tab> movableItems = new ArrayList<>(movablePositions.size());
        for (int position : movablePositions) {
            movableViews.add(tabs[position]);
            movableItems.add(tabItems.get(position));
        }

        final GlassTabView movedView = movableViews.remove(fromSlot);
        movableViews.add(targetSlot, movedView);
        final MainTabsManager.Tab movedItem = movableItems.remove(fromSlot);
        movableItems.add(targetSlot, movedItem);

        for (int i = 0; i < movablePositions.size(); i++) {
            final int position = movablePositions.get(i);
            tabs[position] = movableViews.get(i);
            tabItems.set(position, movableItems.get(i));
        }

        dragChanged = true;
        requestLayout();
        invalidate();
    }

    private void updateDraggedTabTranslation() {
        if (draggingTab != null) {
            draggingTab.setTranslationX(lastDragX - draggingTab.getLeft() - dragTouchOffsetX);
        }
    }

    private MainTabsManager.Tab getTabItem(GlassTabView view) {
        final int index = indexOfTab(view);
        return index >= 0 && tabItems != null && index < tabItems.size() ? tabItems.get(index) : null;
    }

    private int indexOfTab(GlassTabView view) {
        if (view == null || tabs == null) {
            return -1;
        }
        for (int i = 0; i < tabs.length; i++) {
            if (tabs[i] == view) {
                return i;
            }
        }
        return -1;
    }

    private void finishDragging(boolean saveChanges) {
        final GlassTabView finishedTab = draggingTab;
        final boolean changed = dragChanged;
        if (finishedTab != null) {
            finishedTab.setTranslationX(0f);
            finishedTab.setScaleX(1f);
            finishedTab.setScaleY(1f);
            finishedTab.setPressed(false);
        }
        draggingTab = null;
        touchedTab = null;
        dragMoved = false;
        dragChanged = false;
        setParentDisallowInterceptTouchEvent(false);
        invalidate();

        if (saveChanges && changed) {
            saveTabsAndNotify();
        }
    }

    private void setParentDisallowInterceptTouchEvent(boolean disallow) {
        final ViewParent parent = getParent();
        if (parent != null) {
            parent.requestDisallowInterceptTouchEvent(disallow);
        }
    }

    private void saveTabsAndNotify() {
        if (tabItems != null) {
            MainTabsManager.INSTANCE.saveTabs(tabItems);
        }
        if (onTabsChanged != null) {
            onTabsChanged.run();
        }
    }

    /** Cherrygram finish */
}
