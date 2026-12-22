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

package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.getString;

import static uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper.applyNewSpan;

import android.content.SharedPreferences;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.UserCell;
import org.telegram.ui.Components.IconBackgroundColors;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.SettingsActivity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import uz.unnarsx.cherrygram.chats.helpers.ChatsHelper2;
import uz.unnarsx.cherrygram.core.VibrateUtil;
import uz.unnarsx.cherrygram.core.configs.CherrygramChatsConfig;
import uz.unnarsx.cherrygram.core.firebase.FirebaseAnalyticsHelper;
import uz.unnarsx.cherrygram.core.helpers.DeeplinkHelper;
import uz.unnarsx.cherrygram.helpers.ui.PopupHelper;
import uz.unnarsx.cherrygram.preferences.cells.ChatHeaderPreviewView;
import uz.unnarsx.cherrygram.preferences.cells.ChatInputPreviewView;
import uz.unnarsx.cherrygram.preferences.helpers.AlertDialogSwitchers;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

public class ChatsPreferencesEntry extends BaseCGPreferencesEntry {

    private final int headerSettingsRow = 1;
    private final int centerTitleRow = 2;
    private final int centerTitleAdaptiveWidthRow = 3;
    private final int unreadBadgeRow = 4;
    private final int iOSUnreadBadgeRow = 5;
    private final int chatMenuShortcutsRow = 6;

    private final int customBackgroundInChatsRow = 7;
    private final int snowflakesRow = 8;

    private final int bottomBarSettingsRow = 9;
    private final int iOSMessageInputField = 10;
    private final int sendAsChannelButtonRow = 11;
    private final int oldChannelBottomBarRow = 12;
    private final int hideBottomBarRow = 13;
    private final int recentEmojisStickersRow = 14;

    private final int messagesPreferencesRow = 15;

    private final int customChatRow = 16;

    private final int autoQuoteRow = 17;
    private final int disableSwipeToNextRow = 18;
    private final int disableVibrationRow = 19;
    private final int openLinksInIVRow = 20;

    private final int hideKbdSliderRow = 21;

    private final int voiceMessagesAutoPlayRow = 22;
    private final int multiMicRow = 23;
    private final int recordInStereoRow = 24;
    private final int muteSystemSounds = 25;
    private final int playVideoOnVolumeBtnRow = 26;
    private final int autoPauseVideoRow = 27;
    private final int maxVideoQualityRow = 28;

    private final int videoSeekSliderRow = 29;

    private final int notificationSoundRow = 30;
    private final int vibrateInChatsRow = 31;

    private boolean expandedHeaderSettingsSection = false;
    private boolean expandedBottomBarSettingsSection = false;

    private static final Set<String> HEADER_SECTION_SLUGS = Set.of(
            "centerTitle", "adaptiveWidth", "unreadBadge", "unreadBadgeIOS"
    );

    private static final Set<String> BOTTOM_BAR_SECTION_SLUGS = Set.of(
            "iosInputField", "hideSendAs", "oldChannelBottomBar", "hideBottomBar", "recentsCounter"
    );

    @Override
    protected CharSequence getTitle() {
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("chats_preferences_screen");
        return getString(R.string.FilterChats);
    }

