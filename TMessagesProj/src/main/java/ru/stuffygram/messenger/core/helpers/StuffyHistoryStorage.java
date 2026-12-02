package ru.stuffygram.messenger.core.helpers;

import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DispatchQueue;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.SQLite.SQLiteDatabase;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.SQLite.SQLiteException;
import org.telegram.SQLite.SQLitePreparedStatement;

import java.io.File;
import java.util.ArrayList;

/**
 * Stuffygram: хранилище удалённых собеседником сообщений и прошлых версий изменённых сообщений.
 * Своя маленькая база рядом с базой Telegram; все операции идут в своей очереди.
 */
public final class StuffyHistoryStorage {

    private static final DispatchQueue queue = new DispatchQueue("StuffyHistoryStorage");
    private static SQLiteDatabase database;

    private StuffyHistoryStorage() {}

    private static synchronized SQLiteDatabase db() throws SQLiteException {
        if (database == null) {
            database = new SQLiteDatabase(new File(ApplicationLoader.getFilesDirFixed(), "stuffy_history.db").getPath());
            database.executeFast("CREATE TABLE IF NOT EXISTS deleted(dialog_id INTEGER, mid INTEGER, date INTEGER, sender_id INTEGER, text TEXT, PRIMARY KEY(dialog_id, mid))").stepThis().dispose();
            database.executeFast("CREATE TABLE IF NOT EXISTS edits(dialog_id INTEGER, mid INTEGER, edit_date INTEGER, saved_at INTEGER, text TEXT)").stepThis().dispose();
            database.executeFast("CREATE INDEX IF NOT EXISTS edits_idx ON edits(dialog_id, mid, edit_date)").stepThis().dispose();
        }
        return database;
    }

    /* ---------------------------------------------------------------- удалённые */

