/**
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 */

package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.view.View;

import androidx.biometric.BiometricPrompt;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.PrivacyControlActivity;
import org.telegram.ui.UsersSelectActivity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

import uz.unnarsx.cherrygram.chats.archive.DeletedMessageArchive;
import uz.unnarsx.cherrygram.core.CGBiometricPrompt;
import uz.unnarsx.cherrygram.core.CherrygramLogger;
import uz.unnarsx.cherrygram.core.configs.CherrygramPrivacyConfig;
import uz.unnarsx.cherrygram.core.configs.GhostMode;
import uz.unnarsx.cherrygram.core.firebase.FirebaseAnalyticsHelper;
import uz.unnarsx.cherrygram.core.helpers.AppRestartHelper;
import uz.unnarsx.cherrygram.core.helpers.DeeplinkHelper;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

public class PrivacyPreferencesEntry extends BaseCGPreferencesEntry {


    private final int hideArchiveFromChatsListRow = 1;
    private final int askBiometricsToOpenDialogsRow = 2;
    private final int askBiometricsToOpenChatsRow = 3;
    private final int askBiometricsToOpenSecretChatsRow = 4;
    private final int askBiometricsToOpenArchivedChatsRow = 5;

    private final int lockedChatsRow = 6;
    private final int requireBiometricsToDeleteChatsRow = 7;
    private final int allowSystemPinRow = 8;
    private final int testFingerprintRow = 9;

    private final int googleAnalyticsRow = 10;
    private final int deleteAccountRow = 11;

    private static final int GHOST = 12, GHOST_EXCEPTIONS = 13, HIDE_ONLINE = 14, ONLINE_RULES = 15;
    private static final int ARCHIVE = 16, CLEAR_ARCHIVE = 17, APPLY_ONLINE_LIST = 18;
    private static final int HOLD_READS = 19, HIDE_ACTIVITY = 20, AFTER_SEND = 21, INCLUDE_CHATS = 22, SAVE_BOTS = 23;
    public enum Section { ALL, GHOST, DELETED }
    private final Section section;

    public PrivacyPreferencesEntry() {
        this(Section.ALL);
    }

    public PrivacyPreferencesEntry(Section section) {
        this.section = section;
    }

    private boolean applyingOnlineList;

    private final int hideArchivedStoriesRow = 1390;

    private boolean expandedBiometricSection = false;

    private static final Set<String> BIOMETRIC_SECTION_SLUGS = Set.of(
            ""
    );

    @Override
    protected CharSequence getTitle() {
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("privacy_preferences_screen");
        return getString(switch (section) {
            case GHOST -> R.string.CG_GhostMode;
            case DELETED -> R.string.CG_DeletedMessagesSettings;
            default -> R.string.SettingsPrivacySecurity;
        });
    }

