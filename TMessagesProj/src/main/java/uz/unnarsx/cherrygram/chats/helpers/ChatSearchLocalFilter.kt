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

package uz.unnarsx.cherrygram.chats.helpers

import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.MessageObject
import org.telegram.messenger.MessagesController
import org.telegram.messenger.UserConfig
import org.telegram.messenger.Utilities
import org.telegram.tgnet.ConnectionsManager
import org.telegram.tgnet.RequestDelegate
import org.telegram.tgnet.TLObject
import org.telegram.tgnet.TLRPC
import org.telegram.ui.Components.Reactions.ReactionsLayoutInBubble
import uz.unnarsx.cherrygram.core.configs.CherrygramChatsConfig

class ChatSearchLocalFilter(private val account: Int) {

    companion object {
        private const val PAGE_SIZE = 100
        private const val WANTED_MATCHES = 10
        private const val MAX_PAGES_PER_SCAN = 5
        private const val MAX_FLOOD_WAIT_SEC = 60
        private const val PAGE_DELAY_MS = 300L

        @JvmStatic
        fun getSearchFilterType(): TLRPC.MessagesFilter = when (CherrygramChatsConfig.messagesSearchFilter) {
            CherrygramChatsConfig.FILTER_PHOTOS -> TLRPC.TL_inputMessagesFilterPhotos()
            CherrygramChatsConfig.FILTER_VIDEOS -> TLRPC.TL_inputMessagesFilterVideo()
            CherrygramChatsConfig.FILTER_VOICE_MESSAGES -> TLRPC.TL_inputMessagesFilterVoice()
            CherrygramChatsConfig.FILTER_VIDEO_MESSAGES -> TLRPC.TL_inputMessagesFilterRoundVideo()
            CherrygramChatsConfig.FILTER_FILES -> TLRPC.TL_inputMessagesFilterDocument()
            CherrygramChatsConfig.FILTER_MUSIC -> TLRPC.TL_inputMessagesFilterMusic()
            CherrygramChatsConfig.FILTER_GIFS -> TLRPC.TL_inputMessagesFilterGif()
            CherrygramChatsConfig.FILTER_GEO -> TLRPC.TL_inputMessagesFilterGeo()
            CherrygramChatsConfig.FILTER_CONTACTS -> TLRPC.TL_inputMessagesFilterContacts()
            CherrygramChatsConfig.FILTER_MENTIONS -> TLRPC.TL_inputMessagesFilterMyMentions()
            else -> TLRPC.TL_inputMessagesFilterEmpty()
        }

        @JvmStatic
        fun getSearchFilterOrNull(): TLRPC.MessagesFilter? {
            return getSearchFilterType().takeUnless { it is TLRPC.TL_inputMessagesFilterEmpty }
        }
    }

    @Volatile private var generation = 0
    @Volatile private var pendingRequestId = 0

    private var planKey: String? = null
    private var planReady = false
    private var active = false

    private var senderIsLocal = false
    private var senderPeerId = 0L
    private var mediaFilter: TLRPC.MessagesFilter? = null

    private val cursor = IntArray(2)
    private val exhausted = BooleanArray(2)
    private val skipped = IntArray(2)

    private class Scan(
        val generation: Int,
        val source: Int,
        val senderIsLocal: Boolean,
        val senderPeerId: Long,
        val mediaFilter: TLRPC.MessagesFilter?,
        val delegate: RequestDelegate,
        val flags: Int,
        var cursor: Int
    ) {
        val matched = ArrayList<TLRPC.Message>()
        val users = ArrayList<TLRPC.User>()
        val chats = ArrayList<TLRPC.Chat>()
        var pages = 0
        var skipped = 0
        var exhausted = false
    }

