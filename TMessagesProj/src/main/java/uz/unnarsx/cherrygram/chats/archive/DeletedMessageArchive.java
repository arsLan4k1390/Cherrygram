package uz.unnarsx.cherrygram.chats.archive;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;
import android.text.TextUtils;

import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.function.Consumer;

/** A text-only archive, separate from Telegram history, cache eviction, exports and Android Backup. */
public final class DeletedMessageArchive {
    private static final String ENABLED = "cgArchiveDeletedText";
    private static final String SAVE_BOTS = "cgArchiveDeletedBotText";
    static final int PAGE_SIZE = 40;

    public record Entry(long dialogId, int mid, long sender, int date, String text, long topicId, int deletedAt) {}

    public static boolean includeBots(int account) {
        return UserConfig.getInstance(account).getPreferences().getBoolean(SAVE_BOTS, true);
    }

    public static void setIncludeBots(int account, boolean include) {
        UserConfig.getInstance(account).getPreferences().edit().putBoolean(SAVE_BOTS, include).apply();
    }

    public static boolean isEnabled(int account) {
        return UserConfig.getInstance(account).getPreferences().getBoolean(ENABLED, false);
    }

    public static void setEnabled(int account, boolean enabled) {
        UserConfig.getInstance(account).getPreferences().edit().putBoolean(ENABLED, enabled).apply();
    }

    private static File file(int account, long owner) {
        return new File(ApplicationLoader.applicationContext.getNoBackupFilesDir(), "deleted-text-" + account + "-" + owner + ".db");
    }

    public static boolean isRegularDialog(long did, long self) {
        return self != 0 && did != self && !UserObject.isService(did) && did != UserObject.VERIFY &&
                did != UserObject.OAUTH && did != UserObject.ANONYMOUS && !UserObject.isReplyUser(did) &&
                (DialogObject.isUserDialog(did) || DialogObject.isChatDialog(did));
    }

    static boolean canSaveText(TLRPC.Message message) {
        if (!(message instanceof TLRPC.TL_message) || message instanceof TLRPC.TL_message_secret ||
                message instanceof TLRPC.TL_message_secret_layer72 || message.id <= 0 || message.action != null ||
                message.noforwards || message.ttl != 0 || message.ttl_period != 0 || message.expire_date != 0 ||
                message.destroyTime != 0 || message.destroyTimeMillis != 0 || message.rich_message != null || MessageObject.isEphemeral(message) ||
                !message.restriction_reason.isEmpty() || TextUtils.isEmpty(message.message)) return false;
        // Plain text cannot preserve spoiler entities; don't expose them in the archive UI.
        for (TLRPC.MessageEntity entity : message.entities) {
            if (entity instanceof TLRPC.TL_messageEntitySpoiler) return false;
        }
        TLRPC.MessageMedia media = message.media;
        return media == null || (media.ttl_seconds == 0 && !media.spoiler && media.extended_media.isEmpty() &&
                (media instanceof TLRPC.TL_messageMediaEmpty || media instanceof TLRPC.TL_messageMediaWebPage ||
                 media instanceof TLRPC.TL_messageMediaPhoto || media instanceof TLRPC.TL_messageMediaDocument));
    }

    // Storage queue only. Unknown/missing peer protection settings are not permission to archive.
    private static int peerForumFlags(int account, long did, boolean capturing) {
        MessagesStorage storage = MessagesStorage.getInstance(account);
        if (DialogObject.isUserDialog(did)) {
            TLRPC.User user = storage.getUser(did);
            if (UserObject.isDeleted(user) || user.min || user.restricted || !user.restriction_reason.isEmpty() ||
                    capturing && user.bot && !includeBots(account)) return -1;
            HashSet<Long> uids = new HashSet<>();
            uids.add(did);
            ArrayList<TLRPC.UserFull> cached = storage.loadUserInfos(uids);
            if (cached.isEmpty()) return -1;
            TLRPC.UserFull full = cached.get(0);
            if (full == null || MessagesController.getInstance(account).isUserNoForwards(full)) return -1;
            return UserObject.isBotForum(user) ? MessagesStorage.FORUM_TYPE_BOT : 0;
        }
        TLRPC.Chat chat = storage.getChat(-did);
        return ((chat instanceof TLRPC.TL_chat || chat instanceof TLRPC.TL_channel) &&
                !chat.min && !chat.left && !chat.kicked && !chat.monoforum && chat.migrated_to == null &&
                !chat.noforwards && !chat.restricted && chat.restriction_reason.isEmpty()) ? (chat.forum ? MessagesStorage.FORUM_TYPE_CHAT : 0) : -1;
    }

