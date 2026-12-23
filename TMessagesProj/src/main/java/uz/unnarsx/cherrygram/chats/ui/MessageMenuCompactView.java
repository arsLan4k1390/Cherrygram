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

package uz.unnarsx.cherrygram.chats.ui;

import android.annotation.SuppressLint;
import android.widget.LinearLayout;

import org.telegram.messenger.MessageObject;
import org.telegram.ui.ChatActivity;

@SuppressLint("ViewConstructor")
public class MessageMenuCompactView extends LinearLayout {

    public LinearLayout linearLayout;

    public MessageMenuCompactView(
            ChatActivity chatActivity, MessageObject messageObject, int optionsSize,
            boolean allowReply, boolean allowReplyDirectly, boolean allowEdit, boolean allowForward,
            boolean allowCopy, boolean allowCopyPhoto, boolean allowCopyLink,
            boolean allowDelete
    ) {
        super(chatActivity.getContext());
    }

    public static boolean allowCompactStyle() {
        return false;
    }

}