    @Override
    protected String getKey() {
        return DeeplinkHelper.DeepLinksRepo.CG_Chats;
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(getString(R.string.AP_Header_Appearance)));
        items.add(
                SettingsHelper.asExpandableSwitch(
                        headerSettingsRow,
                        R.drawable.msg_photo_settings_solar,
                        getString(R.string.AP_Header),
                        " "
                )
                .setCollapsed(!expandedHeaderSettingsSection)
                .setClickCallback(v -> {
                    expandedHeaderSettingsSection = !expandedHeaderSettingsSection;
                    updateRows(true);
                })
                .hideCheckbox(true)
                .slug("header")
        );
        if (expandedHeaderSettingsSection) {
            items.add(UItem.asShadow(null));
            ChatHeaderPreviewView headerPreviewView = new ChatHeaderPreviewView(getContext(), this, getResourceProvider());
            headerPreviewView.setTitleCentered(CherrygramChatsConfig.INSTANCE.getCenterChatTitle());
            headerPreviewView.updateIOSUnreadBadge();
            items.add(SettingsHelper.asCustomWithBackground(headerPreviewView, 70));
            items.add(UItem.asShadow(null));

            items.add(SettingsHelper.asSwitchCG(centerTitleRow, getString(R.string.AP_CenterTitle))
                    .setChecked(CherrygramChatsConfig.INSTANCE.getCenterChatTitle())
                    .slug("centerTitle")
            );
            if (CherrygramChatsConfig.INSTANCE.getCenterChatTitle()) {
                items.add(SettingsHelper.asSwitchCG(centerTitleAdaptiveWidthRow, getString(R.string.AP_CenterTitle_AdaptiveWidth))
                        .setChecked(CherrygramChatsConfig.INSTANCE.getCenterChatTitle_AdaptiveWidth())
                        .slug("adaptiveWidth")
                );
            }
            items.add(SettingsHelper.asSwitchCG(unreadBadgeRow, getString(R.string.CP_UnreadBadgeOnBackButton), getString(R.string.CP_UnreadBadgeOnBackButton_Desc))
                    .setChecked(CherrygramChatsConfig.INSTANCE.getUnreadBadgeOnBackButton())
                    .slug("unreadBadge")
            );
            if (CherrygramChatsConfig.INSTANCE.getCenterChatTitle() && CherrygramChatsConfig.INSTANCE.getUnreadBadgeOnBackButton()) {
                items.add(SettingsHelper.asSwitchCG(iOSUnreadBadgeRow, getString(R.string.CP_UnreadBadgeOnBackButton_IOS))
                        .setChecked(CherrygramChatsConfig.INSTANCE.getUnreadBadgeOnBackButton_iOS())
                        .slug("unreadBadgeIOS")
                );
            }
        }
        items.add(UItem.asShadow(null));

        items.add(UItem.asButton(chatMenuShortcutsRow, R.drawable.msg_list, getString(R.string.CP_ChatMenuShortcuts))
                .slug("chatMenuShortcuts")
        );
        items.add(SettingsHelper.asSwitchCG(customBackgroundInChatsRow, getString(R.string.CP_CustomWallpapers), getString(R.string.CP_CustomWallpapers_Desc))
                .setChecked(CherrygramChatsConfig.INSTANCE.getCustomWallpapers())
                .slug("customBackground")
        );
        items.add(SettingsHelper.asSwitchCG(snowflakesRow, getString(R.string.CP_Snowflakes_Header))
                .setChecked(CherrygramChatsConfig.INSTANCE.getDrawSnowInChat())
                .slug("snowflakes")
        );
        items.add(UItem.asShadow(null));