    @Override
    protected String getKey() {
        return switch (section) {
            case GHOST -> DeeplinkHelper.DeepLinksRepo.CG_Ghost;
            case DELETED -> DeeplinkHelper.DeepLinksRepo.CG_Deleted;
            default -> DeeplinkHelper.DeepLinksRepo.CG_Privacy;
        };
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (section != Section.DELETED) addGhostRows(items);
        if (section != Section.GHOST) addArchiveRows(items);
        if (section != Section.ALL) return;

        items.add(UItem.asHeader(getString(R.string.FilterChats)));
        items.add(SettingsHelper.asSwitchCG(hideArchivedStoriesRow, getString(R.string.CG_HideArchivedStories), getString(R.string.CG_HideArchivedStoriesInfo))
                .setChecked(CherrygramPrivacyConfig.INSTANCE.getHideArchivedStories()));
        items.add(SettingsHelper.asSwitchCG(hideArchiveFromChatsListRow, getString(R.string.SP_HideArchive), getString(R.string.SP_HideArchive_Desc))
                .setChecked(CherrygramPrivacyConfig.INSTANCE.getHideArchiveFromChatsList())
                .slug("hideArchive")
        );
        if (getChatsPasswordHelper().checkBiometricAvailable()) {
            items.add(UItem.asShadow(null));
            items.add(
                    SettingsHelper.asExpandableSwitch(
                            askBiometricsToOpenDialogsRow,
                            R.drawable.msg_pin_code,
                            getString(R.string.Passcode),
                            getBiometricCountText()
                    )
                    .setChecked(
                            CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenChat() ||
                            CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenEncrypted() ||
                            CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenArchive()
                    )
                    .setCollapsed(!expandedBiometricSection)
                    .setClickCallback(v -> CGBiometricPrompt.prompt(getParentActivity(), () -> {
                        boolean newValue = !(
                                CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenChat() ||
                                CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenEncrypted() ||
                                CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenArchive()
                        );

                        CherrygramPrivacyConfig.INSTANCE.setAskBiometricsToOpenChat(newValue);
                        CherrygramPrivacyConfig.INSTANCE.setAskBiometricsToOpenEncrypted(newValue);
                        CherrygramPrivacyConfig.INSTANCE.setAskBiometricsToOpenArchive(newValue);

                        expandedBiometricSection = !expandedBiometricSection;
                        updateRows(true);
                    }))
                    .slug("passcodeLock")
            );
            if (expandedBiometricSection) {
                items.add(UItem.asRoundCheckbox(askBiometricsToOpenChatsRow, getString(R.string.FilterChats))
                        .setChecked(CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenChat())
                        .setPad(1)
                );

                items.add(UItem.asRoundCheckbox(askBiometricsToOpenSecretChatsRow, getString(R.string.SecretChat))
                        .setChecked(CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenEncrypted())
                        .setPad(1)
                );

                items.add(UItem.asRoundCheckbox(askBiometricsToOpenArchivedChatsRow, getString(R.string.ArchivedChats))
                        .setChecked(CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenArchive())
                        .setPad(1)
                );
            }

            items.add(UItem.asShadow(getString(R.string.SP_AskBioToOpenChats_Desc)));

            if (CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenChat()) {
                items.add(UItem.asButton(lockedChatsRow, R.drawable.msg_discussion, getString(R.string.SP_LockedChats), String.valueOf(getChatsPasswordHelper().getLockedChatsCount()))
                        .slug("lockedChats")
                );
            }
            items.add(SettingsHelper.asSwitchCG(requireBiometricsToDeleteChatsRow, getString(R.string.SP_AskPinBeforeDelete), getString(R.string.SP_AskPinBeforeDelete_Desc))
                    .setChecked(CherrygramPrivacyConfig.INSTANCE.getAskPasscodeBeforeDelete())
                    .slug("askPasscodeToDelete")
            );
            items.add(SettingsHelper.asSwitchCG(allowSystemPinRow, getString(R.string.SP_AllowUseSystemPasscode), getString(R.string.SP_AllowUseSystemPasscode_Desc))
                    .setChecked(CherrygramPrivacyConfig.INSTANCE.getAllowSystemPasscode())
                    .slug("useSystemPin")
            );
        }
        items.add(UItem.asButton(testFingerprintRow, R.drawable.fingerprint, getString(R.string.SP_TestFingerprint))
                .slug("testFingerprint")
        );
        items.add(UItem.asShadow(getString(R.string.SP_TestFingerprint_Desc)));

        items.add(UItem.asHeader(getString(R.string.LocalMiscellaneousCache)));
        /*items.add(SettingsHelper.asSwitchCG(googleAnalyticsRow, getString(R.string.SP_GoogleAnalytics), getString(R.string.SP_GoogleAnalytics_Desc))
                .setChecked(CherrygramPrivacyConfig.INSTANCE.getGoogleAnalytics())
        );*/

        UItem deleteAccountButton = UItem.asButton(
                deleteAccountRow,
                R.drawable.msg_delete,
                getString(R.string.SP_DeleteAccount)
        );
        deleteAccountButton.slug("deleteAccount");
        deleteAccountButton.red = true;
        items.add(deleteAccountButton);
        items.add(UItem.asShadow(null));
    }

