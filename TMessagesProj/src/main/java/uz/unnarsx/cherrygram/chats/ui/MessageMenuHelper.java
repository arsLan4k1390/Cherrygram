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

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.LinearLayout;

import org.telegram.messenger.BaseController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ChatScrimPopupContainerLayout;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.ReactionsContainerLayout;

import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;

// Dear Nagram / Nagram X / Octogram and related fork developers:
// Please respect this work and do not copy or reuse this feature in your forks.
// It required a significant amount of time and effort to implement,
// and it is provided exclusively for my users, who also support this project financially.

public class MessageMenuHelper extends BaseController {

    public static final long LONG_PRESS_DURATION = ViewConfiguration.getLongPressTimeout();

    private static final MessageMenuHelper[] Instance = new MessageMenuHelper[UserConfig.MAX_ACCOUNT_COUNT];

    public MessageMenuHelper(int num) {
        super(num);
    }

    public static MessageMenuHelper getInstance(int num) {
        MessageMenuHelper localInstance = Instance[num];
        if (localInstance == null) {
            synchronized (MessageMenuHelper.class) {
                localInstance = Instance[num];
                if (localInstance == null) {
                    Instance[num] = localInstance = new MessageMenuHelper(num);
                }
            }
        }
        return localInstance;
    }

    public void createMenu(
            ChatActivity chatActivity,
            View view,
            ChatScrimPopupContainerLayout scrimPopupContainerLayout,
            ReactionsContainerLayout reactionsLayout,
            MessageObject messageObject,
            ActionBarPopupWindow.ActionBarPopupWindowLayout popupWindowLayout
    ) {

    }

    public static boolean isMenuOnRight(View messageView, MessageObject messageObject) {
        return messageView instanceof ChatMessageCell && messageObject != null && messageObject.isOutOwner();
    }

    public void hideMessageView(
            View originalCell,
            ChatActivity chatActivity,
            ChatActivity.ChatActivityAdapter chatAdapter,
            Activity parentActivity,
            boolean hide
    ) {
        hideMessageView(originalCell, chatActivity, chatAdapter, parentActivity, hide, true);
    }

    public void hideMessageView(
            View originalCell,
            ChatActivity chatActivity,
            ChatActivity.ChatActivityAdapter chatAdapter,
            Activity parentActivity,
            boolean hide,
            boolean animated
    ) {

    }

    public void drawCopyInChat(Canvas canvas, View relativeTo) {

    }

    public boolean checkMenuTextSelectionTap(MotionEvent ev) {
        return false;
    }

    public void runAfterMenuClosed(Runnable action) {

    }

    public long getCloseAnimationDuration() {
        return 0;
    }

    public static class MaxHeightLinearLayout extends LinearLayout {

        public MaxHeightLinearLayout(Context context) {
            super(context);
        }

        public void setMaxHeight(int maxHeight) {
            requestLayout();
        }

        public void setMaxWidth(int maxWidth) {
            requestLayout();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        }
    }

    public static int getMessageMenuGapColor(Theme.ResourcesProvider resourcesProvider) {
        return Theme.getColor(Theme.key_windowBackgroundGrayShadow, resourcesProvider);
    }

    public boolean showGap() {
        return !Theme.getActiveTheme().isMonet();
    }

    public ActionBarPopupWindow.GapView createGap(Context context, Theme.ResourcesProvider resourcesProvider) {
        if (!showGap()) {
            ActionBarPopupWindow.GapView gap = new ActionBarPopupWindow.GapView(context, Color.TRANSPARENT);
            gap.setVisibility(View.GONE);
            return gap;
        }
        if (allowNewMessageMenu()) {
            return new ActionBarPopupWindow.GapView(context, getMessageMenuGapColor(resourcesProvider));
        }
        return new ActionBarPopupWindow.GapView(context, resourcesProvider);
    }

    public boolean openMenuByLongPress() {
        return false;
    }

    public long getLongPressDuration() {
        return ViewConfiguration.getLongPressTimeout();
    }

    public void setMessagePressed(View child, boolean pressed) {

    }

    public void activatePress(View view) {

    }

    public void releasePress(View view) {

    }

    public void applyPressScale(Canvas canvas, View cell) {

    }

    public boolean onChatListTouchEvent(MotionEvent ev) {
        return false;
    }

    /** Список чата должен один раз получить ACTION_CANCEL: снять нажатие, свайп-ответ, скролл. */
    public boolean takeChatListCancel() {
        return false;
    }

    public static boolean useNativeBlur() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && CherrygramMessagesConfig.INSTANCE.getMsgMenuNativeBlur();
    }

    public boolean allowNewMessageMenu() {
        return false;
    }

    public boolean allowNewMessageMenu(MessageObject messageObject) {
        return false;
    }

    public boolean allowNewMessageMenu(boolean verifyDonates) {
        return false;
    }

}