    public static void saveDeleted(long dialogId, int mid, int date, long senderId, String text) {
        if (TextUtils.isEmpty(text)) {
            text = "";
        }
        final String fText = text.length() > 4000 ? text.substring(0, 4000) : text;
        queue.postRunnable(() -> {
            try {
                SQLitePreparedStatement ps = db().executeFast("INSERT OR REPLACE INTO deleted VALUES(?, ?, ?, ?, ?)");
                ps.bindLong(1, dialogId);
                ps.bindInteger(2, mid);
                ps.bindInteger(3, date);
                ps.bindLong(4, senderId);
                ps.bindString(5, fText);
                ps.stepThis().dispose();
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    public static void getDeleted(long dialogId, int limit, Utilities.Callback<ArrayList<Deleted>> callback) {
        queue.postRunnable(() -> {
            final ArrayList<Deleted> result = new ArrayList<>();
            try {
                final SQLiteCursor cursor = dialogId == 0
                    ? db().queryFinalized("SELECT dialog_id, mid, date, sender_id, text FROM deleted ORDER BY date DESC, dialog_id DESC LIMIT ?", limit)
                    : db().queryFinalized("SELECT dialog_id, mid, date, sender_id, text FROM deleted WHERE dialog_id = ? ORDER BY date DESC, mid DESC LIMIT ?", dialogId, limit);
                while (cursor.next()) {
                    final Deleted d = new Deleted();
                    d.dialogId = cursor.longValue(0);
                    d.mid = cursor.intValue(1);
                    d.date = cursor.intValue(2);
                    d.senderId = cursor.longValue(3);
                    d.text = cursor.stringValue(4);
                    result.add(d);
                }
                cursor.dispose();
            } catch (Exception e) {
                FileLog.e(e);
            }
            AndroidUtilities.runOnUIThread(() -> callback.run(result));
        });
    }

    public static void clearDeleted(long dialogId) {
        queue.postRunnable(() -> {
            try {
                if (dialogId == 0) {
                    db().executeFast("DELETE FROM deleted").stepThis().dispose();
                } else {
                    final SQLitePreparedStatement ps = db().executeFast("DELETE FROM deleted WHERE dialog_id = ?");
                    ps.bindLong(1, dialogId);
                    ps.stepThis().dispose();
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    /* ---------------------------------------------------------------- изменённые */

    public static void saveEdit(long dialogId, int mid, int editDate, String text) {
        if (text == null) {
            text = "";
        }
        final String fText = text.length() > 4000 ? text.substring(0, 4000) : text;
        queue.postRunnable(() -> {
            try {
                final SQLitePreparedStatement ps = db().executeFast("INSERT INTO edits(dialog_id, mid, edit_date, saved_at, text) VALUES(?, ?, ?, ?, ?)");
                ps.bindLong(1, dialogId);
                ps.bindInteger(2, mid);
                ps.bindInteger(3, editDate);
                ps.bindInteger(4, (int) (System.currentTimeMillis() / 1000));
                ps.bindString(5, fText);
                ps.stepThis().dispose();
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    /** Прошлые версии сообщения: от самой ранней к самой поздней правке. */
    public static void getEdits(long dialogId, int mid, Utilities.Callback<ArrayList<Edit>> callback) {
        queue.postRunnable(() -> {
            final ArrayList<Edit> result = new ArrayList<>();
            try {
                final SQLiteCursor cursor = db().queryFinalized("SELECT edit_date, saved_at, text FROM edits WHERE dialog_id = ? AND mid = ? ORDER BY edit_date ASC, saved_at ASC", dialogId, mid);
                while (cursor.next()) {
                    final Edit e = new Edit();
                    e.editDate = cursor.intValue(0);
                    e.savedAt = cursor.intValue(1);
                    e.text = cursor.stringValue(2);
                    result.add(e);
                }
                cursor.dispose();
            } catch (Exception e) {
                FileLog.e(e);
            }
            AndroidUtilities.runOnUIThread(() -> callback.run(result));
        });
    }

    public static void clearEdits() {
        queue.postRunnable(() -> {
            try {
                db().executeFast("DELETE FROM edits").stepThis().dispose();
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    /* ---------------------------------------------------------------- текст сообщения */

    /** Чем было сообщение: текст, а для медиа — его вид в квадратных скобках и подпись, если была. */
    public static String describe(MessageObject messageObject) {
        String label = null;
        if (messageObject.isPhoto()) {
            label = LocaleController.getString(R.string.AttachPhoto);
        } else if (messageObject.isVideo()) {
            label = LocaleController.getString(R.string.AttachVideo);
        } else if (messageObject.isRoundVideo()) {
            label = LocaleController.getString(R.string.AttachRound);
        } else if (messageObject.isVoice()) {
            label = LocaleController.getString(R.string.AttachAudio);
        } else if (messageObject.isMusic()) {
            label = LocaleController.getString(R.string.AttachMusic);
        } else if (messageObject.isSticker() || messageObject.isAnimatedEmoji()) {
            label = LocaleController.getString(R.string.AttachSticker);
        } else if (messageObject.isGif()) {
            label = LocaleController.getString(R.string.AttachGif);
        } else if (messageObject.isLocation()) {
            label = LocaleController.getString(R.string.AttachLocation);
        } else if (messageObject.isPoll()) {
            label = LocaleController.getString(R.string.Poll);
        } else if (messageObject.isDice()) {
            label = LocaleController.getString(R.string.AttachGame);
        } else if (messageObject.isDocument()) {
            label = LocaleController.getString(R.string.AttachDocument);
        }
        final String text = messageObject.messageText == null ? "" : messageObject.messageText.toString().trim();
        if (label == null) {
            return text;
        }
        return "[" + label + "]" + (TextUtils.isEmpty(text) || text.equals(label) ? "" : " " + text);
    }

    public static class Deleted {
        public long dialogId;
        public int mid;
        public int date;
        public long senderId;
        public String text;
    }

    public static class Edit {
        public int editDate;
        public int savedAt;
        public String text;
    }
}
