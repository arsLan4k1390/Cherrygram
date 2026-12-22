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

import static uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper.applyProSpan;

import android.view.View;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.IconBackgroundColors;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.SettingsActivity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;
import uz.unnarsx.cherrygram.core.firebase.FirebaseAnalyticsHelper;
import uz.unnarsx.cherrygram.core.helpers.DeeplinkHelper;
import uz.unnarsx.cherrygram.helpers.ui.PopupHelper;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

public class MessagesPreferencesEntry extends BaseCGPreferencesEntry {

    private final int messageMenuRow = 1;
    private final int messageBubblesRow = 2;
    private final int directShareRow = 3;
    private final int wideMessagesLayout = 4;
    private final int hideTimeOnStickersRow = 5;

    private final int geminiSettingsRow = 6;
    private final int voiceTranscriptionRow = 7;

    private final int messageFilterRow = 8;
    private final int leftBottomBtnRow = 9;
    private final int doubleTapRow = 10;
    private final int slideActionRow = 11;
    private final int deleteForAllRow = 12;

    private final int reactionsOverlayRow = 13;
    private final int reactionAnimationRow = 14;
    private final int tapsOnPremiumStickersRow = 15;
    private final int premiumStickersAutoplayRow = 16;

    @Override
    protected CharSequence getTitle() {
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("messages_preferences_screen");
        return getString(R.string.MessagesSettings);
    }

