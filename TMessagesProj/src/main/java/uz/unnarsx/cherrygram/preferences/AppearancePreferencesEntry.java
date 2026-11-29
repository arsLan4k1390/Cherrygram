/**
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 */

package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.getString;

import static uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper.applyNewSpan;

import android.os.Build;
import android.view.View;
import android.widget.ImageView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Components.IconBackgroundColors;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.LauncherIconController;
import org.telegram.ui.SettingsActivity;

import java.util.ArrayList;
import java.util.Set;

import kotlin.Pair;
import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;
import uz.unnarsx.cherrygram.core.firebase.FirebaseAnalyticsHelper;
import uz.unnarsx.cherrygram.core.helpers.DeeplinkHelper;
import uz.unnarsx.cherrygram.helpers.ui.PopupHelper;
import uz.unnarsx.cherrygram.preferences.cells.ChatHeaderPreviewView;
import uz.unnarsx.cherrygram.preferences.cells.ChatInputPreviewView;
import uz.unnarsx.cherrygram.preferences.cells.LauncherIconDrawable;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;
import uz.unnarsx.cherrygram.preferences.helpers.TelegramSettingsHelper;

public class AppearancePreferencesEntry extends BaseCGPreferencesEntry {

    private final int themePickerRow = 14;
    private static final int IOS_GLASS = 15, CAPSULE_NAV = 16, IOS_ICONS = 17;
    private final int centerTitleRow = 1;
    private final int hideSearchBar = 2;
    private final int snowflakesRow = 3;

    private final int iconPackRow = 4;
    private final int oneUISwitchesRow = 5;
    private final int disableDividersRow = 6;
    private final int iconBasedSplashRow = 7;

    private final int foldersRow = 8;
    private final int bottomTabsRow = 9;
    private final int messagesAndProfilesRow = 10;

    private final int glareEffectsSectionRow = 11;
    private final int glareEffectsStyleRow = 12;
    private final int appIconRow = 13;
    private boolean expandedGlareEffectsSectionRow = false;

    private static final Set<String> GLARE_EFFECTS_SECTION_SLUG = Set.of(
            "glareEffectsType"
    );

    @Override
    protected CharSequence getTitle() {
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("appearance_preferences_screen");
        return getString(R.string.AP_Header_Appearance);
    }

