package org.telegram.messenger;

import org.junit.Test;
import org.telegram.tgnet.TLRPC;
import static org.junit.Assert.*;

public class CloudReadHistoryTest {
    @Test public void privateAndGroupReadsKeepTheSuppliedPeer() {
        for (TLRPC.InputPeer peer : new TLRPC.InputPeer[]{new TLRPC.TL_inputPeerUser(), new TLRPC.TL_inputPeerChat()}) {
            var req = (TLRPC.TL_messages_readHistory) CloudReadHistory.request(peer, 0, 35);
            assertSame(peer, req.peer);
            assertEquals(35, req.max_id);
        }
    }

    @Test public void threadReadNeverEmitsTheChannelsParentWatermark() {
        var channel = new TLRPC.TL_inputPeerChannel();
        channel.channel_id = 18; channel.access_hash = 72;
        var topic = (TLRPC.TL_messages_readDiscussion) CloudReadHistory.request(channel, 11, 42);
        assertSame(channel, topic.peer);
        assertEquals(11, topic.msg_id);
        assertEquals(42, topic.read_max_id);
        var parent = (TLRPC.TL_channels_readHistory) CloudReadHistory.request(channel, 0, 13);
        assertEquals(18, parent.channel.channel_id);
        assertEquals(72, parent.channel.access_hash);
        assertEquals(13, parent.max_id);
    }

    @Test public void channelFromMessageRetainsItsOriginalAccountPeerAndMessage() {
        var from = new TLRPC.TL_inputPeerChannelFromMessage();
        from.channel_id = 27; from.msg_id = 81; from.peer = new TLRPC.TL_inputPeerChat();
        var req = (TLRPC.TL_channels_readHistory) CloudReadHistory.request(from, 0, 94);
        var channel = (TLRPC.TL_inputChannelFromMessage) req.channel;
        assertSame(from.peer, channel.peer);
        assertEquals(81, channel.msg_id);
        assertEquals(27, channel.channel_id);
        assertEquals(94, req.max_id);
    }
}
