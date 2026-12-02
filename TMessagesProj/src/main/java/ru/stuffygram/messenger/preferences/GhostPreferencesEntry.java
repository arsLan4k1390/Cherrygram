package ru.stuffygram.messenger.preferences;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.telegram.messenger.DialogObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.UsersSelectActivity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import ru.stuffygram.messenger.core.configs.StuffyConfig;
import ru.stuffygram.messenger.core.firebase.FirebaseAnalyticsHelper;
import ru.stuffygram.messenger.core.helpers.StuffyHistoryStorage;
import ru.stuffygram.messenger.preferences.helpers.SettingsHelper;

/**
 * Stuffygram: «Режим призрака» (онлайн, «печатает», прочтение, истории, реакции, скриншоты)
 * и «История сообщений» (удалённые и изменённые сообщения, медиа на один просмотр).
 */
public class GhostPreferencesEntry extends BaseCGPreferencesEntry {

    private final int ghostSectionRow = 1;
    private final int ghostOnlineRow = 2;
    private final int ghostTypingRow = 3;
    private final int ghostNoReadRow = 4;
    private final int ghostStoriesRow = 5;
    private final int ghostReadOnSendRow = 6;
    private final int ghostInstantOfflineRow = 7;
    private final int ghostScreenshotsRow = 8;
    private final int ghostExceptionsRow = 9;

    private final int saveDeletedRow = 20;
    private final int saveEditedRow = 21;
    private final int viewOnceMultiRow = 22;
    private final int clearHistoryRow = 23;

    private boolean expandedGhostSection = StuffyConfig.isGhostEnabled();

    @Override
    protected CharSequence getTitle() {
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("ghost_preferences_screen");
        return getString(R.string.ST_Ghost);
    }