    @Override
    protected String getKey() {
        return DeeplinkHelper.DeepLinksRepo.CG_Appearance;
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(getString(R.string.AP_Header)));
        items.add(SettingsHelper.asSwitchCG(centerTitleRow, getString(R.string.AP_CenterTitle))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getCenterTitle())
                .slug("centerTitle")
        );
        items.add(SettingsHelper.asSwitchCG(hideSearchBar, getString(R.string.AP_HideSearchBar))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getHideSearchFiled())
                .slug("hideSearchBar")
        );
        items.add(SettingsHelper.asSwitchCG(snowflakesRow, getString(R.string.CP_Snowflakes_Header))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getDrawSnowInActionBar())
                .slug("snowflakes")
        );
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.AP_Header_Appearance)));
        items.add(SettingsHelper.asSwitchCG(IOS_GLASS, getString(R.string.CG_IosLiquidGlass), getString(R.string.CG_IosLiquidGlassInfo))
                .setChecked(SharedConfig.cgIosGlass).slug("liquidGlass"));
        if (SharedConfig.cgIosGlass) {
            items.add(SettingsHelper.asSwitchCG(CAPSULE_NAV, getString(R.string.CG_CapsuleNavigation))
                    .setChecked(SharedConfig.cgCapsuleNavigation).slug("capsuleNavigation"));
        }
        items.add(SettingsHelper.asSwitchCG(IOS_ICONS, getString(R.string.CG_IosIcons))
                .setChecked(SharedConfig.cgIosIcons).slug("iosIcons"));
        items.add(UItem.asButton(themePickerRow, getString(R.string.CG_AppearanceThemes), Theme.getCurrentTheme().getName()));
        if (!SharedConfig.cgIosIcons) {
            items.add(UItem.asButton(iconPackRow, getString(R.string.AP_IconReplacements), getIconPackValueText()).slug("iconPack"));
        }
        items.add(SettingsHelper.asSwitchCG(oneUISwitchesRow, getString(R.string.AP_OneUI_Switch_Style))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getOneUI_SwitchStyle())
                .slug("oneUI_Switches")
        );
        items.add(SettingsHelper.asSwitchCG(disableDividersRow, getString(R.string.AP_DisableDividers))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getDisableDividers())
                .slug("dividers")
        );
        items.add(UItem.asShadow(null));

        LauncherIconDrawable appIconDrawable = new LauncherIconDrawable(getContext(), LauncherIconController.getCurrentIcon(), AndroidUtilities.dp(30));
        items.add(UItem.asButton(appIconRow, applyNewSpan(getString(R.string.AppIcon)))
                .onBind(view -> {
                    ImageView valueImageView = ((TextCell) view).getValueImageView();
                    valueImageView.setImageDrawable(appIconDrawable);
                    valueImageView.setVisibility(View.VISIBLE);
                })
                .slug(DeeplinkHelper.DeepLinksRepo.CG_App_Icon)
        );
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            items.add(
                    SettingsHelper.asSwitchCG(
                            iconBasedSplashRow,
                            applyNewSpan(getString(R.string.AP_IconBasedSplash)),
                            getString(R.string.AP_IconBasedSplash_Desc)
                    )
                    .setChecked(CherrygramAppearanceConfig.INSTANCE.getIconBasedSplash())
                    .slug("iconBasedSplash")
            );
        }
        items.add(UItem.asShadow(null));

        items.add(
                SettingsHelper.asExpandableSwitch(
                        glareEffectsSectionRow,
                        R.drawable.msg_photo_settings_solar,
                        applyNewSpan(getString(R.string.CP_StrokeOnViews)),
                        " "
                )
                .setCollapsed(!expandedGlareEffectsSectionRow)
                .setClickCallback(v -> {
                    expandedGlareEffectsSectionRow = !expandedGlareEffectsSectionRow;
                    updateRows(true);
                })
                .hideCheckbox(true)
                .slug("glareEffects")
        );
        if (expandedGlareEffectsSectionRow) {
            items.add(UItem.asButton(glareEffectsStyleRow, getString(R.string.AP_StrokeOnViews_Type), getGlareEffectsValueText())
                    .slug("glareEffectsType")
            );
            items.add(UItem.asShadow(null));

            ChatHeaderPreviewView headerPreviewView = new ChatHeaderPreviewView(getContext(), this, getResourceProvider());
            headerPreviewView.updateIOSUnreadBadge();
            items.add(SettingsHelper.asCustomWithBackground(headerPreviewView, 62));
            items.add(UItem.asShadow(null));

            ChatInputPreviewView inputPreviewView = new ChatInputPreviewView(getContext(), this, getResourceProvider());
            items.add(SettingsHelper.asCustomWithBackground(inputPreviewView, 62));
            items.add(UItem.asShadow(null));
        } else {
            items.add(UItem.asShadow(null));
        }

        items.add(UItem.asHeader(getString(R.string.LocalMiscellaneousCache)));
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        foldersRow,
                        IconBackgroundColors.BLUE_ALT.top, IconBackgroundColors.BLUE_ALT.bottom,
                        R.drawable.settings_folders_filled_solar,
                        getString(R.string.CP_Filters_Header),
                        getString(R.string.CGP_Folders_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Folders)
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        bottomTabsRow,
                        IconBackgroundColors.ORANGE_DEEP.top, IconBackgroundColors.ORANGE_DEEP.bottom,
                        R.drawable.settings_reorder_filled_solar,
                        getString(R.string.CP_MainTabs_Header),
                        getString(R.string.CGP_BottomTabs_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Tabs)
        );
        Pair<Integer, Integer> colors = TelegramSettingsHelper.Helper.INSTANCE.getProfileButtonColor(getUserConfig().getCurrentUser(), true);
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        messagesAndProfilesRow,
                        Theme.isCurrentThemeDay() ? colors.getSecond() : colors.getFirst(),
                        Theme.isCurrentThemeDay() ? colors.getFirst() : colors.getSecond(),
                        R.drawable.settings_customize_filled_solar,
                        getString(R.string.CP_ProfileReplyBackground),
                        getString(R.string.CGP_MessagesProfiles_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Messages_And_Profiles)
        );
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == IOS_GLASS || item.id == CAPSULE_NAV || item.id == IOS_ICONS) {
            if (item.id == IOS_GLASS) {
                SharedConfig.setCgIosGlass(!SharedConfig.cgIosGlass);
            } else if (item.id == CAPSULE_NAV) {
                SharedConfig.setCgCapsuleNavigation(!SharedConfig.cgCapsuleNavigation);
            } else {
                SharedConfig.setCgIosIcons(!SharedConfig.cgIosIcons);
                if (getParentActivity() instanceof LaunchActivity) ((LaunchActivity) getParentActivity()).reloadResources();
                Theme.reloadAllResources(getContext() != null ? getContext() : ApplicationLoader.applicationContext);
            }
            org.telegram.utils.glass.GlassEngine.getCurrentGlassSettings();
            ThemeBind.updateAll(false, fragmentView);
            updateRows(false);
            // Geometry and icon IDs are chosen in createView, including the nested main tabs.
            if (getParentActivity() instanceof LaunchActivity launch) launch.rebuildAllFragments(true);
            else if (getParentLayout() != null) getParentLayout().rebuildAllFragmentViews(true, true);
        } else if (item.id == themePickerRow) {
            presentFragment(new org.telegram.ui.ThemeActivity(org.telegram.ui.ThemeActivity.THEME_TYPE_THEMES_BROWSER));
        } else if (item.id == glareEffectsSectionRow) {
            expandedGlareEffectsSectionRow = !expandedGlareEffectsSectionRow;
            item.collapsed = !item.collapsed;

            updateRows(true);
        } else if (item.id == glareEffectsStyleRow) {
            ArrayList<String> configStringKeys = new ArrayList<>();
            ArrayList<Integer> configValues = new ArrayList<>();

            configStringKeys.add(getString(R.string.Disable));
            configValues.add(CherrygramAppearanceConfig.GLARE_EFFECTS_DISABLE);

            configStringKeys.add(getString(R.string.Default));
            configValues.add(CherrygramAppearanceConfig.GLARE_EFFECTS_DEFAULT);

            configStringKeys.add(getString(R.string.AP_StrokeOnViews_Stroke));
            configValues.add(CherrygramAppearanceConfig.GLARE_EFFECTS_STROKE);

            PopupHelper.show(configStringKeys, getString(R.string.CP_StrokeOnViews), configValues.indexOf(CherrygramAppearanceConfig.INSTANCE.getGlareEffectsType()), getContext(), i -> {
                CherrygramAppearanceConfig.INSTANCE.setGlareEffectsType(configValues.get(i));
                SettingsHelper.updateButtonValue(view, getGlareEffectsValueText());
                ThemeBind.updateAll(false, fragmentView);

                updateRows(true);
            });
        } else if (item.id == centerTitleRow) {
            CherrygramAppearanceConfig.INSTANCE.setCenterTitle(!CherrygramAppearanceConfig.INSTANCE.getCenterTitle());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getCenterTitle());

            getParentLayout().rebuildAllFragmentViews(false, false);
        } else  if (item.id == hideSearchBar) {
            CherrygramAppearanceConfig.INSTANCE.setHideSearchFiled(!CherrygramAppearanceConfig.INSTANCE.getHideSearchFiled());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getHideSearchFiled());

            getNotificationCenter().postNotificationName(NotificationCenter.cgUpdateSearchFiledVisibility);
        } else if (item.id == snowflakesRow) {
            CherrygramAppearanceConfig.INSTANCE.setDrawSnowInActionBar(!CherrygramAppearanceConfig.INSTANCE.getDrawSnowInActionBar());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getDrawSnowInActionBar());

            showRestartBulletin();
        } else if (item.id == iconBasedSplashRow) {
            CherrygramAppearanceConfig.INSTANCE.setIconBasedSplash(!CherrygramAppearanceConfig.INSTANCE.getIconBasedSplash());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getIconBasedSplash());

            LauncherIconController.applySplashTheme(getParentActivity(), LauncherIconController.getCurrentIcon());
        } else if (item.id == iconPackRow) {
            ArrayList<String> configStringKeys = new ArrayList<>();
            ArrayList<Integer> configValues = new ArrayList<>();

            configStringKeys.add(getString(R.string.Default));
            configValues.add(CherrygramAppearanceConfig.ICON_REPLACE_NONE);

            configStringKeys.add(getString(R.string.AP_IconReplacement_Solar));
            configValues.add(CherrygramAppearanceConfig.ICON_REPLACE_SOLAR);

            PopupHelper.show(configStringKeys, getString(R.string.AP_IconReplacements), configValues.indexOf(CherrygramAppearanceConfig.INSTANCE.getIconReplacement()), getContext(), i -> {
                CherrygramAppearanceConfig.INSTANCE.setIconReplacement(configValues.get(i));
                SettingsHelper.updateButtonValue(view, getIconPackValueText());

                if (getParentActivity() instanceof LaunchActivity) {
                    ((LaunchActivity) getParentActivity()).reloadResources();
                }
                Theme.reloadAllResources(getContext() != null ? getContext() : ApplicationLoader.applicationContext);

                getParentLayout().rebuildAllFragmentViews(false, false);
            });
        } else if (item.id == oneUISwitchesRow) {
            CherrygramAppearanceConfig.INSTANCE.setOneUI_SwitchStyle(!CherrygramAppearanceConfig.INSTANCE.getOneUI_SwitchStyle());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getOneUI_SwitchStyle());

            updateRows(true);
        } else if (item.id == disableDividersRow) {
            CherrygramAppearanceConfig.INSTANCE.setDisableDividers(!CherrygramAppearanceConfig.INSTANCE.getDisableDividers());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getDisableDividers());

            Theme.applyCommonTheme();
            updateRows(true);
        } else if (item.id == appIconRow) {
            CherrygramPreferencesNavigator.INSTANCE.createAppIcons(this);
        } else if (item.id == foldersRow) {
            CherrygramPreferencesNavigator.INSTANCE.createFoldersPrefs(this);
        } else if (item.id == bottomTabsRow) {
            CherrygramPreferencesNavigator.INSTANCE.createTabs(this);
        } else if (item.id == messagesAndProfilesRow) {
            CherrygramPreferencesNavigator.INSTANCE.createMessagesAndProfiles(this);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        updateRows(false);
    }

    @Override
    public void scrollToRow(String slug, Runnable unknown) {
        boolean needsExpand = false;
        if (GLARE_EFFECTS_SECTION_SLUG.contains(slug) && !expandedGlareEffectsSectionRow) {
            expandedGlareEffectsSectionRow = true;
            needsExpand = true;
        }
        if (needsExpand) {
            updateRows(true);
        }
        super.scrollToRow(slug, unknown);
    }

    private String getIconPackValueText()  {
        return switch (CherrygramAppearanceConfig.INSTANCE.getIconReplacement()) {
            case CherrygramAppearanceConfig.ICON_REPLACE_SOLAR -> getString(R.string.AP_IconReplacement_Solar);
            default -> getString(R.string.Default);
        };
    }

    private String getGlareEffectsValueText()  {
        return switch (CherrygramAppearanceConfig.INSTANCE.getGlareEffectsType()) {
            case CherrygramAppearanceConfig.GLARE_EFFECTS_DISABLE -> getString(R.string.Disable);
            case CherrygramAppearanceConfig.GLARE_EFFECTS_STROKE -> getString(R.string.AP_StrokeOnViews_Stroke);
            default -> getString(R.string.Default);
        };
    }

}