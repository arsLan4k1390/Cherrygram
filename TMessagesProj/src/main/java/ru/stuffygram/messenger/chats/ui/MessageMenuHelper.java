package ru.stuffygram.messenger.chats.ui;

import android.app.Activity;
import android.content.Context;
import android.os.Build;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;

import org.telegram.messenger.BaseController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;

import ru.stuffygram.messenger.core.configs.CherrygramMessagesConfig;

/**
 * Compile-safe fallback for Cherrygram's optional custom message-menu implementation.
 * The stock Telegram menu remains active; custom menu layout, blur and press effects are disabled.
 */
public class MessageMenuHelper extends BaseController {

    public static final long LONG_PRESS_DURATION = 500L;
    private static final MessageMenuHelper[] INSTANCES = new MessageMenuHelper[UserConfig.MAX_ACCOUNT_COUNT];

    private MessageMenuHelper(int account) {
        super(account);
    }

    public static MessageMenuHelper getInstance(int account) {
        MessageMenuHelper instance = INSTANCES[account];
        if (instance == null) {
            synchronized (MessageMenuHelper.class) {
                instance = INSTANCES[account];
                if (instance == null) {
                    instance = new MessageMenuHelper(account);
                    INSTANCES[account] = instance;
                }
            }
        }
        return instance;
    }

    public boolean allowNewMessageMenu() {
        return false;
    }

    public boolean allowNewMessageMenu(MessageObject messageObject) {
        return false;
    }

    public boolean openMenuByLongPress() {
        // The optional iOS-style menu implementation is not present in this checkout,
        // but the stock Telegram menu can still honor its long-press preference.
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                && CherrygramMessagesConfig.INSTANCE.getBlurMessageMenuBackground()
                && CherrygramMessagesConfig.INSTANCE.getMsgMenuOpenByLongPress();
    }

    public long getLongPressDuration() {
        return LONG_PRESS_DURATION;
    }

    public boolean showGap() {
        return false;
    }

    public View createGap(Context context, Theme.ResourcesProvider resourcesProvider) {
        View gap = new View(context);
        gap.setVisibility(View.GONE);
        return gap;
    }

    public void activatePress(View view) {
    }

    public void releasePress(View view) {
    }

    public void setMessagePressed(View view, boolean pressed) {
    }

    public void applyPressScale(Canvas canvas, ChatMessageCell cell) {
    }

    public boolean onChatListTouchEvent(MotionEvent event) {
        return false;
    }

    public boolean takeChatListCancel() {
        return false;
    }

    public void drawCopyInChat(Canvas canvas, View relativeTo) {
    }

    public void runAfterMenuClosed(Runnable action) {
        if (action != null) {
            action.run();
        }
    }

    public long getCloseAnimationDuration() {
        return 0L;
    }

    public void createMenu(Object chatActivity, View messageView, Object scrimPopupContainer,
                           Object reactionsLayout, MessageObject messageObject, Object popupLayout) {
    }

    public void hideMessageView(View originalCell, Object chatActivity, Object chatAdapter,
                                MessageObject messageObject, Activity parentActivity, boolean hide) {
    }

    public void hideMessageView(View originalCell, Object chatActivity, Object chatAdapter,
                                MessageObject messageObject, Activity parentActivity,
                                boolean hide, boolean animated) {
    }

    public static boolean isMenuOnRight(View messageView, MessageObject messageObject) {
        return false;
    }

    public static int getMessageMenuBackgroundColor(Theme.ResourcesProvider resourcesProvider) {
        return Theme.getColor(Theme.key_actionBarDefaultSubmenuBackground, resourcesProvider);
    }

    public static int getMessageMenuGapColor(Theme.ResourcesProvider resourcesProvider) {
        return Theme.getColor(Theme.key_windowBackgroundGrayShadow, resourcesProvider);
    }

    public static class MaxHeightLinearLayout extends LinearLayout {
        private int maxHeight = Integer.MAX_VALUE;
        private int maxWidth = Integer.MAX_VALUE;

        public MaxHeightLinearLayout(Context context) {
            super(context);
        }

        public void setMaxHeight(int maxHeight) {
            this.maxHeight = Math.max(0, maxHeight);
            requestLayout();
        }

        public void setMaxWidth(int maxWidth) {
            this.maxWidth = Math.max(0, maxWidth);
            requestLayout();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            if (MeasureSpec.getSize(widthMeasureSpec) > maxWidth) {
                widthMeasureSpec = MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.AT_MOST);
            }
            if (MeasureSpec.getSize(heightMeasureSpec) > maxHeight) {
                heightMeasureSpec = MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST);
            }
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        }
    }
}
