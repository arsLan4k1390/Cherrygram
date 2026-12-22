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

package uz.unnarsx.cherrygram.chats.helpers;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.util.SparseArray;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BaseController;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.browser.Browser;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.AccountFrozenAlert;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChannelAdminLogActivity;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.ChatReactionsEditActivity;
import org.telegram.ui.ChatUsersActivity;
import org.telegram.ui.Components.AnimatedEmojiDrawable;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.EditTextCaption;
import org.telegram.ui.Components.EmojiPacksAlert;
import org.telegram.ui.Components.Reactions.ChatCustomReactionsEditActivity;
import org.telegram.ui.Components.Reactions.ReactionsLayoutInBubble;
import org.telegram.ui.Components.TranslateAlert2;
import org.telegram.ui.Components.UndoView;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.StatisticActivity;
import org.telegram.ui.web.SearchEngine;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import uz.unnarsx.cherrygram.chats.CGMessageMenuInjector;
import uz.unnarsx.cherrygram.chats.JsonBottomSheet;
import uz.unnarsx.cherrygram.chats.gemini.GeminiResultsBottomSheet;
import uz.unnarsx.cherrygram.chats.gemini.GeminiSDKImplementation;
import uz.unnarsx.cherrygram.core.CGBiometricPrompt;
import uz.unnarsx.cherrygram.core.CGFeatureHooks;
import uz.unnarsx.cherrygram.core.CherrygramLogger;
import uz.unnarsx.cherrygram.core.configs.CherrygramChatsConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramPrivacyConfig;
import uz.unnarsx.cherrygram.core.configs.backup.BackupHelper;
import uz.unnarsx.cherrygram.helpers.network.StickersManager;
import uz.unnarsx.cherrygram.misc.Constants;
import uz.unnarsx.cherrygram.preferences.helpers.TextFieldAlert;

public class ChatActivityHelper extends BaseController {

    private static final ChatActivityHelper[] Instance = new ChatActivityHelper[UserConfig.MAX_ACCOUNT_COUNT];

    public ChatActivityHelper(int num) {
        super(num);
    }

    public static ChatActivityHelper getInstance(int num) {
        ChatActivityHelper localInstance = Instance[num];
        if (localInstance == null) {
            synchronized (ChatActivityHelper.class) {
                localInstance = Instance[num];
                if (localInstance == null) {
                    Instance[num] = localInstance = new ChatActivityHelper(num);
                }
            }
        }
        return localInstance;
    }

    /** Cherrygram chat options constant id's start */
    public final static int OPTION_JUMP_TO_BEGINNING = 2000;
    public final static int OPTION_DELETE_ALL_FROM_SELF = 2001;
    public final static int OPTION_UPGRADE_GROUP = 2002;
    public final static int OPTION_SELECT_BETWEEN = 2004;
    public final static int OPTION_SAVE_MESSAGE_CHAT = 2005;
    public final static int OPTION_FOR_ADMINS_REACTIONS = 2006;
    public final static int OPTION_FOR_ADMINS_PERMISSIONS = 2007;
    public final static int OPTION_FOR_ADMINS_ADMINISTRATORS = 2008;
    public final static int OPTION_FOR_ADMINS_MEMBERS = 2009;
    public final static int OPTION_FOR_ADMINS_STATISTICS = 2010;
    public final static int OPTION_FOR_ADMINS_RECENT_ACTIONS = 2011;
    public final static int OPTION_COPY_PHOTO = 2012;
    public final static int OPTION_COPY_PHOTO_AS_STICKER = 2013;
    public final static int OPTION_CLEAR_FROM_CACHE = 2014;
    public final static int OPTION_VIEW_HISTORY = 2015;
    public final static int OPTION_DOWNLOAD_STICKER = 2016;
    public final static int OPTION_FORWARD_WO_AUTHOR = 2017;
    public final static int OPTION_FORWARD_WO_CAPTION = 2018;
    public final static int OPTION_GET_CUSTOM_REACTIONS = 2019;
    public final static int OPTION_IMPORT_SETTINGS = 2020;
    public final static int OPTION_OPEN_IN = 2021;
    public final static int OPTION_DETAILS = 2022;
    public final static int OPTION_TRANSLATE_DOUBLE_TAP = 2023;
    public final static int OPTION_GO_TO_SAVED = 2025;
    public final static int OPTION_ASK_PASSCODE = 2026;
    public final static int OPTION_DO_NOT_ASK_PASSCODE = 2027;
    public final static int OPTION_OPEN_TELEGRAM_BROWSER = 2028;
    public final static int OPTION_REPLY_GEMINI = 2029;
    public final static int OPTION_TRANSLATE_GEMINI = 2030;
    public final static int OPTION_TRANSCRIBE_GEMINI = 2031;
    public final static int OPTION_EXPLANATION_GEMINI = 2032;
    public final static int OPTION_SUMMARIZE_GEMINI = 2033;
    public final static int OPTION_ADVANCED_SEARCH = 2034;
    public final static int OPTION_SELECT_MESSAGE = 2035;
    public final static int OPTION_REPLY_DIRECTLY = 2036;
    public final static int OPTION_REPLY_WITH_TIMECODE = 2037;
    public final static int OPTION_ADD_TO_NEWS = 2038;
    public final static int OPTION_REMOVE_FROM_NEWS = 2039;
    /** Cherrygram chat options constant id's finish */

