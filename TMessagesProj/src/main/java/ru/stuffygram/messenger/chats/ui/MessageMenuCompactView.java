package ru.stuffygram.messenger.chats.ui;

import android.annotation.SuppressLint;
import android.widget.LinearLayout;

import org.telegram.messenger.MessageObject;
import org.telegram.ui.ChatActivity;

/** Compile-safe fallback: the custom compact message-menu row is unavailable. */
@SuppressLint("ViewConstructor")
public class MessageMenuCompactView extends LinearLayout {

    public MessageMenuCompactView(
            ChatActivity chatActivity,
            MessageObject messageObject,
            int optionsSize,
            boolean allowReply,
            boolean allowEdit,
            boolean allowForward,
            boolean allowCopy,
            boolean allowCopyPhoto,
            boolean allowCopyLink,
            boolean allowDelete
    ) {
        super(chatActivity.getContext());
    }

    public static boolean allowCompactStyle() {
        return false;
    }
}
