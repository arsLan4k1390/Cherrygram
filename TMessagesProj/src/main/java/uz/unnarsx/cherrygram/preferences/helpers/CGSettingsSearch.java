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

package uz.unnarsx.cherrygram.preferences.helpers;

import static org.telegram.messenger.LocaleController.getString;

import android.net.Uri;
import android.os.Build;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.SettingsSearchCell;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.ProfileActivity.SearchAdapter.SearchResult;

import java.util.ArrayList;
import java.util.HashMap;

import uz.unnarsx.cherrygram.camera.CameraXUtils;
import uz.unnarsx.cherrygram.core.configs.CherrygramCoreConfig;
import uz.unnarsx.cherrygram.core.helpers.DeeplinkHelper;
import uz.unnarsx.cherrygram.core.helpers.DeeplinkHelper.DeepLinksRepo;

public class CGSettingsSearch {

    private final BaseFragment fragment;

    private final ArrayList<SearchResult> index = new ArrayList<>();
    private final ArrayList<SearchResult> results = new ArrayList<>();
    private final ArrayList<CharSequence> names = new ArrayList<>();
    private final ArrayList<CharSequence> descriptions = new ArrayList<>();
    private final HashMap<SearchResult, String> keywords = new HashMap<>();

    private boolean searchWas;

    private String screenKey;
    private String screenTitle;
    private int screenIcon;