    @Override
    protected String getKey() {
        return DeeplinkHelper.DeepLinksRepo.CG_Messages;
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(getString(R.string.AP_Header_Appearance)));
        items.add(UItem.asButton(messageMenuRow, R.drawable.msg_list, getString(R.string.CP_MessageMenu))
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Message_Menu)
        );
        items.add(UItem.asButton(messageBubblesRow, R.drawable.msg_msgbubble, SettingsHelper.applyNewSpan(getString(R.string.CP_MessageBubbles)))
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Message_Bubbles)
        );
        items.add(UItem.asButton(directShareRow, R.drawable.msg_share, getString(R.string.DirectShare))
                .slug("directShare")
        );
        items.add(
                SettingsHelper.asSwitchCG(
                        wideMessagesLayout,
                        getString(R.string.CP_WideMessagesLayout),
                        getString(R.string.CP_WideMessagesLayout_Desc)
                )
                .setChecked(CherrygramMessagesConfig.INSTANCE.getWideMessagesLayout())
                .slug("wideLayout")
        );
        items.add(SettingsHelper.asSwitchCG(hideTimeOnStickersRow, getString(R.string.CP_TimeOnStick))
                .setChecked(CherrygramMessagesConfig.INSTANCE.getHideStickerTime())
                .slug("hideTimeOnStickers")
        );
        items.add(UItem.asShadow(null));

        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        geminiSettingsRow, 0xFF4796E3, 0xFF9177C7,
                        R.drawable.settings_magic_stick_filled_solar,
                        getString(R.string.CP_GeminiAI_Header)
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Gemini)
        );
        items.add(UItem.asButton(voiceTranscriptionRow, getString(R.string.CP_GeminiAI_VoiceTranscriptionProvider), getTranscriptionProviderValue())
                .slug("vttProvider")
        );
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.ActionsChartTitle)));
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        messageFilterRow, IconBackgroundColors.ORANGE.top, IconBackgroundColors.ORANGE.bottom,
                        R.drawable.settings_message_filrers_filled_solar,
                        applyProSpan(getString(R.string.CP_Message_Filtering), getResourceProvider()),
                        getString(R.string.CGP_MessagesFilter_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Message_Filters)
        );
        items.add(UItem.asButton(leftBottomBtnRow, getString(R.string.CP_LeftBottomButtonAction), getLeftBottomButtonValue())
                .slug("leftButtonAction")
        );
        items.add(UItem.asButton(doubleTapRow, getString(R.string.CP_DoubleTapAction), getDoubleTapActionValue())
                .slug("doubleTapAction")
        );
        items.add(UItem.asButton(slideActionRow, getString(R.string.CG_MsgSlideAction), getSlideActionValue())
                .slug("slideAction")
        );
        items.add(SettingsHelper.asSwitchCG(deleteForAllRow, getString(R.string.CP_DeleteForAll), getString(R.string.CP_DeleteForAll_Desc))
                .setChecked(CherrygramMessagesConfig.INSTANCE.getDeleteForAll())
                .slug("deleteForAll")
        );
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.TelegramPremium)));
        items.add(SettingsHelper.asSwitchCG(reactionsOverlayRow, getString(R.string.CP_DisableReactionsOverlay), getString(R.string.CP_DisableReactionsOverlay_Desc))
                .setChecked(CherrygramMessagesConfig.INSTANCE.getDisableReactionsOverlay())
                .slug("reactionsOverlay")
        );
        items.add(SettingsHelper.asSwitchCG(reactionAnimationRow, getString(R.string.CP_DisableReactionAnim), getString(R.string.CP_DisableReactionAnim_Desc))
                .setChecked(CherrygramMessagesConfig.INSTANCE.getDisableReactionAnim())
                .slug("reactionsAnimation")
        );
        items.add(SettingsHelper.asSwitchCG(tapsOnPremiumStickersRow, getString(R.string.CP_DisablePremStickAnim), getString(R.string.CP_DisablePremStickAnim_Desc))
                .setChecked(CherrygramMessagesConfig.INSTANCE.getDisablePremStickAnim())
                .slug("tapsOnPremStickers")
        );
        items.add(SettingsHelper.asSwitchCG(premiumStickersAutoplayRow, getString(R.string.CP_DisablePremStickAutoPlay), getString(R.string.CP_DisablePremStickAutoPlay_Desc))
                .setChecked(CherrygramMessagesConfig.INSTANCE.getDisablePremStickAutoPlay())
                .slug("premStickersAutoPlay")
        );
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == messageMenuRow) {
            CherrygramPreferencesNavigator.INSTANCE.createMessageMenu(this);
        } else if (item.id == messageBubblesRow) {
            CherrygramPreferencesNavigator.INSTANCE.createMessageBubbles(this);
        } else if (item.id == directShareRow) {
            showDirectShareConfigurator(this);
        } else if (item.id == wideMessagesLayout) {
            CherrygramMessagesConfig.INSTANCE.setWideMessagesLayout(!CherrygramMessagesConfig.INSTANCE.getWideMessagesLayout());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getWideMessagesLayout());
        } else if (item.id == hideTimeOnStickersRow) {
            CherrygramMessagesConfig.INSTANCE.setHideStickerTime(!CherrygramMessagesConfig.INSTANCE.getHideStickerTime());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getHideStickerTime());
        } else if (item.id == geminiSettingsRow) {
            CherrygramPreferencesNavigator.INSTANCE.createGemini(this);
        } else if (item.id == voiceTranscriptionRow) {
            showTranscriptionProviderSelector(() -> SettingsHelper.updateButtonValue(view, getTranscriptionProviderValue()));
        } else if (item.id == messageFilterRow) {
            CherrygramPreferencesNavigator.INSTANCE.createMessageFilter(this);
        } else if (item.id == leftBottomBtnRow) {
            showLeftBottomButtonSelector(() -> SettingsHelper.updateButtonValue(view, getLeftBottomButtonValue()));
        } else if (item.id == doubleTapRow) {
            showDoubleTapSelector(() -> SettingsHelper.updateButtonValue(view, getDoubleTapActionValue()));
        } else if (item.id == slideActionRow) {
            showSlideActionSelector(() -> SettingsHelper.updateButtonValue(view, getSlideActionValue()));
        } else if (item.id == deleteForAllRow) {
            CherrygramMessagesConfig.INSTANCE.setDeleteForAll(!CherrygramMessagesConfig.INSTANCE.getDeleteForAll());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getDeleteForAll());
        } else if (item.id == reactionsOverlayRow) {
            CherrygramMessagesConfig.INSTANCE.setDisableReactionsOverlay(!CherrygramMessagesConfig.INSTANCE.getDisableReactionsOverlay());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getDisableReactionsOverlay());

            showRestartBulletin();
        } else if (item.id == reactionAnimationRow) {
            CherrygramMessagesConfig.INSTANCE.setDisableReactionAnim(!CherrygramMessagesConfig.INSTANCE.getDisableReactionAnim());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getDisableReactionAnim());

            showRestartBulletin();
        } else if (item.id == tapsOnPremiumStickersRow) {
            CherrygramMessagesConfig.INSTANCE.setDisablePremStickAnim(!CherrygramMessagesConfig.INSTANCE.getDisablePremStickAnim());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getDisablePremStickAnim());

            showRestartBulletin();
        } else if (item.id == premiumStickersAutoplayRow) {
            CherrygramMessagesConfig.INSTANCE.setDisablePremStickAutoPlay(!CherrygramMessagesConfig.INSTANCE.getDisablePremStickAutoPlay());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getDisablePremStickAutoPlay());

            showRestartBulletin();
        }
    }

    private void showDirectShareConfigurator(BaseFragment fragment) {
        List<ChatsPreferencesEntry.MenuItemConfig> menuItems = Arrays.asList(
                new ChatsPreferencesEntry.MenuItemConfig(
                        getString(R.string.RepostToStory),
                        R.drawable.large_repost_story,
                        CherrygramMessagesConfig.INSTANCE::getShareDrawStoryButton,
                        () -> CherrygramMessagesConfig.INSTANCE.setShareDrawStoryButton(!CherrygramMessagesConfig.INSTANCE.getShareDrawStoryButton()),
                        true,
                        false
                ),
                new ChatsPreferencesEntry.MenuItemConfig(
                        getString(R.string.FilterChats),
                        0,
                        CherrygramMessagesConfig.INSTANCE::getUsersDrawShareButton,
                        () -> CherrygramMessagesConfig.INSTANCE.setUsersDrawShareButton(!CherrygramMessagesConfig.INSTANCE.getUsersDrawShareButton()),
                        false,
                        false
                ),
                new ChatsPreferencesEntry.MenuItemConfig(
                        getString(R.string.FilterGroups),
                        0,
                        CherrygramMessagesConfig.INSTANCE::getSupergroupsDrawShareButton,
                        () -> CherrygramMessagesConfig.INSTANCE.setSupergroupsDrawShareButton(!CherrygramMessagesConfig.INSTANCE.getSupergroupsDrawShareButton()),
                        false,
                        false
                ),
                new ChatsPreferencesEntry.MenuItemConfig(
                        getString(R.string.FilterChannels),
                        0,
                        CherrygramMessagesConfig.INSTANCE::getChannelsDrawShareButton,
                        () -> CherrygramMessagesConfig.INSTANCE.setChannelsDrawShareButton(!CherrygramMessagesConfig.INSTANCE.getChannelsDrawShareButton()),
                        false,
                        false
                ),
                new ChatsPreferencesEntry.MenuItemConfig(
                        getString(R.string.FilterBots),
                        0,
                        CherrygramMessagesConfig.INSTANCE::getBotsDrawShareButton,
                        () -> CherrygramMessagesConfig.INSTANCE.setBotsDrawShareButton(!CherrygramMessagesConfig.INSTANCE.getBotsDrawShareButton()),
                        false,
                        false
                ),
                new ChatsPreferencesEntry.MenuItemConfig(
                        getString(R.string.StickersName),
                        0,
                        CherrygramMessagesConfig.INSTANCE::getStickersDrawShareButton,
                        () -> CherrygramMessagesConfig.INSTANCE.setStickersDrawShareButton(!CherrygramMessagesConfig.INSTANCE.getStickersDrawShareButton()),
                        false,
                        false
                )
        );

        handleMenuAlert(getString(R.string.DirectShare), menuItems, fragment);
    }

    private String getTranscriptionProviderValue() {
        return CherrygramMessagesConfig.INSTANCE.getVoiceTranscriptionProvider() == CherrygramMessagesConfig.TRANSCRIPTION_PROVIDER_GEMINI
                ? getString(R.string.CP_GeminiAI_Header) : getString(R.string.AppName);
    }

    private void showTranscriptionProviderSelector(Runnable runnable) {
        ArrayList<String> configStringKeys = new ArrayList<>();
        ArrayList<Integer> configValues = new ArrayList<>();

        configStringKeys.add(getString(R.string.CP_GeminiAI_Header));
        configValues.add(CherrygramMessagesConfig.TRANSCRIPTION_PROVIDER_GEMINI);

        configStringKeys.add(getString(R.string.AppName));
        configValues.add(CherrygramMessagesConfig.TRANSCRIPTION_PROVIDER_TELEGRAM);

        PopupHelper.show(configStringKeys, getString(R.string.CP_GeminiAI_VoiceTranscriptionProvider), configValues.indexOf(CherrygramMessagesConfig.INSTANCE.getVoiceTranscriptionProvider()), getContext(), i -> {
            CherrygramMessagesConfig.INSTANCE.setVoiceTranscriptionProvider(configValues.get(i));
            if (runnable != null) runnable.run();
        });
    }

    private String getLeftBottomButtonValue() {
        return switch (CherrygramMessagesConfig.INSTANCE.getLeftBottomButton()) {
            case CherrygramMessagesConfig.LEFT_BUTTON_REPLY -> getString(R.string.Reply);
            case CherrygramMessagesConfig.LEFT_BUTTON_SAVE_MESSAGE -> getString(R.string.CG_ToSaved);
            case CherrygramMessagesConfig.LEFT_BUTTON_DIRECT_SHARE -> getString(R.string.DirectShare);
            case CherrygramMessagesConfig.LEFT_BUTTON_FORWARD_WO_AUTHORSHIP -> getString(R.string.Forward) + " " + getString(R.string.CG_Without_Authorship);
            default -> getString(R.string.Forward) + " " + getString(R.string.CG_Without_Caption);
        };
    }

    private void showLeftBottomButtonSelector(Runnable runnable) {
        ArrayList<String> configStringKeys = new ArrayList<>();
        ArrayList<Integer> configValues = new ArrayList<>();

        configStringKeys.add(getString(R.string.Forward) + " " + getString(R.string.CG_Without_Authorship));
        configValues.add(CherrygramMessagesConfig.LEFT_BUTTON_FORWARD_WO_AUTHORSHIP);

        configStringKeys.add(getString(R.string.Forward) + " " + getString(R.string.CG_Without_Caption));
        configValues.add(CherrygramMessagesConfig.LEFT_BUTTON_FORWARD_WO_CAPTION);

        configStringKeys.add(getString(R.string.Reply));
        configValues.add(CherrygramMessagesConfig.LEFT_BUTTON_REPLY);

        configStringKeys.add(getString(R.string.CG_ToSaved));
        configValues.add(CherrygramMessagesConfig.LEFT_BUTTON_SAVE_MESSAGE);

        configStringKeys.add(getString(R.string.DirectShare));
        configValues.add(CherrygramMessagesConfig.LEFT_BUTTON_DIRECT_SHARE);

        PopupHelper.show(configStringKeys, getString(R.string.CP_LeftBottomButtonAction), configValues.indexOf(CherrygramMessagesConfig.INSTANCE.getLeftBottomButton()), getContext(), i -> {
            CherrygramMessagesConfig.INSTANCE.setLeftBottomButton(configValues.get(i));
            if (runnable != null) runnable.run();
        });
    }

    private String getDoubleTapActionValue() {
        return switch (CherrygramMessagesConfig.INSTANCE.getDoubleTapAction()) {
            case CherrygramMessagesConfig.DOUBLE_TAP_ACTION_REACTION -> getString(R.string.Reactions);
            case CherrygramMessagesConfig.DOUBLE_TAP_ACTION_REPLY -> getString(R.string.Reply);
            case CherrygramMessagesConfig.DOUBLE_TAP_ACTION_SAVE -> getString(R.string.CG_ToSaved);
            case CherrygramMessagesConfig.DOUBLE_TAP_ACTION_EDIT -> getString(R.string.Edit);
            case CherrygramMessagesConfig.DOUBLE_TAP_ACTION_TRANSLATE -> getString(R.string.TranslateMessage);
            case CherrygramMessagesConfig.DOUBLE_TAP_ACTION_TRANSLATE_GEMINI -> getString(R.string.TranslateMessage) + " - " + getString(R.string.CP_GeminiAI_Header);
            default -> getString(R.string.Disable);
        };
    }

    private void showDoubleTapSelector(Runnable runnable) {
        ArrayList<String> configStringKeys = new ArrayList<>();
        ArrayList<Integer> configValues = new ArrayList<>();

        configStringKeys.add(getString(R.string.Disable));
        configValues.add(CherrygramMessagesConfig.DOUBLE_TAP_ACTION_NONE);

        configStringKeys.add(getString(R.string.Reactions));
        configValues.add(CherrygramMessagesConfig.DOUBLE_TAP_ACTION_REACTION);

        configStringKeys.add(getString(R.string.Reply));
        configValues.add(CherrygramMessagesConfig.DOUBLE_TAP_ACTION_REPLY);

        configStringKeys.add(getString(R.string.CG_ToSaved));
        configValues.add(CherrygramMessagesConfig.DOUBLE_TAP_ACTION_SAVE);

        configStringKeys.add(getString(R.string.Edit));
        configValues.add(CherrygramMessagesConfig.DOUBLE_TAP_ACTION_EDIT);

        configStringKeys.add(getString(R.string.TranslateMessage));
        configValues.add(CherrygramMessagesConfig.DOUBLE_TAP_ACTION_TRANSLATE);

        configStringKeys.add(getString(R.string.TranslateMessage) + " - " + getString(R.string.CP_GeminiAI_Header));
        configValues.add(CherrygramMessagesConfig.DOUBLE_TAP_ACTION_TRANSLATE_GEMINI);

        PopupHelper.show(configStringKeys, getString(R.string.CP_DoubleTapAction), configValues.indexOf(CherrygramMessagesConfig.INSTANCE.getDoubleTapAction()), getContext(), i -> {
            CherrygramMessagesConfig.INSTANCE.setDoubleTapAction(configValues.get(i));
            if (runnable != null) runnable.run();
        });
    }

    private String getSlideActionValue() {
        return switch (CherrygramMessagesConfig.INSTANCE.getMessageSlideAction()) {
            case CherrygramMessagesConfig.MESSAGE_SLIDE_ACTION_SAVE -> getString(R.string.CG_ToSaved);
            case CherrygramMessagesConfig.MESSAGE_SLIDE_ACTION_TRANSLATE -> getString(R.string.TranslateMessage);
            case CherrygramMessagesConfig.MESSAGE_SLIDE_ACTION_TRANSLATE_GEMINI -> getString(R.string.TranslateMessage) + " - " + getString(R.string.CP_GeminiAI_Header);
            case CherrygramMessagesConfig.MESSAGE_SLIDE_ACTION_DIRECT_SHARE -> getString(R.string.DirectShare);
            default -> getString(R.string.Reply);
        };
    }

    private void showSlideActionSelector(Runnable runnable) {
        ArrayList<String> configStringKeys = new ArrayList<>();
        ArrayList<Integer> configValues = new ArrayList<>();

        configStringKeys.add(getString(R.string.Reply));
        configValues.add(CherrygramMessagesConfig.MESSAGE_SLIDE_ACTION_REPLY);

        configStringKeys.add(getString(R.string.CG_ToSaved));
        configValues.add(CherrygramMessagesConfig.MESSAGE_SLIDE_ACTION_SAVE);

        configStringKeys.add(getString(R.string.TranslateMessage));
        configValues.add(CherrygramMessagesConfig.MESSAGE_SLIDE_ACTION_TRANSLATE);

        configStringKeys.add(getString(R.string.TranslateMessage) + " - " + getString(R.string.CP_GeminiAI_Header));
        configValues.add(CherrygramMessagesConfig.MESSAGE_SLIDE_ACTION_TRANSLATE_GEMINI);

        configStringKeys.add(getString(R.string.DirectShare));
        configValues.add(CherrygramMessagesConfig.MESSAGE_SLIDE_ACTION_DIRECT_SHARE);

        PopupHelper.show(configStringKeys, getString(R.string.CG_MsgSlideAction), configValues.indexOf(CherrygramMessagesConfig.INSTANCE.getMessageSlideAction()), getContext(), i -> {
            CherrygramMessagesConfig.INSTANCE.setMessageSlideAction(configValues.get(i));
            if (runnable != null) runnable.run();
        });
    }

    private static void handleMenuAlert(String title, List<ChatsPreferencesEntry.MenuItemConfig> items, BaseFragment fragment) {
        ArrayList<CharSequence> prefTitle = new ArrayList<>();
        ArrayList<Integer> prefIcon = new ArrayList<>();
        ArrayList<Boolean> prefCheck = new ArrayList<>();
        ArrayList<Boolean> prefCheckInvisible = new ArrayList<>();
        ArrayList<Boolean> prefDivider = new ArrayList<>();
        ArrayList<Runnable> clickListener = new ArrayList<>();

        for (ChatsPreferencesEntry.MenuItemConfig item : items) {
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

}