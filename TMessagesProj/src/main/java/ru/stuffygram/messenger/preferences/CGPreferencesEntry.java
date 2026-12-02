/**
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 */

package ru.stuffygram.messenger.preferences;

import static org.telegram.messenger.LocaleController.getString;

import static ru.stuffygram.messenger.preferences.helpers.SettingsHelper.applyNewSpan;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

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

import ru.stuffygram.messenger.chats.CGChatMenuInjector;
import ru.stuffygram.messenger.core.configs.CherrygramFirebaseConfig;
import ru.stuffygram.messenger.core.firebase.crashlytics.Crashlytics;
import ru.stuffygram.messenger.core.firebase.FirebaseAnalyticsHelper;
import ru.stuffygram.messenger.core.helpers.AppRestartHelper;
import ru.stuffygram.messenger.core.helpers.CGResourcesHelper;
import ru.stuffygram.messenger.core.helpers.DeeplinkHelper;
import ru.stuffygram.messenger.core.configs.backup.BackupHelper;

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

    private final int ghostRow = 11;
    private final int transcriptionRow = 12;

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

    private View createStuffySettingsHeader(Context context) {
        FrameLayout outer = new FrameLayout(context);
        outer.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(6), AndroidUtilities.dp(16), AndroidUtilities.dp(6));

        FrameLayout card = new FrameLayout(context);
        GradientDrawable cardBackground = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[] { 0xFF303036, 0xFF17171B, 0xFF0B0B0D }
        );
        cardBackground.setCornerRadius(AndroidUtilities.dp(24));
        cardBackground.setStroke(AndroidUtilities.dp(1), 0x38E2E1E8);
        card.setBackground(cardBackground);
        card.setClipToOutline(true);
        outer.addView(card, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        GradientDrawable halo = new GradientDrawable();
        halo.setShape(GradientDrawable.OVAL);
        halo.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        halo.setGradientRadius(AndroidUtilities.dp(68));
        halo.setColors(new int[] { 0x36E2E1E8, 0x00E2E1E8 });
        FrameLayout.LayoutParams haloParams = new FrameLayout.LayoutParams(AndroidUtilities.dp(136), AndroidUtilities.dp(136), Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        haloParams.rightMargin = AndroidUtilities.dp(6);
        View haloView = new View(context);
        haloView.setBackground(halo);
        card.addView(haloView, haloParams);

        ImageView logo = new ImageView(context);
        logo.setImageResource(R.drawable.glass_paper_plane_launcher);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable logoBackground = new GradientDrawable();
        logoBackground.setColor(0xFF060607);
        logoBackground.setCornerRadius(AndroidUtilities.dp(20));
        logoBackground.setStroke(AndroidUtilities.dp(1), 0x66E2E1E8);
        logo.setBackground(logoBackground);
        logo.setClipToOutline(true);
        logo.setElevation(AndroidUtilities.dp(8));
        FrameLayout.LayoutParams logoParams = new FrameLayout.LayoutParams(AndroidUtilities.dp(68), AndroidUtilities.dp(68), Gravity.LEFT | Gravity.CENTER_VERTICAL);
        logoParams.leftMargin = AndroidUtilities.dp(16);
        card.addView(logo, logoParams);

        LinearLayout copy = new LinearLayout(context);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout.LayoutParams copyParams = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        copyParams.leftMargin = AndroidUtilities.dp(98);
        copyParams.rightMargin = AndroidUtilities.dp(12);
        card.addView(copy, copyParams);

        TextView eyebrow = new TextView(context);
        eyebrow.setText("STUFFYGRAM · SETTINGS");
        eyebrow.setTextSize(9);
        eyebrow.setLetterSpacing(0.12f);
        eyebrow.setTypeface(AndroidUtilities.bold());
        eyebrow.setTextColor(0xFFBDBCC5);
        copy.addView(eyebrow, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(context);
        title.setText(getString(R.string.CG_AppName));
        title.setTextSize(21);
        title.setTypeface(AndroidUtilities.bold());
        title.setTextColor(0xFFF5F5F7);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = AndroidUtilities.dp(2);
        copy.addView(title, titleParams);

        TextView subtitle = new TextView(context);
        subtitle.setText(getString(R.string.CG_SettingsHeroSubtitle));
        subtitle.setTextSize(11);
        subtitle.setMaxLines(2);
        subtitle.setTextColor(0xFFC2C1C9);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = AndroidUtilities.dp(3);
        copy.addView(subtitle, subtitleParams);

        TextView version = new TextView(context);
        version.setText("v" + CGResourcesHelper.getStuffygramVersion() + "  ·  " + CGResourcesHelper.getBuildType());
        version.setTextSize(9);
        version.setTextColor(0xFF9B9AA4);
        LinearLayout.LayoutParams versionParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        versionParams.topMargin = AndroidUtilities.dp(4);
        copy.addView(version, versionParams);
        return outer;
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
        final int accent = getThemedColor(Theme.key_windowBackgroundWhiteBlueText);
        resetItem.setColors(accent, accent);
        resetItem.setSelectorColor(Theme.multAlpha(accent, .12f));
        otherItem.addSpaceGap();
        otherItem.addSubItem(MENU_COPY_REPORT, R.drawable.bug_solar, getString(R.string.CG_CopyReportDetails));
        otherItem.addColoredGap();
        otherItem.addSubItem(MENU_RESTART, R.drawable.msg_retry_solar, getString(R.string.CG_Restart));

        return super.createView(context);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asCustom(createStuffySettingsHeader(getContext()), 132));
        items.add(UItem.asHeader(getString(R.string.Settings)));
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        generalRow,
                        IconBackgroundColors.BLUE.top, IconBackgroundColors.BLUE.bottom,
                        R.drawable.stuffy_settings_general,
                        getString(R.string.AP_Header_General),
                        getString(R.string.CGP_General_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_General)
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        appearanceRow,
                        IconBackgroundColors.PURPLE.top, IconBackgroundColors.PURPLE.bottom,
                        R.drawable.stuffy_settings_appearance,
                        getString(R.string.AP_Header_Appearance),
                        getString(R.string.CGP_Appearance_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Appearance)
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        chatsRow, IconBackgroundColors.GREEN.top, IconBackgroundColors.GREEN.bottom,
                        R.drawable.stuffy_settings_chats,
                        getString(R.string.FilterChats),
                        getString(R.string.CGP_Chats_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Chats)
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        cameraRow,
                        IconBackgroundColors.CYAN.top, IconBackgroundColors.CYAN.bottom,
                        R.drawable.stuffy_settings_camera,
                        getString(R.string.CP_Category_Camera),
                        getString(R.string.CGP_Camera_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Camera)
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        experimentalRow,
                        IconBackgroundColors.ORANGE_DEEP.top, IconBackgroundColors.ORANGE_DEEP.bottom,
                        R.drawable.stuffy_settings_experimental,
                        getString(R.string.EP_Category_Experimental) + " // W.I.P",
                        getString(R.string.CGP_Experimental_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Experimental)
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        privacyRow,
                        IconBackgroundColors.RED.top, IconBackgroundColors.RED.bottom,
                        R.drawable.stuffy_settings_privacy,
                        getString(R.string.SettingsPrivacySecurity),
                        getString(R.string.CGP_Privacy_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Privacy)
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        aboutRow,
                        IconBackgroundColors.BLUE_DEEP.top, IconBackgroundColors.BLUE_DEEP.bottom,
                        R.drawable.stuffy_settings_about,
                        getString(R.string.CGP_Header_About),
                        getString(R.string.CGP_Header_About_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_About)
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        ghostRow,
                        IconBackgroundColors.GRAY.top, IconBackgroundColors.GRAY.bottom,
                        R.drawable.msg_block,
                        getString(R.string.ST_Ghost),
                        getString(R.string.ST_Ghost_Desc),
                        true
                )
                .slug("st_ghost")
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        transcriptionRow,
                        IconBackgroundColors.CYAN.top, IconBackgroundColors.CYAN.bottom,
                        R.drawable.msg_photo_text_solar,
                        getString(R.string.ST_Transcription),
                        getString(R.string.ST_Transcription_Desc),
                        true
                )
                .slug("st_transcription")
        );
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.DP_Support)));
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        supportRow,
                        IconBackgroundColors.ORANGE.top, IconBackgroundColors.ORANGE.bottom,
                        R.drawable.stuffy_settings_support,
                        getString(R.string.DP_DonateBadge)
                ).slug(DeeplinkHelper.DeepLinksRepo.CG_Support_Force)
        );
        if (!getConnectionsManager().isTestBackend()) {
            items.add(
                    SettingsActivity.SettingCell.Factory.of(
                            alternativeSupportRow,
                            IconBackgroundColors.BLUE_LIGHT.top, IconBackgroundColors.BLUE_LIGHT.bottom,
                            R.drawable.stuffy_settings_stars,
                            getString(R.string.AS_Header)
                    ).slug(DeeplinkHelper.DeepLinksRepo.CG_Alternative_Support)
            );
        }
        if (CherrygramFirebaseConfig.INSTANCE.getShowProxyInSettings() && CGChatMenuInjector.INSTANCE.showProxyButton()) {
            items.add(UItem.asShadow(null));
            items.add(
                    SettingsActivity.SettingCell.Factory.of(
                            proxyRow,
                            IconBackgroundColors.GRAY.top, IconBackgroundColors.GRAY.bottom,
                            R.drawable.stuffy_settings_proxy,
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
        } else if (item.id == privacyRow) {
            CherrygramPreferencesNavigator.INSTANCE.createPrivacy(this);
        } else if (item.id == ghostRow) {
            CherrygramPreferencesNavigator.INSTANCE.createGhost(this);
        } else if (item.id == transcriptionRow) {
            CherrygramPreferencesNavigator.INSTANCE.createTranscription(this);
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