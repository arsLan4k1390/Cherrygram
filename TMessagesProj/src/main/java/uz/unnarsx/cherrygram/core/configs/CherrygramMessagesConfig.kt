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

package uz.unnarsx.cherrygram.core.configs

import android.app.Activity
import android.content.SharedPreferences
import android.os.Build
import org.telegram.messenger.AccountInstance
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.LocaleController
import org.telegram.messenger.UserConfig
import uz.unnarsx.cherrygram.Extra.VERIF_LOG
import uz.unnarsx.cherrygram.chats.gemini.GeminiButtonsLayout
import uz.unnarsx.cherrygram.donates.DonatesManager
import uz.unnarsx.cherrygram.donates.DonatesManager.verifiedUserIdsMarketplace
import uz.unnarsx.cherrygram.preferences.boolean
import uz.unnarsx.cherrygram.preferences.int
import uz.unnarsx.cherrygram.preferences.string

object CherrygramMessagesConfig {

    private val sharedPreferences: SharedPreferences = ApplicationLoader.applicationContext.getSharedPreferences("mainconfig", Activity.MODE_PRIVATE)

    /** Gemini AI start */
    var geminiApiKey by sharedPreferences.string("CP_GeminiApiKey", " ")
    var geminiModelName by sharedPreferences.string("CP_GeminiModelName", " ")
    var geminiSystemPrompt by sharedPreferences.string("CP_GeminiSystemPrompt", " ")
    var geminiTemperatureValue by sharedPreferences.int("CP_GeminiTemperature", 5)

    const val GEMINI_PROXY_NONE = 0
    const val GEMINI_PROXY_TELEGRAM = 1
    const val GEMINI_PROXY_CUSTOM = 2
    var geminiProxyMode by sharedPreferences.int("CP_GeminiProxyMode", GEMINI_PROXY_NONE)

    const val GEMINI_PROXY_SOCKS5 = 0
    const val GEMINI_PROXY_HTTP = 1
    var geminiProxyType by sharedPreferences.int("CP_GeminiProxyType", GEMINI_PROXY_SOCKS5)
    var geminiProxyAddress by sharedPreferences.string("CP_GeminiProxyAddress", "")
    var geminiProxyPort by sharedPreferences.int("CP_GeminiProxyPort", 0)
    var geminiProxyUser by sharedPreferences.string("CP_GeminiProxyUser", "")
    var geminiProxyPassword by sharedPreferences.string("CP_GeminiProxyPassword", "")

    var geminiBaseUrl by sharedPreferences.string("CP_GeminiBaseUrl", "")

    const val TRANSCRIPTION_PROVIDER_TELEGRAM = 0
    const val TRANSCRIPTION_PROVIDER_GEMINI = 1
    var voiceTranscriptionProvider by sharedPreferences.int("CP_VoiceTranscriptionProvider", TRANSCRIPTION_PROVIDER_TELEGRAM)
    /** Gemini AI finish */

