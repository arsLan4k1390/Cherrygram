package uz.unnarsx.cherrygram.chats.archive;

import android.view.View;

import org.telegram.messenger.DialogObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

import uz.unnarsx.cherrygram.preferences.BaseCGPreferencesEntry;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

import static org.telegram.messenger.LocaleController.getString;

/** Opened from inside the chat, not a second (unlocked) list of all conversations. */
public class DeletedTextActivity extends BaseCGPreferencesEntry {
    private static final int MORE = -1;
    private final long owner, dialogId, topicId;
    private final ArrayList<DeletedMessageArchive.Entry> entries = new ArrayList<>();
    private boolean loading, hasMore, failed;
    private int generation;

    public DeletedTextActivity(int account, long dialogId, long topicId) {
        setCurrentAccount(account);
        owner = getUserConfig().getClientUserId();
        this.dialogId = dialogId;
        this.topicId = topicId;
    }

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.CG_DeletedTextArchive);
    }

    @Override
    public void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        generation++;
        entries.clear();
        loadPage();
    }

    private void loadPage() {
        final int request = generation;
        long before = entries.isEmpty() ? Long.MAX_VALUE : entries.get(entries.size() - 1).mid();
        loading = true;
        failed = false;
        updateRows(false);
        DeletedMessageArchive.loadPage(currentAccount, owner, dialogId, topicId, before, page -> {
            if (isFinished || request != generation) return;
            loading = false;
            failed = page == null;
            hasMore = !failed && page.size() > DeletedMessageArchive.PAGE_SIZE;
            if (failed) entries.clear();
            else entries.addAll(hasMore ? page.subList(0, DeletedMessageArchive.PAGE_SIZE) : page);
            updateRows(false);
        });
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        for (DeletedMessageArchive.Entry entry : entries) {
            String sender = entry.sender() == getUserConfig().getClientUserId() ? getString(R.string.FromYou)
                    : DialogObject.getDialogTitle(getMessagesController().getUserOrChat(entry.sender()));
            if (sender.isEmpty()) sender = String.valueOf(entry.sender());
            String heading = sender + " · " + LocaleController.formatDateAudio(entry.date(), false);
            items.add(SettingsHelper.asTextDetail(entry.mid(), 0, heading, entry.text()));
        }
        if (loading) {
            items.add(UItem.asShadow(getString(R.string.Loading)));
        } else if (failed) {
            items.add(UItem.asShadow(getString(R.string.ErrorOccurred)));
            items.add(UItem.asButton(MORE, getString(R.string.Retry)));
        } else if (hasMore) {
            items.add(UItem.asButton(MORE, getString(R.string.ShowMore)));
        } else if (entries.isEmpty()) {
            items.add(UItem.asShadow(getString(R.string.CG_DeletedTextArchiveEmpty)));
        }
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == MORE && !loading) {
            loadPage();
        } else if (item.id > 0 && owner == getUserConfig().getClientUserId()) {
            for (DeletedMessageArchive.Entry entry : entries) {
                if (entry.mid() != item.id) continue;
                String when = entry.deletedAt() == 0 ? getString(R.string.CG_ArchiveUnknownDate) : LocaleController.formatDateAudio(entry.deletedAt(), false);
                showDialog(new AlertDialog.Builder(getContext(), getResourceProvider())
                        .setTitle(getString(R.string.CG_DeleteLocalCopy))
                        .setMessage(LocaleController.formatString(R.string.CG_DeleteLocalCopyInfo, when))
                        .setNegativeButton(getString(R.string.Cancel), null)
                        .setPositiveButton(getString(R.string.Delete), (d, w) -> DeletedMessageArchive.remove(currentAccount, owner, entry, ok -> {
                            if (isFinished || owner != getUserConfig().getClientUserId()) return;
                            reload();
                            if (!ok) BulletinFactory.of(this).createErrorBulletin(getString(R.string.ErrorOccurred)).show();
                        })).create());
                break;
            }
        }
    }
}