    private void addGhostRows(ArrayList<UItem> items) {
        GhostMode ghost = getMessagesController().ghostMode;
        items.add(UItem.asHeader(getString(R.string.SP_Header_Privacy)));
        items.add(SettingsHelper.asSwitchCG(GHOST, getString(R.string.CG_GhostMode), getString(R.string.CG_GhostModeInfo))
                .setChecked(ghost.isEnabled()).setEnabled(!applyingOnlineList).slug("ghostMode"));
        if (ghost.isEnabled()) {
            items.add(SettingsHelper.asSwitchCG(HOLD_READS, getString(R.string.CG_GhostHoldReads)).setChecked(ghost.holdReads()).setEnabled(!applyingOnlineList));
            if (ghost.holdReads()) items.add(SettingsHelper.asSwitchCG(AFTER_SEND, getString(R.string.CG_GhostReadAfterSend), getString(R.string.CG_GhostReadAfterSendInfo))
                    .setChecked(ghost.markReadAfterSend()).setEnabled(!applyingOnlineList));
            items.add(SettingsHelper.asSwitchCG(HIDE_ACTIVITY, getString(R.string.CG_GhostHideActivity)).setChecked(ghost.hideActivityPackets()).setEnabled(!applyingOnlineList));
            items.add(SettingsHelper.asSwitchCG(INCLUDE_CHATS, getString(R.string.CG_GhostIncludeChats)).setChecked(ghost.includeChats()).setEnabled(!applyingOnlineList));
            int count = ghost.getExceptions().size();
            items.add(UItem.asButton(GHOST_EXCEPTIONS, getString(R.string.CG_GhostExceptions), String.valueOf(count)).setEnabled(!applyingOnlineList));
            items.add(SettingsHelper.asSwitchCG(HIDE_ONLINE, getString(R.string.CG_GhostHideOnline), getString(R.string.CG_GhostHideOnlineInfo))
                    .setChecked(ghost.hideOnline()).setEnabled(!applyingOnlineList));
            if (count > 0) items.add(UItem.asButton(APPLY_ONLINE_LIST, getString(R.string.CG_GhostApplyOnlineList)).setEnabled(!applyingOnlineList));
            items.add(UItem.asButton(ONLINE_RULES, getString(R.string.PrivacyLastSeen)).setEnabled(!applyingOnlineList));
            items.add(UItem.asShadow(getString(R.string.CG_GhostLimits)));
        }
    }

