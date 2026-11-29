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

import android.content.Context;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.IconBackgroundColors;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.SettingsActivity;

import java.util.ArrayList;

import kotlin.Pair;
import uz.unnarsx.cherrygram.chats.CGChatMenuInjector;
import uz.unnarsx.cherrygram.core.configs.CherrygramFirebaseConfig;
import uz.unnarsx.cherrygram.core.firebase.crashlytics.Crashlytics;
import uz.unnarsx.cherrygram.core.firebase.FirebaseAnalyticsHelper;
import uz.unnarsx.cherrygram.core.helpers.AppRestartHelper;
import uz.unnarsx.cherrygram.core.helpers.DeeplinkHelper;
import uz.unnarsx.cherrygram.core.configs.backup.BackupHelper;
import uz.unnarsx.cherrygram.preferences.helpers.TelegramSettingsHelper;

public class CGPreferencesEntry extends BaseCGPreferencesEntry {

    private final int generalRow = 1;
    private final int appearanceRow = 2;
    private final int chatsRow = 3;
    private final int cameraRow = 4;
    private final int experimentalRow = 5;
    private final int privacyRow = 6;
    private final int aboutRow = 7;

    private final int supportRow = 8;
    private final int proxyRow = 9;

    private final int alternativeSupportRow = 10;
    private static final int GHOST_SETTINGS = 11, DELETED_SETTINGS = 12;

    private static final int MENU_EXPORT = 1;
    private static final int MENU_IMPORT = 2;
    private static final int MENU_RESET = 3;
    private static final int MENU_COPY_REPORT = 4;
    private static final int MENU_RESTART = 5;

    @Override
    protected CharSequence getTitle() {
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("main_preferences_screen");
        return getString(R.string.CGP_AdvancedSettings);
    }

    @Override
    protected String getKey() {
        return DeeplinkHelper.DeepLinksRepo.CG_Settings;
    }