    public CGSettingsSearch(BaseFragment fragment) {
        this.fragment = fragment;

        screen(DeepLinksRepo.CG_General, R.string.AP_Header_General, R.drawable.settings_filled_solar);
        row("navigation", R.string.EP_NavigationAnimation, R.string.LiteMode);
        row("actionbarCrossfade", R.string.EP_NavigationAnimationCrossfading, R.string.LiteMode);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) row("predictiveBack", R.string.CG_PredictiveBackAnimation, R.string.LiteMode);
        row("silenceNonContacts", R.string.CP_SilenceNonContacts, R.string.SettingsNotifications);
        row("oldNotifIcon", R.string.AP_Old_Notification_Icon, R.string.SettingsNotifications);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) row("residentNotification", R.string.CG_ResidentNotification, R.string.SettingsNotifications);
        row("ignoreMentions", R.string.CG_IgnoreMentions, R.string.SettingsNotifications);
        if (CherrygramCoreConfig.INSTANCE.getIgnoreMentions()) row("ignoreMentionsExclusions", R.string.CG_IgnoreMentionsIgnoredChats, R.string.SettingsNotifications);
        if (CherrygramCoreConfig.INSTANCE.getIgnoreMentions()) row("ignoreMentionsAutoRead", R.string.CG_IgnoreMentionsAutoRead, R.string.SettingsNotifications);
        row("hideStories", R.string.CP_HideStories, R.string.FilterStories);
        row("archiveStories", R.string.CP_ArchiveStories, R.string.FilterStories);
        row("systemEmoji", R.string.AP_SystemEmoji, R.string.LocalMiscellaneousCache);
        row("systemFonts", R.string.AP_SystemFonts, R.string.LocalMiscellaneousCache);
        row("tabletMode", R.string.AP_Tablet_Mode, R.string.LocalMiscellaneousCache);
        row("downloadSpeedBoost", R.string.EP_DownloadSpeedBoost, R.string.EP_Network);
        row("uploadSpeedBoost", R.string.EP_UploadloadSpeedBoost, R.string.EP_Network);
        row("slowNetworkMode", R.string.EP_SlowNetworkMode, R.string.EP_Network);

        screen(DeepLinksRepo.CG_Appearance, R.string.AP_Header_Appearance, R.drawable.settings_palette_filled_solar);
        row("centerTitle", R.string.AP_CenterTitle, R.string.AP_Header);
        row("hideSearchBar", R.string.AP_HideSearchBar, R.string.AP_Header);
        row("snowflakes", R.string.CP_Snowflakes_Header, R.string.AP_Header);
        row("iconPack", R.string.AP_IconReplacements, R.string.AP_Header_Appearance);
        row("oneUI_Switches", R.string.AP_OneUI_Switch_Style, R.string.AP_Header_Appearance);
        row("dividers", R.string.AP_DisableDividers, R.string.AP_Header_Appearance);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) row("iconBasedSplash", R.string.AP_IconBasedSplash, R.string.AP_Header_Appearance);
        row("glareEffects", R.string.CP_StrokeOnViews, R.string.AP_Header_Appearance);
        row("glareEffectsType", R.string.AP_StrokeOnViews_Type, R.string.AP_Header_Appearance);

        screen(DeepLinksRepo.CG_App_Icon, R.string.AppIcon, R.drawable.settings_palette_filled_solar);

        screen(DeepLinksRepo.CG_Folders, R.string.CP_Filters_Header, R.drawable.settings_palette_filled_solar);
        row("hideAllChatsTab", R.string.CP_NewTabs_RemoveAllChats, null);
        row("hideCounterInTabs", R.string.CP_NewTabs_NoCounter, null);
        row("includeMutedInCounters", R.string.CP_IncludeMutedIn_FolderCounters, null);
        row("tabStyle", R.string.AP_Tab_Style, null);
        row("stroke", R.string.AP_Tab_Style_Stroke, null);
        row("folderNameInHeader", R.string.AP_FolderNameInHeader, null);
        row("foldersAtBottom", R.string.AP_FoldersAtBottom, null);

        screen(DeepLinksRepo.CG_Tabs, R.string.CP_MainTabs_Header, R.drawable.settings_palette_filled_solar);
        row("enableTabs", R.string.CP_MainTabs_ShowTabs, R.string.CP_MainTabs_Layout);
        row("openSettings", R.string.CP_MainTabs_OpenSettings, R.string.CP_MainTabs_Layout);
        row("showTitles", R.string.CP_MainTabs_ShowTabsTitle, R.string.AP_Header_Appearance);
        row("search", R.string.CP_MainTabs_ForceOpenChats, R.string.ActionsChartTitle);

        screen(DeepLinksRepo.CG_Messages_And_Profiles, R.string.CP_ProfileReplyBackground, R.drawable.settings_palette_filled_solar);
        row("showForwardDate", R.string.CP_ForwardMsgDate, R.string.CP_CustomizeMessage);
        row("showPencilIcon", R.string.AP_ShowPencilIcon, R.string.CP_CustomizeMessage);
        row("showSeconds", R.string.CP_ShowSeconds, R.string.CP_CustomizeMessage);
        row("disablePremiumStatuses", R.string.CP_DisablePremiumStatuses, R.string.CP_CustomizeMessage);
        row("replyBackground", R.string.CP_ReplyBackground, R.string.CP_CustomizeMessage);
        row("replyColors", R.string.CP_ReplyCustomColors, R.string.CP_CustomizeMessage);
        row("replyEmoji", R.string.CP_ReplyBackgroundEmoji, R.string.CP_CustomizeMessage);
        row("roundProfileActions", R.string.CP_RoundProfileActions, R.string.CP_CustomizeProfile);
        row("profilePreviews", R.string.Info, R.string.CP_SharedMediaTabs_Header);
        row("hidePhoneNumber", R.string.CP_ProfileHidePhoneNumbers, R.string.CP_SharedMediaTabs_Header);
        row("channelPreview", R.string.CP_ProfileChannelPreview, R.string.CP_SharedMediaTabs_Header);
        row("showIdDc", R.string.AP_ShowID, R.string.CP_SharedMediaTabs_Header);
        row("birthdayPreview", R.string.CP_ProfileBirthDatePreview, R.string.CP_SharedMediaTabs_Header);
        row("businessPreview", R.string.CP_ProfileBusinessPreview, R.string.CP_SharedMediaTabs_Header);
        row("premiumSection", R.string.TelegramPremium, R.string.CP_SharedMediaTabs_Header);
        row("profileBackground", R.string.CP_ProfileBackgroundColor, R.string.CP_SharedMediaTabs_Header);
        row("newProfileDesign", R.string.CG_NewProfileDesign, R.string.CP_SharedMediaTabs_Header);
        row("profileEmoji", R.string.CP_ProfileBackgroundEmoji, R.string.CP_SharedMediaTabs_Header);

        screen(DeepLinksRepo.CG_Chats, R.string.FilterChats, R.drawable.settings_chats_filled_solar);
        row("header", R.string.AP_Header, R.string.AP_Header_Appearance);
        row("centerTitle", R.string.AP_CenterTitle, R.string.AP_Header_Appearance);
        row("adaptiveWidth", R.string.AP_CenterTitle_AdaptiveWidth, R.string.AP_Header_Appearance);
        row("unreadBadge", R.string.CP_UnreadBadgeOnBackButton, R.string.AP_Header_Appearance);
        row("unreadBadgeIOS", R.string.CP_UnreadBadgeOnBackButton_IOS, R.string.AP_Header_Appearance);
        row("chatMenuShortcuts", R.string.CP_ChatMenuShortcuts, R.string.AP_Header_Appearance);
        row("customBackground", R.string.CP_CustomWallpapers, R.string.AP_Header_Appearance);
        row("snowflakes", R.string.CP_Snowflakes_Header, R.string.AP_Header_Appearance);
        row("bottomBar", R.string.CP_BottomBar, R.string.AP_Header_Appearance);
        row("iosInputField", R.string.CP_iOSMessageInputField, R.string.AP_Header_Appearance);
        row("hideSendAs", R.string.CP_HideSendAsChannel, R.string.AP_Header_Appearance);
        row("oldChannelBottomBar", R.string.CP_OldChannelBottomBar, R.string.AP_Header_Appearance, R.string.CP_OldChannelBottomBar_Desc);
        row("hideBottomBar", R.string.CP_HideMuteUnmuteButton, R.string.AP_Header_Appearance);
        row("recentsCounter", R.string.CP_Slider_RecentEmojisAndStickers, R.string.AP_Header_Appearance);
        row("customSaved", R.string.EP_CustomChat, R.string.AP_Header_Appearance);
        row("quoteReplies", R.string.CP_AutoQuoteReplies, R.string.ActionsChartTitle);
        row("swipeToNext", R.string.CP_DisableSwipeToNext, R.string.ActionsChartTitle);
        row("vibration", R.string.CP_DisableVibration, R.string.ActionsChartTitle);
        row("linksInIV", R.string.CP_OpenLinksInIV, R.string.ActionsChartTitle);
        row("hideKeyboard", R.string.CP_HideKbdOnScroll, null);
        row("multiMic", R.string.CP_RecordMultiMic, R.string.CP_Header_Record);
        row("recordInStereo", R.string.CP_RecordInStereo, R.string.CP_Header_Record);
        row("muteSystemSounds", R.string.CP_MuteSystemSounds, R.string.CP_Header_Record);
        row("voiceAutoPlay", R.string.CP_VoiceMessagesAutoPlay, R.string.CP_Header_Record);
        row("playVideoOnVolumeClick", R.string.CP_PlayVideo, R.string.CP_Header_Record);
        row("videoAutoPause", R.string.CP_AutoPauseVideo, R.string.CP_Header_Record);
        row("maxVideoQuality", R.string.CP_MaxVideoQuality, R.string.CP_Header_Record);
        row("doubleTapToSeek", R.string.CP_VideoSeekDuration, null);
        row("notificationSound", R.string.NotificationsSound, R.string.SettingsNotifications);
        row("inChatVibration", R.string.CP_VibrateInChats, R.string.SettingsNotifications);

        screen(DeepLinksRepo.CG_Messages, R.string.MessagesSettings, R.drawable.settings_chats_filled_solar);
        row("bubbleSize", R.string.CP_Messages_Size, R.string.AP_Header_Appearance);
        row("directShare", R.string.DirectShare, R.string.AP_Header_Appearance);
        row("wideLayout", R.string.CP_WideMessagesLayout, R.string.AP_Header_Appearance);
        row("hideTimeOnStickers", R.string.CP_TimeOnStick, R.string.AP_Header_Appearance);
        row("vttProvider", R.string.CP_GeminiAI_VoiceTranscriptionProvider, R.string.AP_Header_Appearance);
        row("leftButtonAction", R.string.CP_LeftBottomButtonAction, R.string.ActionsChartTitle);
        row("doubleTapAction", R.string.CP_DoubleTapAction, R.string.ActionsChartTitle);
        row("slideAction", R.string.CG_MsgSlideAction, R.string.ActionsChartTitle);
        row("deleteForAll", R.string.CP_DeleteForAll, R.string.ActionsChartTitle);
        row("reactionsOverlay", R.string.CP_DisableReactionsOverlay, R.string.TelegramPremium);
        row("reactionsAnimation", R.string.CP_DisableReactionAnim, R.string.TelegramPremium);
        row("tapsOnPremStickers", R.string.CP_DisablePremStickAnim, R.string.TelegramPremium);
        row("premStickersAutoPlay", R.string.CP_DisablePremStickAutoPlay, R.string.TelegramPremium);

        screen(DeepLinksRepo.CG_Message_Menu, R.string.CP_MessageMenu, R.drawable.settings_chats_filled_solar);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) row("iosMsgMenu", R.string.CP_BlurMessageMenu, R.string.AP_Header_Appearance);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) row("nativeBlur", R.string.CP_MessageMenuNativeBlur, R.string.AP_Header_Appearance);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) row("openByLongPress", R.string.CG_MsgMenuOpenByLongPress, R.string.AP_Header_Appearance);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) row("showWholeAlbum", R.string.CG_MsgMenuShowWholeAlbum, R.string.AP_Header_Appearance);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) row("rememberKbdState", R.string.CP_RememberKeyboardState, R.string.AP_Header_Appearance);
        row("menuItems", R.string.CP_MessageMenuItems, R.string.LocalMiscellaneousCache);
        row("compactMsgMenu", R.string.CP_MessageMenuCompactLayout, R.string.LocalMiscellaneousCache);

        screen(DeepLinksRepo.CG_Message_Filters, R.string.CP_Message_Filtering, R.drawable.settings_chats_filled_solar);
        row("enableMessageFilter", R.string.CP_Message_Filtering_Filter, R.string.General);
        row("translitDetection", R.string.CP_Message_Filtering_Translit, R.string.General);
        row("exactWordMatch", R.string.CP_Message_Filtering_Exact_Words, R.string.General);
        row("exclusionsSettings", R.string.CP_Message_Filtering_Exclusions, R.string.General);
        row("excludeUsers", R.string.CP_Message_Filtering_Exclusions_Users, R.string.General);
        row("excludeBots", R.string.CP_Message_Filtering_Exclusions_Bots, R.string.General);
        row("excludeGroups", R.string.CP_Message_Filtering_Exclusions_Groups, R.string.General);
        row("excludeChannels", R.string.CP_Message_Filtering_Exclusions_Channels, R.string.General);
        row("filterFromBlocked", R.string.CP_Message_Filtering_FilterBlocked, R.string.LocalMiscellaneousCache);
        row("filterEntities", R.string.CP_Message_Filtering_Entities, R.string.LocalMiscellaneousCache);
        if (CherrygramCoreConfig.isDevBuild() || CherrygramCoreConfig.isStandalonePremiumBuild()) row("shadowban", R.string.CP_Message_Filtering_Shadowban, R.string.LocalMiscellaneousCache);
        if (CherrygramCoreConfig.isDevBuild() || CherrygramCoreConfig.isStandalonePremiumBuild()) row("hideMessages", R.string.CP_Message_Filtering_FullyHide, R.string.LocalMiscellaneousCache);
        row("spoilAll", R.string.CP_Message_Filtering_HideAll, R.string.LocalMiscellaneousCache);
        row("collapseMessages", R.string.CP_Message_Filtering_Collapse, R.string.LocalMiscellaneousCache);
        row("transparency", R.string.CP_Message_Filtering_Transparent, R.string.LocalMiscellaneousCache);

        screen(DeepLinksRepo.CG_Gemini, R.string.CP_GeminiAI_Header, R.drawable.settings_chats_filled_solar);
        row("apiKeyField", R.string.CP_GeminiAI_API_Key, null);
        row("modelName", R.string.CP_GeminiAI_Model, null);
        row("systemPrompt", R.string.CP_GeminiAI_System_Prompt, null);
        row("temperature", R.string.CP_GeminiAI_Temperature, null);
        row("proxyAddress", R.string.Proxy, null);
        row("baseUrl", R.string.CP_GeminiAI_Base_URL, null);

        screen(DeepLinksRepo.CG_Camera, R.string.CP_Category_Camera, R.drawable.settings_camera_filled_solar);
        if (CameraXUtils.isCameraXSupported()) row("cameraType", R.string.CP_CameraType, null);
        row("disableAttachCamera", R.string.CP_DisableCam, R.string.CP_Category_Camera);
        row("aspectRatio", R.string.CP_CameraAspectRatio, R.string.CP_Category_Camera);
        row("dualCamera", R.string.CP_CameraDualCamera, R.string.CP_Header_Videomessages);
        row("rearCamera", R.string.CP_RearCam, R.string.CP_Header_Videomessages);
        if (CameraXUtils.isCurrentCameraCameraX()) row("startFromUW", R.string.CP_CameraUW, R.string.CP_Header_Videomessages);
        row("cameraQuality", R.string.CP_CameraQuality, R.string.CP_Header_Videomessages);
        row("outputResolution", R.string.RoundVideoOutputResolution, R.string.CP_Header_Videomessages);
        row("bitrate", R.string.RoundVideoBitrate, R.string.CP_Header_Videomessages);
        row("fps", "FPS", R.string.CP_Header_Videomessages);
        if (CameraXUtils.isCurrentCameraCameraX()) row("exposureSlider", R.string.CP_ExposureSliderPosition, R.string.CP_Header_Videomessages);
        row("centerControlButtons", R.string.CP_CenterCameraControlButtons, R.string.CP_Header_Videomessages);

        screen(DeepLinksRepo.CG_Experimental, R.string.EP_Category_Experimental, R.drawable.settings_tube_filled_solar);
        row("oomHandler", "OOM Handler", null);
        if (!CherrygramCoreConfig.isStandaloneStableBuild() && !CherrygramCoreConfig.isPlayStoreBuild()) row("toastRpcErrors", "Toast all RPC errors", "Misc");
        row("oldTimeStyle", "Default time style in chats", "Misc");
        if (CherrygramCoreConfig.isDevBuild()) row("safeStars", "Use SafeStars", "Misc");
        if (CherrygramCoreConfig.isDevBuild()) row("safeSurf", "Use SafeSurf", "Misc");
        row("performanceClass", "Force performance class", "Misc");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) row("fixCalls", "Fix calls notification", "Misc");
        row("replacePunctuation", "Replace punctuation marks", R.string.FilterChats);
        row("editTextSuggestionsFix", "EditTextSugestionsFix", R.string.FilterChats);
        row("fixChineseKeyboards", "Fix Chinese keyboards", R.string.FilterChats);
        if (CameraXUtils.isCurrentCameraCameraX()) row("fixZoomSlider", "Fix Zoom Presets", R.string.FilterChats);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) row("audioSource", "Microphone Audio Source", R.string.CP_Header_Record);
        row("sendVideosMaxQuality", "Send videos at max quality", R.string.CP_Header_Record);
        row("playGifsAsVideos", "Play GIFs as Videos", R.string.CP_Header_Record);
        row("hideVideoTimestamp", "Hide video timestamp", R.string.CP_Header_Record);

        screen(DeepLinksRepo.CG_Privacy, R.string.SettingsPrivacySecurity, R.drawable.settings_privacy_solar_filled);
        row("hideArchive", R.string.SP_HideArchive, R.string.FilterChats);
        row("passcodeLock", R.string.Passcode, R.string.FilterChats);
        row("lockedChats", R.string.SP_LockedChats, R.string.FilterChats);
        row("askPasscodeToDelete", R.string.SP_AskPinBeforeDelete, R.string.FilterChats);
        row("useSystemPin", R.string.SP_AllowUseSystemPasscode, R.string.FilterChats);
        row("testFingerprint", R.string.SP_TestFingerprint, R.string.FilterChats);
        row("deleteAccount", R.string.SP_DeleteAccount, R.string.LocalMiscellaneousCache);

        screen(DeepLinksRepo.CG_About, R.string.CGP_Header_About, R.drawable.settings_info_filled_solar);
    }

    private void screen(String key, int titleRes, int icon) {
        screenKey = key;
        screenTitle = getString(titleRes);
        screenIcon = icon;
        add(screenTitle, null, icon, null);
    }

    private void row(String slug, Object title, Object header) {
        row(slug, title, header, null);
    }

    private void row(String slug, Object title, Object header, Object keywords) {
        final String titleText = title instanceof Integer ? getString((Integer) title) : (String) title;
        String headerText = header instanceof Integer ? getString((Integer) header) : (String) header;
        if (TextUtils.equals(headerText, titleText) || TextUtils.equals(headerText, screenTitle)) {
            headerText = null;
        }
        add(titleText, headerText, screenIcon, slug);
        if (keywords != null) {
            this.keywords.put(index.get(index.size() - 1), keywords instanceof Integer ? getString((Integer) keywords) : (String) keywords);
        }
    }

    private void add(String title, String header, int icon, String row) {
        final String key = screenKey;
        final String path = "/cgSettings/" + key + (row != null ? "?r=" + row : "");
        final Runnable open = () -> DeeplinkHelper.processDeepLink(Uri.parse("https://t.me" + path), f -> {}, () -> {}, null);

        final int guid = index.size() + 1;
        final SearchResult result;
        if (row == null) {
            result = new SearchResult(guid, title, icon, open);
        } else if (header == null) {
            result = new SearchResult(guid, title, null, screenTitle, icon, open);
        } else {
            result = new SearchResult(guid, title, null, screenTitle, header, icon, open);
        }
        result.withLink("https://" + fragment.getMessagesController().linkPrefix + path);
        index.add(result);
    }

    public void search(String text) {
        results.clear();
        names.clear();
        descriptions.clear();
        searchWas = !TextUtils.isEmpty(text);
        if (!searchWas) {
            return;
        }

        final String[] searchArgs = text.toLowerCase().split(" ");
        final String[] translitArgs = new String[searchArgs.length];
        for (int a = 0; a < searchArgs.length; a++) {
            translitArgs[a] = LocaleController.getInstance().getTranslitString(searchArgs[a]);
            if (translitArgs[a].equals(searchArgs[a])) {
                translitArgs[a] = null;
            }
        }

        for (SearchResult result : index) {
            final String title = " " + result.searchTitle.toLowerCase().replaceAll("[^\\p{L}\\p{N}]", " ");
            final String path = result.path == null ? "" : " " + String.join(" ", result.path).toLowerCase().replaceAll("[^\\p{L}\\p{N}]", " ");
            final String keywordsText = keywords.get(result);
            final String extra = keywordsText == null ? "" : " " + keywordsText.toLowerCase().replaceAll("[^\\p{L}\\p{N}]", " ");
            final SpannableStringBuilder stringBuilder = new SpannableStringBuilder(result.searchTitle);
            SpannableStringBuilder description = null;
            boolean matched = false;
            for (int i = 0; i < searchArgs.length; i++) {
                if (searchArgs[i].isEmpty()) {
                    continue;
                }
                String searchString = searchArgs[i];
                int found = title.indexOf(" " + searchString);
                boolean inPath = false;
                if (found < 0 && translitArgs[i] != null) {
                    searchString = translitArgs[i];
                    found = title.indexOf(" " + searchString);
                }
                if (found < 0) {
                    inPath = path.contains(" " + searchArgs[i]) || translitArgs[i] != null && path.contains(" " + translitArgs[i]);
                    if (!inPath) {
                        String keyword = searchArgs[i];
                        int foundInKeywords = extra.indexOf(" " + keyword);
                        if (foundInKeywords < 0 && translitArgs[i] != null) {
                            keyword = translitArgs[i];
                            foundInKeywords = extra.indexOf(" " + keyword);
                        }
                        if (foundInKeywords < 0) {
                            matched = false;
                            break;
                        }
                        if (description == null) description = new SpannableStringBuilder(keywordsText);
                        description.setSpan(new ForegroundColorSpan(fragment.getThemedColor(Theme.key_windowBackgroundWhiteBlueText4)), foundInKeywords, foundInKeywords + keyword.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    }
                } else {
                    stringBuilder.setSpan(new ForegroundColorSpan(fragment.getThemedColor(Theme.key_windowBackgroundWhiteBlueText4)), found, found + searchString.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                matched = true;
            }
            if (matched) {
                results.add(result);
                names.add(stringBuilder);
                descriptions.add(description);
            }
        }
    }

    public void fillItems(ArrayList<UItem> items) {
        if (!searchWas || results.isEmpty()) {
            return;
        }
        for (int i = 0; i < results.size(); i++) {
            final UItem item = SettingsSearchCell.Factory.of(names.get(i), results.get(i));
            item.subtext = descriptions.get(i);
            items.add(item);
        }
        items.add(UItem.asShadow(null));
    }

}
