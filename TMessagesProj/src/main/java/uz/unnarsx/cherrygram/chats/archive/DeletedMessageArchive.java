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
    static final int PAGE_SIZE = 40;

    public record Entry(long dialogId, int mid, long sender, int date, String text) {}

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
    private static boolean peerAllowsArchive(int account, long did) {
        MessagesStorage storage = MessagesStorage.getInstance(account);
        if (DialogObject.isUserDialog(did)) {
            TLRPC.User user = storage.getUser(did);
            if (UserObject.isDeleted(user) || user.min || user.restricted || !user.restriction_reason.isEmpty()) return false;
            HashSet<Long> uids = new HashSet<>();
            uids.add(did);
            ArrayList<TLRPC.UserFull> cached = storage.loadUserInfos(uids);
            if (cached.isEmpty()) return false;
            TLRPC.UserFull full = cached.get(0);
            return full != null && !MessagesController.getInstance(account).isUserNoForwards(full);
        }
        TLRPC.Chat chat = storage.getChat(-did);
        return (chat instanceof TLRPC.TL_chat || chat instanceof TLRPC.TL_channel) &&
                !chat.min && !chat.left && !chat.kicked && !chat.monoforum && chat.migrated_to == null &&
                !chat.noforwards && !chat.restricted && chat.restriction_reason.isEmpty();
    }

    /** Called on the account storage queue before processing an ordinary server deletion update. */
    public static void capture(int account, long owner, long dialogId, ArrayList<Integer> ids) {
        if (owner == 0 || owner != UserConfig.getInstance(account).getClientUserId() || !isEnabled(account) || ids.isEmpty()) return;
        SQLiteCursor cursor = null;
        try {
            // Without a peer, only match the non-channel ID space. Channels can reuse the same mid.
            String wherePeer = dialogId == 0 ? "is_channel = 0" : "uid = " + dialogId;
            cursor = MessagesStorage.getInstance(account).getDatabase().queryFinalized(
                    "SELECT uid, data FROM messages_v2 WHERE " + wherePeer + " AND ttl = 0 AND mid IN (" + TextUtils.join(",", ids) + ")");
            HashMap<Long, Boolean> eligible = new HashMap<>();
            ArrayList<Entry> entries = new ArrayList<>();
            while (cursor.next()) {
                long did = cursor.longValue(0);
                if (!isRegularDialog(did, owner) || !eligible.computeIfAbsent(did, id -> peerAllowsArchive(account, id))) continue;
                TLRPC.Message msg;
                try {
                    msg = cursor.tlObjectValue(1, TLRPC.Message::TLdeserialize, true);
                } catch (RuntimeException unreadableBlob) {
                    continue; // One outdated or damaged row must not discard the rest of this batch.
                }
                if (!canSaveText(msg)) continue;
                long sender = DialogObject.getPeerDialogId(msg.from_id);
                if (sender == 0) sender = msg.out ? owner : did;
                entries.add(new Entry(did, msg.id, sender, msg.date, msg.message));
            }
            if (!entries.isEmpty()) append(file(account, owner), entries);
        } catch (Exception e) {
            // Even a full disk or an unreadable archive must never interrupt the actual deletion.
            FileLog.e("Could not archive deleted text");
        } finally {
            if (cursor != null) cursor.dispose();
        }
    }

    static void append(File file, List<Entry> entries) {
        try (SQLiteDatabase db = SQLiteDatabase.openOrCreateDatabase(file, null)) {
            db.execSQL("CREATE TABLE IF NOT EXISTS entries(did INTEGER, mid INTEGER, sender INTEGER, date INTEGER, text TEXT NOT NULL, PRIMARY KEY(did, mid))");
            db.beginTransaction();
            try (SQLiteStatement stmt = db.compileStatement("INSERT OR IGNORE INTO entries(did,mid,sender,date,text) VALUES(?,?,?,?,?)")) {
                for (Entry entry : entries) {
                    stmt.bindLong(1, entry.dialogId());
                    stmt.bindLong(2, entry.mid());
                    stmt.bindLong(3, entry.sender());
                    stmt.bindLong(4, entry.date());
                    stmt.bindString(5, entry.text());
                    stmt.executeInsert();
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }
    }

    static ArrayList<Entry> page(File file, long did, long before) {
        ArrayList<Entry> result = new ArrayList<>();
        if (!file.exists()) return result;
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(file.getPath(), null, SQLiteDatabase.OPEN_READONLY);
             Cursor cursor = db.rawQuery("SELECT mid, sender, date, text FROM entries WHERE did = ? AND mid < ? ORDER BY mid DESC LIMIT " + (PAGE_SIZE + 1),
                     new String[]{String.valueOf(did), String.valueOf(before)})) {
            while (cursor.moveToNext()) result.add(new Entry(did, cursor.getInt(0), cursor.getLong(1), cursor.getInt(2), cursor.getString(3)));
        }
        return result;
    }

    static void loadPage(int account, long did, long before, Consumer<ArrayList<Entry>> callback) {
        long owner = UserConfig.getInstance(account).getClientUserId();
        MessagesStorage.getInstance(account).getStorageQueue().postRunnable(() -> {
            ArrayList<Entry> result = null;
            try {
                if (owner == UserConfig.getInstance(account).getClientUserId() && isEnabled(account) && isRegularDialog(did, owner)) {
                    File db = file(account, owner);
                    if (!db.exists()) result = new ArrayList<>();
                    else if (peerAllowsArchive(account, did)) result = page(db, did, before);
                }
            } catch (Exception e) {
                FileLog.e("Could not read deleted text archive");
            }
            final ArrayList<Entry> entries = result;
            AndroidUtilities.runOnUIThread(() -> callback.accept(isEnabled(account) && owner == UserConfig.getInstance(account).getClientUserId() ? entries : null));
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
