/**
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 */

package ru.stuffygram.messenger.preferences.tabs;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

import ru.stuffygram.messenger.core.configs.CherrygramAppearanceConfig;
import ru.stuffygram.messenger.core.firebase.FirebaseAnalyticsHelper;
import ru.stuffygram.messenger.core.helpers.DeeplinkHelper;
import ru.stuffygram.messenger.core.ui.mainTabs.MainTabsManager;
import ru.stuffygram.messenger.preferences.BaseCGPreferencesEntry;
import ru.stuffygram.messenger.preferences.helpers.SettingsHelper;

public class MainTabsPreferencesEntry extends BaseCGPreferencesEntry {

    private final int enableTabsRow = 1;
    private final int tabsPreviewRow = 2;
    private final int openSettingsBySwipeRow = 3;
    private final int showTabTitleRow = 4;
    private final int forceOpenChats = 5;

    private MainTabsPreviewCell tabsView;
    private ArrayList<MainTabsManager.Tab> tabs;
    private boolean tabsChanged;

    @Override
    protected CharSequence getTitle() {
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("tabs_preferences_screen");
        return getString(R.string.CP_MainTabs_Header);
    }

    @Override
    protected String getKey() {
        return DeeplinkHelper.DeepLinksRepo.CG_Tabs;
    }

    @Override
    public boolean onFragmentCreate() {
        // Cherrygram: the search is not a tab of the bottom bar anymore, so it is not offered in the editor
        tabs = new ArrayList<>();
        for (MainTabsManager.Tab tab : MainTabsManager.INSTANCE.getAllTabs()) {
            if (tab.getType() != MainTabsManager.TabType.SEARCH) {
                tabs.add(tab);
            }
        }
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        if (tabsChanged) {
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.cgTabsUpdated);
        }
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        tabsView = null;
        items.add(UItem.asHeader(getString(R.string.CP_MainTabs_Layout)));
        if (CherrygramAppearanceConfig.INSTANCE.getShowMainTabs()) {
            UItem enableTabs = SettingsHelper.asSwitchCG(
                    enableTabsRow,
                    getString(R.string.CP_MainTabs_ShowTabs),
                    getString(R.string.CP_MainTabs_DoubleTap_Desc)
            ).setChecked(CherrygramAppearanceConfig.INSTANCE.getShowMainTabs());
            enableTabs.hideDivider = true;
            items.add(enableTabs);
        } else {
            items.add(SettingsHelper.asSwitchCG(enableTabsRow, getString(R.string.CP_MainTabs_ShowTabs))
                    .setChecked(CherrygramAppearanceConfig.INSTANCE.getShowMainTabs())
            );
            items.add(SettingsHelper.asSwitchCG(openSettingsBySwipeRow, getString(R.string.CP_MainTabs_OpenSettings), getString(R.string.CP_MainTabs_OpenSettings_Desc))
                    .setChecked(CherrygramAppearanceConfig.INSTANCE.getOpenSettingsBySwipe())
                    .slug("openSettings")
            );
        }

        if (CherrygramAppearanceConfig.INSTANCE.getShowMainTabs()) {
            // These animated tab views are only needed when the preview is visible. Avoid constructing detached
            // RLottie/avatar views while the feature is disabled (including repeated settings-row rebuilds).
            PreviewCell previewContainer = new PreviewCell(getContext());
            tabsView = new MainTabsPreviewCell(getContext());
            tabsView.setEditMode(true);
            tabsView.setOnTabsChangedListener(this::onTabsChanged);
            tabsView.setTabs(tabs, getContext(), getResourceProvider(), currentAccount, true, true);
            previewContainer.addView(tabsView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 48, Gravity.CENTER, dp(5), 0, dp(5), 0));

            items.add(UItem.asShadow(null));
            items.add(UItem.asHeader(getString(R.string.AP_Header_Appearance)));
            UItem space = SettingsHelper.asSpaceCG(dp(8));
            space.id = -1;
            space.transparent = true;
            items.add(space);
            items.add(SettingsHelper.asCustomWithBackground(tabsPreviewRow, previewContainer, 58));
            items.add(SettingsHelper.asSwitchCG(showTabTitleRow, getString(R.string.CP_MainTabs_ShowTabsTitle))
                    .setChecked(CherrygramAppearanceConfig.INSTANCE.getShowMainTabsTitle())
                    .slug("showTitles")
            );
            items.add(UItem.asShadow(getString(R.string.CP_MainTabs_Layout_Desc)));