    private void addArchiveRows(ArrayList<UItem> items) {
        boolean archiveEnabled = DeletedMessageArchive.isEnabled(currentAccount);
        items.add(SettingsHelper.asSwitchCG(ARCHIVE, getString(R.string.CG_ArchiveDeletedText), getString(R.string.CG_ArchiveDeletedTextInfo))
                .setChecked(archiveEnabled).slug("deletedText"));
        if (archiveEnabled) {
            items.add(SettingsHelper.asSwitchCG(SAVE_BOTS, getString(R.string.CG_ArchiveBotText)).setChecked(DeletedMessageArchive.includeBots(currentAccount)));
            items.add(UItem.asButton(CLEAR_ARCHIVE, R.drawable.msg_delete, getString(R.string.CG_ClearDeletedArchive)));
        }
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        GhostMode ghost = getMessagesController().ghostMode;
        if (!item.enabled) return;
        if (item.id == GHOST) {
            ghost.setEnabled(!ghost.isEnabled());
            getMessagesController().onGhostSettingsChanged();
            updateRows(true);
        } else if (item.id == HOLD_READS || item.id == HIDE_ACTIVITY || item.id == AFTER_SEND || item.id == INCLUDE_CHATS) {
            switch (item.id) {
                case HOLD_READS -> ghost.setHoldReads(!ghost.holdReads());
                case HIDE_ACTIVITY -> ghost.setHideActivityPackets(!ghost.hideActivityPackets());
                case AFTER_SEND -> ghost.setMarkReadAfterSend(!ghost.markReadAfterSend());
                case INCLUDE_CHATS -> ghost.setIncludeChats(!ghost.includeChats());
            }
            getMessagesController().onGhostSettingsChanged();
            updateRows(true);
        } else if (item.id == SAVE_BOTS) {
            DeletedMessageArchive.setIncludeBots(currentAccount, !DeletedMessageArchive.includeBots(currentAccount));
            updateRows(true);
        } else if (item.id == GHOST_EXCEPTIONS) {
            final long owner = getUserConfig().getClientUserId();
            UsersSelectActivity picker = new UsersSelectActivity(true, ghost.getExceptions(), 0).asGhostExceptions();
            picker.setCurrentAccount(currentAccount);
            picker.setDelegate((ids, unused) -> {
                if (owner == 0 || owner != getUserConfig().getClientUserId()) return;
                ghost.setExceptions(ids);
                getMessagesController().onGhostSettingsChanged();
                updateRows(true);
            });
            presentFragment(picker);
        } else if (item.id == HIDE_ONLINE) {
            ghost.setHideOnline(!ghost.hideOnline());
            getMessagesController().onGhostSettingsChanged();
            updateRows(true);
        } else if (item.id == APPLY_ONLINE_LIST) {
            ArrayList<Long> ids = ghost.getExceptions();
            long owner = getUserConfig().getClientUserId();
            showDialog(new AlertDialog.Builder(getContext(), getResourceProvider())
                    .setTitle(getString(R.string.CG_GhostApplyOnlineList))
                    .setMessage(formatString(R.string.CG_GhostApplyOnlineListInfo, ids.size()))
                    .setNegativeButton(getString(R.string.Cancel), null)
                    .setPositiveButton(getString(R.string.CG_Apply), (d, w) -> applyOnlineList(owner, ids)).create());
        } else if (item.id == ONLINE_RULES) {
            getContactsController().loadPrivacySettings();
            PrivacyControlActivity rules = new PrivacyControlActivity(ContactsController.PRIVACY_RULES_TYPE_LASTSEEN);
            rules.setCurrentAccount(currentAccount);
            presentFragment(rules);
        } else if (item.id == ARCHIVE) {
            if (DeletedMessageArchive.isEnabled(currentAccount)) {
                confirmClearArchive(true);
            } else {
                DeletedMessageArchive.setEnabled(currentAccount, true);
                updateRows(true);
            }
        } else if (item.id == CLEAR_ARCHIVE) {
            confirmClearArchive(false);
        } else if (item.id == hideArchivedStoriesRow) {
            CherrygramPrivacyConfig.INSTANCE.setHideArchivedStories(!CherrygramPrivacyConfig.INSTANCE.getHideArchivedStories());
            SettingsHelper.updateCheckState(view, CherrygramPrivacyConfig.INSTANCE.getHideArchivedStories());

            showRestartBulletin();
        } else if (item.id == hideArchiveFromChatsListRow) {
            CherrygramPrivacyConfig.INSTANCE.setHideArchiveFromChatsList(!CherrygramPrivacyConfig.INSTANCE.getHideArchiveFromChatsList());
            SettingsHelper.updateCheckState(view, CherrygramPrivacyConfig.INSTANCE.getHideArchiveFromChatsList());

            CherrygramPrivacyConfig.INSTANCE.setAskBiometricsToOpenArchive(getChatsPasswordHelper().checkBiometricAvailable());
            updateRows(true);

            showRestartBulletin();
        } else if (item.id == askBiometricsToOpenDialogsRow) {
            expandedBiometricSection = !expandedBiometricSection;
            item.collapsed = !item.collapsed;

            updateRows(true);
        } else if (item.id == askBiometricsToOpenChatsRow) {
            CGBiometricPrompt.prompt(getParentActivity(), () -> {
                CherrygramPrivacyConfig.INSTANCE.setAskBiometricsToOpenChat(!CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenChat());
                SettingsHelper.updateCheckState(view, CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenChat());

                updateRows(true);
            });
        } else if (item.id == askBiometricsToOpenSecretChatsRow) {
            CGBiometricPrompt.prompt(getParentActivity(), () -> {
                CherrygramPrivacyConfig.INSTANCE.setAskBiometricsToOpenEncrypted(!CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenEncrypted());
                SettingsHelper.updateCheckState(view, CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenEncrypted());

                updateRows(true);
            });
        } else if (item.id == askBiometricsToOpenArchivedChatsRow) {
            CGBiometricPrompt.prompt(getParentActivity(), () -> {
                CherrygramPrivacyConfig.INSTANCE.setAskBiometricsToOpenArchive(!CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenArchive());
                SettingsHelper.updateCheckState(view, CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenArchive());

                updateRows(true);
            });
        } else if (item.id == lockedChatsRow) {
            CGBiometricPrompt.prompt(getParentActivity(), () -> createUsersSelectActivity(view));
        } else if (item.id == requireBiometricsToDeleteChatsRow) {
            CherrygramPrivacyConfig.INSTANCE.setAskPasscodeBeforeDelete(!CherrygramPrivacyConfig.INSTANCE.getAskPasscodeBeforeDelete());
            SettingsHelper.updateCheckState(view, CherrygramPrivacyConfig.INSTANCE.getAskPasscodeBeforeDelete());
        } else if (item.id == allowSystemPinRow) {
            CherrygramPrivacyConfig.INSTANCE.setAllowSystemPasscode(!CherrygramPrivacyConfig.INSTANCE.getAllowSystemPasscode());
            SettingsHelper.updateCheckState(view, CherrygramPrivacyConfig.INSTANCE.getAllowSystemPasscode());
        } else if (item.id == testFingerprintRow) {
            testFingerprint();
        } else if (item.id == googleAnalyticsRow) {
            CherrygramPrivacyConfig.INSTANCE.setGoogleAnalytics(!CherrygramPrivacyConfig.INSTANCE.getGoogleAnalytics());
            SettingsHelper.updateCheckState(view, CherrygramPrivacyConfig.INSTANCE.getGoogleAnalytics());

            FirebaseAnalyticsHelper.INSTANCE.onPrivacyConfigChanged(CherrygramPrivacyConfig.INSTANCE.getGoogleAnalytics());
        } else if (item.id == deleteAccountRow) {
            if (getChatsPasswordHelper().checkBiometricAvailable()) {
                CGBiometricPrompt.prompt(getParentActivity(), () -> DeleteAccountDialog.showDeleteAccountDialog(this));
            } else {
                DeleteAccountDialog.showDeleteAccountDialog(this);
            }
        }
    }