    @Override
    protected String getKey() {
        return "st_ghost";
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(
                SettingsHelper.asExpandableSwitch(
                        ghostSectionRow,
                        R.drawable.msg_block,
                        getString(R.string.ST_Ghost_Enable),
                        getString(R.string.ST_Ghost_Desc)
                )
                .setChecked(StuffyConfig.isGhostEnabled())
                .setCollapsed(!expandedGhostSection)
                .setClickCallback(v -> {
                    expandedGhostSection = !expandedGhostSection;
                    updateRows(true);
                })
                .slug("ghostEnable")
        );
        if (expandedGhostSection) {
            items.add(UItem.asRoundCheckbox(ghostOnlineRow, getString(R.string.ST_GhostOnline))
                    .setChecked(StuffyConfig.isGhostHideOnline())
                    .setPad(1)
            );
            items.add(UItem.asRoundCheckbox(ghostTypingRow, getString(R.string.ST_GhostTyping))
                    .setChecked(StuffyConfig.isGhostHideTyping())
                    .setPad(1)
            );
            items.add(UItem.asRoundCheckbox(ghostNoReadRow, getString(R.string.ST_GhostNoRead))
                    .setChecked(StuffyConfig.isGhostNoRead())
                    .setPad(1)
            );
            items.add(UItem.asRoundCheckbox(ghostStoriesRow, getString(R.string.ST_GhostStories))
                    .setChecked(StuffyConfig.isGhostHideStoryViews())
                    .setPad(1)
            );
            items.add(UItem.asRoundCheckbox(ghostReadOnSendRow, getString(R.string.ST_GhostReadOnSend))
                    .setChecked(StuffyConfig.isGhostReadOnSend())
                    .setPad(1)
            );
            items.add(UItem.asRoundCheckbox(ghostInstantOfflineRow, getString(R.string.ST_GhostInstantOffline))
                    .setChecked(StuffyConfig.isGhostInstantOffline())
                    .setPad(1)
            );
            items.add(UItem.asRoundCheckbox(ghostScreenshotsRow, getString(R.string.ST_GhostScreenshots))
                    .setChecked(StuffyConfig.isGhostBlockScreenshots())
                    .setPad(1)
            );
            items.add(UItem.asButton(ghostExceptionsRow, R.drawable.msg_groups, getString(R.string.ST_GhostExceptions), getExceptionsValueText())
                    .slug("ghostExceptions")
            );
        }
        items.add(UItem.asShadow(getString(R.string.ST_GhostExceptions_Desc)));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.ST_History)));
        items.add(SettingsHelper.asSwitchCG(saveDeletedRow, getString(R.string.ST_SaveDeleted), getString(R.string.ST_SaveDeleted_Desc))
                .setChecked(StuffyConfig.isSaveDeleted())
                .slug("saveDeleted")
        );
        items.add(SettingsHelper.asSwitchCG(saveEditedRow, getString(R.string.ST_SaveEdited), getString(R.string.ST_SaveEdited_Desc))
                .setChecked(StuffyConfig.isSaveEdited())
                .slug("saveEdited")
        );
        items.add(SettingsHelper.asSwitchCG(viewOnceMultiRow, getString(R.string.ST_ViewOnceMulti), getString(R.string.ST_ViewOnceMulti_Desc))
                .setChecked(StuffyConfig.isViewOnceMulti())
                .slug("viewOnceMulti")
        );
        final UItem clearButton = UItem.asButton(clearHistoryRow, R.drawable.msg_delete, getString(R.string.ST_ClearHistory), null);
        clearButton.red = true;
        items.add(clearButton);
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ghostSectionRow) {
            StuffyConfig.setGhostEnabled(!StuffyConfig.isGhostEnabled());
            expandedGhostSection = StuffyConfig.isGhostEnabled();
            SettingsHelper.updateCheckState(view, StuffyConfig.isGhostEnabled());
            updateRows(true);
        } else if (item.id == ghostOnlineRow) {
            StuffyConfig.setGhostHideOnline(!StuffyConfig.isGhostHideOnline());
            SettingsHelper.updateCheckState(view, StuffyConfig.isGhostHideOnline());
        } else if (item.id == ghostTypingRow) {
            StuffyConfig.setGhostHideTyping(!StuffyConfig.isGhostHideTyping());
            SettingsHelper.updateCheckState(view, StuffyConfig.isGhostHideTyping());
        } else if (item.id == ghostNoReadRow) {
            StuffyConfig.setGhostNoRead(!StuffyConfig.isGhostNoRead());
            SettingsHelper.updateCheckState(view, StuffyConfig.isGhostNoRead());
        } else if (item.id == ghostStoriesRow) {
            StuffyConfig.setGhostHideStoryViews(!StuffyConfig.isGhostHideStoryViews());
            SettingsHelper.updateCheckState(view, StuffyConfig.isGhostHideStoryViews());
        } else if (item.id == ghostReadOnSendRow) {
            StuffyConfig.setGhostReadOnSend(!StuffyConfig.isGhostReadOnSend());
            SettingsHelper.updateCheckState(view, StuffyConfig.isGhostReadOnSend());
        } else if (item.id == ghostInstantOfflineRow) {
            StuffyConfig.setGhostInstantOffline(!StuffyConfig.isGhostInstantOffline());
            SettingsHelper.updateCheckState(view, StuffyConfig.isGhostInstantOffline());
        } else if (item.id == ghostScreenshotsRow) {
            StuffyConfig.setGhostBlockScreenshots(!StuffyConfig.isGhostBlockScreenshots());
            SettingsHelper.updateCheckState(view, StuffyConfig.isGhostBlockScreenshots());
        } else if (item.id == ghostExceptionsRow) {
            createUsersSelectActivity(view);
        } else if (item.id == saveDeletedRow) {
            StuffyConfig.setSaveDeleted(!StuffyConfig.isSaveDeleted());
            SettingsHelper.updateCheckState(view, StuffyConfig.isSaveDeleted());
        } else if (item.id == saveEditedRow) {
            StuffyConfig.setSaveEdited(!StuffyConfig.isSaveEdited());
            SettingsHelper.updateCheckState(view, StuffyConfig.isSaveEdited());
        } else if (item.id == viewOnceMultiRow) {
            StuffyConfig.setViewOnceMulti(!StuffyConfig.isViewOnceMulti());
            SettingsHelper.updateCheckState(view, StuffyConfig.isViewOnceMulti());
        } else if (item.id == clearHistoryRow) {
            StuffyHistoryStorage.clearDeleted(0);
            StuffyHistoryStorage.clearEdits();
        }
    }

    private void createUsersSelectActivity(View view) {
        final UsersSelectActivity activity = new UsersSelectActivity(true, new ArrayList<>(StuffyConfig.getGhostExceptions()), 0);
        activity.asLockedChats();
        activity.setDelegate((ids, type) -> {
            final Set<Long> dialogIds = new HashSet<>();
            for (Long id : ids) {
                if (DialogObject.isUserDialog(id) || DialogObject.isChatDialog(id)) {
                    dialogIds.add(id);
                }
            }
            final List<Long> sorted = new ArrayList<>(dialogIds);
            StuffyConfig.setGhostExceptions(sorted);
            if (view != null) {
                SettingsHelper.updateButtonValue(view, getExceptionsValueText());
            }
        });
        presentFragment(activity);
    }

    private String getExceptionsValueText() {
        final int count = StuffyConfig.getGhostExceptions().size();
        if (count == 0) {
            return getString(R.string.Default);
        }
        final ArrayList<String> names = new ArrayList<>();
        for (Long id : StuffyConfig.getGhostExceptions()) {
            if (names.size() >= 3) {
                break;
            }
            final TLRPC.User user = getMessagesController().getUser(id);
            final TLRPC.Chat chat = getMessagesController().getChat(-id);
            if (user != null) {
                names.add(org.telegram.messenger.UserObject.getUserName(user));
            } else if (chat != null) {
                names.add(chat.title);
            } else {
                names.add(String.valueOf(id));
            }
        }
        String joined = android.text.TextUtils.join(", ", names);
        if (count > names.size()) {
            joined += " +" + (count - names.size());
        }
        return joined;
    }
}
