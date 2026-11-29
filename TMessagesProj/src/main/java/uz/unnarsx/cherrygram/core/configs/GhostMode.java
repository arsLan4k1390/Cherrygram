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

    public boolean hidesActivity(long dialogId, long selfId) {
        return isEnabled() && selfId != 0 && dialogId != selfId && DialogObject.isUserDialog(dialogId)
                && !exceptions().contains(String.valueOf(dialogId));
    }

    // Receipt mutations are serialized on stageQueue. Store only a high-water mark, never message text.
    public boolean deferRead(long dialogId, long selfId, int maxId) {
        if (maxId <= 0 || maxId == Integer.MAX_VALUE || !hidesActivity(dialogId, selfId)) return false;
        if (maxId > pendingRead(dialogId)) prefs.edit().putInt(PENDING + dialogId, maxId).apply();
        return true;
    }

    public int pendingRead(long dialogId) {
        return prefs.getInt(PENDING + dialogId, 0);
    }

    public ArrayList<Long> pendingDialogs() {
        ArrayList<Long> ids = new ArrayList<>();
        for (String key : prefs.getAll().keySet()) {
            if (key.startsWith(PENDING)) ids.add(Long.parseLong(key.substring(PENDING.length())));
        }
        return ids;
    }

    // An accepted outgoing text authorizes only what was already read, never later incoming messages.
    public void releaseAfterReply(long dialogId, int sentId) {
        int releasable = Math.min(sentId, pendingRead(dialogId));
        if (releasable > prefs.getInt(RELEASED + dialogId, 0)) {
            prefs.edit().putInt(RELEASED + dialogId, releasable).apply();
        }
    }

    public int readyToSend(long dialogId, long selfId) {
        int pending = pendingRead(dialogId);
        return pending > 0 && hidesActivity(dialogId, selfId)
                ? Math.min(pending, prefs.getInt(RELEASED + dialogId, 0)) : pending;
    }

    public void acknowledge(long dialogId, int maxId) {
        int pending = pendingRead(dialogId);
        if (pending == 0) return;
        SharedPreferences.Editor editor = prefs.edit();
        if (pending <= maxId) editor.remove(PENDING + dialogId);
        if (prefs.getInt(RELEASED + dialogId, 0) <= maxId) editor.remove(RELEASED + dialogId);
        editor.apply();
    }
}
