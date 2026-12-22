/**
 * This is the source code of Cherrygram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 */

package uz.unnarsx.cherrygram.preferences.messagemenu;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.telegram.messenger.R;
import org.telegram.ui.Cells.TextCheckCell2;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;
import java.util.List;

import uz.unnarsx.cherrygram.core.firebase.FirebaseAnalyticsHelper;
import uz.unnarsx.cherrygram.core.helpers.DeeplinkHelper;
import uz.unnarsx.cherrygram.preferences.BaseCGPreferencesEntry;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

public class MessageMenuItemsPreferencesEntry extends BaseCGPreferencesEntry {

    private final int previewRow = 1;
    private final int resetRow = 2;

    private MessageMenuPreviewCell previewCell;
    private List<MessageMenuItemsModel.Entry> entries;

    @Override
    protected CharSequence getTitle() {
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("message_menu_items_screen");
        return getString(R.string.CP_MessageMenuItems);
    }

    @Override
    protected String getKey() {
        return DeeplinkHelper.DeepLinksRepo.CG_Message_Menu_Items;
    }

    @Override
    public boolean onFragmentCreate() {
        entries = MessageMenuItemsModel.getEntries();
        return super.onFragmentCreate();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (previewCell != null) previewCell.rebuildInlineMenu();
        updateRows(false);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (previewCell == null) {
            previewCell = new MessageMenuPreviewCell(getContext(), MessageMenuPreviewCell.MODE_INLINE, currentAccount, getResourceProvider());
        }
        final UItem space = SettingsHelper.asSpaceCG(dp(8));
        space.id = -1;
        space.transparent = true;
        items.add(space);
        items.add(SettingsHelper.asCustomWithBackground(previewRow, previewCell, MessageMenuPreviewCell.INLINE_HEIGHT));
        items.add(UItem.asShadow(getString(MessageMenuItemsModel.compactActive()
                ? R.string.CP_MsgMenuItems_CompactHint
                : R.string.CP_MsgMenuItems_PreviewHint)));

        for (int group = 0; group < MessageMenuItemsModel.GROUPS_COUNT; group++) {
            items.add(UItem.asHeader(MessageMenuItemsModel.getGroupTitle(group)));
            for (MessageMenuItemsModel.Entry entry : entries) {
                if (entry.group != group) continue;
                final UItem item = UItem.asSwitchNoIcon(entry.id, entry.title).setChecked(entry.isEnabled());
                item.iconResId = entry.iconRes;
                items.add(item.slug(entry.key));
            }
            items.add(UItem.asShadow(null));
        }

        items.add(UItem.asButton(resetRow, R.drawable.msg_retry, getString(R.string.ThemeResetToDefaults))
                .setEnabled(!MessageMenuItemsModel.isDefault())
                .red()
                .slug("resetItems"));
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == resetRow) {
            if (MessageMenuItemsModel.isDefault()) return;
            MessageMenuItemsModel.resetToDefaults();
            entries = MessageMenuItemsModel.getEntries();
            if (previewCell != null) previewCell.rebuildInlineMenu();
            updateRows(true);
            BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check, getString(R.string.CP_MsgMenuItems_ResetDone)).show();
            return;
        }
        for (MessageMenuItemsModel.Entry entry : entries) {
            if (entry.id != item.id) continue;
            entry.toggle();
            final boolean enabled = entry.isEnabled();
            item.setChecked(enabled);
            if (view instanceof TextCheckCell2 cell) {
                cell.setChecked(enabled);
            }
            if (previewCell != null) previewCell.onItemToggled(entry.key);
            updateRows(true);
            return;
        }
    }

}