    @Override
    public View createView(Context context) {
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == MENU_EXPORT) {
                    BackupHelper.INSTANCE.backupSettings(CGPreferencesEntry.this);
                } else if (id == MENU_IMPORT) {
                    BackupHelper.INSTANCE.importSettings(CGPreferencesEntry.this);
                } else if (id == MENU_RESET) {
                    BackupHelper.INSTANCE.resetSettings(CGPreferencesEntry.this);
                } else if (id == MENU_COPY_REPORT) {
                    AndroidUtilities.addToClipboard(Crashlytics.getReportMessage() + "\n\n#bug");
                    BulletinFactory.of(CGPreferencesEntry.this).createErrorBulletin(getString(R.string.CG_ReportDetailsCopied))
                            .setDuration(Bulletin.DURATION_SHORT)
                            .show();
                } else if (id == MENU_RESTART) {
                    AppRestartHelper.restartApp(getContext());
                }
            }
        });

        final ActionBarMenu menu = actionBar.createMenu();
        final ActionBarMenuItem otherItem = menu.addItem(0, R.drawable.ic_ab_other);
        otherItem.setContentDescription(getString(R.string.AccDescrMoreOptions));
        otherItem.setSubMenuOverlayProvider(this::getSimpleMenuOverlay);
        otherItem.addSubItem(MENU_EXPORT, R.drawable.msg_shareout_solar, getString(R.string.CG_ExportSettings));
        otherItem.addSubItem(MENU_IMPORT, R.drawable.msg_photo_settings_solar, getString(R.string.CG_ImportSettings));
        otherItem.addColoredGap();
        final ActionBarMenuSubItem resetItem = otherItem.addSubItem(MENU_RESET, R.drawable.msg_reset_solar, getString(R.string.CG_ResetSettings));
        final int red = getThemedColor(Theme.key_text_RedRegular);
        resetItem.setColors(red, red);
        resetItem.setSelectorColor(Theme.multAlpha(red, .12f));
        otherItem.addSpaceGap();
        otherItem.addSubItem(MENU_COPY_REPORT, R.drawable.bug_solar, getString(R.string.CG_CopyReportDetails));
        otherItem.addColoredGap();
        otherItem.addSubItem(MENU_RESTART, R.drawable.msg_retry_solar, getString(R.string.CG_Restart));

        return super.createView(context);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(getString(R.string.Settings)));
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        generalRow,
                        IconBackgroundColors.ORANGE_DEEP.bottom, IconBackgroundColors.RED.bottom,
                        R.drawable.settings_filled_solar,
                        getString(R.string.AP_Header_General),
                        getString(R.string.CGP_General_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_General)
        );
        Pair<Integer, Integer> colors = TelegramSettingsHelper.Helper.INSTANCE.getProfileButtonColor(getUserConfig().getCurrentUser(), true);
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        appearanceRow,
                        Theme.isCurrentThemeDay() ? colors.getSecond() : colors.getFirst(),
                        Theme.isCurrentThemeDay() ? colors.getFirst() : colors.getSecond(),
                        R.drawable.settings_palette_filled_solar,
                        getString(R.string.AP_Header_Appearance),
                        getString(R.string.CGP_Appearance_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Appearance)
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        chatsRow, IconBackgroundColors.ORANGE.top, IconBackgroundColors.ORANGE.bottom,
                        R.drawable.settings_chats_filled_solar,
                        getString(R.string.FilterChats),
                        getString(R.string.CGP_Chats_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Chats)
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        cameraRow,
                        0xFFE54C7F, 0xFFA33156,
                        R.drawable.settings_camera_filled_solar,
                        getString(R.string.CP_Category_Camera),
                        getString(R.string.CGP_Camera_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Camera)
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        experimentalRow,
                        IconBackgroundColors.PURPLE.top, IconBackgroundColors.PURPLE.bottom,
                        R.drawable.settings_tube_filled_solar,
                        getString(R.string.EP_Category_Experimental) + " // W.I.P",
                        getString(R.string.CGP_Experimental_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Experimental)
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        privacyRow,
                        IconBackgroundColors.CYAN.top, IconBackgroundColors.CYAN.bottom,
                        R.drawable.settings_privacy_solar_filled,
                        getString(R.string.SettingsPrivacySecurity),
                        getString(R.string.CGP_Privacy_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Privacy)
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        aboutRow,
                        0xFFE54C7F, 0xFFA33156,
                        R.drawable.settings_info_filled_solar,
                        getString(R.string.CGP_Header_About),
                        getString(R.string.CGP_Header_About_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_About)
        );
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.SP_Header_Privacy)));
        items.add(SettingsActivity.SettingCell.Factory.of(GHOST_SETTINGS,
                IconBackgroundColors.PURPLE.top, IconBackgroundColors.PURPLE.bottom,
                R.drawable.settings_privacy_solar_filled, getString(R.string.CG_GhostMode))
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Ghost));
        items.add(SettingsActivity.SettingCell.Factory.of(DELETED_SETTINGS,
                IconBackgroundColors.BLUE_DEEP.top, IconBackgroundColors.BLUE_DEEP.bottom,
                R.drawable.msg_delete, getString(R.string.CG_DeletedMessagesSettings))
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Deleted));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.DP_Support)));
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        supportRow,
                        0xFFB659FF, 0xFF617CFF,
                        R.drawable.settings_support_filled_solar,
                        getString(R.string.DP_SupportOptions)
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Support_Force)
        );
        if (!getConnectionsManager().isTestBackend()) {
            items.add(
                    SettingsActivity.SettingCell.Factory.of(
                            alternativeSupportRow,
                            0xFFF6538A, 0xFF581668,
                            R.drawable.settings_stars,
                            getString(R.string.AS_Header)
                    )
                    .slug(DeeplinkHelper.DeepLinksRepo.CG_Alternative_Support)
            );
        }
        if (CherrygramFirebaseConfig.INSTANCE.getShowProxyInSettings() && CGChatMenuInjector.INSTANCE.showProxyButton()) {
            items.add(UItem.asShadow(null));
            items.add(
                    SettingsActivity.SettingCell.Factory.of(
                            proxyRow,
                            IconBackgroundColors.BLUE_DEEP.top, IconBackgroundColors.BLUE_DEEP.bottom,
                            R.drawable.settings_language,
                            getString(R.string.Proxy)
                    )
            );
        }
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == generalRow) {
            CherrygramPreferencesNavigator.INSTANCE.createGeneral(this);
        } else if (item.id == appearanceRow) {
            CherrygramPreferencesNavigator.INSTANCE.createAppearance(this);
        } else if (item.id == chatsRow) {
            CherrygramPreferencesNavigator.INSTANCE.createChats(this);
        } else if (item.id == cameraRow) {
            CherrygramPreferencesNavigator.INSTANCE.createCamera(this);
        } else if (item.id == experimentalRow) {
            CherrygramPreferencesNavigator.INSTANCE.createExperimental(this);
        } else if (item.id == GHOST_SETTINGS) {
            CherrygramPreferencesNavigator.INSTANCE.createGhost(this);
        } else if (item.id == DELETED_SETTINGS) {
            CherrygramPreferencesNavigator.INSTANCE.createDeleted(this);
        } else if (item.id == privacyRow) {
            CherrygramPreferencesNavigator.INSTANCE.createPrivacy(this);
        } else if (item.id == aboutRow) {
            CherrygramPreferencesNavigator.INSTANCE.createAbout(this);
        } else if (item.id == supportRow) {
            CherrygramPreferencesNavigator.INSTANCE.createDonate(this);
        } else if (item.id == proxyRow) {
            Browser.openUrl(getContext(), CherrygramFirebaseConfig.INSTANCE.getProxyURL());
        } else if (item.id == alternativeSupportRow) {
            CherrygramPreferencesNavigator.INSTANCE.createAlternativeSupport(this);
        }
    }

}