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

package uz.unnarsx.cherrygram.chats

import android.text.TextUtils
import android.view.View
import android.widget.LinearLayout
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.AndroidUtilities.dp
import org.telegram.messenger.ChatObject
import org.telegram.messenger.DialogObject
import org.telegram.messenger.LocaleController
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.MediaController
import org.telegram.messenger.MessageObject
import org.telegram.messenger.R
import org.telegram.messenger.UserObject
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.ActionBarMenuSubItem
import org.telegram.ui.ActionBar.ActionBarPopupWindow
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ChatActivity
import org.telegram.ui.Components.LayoutHelper
import uz.unnarsx.cherrygram.chats.gemini.GeminiResultsBottomSheet
import uz.unnarsx.cherrygram.chats.gemini.GeminiSDKImplementation
import uz.unnarsx.cherrygram.chats.helpers.ChatActivityHelper
import uz.unnarsx.cherrygram.chats.ui.MessageMenuCompactView
import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig
import uz.unnarsx.cherrygram.helpers.ui.PopupHelper
import uz.unnarsx.cherrygram.preferences.CherrygramPreferencesNavigator
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper.applyNewSpan

// I've created this so CG features can be injected in a source file with 1 line only (maybe)
// Because manual editing of drklo's sources harms your mental health.
object CGMessageMenuInjector {

    fun showGeminiItems(
        chatActivity: ChatActivity,
        popupLayout: ActionBarPopupWindow.ActionBarPopupWindowLayout,
        selectedObject: MessageObject,
    ) {
        val linearLayout = LinearLayout(chatActivity.parentActivity)
        linearLayout.orientation = LinearLayout.VERTICAL

        val isVoiceOrVideoMessage = selectedObject.type == MessageObject.TYPE_VOICE || selectedObject.type == MessageObject.TYPE_ROUND_VIDEO
        val isVoiceMessage = selectedObject.type == MessageObject.TYPE_VOICE
        val isPhoto = selectedObject.type == MessageObject.TYPE_PHOTO
        val gapParams = { LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 8) }
        val createGap = { chatActivity.messageMenuHelper.createGap(chatActivity.context, chatActivity.resourceProvider) }

        val backCell = ActionBarMenuSubItem(chatActivity.parentActivity, true, false, chatActivity.resourceProvider)
        backCell.setItemHeight(46)
        backCell.setTextAndIcon(getString(R.string.Back), R.drawable.msg_arrow_back)
        backCell.textView.setPadding(
            if (LocaleController.isRTL) 0 else dp(40f),
            0,
            if (LocaleController.isRTL) dp(40f) else 0,
            0
        )
        backCell.setOnClickListener {
            popupLayout.swipeBack?.closeForeground()
        }
        linearLayout.addView(
            backCell,
            LayoutHelper.createLinear(
                if (isVoiceOrVideoMessage && !chatActivity.messageMenuHelper.allowNewMessageMenu()) dp(100f) else LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT
            )
        )

        linearLayout.addView(createGap(), gapParams())

        val sections = ArrayList<View>()

        if (!TextUtils.isEmpty(selectedObject.messageOwner.message) &&
            (chatActivity.currentChat != null && ChatObject.canSendMessages(chatActivity.currentChat) || chatActivity.currentUser != null)
        ) {
            val cell = ActionBarMenuSubItem(chatActivity.parentActivity, true, false, chatActivity.resourceProvider)
            cell.setTextAndIcon(getString(R.string.Reply), R.drawable.menu_reply)
            cell.setOnClickListener {
                chatActivity.processSelectedOption(ChatActivityHelper.OPTION_REPLY_GEMINI)
            }
            sections.add(cell)
        }

        if (!TextUtils.isEmpty(selectedObject.messageOwner.message)) {
            val cell = ActionBarMenuSubItem(chatActivity.parentActivity, true, false, chatActivity.resourceProvider)
            cell.setTextAndIcon(getString(R.string.TranslateMessage), R.drawable.msg_translate)
            cell.setOnClickListener {
                chatActivity.processSelectedOption(ChatActivityHelper.OPTION_TRANSLATE_GEMINI)
            }
            sections.add(cell)
        }

