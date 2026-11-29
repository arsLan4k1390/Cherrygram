package uz.unnarsx.cherrygram.chats.archive;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.util.ArrayList;
import java.util.UUID;

import static org.junit.Assert.*;

public class DeletedMessageArchiveTest {
    private TLRPC.Message text() {
        TLRPC.Message msg = new TLRPC.TL_message();
        msg.id = 42;
        msg.message = "обычный текст";
        return msg;
    }

    @Test public void onlyOrdinaryTextOrCaptionsAreEligible() {
        TLRPC.Message msg = text();
        assertTrue(DeletedMessageArchive.canSaveText(msg));
        msg.media = new TLRPC.TL_messageMediaPhoto();
        assertTrue(DeletedMessageArchive.canSaveText(msg));
        msg.media.ttl_seconds = Integer.MAX_VALUE; // view once
        assertFalse(DeletedMessageArchive.canSaveText(msg));
        msg.media = new TLRPC.TL_messageMediaDocument();
        msg.media.ttl_seconds = 5;
        assertFalse(DeletedMessageArchive.canSaveText(msg));
        msg.media = new TLRPC.TL_messageMediaWidget();
        assertFalse(DeletedMessageArchive.canSaveText(msg));
        msg = text();
        msg.rich_message = new org.telegram.tgnet.tl.TL_iv.RichMessage();
        assertFalse(DeletedMessageArchive.canSaveText(msg));
        msg = text();
        msg.media = new TLRPC.TL_messageMediaPaidMedia();
        assertFalse(DeletedMessageArchive.canSaveText(msg));
        msg = text();
        msg.ttl_period = 60;
        assertFalse(DeletedMessageArchive.canSaveText(msg));
        msg = text();
        msg.noforwards = true;
        assertFalse(DeletedMessageArchive.canSaveText(msg));
        msg = text();
        msg.entities.add(new TLRPC.TL_messageEntitySpoiler());
        assertFalse(DeletedMessageArchive.canSaveText(msg));
        assertFalse(DeletedMessageArchive.canSaveText(new TLRPC.TL_messageService()));
        assertFalse(DeletedMessageArchive.isRegularDialog(DialogObject.makeEncryptedDialogId(7), 1));
        assertFalse(DeletedMessageArchive.isRegularDialog(UserObject.VERIFY, 1));
    }

    @Test public void reopenedArchiveDeduplicatesAndPagesWithinOneChat() {
        File db = new File(InstrumentationRegistry.getInstrumentation().getContext().getNoBackupFilesDir(), UUID.randomUUID() + ".db");
        try {
            assertTrue(DeletedMessageArchive.page(db, 10, 0, Long.MAX_VALUE).isEmpty());
            assertFalse(db.exists());
            ArrayList<DeletedMessageArchive.Entry> batch = new ArrayList<>();
            int count = DeletedMessageArchive.PAGE_SIZE + 1;
            for (int id = 1; id <= count; id++) batch.add(new DeletedMessageArchive.Entry(10, id, 10, id, "текст '" + id, 0, 1000));
            batch.add(new DeletedMessageArchive.Entry(-20, 1, 15, 1, "another chat", 0, 1000));
            DeletedMessageArchive.append(db, batch);
            DeletedMessageArchive.append(db, batch);
            ArrayList<DeletedMessageArchive.Entry> first = DeletedMessageArchive.page(db, 10, 0, Long.MAX_VALUE);
            assertEquals(count, first.size()); // including lookahead
            assertEquals(count, first.get(0).mid());
            ArrayList<DeletedMessageArchive.Entry> last = DeletedMessageArchive.page(db, 10, 0, first.get(count - 2).mid());
            assertEquals(1, last.size());
            assertEquals("текст '1", last.get(0).text());
            assertEquals("another chat", DeletedMessageArchive.page(db, -20, 0, Long.MAX_VALUE).get(0).text());
            assertTrue(DeletedMessageArchive.purge(db));
            assertFalse(db.exists());
            assertTrue(DeletedMessageArchive.page(db, 10, 0, Long.MAX_VALUE).isEmpty());
        } finally {
            SQLiteDatabase.deleteDatabase(db);
        }
    }

