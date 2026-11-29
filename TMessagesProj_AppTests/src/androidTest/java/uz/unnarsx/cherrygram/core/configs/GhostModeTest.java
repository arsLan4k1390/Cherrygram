package uz.unnarsx.cherrygram.core.configs;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.telegram.messenger.DialogObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.*;

public class GhostModeTest {
    private SharedPreferences prefs;
    private GhostMode ghost;
    private final long self = 1, alice = 2, bob = 3;

    private GhostMode.Receipt main(long did) { return new GhostMode.Receipt(did, 0); }

    @Before public void setUp() {
        prefs = InstrumentationRegistry.getInstrumentation().getContext().getSharedPreferences("ghost-test", Context.MODE_PRIVATE);
        prefs.edit().clear().commit();
        ghost = new GhostMode(prefs);
    }

    @After public void tearDown() {
        prefs.edit().clear().commit();
    }

    @Test public void offByDefaultAndExceptionsAreOnlyForPrivatePeers() {
        assertFalse(ghost.hidesActivity(alice, self));
        ghost.setEnabled(true);
        ghost.setExceptions(new ArrayList<>(Arrays.asList(bob, -42L)));
        assertTrue(ghost.hidesActivity(alice, self));
        assertFalse(ghost.hidesActivity(bob, self));
        assertFalse(ghost.hidesActivity(self, self));
        assertFalse(ghost.hidesActivity(-42, self));
        assertFalse(ghost.hidesActivity(DialogObject.makeEncryptedDialogId(42), self));
        assertFalse(ghost.hidesActivity(DialogObject.makeFolderDialogId(42), self));
        assertEquals(1, ghost.getExceptions().size());
        assertTrue(ghost.hideOnline());
        ghost.setHideOnline(false);
        GhostMode reopened = new GhostMode(prefs);
        assertFalse(reopened.hideOnline());
        assertTrue(reopened.hidesActivity(alice, self));
        assertFalse(reopened.hidesActivity(bob, self));
    }

    @Test public void replyAndReconnectNeverReleaseNewerMessagesOrOtherChats() {
        ghost.setEnabled(true);
        assertTrue(ghost.deferRead(alice, self, 0, 10));
        assertEquals(0, ghost.readyToSend(main(alice), self)); // composing or a failed send changes nothing
        ghost.releaseAfterReply(main(bob), 11);
        assertEquals(0, ghost.readyToSend(main(alice), self));
        ghost.deferRead(alice, self, 0, 14); // another incoming message preceded the outgoing acknowledgement
        ghost.releaseAfterReply(main(alice), 12);
        assertEquals(12, ghost.readyToSend(main(alice), self));
        ghost = new GhostMode(prefs); // reconnect after a failed/incomplete receipt RPC
        assertEquals(12, ghost.readyToSend(main(alice), self));
        ghost.acknowledge(main(alice), 12);
        assertEquals(14, ghost.pendingRead(main(alice)));
        assertEquals(0, ghost.readyToSend(main(alice), self));
        ghost.setExceptions(new ArrayList<>(Collections.singletonList(alice)));
        assertEquals(14, ghost.readyToSend(main(alice), self));
        ghost.acknowledge(main(alice), 14);
        assertEquals(0, ghost.readyToSend(main(alice), self));
    }

    @Test public void accountPreferencesAndOnlineRulesAreSeparate() {
        SharedPreferences other = InstrumentationRegistry.getInstrumentation().getContext().getSharedPreferences("other-ghost-test", Context.MODE_PRIVATE);
        other.edit().clear().commit();
        ghost.setEnabled(true);
        ghost.deferRead(alice, self, 0, 10);
        GhostMode otherSlot = new GhostMode(other);
        assertFalse(otherSlot.isEnabled());
        assertEquals(0, otherSlot.pendingRead(main(alice)));
        ghost.setExceptions(new ArrayList<>(Collections.singletonList(bob)));
        assertTrue(ghost.hideOnline()); // choosing typing/read exceptions alone never changes presence
        ghost.useConfirmedOnlineList();
        assertFalse(ghost.hideOnline());
        ghost = new GhostMode(prefs);
        ghost.setExceptions(new ArrayList<>(Collections.singletonList(alice)));
        assertTrue(ghost.hideOnline()); // do not announce to the old list before approval
    }