        if (!TextUtils.isEmpty(selectedObject.messageOwner.message) || isVoiceMessage) {
            val cell = ActionBarMenuSubItem(chatActivity.parentActivity, true, false, chatActivity.resourceProvider)
            cell.setTextAndIcon(getString(R.string.CP_GeminiAI_Summarize), R.drawable.magic_stick_solar)
            cell.setOnClickListener {
                GeminiResultsBottomSheet.setMessageObject(selectedObject)
                GeminiResultsBottomSheet.setCurrentChat(chatActivity.currentChat)
                if (isVoiceMessage) {
                    GeminiSDKImplementation.injectGeminiForMedia(
                        chatActivity,
                        chatActivity,
                        selectedObject,
                        false,
                        true,
                        true
                    )
                } else {
                    chatActivity.processSelectedOption(ChatActivityHelper.OPTION_SUMMARIZE_GEMINI)
                }
            }
            sections.add(cell)
        }

        if (isVoiceOrVideoMessage) {
            val cell = ActionBarMenuSubItem(chatActivity.parentActivity, true, false, chatActivity.resourceProvider)
            cell.setTextAndIcon(getString(R.string.PremiumPreviewVoiceToText), R.drawable.msg_photo_text_solar)
            cell.setOnClickListener {
                chatActivity.closeMenu()
                chatActivity.processSelectedOption(ChatActivityHelper.OPTION_TRANSCRIBE_GEMINI)
            }
            sections.add(cell)
        }

        if (isPhoto) {
            val cell = ActionBarMenuSubItem(chatActivity.parentActivity, true, false, chatActivity.resourceProvider)
            cell.setTextAndIcon(getString(R.string.AccDescrQuizExplanation), R.drawable.msg_info_solar)
            cell.setOnClickListener {
                chatActivity.closeMenu()
                GeminiResultsBottomSheet.setMessageObject(selectedObject)
                GeminiResultsBottomSheet.setCurrentChat(chatActivity.currentChat)
                GeminiSDKImplementation.injectGeminiForMedia(
                    chatActivity,
                    chatActivity,
                    selectedObject,
                    false,
                    false,
                    false
                )
            }
            sections.add(cell)
        }

        if (isPhoto) {
            val cell = ActionBarMenuSubItem(chatActivity.parentActivity, true, false, chatActivity.resourceProvider)
            cell.setTextAndIcon(getString(R.string.CP_GeminiAI_ExtractText), R.drawable.msg_edit_solar)
            cell.setOnClickListener {
                chatActivity.closeMenu()
                GeminiResultsBottomSheet.setMessageObject(selectedObject)
                GeminiResultsBottomSheet.setCurrentChat(chatActivity.currentChat)
                GeminiSDKImplementation.injectGeminiForMedia(
                    chatActivity,
                    chatActivity,
                    selectedObject,
                    true,
                    false,
                    false
                )
            }
            sections.add(cell)
        }

        sections.add(createGap().apply { layoutParams = gapParams() })

        val settingsCell = ActionBarMenuSubItem(chatActivity.parentActivity, true, false, chatActivity.resourceProvider)
        settingsCell.setTextAndIcon(getString(R.string.Settings), R.drawable.msg_settings)
        settingsCell.setOnClickListener {
            chatActivity.closeMenu()
            CherrygramPreferencesNavigator.createGemini(chatActivity)
        }
        sections.add(settingsCell)

        for (section in sections) {
            if (section.layoutParams != null) {
                linearLayout.addView(section)
            } else {
                linearLayout.addView(section, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
            }
        }

        val foregroundIndex = popupLayout.addViewToSwipeBack(linearLayout)

        val cell = ActionBarMenuSubItem(chatActivity.parentActivity, true, true, chatActivity.resourceProvider)
        cell.setTextAndIcon(getString(R.string.CP_GeminiAI_Header), R.drawable.magic_stick_solar)
        popupLayout.addView(cell)
        cell.setOnClickListener {
            if (chatActivity.contentView == null || chatActivity.parentActivity == null) {
                return@setOnClickListener
            }
            popupLayout.swipeBack?.openForeground(foregroundIndex)
        }

        popupLayout.addView(createGap(), gapParams())
    }