    @Test public void migratesOldRowsOnFirstReadWithoutInventingTopicOrDeletionTime() {
        File db = new File(InstrumentationRegistry.getInstrumentation().getContext().getNoBackupFilesDir(), UUID.randomUUID() + ".db");
        try {
            try (SQLiteDatabase v0 = SQLiteDatabase.openOrCreateDatabase(db, null)) {
                v0.execSQL("CREATE TABLE entries(did INTEGER, mid INTEGER, sender INTEGER, date INTEGER, text TEXT NOT NULL, PRIMARY KEY(did,mid))");
                v0.execSQL("INSERT INTO entries VALUES(-20,10,2,100,'legacy')");
            }
            assertEquals(0, DeletedMessageArchive.page(db, -20, 0, Long.MAX_VALUE).get(0).deletedAt());
            assertTrue(DeletedMessageArchive.page(db, -20, 1, Long.MAX_VALUE).isEmpty());
            var batch = new ArrayList<DeletedMessageArchive.Entry>();
            batch.add(new DeletedMessageArchive.Entry(-20, 42, 2, 120, "first", 1, 900));
            batch.add(new DeletedMessageArchive.Entry(-20, 43, 3, 125, "second", 15, 910));
            batch.add(new DeletedMessageArchive.Entry(-30, 42, 3, 121, "other", 1, 901));
            DeletedMessageArchive.append(db, batch);
            DeletedMessageArchive.append(db, batch);
            assertEquals(3, DeletedMessageArchive.page(db, -20, 0, Long.MAX_VALUE).size());
            assertEquals(batch.get(0), DeletedMessageArchive.page(db, -20, 1, Long.MAX_VALUE).get(0));
            assertEquals(batch.get(1), DeletedMessageArchive.page(db, -20, 15, Long.MAX_VALUE).get(0));
            DeletedMessageArchive.remove(db, -20, 42);
            assertTrue(DeletedMessageArchive.page(db, -20, 1, Long.MAX_VALUE).isEmpty());
            assertEquals(batch.get(2), DeletedMessageArchive.page(db, -30, 1, Long.MAX_VALUE).get(0));
            assertEquals("legacy", DeletedMessageArchive.page(db, -20, 0, 43).get(0).text());
        } finally { SQLiteDatabase.deleteDatabase(db); }
    }

    @Test public void peerlessCaptureDoesNotUseAChannelsIdOrAStaleTopicCopy() {
        File file = new File(InstrumentationRegistry.getInstrumentation().getContext().getNoBackupFilesDir(), UUID.randomUUID() + ".db");
        try (SQLiteDatabase db = SQLiteDatabase.openOrCreateDatabase(file, null)) {
            db.execSQL("CREATE TABLE messages_v2(uid,mid,data,ttl,is_channel)");
            db.execSQL("CREATE TABLE messages_topics(uid,mid,data,ttl,is_channel,topic_id)");
            db.execSQL("INSERT INTO messages_v2 VALUES(22,30,'protected by TTL',5,0)");
            db.execSQL("INSERT INTO messages_topics VALUES(22,30,'stale',0,0,3),(22,31,'bot topic',0,0,3),(-21,31,'channel topic',0,1,7)");
            var ids = java.util.Arrays.asList(30, 31);
            try (Cursor c = db.rawQuery(DeletedMessageArchive.captureQuery(0, ids), null)) {
                assertTrue(c.moveToNext()); assertEquals("bot topic", c.getString(1)); assertEquals(3, c.getLong(3));
                assertFalse(c.moveToNext());
            }
            try (Cursor c = db.rawQuery(DeletedMessageArchive.captureQuery(-21, ids), null)) {
                assertTrue(c.moveToNext()); assertEquals("channel topic", c.getString(1)); assertEquals(7, c.getLong(3));
                assertFalse(c.moveToNext());
            }
        } finally { SQLiteDatabase.deleteDatabase(file); }
    }
}
