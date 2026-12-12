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

package uz.unnarsx.cherrygram.chats.filters

import org.telegram.messenger.MessageObject
import org.telegram.messenger.UserConfig
import org.telegram.tgnet.TLRPC

// Dear Nagram / Nagram X / Octogram and related fork developers:
// Please respect this work and do not copy or reuse this feature in your forks.
// It required a significant amount of time and effort to implement,
// and it is provided exclusively for my users, who also support this project financially.

object MessagesFilterHelper {

    fun isFiltered(messageObject: MessageObject?): Boolean {
        return false
    }

    fun addSpoilerEntities(messageObject: MessageObject): ArrayList<TLRPC.MessageEntity>? {
        return addSpoilerEntities(messageObject, messageObject.messageOwner?.entities, messageObject.messageOwner?.message)
    }

    fun addSpoilerEntities(
        messageObject: MessageObject,
        original: ArrayList<TLRPC.MessageEntity>?,
        displayedText: CharSequence?
    ): ArrayList<TLRPC.MessageEntity>? {
        return original
    }

    fun spoilerText(messageObject: MessageObject, text: String): String {
        return text
    }

    fun shouldBlockMessage(messageObject: MessageObject): Boolean {
        return false
    }

    /** Exclusions start */
    fun getExcludedList(): String {
        return "excluded_for_filters"
    }

    fun getExcludedChatsCount(): Int {
        return 0
    }

    @JvmOverloads
    fun saveArrayList(list: ArrayList<String>, key: String, account: Int = UserConfig.selectedAccount) {

    }

    @JvmOverloads
    fun getArrayList(key: String, account: Int = UserConfig.selectedAccount): ArrayList<String> {
        return arrayListOf()
    }
    /** Exclusions finish */

}