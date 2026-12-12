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

package uz.unnarsx.cherrygram.helpers

import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.FileLoader
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.MessageObject
import org.telegram.messenger.R
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.AnimatedEmojiDrawable
import org.telegram.ui.Components.EmojiPacksAlert
import org.telegram.ui.Components.StickersAlert
import org.telegram.ui.PhotoViewer.PhotoViewerActionBarContainer
import uz.unnarsx.cherrygram.core.helpers.CGResourcesHelper

class PhotoViewerHelper(
    private val avatarsArr: ArrayList<TLRPC.Photo?>,
    private var switchingToIndex: Int,
    private var avatarsDialogId: Long,
    private var parentFragment: BaseFragment,
    private var actionBarContainer: PhotoViewerActionBarContainer
) {

    init {
        actionBarContainer.subtitleTextView?.apply {
            setOnClickListener(null)
            isClickable = false
        }
    }

    private val currentAvatar: TLRPC.Photo?
        get() = avatarsArr.getOrNull(switchingToIndex)

    fun getUserFull(): TLRPC.UserFull? {
        return parentFragment.messagesController.getUserFull(avatarsDialogId)
    }

    fun getUserAvatarDate(): String {
        currentAvatar?.date?.takeIf { it != 0 }?.let {
            return formatDate(it, null)
        }

        val userFull = getUserFull() ?: return ""

        userFull.fallback_photo?.date?.takeIf { it != 0 }?.let {
            return formatDate(it, getString(R.string.FallbackTooltip))
        }
        userFull.personal_photo?.date?.takeIf { it != 0 }?.let {
            return formatDate(it, getString(R.string.CustomAvatarTooltip))
        }
        return ""
    }

    private fun formatDate(date: Int, subtitle: String?): String {
        val formattedDate = CGResourcesHelper.createDateAndTime(date.toLong())
        return subtitle?.let { "$formattedDate | $it" } ?: formattedDate
    }

    fun getEmojiMarkup(): TLRPC.VideoSize? {
        val photo = when (val avatar = currentAvatar) {
            is TLRPC.TL_photoEmpty -> getUserFull()?.profile_photo
            else -> avatar
        }

        val videoSizes = photo?.video_sizes?.takeIf { it.isNotEmpty() } ?: return null
        return FileLoader.getEmojiMarkup(videoSizes)
    }

    fun fetchSetId(animated: Boolean) {
        val emojiMarkup = getEmojiMarkup() ?: return
        val subtitleView = actionBarContainer.subtitleTextView ?: return
        val subtitle = StringBuilder(getUserAvatarDate())

        when (emojiMarkup) {
            is TLRPC.TL_videoSizeEmojiMarkup -> {
                val documentId = emojiMarkup.emoji_id
                subtitleView.setOnClickListener {
                    AnimatedEmojiDrawable.getDocumentFetcher(parentFragment.currentAccount)
                        .fetchDocument(documentId) { document ->
                            AndroidUtilities.runOnUIThread {
                                val context = parentFragment.context ?: return@runOnUIThread
                                val inputSet = MessageObject.getInputStickerSet(document) ?: return@runOnUIThread
                                EmojiPacksAlert(
                                    parentFragment,
                                    context,
                                    parentFragment.resourceProvider,
                                    arrayListOf(inputSet)
                                ).show()
                            }
                        }
                }
                subtitle.append(" | ").append(getString(R.string.CG_OpenEmojiPack))
            }

            is TLRPC.TL_videoSizeStickerMarkup -> {
                val stickerSet = emojiMarkup.stickerset ?: return
                val inputStickerSet = TLRPC.TL_inputStickerSetID().apply {
                    access_hash = stickerSet.access_hash
                    id = stickerSet.id
                }
                subtitleView.setOnClickListener {
                    val context = parentFragment.context ?: return@setOnClickListener
                    StickersAlert(
                        context,
                        parentFragment,
                        inputStickerSet,
                        null,
                        null,
                        parentFragment.resourceProvider,
                        true
                    ).show()
                }
                subtitle.append(" | ").append(getString(R.string.CG_OpenStickerPack))
            }
        }

        actionBarContainer.setSubtitle(subtitle.toString(), animated)
    }

    fun getSubtitle(): CharSequence {
        if (avatarsDialogId > 0) {
            return getUserAvatarDate()
        }

        val messagesController = parentFragment.messagesController
        if (messagesController.getChat(-avatarsDialogId) == null) {
            return ""
        }

        currentAvatar?.date?.takeIf { it != 0 }?.let {
            return CGResourcesHelper.createDateAndTime(it.toLong())
        }
        messagesController.getChatFull(-avatarsDialogId)?.chat_photo?.date?.takeIf { it != 0 }?.let {
            return CGResourcesHelper.createDateAndTime(it.toLong())
        }
        return ""
    }

    fun release() {
        switchingToIndex = 0
        avatarsDialogId = 0
    }

}