package org.telegram.messenger;

import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;

/** Build one history watermark from the peer resolved by the requesting account. No global
 * selected account, network access or local unread updates here. Secret/saved histories use
 * different methods. The same routing is used for ordinary and explicitly released reads. */
final class CloudReadHistory {
    private CloudReadHistory() {}

    static TLObject request(TLRPC.InputPeer peer, int threadId, int throughId) {
        if (threadId != 0) {
            TLRPC.TL_messages_readDiscussion req = new TLRPC.TL_messages_readDiscussion();
            req.peer = peer;
            req.msg_id = threadId;
            req.read_max_id = throughId;
            return req;
        }
        if (peer instanceof TLRPC.TL_inputPeerChannel || peer instanceof TLRPC.TL_inputPeerChannelFromMessage) {
            TLRPC.TL_channels_readHistory req = new TLRPC.TL_channels_readHistory();
            if (peer instanceof TLRPC.TL_inputPeerChannelFromMessage from) {
                TLRPC.TL_inputChannelFromMessage channel = new TLRPC.TL_inputChannelFromMessage();
                channel.peer = from.peer;
                channel.msg_id = from.msg_id;
                req.channel = channel;
            } else {
                req.channel = new TLRPC.TL_inputChannel();
                req.channel.access_hash = peer.access_hash;
            }
            req.channel.channel_id = peer.channel_id;
            req.max_id = throughId;
            return req;
        }
        TLRPC.TL_messages_readHistory req = new TLRPC.TL_messages_readHistory();
        req.peer = peer;
        req.max_id = throughId;
        return req;
    }
}
