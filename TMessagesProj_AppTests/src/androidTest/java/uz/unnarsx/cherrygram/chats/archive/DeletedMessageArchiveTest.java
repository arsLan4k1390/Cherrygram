package uz.unnarsx.cherrygram.chats.archive;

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
            assertTrue(DeletedMessageArchive.page(db, 10, Long.MAX_VALUE).isEmpty());
            assertFalse(db.exists());
            ArrayList<DeletedMessageArchive.Entry> batch = new ArrayList<>();
            int count = DeletedMessageArchive.PAGE_SIZE + 1;
            for (int id = 1; id <= count; id++) batch.add(new DeletedMessageArchive.Entry(10, id, 10, id, "текст '" + id));
            batch.add(new DeletedMessageArchive.Entry(-20, 1, 15, 1, "another chat"));
            DeletedMessageArchive.append(db, batch);
            DeletedMessageArchive.append(db, batch);
            ArrayList<DeletedMessageArchive.Entry> first = DeletedMessageArchive.page(db, 10, Long.MAX_VALUE);
            assertEquals(count, first.size()); // including lookahead
            assertEquals(count, first.get(0).mid());
            ArrayList<DeletedMessageArchive.Entry> last = DeletedMessageArchive.page(db, 10, first.get(count - 2).mid());
            assertEquals(1, last.size());
            assertEquals("текст '1", last.get(0).text());
            assertEquals("another chat", DeletedMessageArchive.page(db, -20, Long.MAX_VALUE).get(0).text());
            assertTrue(DeletedMessageArchive.purge(db));
            assertFalse(db.exists());
            assertTrue(DeletedMessageArchive.page(db, 10, Long.MAX_VALUE).isEmpty());
        } finally {
            SQLiteDatabase.deleteDatabase(db);
        }
    }
}