    // A peerless deletion is in the account-wide non-channel ID space. Never fall back to a
    // topic copy when the main table has the row: its TTL/protection state takes precedence.
    static String captureQuery(long dialogId, List<Integer> ids) {
        String peer = dialogId == 0 ? "is_channel = 0" : "uid = " + dialogId;
        String where = peer + " AND ttl = 0 AND mid IN (" + TextUtils.join(",", ids) + ")";
        return "SELECT uid, data, mid, 0 FROM messages_v2 WHERE " + where +
                " UNION ALL SELECT uid, data, mid, topic_id FROM messages_topics t WHERE " + where +
                " AND NOT EXISTS (SELECT 1 FROM messages_v2 m WHERE m.uid = t.uid AND m.mid = t.mid)";
    }

    /** Called on the account storage queue before processing an ordinary server deletion update. */
    public static void capture(int account, long owner, long dialogId, ArrayList<Integer> ids, int deletedAt) {
        if (owner == 0 || owner != UserConfig.getInstance(account).getClientUserId() || !isEnabled(account) || ids.isEmpty()) return;
        SQLiteCursor cursor = null;
        try {
            cursor = MessagesStorage.getInstance(account).getDatabase().queryFinalized(captureQuery(dialogId, ids));
            HashMap<Long, Integer> peers = new HashMap<>();
            ArrayList<Entry> entries = new ArrayList<>();
            while (cursor.next()) {
                long did = cursor.longValue(0);
                if (!isRegularDialog(did, owner)) continue;
                int forumFlags = peers.computeIfAbsent(did, id -> peerForumFlags(account, id, true));
                if (forumFlags < 0) continue;
                TLRPC.Message msg;
                try {
                    msg = cursor.tlObjectValue(1, TLRPC.Message::TLdeserialize, true);
                } catch (RuntimeException unreadableBlob) {
                    continue; // One outdated or damaged row must not discard the rest of this batch.
                }
                if (!canSaveText(msg) || msg.id != cursor.intValue(2)) continue;
                long sender = DialogObject.getPeerDialogId(msg.from_id);
                if (sender == 0) sender = msg.out ? owner : did;
                long topicId = cursor.longValue(3);
                if (topicId == 0) topicId = MessageObject.getTopicId(account, msg, forumFlags);
                entries.add(new Entry(did, msg.id, sender, msg.date, msg.message, topicId, deletedAt));
            }
            if (!entries.isEmpty() && owner == UserConfig.getInstance(account).getClientUserId() && isEnabled(account)) append(file(account, owner), entries);
        } catch (Exception e) {
            // Even a full disk or an unreadable archive must never interrupt the actual deletion.
            FileLog.e("Could not archive deleted text");
        } finally {
            if (cursor != null) cursor.dispose();
        }
    }

    // V0 was the unversioned text-only table. Zero means unknown for both new columns in legacy rows.
    private static SQLiteDatabase openArchive(File file) {
        SQLiteDatabase db = SQLiteDatabase.openOrCreateDatabase(file, null);
        try {
            if (db.getVersion() == 0) {
                db.beginTransaction();
                try {
                    db.execSQL("CREATE TABLE IF NOT EXISTS entries(did INTEGER, mid INTEGER, sender INTEGER, date INTEGER, text TEXT NOT NULL, PRIMARY KEY(did, mid))");
                    db.execSQL("ALTER TABLE entries ADD COLUMN topic INTEGER NOT NULL DEFAULT 0");
                    db.execSQL("ALTER TABLE entries ADD COLUMN deleted_at INTEGER NOT NULL DEFAULT 0");
                    db.execSQL("CREATE INDEX by_topic ON entries(did,topic,mid)");
                    db.setVersion(1);
                    db.setTransactionSuccessful();
                } finally { db.endTransaction(); }
            }
            if (db.getVersion() != 1) throw new IllegalStateException("Unsupported local archive version");
            return db;
        } catch (RuntimeException e) {
            db.close();
            throw e;
        }
    }

