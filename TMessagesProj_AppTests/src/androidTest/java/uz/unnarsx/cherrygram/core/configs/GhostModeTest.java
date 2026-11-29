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
        assertTrue(ghost.deferRead(alice, self, 10));
        assertEquals(0, ghost.readyToSend(alice, self)); // composing or a failed send changes nothing
        ghost.releaseAfterReply(bob, 11);
        assertEquals(0, ghost.readyToSend(alice, self));
        ghost.deferRead(alice, self, 14); // another incoming message preceded the outgoing acknowledgement
        ghost.releaseAfterReply(alice, 12);
        assertEquals(12, ghost.readyToSend(alice, self));
        ghost = new GhostMode(prefs); // reconnect after a failed/incomplete receipt RPC
        assertEquals(12, ghost.readyToSend(alice, self));
        ghost.acknowledge(alice, 12);
        assertEquals(14, ghost.pendingRead(alice));
        assertEquals(0, ghost.readyToSend(alice, self));
        ghost.setExceptions(new ArrayList<>(Collections.singletonList(alice)));
        assertEquals(14, ghost.readyToSend(alice, self));
        ghost.acknowledge(alice, 14);
        assertEquals(0, ghost.readyToSend(alice, self));
    }

    @Test public void accountPreferencesAndOnlineRulesAreSeparate() {
        SharedPreferences other = InstrumentationRegistry.getInstrumentation().getContext().getSharedPreferences("other-ghost-test", Context.MODE_PRIVATE);
        other.edit().clear().commit();
        ghost.setEnabled(true);
        ghost.deferRead(alice, self, 10);
        GhostMode otherSlot = new GhostMode(other);
        assertFalse(otherSlot.isEnabled());
        assertEquals(0, otherSlot.pendingRead(alice));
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
        assertFalse(ghost.deferRead(alice, self, Integer.MAX_VALUE)); // local-only sentinel
        assertTrue(ghost.deferRead(alice, self, 40));
        assertTrue(ghost.deferRead(alice, self, 10));
        assertTrue(ghost.deferRead(bob, self, 20));
        ghost = new GhostMode(prefs);
        assertEquals(40, ghost.pendingRead(alice));
        ghost.deferRead(alice, self, 50);
        ghost.acknowledge(alice, 40); // previous request completed after a newer message was seen
        assertEquals(50, ghost.pendingRead(alice));
        ghost.acknowledge(alice, 50);
        assertEquals(0, ghost.pendingRead(alice));
        assertEquals(20, ghost.pendingRead(bob));
        ghost.setEnabled(false);
        assertFalse(ghost.deferRead(bob, self, 25));
        assertEquals(Arrays.asList(bob), ghost.pendingDialogs());
        prefs.edit().clear().commit(); // UserConfig.clearConfig on logout
        assertTrue(ghost.pendingDialogs().isEmpty());
        assertFalse(ghost.isEnabled());
    }
}