    fun injectOpenInExternal(
        noforwardsOrPaidMedia: Boolean,
        message: MessageObject?,
        items: ArrayList<CharSequence?>,
        options: ArrayList<Int?>,
        icons: ArrayList<Int?>
    ) {
        if (CherrygramMessagesConfig.openInExternalApp && message != null && message.document != null && !noforwardsOrPaidMedia) {
            items.add(getString(R.string.OpenInExternalApp))
            options.add(ChatActivityHelper.OPTION_OPEN_IN)
            icons.add(R.drawable.msg_openin)
        }
    }

    fun injectCopyPhoto(
        items: ArrayList<CharSequence?>,
        options: ArrayList<Int?>,
        icons: ArrayList<Int?>
    ) {
        if (CherrygramMessagesConfig.showCopyPhoto) {
            items.add(getString(R.string.CG_CopyPhoto))
            options.add(ChatActivityHelper.OPTION_COPY_PHOTO)
            icons.add(R.drawable.msg_copy)
        }
        if (CherrygramMessagesConfig.showCopyPhotoAsSticker) {
            items.add(getString(R.string.CG_CopyPhotoAsSticker))
            options.add(ChatActivityHelper.OPTION_COPY_PHOTO_AS_STICKER)
            icons.add(R.drawable.msg_sticker)
        }
    }

    fun injectClearFromCache(
        items: ArrayList<CharSequence?>,
        options: ArrayList<Int?>,
        icons: ArrayList<Int?>
    ) {
        if (CherrygramMessagesConfig.showClearFromCache) {
            items.add(getString(R.string.CG_ClearFromCache))
            options.add(ChatActivityHelper.OPTION_CLEAR_FROM_CACHE)
            icons.add(R.drawable.msg_clear)
        }
    }

    fun injectForwardWoAuthorship(
        selectedObject: MessageObject,
        chatMode: Int,
        items: ArrayList<CharSequence?>,
        options: ArrayList<Int?>,
        icons: ArrayList<Int?>
    ) {
        if (!selectedObject.isSponsored && chatMode != ChatActivity.MODE_QUICK_REPLIES && chatMode != ChatActivity.MODE_SCHEDULED
            && (!selectedObject.needDrawBluredPreview() || selectedObject.hasExtendedMediaPreview()) && !selectedObject.isLiveLocation && selectedObject.type != MessageObject.TYPE_PHONE_CALL
            && selectedObject.type != MessageObject.TYPE_GIFT_PREMIUM && selectedObject.type != MessageObject.TYPE_GIFT_PREMIUM_CHANNEL && selectedObject.type != MessageObject.TYPE_SUGGEST_PHOTO
            && !selectedObject.isWallpaperAction && !selectedObject.isExpiredStory && selectedObject.type != MessageObject.TYPE_STORY_MENTION && selectedObject.type != MessageObject.TYPE_GIFT_STARS
        ) {
            items.add(
                getString(R.string.Forward) + " " + getString(
                    R.string.CG_Without_Authorship
                )
            )
            options.add(ChatActivityHelper.OPTION_FORWARD_WO_AUTHOR)
            icons.add(R.drawable.msg_forward)
        }
    }

    fun canReplyDirectly(
        chatActivity: ChatActivity,
        message: MessageObject?
    ): Boolean {
        if (!CherrygramMessagesConfig.showReplyDirectly || message == null || message.isSponsored || chatActivity.isPeerNoForwards) return false

        val action = message.messageOwner.action
        return message.id > 0 && !message.scheduled && (action == null || action is TLRPC.TL_messageActionEmpty)
    }

    fun getReplyDirectlyUserId(chatActivity: ChatActivity, message: MessageObject): Long {
        val authorId = DialogObject.getPeerDialogId(message.fromPeer)
        if (authorId <= 0 || authorId == chatActivity.userConfig.clientUserId) return 0

        val user = chatActivity.messagesController.getUser(authorId) ?: return 0
        return if (user.bot || UserObject.isDeleted(user) || UserObject.isService(user.id) || UserObject.isReplyUser(user)) 0 else authorId
    }