        items.add(
                SettingsHelper.asExpandableSwitch(
                        bottomBarSettingsRow,
                        R.drawable.msg_photo_settings_solar,
                        getString(R.string.CP_BottomBar),
                        " "
                )
                .setCollapsed(!expandedBottomBarSettingsSection)
                .setClickCallback(v -> {
                    expandedBottomBarSettingsSection = !expandedBottomBarSettingsSection;
                    updateRows(true);
                })
                .hideCheckbox(true)
                .slug("bottomBar")
        );
        if (expandedBottomBarSettingsSection) {
            items.add(UItem.asShadow(null));
            ChatInputPreviewView inputPreviewView = new ChatInputPreviewView(getContext(), this, getResourceProvider());
            items.add(SettingsHelper.asCustomWithBackground(inputPreviewView, 62));
            items.add(UItem.asShadow(null));
            items.add(SettingsHelper.asSwitchCG(iOSMessageInputField, getString(R.string.CP_iOSMessageInputField), getString(R.string.CP_iOSMessageInputField_Desc))
                    .setChecked(CherrygramChatsConfig.INSTANCE.getIOSMessageInputField())
                    .slug("iosInputField")
            );
            items.add(SettingsHelper.asSwitchCG(sendAsChannelButtonRow, getString(R.string.CP_HideSendAsChannel), getString(R.string.CP_HideSendAsChannelDesc))
                    .setChecked(CherrygramChatsConfig.INSTANCE.getHideSendAsChannel())
                    .slug("hideSendAs")
            );
            items.add(SettingsHelper.asSwitchCG(oldChannelBottomBarRow, getString(R.string.CP_OldChannelBottomBar), getString(R.string.CP_OldChannelBottomBar_Desc))
                    .setChecked(CherrygramChatsConfig.INSTANCE.getOldChannelBottomBar())
                    .slug("oldChannelBottomBar")
            );
            items.add(SettingsHelper.asSwitchCG(hideBottomBarRow, getString(R.string.CP_HideMuteUnmuteButton))
                    .setChecked(CherrygramChatsConfig.INSTANCE.getHideMuteUnmuteButton())
                    .slug("hideBottomBar")
            );
            items.add(UItem.asButton(recentEmojisStickersRow, 0, getString(R.string.CP_Slider_RecentEmojisAndStickers))
                    .slug("recentsCounter")
            );
        }
        items.add(UItem.asShadow(null));

        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        messagesPreferencesRow, IconBackgroundColors.ORANGE.top, IconBackgroundColors.ORANGE.bottom,
                        R.drawable.settings_messages_filled_solar,
                        getString(R.string.MessagesSettings),
                        getString(R.string.CGP_Messages_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Messages)
        );
        items.add(UItem.asShadow(null));

        items.add(SettingsHelper.asSwitchCG(customChatRow, getString(R.string.EP_CustomChat), getString(R.string.EP_CustomChat_Desc))
                .setChecked(CherrygramChatsConfig.INSTANCE.getCustomChatForSavedMessages())
                .slug("customSaved")
        );
        if (CherrygramChatsConfig.INSTANCE.getCustomChatForSavedMessages()) {
            items.add(SettingsHelper.asCustomWithBackground(createUserCell()));
        }
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.ActionsChartTitle)));
        items.add(SettingsHelper.asSwitchCG(autoQuoteRow, getString(R.string.CP_AutoQuoteReplies), getString(R.string.CP_AutoQuoteReplies_Desc))
                .setChecked(CherrygramChatsConfig.INSTANCE.getAutoQuoteReplies())
                .slug("quoteReplies")
        );
        items.add(SettingsHelper.asSwitchCG(disableSwipeToNextRow, getString(R.string.CP_DisableSwipeToNext), getString(R.string.CP_DisableSwipeToNext_Desc))
                .setChecked(CherrygramChatsConfig.INSTANCE.getDisableSwipeToNext())
                .slug("swipeToNext")
        );
        items.add(SettingsHelper.asSwitchCG(disableVibrationRow, getString(R.string.CP_DisableVibration))
                .setChecked(CherrygramChatsConfig.INSTANCE.getDisableVibration())
                .slug("vibration")
        );
        items.add(SettingsHelper.asSwitchCG(openLinksInIVRow, getString(R.string.CP_OpenLinksInIV))
                .setChecked(CherrygramChatsConfig.INSTANCE.getOpenLinksInIV())
                .slug("linksInIV")
        );
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.CP_HideKbdOnScroll)));
        items.add(
                UItem.asIntSlideView(
                        1,
                        0,
                        CherrygramChatsConfig.INSTANCE.getHideKeyboardOnScrollIntensity(),
                        10,
                        val -> val == 0 ? getString(R.string.VibrationDisabled) : String.valueOf(val),
                        CherrygramChatsConfig.INSTANCE::setHideKeyboardOnScrollIntensity
                )
                .slug("hideKeyboard")
        );
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.CP_Header_Record)));
        items.add(SettingsHelper.asSwitchCG(multiMicRow, getString(R.string.CP_RecordMultiMic), getString(R.string.CP_RecordMultiMic_Desc))
                .setChecked(CherrygramChatsConfig.INSTANCE.getRecordMultiMic())
                .slug("multiMic")
        );
        if (CherrygramChatsConfig.INSTANCE.getRecordMultiMic()) {
            items.add(SettingsHelper.asSwitchCG(recordInStereoRow, getString(R.string.CP_RecordInStereo), AndroidUtilities.replaceTags(getString(R.string.CP_RecordInStereo_Desc)))
                    .setChecked(CherrygramChatsConfig.INSTANCE.getRecordInStereo())
                    .slug("recordInStereo")
            );
        }
        items.add(SettingsHelper.asSwitchCG(muteSystemSounds, getString(R.string.CP_MuteSystemSounds), getString(R.string.CP_MuteSystemSounds_Desc))
                .setChecked(CherrygramChatsConfig.INSTANCE.getMuteSystemSounds())
                .slug("muteSystemSounds")
        );
        items.add(SettingsHelper.asSwitchCG(voiceMessagesAutoPlayRow, getString(R.string.CP_VoiceMessagesAutoPlay))
                .setChecked(CherrygramChatsConfig.INSTANCE.getVoiceMessagesAutoPlay())
                .slug("voiceAutoPlay")
        );
        items.add(UItem.asShadow(null));

        items.add(SettingsHelper.asSwitchCG(playVideoOnVolumeBtnRow, getString(R.string.CP_PlayVideo), getString(R.string.CP_PlayVideo_Desc))
                .setChecked(CherrygramChatsConfig.INSTANCE.getPlayVideoOnVolume())
                .slug("playVideoOnVolumeClick")
        );
        items.add(SettingsHelper.asSwitchCG(autoPauseVideoRow, getString(R.string.CP_AutoPauseVideo), getString(R.string.CP_AutoPauseVideo_Desc))
                .setChecked(CherrygramChatsConfig.INSTANCE.getAutoPauseVideo())
                .slug("videoAutoPause")
        );
        items.add(SettingsHelper.asSwitchCG(maxVideoQualityRow, applyNewSpan(getString(R.string.CP_MaxVideoQuality)), getString(R.string.CP_MaxVideoQuality_Desc))
                .setChecked(CherrygramChatsConfig.INSTANCE.getMaxVideoQuality())
                .slug("maxVideoQuality")
        );
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.CP_VideoSeekDuration)));
        items.add(
                UItem.asIntSlideView(
                        1,
                        0,
                        CherrygramChatsConfig.INSTANCE.getVideoSeekDuration(),
                        25,
                        val -> val == 0 ? getString(R.string.VibrationDisabled) : String.valueOf(val),
                        CherrygramChatsConfig.INSTANCE::setVideoSeekDuration
                )
                .slug("doubleTapToSeek")
        );
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.SettingsNotifications)));
        items.add(UItem.asButton(notificationSoundRow, getString(R.string.NotificationsSound), getNotificationSoundValue())
                .slug("notificationSound")
        );
        items.add(UItem.asButton(vibrateInChatsRow, getString(R.string.CP_VibrateInChats), getVibrationValue())
                .slug("inChatVibration")
        );
        items.add(UItem.asShadow(getString(R.string.CP_VibrateInChats_Desc)));
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == headerSettingsRow) {
            expandedHeaderSettingsSection = !expandedHeaderSettingsSection;
            item.collapsed = !item.collapsed;

            updateRows(true);
        } else if (item.id == centerTitleRow) {
            CherrygramChatsConfig.INSTANCE.setCenterChatTitle(!CherrygramChatsConfig.INSTANCE.getCenterChatTitle());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getCenterChatTitle());

            updateRows(true);
        } else if (item.id == centerTitleAdaptiveWidthRow) {
            CherrygramChatsConfig.INSTANCE.setCenterChatTitle_AdaptiveWidth(!CherrygramChatsConfig.INSTANCE.getCenterChatTitle_AdaptiveWidth());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getCenterChatTitle_AdaptiveWidth());

            updateRows(true);
        } else if (item.id == unreadBadgeRow) {
            CherrygramChatsConfig.INSTANCE.setUnreadBadgeOnBackButton(!CherrygramChatsConfig.INSTANCE.getUnreadBadgeOnBackButton());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getUnreadBadgeOnBackButton());

            updateRows(true);
        } else if (item.id == iOSUnreadBadgeRow) {
            CherrygramChatsConfig.INSTANCE.setUnreadBadgeOnBackButton_iOS(!CherrygramChatsConfig.INSTANCE.getUnreadBadgeOnBackButton_iOS());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getUnreadBadgeOnBackButton_iOS());

            updateRows(true);
        } else if (item.id == chatMenuShortcutsRow) {
            showChatMenuItemsConfigurator(this);
        } else if (item.id == customBackgroundInChatsRow) {
            CherrygramChatsConfig.INSTANCE.setCustomWallpapers(!CherrygramChatsConfig.INSTANCE.getCustomWallpapers());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getCustomWallpapers());
        } else if (item.id == snowflakesRow) {
            CherrygramChatsConfig.INSTANCE.setDrawSnowInChat(!CherrygramChatsConfig.INSTANCE.getDrawSnowInChat());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getDrawSnowInChat());

            getParentLayout().rebuildAllFragmentViews(false, false);
        } else if (item.id == bottomBarSettingsRow) {
            expandedBottomBarSettingsSection = !expandedBottomBarSettingsSection;
            item.collapsed = !item.collapsed;

            updateRows(true);
        } else if (item.id == iOSMessageInputField) {
            CherrygramChatsConfig.INSTANCE.setIOSMessageInputField(!CherrygramChatsConfig.INSTANCE.getIOSMessageInputField());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getIOSMessageInputField());

            updateRows(true);