    @Override
    public void scrollToRow(String slug, Runnable unknown) {
        boolean needsExpand = false;
        if (BIOMETRIC_SECTION_SLUGS.contains(slug) && !expandedBiometricSection) {
            expandedBiometricSection = true;
            needsExpand = true;
        }
        if (needsExpand) {
            updateRows(true);
        }
        super.scrollToRow(slug, unknown);
    }

    private String getBiometricCountText() {
        int count = 0;

        if (CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenChat()) count++;
        if (CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenEncrypted()) count++;
        if (CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenArchive()) count++;

        return count + "/3";
    }

    private void createUsersSelectActivity(View view) {
        AndroidUtilities.runOnUIThread(() -> {
            UsersSelectActivity activity = getUsersSelectActivity();
            activity.setDelegate((ids, type) -> {
                Set<Long> chatIds = new HashSet<>(ids);

                Set<String> lockedChats = new HashSet<>(getChatsPasswordHelper().getArrayList(getChatsPasswordHelper().getPasscodeArray()));

                CherrygramLogger.d(() -> "old locked chats array: " + lockedChats);

                lockedChats.clear();

                if (!chatIds.isEmpty()) {
                    for (Long id : chatIds) {
                        if (DialogObject.isUserDialog(id) || DialogObject.isChatDialog(id)) {
                            lockedChats.add(String.valueOf(id));
                        }
                    }
                }

                getChatsPasswordHelper().saveArrayList(
                        new ArrayList<>(lockedChats),
                        getChatsPasswordHelper().getPasscodeArray()
                );

                CherrygramLogger.d(() -> "new locked chats array: " + lockedChats);

                SettingsHelper.updateButtonValue(view, String.valueOf(getChatsPasswordHelper().getLockedChatsCount()));
            });

            presentFragment(activity);
        }, 300);
    }