    /** ActionBar options start */
    public void checkActionBarOptions(
            int id,
            ChatActivity chatActivity, ActionBarMenuItem headerItem,
            ArrayList<MessageObject> messages,
            SparseArray<MessageObject>[] selectedMessagesIds,
            long mergeDialogId,
            TLRPC.TL_forumTopic forumTopic, TLRPC.Chat currentChat
    ) {
        if (id == OPTION_ADVANCED_SEARCH) {
            createSearchWithIDAlert(chatActivity);
        } else if (id == OPTION_JUMP_TO_BEGINNING) {
            chatActivity.jumpToDate(2);
        } else if (id == OPTION_DELETE_ALL_FROM_SELF) {
            chatActivity.getMessageHelper().createDeleteHistoryAlert(chatActivity, currentChat, forumTopic, mergeDialogId, chatActivity.getResourceProvider());
        } else if (id == OPTION_UPGRADE_GROUP) {
            AlertDialog.Builder builder = new AlertDialog.Builder(chatActivity.getParentActivity());
            builder.setMessage(getString(R.string.ConvertGroupAlert));
            builder.setTitle(getString(R.string.Warning));
            builder.setPositiveButton(getString(R.string.OK), (dialogInterface, i) -> getMessagesController().convertToMegaGroup(chatActivity.getParentActivity(), currentChat.id, chatActivity, chatNew -> {
                if (chatNew != 0) {
                    getMessagesController().toggleChannelInvitesHistory(chatNew, false);
                }
            }));
            builder.setNegativeButton(getString(R.string.Cancel), null);
            chatActivity.showDialog(builder.create());
        } else if (id == OPTION_SELECT_BETWEEN) {
            ArrayList<Integer> ids = new ArrayList<>();
            for (int a = 1; a >= 0; a--) {
                for (int b = 0; b < selectedMessagesIds[a].size(); b++) {
                    ids.add(selectedMessagesIds[a].keyAt(b));
                }
            }

            if (ids.isEmpty()) {
                return;
            }

            Collections.sort(ids);
            Integer begin = ids.get(0);
            Integer end = ids.get(ids.size() - 1);
            for (int i = 0; i < messages.size(); i++) {
                int msgId = messages.get(i).getId();
                if (msgId > begin && msgId < end && !(selectedMessagesIds[0].indexOfKey(msgId) >= 0)) {
                    chatActivity.addToSelectedMessages(messages.get(i), false);
                    chatActivity.updateActionModeTitle();
                    chatActivity.updateVisibleRows();
                }
            }
        } else if (id == OPTION_FOR_ADMINS_REACTIONS) {
            TLRPC.ChatFull info = MessagesStorage.getInstance(currentAccount).loadChatInfo(currentChat.id, ChatObject.isChannel(currentChat), new CountDownLatch(1), false, false);

            if (info == null) return;
            if (ChatObject.isChannelAndNotMegaGroup(currentChat)) {
                chatActivity.presentFragment(new ChatCustomReactionsEditActivity(currentChat.id, info));
            } else {
                Bundle args = new Bundle();
                args.putLong(ChatReactionsEditActivity.KEY_CHAT_ID, currentChat.id);
                ChatReactionsEditActivity reactionsEditActivity = new ChatReactionsEditActivity(args);
                reactionsEditActivity.setInfo(info);
                chatActivity.presentFragment(reactionsEditActivity);
            }
        } else if (id == OPTION_FOR_ADMINS_PERMISSIONS) {
            Bundle args = new Bundle();
            args.putLong("chat_id", currentChat.id);
            args.putInt("type", !(ChatObject.isChannel(currentChat) && !currentChat.megagroup) && !currentChat.gigagroup ? ChatUsersActivity.TYPE_KICKED : ChatUsersActivity.TYPE_BANNED);
            ChatUsersActivity fragment = new ChatUsersActivity(args);
            fragment.setInfo(getMessagesController().getChatFull(currentChat.id));
            chatActivity.presentFragment(fragment);
        } else if (id == OPTION_FOR_ADMINS_ADMINISTRATORS) {
            Bundle args = new Bundle();
            args.putLong("chat_id", currentChat.id);
            args.putInt("type", ChatUsersActivity.TYPE_ADMIN);
            ChatUsersActivity fragment = new ChatUsersActivity(args);
            fragment.setInfo(getMessagesController().getChatFull(currentChat.id));
            chatActivity.presentFragment(fragment);
        } else if (id == OPTION_FOR_ADMINS_MEMBERS) {
            Bundle args = new Bundle();
            args.putLong("chat_id", currentChat.id);
            args.putInt("type", ChatUsersActivity.TYPE_USERS);
            ChatUsersActivity fragment = new ChatUsersActivity(args);
            fragment.setInfo(getMessagesController().getChatFull(currentChat.id));
            chatActivity.presentFragment(fragment);
        } else if (id == OPTION_FOR_ADMINS_STATISTICS) {
            chatActivity.presentFragment(StatisticActivity.create(currentChat, false));
        } else if (id == OPTION_FOR_ADMINS_RECENT_ACTIONS) {
            chatActivity.presentFragment(new ChannelAdminLogActivity(currentChat));
        } else if (id == OPTION_GO_TO_SAVED) {
            chatActivity.presentFragment(ChatActivity.of(ChatsHelper2.INSTANCE.getCustomChatID()));
        } else if (id == OPTION_ASK_PASSCODE) {
            CGBiometricPrompt.prompt(chatActivity.getParentActivity(), () -> {
                List<String> arr = chatActivity.getChatsPasswordHelper().getArrayList(chatActivity.getChatsPasswordHelper().getPasscodeArray());
                String dialogIdStr = String.valueOf(chatActivity.getDialogId());

                if (
                        (DialogObject.isUserDialog(chatActivity.getDialogId()) || DialogObject.isChatDialog(chatActivity.getDialogId()))
                                && !arr.contains(dialogIdStr)
                ) {
                    arr.add(dialogIdStr);
                    headerItem.hideSubItem(OPTION_ASK_PASSCODE);

                    CherrygramLogger.d(() -> "new locked chats array: " + arr);

                    chatActivity.getChatsPasswordHelper().saveArrayList(new ArrayList<>(arr), chatActivity.getChatsPasswordHelper().getPasscodeArray());
                }
            });
        } else if (id == OPTION_DO_NOT_ASK_PASSCODE) {
            CGBiometricPrompt.prompt(chatActivity.getParentActivity(), () -> {
                List<String> arr = chatActivity.getChatsPasswordHelper().getArrayList(chatActivity.getChatsPasswordHelper().getPasscodeArray());
                if (DialogObject.isUserDialog(chatActivity.getDialogId()) || DialogObject.isChatDialog(chatActivity.getDialogId())) {
                    if (arr.remove(String.valueOf(chatActivity.getDialogId()))) {
                        headerItem.hideSubItem(OPTION_DO_NOT_ASK_PASSCODE);

                        CherrygramLogger.d(() -> "new locked chats array: " + arr);

                        chatActivity.getChatsPasswordHelper().saveArrayList(new ArrayList<>(arr), chatActivity.getChatsPasswordHelper().getPasscodeArray());
                    }
                }
            });
        } else if (id == OPTION_ADD_TO_NEWS) {
            chatActivity.cgAddChannelToNews();
        } else if (id == OPTION_REMOVE_FROM_NEWS) {
            chatActivity.cgRemoveChannelFromNews();
        } else if (id == OPTION_OPEN_TELEGRAM_BROWSER) {
            Browser.openInTelegramBrowser(chatActivity.getContext(), SearchEngine.getCurrent().getSearchURL(""), null);
        }
    }
    /** ActionBar options finish */