            items.add(UItem.asHeader(getString(R.string.ActionsChartTitle)));
            items.add(SettingsHelper.asSwitchCG(forceOpenChats, getString(R.string.CP_MainTabs_ForceOpenChats), getString(R.string.CP_MainTabs_ForceOpenChats_Desc))
                    .setChecked(CherrygramAppearanceConfig.INSTANCE.getMainTabsForceOpenChats())
                    .slug("search")
            );
        }
    }

    private static class PreviewCell extends FrameLayout {
        private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();

        public PreviewCell(Context context) {
            super(context);
            setWillNotDraw(false);

            int color = Theme.getColor(Theme.key_switchTrack);
            backgroundPaint.setColor(ColorUtils.setAlphaComponent(color, 14));

            outlinePaint.setStyle(Paint.Style.STROKE);
            outlinePaint.setStrokeWidth(Math.max(2, dp(1f)));
            outlinePaint.setColor(ColorUtils.setAlphaComponent(color, 0x3F));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getMeasuredWidth();
            float h = getMeasuredHeight();

            float radius = dp(50);

            float stroke = outlinePaint.getStrokeWidth() / 2;
            rect.set(stroke + dp(8), stroke, w - stroke - dp(8), h - stroke);

            canvas.drawRoundRect(rect, radius, radius, backgroundPaint);
            canvas.drawRoundRect(rect, radius, radius, outlinePaint);
        }
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == enableTabsRow) {
            CherrygramAppearanceConfig.INSTANCE.setShowMainTabs(!CherrygramAppearanceConfig.INSTANCE.getShowMainTabs());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getShowMainTabs());

            if (!CherrygramAppearanceConfig.INSTANCE.getShowMainTabs()) {
                resetMainTabsOrder();
            } else {
                onTabsChanged();
            }
            updateRows(true);

            if (CherrygramAppearanceConfig.INSTANCE.getFoldersAtBottom()) showRestartBulletin();
        } else if (item.id == tabsPreviewRow) {
            /*if (MainTabsManager.getEnabledTabs().size() > 5) {
                CherrygramAppearanceConfig.INSTANCE.setShowMainTabsTitle(false);
                updateRows(true);
            }*/
        } else if (item.id == openSettingsBySwipeRow) {
            CherrygramAppearanceConfig.INSTANCE.setOpenSettingsBySwipe(!CherrygramAppearanceConfig.INSTANCE.getOpenSettingsBySwipe());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getOpenSettingsBySwipe());

            resetMainTabsOrder();
        } else if (item.id == showTabTitleRow) {
            CherrygramAppearanceConfig.INSTANCE.setShowMainTabsTitle(!CherrygramAppearanceConfig.INSTANCE.getShowMainTabsTitle());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getShowMainTabsTitle());

            tabsView.setTabs(tabs, getContext(), getResourceProvider(), currentAccount, true, true);

            onTabsChanged();
        } else if (item.id == forceOpenChats) {
            CherrygramAppearanceConfig.INSTANCE.setMainTabsForceOpenChats(!CherrygramAppearanceConfig.INSTANCE.getMainTabsForceOpenChats());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getMainTabsForceOpenChats());
        }
    }

    private void resetMainTabsOrder() {
        CherrygramAppearanceConfig.INSTANCE.setMainTabsOrder("SETTINGS,CHATS,!PROFILE,!CONTACTS,!CALLS,SEARCH");
        CherrygramAppearanceConfig.INSTANCE.setShowSearchInTabs(false);
        tabs.clear();
        for (MainTabsManager.Tab tab : MainTabsManager.INSTANCE.getAllTabs()) {
            if (tab.getType() != MainTabsManager.TabType.SEARCH) {
                tabs.add(tab);
            }
        }
        onTabsChanged();
    }

    private void onTabsChanged() {
        // The preview already updates its own views. Rebuilding the whole navigation stack here would
        // discard the underlying Settings view on every tap/reorder; notify the main tab host once when
        // this editor closes instead.
        tabsChanged = true;
    }

}