    fun prepare(
        query: String?,
        dialogId: Long,
        replyMessageId: Long,
        user: TLRPC.User?,
        chat: TLRPC.Chat?,
        reaction: ReactionsLayoutInBubble.VisibleReaction?,
        filter: TLRPC.MessagesFilter?,
        onReady: Runnable
    ): Boolean {
        cursor.fill(0)
        exhausted.fill(false)
        skipped.fill(0)

        val sender = user?.id ?: chat?.let { -it.id } ?: 0L
        if (sender == 0L || filter == null) {
            reset()
            return false
        }

        val key = "$dialogId|$replyMessageId|$sender|${filter.javaClass.name}|$query|${reaction?.let { it.emojicon.toString() + it.documentId } ?: ""}"
        if (planReady && key == planKey) {
            active = true
            return false
        }

        val dialogPeer = MessagesController.getInstance(account).getInputPeer(dialogId)
        val senderPeer = if (user != null) MessagesController.getInputPeer(user) else MessagesController.getInputPeer(chat)
        if (dialogPeer == null || senderPeer == null) {
            reset()
            return false
        }

        planKey = key
        planReady = false
        active = false
        senderPeerId = sender
        mediaFilter = filter
        val myGeneration = ++generation

        val byType = newCountRequest(dialogPeer, query, dialogId, replyMessageId, reaction).apply {
            this.filter = filter
        }
        val bySender = newCountRequest(dialogPeer, query, dialogId, replyMessageId, reaction).apply {
            from_id = senderPeer
            this.filter = TLRPC.TL_inputMessagesFilterEmpty()
        }

        val totals = intArrayOf(-1, -1)
        val cm = ConnectionsManager.getInstance(account)
        cm.sendRequest(byType) { response, _ ->
            AndroidUtilities.runOnUIThread { onTotal(myGeneration, 0, response, totals, onReady) }
        }
        cm.sendRequest(bySender) { response, _ ->
            AndroidUtilities.runOnUIThread { onTotal(myGeneration, 1, response, totals, onReady) }
        }
        return true
    }

    fun applyTo(req: TLRPC.TL_messages_search, paged: Boolean) {
        if (!active) return
        if (senderIsLocal) {
            req.from_id = null
            req.flags = req.flags and 1.inv()
        } else {
            req.filter = TLRPC.TL_inputMessagesFilterEmpty()
        }
        if (paged) {
            req.limit = PAGE_SIZE
        }
    }

    fun sendRequest(source: Int, req: TLRPC.TL_messages_search, delegate: RequestDelegate, flags: Int): Int {
        if (!active) {
            return ConnectionsManager.getInstance(account).sendRequest(req, delegate, flags)
        }
        val scan = Scan(generation, source, senderIsLocal, senderPeerId, mediaFilter, delegate, flags, req.offset_id)
        return loadPage(scan, req)
    }

    fun isActive(): Boolean = active

    fun isEndReached(source: Int, serverValue: Boolean): Boolean = if (active) exhausted[source] else serverValue

    fun getOffsetId(source: Int, fallback: Int): Int = if (active) cursor[source] else fallback

    fun cancel() {
        generation++
        val id = pendingRequestId
        if (id != 0) {
            ConnectionsManager.getInstance(account).cancelRequest(id, true)
            pendingRequestId = 0
        }
    }

    fun reset() {
        cancel()
        planKey = null
        planReady = false
        active = false
    }

    private fun newCountRequest(
        peer: TLRPC.InputPeer,
        query: String?,
        dialogId: Long,
        replyMessageId: Long,
        reaction: ReactionsLayoutInBubble.VisibleReaction?
    ): TLRPC.TL_messages_search {
        val req = TLRPC.TL_messages_search()
        req.peer = peer
        req.q = query
        req.limit = 1
        if (replyMessageId != 0L) {
            val mc = MessagesController.getInstance(account)
            if (dialogId == UserConfig.getInstance(account).getClientUserId() || mc.isMonoForum(dialogId)) {
                req.saved_peer_id = mc.getInputPeer(replyMessageId)
                req.flags = req.flags or 4
            } else {
                req.top_msg_id = replyMessageId.toInt()
                req.flags = req.flags or 2
            }
        }
        if (reaction != null) {
            req.saved_reaction.add(reaction.toTLReaction())
            req.flags = req.flags or 8
        }
        return req
    }

    private fun onTotal(myGeneration: Int, index: Int, response: TLObject?, totals: IntArray, onReady: Runnable) {
        if (myGeneration != generation) return
        totals[index] = if (response is TLRPC.messages_Messages) totalOf(response) else Int.MAX_VALUE
        if (totals[0] < 0 || totals[1] < 0) return
        senderIsLocal = totals[0] <= totals[1]
        planReady = true
        active = true
        onReady.run()
    }

    private fun loadPage(scan: Scan, req: TLRPC.TL_messages_search): Int {
        scan.pages++
        val id = ConnectionsManager.getInstance(account).sendRequest(req, { response, error ->
            onPage(scan, req, response, error)
        }, scan.flags)
        pendingRequestId = id
        return id
    }