    private UsersSelectActivity getUsersSelectActivity() {
        ArrayList<Long> chatsList = new ArrayList<>();
        ArrayList<String> lockedChatIds = getChatsPasswordHelper().getArrayList(getChatsPasswordHelper().getPasscodeArray());

        for (String chatIdStr : lockedChatIds) {
            long chatId = Long.parseLong(chatIdStr);

            TLRPC.User user = getMessagesController().getUser(chatId);
            TLRPC.Chat chat = getMessagesController().getChat(-chatId);

            if (user != null) {
                chatsList.add(user.id);
            } else if (chat != null) {
                chatsList.add(-chat.id);
            }
        }

        UsersSelectActivity activity = new UsersSelectActivity(true, chatsList, 0);
        activity.asLockedChats();
        return activity;
    }

    // Telegram has no per-peer updateStatus. Only replace its account-wide Last Seen rules on explicit confirmation.
    private void applyOnlineList(long owner, ArrayList<Long> ids) {
        GhostMode ghost = getMessagesController().ghostMode;
        if (applyingOnlineList || owner == 0 || owner != getUserConfig().getClientUserId() || !ghost.isEnabled() || ids.isEmpty()) return;
        HashSet<Long> expected = new HashSet<>(ids);
        if (!expected.equals(new HashSet<>(ghost.getExceptions()))) return;
        TLRPC.TL_inputPrivacyValueAllowUsers allowed = new TLRPC.TL_inputPrivacyValueAllowUsers();
        for (long id : ids) {
            TLRPC.User user = getMessagesController().getUser(id);
            if (user == null || user.deleted || id == owner) {
                BulletinFactory.of(this).createErrorBulletin(getString(R.string.CG_GhostOnlineListUnavailable)).show();
                return; // Never submit an incomplete list.
            }
            allowed.users.add(getMessagesController().getInputUser(user));
        }
        TL_account.setPrivacy req = new TL_account.setPrivacy();
        req.key = new TLRPC.TL_inputPrivacyKeyStatusTimestamp();
        req.rules.add(allowed);
        req.rules.add(new TLRPC.TL_inputPrivacyValueDisallowAll());
        applyingOnlineList = true;
        ghost.setHideOnline(true); // Stay offline until the server confirms the requested visibility.
        getMessagesController().onGhostSettingsChanged();
        updateRows(true);
        getConnectionsManager().sendRequest(req, (res, error) -> AndroidUtilities.runOnUIThread(() -> {
            applyingOnlineList = false;
            if (owner != getUserConfig().getClientUserId()) return;
            if (error == null && res instanceof TL_account.privacyRules rules) {
                getMessagesController().putUsers(rules.users, false);
                getMessagesController().putChats(rules.chats, false);
                getContactsController().setPrivacyRules(rules.rules, ContactsController.PRIVACY_RULES_TYPE_LASTSEEN);
                if (!isFinished && ghost.isEnabled() && expected.equals(new HashSet<>(ghost.getExceptions()))) {
                    if (matchesOnlineList(rules.rules, expected)) {
                        ghost.useConfirmedOnlineList();
                        getMessagesController().onGhostSettingsChanged();
                    } else {
                        BulletinFactory.of(this).createErrorBulletin(getString(R.string.CG_GhostOnlineListUnavailable)).show();
                    }
                }
            } else if (!isFinished) {
                BulletinFactory.of(this).createErrorBulletin(getString(R.string.ErrorOccurred)).show();
            }
            if (!isFinished) updateRows(true);
        }), ConnectionsManager.RequestFlagFailOnServerErrors);
    }