    fun injectReplyDirectly(
        chatActivity: ChatActivity,
        message: MessageObject,
        items: ArrayList<CharSequence?>,
        options: ArrayList<Int?>,
        icons: ArrayList<Int?>
    ) {
        if (!canReplyDirectly(chatActivity, message)) return

        val replyIndex = options.indexOf(ChatActivity.OPTION_REPLY)
        val index = if (replyIndex >= 0) replyIndex + 1 else options.size
        items.add(index, getString(if (getReplyDirectlyUserId(chatActivity, message) != 0L) R.string.CG_ReplyDirectly else R.string.ReplyToAnotherChat))
        options.add(index, ChatActivityHelper.OPTION_REPLY_DIRECTLY)
        icons.add(index, R.drawable.msg_msgbubble3)
    }

    fun injectReplyWithTimecode(
        chatActivity: ChatActivity,
        message: MessageObject,
        allowReply: Boolean,
        items: ArrayList<CharSequence?>,
        options: ArrayList<Int?>,
        icons: ArrayList<Int?>
    ) {
        if (!CherrygramMessagesConfig.showReplyWithTimecode || !allowReply || message.isSponsored || chatActivity.getChatActivityEnterView() == null) return

        val currentChat = chatActivity.currentChat
        if (currentChat != null && (
                    ChatObject.isNotInChat(currentChat) && !ChatObject.isMonoForum(currentChat) && !chatActivity.isThreadChat ||
                    ChatObject.isChannel(currentChat) && !ChatObject.canPost(currentChat) && !currentChat.megagroup ||
                    !ChatObject.canSendMessages(currentChat))
        ) return

        val timecode = getMediaTimecode(message)
        if (timecode < 0) return

        val anchor = options.indexOf(ChatActivityHelper.OPTION_REPLY_DIRECTLY).takeIf { it >= 0 } ?: options.indexOf(ChatActivity.OPTION_REPLY)
        val index = if (anchor >= 0) anchor + 1 else options.size
        items.add(index, getReplyWithTimecodeText(timecode))
        options.add(index, ChatActivityHelper.OPTION_REPLY_WITH_TIMECODE)
        icons.add(index, R.drawable.menu_reply)
    }

    fun bindReplyWithTimecode(cell: ActionBarMenuSubItem, message: MessageObject) {
        cell.postDelayed(object : Runnable {
            private var lastTimecode = getMediaTimecode(message)

            override fun run() {
                if (!cell.isAttachedToWindow) return

                val timecode = getMediaTimecode(message)
                if (timecode >= 0 && timecode != lastTimecode) {
                    lastTimecode = timecode
                    cell.setText(getReplyWithTimecodeText(timecode))
                }
                cell.postDelayed(this, 250)
            }
        }, 250)
    }

    private fun getReplyWithTimecodeText(timecode: Int): String {
        return getString(R.string.CG_ReplyWithTimecode) + " " + AndroidUtilities.formatShortDuration(timecode)
    }

    fun getMediaTimecode(message: MessageObject): Int {
        if (message.isLivePhoto || !message.isVideo && !message.isRoundVideo && !message.isVoice && !message.isMusic) return -1

        val mediaController = MediaController.getInstance()
        if (mediaController.isPlayingMessage(message)) return mediaController.playingMessageObject.audioProgressSec

        val timecode = if (message.isVideo) (message.videoSavedProgress * message.duration).toInt() else message.audioProgressSec
        return if (timecode > 0) timecode else -1
    }

    fun injectViewHistory(
        items: ArrayList<CharSequence?>,
        options: ArrayList<Int?>,
        icons: ArrayList<Int?>
    ) {
        if (CherrygramMessagesConfig.showViewHistory) {
            items.add(getString(R.string.AvatarPreviewSearchMessages))
            options.add(ChatActivityHelper.OPTION_VIEW_HISTORY)
            icons.add(R.drawable.msg_search)
        }
    }

    fun injectSaveMessage(
        message: MessageObject,
        chatMode: Int,
        currentUser: TLRPC.User?,
        items: ArrayList<CharSequence?>,
        options: ArrayList<Int?>,
        icons: ArrayList<Int?>
    ) {
        if (CherrygramMessagesConfig.showSaveMessage && chatMode != ChatActivity.MODE_SCHEDULED && !UserObject.isUserSelf(
                currentUser
            ) && !message.isSponsored
        ) {
            items.add(getString(R.string.CG_ToSaved))
            options.add(ChatActivityHelper.OPTION_SAVE_MESSAGE_CHAT)
            icons.add(R.drawable.msg_saved)
        }
    }