    static void append(File file, List<Entry> entries) {
        try (SQLiteDatabase db = openArchive(file)) {
            db.beginTransaction();
            try (SQLiteStatement stmt = db.compileStatement("INSERT OR IGNORE INTO entries(did,mid,sender,date,text,topic,deleted_at) VALUES(?,?,?,?,?,?,?)")) {
                for (Entry entry : entries) {
                    stmt.bindLong(1, entry.dialogId());
                    stmt.bindLong(2, entry.mid());
                    stmt.bindLong(3, entry.sender());
                    stmt.bindLong(4, entry.date());
                    stmt.bindString(5, entry.text());
                    stmt.bindLong(6, entry.topicId());
                    stmt.bindLong(7, entry.deletedAt());
                    stmt.executeInsert();
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }
    }

    static ArrayList<Entry> page(File file, long did, long topicId, long before) {
        ArrayList<Entry> result = new ArrayList<>();
        if (!file.exists()) return result;
        boolean filter = topicId != 0;
        String[] args = filter ? new String[]{"" + did, "" + before, "" + topicId} : new String[]{"" + did, "" + before};
        try (SQLiteDatabase db = openArchive(file);
             Cursor cursor = db.rawQuery("SELECT mid, sender, date, text, topic, deleted_at FROM entries WHERE did = ? AND mid < ?" +
                     (filter ? " AND topic = ?" : "") + " ORDER BY mid DESC LIMIT " + (PAGE_SIZE + 1), args)) {
            while (cursor.moveToNext()) result.add(new Entry(did, cursor.getInt(0), cursor.getLong(1), cursor.getInt(2), cursor.getString(3), cursor.getLong(4), cursor.getInt(5)));
        }
        return result;
    }

    static void loadPage(int account, long owner, long did, long topicId, long before, Consumer<ArrayList<Entry>> callback) {
        MessagesStorage.getInstance(account).getStorageQueue().postRunnable(() -> {
            ArrayList<Entry> result = null;
            try {
                if (owner == UserConfig.getInstance(account).getClientUserId() && isEnabled(account) && isRegularDialog(did, owner)) {
                    File db = file(account, owner);
                    if (!db.exists()) result = new ArrayList<>();
                    else if (peerForumFlags(account, did, false) >= 0) result = page(db, did, topicId, before);
                }
            } catch (Exception e) {
                FileLog.e("Could not read deleted text archive");
            }
            final ArrayList<Entry> entries = result;
            AndroidUtilities.runOnUIThread(() -> callback.accept(isEnabled(account) && owner == UserConfig.getInstance(account).getClientUserId() ? entries : null));
        });
    }

    static void remove(File file, long did, int mid) {
        if (!file.exists()) return;
        try (SQLiteDatabase db = openArchive(file)) {
            db.delete("entries", "did = ? AND mid = ?", new String[]{String.valueOf(did), String.valueOf(mid)});
        }
    }

    static void remove(int account, long owner, Entry entry, Consumer<Boolean> callback) {
        MessagesStorage.getInstance(account).getStorageQueue().postRunnable(() -> {
            boolean ok = false;
            if (owner != 0 && owner == UserConfig.getInstance(account).getClientUserId()) {
                try { remove(file(account, owner), entry.dialogId(), entry.mid()); ok = true; }
                catch (RuntimeException ignored) { FileLog.e("Could not remove local copy"); }
            }
            final boolean removed = ok;
            AndroidUtilities.runOnUIThread(() -> callback.accept(removed && owner == UserConfig.getInstance(account).getClientUserId()));
        });
    }

    static boolean purge(File file) {
        try {
            return !file.exists() || SQLiteDatabase.deleteDatabase(file);
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    public static void clear(int account, long owner, Consumer<Boolean> callback) {
        if (owner == 0) return;
        MessagesStorage.getInstance(account).getStorageQueue().postRunnable(() -> {
            boolean ok = purge(file(account, owner));
            if (!ok) FileLog.e("Could not clear deleted text archive");
            if (callback != null) AndroidUtilities.runOnUIThread(() -> callback.accept(ok));
        });
    }
}