    private fun onPage(scan: Scan, req: TLRPC.TL_messages_search, response: TLObject?, error: TLRPC.TL_error?) {
        if (scan.generation != generation) return

        if (response !is TLRPC.messages_Messages) {
            val wait = floodWaitSeconds(error)
            if (wait in 1..MAX_FLOOD_WAIT_SEC) {
                Utilities.stageQueue.postRunnable({
                    if (scan.generation == generation) loadPage(scan, req)
                }, wait * 1000L)
                return
            }
            pendingRequestId = 0
            scan.delegate.run(response, error)
            return
        }

        val room = req.limit - 1
        val take = minOf(response.messages.size, room)
        var consumed = 0
        while (consumed < take && scan.matched.size < room) {
            val message = response.messages[consumed++]
            if (accepts(scan, message)) scan.matched.add(message) else scan.skipped++
        }
        scan.users.addAll(response.users)
        scan.chats.addAll(response.chats)
        if (consumed > 0) {
            scan.cursor = response.messages[consumed - 1].id
        }
        scan.exhausted = consumed == take && response.messages.size < req.limit

        val found = scan.matched.size
        val needMore = found == 0 || (found < WANTED_MATCHES && scan.pages < MAX_PAGES_PER_SCAN)
        if (!scan.exhausted && needMore) {
            val next = cloneRequest(req).apply { offset_id = scan.cursor }
            Utilities.stageQueue.postRunnable({
                if (scan.generation == generation) loadPage(scan, next)
            }, PAGE_DELAY_MS)
            return
        }

        pendingRequestId = 0
        cursor[scan.source] = scan.cursor
        exhausted[scan.source] = scan.exhausted
        skipped[scan.source] += scan.skipped

        val result = TLRPC.TL_messages_messagesSlice()
        result.messages = scan.matched
        result.users = scan.users
        result.chats = scan.chats
        result.count = maxOf(totalOf(response) - skipped[scan.source], found)
        scan.delegate.run(result, null)
    }

    private fun accepts(scan: Scan, message: TLRPC.Message): Boolean {
        return if (scan.senderIsLocal) {
            MessageObject.getPeerId(message.from_id) == scan.senderPeerId
        } else {
            matchesMediaType(message, scan.mediaFilter)
        }
    }

    private fun floodWaitSeconds(error: TLRPC.TL_error?): Int {
        val text = error?.text ?: return 0
        return if (text.startsWith("FLOOD_WAIT_")) Utilities.parseInt(text) else 0
    }

    private fun totalOf(res: TLRPC.messages_Messages): Int {
        return if (res is TLRPC.TL_messages_messagesSlice || res is TLRPC.TL_messages_channelMessages) res.count else res.messages.size
    }

    private fun cloneRequest(src: TLRPC.TL_messages_search): TLRPC.TL_messages_search {
        return TLRPC.TL_messages_search().also {
            it.flags = src.flags
            it.peer = src.peer
            it.q = src.q
            it.from_id = src.from_id
            it.saved_peer_id = src.saved_peer_id
            it.saved_reaction = src.saved_reaction
            it.top_msg_id = src.top_msg_id
            it.filter = src.filter
            it.min_date = src.min_date
            it.max_date = src.max_date
            it.offset_id = src.offset_id
            it.add_offset = src.add_offset
            it.limit = src.limit
            it.max_id = src.max_id
            it.min_id = src.min_id
            it.hash = src.hash
        }
    }

    private fun matchesMediaType(message: TLRPC.Message, filter: TLRPC.MessagesFilter?): Boolean {
        val media = MessageObject.getMedia(message)
        val doc = media?.document
        return when (filter) {
            is TLRPC.TL_inputMessagesFilterPhotos -> media is TLRPC.TL_messageMediaPhoto
            is TLRPC.TL_inputMessagesFilterVideo -> MessageObject.isVideoDocument(doc)
            is TLRPC.TL_inputMessagesFilterVoice -> MessageObject.isVoiceDocument(doc)
            is TLRPC.TL_inputMessagesFilterRoundVideo -> MessageObject.isRoundVideoDocument(doc)
            is TLRPC.TL_inputMessagesFilterMusic -> MessageObject.isMusicDocument(doc)
            is TLRPC.TL_inputMessagesFilterGif -> MessageObject.isGifDocument(doc)
            is TLRPC.TL_inputMessagesFilterGeo -> MessageObject.isLocationMessage(message)
            is TLRPC.TL_inputMessagesFilterContacts -> media is TLRPC.TL_messageMediaContact
            is TLRPC.TL_inputMessagesFilterMyMentions -> message.mentioned
            is TLRPC.TL_inputMessagesFilterDocument -> doc != null
                    && !MessageObject.isVideoDocument(doc)
                    && !MessageObject.isRoundVideoDocument(doc)
                    && !MessageObject.isVoiceDocument(doc)
                    && !MessageObject.isMusicDocument(doc)
                    && !MessageObject.isGifDocument(doc)
                    && !MessageObject.isStickerDocument(doc)
                    && !MessageObject.isAnimatedStickerDocument(doc, true)
            else -> true
        }
    }

}