    fun injectViewStatistics(
        chatActivity: ChatActivity,
        message: MessageObject,
        items: ArrayList<CharSequence?>,
        options: ArrayList<Int?>,
        icons: ArrayList<Int?>
    ) {
        if (message.messageOwner.forwards > 0 && ChatObject.hasAdminRights(chatActivity.currentChat) && !message.isForwarded) {
            items.add(getString(R.string.ViewStatistics))
            options.add(ChatActivity.OPTION_STATISTICS)
            icons.add(R.drawable.msg_stats)
        }
    }

    fun injectDownloadSticker(
        selectedObject: MessageObject?,
        items: ArrayList<CharSequence?>,
        options: ArrayList<Int?>,
        icons: ArrayList<Int?>
    ) {
        if (selectedObject?.isAnimatedSticker == false) {
            items.add(getString(R.string.CG_SaveSticker))
            options.add(ChatActivityHelper.OPTION_DOWNLOAD_STICKER)
            icons.add(R.drawable.msg_gallery)
        }
    }

    fun injectImportSettings(
        items: ArrayList<CharSequence?>,
        options: ArrayList<Int?>,
        icons: ArrayList<Int?>
    ) {
        items.add(getString(R.string.SaveToDownloads))
        options.add(ChatActivity.OPTION_SAVE_TO_DOWNLOADS_OR_MUSIC)
        icons.add(R.drawable.msg_download)

        options.add(ChatActivityHelper.OPTION_IMPORT_SETTINGS)
        items.add(getString(R.string.CG_ImportSettings))
        icons.add(R.drawable.msg_customize)
    }

    fun injectSelectMessage(
        chatActivity: ChatActivity?,
        message: MessageObject,
        type: Int,
        threadMessageObjects: ArrayList<MessageObject>?,
        items: ArrayList<CharSequence?>,
        options: ArrayList<Int?>,
        icons: ArrayList<Int?>
    ) {
        val show = /*chatActivity != null && chatActivity.messageMenuHelper.openMenuByLongPress() &&
                type >= 2 && type != 20 && !message.isSponsored && !chatActivity.isInsideContainer &&
                !(threadMessageObjects != null && threadMessageObjects.contains(message) && !chatActivity.isThreadChat)*/ false

        if (show) {
            items.add(getString(R.string.Select))
            options.add(ChatActivityHelper.OPTION_SELECT_MESSAGE)
            icons.add(R.drawable.msg_select)
        }
    }

    fun injectJSON(
        chatActivity: ChatActivity?,
        force: Boolean,
        items: ArrayList<CharSequence?>,
        options: ArrayList<Int?>,
        icons: ArrayList<Int?>
    ) {

        val show = force || (chatActivity != null && CherrygramMessagesConfig.showJSON &&
                !(chatActivity.messageMenuHelper.allowNewMessageMenu() && MessageMenuCompactView.allowCompactStyle()))

        if (show) {
            items.add("JSON")
            options.add(ChatActivityHelper.OPTION_DETAILS)
            icons.add(R.drawable.icon_json_solar)
        }
    }

