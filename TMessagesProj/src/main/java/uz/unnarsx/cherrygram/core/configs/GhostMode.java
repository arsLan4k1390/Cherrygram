package uz.unnarsx.cherrygram.core.configs;

import android.content.SharedPreferences;

import org.telegram.messenger.DialogObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Device-local settings. Use the account's UserConfig preferences (cleared on logout). */
public final class GhostMode {
    private static final String ENABLED = "cgGhostMode";
    // Packet controls and manual server reads follow AyuGram4A; local unread state remains Telegram's.
    private static final String HOLD_READS = "cgGhostHoldReads", HIDE_ACTIVITY = "cgGhostHideActivity";
    private static final String AFTER_SEND = "cgGhostReadAfterSend", INCLUDE_CHATS = "cgGhostIncludeChats";
    private static final String HIDE_ONLINE = "cgGhostHideOnline";
    private static final String USING_ONLINE_LIST = "cgGhostUsingOnlineList";
    private static final String EXCEPTIONS = "cgGhostExceptions";
    private static final String PENDING = "cgGhostRead_";
    private static final String RELEASED = "cgGhostReleased_";
    private final SharedPreferences prefs;

    public GhostMode(SharedPreferences prefs) {
        this.prefs = prefs;
    }

    public boolean isEnabled() {
        return prefs.getBoolean(ENABLED, false);
    }

    public void setEnabled(boolean enabled) {
        prefs.edit().putBoolean(ENABLED, enabled).apply();
    }

    public boolean hideOnline() {
        return prefs.getBoolean(HIDE_ONLINE, true);
    }

    public void setHideOnline(boolean hide) {
        prefs.edit().putBoolean(HIDE_ONLINE, hide).remove(USING_ONLINE_LIST).apply();
    }

    public void useConfirmedOnlineList() {
        prefs.edit().putBoolean(HIDE_ONLINE, false).putBoolean(USING_ONLINE_LIST, true).apply();
    }

    private Set<String> exceptions() {
        return prefs.getStringSet(EXCEPTIONS, Collections.emptySet());
    }

    public ArrayList<Long> getExceptions() {
        ArrayList<Long> ids = new ArrayList<>();
        for (String id : exceptions()) {
            ids.add(Long.parseLong(id));
        }
        return ids;
    }

    public void setExceptions(ArrayList<Long> ids) {
        HashSet<String> saved = new HashSet<>();
        for (long id : ids) {
            if (DialogObject.isUserDialog(id)) saved.add(String.valueOf(id));
        }
        if (saved.equals(exceptions())) return;
        SharedPreferences.Editor editor = prefs.edit().putStringSet(EXCEPTIONS, saved);
        // Stop publishing this session to the old list until the user approves the new cloud rules.
        if (prefs.getBoolean(USING_ONLINE_LIST, false)) editor.putBoolean(HIDE_ONLINE, true).remove(USING_ONLINE_LIST);
        editor.apply();
    }

    public boolean holdReads() { return prefs.getBoolean(HOLD_READS, true); }
    public void setHoldReads(boolean value) { prefs.edit().putBoolean(HOLD_READS, value).apply(); }
    public boolean hideActivityPackets() { return prefs.getBoolean(HIDE_ACTIVITY, true); }
    public void setHideActivityPackets(boolean value) { prefs.edit().putBoolean(HIDE_ACTIVITY, value).apply(); }
    public boolean markReadAfterSend() { return prefs.getBoolean(AFTER_SEND, true); }
    public void setMarkReadAfterSend(boolean value) { prefs.edit().putBoolean(AFTER_SEND, value).apply(); }
    public boolean includeChats() { return prefs.getBoolean(INCLUDE_CHATS, false); }
    public void setIncludeChats(boolean value) { prefs.edit().putBoolean(INCLUDE_CHATS, value).apply(); }

    private boolean appliesTo(long dialogId, long selfId) {
        if (!isEnabled() || selfId == 0 || dialogId == selfId) return false;
        if (DialogObject.isChatDialog(dialogId)) return includeChats();
        return DialogObject.isUserDialog(dialogId) && !exceptions().contains(String.valueOf(dialogId));
    }

    public boolean hidesActivity(long dialogId, long selfId) {
        return appliesTo(dialogId, selfId) && hideActivityPackets();
    }

    public boolean holdsReads(long dialogId, long selfId) {
        return appliesTo(dialogId, selfId) && holdReads();
    }

    /** A discussion's read_max_id does not authorize a readHistory for its parent (or another topic). */
    public record Receipt(long dialogId, long topicId) {
        private String suffix() { return topicId == 0 ? Long.toString(dialogId) : dialogId + ":" + topicId; }
    }

    // Stage queue only for mutations. Topic zero retains the on-disk keys from earlier versions.
    public boolean deferRead(long dialogId, long selfId, long topicId, int maxId) {
        if (maxId <= 0 || maxId == Integer.MAX_VALUE || topicId < 0 || topicId > Integer.MAX_VALUE || !holdsReads(dialogId, selfId)) return false;
        Receipt key = new Receipt(dialogId, topicId);
        if (maxId > pendingRead(key)) prefs.edit().putInt(PENDING + key.suffix(), maxId).apply();
        return true;
    }

    public int pendingRead(Receipt key) { return prefs.getInt(PENDING + key.suffix(), 0); }

    public boolean hasHeldReceipt(Receipt key, long owner) {
        return holdsReads(key.dialogId(), owner) && pendingRead(key) > 0;
    }

    public ArrayList<Receipt> pendingReceipts() {
        ArrayList<Receipt> keys = new ArrayList<>();
        for (String k : prefs.getAll().keySet()) {
            if (!k.startsWith(PENDING)) continue;
            String id = k.substring(PENDING.length());
            int split = id.indexOf(':');
            try {
                keys.add(split < 0 ? new Receipt(Long.parseLong(id), 0) :
                        new Receipt(Long.parseLong(id.substring(0, split)), Long.parseLong(id.substring(split + 1))));
            } catch (NumberFormatException ignored) { /* Not a receipt. */ }
        }
        return keys;
    }

    public void releaseAfterReply(Receipt key, int sentId) {
        if (markReadAfterSend()) authorize(key, sentId);
    }

    // The UI supplies the watermark from the tap, not a second, later read of the chat.
    public void authorize(Receipt key, int throughId) {
        int limit = Math.min(throughId, pendingRead(key));
        String released = RELEASED + key.suffix();
        if (limit > prefs.getInt(released, 0)) prefs.edit().putInt(released, limit).apply();
    }

    public int readyToSend(Receipt key, long selfId) {
        int pending = pendingRead(key);
        return pending > 0 && holdsReads(key.dialogId, selfId)
                ? Math.min(pending, prefs.getInt(RELEASED + key.suffix(), 0)) : pending;
    }

    public void acknowledge(Receipt key, int maxId) {
        int pending = pendingRead(key);
        if (pending == 0) return;
        String suffix = key.suffix();
        SharedPreferences.Editor editor = prefs.edit();
        if (pending <= maxId) editor.remove(PENDING + suffix);
        if (prefs.getInt(RELEASED + suffix, 0) <= maxId) editor.remove(RELEASED + suffix);
        editor.apply();
    }
}