    /** Message menu options start */
    public void checkProcessSelectedOption(
            int option,
            ChatActivity chatActivity,
            MessageObject selectedObject, MessageObject.GroupedMessages selectedObjectGroup,
            long threadMessageId,
            TLRPC.Chat currentChat
    ) {
        switch (option) {
            case OPTION_FORWARD_WO_AUTHOR: {
                if (getMessagesController().isFrozen()) {
                    AccountFrozenAlert.show(currentAccount);
                    return;
                }
                CGFeatureHooks.INSTANCE.switchNoAuthor(true);
                CGFeatureHooks.INSTANCE.switchNoCaptions(false);
                chatActivity.forwardingMessage = selectedObject;
                chatActivity.forwardingMessageGroup = selectedObjectGroup;
                Bundle args = new Bundle();
                args.putBoolean("onlySelect", true);
                args.putInt("dialogsType", DialogsActivity.DIALOGS_TYPE_FORWARD);
                args.putInt("messagesCount", 1);
                args.putInt("hasPoll", chatActivity.forwardingMessage.isPoll() ? (chatActivity.forwardingMessage.isPublicPoll() ? 2 : 1) : 0);
                args.putBoolean("hasInvoice", chatActivity.forwardingMessage.isInvoice());
                args.putBoolean("canSelectTopics", true);
                DialogsActivity fragment = new DialogsActivity(args);
                fragment.setDelegate(chatActivity);
                chatActivity.presentFragment(fragment);
                break;
            }
            case OPTION_FORWARD_WO_CAPTION: {
                if (getMessagesController().isFrozen()) {
                    AccountFrozenAlert.show(currentAccount);
                    return;
                }
                CGFeatureHooks.INSTANCE.switchNoAuthor(true);
                CGFeatureHooks.INSTANCE.switchNoCaptions(true);
                chatActivity.forwardingMessage = selectedObject;
                chatActivity.forwardingMessageGroup = selectedObjectGroup;
                Bundle args = new Bundle();
                args.putBoolean("onlySelect", true);
                args.putInt("dialogsType", DialogsActivity.DIALOGS_TYPE_FORWARD);
                args.putInt("messagesCount", 1);
                args.putInt("hasPoll", chatActivity.forwardingMessage.isPoll() ? (chatActivity.forwardingMessage.isPublicPoll() ? 2 : 1) : 0);
                args.putBoolean("hasInvoice", chatActivity.forwardingMessage.isInvoice());
                args.putBoolean("canSelectTopics", true);
                DialogsActivity fragment = new DialogsActivity(args);
                fragment.setDelegate(chatActivity);
                chatActivity.presentFragment(fragment);
                break;
            }
            case OPTION_COPY_PHOTO: {
                chatActivity.getChatsHelper().addMessageToClipboard(selectedObject, () -> BulletinFactory.global()
                        .createSuccessBulletin(getString(R.string.CG_PhotoCopied), chatActivity.getResourceProvider())
                        .setDuration(Bulletin.DURATION_SHORT)
                        .show());
                break;
            }
            case OPTION_COPY_PHOTO_AS_STICKER: {
                StickersManager.INSTANCE.addMessageToClipboardAsSticker(selectedObject, () -> BulletinFactory.global()
                        .createSuccessBulletin(getString(R.string.CG_PhotoCopied), chatActivity.getResourceProvider())
                        .setDuration(Bulletin.DURATION_SHORT)
                        .show());
                break;
            }
            case OPTION_CLEAR_FROM_CACHE: {
                if ((Build.VERSION.SDK_INT <= Build.VERSION_CODES.P || BuildVars.NO_SCOPED_STORAGE) && chatActivity.getParentActivity().checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                    chatActivity.getParentActivity().requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 4);
                    return;
                }
                final MessageObject clearedObject = selectedObject;
                final ArrayList<TLObject> attaches = getCacheAttaches(clearedObject);
                final ArrayList<String> names = new ArrayList<>();
                final ArrayList<File> files = new ArrayList<>();
                for (TLObject attach : attaches) {
                    final String name = FileLoader.getAttachFileName(attach);
                    if (!TextUtils.isEmpty(name)) {
                        names.add(name);
                    }
                    for (int i = 0; i < 2; i++) {
                        final File file = getFileLoader().getPathToAttach(attach, i == 1);
                        if (file != null && !file.toString().isEmpty() && !files.contains(file)) {
                            files.add(file);
                        }
                    }
                }
                getFileLoader().cancelLoadFiles(names);
                clearedObject.loadingCancelled = true;
                getFileLoader().deleteFiles(files, 2);
                getFileLoader().getFileLoaderQueue().postRunnable(() -> AndroidUtilities.runOnUIThread(() -> {
                    clearedObject.checkMediaExistance();
                    if (chatActivity.chatAdapter != null) {
                        chatActivity.chatAdapter.updateRowWithMessageObject(clearedObject, false, false);
                    }
                    chatActivity.createUndoView();
                    if (chatActivity.getUndoView() == null) {
                        return;
                    }
                    chatActivity.getUndoView().setInfoText(LocaleController.formatString(R.string.CG_ClearedFromCache));
                    chatActivity.getUndoView().showWithAction(0, UndoView.ACTION_CACHE_WAS_CLEARED, null, null);
                }));
                break;
            }
            case OPTION_REPLY_GEMINI: {
                if (selectedObject == null || selectedObject.messageOwner == null || selectedObject.messageOwner.message == null) {
                    return;
                }

                chatActivity.showFieldPanelForReply(selectedObject);

                GeminiResultsBottomSheet.setMessageObject(selectedObject);
                GeminiResultsBottomSheet.setCurrentChat(currentChat);
                processGeminiWithText(chatActivity, selectedObject, null, false, false);
                break;
            }
            case OPTION_TRANSLATE_GEMINI: {
                if (selectedObject == null || selectedObject.messageOwner == null || selectedObject.messageOwner.message == null) {
                    return;
                }

                GeminiResultsBottomSheet.setMessageObject(selectedObject);
                GeminiResultsBottomSheet.setCurrentChat(currentChat);
                processGeminiWithText(chatActivity, selectedObject, null, true, false);

                break;
            }
            case OPTION_SUMMARIZE_GEMINI: {
                if (selectedObject == null || selectedObject.messageOwner == null || selectedObject.messageOwner.message == null) {
                    return;
                }

                GeminiResultsBottomSheet.setMessageObject(selectedObject);
                GeminiResultsBottomSheet.setCurrentChat(currentChat);
                processGeminiWithText(chatActivity, selectedObject, null, false, true);

                break;
            }
            case OPTION_TRANSCRIBE_GEMINI: {
                if (selectedObject == null || selectedObject.messageOwner == null) {
                    return;
                }

                GeminiResultsBottomSheet.setMessageObject(selectedObject);
                GeminiResultsBottomSheet.setCurrentChat(currentChat);
                GeminiSDKImplementation.injectGeminiForMedia(
                        chatActivity,
                        chatActivity,
                        selectedObject,
                        false,
                        true,
                        false
                );

                break;
            }
            case OPTION_EXPLANATION_GEMINI: {
                if (selectedObject == null || selectedObject.messageOwner == null) {
                    return;
                }

                GeminiResultsBottomSheet.setMessageObject(selectedObject);
                GeminiResultsBottomSheet.setCurrentChat(currentChat);
                GeminiSDKImplementation.injectGeminiForMedia(
                        chatActivity,
                        chatActivity,
                        selectedObject,
                        false,
                        false,
                        false
                );

                break;
            }
            case OPTION_IMPORT_SETTINGS: {
                File locFile = null;
                if (!TextUtils.isEmpty(selectedObject.messageOwner.attachPath)) {
                    File f = new File(selectedObject.messageOwner.attachPath);
                    if (f.exists()) {
                        locFile = f;
                    }
                }
                if (locFile == null) {
                    File f = getFileLoader().getPathToMessage(selectedObject.messageOwner);
                    if (f.exists()) {
                        locFile = f;
                    }
                }
                if (locFile != null) {
                    BackupHelper.INSTANCE.importSettings(locFile, chatActivity.getContext());
                }
                break;
            }
            case OPTION_OPEN_IN: {
                if (selectedObject != null) {
                    try {
                        AndroidUtilities.openForView(selectedObject, chatActivity.getParentActivity(), chatActivity.getResourceProvider(), false);
                    } catch (Exception e) {
                        CherrygramLogger.e(e);
                        chatActivity.alertUserOpenError(selectedObject);
                    }
                }
                break;
            }
            case OPTION_DETAILS: {
                if (selectedObject == null) return;
                JsonBottomSheet.showAlert(chatActivity.getContext(), chatActivity.getResourceProvider(), chatActivity, selectedObject, currentChat);
                break;
            }
            case OPTION_GET_CUSTOM_REACTIONS: {
                ArrayList<ReactionsLayoutInBubble.VisibleReaction> visibleCustomReactions = new ArrayList<>(selectedObject.getCustomReactions());
                ArrayList<TLRPC.InputStickerSet> customEmojiStickerSets = new ArrayList<>();

                if (selectedObject != null && selectedObject.messageOwner != null && selectedObject.messageOwner.reactions != null) {
                    for (int i = 0; i < visibleCustomReactions.size(); i++) {
                        customEmojiStickerSets.clear();

                        ArrayList<TLRPC.InputStickerSet> stickerSets = new ArrayList<>();
                        HashSet<Long> setIds = new HashSet<>();

                        for (int j = 0; j < visibleCustomReactions.size(); j++) {
                            TLRPC.InputStickerSet stickerSet = MessageObject.getInputStickerSet(AnimatedEmojiDrawable.findDocument(currentAccount, visibleCustomReactions.get(j).documentId));
                            if (stickerSet != null && !setIds.contains(stickerSet.id)) {
                                stickerSets.add(stickerSet);
                                setIds.add(stickerSet.id);
                            }
                        }

                        customEmojiStickerSets.addAll(stickerSets);
                        EmojiPacksAlert alert = new EmojiPacksAlert(chatActivity, chatActivity.getParentActivity(), chatActivity.getResourceProvider(), stickerSets) {
                            @Override
                            public void dismiss() {
                                super.dismiss();
                                chatActivity.dimBehindView(false);
                            }
                        };
                        alert.setCalcMandatoryInsets(chatActivity.isKeyboardVisible());
                        alert.setDimBehind(false);
                        chatActivity.closeMenu(false);
                        chatActivity.showDialog(alert);
                    }
                }
                break;
            }
            case OPTION_VIEW_HISTORY: {
                TLRPC.Peer peer = selectedObject.messageOwner.from_id;
                if ((threadMessageId == 0 || chatActivity.isTopic) && !UserObject.isReplyUser(chatActivity.getCurrentUser())) {
                    chatActivity.openSearchWithText("");
                } else {
                    chatActivity.searchItem.openSearch(false);
                }
                if (peer.user_id != 0) {
                    TLRPC.User user = getMessagesController().getUser(peer.user_id);
                    chatActivity.searchUserMessages(user, null);
                } else if (peer.chat_id != 0) {
                    TLRPC.Chat chat = getMessagesController().getChat(peer.chat_id);
                    chatActivity.searchUserMessages(null, chat);
                } else if (peer.channel_id != 0) {
                    TLRPC.Chat chat = getMessagesController().getChat(peer.channel_id);
                    chatActivity.searchUserMessages(null, chat);
                }
                chatActivity.showMessagesSearchListView(true);
                break;
            }
            case OPTION_DOWNLOAD_STICKER: {
                if ((Build.VERSION.SDK_INT <= Build.VERSION_CODES.P || BuildVars.NO_SCOPED_STORAGE) && chatActivity.getParentActivity().checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                    chatActivity.getParentActivity().requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 4);
                    return;
                }
                chatActivity.getChatsHelper().saveStickerToGallery(chatActivity.getParentActivity(), selectedObject.getDocument(), (uri) -> {
                    if (BulletinFactory.canShowBulletin(chatActivity)) {
                        BulletinFactory.of(chatActivity).createDownloadBulletin(BulletinFactory.FileType.STICKER, chatActivity.getResourceProvider()).show();
                    }
                });
                break;
            }
            case OPTION_SAVE_MESSAGE_CHAT: {
                try {
                    long chatID = ChatsHelper2.INSTANCE.getCustomChatID();

                    ArrayList<MessageObject> messages = new ArrayList<>();
                    if (selectedObjectGroup != null) {
                        messages.addAll(selectedObjectGroup.messages);
                    } else {
                        messages.add(selectedObject);
                    }
                    chatActivity.getChatsHelper().forwardMessages(chatActivity, messages, false, true, 0, chatID);
                    chatActivity.createUndoView();
                    if (chatActivity.getUndoView() == null) {
                        return;
                    }
                    if (!BulletinFactory.of(chatActivity).showForwardedBulletinWithTag(chatID, messages.size())) {
                        chatActivity.getUndoView().showWithAction(chatID, UndoView.ACTION_FWD_MESSAGES, messages.size());
                    }
                } catch (Exception ignore) {
                    Toast.makeText(chatActivity.getParentActivity(), getString(R.string.ErrorOccurred), Toast.LENGTH_SHORT).show();
                }
                break;
            }
            case OPTION_TRANSLATE_DOUBLE_TAP: {
                String fromLang = selectedObject.messageOwner.originalLanguage;
                String toLang = TranslateAlert2.getToLanguage();

                boolean noforwards = getMessagesController().isChatNoForwards(currentChat) || selectedObject.messageOwner.noforwards || chatActivity.getDialogId() == UserObject.VERIFY;
                boolean noforwardsOrPaidMedia = noforwards || selectedObject.type == MessageObject.TYPE_PAID_MEDIA;

                ArrayList<TLRPC.MessageEntity> entities = selectedObject != null && selectedObject.messageOwner != null ? selectedObject.messageOwner.entities : null;
                TranslateAlert2.showAlert(
                        chatActivity.getContext(),
                        chatActivity,
                        currentAccount,
                        fromLang,
                        toLang,
                        ChatsHelper.getInstance(currentAccount).getMessageText(selectedObject, selectedObjectGroup),
                        entities,
                        noforwardsOrPaidMedia,
                        null,
                        () -> chatActivity.dimBehindView(false)
                );
                chatActivity.dimBehindView(true);
                break;
            }
            case OPTION_SELECT_MESSAGE: {
                final int messageId = selectedObject.getId();
                final Runnable select = () -> {
                    final View cell = chatActivity.findMessageCell(messageId, true);
                    if (cell != null) {
                        chatActivity.createMenu(cell, false, false, 0, 0, false);
                    }
                };
                if (chatActivity.scrimPopupWindow != null && chatActivity.getMessageMenuHelper().allowNewMessageMenu()) {
                    chatActivity.getMessageMenuHelper().runAfterMenuClosed(select);
                } else {
                    AndroidUtilities.runOnUIThread(select);
                }
                break;
            }
            case OPTION_REPLY_DIRECTLY: {
                MessageObject messageObject = selectedObject;
                if (messageObject.getGroupId() != 0) {
                    MessageObject.GroupedMessages group = selectedObjectGroup != null ? selectedObjectGroup : chatActivity.getGroup(messageObject.getGroupId());
                    if (group != null && group.captionMessage != null) {
                        messageObject = group.captionMessage;
                    }
                }
                final MessageObject replyTo = messageObject;

                final long authorId = CGMessageMenuInjector.INSTANCE.getReplyDirectlyUserId(chatActivity, selectedObject);
                if (authorId == 0) {
                    chatActivity.replyingMessageObject = replyTo;
                    Bundle args = new Bundle();
                    args.putBoolean("onlySelect", true);
                    args.putInt("dialogsType", DialogsActivity.DIALOGS_TYPE_FORWARD);
                    args.putBoolean("quote", true);
                    args.putBoolean("reply_to", true);
                    args.putInt("messagesCount", 1);
                    args.putBoolean("canSelectTopics", true);
                    DialogsActivity fragment = new DialogsActivity(args);
                    fragment.setDelegate(chatActivity);
                    chatActivity.presentFragment(fragment);
                    break;
                }

                Bundle args = new Bundle();
                args.putLong("user_id", authorId);
                if (!getMessagesController().checkCanOpenChat(args, chatActivity)) {
                    break;
                }

                Runnable open = () -> {
                    ChatActivity userChat = new ChatActivity(args);
                    if (chatActivity.presentFragment(userChat)) {
                        userChat.showFieldPanelForReplyQuote(replyTo, null);
                    }
                };

                if (chatActivity.getParentActivity() != null && CherrygramPrivacyConfig.INSTANCE.getAskBiometricsToOpenChat()
                        && chatActivity.getChatsPasswordHelper().shouldRequireBiometrics(authorId, 0, 0)
                ) {
                    CGBiometricPrompt.prompt(chatActivity.getParentActivity(), open);
                } else {
                    open.run();
                }
                break;
            }
            case OPTION_REPLY_WITH_TIMECODE: {
                final int timecode = CGMessageMenuInjector.INSTANCE.getMediaTimecode(selectedObject);
                chatActivity.showFieldPanelForReply(selectedObject);

                final ChatActivityEnterView enterView = chatActivity.getChatActivityEnterView();
                if (timecode < 0 || enterView == null || enterView.getEditField() == null) break;

                final EditTextCaption field = enterView.getEditField();
                final Editable text = field.getText();
                final int start = Math.max(0, field.getSelectionStart());
                final boolean needSpaceBefore = start > 0 && !Character.isWhitespace(text.charAt(start - 1));
                final String insert = (needSpaceBefore ? " " : "") + AndroidUtilities.formatShortDuration(timecode) + " ";
                text.insert(start, insert);
                field.setSelection(start + insert.length());
                enterView.openKeyboard();
                break;
            }
        }

    }
    /** Message menu options finish */

    /** Cherrygram chat functions start */
    public void checkDoubleTapOptions(ChatActivity chatActivity) {
        switch (CherrygramMessagesConfig.INSTANCE.getDoubleTapAction()) {
            case CherrygramMessagesConfig.DOUBLE_TAP_ACTION_TRANSLATE:
                chatActivity.processSelectedOption(OPTION_TRANSLATE_DOUBLE_TAP);
                break;
            case CherrygramMessagesConfig.DOUBLE_TAP_ACTION_TRANSLATE_GEMINI:
                chatActivity.processSelectedOption(OPTION_TRANSLATE_GEMINI);
                break;
            case CherrygramMessagesConfig.DOUBLE_TAP_ACTION_REPLY:
                chatActivity.processSelectedOption(ChatActivity.OPTION_REPLY);
                break;
            case CherrygramMessagesConfig.DOUBLE_TAP_ACTION_SAVE:
                chatActivity.processSelectedOption(OPTION_SAVE_MESSAGE_CHAT);
                break;
            case CherrygramMessagesConfig.DOUBLE_TAP_ACTION_EDIT:
                chatActivity.processSelectedOption(ChatActivity.OPTION_EDIT);
                break;
        }
    }

    private static ArrayList<TLObject> getCacheAttaches(MessageObject messageObject) {
        final ArrayList<TLObject> attaches = new ArrayList<>();
        if (messageObject == null || messageObject.messageOwner == null) {
            return attaches;
        }
        final TLRPC.Photo photo = MessageObject.getPhoto(messageObject.messageOwner);
        final TLRPC.Document document = MessageObject.getDocument(messageObject.messageOwner);
        if (photo != null) {
            attaches.addAll(photo.sizes);
        } else if (document != null) {
            attaches.add(document);
            attaches.addAll(document.thumbs);
        }
        return attaches;
    }

    public static boolean hasCachedMedia(MessageObject messageObject) {
        if (messageObject == null || messageObject.messageOwner == null) {
            return false;
        }
        final TLRPC.Photo photo = MessageObject.getPhoto(messageObject.messageOwner);
        final TLObject main = photo != null
                ? FileLoader.getClosestPhotoSizeWithSize(photo.sizes, AndroidUtilities.getPhotoSize())
                : MessageObject.getDocument(messageObject.messageOwner);
        if (main == null) {
            return false;
        }
        final FileLoader fileLoader = FileLoader.getInstance(messageObject.currentAccount);
        for (int i = 0; i < 2; i++) {
            final File file = fileLoader.getPathToAttach(main, i == 1);
            if (file == null || file.toString().isEmpty()) {
                continue;
            }
            if (file.exists() || new File(file.getAbsolutePath() + ".enc").exists()) {
                return true;
            }
        }
        return false;
    }
    /** Cherrygram chat functions finish */

    public void processGeminiWithText(ChatActivity chatActivity, MessageObject selectedObject, String geminiResult, boolean translateText, boolean summarize) {
        String textToSummarize = selectedObject != null && selectedObject.messageOwner != null
                && selectedObject.messageOwner.message != null && !TextUtils.isEmpty(selectedObject.messageOwner.message) ? selectedObject.messageOwner.message : geminiResult;

        GeminiSDKImplementation.initGeminiConfig(
                chatActivity,
                chatActivity,
                summarize ? textToSummarize : chatActivity.getChatsHelper().getMessageText(selectedObject, chatActivity.selectedObjectGroup), translateText, summarize,
                null,
                false, false
        );
    }

    private void searchWithID(ChatActivity chatActivity, String inputID) {
        if (TextUtils.isEmpty(inputID) || inputID.length() > 19) {
            showInvalidFormatAlert(chatActivity);
            return;
        }

        long chatID;
        try {
            chatID = Long.parseLong(inputID);
        } catch (NumberFormatException e) {
            showInvalidFormatAlert(chatActivity);
            return;
        }

        TLRPC.User user = getMessagesController().getUser(chatID);
        TLRPC.Chat chat = getMessagesController().getChat(chatID);

        if (chat == null && inputID.startsWith("100") && inputID.length() > 10) {
            try {
                chatID = Long.parseLong(inputID.substring(3));
                chat = getMessagesController().getChat(chatID);
            } catch (NumberFormatException ignored) {}
        }

        if (user != null) {
            chatActivity.openSearchWithText("");
            if (chatActivity.searchUserButton != null) {
                chatActivity.searchUserButton.callOnClick();
            }
            chatActivity.searchUserMessages(user, null);
        } else if (chat != null) {
            chatActivity.openSearchWithText("");
            if (chatActivity.searchUserButton != null) {
                chatActivity.searchUserButton.callOnClick();
            }
            chatActivity.searchUserMessages(null, chat);
        } else {
            AlertDialog.Builder builder = new AlertDialog.Builder(chatActivity.getContext());
            builder.setTitle(getString(R.string.AvatarPreviewSearchMessages));
            builder.setMessage(LocaleController.formatString(R.string.NoResultFoundFor, chatID));
            builder.setPositiveButton(getString(R.string.Close), null);
            builder.show();
        }
    }

    private void showInvalidFormatAlert(ChatActivity chatActivity) {
        AlertDialog.Builder builder = new AlertDialog.Builder(chatActivity.getContext());
        builder.setTitle(getString(R.string.AvatarPreviewSearchMessages));
        builder.setMessage(LocaleController.getString(R.string.InvalidFormatError));
        builder.setPositiveButton(getString(R.string.Close), null);
        builder.show();
    }

    private void createSearchWithIDAlert(ChatActivity chatActivity) {
        if (chatActivity == null || chatActivity.getContext() == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(chatActivity.getContext());
        builder.setTitle(getString(R.string.AvatarPreviewSearchMessages));

        final EditTextBoldCursor editText = new EditTextBoldCursor(chatActivity.getContext());
        editText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        editText.setHintTextColor(chatActivity.getThemedColor(Theme.key_windowBackgroundWhiteHintText));
        editText.setTextColor(chatActivity.getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
        editText.setBackground(Theme.createEditTextDrawable(chatActivity.getContext(), true));
        editText.setPadding(0, 0, 0, 0);
        editText.setSingleLine(true);
        editText.setInputType(InputType.TYPE_CLASS_NUMBER);
        editText.setImeOptions(EditorInfo.IME_ACTION_DONE);
        editText.setFilters(new InputFilter[] { new InputFilter.LengthFilter(19) });
        editText.setHint("ID");
        editText.setCursorColor(chatActivity.getThemedColor(Theme.key_windowBackgroundWhiteBlueHeader));
        editText.setCursorSize(AndroidUtilities.dp(20));
        editText.setCursorWidth(1.5f);
        editText.setFocusable(true);
        editText.requestFocus();
        builder.setView(editText);

        builder.setNeutralButton(getString(R.string.Paste), (dialogInterface, i) -> {
            AndroidUtilities.hideKeyboard(editText);

            ClipboardManager clipboard = ContextCompat.getSystemService(chatActivity.getContext(), ClipboardManager.class);
            if (clipboard == null) return;

            ClipData clipData = clipboard.getPrimaryClip();
            if (clipData == null) return;

            ClipData.Item item = clipData.getItemAt(0);
            String text = TextFieldAlert.INSTANCE.removeNonNumericChars(
                    item.getText().toString(), false
            );
            if (!TextUtils.isEmpty(text)) {
                editText.setText(text);
                searchWithID(chatActivity, text);
            }
        });

        builder.setPositiveButton(getString(R.string.Search), (dialogInterface, i) -> {
            AndroidUtilities.hideKeyboard(editText);

            Editable editable = editText.getText();
            if (!TextUtils.isEmpty(editable)) {
                searchWithID(
                        chatActivity,
                        TextFieldAlert.INSTANCE.removeNonNumericChars(editable.toString(), false)
                );
            }
        });

        builder.setNegativeButton(getString(R.string.Cancel), (dialog, which) -> AndroidUtilities.hideKeyboard(editText));

        builder.show().setOnShowListener(dialog -> {
            editText.requestFocus();
            AndroidUtilities.showKeyboard(editText);
        });

        ViewGroup.MarginLayoutParams layoutParams = (ViewGroup.MarginLayoutParams) editText.getLayoutParams();
        if (layoutParams != null) {
            if (layoutParams instanceof FrameLayout.LayoutParams) {
                ((FrameLayout.LayoutParams) layoutParams).gravity = Gravity.CENTER_HORIZONTAL;
            }
            layoutParams.rightMargin = layoutParams.leftMargin = AndroidUtilities.dp(24);
            layoutParams.height = AndroidUtilities.dp(36);
            layoutParams.bottomMargin = AndroidUtilities.dp(15);
            editText.setLayoutParams(layoutParams);
        }
        editText.setSelection(0, editText.getText().length());
    }

    public static class KeyboardHiderOnFastScroll {
        public static void attachTo(@NonNull RecyclerView recyclerView, @NonNull View contentView, ChatActivityEnterView chatActivityEnterView) {
            if (recyclerView == null || contentView == null || chatActivityEnterView == null) return;
            final int VELOCITY_THRESHOLD = dp(CherrygramChatsConfig.INSTANCE.getHideKeyboardOnScrollIntensity() * 1000); // px/second
            final int invertedSensitivity = dp(10000) /*max*/ - VELOCITY_THRESHOLD + 1;

            recyclerView.addOnItemTouchListener(new RecyclerView.OnItemTouchListener() {
                private VelocityTracker velocityTracker = null;

                @Override
                public boolean onInterceptTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {
                    switch (e.getActionMasked()) {
                        case MotionEvent.ACTION_DOWN:
                            if (velocityTracker == null) {
                                velocityTracker = VelocityTracker.obtain();
                            } else {
                                velocityTracker.clear();
                            }
                            velocityTracker.addMovement(e);
                            break;

                        case MotionEvent.ACTION_MOVE:
                            if (velocityTracker != null) {
                                velocityTracker.addMovement(e);
                            }
                            break;

                        case MotionEvent.ACTION_UP:
                            if (velocityTracker != null) {
                                velocityTracker.addMovement(e);
                                velocityTracker.computeCurrentVelocity(1000);
                                float velocityY = velocityTracker.getYVelocity();

                                if (Math.abs(velocityY) > invertedSensitivity && CherrygramChatsConfig.INSTANCE.getHideKeyboardOnScrollIntensity() > 0) {
                                    chatActivityEnterView.hidePopup(true);
                                    AndroidUtilities.hideKeyboard(contentView);
                                }

                                velocityTracker.recycle();
                                velocityTracker = null;
                            }
                            break;

                        case MotionEvent.ACTION_CANCEL:
                            if (velocityTracker != null) {
                                velocityTracker.recycle();
                                velocityTracker = null;
                            }
                            break;
                    }

                    return false;
                }

                @Override
                public void onTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {}

                @Override
                public void onRequestDisallowInterceptTouchEvent(boolean disallowIntercept) {}
            });
        }
    }

    public void forwardWithPasscode(
            DialogsActivity fragment,
            ChatActivity chatActivityOrg,
            ChatActivity chatActivityNew,
            ChatActivity.ReplyQuote replyingQuote,
            ChatActivityEnterView chatActivityEnterView,
            ArrayList<MessageObject> fmessages,
            MessageObject replyingMessageObject,
            MessageObject replyingTopMessage,
            MessageObject threadMessageObject,
            MessageObject.GroupedMessages replyingQuoteGroup
    ) {
        if (chatActivityOrg.presentFragment(chatActivityNew, true)) {
            if (fragment.isQuote && replyingMessageObject != null) {
                if (chatActivityEnterView != null && chatActivityNew.getChatActivityEnterView() != null) {
                    chatActivityNew.getChatActivityEnterView().setFieldText(
                            chatActivityEnterView.getFieldText()
                    );
                }
                if (replyingQuoteGroup != null) {
                    chatActivityNew.replyingQuoteGroup = replyingQuoteGroup;
                } else if (replyingMessageObject != null) {
                    chatActivityNew.replyingQuoteGroup = chatActivityOrg.getGroup(replyingMessageObject.getGroupId());
                }
                if (replyingTopMessage != null) {
                    chatActivityNew.replyingTopMessage = replyingTopMessage;
                } else if (threadMessageObject != null) {
                    chatActivityNew.replyingTopMessage = threadMessageObject;
                }
                chatActivityNew.onHideFieldPanelRunnable = () -> {
                    if (chatActivityEnterView != null) {
                        chatActivityEnterView.hideTopView(true);
                    }
                };
                chatActivityNew.showFieldPanelForReplyQuote(replyingMessageObject, replyingQuote);
            } else {
                chatActivityNew.showFieldPanelForForward(true, fmessages);
            }
            if (chatActivityNew.getDialogId() == chatActivityOrg.getDialogId() && !AndroidUtilities.isTablet()) {
                chatActivityOrg.removeSelfFromStack();
            }
        } else {
            fragment.finishFragment();
        }
    }

    public void openDiscussion(ChatActivity chatActivity) {
        if (!chatActivity.showDiscussInsteadOfMute()) {
            return;
        }
        Bundle args = new Bundle();
        args.putLong("chat_id", chatActivity.chatInfo.linked_chat_id);
        if (!getMessagesController().checkCanOpenChat(args, chatActivity)) {
            return;
        }
        chatActivity.presentFragment(new ChatActivity(args));
    }

    public static int canSelectCount() {
        return switch (SharedConfig.getDevicePerformanceClass()) {
            case SharedConfig.PERFORMANCE_CLASS_HIGH -> 500;
            case SharedConfig.PERFORMANCE_CLASS_AVERAGE -> 300;
            default -> 100; // PERFORMANCE_CLASS_LOW
        };
    }

    public boolean isDeleteChatButtonUnavailable(long dialogID) {
        long loggedInUserId = getUserConfig().clientUserId;
        boolean isPrivilegedUser = loggedInUserId == Constants.Cherrygram_Owner || loggedInUserId == Constants.Alina;
        boolean isTargetProtected = dialogID == Constants.Cherrygram_Owner || dialogID == Constants.Alina;

        return isPrivilegedUser && isTargetProtected;
    }


    public static void updateSearchFilterButton(ImageView button, boolean compact, boolean hasUserButton) {
        if (button == null || !(button.getLayoutParams() instanceof FrameLayout.LayoutParams)) {
            return;
        }
        ((FrameLayout.LayoutParams) button.getLayoutParams()).leftMargin = AndroidUtilities.dp(compact ? 2.66f : hasUserButton ? 96 : 48);
        button.setVisibility(View.VISIBLE);
        button.requestLayout();
    }

}