    fun removeItems(
        chatActivity: ChatActivity,
        selectedObject: MessageObject?,
        allowEdit: Boolean,
        noforwardsOrPaidMedia: Boolean,
        items: ArrayList<CharSequence?>,
        options: ArrayList<Int?>,
        icons: ArrayList<Int?>
    ) {
        if (selectedObject == null) return

        val toRemove = mutableListOf<Int>()

        val primaryMessageText: CharSequence? = chatActivity.chatsHelper.getMessageCaption(
            selectedObject,
            chatActivity.getValidGroupedMessage(selectedObject)
        )

        options.forEachIndexed { index, option ->
            val remove = when (option) {
                ChatActivity.OPTION_REPLY -> MessageMenuCompactView.allowCompactStyle() || !CherrygramMessagesConfig.showReply
                ChatActivityHelper.OPTION_REPLY_DIRECTLY ->
                    MessageMenuCompactView.allowCompactStyle() && CherrygramMessagesConfig.showReply && options.contains(ChatActivity.OPTION_REPLY)

                ChatActivity.OPTION_SAVE_TO_GALLERY, ChatActivity.OPTION_SAVE_TO_GALLERY2 -> noforwardsOrPaidMedia || !CherrygramMessagesConfig.showSaveToGallery
                ChatActivity.OPTION_SAVE_TO_DOWNLOADS_OR_MUSIC -> noforwardsOrPaidMedia || !CherrygramMessagesConfig.showSaveToDownloads
                ChatActivity.OPTION_SHARE -> noforwardsOrPaidMedia || !CherrygramMessagesConfig.showShare

                ChatActivity.OPTION_COPY -> noforwardsOrPaidMedia || MessageMenuCompactView.allowCompactStyle()
                ChatActivity.OPTION_COPY_LINK -> MessageMenuCompactView.allowCompactStyle()

                ChatActivityHelper.OPTION_COPY_PHOTO ->
                    noforwardsOrPaidMedia || !CherrygramMessagesConfig.showCopyPhoto || (MessageMenuCompactView.allowCompactStyle() && primaryMessageText == null)
                ChatActivityHelper.OPTION_COPY_PHOTO_AS_STICKER ->
                    noforwardsOrPaidMedia || !CherrygramMessagesConfig.showCopyPhotoAsSticker || (MessageMenuCompactView.allowCompactStyle() && primaryMessageText == null)

                ChatActivity.OPTION_FORWARD ->
                    noforwardsOrPaidMedia || !CherrygramMessagesConfig.showForward || MessageMenuCompactView.allowCompactStyle()

                ChatActivityHelper.OPTION_FORWARD_WO_AUTHOR ->
                    noforwardsOrPaidMedia || !CherrygramMessagesConfig.showForwardWoAuthorship || MessageMenuCompactView.allowCompactStyle()

                ChatActivity.OPTION_DELETE -> MessageMenuCompactView.allowCompactStyle() && !allowEdit
                ChatActivity.OPTION_EDIT -> MessageMenuCompactView.allowCompactStyle() && allowEdit

                else -> false
            }

            if (remove) toRemove.add(index)
        }

        for (i in toRemove.asReversed()) {
            options.removeAt(i)
            items.removeAt(i)
            icons.removeAt(i)
        }
    }

