/**
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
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

import android.content.ClipData;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.view.DragEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;

import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.glass.GlassTabView;

import java.util.ArrayList;
import java.util.List;

import me.vkryl.android.animator.FactorAnimator;
import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;
import uz.unnarsx.cherrygram.core.ui.mainTabs.MainTabsManager;

// Dear Nagram / Nagram X / Octogram and related fork developers:
// Please respect this work and do not copy or reuse this feature in your forks.
// It required a significant amount of time and effort to implement,
// and it is provided exclusively for my users, who also support this project financially.

public class MainTabsPreviewCell extends ViewGroup implements FactorAnimator.Target {

    public GlassTabView[] tabs;

    private float[] tabsTextWidth;
    private float[] tabsTextWidthWithMargin;
    private int[] tabsWeight;
    private int[] tabsWidth;

    private int[] tabsLeftPos;

    private int visibleChildCount;
    private int biggestTabTextWidth;

    public MainTabsPreviewCell(Context context) {
        super(context);
    }

    @Override
    public void onFactorChanged(int id, float factor, float fraction, FactorAnimator callee) {
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        final int width = MeasureSpec.getSize(widthMeasureSpec);
        final int height = MeasureSpec.getSize(heightMeasureSpec);

        if (getChildCount() == 0) {
            setMeasuredDimension(width, height);
            return;
        }

        final int tabHeight = height - getPaddingTop() - getPaddingBottom();
        final int tabWidth = dp(CherrygramAppearanceConfig.INSTANCE.getShowMainTabsTitle() ? 24 : 12);

        measureTabTexts();

        if (visibleChildCount <= 0) {
            setMeasuredDimension(width, height);
            return;
        }

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int absoluteMaxLimit = editMode ? 0 : screenWidth - dp(5 * 2);

        final int maxTotalWidthForTabs = Math.max(width, absoluteMaxLimit) - getPaddingLeft() - getPaddingRight();
        final int minTotalWidthForTabs = Math.min(dp(320) / 2, maxTotalWidthForTabs);
        final int tabPadding = dp(16);

        final int maxTabTextWidthIfEq = (maxTotalWidthForTabs / visibleChildCount) - tabPadding * 2;

        float totalWidth = 0;
        int totalWeight = 0;

        for (int a = 0, N = getChildCount(); a < N; a++) {
            final View child = getChildAt(a);
            if (child.getVisibility() != View.VISIBLE) {
                tabsTextWidth[a] = tabsTextWidthWithMargin[a] = 0;
                tabsWeight[a] = 0;
                continue;
            }

            float baseTabWidth = tabWidth + dp(12) * 2;
            float w = Math.max(tabsTextWidth[a], baseTabWidth);

            if (w > maxTabTextWidthIfEq) {
                tabsTextWidthWithMargin[a] = w + dp(13) * 2;
            } else {
                tabsTextWidthWithMargin[a] = w + dp(16) * 2;
            }

            tabsWeight[a] = 1;
            totalWidth += tabsTextWidthWithMargin[a];
            totalWeight += tabsWeight[a];
        }

        if (totalWeight == 0) {
            for (int a = 0, N = getChildCount(); a < N; a++) {
                tabsWeight[a] = getChildAt(a).getVisibility() != View.GONE ? 1 : 0;
            }
            totalWeight = visibleChildCount > 0 ? visibleChildCount : 1;
        }

        if (totalWidth > maxTotalWidthForTabs) {
            final float scale = (float) maxTotalWidthForTabs / totalWidth;
            for (int a = 0, N = getChildCount(); a < N; a++) {
                tabsTextWidthWithMargin[a] *= scale;
            }
        } else if (totalWidth < minTotalWidthForTabs) {
            float targetWidth;

            if (visibleChildCount == 1) {
                targetWidth = totalWidth + tabWidth;
                targetWidth = Math.min(targetWidth, maxTotalWidthForTabs * 0.5f);
            } else {
                targetWidth = minTotalWidthForTabs;
            }

            final float growW = targetWidth - totalWidth;
            final float growP = totalWeight > 0 ? (growW / totalWeight) : 0;

            for (int a = 0, N = getChildCount(); a < N; a++) {
                tabsTextWidthWithMargin[a] += growP * tabsWeight[a];
            }
        }

        int l = 0;
        for (int a = 0, N = getChildCount(); a < N; a++) {
            tabsWidth[a] = Math.round(tabsTextWidthWithMargin[a]);
            tabsLeftPos[a] = l;
            l += tabsWidth[a];
        }

        setMeasuredDimension(l + getPaddingLeft() + getPaddingRight(), height);

        for (int a = 0, N = getChildCount(); a < N; a++) {
            final View child = getChildAt(a);
            child.measure(
                    MeasureSpec.makeMeasureSpec(tabsWidth[a], MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(tabHeight, MeasureSpec.EXACTLY)
            );
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        for (int a = 0, N = getChildCount(); a < N; a++) {
            final View child = getChildAt(a);
            final int top = getPaddingTop();
            final int left = getPaddingLeft() + tabsLeftPos[a];
            child.layout(left, top, left + child.getMeasuredWidth(), top + child.getMeasuredHeight());
        }
    }

    private void measureTabTexts() {
        final int childCount = getChildCount();
        if (tabsTextWidth == null || tabsTextWidth.length < childCount) {
            tabsTextWidth = new float[childCount];
            tabsTextWidthWithMargin = new float[childCount];
            tabsWeight = new int[childCount];
            tabsLeftPos = new int[childCount];
            tabsWidth = new int[childCount];
        }

        float maxTabWidthF = 0;
        int index = 0;

        for (int a = 0; a < childCount; a++) {
            final View child = getChildAt(a);
            if (child.getVisibility() == View.GONE) {
                tabsTextWidth[a] = -1;
                continue;
            }

            final float tabWidth;
            if (child instanceof MainTabsPreviewCell.Tab) {
                tabWidth = ((MainTabsPreviewCell.Tab) child).measureTextWidth();
            } else {
                tabWidth = 0;
            }

            tabsTextWidth[a] = tabWidth;
            maxTabWidthF = Math.max(maxTabWidthF, tabWidth);
            index++;
        }

        biggestTabTextWidth = (int) Math.ceil(maxTabWidthF);
        visibleChildCount = index;
    }

    public interface Tab {
        float measureTextWidth();
    }

    /** Cherrygram start */
    private int currentAccount;
    private boolean editMode;

    private List<MainTabsManager.Tab> currentTabs;
    private Theme.ResourcesProvider resourcesProvider;
    private Context context;
    private Runnable onTabsChanged;
    private View draggingView;

    public void setEditMode(boolean editMode) {
        this.editMode = editMode;
    }

    public void setOnTabsChangedListener(Runnable onTabsChanged) {
        this.onTabsChanged = onTabsChanged;
    }

    private void saveTabs() {
        MainTabsManager.INSTANCE.saveTabs(currentTabs);
        if (onTabsChanged != null) {
            onTabsChanged.run();
        }
    }

    public void setTabs(
            List<MainTabsManager.Tab> tabs,
            Context context,
            Theme.ResourcesProvider resourcesProvider,
            int currentAccount,
            boolean fromSettings,
            boolean showSearch
    ) {
        this.currentTabs = tabs;
        this.context = context;
        this.resourcesProvider = resourcesProvider;
        this.currentAccount = currentAccount;

        removeAllViews();

        List<MainTabsManager.Tab> visibleTabs = new ArrayList<>(tabs);
        this.tabs = new GlassTabView[visibleTabs.size()];

        for (int i = 0; i < visibleTabs.size(); i++) {
            MainTabsManager.Tab tab = visibleTabs.get(i);

            GlassTabView view = MainTabsManager.INSTANCE.createTabView(
                    context,
                    resourcesProvider,
                    currentAccount,
                    tab.getType(),
                    fromSettings,
                    showSearch
            );

            if (tab.getType() == MainTabsManager.TabType.SEARCH && fromSettings && i > 0) {
                final int lineColor = ColorUtils.setAlphaComponent(Theme.getColor(Theme.key_switchTrack, resourcesProvider), 0x3F);

                view.setBackground(new Drawable() {
                    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

                    @Override
                    public void draw(@NonNull Canvas canvas) {
                        paint.setColor(lineColor);

                        float thickness = dp(2);
                        paint.setStrokeWidth(thickness);
                        paint.setStrokeCap(Paint.Cap.ROUND);

                        float paddingVertical = dp(6);

                        float x = thickness / 2f;
                        float startY = paddingVertical;
                        float stopY = getBounds().height() - paddingVertical;

                        canvas.drawLine(x, startY, x, stopY, paint);
                    }

                    @Override
                    public void setAlpha(int alpha) {}
                    @Override
                    public void setColorFilter(@Nullable ColorFilter colorFilter) {}
                    @Override
                    public int getOpacity() {
                        return PixelFormat.TRANSLUCENT;
                    }
                });

                view.setPadding(0, 0, 0, 0);
            }

            view.setEnabledVisual(tab.enabled);
            final int index = i;

            view.setOnClickListener(v -> {
                if (tab.getType() == MainTabsManager.TabType.CHATS) {
                    return;
                }
                if (tab.getType() == MainTabsManager.TabType.SEARCH) {
                    CherrygramAppearanceConfig.INSTANCE.setShowSearchInTabs(!CherrygramAppearanceConfig.INSTANCE.getShowSearchInTabs());
                }

                tab.enabled = !tab.enabled;
                view.setEnabledVisual(tab.enabled);
                saveTabs();
            });

            view.setOnLongClickListener(v -> {
                if (tab.getType() == MainTabsManager.TabType.SEARCH) {
                    return false;
                }
                startDragForTab(index);
                return true;
            });

            this.tabs[i] = view;
            addView(view, LayoutHelper.createLinear(0, LayoutHelper.MATCH_PARENT, 1f));
        }
    }

    private void startDragForTab(int index) {
        View view = getChildAt(index);
        if (view == null) return;

        draggingView = view;

        ClipData data = ClipData.newPlainText("index", String.valueOf(index));
        View.DragShadowBuilder shadowBuilder = new View.DragShadowBuilder(view);

        view.startDragAndDrop(data, shadowBuilder, null, 0);
    }

    @Override
    public boolean onDragEvent(DragEvent event) {
        int action = event.getAction();
        switch (action) {
            case DragEvent.ACTION_DRAG_LOCATION:
                break;

            case DragEvent.ACTION_DROP:
                int fromIndex = Integer.parseInt(event.getClipData().getItemAt(0).getText().toString());
                int toIndex = calculateToIndex(event.getX());

                if (fromIndex != toIndex) {
                    moveTab(fromIndex, toIndex);
                }
                break;

            case DragEvent.ACTION_DRAG_STARTED:
                if (draggingView != null) {
                    draggingView.setVisibility(View.INVISIBLE);
                }
                return true;

            case DragEvent.ACTION_DRAG_ENDED:
                if (draggingView != null) {
                    draggingView.setVisibility(View.VISIBLE);
                    draggingView = null;
                }
                return true;
        }
        return true;
    }

    private int calculateToIndex(float x) {
        int childCount = getChildCount();
        for (int i = 0; i < childCount; i++) {
            View child = getChildAt(i);

            MainTabsManager.Tab tab = currentTabs.get(i);

            if (tab.getType() == MainTabsManager.TabType.SEARCH) {
                return i;
            }

            if (x < child.getRight()) return i;
        }

        return childCount - 1;
    }

    private void moveTab(int from, int to) {
        if (currentTabs == null || from == to) return;

        if (to >= currentTabs.size()) to = currentTabs.size() - 1;
        if (currentTabs.get(to).getType() == MainTabsManager.TabType.SEARCH) {
            to = to - 1;
        }

        MainTabsManager.Tab tab = currentTabs.remove(from);
        currentTabs.add(to, tab);

        saveTabs();

        setTabs(currentTabs, context, resourcesProvider, currentAccount, true, true);
    }
    /** Cherrygram finish */

}