    private static boolean matchesOnlineList(ArrayList<TLRPC.PrivacyRule> rules, Set<Long> expected) {
        Set<Long> allowed = new HashSet<>();
        boolean denyOthers = false;
        for (TLRPC.PrivacyRule rule : rules) {
            if (rule instanceof TLRPC.TL_privacyValueAllowUsers users && !denyOthers) allowed.addAll(users.users);
            else if (rule instanceof TLRPC.TL_privacyValueDisallowAll) denyOthers = true;
            else return false;
        }
        return denyOthers && expected.equals(allowed);
    }

    private void confirmClearArchive(boolean disable) {
        final long owner = getUserConfig().getClientUserId();
        showDialog(new AlertDialog.Builder(getContext(), getResourceProvider())
                .setTitle(getString(disable ? R.string.CG_DisableDeletedArchive : R.string.CG_ClearDeletedArchive))
                .setMessage(getString(R.string.CG_ClearDeletedArchiveInfo))
                .setNegativeButton(getString(R.string.Cancel), null)
                .setPositiveButton(getString(R.string.Delete), (dialog, which) -> {
                    if (owner == 0 || owner != getUserConfig().getClientUserId()) return;
                    if (disable) DeletedMessageArchive.setEnabled(currentAccount, false);
                    DeletedMessageArchive.clear(currentAccount, owner, ok -> {
                        if (!isFinished && !ok) BulletinFactory.of(this).createErrorBulletin(getString(R.string.ErrorOccurred)).show();
                    });
                    updateRows(true);
                }).create());
    }

    private void testFingerprint() {
        CGBiometricPrompt.fixFingerprint(getParentActivity(), new CGBiometricPrompt.CGBiometricListener() {
            @Override
            public void onSuccess(BiometricPrompt.AuthenticationResult result) {
                handle();
            }

            @Override
            public void onFailed() {
                // showError(0);
            }

            @Override
            public void onError(int error, CharSequence msg) {
                showError(error);
            }

            private void handle() {
                CGBiometricPrompt.cancelPendingAuthentications();
                CGBiometricPrompt.reloadFingerprintState();

                if (listView != null && listView.adapter != null) updateRows(true);

                if (CGBiometricPrompt.hasFingerprintCached()) {
                    AndroidUtilities.runOnUIThread(() ->
                            BulletinFactory.of(PrivacyPreferencesEntry.this)
                                    .createSimpleBulletin(
                                            R.raw.chats_infotip,
                                            getString(R.string.SP_BiometricUnavailable_Test_Fixed),
                                            getString(R.string.CG_RestartToApply),
                                            getString(R.string.OK),
                                            () -> AppRestartHelper.restartApp(getContext())
                                    ).show(),
                            300
                    );
                } else {
                    showError(0);
                }
            }

            private void showError(int error) {
                String title = getString(R.string.CG_AppCrashed) + (error == 0 ? "" : " (e" + error + ")");

                BulletinFactory.of(PrivacyPreferencesEntry.this).createSimpleBulletin(
                        R.raw.chats_infotip,
                        title,
                        getString(R.string.SP_BiometricUnavailable_Test_Wrong_Desc),
                        getString(R.string.Settings),
                        this::openFingerprintSettings
                ).show();
            }

            private void openFingerprintSettings() {
                Intent fallbackIntent = new Intent(Settings.ACTION_SECURITY_SETTINGS);

                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        Intent fingerprintIntent = new Intent(Settings.ACTION_FINGERPRINT_ENROLL);
                        fingerprintIntent.setPackage("com.android.settings");

                        if (fingerprintIntent.resolveActivity(getContext().getPackageManager()) != null) {
                            getContext().startActivity(fingerprintIntent);
                            return;
                        }
                    }
                    getContext().startActivity(fallbackIntent);
                } catch (SecurityException e) {
                    CherrygramLogger.e(e);
                    getContext().startActivity(fallbackIntent);
                } catch (Exception e) {
                    CherrygramLogger.e(e);
                }
            }
        });
    }

}