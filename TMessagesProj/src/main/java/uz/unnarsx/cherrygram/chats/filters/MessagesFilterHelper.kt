/**
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 */

package uz.unnarsx.cherrygram.chats.filters

import org.telegram.messenger.ChatObject
import org.telegram.messenger.DialogObject
import org.telegram.messenger.LocaleController
import org.telegram.messenger.MessageObject
import org.telegram.messenger.MessagesController
import org.telegram.messenger.UserConfig
import org.telegram.tgnet.TLRPC
import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig as Config
import java.util.BitSet

/** Public-build implementation. Only synthesizes local display entities; never edits the TL message. */
object MessagesFilterHelper {
    private val generation = java.util.concurrent.atomic.AtomicInteger()
    fun invalidateRules() { generation.incrementAndGet() }
    fun revision(): Int = generation.get()

    private const val EXCLUSIONS = "excluded_for_filters"
    private data class Rules(val text: String, val exact: Boolean, val translit: Boolean, val words: FilterWords)
    @Volatile private var cached: Rules? = null

    private fun words(): FilterWords {
        val spec = Config.msgFiltersElements
        val exact = Config.msgFiltersMatchExactWord
        val translit = Config.msgFiltersDetectTranslit
        cached?.let { if (it.text == spec && it.exact == exact && it.translit == translit) return it.words }
        val rules = FilterWords(spec, exact, if (translit) FilterWords.Transliterator { LocaleController.getInstance().getTranslitString(it) } else null)
        cached = Rules(spec, exact, translit, rules)
        return rules
    }

    private fun eligible(obj: MessageObject): Boolean {
        val msg = obj.messageOwner ?: return false
        if (!Config.enableMsgFilters || msg.out || msg.peer_id == null || msg.action != null) return false
        val did = obj.dialogId
        val account = UserConfig.getInstance(obj.currentAccount)
        if (did == account.clientUserId || account.preferences.getStringSet(EXCLUSIONS, emptySet())?.contains(did.toString()) == true) return false
        val mc = MessagesController.getInstance(obj.currentAccount)
        if (DialogObject.isUserDialog(did)) return if (mc.getUser(did)?.bot == true) !Config.excludeBots else !Config.excludeUsers
        if (DialogObject.isChatDialog(did)) return if (ChatObject.isChannelAndNotMegaGroup(mc.getChat(-did))) !Config.excludeChannels else !Config.excludeGroups
        return false
    }

    private fun blocked(obj: MessageObject): Boolean {
        if (!Config.msgFiltersHideFromBlocked) return false
        val peers = MessagesController.getInstance(obj.currentAccount).blockePeers
        return (DialogObject.isUserDialog(obj.dialogId) && peers.indexOfKey(obj.dialogId) >= 0) ||
                peers.indexOfKey(obj.senderId) >= 0 || obj.forwardedFromId?.let { peers.indexOfKey(it) >= 0 } == true
    }

    private fun linked(obj: MessageObject, rules: FilterWords): Boolean {
        if (!Config.msgFiltersDetectEntities) return false
        val text = obj.messageOwner.message.orEmpty()
        return obj.messageOwner.entities?.any { entity ->
            val url = when (entity) {
                is TLRPC.TL_messageEntityTextUrl -> entity.url.orEmpty()
                is TLRPC.TL_messageEntityUrl -> if (entity.offset >= 0 && entity.length > 0 && entity.offset <= text.length - entity.length)
                    text.substring(entity.offset, entity.offset + entity.length) else ""
                else -> ""
            }
            url.isNotEmpty() && !rules.ranges(url).isEmpty
        } == true
    }

    private fun matches(obj: MessageObject, text: String): BitSet {
        val rules = words()
        val result = rules.ranges(text)
        if (blocked(obj) || linked(obj, rules) || (Config.msgFiltersHideAllUnderSpoiler &&
                (!result.isEmpty || (text != obj.messageOwner.message && !rules.ranges(obj.messageOwner.message.orEmpty()).isEmpty)))) result.set(0, text.length)
        return result
    }

    fun shouldBlockMessage(obj: MessageObject): Boolean {
        if (!eligible(obj)) return false
        val rules = words()
        return blocked(obj) || !rules.ranges(obj.messageOwner.message.orEmpty()).isEmpty || linked(obj, rules)
    }

    fun addSpoilerEntities(obj: MessageObject) = addSpoilerEntities(obj, obj.messageOwner?.entities, obj.messageOwner?.message)

    fun addSpoilerEntities(obj: MessageObject, original: ArrayList<TLRPC.MessageEntity>?, displayed: CharSequence?): ArrayList<TLRPC.MessageEntity>? {
        if (displayed.isNullOrEmpty() || !eligible(obj)) return original
        val ranges = matches(obj, displayed.toString())
        if (ranges.isEmpty) return original
        val result = ArrayList<TLRPC.MessageEntity>(original.orEmpty())
        if (Config.msgFiltersCollapseAutomatically && ranges.nextClearBit(0) >= displayed.length && result.none { it is TLRPC.TL_messageEntityBlockquote }) {
            result.add(TLRPC.TL_messageEntityBlockquote().apply { offset = 0; length = displayed.length; collapsed = true })
        }
        var start = ranges.nextSetBit(0)
        while (start >= 0) {
            val end = ranges.nextClearBit(start)
            result.add(TLRPC.TL_messageEntitySpoiler().apply { offset = start; length = end - start })
            start = ranges.nextSetBit(end)
        }
        return result
    }

    fun spoilerText(obj: MessageObject, text: String): String {
        if (!eligible(obj)) return text
        val ranges = matches(obj, text)
        if (ranges.isEmpty) return text
        return text.mapIndexed { i, c -> if (ranges[i]) '•' else c }.joinToString("")
    }

    fun excluded(account: Int): Set<String> = UserConfig.getInstance(account).preferences.getStringSet(EXCLUSIONS, emptySet()).orEmpty()
    fun setExcluded(account: Int, ids: Set<String>) = UserConfig.getInstance(account).preferences.edit().putStringSet(EXCLUSIONS, HashSet(ids)).apply()
}