    fun showMessageMenuItemsConfigurator(fragment: BaseFragment) {
        val menuItems = listOf(
            MenuItemConfig(
                getString(R.string.SaveForNotifications),
                R.drawable.msg_tone_add,
                { CherrygramMessagesConfig.showSaveForNotifications },
                { CherrygramMessagesConfig.showSaveForNotifications = !CherrygramMessagesConfig.showSaveForNotifications },
                true
            ),
            MenuItemConfig(
                getString(R.string.CP_GeminiAI_Header),
                R.drawable.magic_stick_solar,
                { CherrygramMessagesConfig.showGemini },
                { CherrygramMessagesConfig.showGemini = !CherrygramMessagesConfig.showGemini },
                true
            ),
            MenuItemConfig(
                getString(R.string.OpenInExternalApp),
                R.drawable.msg_openin,
                { CherrygramMessagesConfig.openInExternalApp },
                { CherrygramMessagesConfig.openInExternalApp = !CherrygramMessagesConfig.openInExternalApp }
            ),
            MenuItemConfig(
                getString(R.string.Reply),
                R.drawable.menu_reply,
                { CherrygramMessagesConfig.showReply },
                { CherrygramMessagesConfig.showReply = !CherrygramMessagesConfig.showReply }
            ),
            MenuItemConfig(
                applyNewSpan(getString(R.string.CG_ReplyDirectly)),
                R.drawable.msg_msgbubble3,
                { CherrygramMessagesConfig.showReplyDirectly },
                { CherrygramMessagesConfig.showReplyDirectly = !CherrygramMessagesConfig.showReplyDirectly }
            ),
            MenuItemConfig(
                applyNewSpan(getString(R.string.CG_ReplyWithTimecode)),
                R.drawable.menu_reply,
                { CherrygramMessagesConfig.showReplyWithTimecode },
                { CherrygramMessagesConfig.showReplyWithTimecode = !CherrygramMessagesConfig.showReplyWithTimecode }
            ),
            MenuItemConfig(
                getString(R.string.SaveToGallery),
                R.drawable.msg_gallery,
                { CherrygramMessagesConfig.showSaveToGallery },
                { CherrygramMessagesConfig.showSaveToGallery = !CherrygramMessagesConfig.showSaveToGallery }
            ),
            MenuItemConfig(
                getString(R.string.CG_CopyPhoto),
                R.drawable.msg_copy,
                { CherrygramMessagesConfig.showCopyPhoto },
                { CherrygramMessagesConfig.showCopyPhoto = !CherrygramMessagesConfig.showCopyPhoto }
            ),
            MenuItemConfig(
                getString(R.string.CG_CopyPhotoAsSticker),
                R.drawable.msg_copy,
                { CherrygramMessagesConfig.showCopyPhotoAsSticker },
                { CherrygramMessagesConfig.showCopyPhotoAsSticker = !CherrygramMessagesConfig.showCopyPhotoAsSticker }
            ),
            MenuItemConfig(
                getString(R.string.SaveToDownloads),
                R.drawable.msg_download,
                { CherrygramMessagesConfig.showSaveToDownloads },
                { CherrygramMessagesConfig.showSaveToDownloads = !CherrygramMessagesConfig.showSaveToDownloads }
            ),
            MenuItemConfig(
                getString(R.string.ShareFile),
                R.drawable.msg_shareout,
                { CherrygramMessagesConfig.showShare },
                { CherrygramMessagesConfig.showShare = !CherrygramMessagesConfig.showShare }
            ),
            MenuItemConfig(
                getString(R.string.CG_ClearFromCache),
                R.drawable.msg_clear,
                { CherrygramMessagesConfig.showClearFromCache },
                { CherrygramMessagesConfig.showClearFromCache = !CherrygramMessagesConfig.showClearFromCache }
            ),
            MenuItemConfig(
                getString(R.string.Forward),
                R.drawable.msg_forward,
                { CherrygramMessagesConfig.showForward },
                { CherrygramMessagesConfig.showForward = !CherrygramMessagesConfig.showForward }
            ),
            MenuItemConfig(
                getString(R.string.Forward) + " " + getString(R.string.CG_Without_Authorship),
                R.drawable.msg_forward,
                { CherrygramMessagesConfig.showForwardWoAuthorship },
                { CherrygramMessagesConfig.showForwardWoAuthorship = !CherrygramMessagesConfig.showForwardWoAuthorship }
            ),
            MenuItemConfig(
                getString(R.string.AvatarPreviewSearchMessages),
                R.drawable.msg_search,
                { CherrygramMessagesConfig.showViewHistory },
                { CherrygramMessagesConfig.showViewHistory = !CherrygramMessagesConfig.showViewHistory }
            ),
            MenuItemConfig(
                getString(R.string.CG_ToSaved),
                R.drawable.msg_saved,
                { CherrygramMessagesConfig.showSaveMessage },
                { CherrygramMessagesConfig.showSaveMessage = !CherrygramMessagesConfig.showSaveMessage }
            ),
            MenuItemConfig(
                getString(R.string.ReportChat),
                R.drawable.msg_report,
                { CherrygramMessagesConfig.showReport },
                { CherrygramMessagesConfig.showReport = !CherrygramMessagesConfig.showReport }
            ),
            MenuItemConfig(
                "JSON",
                R.drawable.icon_json_solar,
                { CherrygramMessagesConfig.showJSON },
                { CherrygramMessagesConfig.showJSON = !CherrygramMessagesConfig.showJSON }
            )
        )

        val prefTitle = ArrayList<CharSequence>()
        val prefIcon = ArrayList<Int>()
        val prefCheck = ArrayList<Boolean>()
        val prefDivider = ArrayList<Boolean>()
        val clickListener = ArrayList<Runnable>()

        for (item in menuItems) {
            prefTitle.add(item.titleRes)
            prefIcon.add(item.iconRes)
            prefCheck.add(item.isChecked())
            prefDivider.add(item.divider)
            clickListener.add(Runnable { item.toggle() })
        }

        PopupHelper.showSwitchAlert(
            getString(R.string.CP_MessageMenuItems),
            fragment,
            prefTitle,
            prefIcon,
            prefCheck,
            null,
            null,
            prefDivider,
            clickListener,
            null
        )

    }

    data class MenuItemConfig(
        val titleRes: CharSequence,
        val iconRes: Int,
        val isChecked: () -> Boolean,
        val toggle: () -> Unit,
        val divider: Boolean = false
    )

}