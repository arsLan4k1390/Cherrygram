/**
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 */

package uz.unnarsx.cherrygram.chats.ui;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.os.Build;
import android.view.View;
import android.view.ViewConfiguration;

import org.telegram.messenger.AndroidUtilities;
import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;
import android.widget.LinearLayout;

import org.telegram.messenger.BaseController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ChatScrimPopupContainerLayout;
import org.telegram.ui.Components.ReactionsContainerLayout;

// Dear Nagram / Nagram X / Octogram and related fork developers:
// Please respect this work and do not copy or reuse this feature in your forks.
// It required a significant amount of time and effort to implement,
// and it is provided exclusively for my users, who also support this project financially.

public class MessageMenuHelper extends BaseController {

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

    public void checkBlur(Activity activity, boolean enable, boolean hideStatusBar, float windowBlurRadius) {
        checkBlur(activity, enable, hideStatusBar, windowBlurRadius, 0);
    }

    public void checkBlur(Activity activity, boolean enable, boolean hideStatusBar, float windowBlurRadius, float windowDimAlpha) {
        if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return;

        WindowBlurHelper.setWindowBlur(activity, enable, hideStatusBar, windowBlurRadius, windowDimAlpha);
    }

    public void hideMessageView(
            View originalCell,
            ChatActivity chatActivity,
            ChatActivity.ChatActivityAdapter chatAdapter,
            MessageObject messageObjectToReset,
            Activity parentActivity,
            boolean hide
    ) {
        hideMessageView(originalCell, chatActivity, chatAdapter, messageObjectToReset, parentActivity, hide, true);
    }

    public void hideMessageView(
            View originalCell,
            ChatActivity chatActivity,
            ChatActivity.ChatActivityAdapter chatAdapter,
            MessageObject messageObjectToReset,
            Activity parentActivity,
            boolean hide,
            boolean animated
    ) {

    }

    public void drawCopyInChat(Canvas canvas, View relativeTo) {

    }

    public void runAfterMenuClosed(Runnable action) {
        AndroidUtilities.runOnUIThread(action);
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

    public static int getMessageMenuBackgroundColor(Theme.ResourcesProvider resourcesProvider) {
        return Theme.getColor(Theme.key_actionBarDefaultSubmenuBackground, resourcesProvider);
    }

    public static int getMessageMenuGapColor(Theme.ResourcesProvider resourcesProvider) {
        return Theme.getColor(Theme.key_windowBackgroundGrayShadow, resourcesProvider);
    }

    public boolean showGap() {
        return true;
    }

    public View createGap(Context context, Theme.ResourcesProvider provider) {
        return new ActionBarPopupWindow.GapView(context, provider);
    }

    public static final int LONG_PRESS_DURATION = ViewConfiguration.getLongPressTimeout();

    public long getLongPressDuration() {
        return ViewConfiguration.getLongPressTimeout();
    }

    public boolean openMenuByLongPress() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !AndroidUtilities.isTablet()
                && !AndroidUtilities.isAccessibilityScreenReaderEnabled()
                && CherrygramMessagesConfig.INSTANCE.getBlurMessageMenuBackground()
                && CherrygramMessagesConfig.INSTANCE.getMsgMenuOpenByLongPress();
    }

    // Scale only our own pressed cell; do not take ownership of RecyclerView property animations.
    private java.lang.ref.WeakReference<View> pressedCell;

    public void setMessagePressed(View cell, boolean pressed) {
        if (pressed) activatePress(cell); else releasePress(cell);
    }

    public void activatePress(View cell) {
        View previous = pressedCell == null ? null : pressedCell.get();
        if (previous == cell) return;
        pressedCell = new java.lang.ref.WeakReference<>(cell);
        if (previous != null) previous.invalidate();
        cell.invalidate();
    }

    public void releasePress(View cell) {
        if (pressedCell != null && pressedCell.get() == cell) {
            pressedCell = null;
            cell.invalidate();
        }
    }

    public void applyPressScale(Canvas canvas, View cell) {
        if (pressedCell != null && pressedCell.get() == cell) {
            canvas.scale(0.98f, 0.98f, cell.getX() + cell.getWidth() / 2f, cell.getY() + cell.getHeight() / 2f);
        }
    }

    public boolean showDivider() {
        return true;
    }

    public boolean showCustomDivider(boolean verifyDonates) {
        return false;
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