    /** Appearance start */
    /** Message menu start */
    var blurMessageMenuBackground by sharedPreferences.boolean("CP_BlurMessageMenuBackground", false)
    var msgMenuShowWholeAlbum by sharedPreferences.boolean("CP_MsgMenuShowWholeAlbum", false)
    var msgMenuNativeBlur by sharedPreferences.boolean("CP_MsgMenuNativeBlur1", Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
    var msgMenuOpenByLongPress by sharedPreferences.boolean("CP_MsgMenuOpenByLongPress", false)
    var rememberKeyboardState by sharedPreferences.boolean("CP_RememberKeyboardState", true)
    var fixMsgMenuAnimation by sharedPreferences.boolean("CP_FixMsgMenuAnim", Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
    /** Message menu items start */
    var showSaveForNotifications by sharedPreferences.boolean("CP_ShowSaveForNotifications", true)
    var showGemini by sharedPreferences.boolean("CP_ShowGemini", GeminiButtonsLayout.geminiButtonsVisible())
    var showReply by sharedPreferences.boolean("CP_ShowReply", true)
    var showReplyDirectly by sharedPreferences.boolean("CP_ShowReplyDirectly", false)
    var showReplyWithTimecode by sharedPreferences.boolean("CP_ShowReplyWithTimecode", true)
    var showSaveToGallery by sharedPreferences.boolean("CP_ShowSaveToGallery", true)
    var showCopyPhoto by sharedPreferences.boolean("CP_ShowCopyPhoto", true)
    var showCopyPhotoAsSticker by sharedPreferences.boolean("CP_ShowCopyPhotoAsSticker", true)
    var showSaveToDownloads by sharedPreferences.boolean("CP_ShowSaveToDownloads", true)
    var showShare by sharedPreferences.boolean("CP_ShowShare", true)
    var showClearFromCache by sharedPreferences.boolean("CP_ShowClearFromCache", true)
    var showForward by sharedPreferences.boolean("CP_ShowForward", false)
    var showForwardWoAuthorship by sharedPreferences.boolean("CP_ShowForward_WO_Authorship", false)
    var showViewHistory by sharedPreferences.boolean("CP_ShowViewHistory", true)
    var showSaveMessage by sharedPreferences.boolean("CP_ShowSaveMessage", false)
    var showReport by sharedPreferences.boolean("CP_ShowReport", true)
    var openInExternalApp by sharedPreferences.boolean("CP_OpenInExternalApp", true)

    var showJSON by sharedPreferences.boolean("CP_ShowJSON", false)
    var jacksonJSON_Provider by sharedPreferences.boolean("CP_JacksonJSON_Provider", Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)

    var msgMenuItemsCompactView by sharedPreferences.boolean("CP_MsgMenuItemsCompactView", false)
    /** Message menu items finish */
    /** Message menu finish */

    /** Messages size start */
    const val MESSAGE_SIZE_DEFAULT = 100
    var slider_mediaAmplifier by sharedPreferences.int("CP_Slider_MediaAmplifier", MESSAGE_SIZE_DEFAULT)
    var slider_stickerAmplifier by sharedPreferences.int("CP_Slider_StickerAmplifier", MESSAGE_SIZE_DEFAULT)
    var slider_gifsAmplifier by sharedPreferences.int("CP_Slider_GifsAmplifier", MESSAGE_SIZE_DEFAULT)

    var largerVoiceMessagesLayout by sharedPreferences.boolean("CP_LargerVoiceMessagesLayout", true)
    /** Messages size finish */

    /** Message bubbles start */
    const val BUBBLE_TAIL_TELEGRAM = 0
    const val BUBBLE_TAIL_IOS = 1
    const val BUBBLE_TAIL_NONE = 2
    var bubbleTailStyle by sharedPreferences.int("CP_BubbleTailStyle", BUBBLE_TAIL_NONE)

    var bubbleStroke by sharedPreferences.boolean("CP_BubbleStroke", false)
    const val BUBBLE_STROKE_WIDTH_DEFAULT = 4
    var bubbleStrokeWidth by sharedPreferences.int("CP_BubbleStrokeWidth", BUBBLE_STROKE_WIDTH_DEFAULT)
    var bubbleStrokeColorIn by sharedPreferences.int("CP_BubbleStrokeColorIn", 0)
    var bubbleStrokeColorOut by sharedPreferences.int("CP_BubbleStrokeColorOut", 0)
    /** Message bubbles finish */

    /** Direct share start */
    var shareDrawStoryButton by sharedPreferences.boolean("CP_ShareDrawStoryButton", true)
    var usersDrawShareButton by sharedPreferences.boolean("CP_UsersDrawShareButton", false)
    var supergroupsDrawShareButton by sharedPreferences.boolean("CP_SupergroupsDrawShareButton", false)
    var channelsDrawShareButton by sharedPreferences.boolean("CP_ChannelsDrawShareButton", true)
    var botsDrawShareButton by sharedPreferences.boolean("CP_BotsDrawShareButton", true)
    var stickersDrawShareButton by sharedPreferences.boolean("CP_StickersDrawShareButton", false)
    /** Direct share finish */

    var wideMessagesLayout by sharedPreferences.boolean("CP_WideMessagesLayout", false)
    var hideStickerTime by sharedPreferences.boolean("CP_TimeOnStick", false)
    /** Appearance finish */

    /** Actions start */
    /** Messages filter start */
    var enableMsgFilters by sharedPreferences.boolean("CP_EnableMsgFilter", false)
    var msgFiltersElements by sharedPreferences.string("CP_MsgFiltersElements", "")
    var msgFiltersDetectTranslit by sharedPreferences.boolean("CP_MsgFiltersDetectTranslit", false)
    var msgFiltersMatchExactWord by sharedPreferences.boolean("CP_MsgFiltersMatchExactWord", false)

    var excludeUsers by sharedPreferences.boolean("CP_MsgFiltersExcludeUsers", false)
    var excludeBots by sharedPreferences.boolean("CP_MsgFiltersExcludeBots", false)
    var excludeGroups by sharedPreferences.boolean("CP_MsgFiltersExcludeGroups", false)
    var excludeChannels by sharedPreferences.boolean("CP_MsgFiltersExcludeChannels", false)

    var msgFiltersDetectEntities by sharedPreferences.boolean("CP_MsgFiltersDetectEntities", false)
    var msgFiltersHideFromBlocked by sharedPreferences.boolean("CP_MsgFiltersHideFromBlocked1", false)
    var msgFiltersHideAllUnderSpoiler by sharedPreferences.boolean("CP_MsgFiltersHideAll", false)
    var msgFiltersCollapseAutomatically by sharedPreferences.boolean("CP_MsgFiltersCollapseAutomatically", false)
    var msgFilterTransparentMsg by sharedPreferences.boolean("CP_MsgFilterTransparentMsg", false)
    /** Messages filter finish */

    const val LEFT_BUTTON_FORWARD_WO_AUTHORSHIP = 0
    const val LEFT_BUTTON_REPLY = 1
    const val LEFT_BUTTON_SAVE_MESSAGE= 2
    const val LEFT_BUTTON_DIRECT_SHARE = 3
    const val LEFT_BUTTON_FORWARD_WO_CAPTION = 4
    var leftBottomButton by sharedPreferences.int("CP_LeftBottomButtonAction", LEFT_BUTTON_FORWARD_WO_AUTHORSHIP)

    const val DOUBLE_TAP_ACTION_NONE = 0
    const val DOUBLE_TAP_ACTION_REACTION = 1
    const val DOUBLE_TAP_ACTION_REPLY = 2
    const val DOUBLE_TAP_ACTION_SAVE = 3
    const val DOUBLE_TAP_ACTION_EDIT = 4
    const val DOUBLE_TAP_ACTION_TRANSLATE = 5
    const val DOUBLE_TAP_ACTION_TRANSLATE_GEMINI = 6
    var doubleTapAction by sharedPreferences.int("CP_DoubleTapAction", DOUBLE_TAP_ACTION_REACTION)

    const val MESSAGE_SLIDE_ACTION_REPLY = 0
    const val MESSAGE_SLIDE_ACTION_SAVE = 1
    const val MESSAGE_SLIDE_ACTION_TRANSLATE = 2
    const val MESSAGE_SLIDE_ACTION_DIRECT_SHARE = 3
    const val MESSAGE_SLIDE_ACTION_TRANSLATE_GEMINI = 4
    var messageSlideAction by sharedPreferences.int("CP_MessageSlideAction", MESSAGE_SLIDE_ACTION_REPLY)

    var deleteForAll by sharedPreferences.boolean("CP_DeleteForAll", false)
    /** Actions finish */

    /** Telegram Premium start */
    var disableReactionsOverlay by sharedPreferences.boolean("CP_DisableReactionsOverlay", false)
    var disableReactionAnim by sharedPreferences.boolean("CP_DisableReactionAnim", false)
    var disablePremStickAnim by sharedPreferences.boolean("CP_DisablePremStickAnim", false)
    var disablePremStickAutoPlay by sharedPreferences.boolean("CP_DisablePremStickAutoPlay", false)
    /** Telegram Premium finish */

    /** Misc start */
    var gifSpoilers by sharedPreferences.boolean("CG_GifSpoiler", false)
    var photoAsSticker by sharedPreferences.boolean("CG_PhotoAsSticker", false)
    var motionPhotosEnabled by sharedPreferences.boolean("CG_MotionPhotosEnabled", false)

    /** Translator start */
    var translationKeyboardTarget by sharedPreferences.string("translationKeyboardTarget", "app")
    var translationTarget by sharedPreferences.string("translationTarget", "app")
    var translationTargetGemini by sharedPreferences.string("translationTargetGemini", LocaleController.getInstance().currentLocale.language)
    /** Translator finish */
    /** Misc finish */

    val dL = mutableSetOf<String>()
    fun alo(): Boolean {
        dL.clear()

        val res = vA()
        val i = dL.contains(DonatesManager.decodeBase64Array(VERIF_LOG))

        return res && i
    }

    fun iV(userId: Long): Boolean {
        synchronized(verifiedUserIdsMarketplace) {
            return verifiedUserIdsMarketplace.contains(userId)
        }
    }

    fun vA(): Boolean {
        for (i in 0 until UserConfig.MAX_ACCOUNT_COUNT) {
            val uC = AccountInstance.getInstance(i).userConfig
            val cU = uC?.currentUser
            val uI = cU?.id ?: 0L

            if (uC != null && uC.isClientActivated && uI != 0L) {
                if (iV(uI)) {
                    if (verifiedUserIdsMarketplace.contains(uI)) dL.add(DonatesManager.decodeBase64Array(VERIF_LOG))
                    CherrygramCoreConfig.showNotifications = true
                    return true
                }
            }
        }
        return false
    }

}