//            showRestartBulletin();
        } else if (item.id == sendAsChannelButtonRow) {
            CherrygramChatsConfig.INSTANCE.setHideSendAsChannel(!CherrygramChatsConfig.INSTANCE.getHideSendAsChannel());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getHideSendAsChannel());

            updateRows(true);
        } else if (item.id == oldChannelBottomBarRow) {
            CherrygramChatsConfig.INSTANCE.setOldChannelBottomBar(!CherrygramChatsConfig.INSTANCE.getOldChannelBottomBar());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getOldChannelBottomBar());
        } else if (item.id == hideBottomBarRow) {
            CherrygramChatsConfig.INSTANCE.setHideMuteUnmuteButton(!CherrygramChatsConfig.INSTANCE.getHideMuteUnmuteButton());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getHideMuteUnmuteButton());
        } else if (item.id == recentEmojisStickersRow) {
            AlertDialogSwitchers.showRecentEmojisAndStickers(this);
        } else if (item.id == messagesPreferencesRow) {
            CherrygramPreferencesNavigator.INSTANCE.createMessages(this);
        } else if (item.id == customChatRow) {
            CherrygramChatsConfig.INSTANCE.setCustomChatForSavedMessages(!CherrygramChatsConfig.INSTANCE.getCustomChatForSavedMessages());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getCustomChatForSavedMessages());

            updateRows(true);
        } else if (item.id == autoQuoteRow) {
            CherrygramChatsConfig.INSTANCE.setAutoQuoteReplies(!CherrygramChatsConfig.INSTANCE.getAutoQuoteReplies());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getAutoQuoteReplies());
        } else if (item.id == disableSwipeToNextRow) {
            CherrygramChatsConfig.INSTANCE.setDisableSwipeToNext(!CherrygramChatsConfig.INSTANCE.getDisableSwipeToNext());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getDisableSwipeToNext());
        } else if (item.id == disableVibrationRow) {
            CherrygramChatsConfig.INSTANCE.setDisableVibration(!CherrygramChatsConfig.INSTANCE.getDisableVibration());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getDisableVibration());

            showRestartBulletin();
        } else if (item.id == openLinksInIVRow) {
            CherrygramChatsConfig.INSTANCE.setOpenLinksInIV(!CherrygramChatsConfig.INSTANCE.getOpenLinksInIV());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getOpenLinksInIV());
        } else if (item.id == voiceMessagesAutoPlayRow) {
            CherrygramChatsConfig.INSTANCE.setVoiceMessagesAutoPlay(!CherrygramChatsConfig.INSTANCE.getVoiceMessagesAutoPlay());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getVoiceMessagesAutoPlay());
        } else if (item.id == multiMicRow) {
            CherrygramChatsConfig.INSTANCE.setRecordMultiMic(!CherrygramChatsConfig.INSTANCE.getRecordMultiMic());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getRecordMultiMic());

            updateRows(true);
            showRestartBulletin();
        } else if (item.id == recordInStereoRow) {
            CherrygramChatsConfig.INSTANCE.setRecordInStereo(!CherrygramChatsConfig.INSTANCE.getRecordInStereo());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getRecordInStereo());

            showRestartBulletin();
        } else if (item.id == muteSystemSounds) {
            CherrygramChatsConfig.INSTANCE.setMuteSystemSounds(!CherrygramChatsConfig.INSTANCE.getMuteSystemSounds());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getMuteSystemSounds());
        } else if (item.id == playVideoOnVolumeBtnRow) {
            CherrygramChatsConfig.INSTANCE.setPlayVideoOnVolume(!CherrygramChatsConfig.INSTANCE.getPlayVideoOnVolume());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getPlayVideoOnVolume());
        } else if (item.id == autoPauseVideoRow) {
            CherrygramChatsConfig.INSTANCE.setAutoPauseVideo(!CherrygramChatsConfig.INSTANCE.getAutoPauseVideo());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getAutoPauseVideo());
        } else if (item.id == maxVideoQualityRow) {
            CherrygramChatsConfig.INSTANCE.setMaxVideoQuality(!CherrygramChatsConfig.INSTANCE.getMaxVideoQuality());
            SettingsHelper.updateCheckState(view, CherrygramChatsConfig.INSTANCE.getMaxVideoQuality());
        } else if (item.id == notificationSoundRow) {
            showNotificationSoundSelector(() -> {
                SettingsHelper.updateButtonValue(view, getNotificationSoundValue());

                int tone = (CherrygramChatsConfig.INSTANCE.getNotificationSound() == CherrygramChatsConfig.NOTIF_SOUND_DEFAULT) ? R.raw.sound_in : R.raw.sound_in_ios;
                try {
                    MediaPlayer mp = MediaPlayer.create(getContext(), tone);
                    mp.start();
                } catch (Exception ignored) {}

                showRestartBulletin();
            });
        } else if (item.id == vibrateInChatsRow) {
            showVibrationSelector(() -> {
                try {
                    switch (CherrygramChatsConfig.INSTANCE.getVibrateInChats()) {
                        case CherrygramChatsConfig.VIBRATION_CLICK ->
                                VibrateUtil.INSTANCE.makeClickVibration();
                        case CherrygramChatsConfig.VIBRATION_WAVE_FORM ->
                                VibrateUtil.INSTANCE.makeWaveVibration();
                        case CherrygramChatsConfig.VIBRATION_KEYBOARD_TAP ->
                                VibrateUtil.INSTANCE.vibrate(HapticFeedbackConstants.KEYBOARD_TAP);
                        case CherrygramChatsConfig.VIBRATION_LONG ->
                                VibrateUtil.INSTANCE.vibrate();
                    }
                } catch (Exception ignored) { }

                SettingsHelper.updateButtonValue(view, getVibrationValue());
            });
        }
    }

    @Override
    public void scrollToRow(String slug, Runnable unknown) {
        boolean needsExpand = false;
        if (HEADER_SECTION_SLUGS.contains(slug) && !expandedHeaderSettingsSection) {
            expandedHeaderSettingsSection = true;
            needsExpand = true;
        }
        if (BOTTOM_BAR_SECTION_SLUGS.contains(slug) && !expandedBottomBarSettingsSection) {
            expandedBottomBarSettingsSection = true;
            needsExpand = true;
        }
        if (needsExpand) {
            updateRows(true);
        }
        super.scrollToRow(slug, unknown);
    }

    private UserCell createUserCell() {
        UserCell userCell = new UserCell(getContext(), 14, 0, false, true, getResourceProvider(), false, false);

        userCell.addButton.setText(getString(R.string.Edit));
        userCell.addButton.setOnClickListener(view1 -> {
            if (getUserConfig().getCurrentUser() == null) {
                return;
            }
            Bundle args = new Bundle();
            args.putBoolean("onlySelect", true);
            args.putBoolean("cgPrefs", true);
            args.putBoolean("allowGlobalSearch", false);
            args.putInt("dialogsType", DialogsActivity.DIALOGS_TYPE_FORWARD);
            args.putBoolean("resetDelegate", false);
            args.putBoolean("closeFragment", true);
            DialogsActivity fragment = new DialogsActivity(args);
            fragment.setDelegate((fragment1, dids, message, param, notify, scheduleDate, scheduleRepeatPeriod, topicsFragment) -> {
                long did = dids.get(0).dialogId;

                String selectedChatId = String.valueOf(did);

                SharedPreferences.Editor editor = MessagesController.getMainSettings(currentAccount).edit();
                editor.putString("CP_CustomChatIDSM", selectedChatId).apply();

                fragment.finishFragment(true);

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    View avatar = userCell.avatarImageView;

                    int[] loc = new int[2];
                    avatar.getLocationOnScreen(loc);

                    float cx = loc[0] + avatar.getWidth() / 2f;
                    float cy = loc[1] + avatar.getHeight() / 2f;

                    LaunchActivity.makeRipple(cx, cy, 5f);
                }

                updateRows(false);
                return true;
            });
            presentFragment(fragment);
        });

        long chatId = ChatsHelper2.INSTANCE.getCustomChatID();

        TLRPC.Chat chat = MessagesController.getInstance(currentAccount).getChat(-chatId);
        TLRPC.User user = MessagesController.getInstance(currentAccount).getUser(chatId);

        StringBuilder status = new StringBuilder();
        status.append(getString(R.string.EP_CustomChat_Selected_Title));
        status.append(' ');
        status.append("\"");
        status.append(getString(R.string.SavedMessages));
        status.append("\".");

        if (chatId == getUserConfig().clientUserId) {
            userCell.setData("saved_cg", getString(R.string.SavedMessages), "", 0);
        } else if (chat != null) {
            userCell.setData(chat, chat.title, status, 0);
        } else {
            userCell.setData(user, UserObject.getUserName(user), status, 0);
        }

        return userCell;
    }

    public static void showChatMenuItemsConfigurator(BaseFragment fragment) {
        List<MenuItemConfig> menuItems = Arrays.asList(
                new MenuItemConfig(
                        getString(R.string.CG_JumpToBeginning),
                        R.drawable.ic_upward,
                        CherrygramChatsConfig.INSTANCE::getShortcut_JumpToBegin,
                        () -> CherrygramChatsConfig.INSTANCE.setShortcut_JumpToBegin(!CherrygramChatsConfig.INSTANCE.getShortcut_JumpToBegin()),
                        false,
                        false
                ),
                new MenuItemConfig(
                        getString(R.string.CG_DeleteAllFromSelf),
                        R.drawable.msg_delete,
                        CherrygramChatsConfig.INSTANCE::getShortcut_DeleteAll,
                        () -> CherrygramChatsConfig.INSTANCE.setShortcut_DeleteAll(!CherrygramChatsConfig.INSTANCE.getShortcut_DeleteAll()),
                        false,
                        false
                ),
                new MenuItemConfig(
                        getString(R.string.SavedMessages),
                        R.drawable.msg_saved,
                        CherrygramChatsConfig.INSTANCE::getShortcut_SavedMessages,
                        () -> CherrygramChatsConfig.INSTANCE.setShortcut_SavedMessages(!CherrygramChatsConfig.INSTANCE.getShortcut_SavedMessages()),
                        false,
                        false
                ),
                new MenuItemConfig(
                        "Telegram Browser",
                        R.drawable.msg_language,
                        CherrygramChatsConfig.INSTANCE::getShortcut_Browser,
                        () -> CherrygramChatsConfig.INSTANCE.setShortcut_Browser(!CherrygramChatsConfig.INSTANCE.getShortcut_Browser()),
                        true,
                        false
                ),
                new MenuItemConfig(
                        getString(R.string.CP_AdminActions),
                        R.drawable.msg_admins,
                        () -> false,
                        () -> showChatAdminItemsConfigurator(fragment),
                        false,
                        true
                )
        );

        handleMenuAlert(getString(R.string.CP_ChatMenuShortcuts), menuItems, fragment);
    }

    private static void showChatAdminItemsConfigurator(BaseFragment fragment) {
        List<MenuItemConfig> menuItems = Arrays.asList(
                new MenuItemConfig(
                        getString(R.string.Reactions),
                        R.drawable.msg_reactions2,
                        CherrygramChatsConfig.INSTANCE::getAdmins_Reactions,
                        () -> CherrygramChatsConfig.INSTANCE.setAdmins_Reactions(!CherrygramChatsConfig.INSTANCE.getAdmins_Reactions()),
                        false,
                        false
                ),
                new MenuItemConfig(
                        getString(R.string.ChannelPermissions),
                        R.drawable.msg_permissions,
                        CherrygramChatsConfig.INSTANCE::getAdmins_Permissions,
                        () -> CherrygramChatsConfig.INSTANCE.setAdmins_Permissions(!CherrygramChatsConfig.INSTANCE.getAdmins_Permissions()),
                        false,
                        false
                ),
                new MenuItemConfig(
                        getString(R.string.ChannelAdministrators),
                        R.drawable.msg_admins,
                        CherrygramChatsConfig.INSTANCE::getAdmins_Administrators,
                        () -> CherrygramChatsConfig.INSTANCE.setAdmins_Administrators(!CherrygramChatsConfig.INSTANCE.getAdmins_Administrators()),
                        false,
                        false
                ),
                new MenuItemConfig(
                        getString(R.string.ChannelMembers),
                        R.drawable.msg_groups,
                        CherrygramChatsConfig.INSTANCE::getAdmins_Members,
                        () -> CherrygramChatsConfig.INSTANCE.setAdmins_Members(!CherrygramChatsConfig.INSTANCE.getAdmins_Members()),
                        false,
                        false
                ),
                new MenuItemConfig(
                        getString(R.string.StatisticsAndBoosts),
                        R.drawable.msg_stats,
                        CherrygramChatsConfig.INSTANCE::getAdmins_Statistics,
                        () -> CherrygramChatsConfig.INSTANCE.setAdmins_Statistics(!CherrygramChatsConfig.INSTANCE.getAdmins_Statistics()),
                        false,
                        false
                ),
                new MenuItemConfig(
                        getString(R.string.EventLog),
                        R.drawable.msg_log,
                        CherrygramChatsConfig.INSTANCE::getAdmins_RecentActions,
                        () -> CherrygramChatsConfig.INSTANCE.setAdmins_RecentActions(!CherrygramChatsConfig.INSTANCE.getAdmins_RecentActions()),
                        false,
                        false
                )
        );

        handleMenuAlert(getString(R.string.CP_AdminActions), menuItems, fragment);
    }

    private String getNotificationSoundValue() {
        return switch (CherrygramChatsConfig.INSTANCE.getNotificationSound()) {
            case CherrygramChatsConfig.NOTIF_SOUND_DEFAULT -> getString(R.string.Default);
            case CherrygramChatsConfig.NOTIF_SOUND_IOS -> "iOS";
            default -> getString(R.string.PopupDisabled);
        };
    }

    private void showNotificationSoundSelector(Runnable runnable) {
        ArrayList<String> configStringKeys = new ArrayList<>();
        ArrayList<Integer> configValues = new ArrayList<>();

        configStringKeys.add(getString(R.string.PopupDisabled));
        configValues.add(CherrygramChatsConfig.NOTIF_SOUND_DISABLE);

        configStringKeys.add(getString(R.string.Default));
        configValues.add(CherrygramChatsConfig.NOTIF_SOUND_DEFAULT);

        configStringKeys.add("iOS");
        configValues.add(CherrygramChatsConfig.NOTIF_SOUND_IOS);

        PopupHelper.show(configStringKeys, getString(R.string.NotificationsSound), configValues.indexOf(CherrygramChatsConfig.INSTANCE.getNotificationSound()), getContext(), i -> {
            CherrygramChatsConfig.INSTANCE.setNotificationSound(configValues.get(i));
            if (runnable != null) runnable.run();
        });
    }

    private String getVibrationValue() {
        return switch (CherrygramChatsConfig.INSTANCE.getVibrateInChats()) {
            case CherrygramChatsConfig.VIBRATION_CLICK -> "1";
            case CherrygramChatsConfig.VIBRATION_WAVE_FORM -> "2";
            case CherrygramChatsConfig.VIBRATION_KEYBOARD_TAP -> "3";
            case CherrygramChatsConfig.VIBRATION_LONG -> "4";
            default -> getString(R.string.AutoLockDisabled);
        };
    }

    private void showVibrationSelector(Runnable runnable) {
        ArrayList<String> configStringKeys = new ArrayList<>();
        ArrayList<Integer> configValues = new ArrayList<>();

        configStringKeys.add(getString(R.string.AutoLockDisabled));
        configValues.add(CherrygramChatsConfig.VIBRATION_DISABLE);

        configStringKeys.add("1");
        configValues.add(CherrygramChatsConfig.VIBRATION_CLICK);

        configStringKeys.add("2");
        configValues.add(CherrygramChatsConfig.VIBRATION_WAVE_FORM);

        configStringKeys.add("3");
        configValues.add(CherrygramChatsConfig.VIBRATION_KEYBOARD_TAP);

        configStringKeys.add("4");
        configValues.add(CherrygramChatsConfig.VIBRATION_LONG);

        PopupHelper.show(configStringKeys, getString(R.string.CP_VibrateInChats), configValues.indexOf(CherrygramChatsConfig.INSTANCE.getVibrateInChats()), getContext(), i -> {
            CherrygramChatsConfig.INSTANCE.setVibrateInChats(configValues.get(i));
            if (runnable != null) runnable.run();
        });
    }

    private static void handleMenuAlert(String title, List<MenuItemConfig> items, BaseFragment fragment) {
        ArrayList<CharSequence> prefTitle = new ArrayList<>();
        ArrayList<Integer> prefIcon = new ArrayList<>();
        ArrayList<Boolean> prefCheck = new ArrayList<>();
        ArrayList<Boolean> prefCheckInvisible = new ArrayList<>();
        ArrayList<Boolean> prefDivider = new ArrayList<>();
        ArrayList<Runnable> clickListener = new ArrayList<>();

        for (MenuItemConfig item : items) {
            prefTitle.add(item.title);
            prefIcon.add(item.iconRes);
            prefCheck.add(item.isChecked.get());
            prefCheckInvisible.add(item.isCheckInvisible);
            prefDivider.add(item.divider);
            clickListener.add(item.toggle);
        }

        PopupHelper.showSwitchAlert(
                title,
                fragment,
                prefTitle,
                prefIcon,
                prefCheck,
                prefCheckInvisible,
                null,
                prefDivider,
                clickListener,
                null
        );
    }

    public static class MenuItemConfig {
        String title;
        int iconRes;
        Supplier<Boolean> isChecked;
        Runnable toggle;
        boolean divider;
        boolean isCheckInvisible;

        MenuItemConfig(String title, int iconRes, Supplier<Boolean> isChecked, Runnable toggle, boolean divider, boolean isCheckInvisible) {
            this.title = title;
            this.iconRes = iconRes;
            this.isChecked = isChecked;
            this.toggle = toggle;
            this.divider = divider;
            this.isCheckInvisible = isCheckInvisible;
        }
    }

}