    @Test public void receiptsAreMonotonicPersistentAndIsolatedByPeer() {
        ghost.setEnabled(true);
        assertFalse(ghost.deferRead(alice, self, 0, Integer.MAX_VALUE)); // local-only sentinel
        assertTrue(ghost.deferRead(alice, self, 0, 40));
        assertTrue(ghost.deferRead(alice, self, 0, 10));
        assertTrue(ghost.deferRead(bob, self, 0, 20));
        ghost = new GhostMode(prefs);
        assertEquals(40, ghost.pendingRead(main(alice)));
        ghost.deferRead(alice, self, 0, 50);
        ghost.acknowledge(main(alice), 40); // previous request completed after a newer message was seen
        assertEquals(50, ghost.pendingRead(main(alice)));
        ghost.acknowledge(main(alice), 50);
        assertEquals(0, ghost.pendingRead(main(alice)));
        assertEquals(20, ghost.pendingRead(main(bob)));
        ghost.setEnabled(false);
        assertFalse(ghost.deferRead(bob, self, 0, 25));
        assertEquals(Arrays.asList(main(bob)), ghost.pendingReceipts());
        prefs.edit().clear().commit(); // UserConfig.clearConfig on logout
        assertTrue(ghost.pendingReceipts().isEmpty());
        assertFalse(ghost.isEnabled());
    }

    @Test public void packetControlsAndManualAuthorizationAreIndependent() {
        ghost.setEnabled(true);
        ghost.setHideActivityPackets(false);
        ghost.setMarkReadAfterSend(false);
        assertFalse(ghost.hidesActivity(alice, self));
        assertTrue(ghost.deferRead(alice, self, 0, 40));
        ghost.releaseAfterReply(main(alice), 51);
        assertEquals(0, ghost.readyToSend(main(alice), self));
        int atTap = ghost.pendingRead(main(alice));
        ghost.deferRead(alice, self, 0, 70);
        ghost.authorize(main(alice), atTap);
        ghost = new GhostMode(prefs);
        assertEquals(40, ghost.readyToSend(main(alice), self));
        ghost.acknowledge(main(alice), 40);
        assertEquals(0, ghost.readyToSend(main(alice), self));
        ghost.setHoldReads(false);
        ghost.setHideActivityPackets(true);
        assertTrue(ghost.hidesActivity(alice, self));
        assertEquals(70, ghost.readyToSend(main(alice), self));
        assertFalse(ghost.deferRead(alice, self, 0, 80));
    }

    @Test public void forumReadsCannotReleaseAnotherTopicOrTheParent() {
        long did = -18;
        var a = new GhostMode.Receipt(did, 1);
        var b = new GhostMode.Receipt(did, 32);
        ghost.setEnabled(true);
        assertFalse(ghost.deferRead(did, self, 1, 50));
        ghost.setIncludeChats(true);
        assertTrue(ghost.deferRead(did, self, 1, 50));
        assertTrue(ghost.deferRead(did, self, 32, 70));
        assertTrue(ghost.deferRead(did, self, 0, 90));
        assertFalse(ghost.deferRead(did, self, -5, 100));
        assertFalse(ghost.deferRead(DialogObject.makeEncryptedDialogId(18), self, 1, 100));
        ghost.authorize(b, 80);
        ghost = new GhostMode(prefs);
        assertEquals(3, ghost.pendingReceipts().size());
        assertEquals(70, ghost.readyToSend(b, self));
        assertEquals(0, ghost.readyToSend(a, self));
        assertEquals(0, ghost.readyToSend(main(did), self));
        ghost.acknowledge(b, 70);
        ghost.setIncludeChats(false);
        assertEquals(50, ghost.readyToSend(a, self));
        assertEquals(90, ghost.readyToSend(main(did), self));
    }

    @Test public void oldPrivateWatermarksSurviveUpgradeWithoutBeingPublished() {
        prefs.edit().putBoolean("cgGhostMode", true).putInt("cgGhostRead_2", 27).putInt("cgGhostReleased_2", 13).commit();
        assertTrue(ghost.pendingReceipts().contains(main(alice)));
        assertEquals(13, ghost.readyToSend(main(alice), self));
        ghost.acknowledge(main(alice), 13);
        assertEquals(27, ghost.pendingRead(main(alice)));
        assertEquals(0, ghost.readyToSend(main(alice), self));
    }
}
