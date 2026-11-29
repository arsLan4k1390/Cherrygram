/**
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 */

package uz.unnarsx.cherrygram.preferences.tabs;

import android.content.Context;
import android.view.DragEvent;
import android.view.View;
import android.widget.LinearLayout;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.glass.GlassTabView;

import java.util.List;

import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;
import uz.unnarsx.cherrygram.core.ui.mainTabs.MainTabsManager;
import uz.unnarsx.cherrygram.core.ui.mainTabs.MainTabsManager.Tab;
import uz.unnarsx.cherrygram.core.ui.mainTabs.MainTabsManager.TabType;

/** Edits the very same list/order used by MainTabsActivity. Search is a separate, fixed end button. */
public class MainTabsPreviewCell extends LinearLayout {
    private boolean editing;
    private Runnable onChange;

    public MainTabsPreviewCell(Context context) {
        super(context);
        setOrientation(HORIZONTAL);
    }

    public void setEditMode(boolean editing) { this.editing = editing; }
    public void setOnTabsChangedListener(Runnable listener) { onChange = listener; }

    public void setTabs(List<Tab> tabs, Context context, Theme.ResourcesProvider provider, int account, boolean settings, boolean showSearch) {
        removeAllViews();
        for (Tab tab : tabs) {
            TabType type = tab.getType();
            if (type == TabType.SEARCH && !showSearch) continue;
            GlassTabView tile = MainTabsManager.INSTANCE.createTabView(context, provider, account, type, settings, showSearch);
            tile.setEnabledVisual(tab.enabled);
            tile.setContentDescription(LocaleController.getString(switch (type) {
                case CHATS -> R.string.MainTabsChats;
                case CONTACTS -> R.string.MainTabsContacts;
                case CALLS -> R.string.Calls;
                case SETTINGS -> R.string.Settings;
                case PROFILE -> R.string.MainTabsProfile;
                case SEARCH -> R.string.Search;
            }));
            addView(tile, new LayoutParams(0, LayoutParams.MATCH_PARENT, 1f));
            if (!editing) continue;
            tile.setFocusable(true);
            tile.setSelected(tab.enabled);
            if (type != TabType.CHATS) tile.setOnClickListener(v -> {
                tab.enabled = !tab.enabled;
                tile.setEnabledVisual(tab.enabled);
                tile.setSelected(tab.enabled);
                if (type == TabType.SEARCH) CherrygramAppearanceConfig.INSTANCE.setShowSearchInTabs(tab.enabled);
                save(tabs);
            });
            if (type == TabType.SEARCH) continue;
            tile.setTag(tab);
            tile.setOnLongClickListener(v -> v.startDragAndDrop(null, new View.DragShadowBuilder(v), v, 0));
            tile.setOnDragListener((v, event) -> {
                if (!(event.getLocalState() instanceof View source) || source.getParent() != this) return false;
                if (event.getAction() == DragEvent.ACTION_DROP && source != v) {
                    int to = tabs.indexOf(tab);
                    if (to >= 0 && tabs.remove(source.getTag())) {
                        tabs.add(to, (Tab) source.getTag());
                        setTabs(tabs, context, provider, account, settings, showSearch);
                        save(tabs);
                    }
                }
                return true;
            });
        }
    }

    private void save(List<Tab> tabs) {
        MainTabsManager.INSTANCE.saveTabs(tabs);
        if (onChange != null) onChange.run();
    }
}
