/**
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 */

package uz.unnarsx.cherrygram.chats.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.LayoutHelper;

import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;

/** A presentation of the stock, already filtered menu cells, not a second action dispatcher. */
public class MessageMenuCompactView extends LinearLayout {
    private LinearLayout row;

    public MessageMenuCompactView(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setMinimumWidth(dp(200));
    }

    public static boolean allowCompactStyle() {
        return CherrygramMessagesConfig.INSTANCE.getMsgMenuItemsCompactView() && !AndroidUtilities.isAccessibilityScreenReaderEnabled();
    }

    public boolean accepts(int option, ActionBarMenuSubItem cell) {
        return cell.subtextView == null && (option == ChatActivity.OPTION_REPLY || option == ChatActivity.OPTION_COPY ||
                option == ChatActivity.OPTION_FORWARD || option == ChatActivity.OPTION_EDIT || option == ChatActivity.OPTION_DELETE || option == ChatActivity.OPTION_COPY_LINK);
    }

    public void addAction(ActionBarMenuSubItem cell, CharSequence title) {
        if (row == null || row.getChildCount() == 4) {
            row = new LinearLayout(getContext());
            row.setGravity(Gravity.CENTER);
            addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
        }
        cell.setMinimumWidth(dp(48));
        cell.setPadding(0, 0, 0, 0);
        cell.setItemHeight(48);
        cell.setContentDescription(title);
        if (Build.VERSION.SDK_INT >= 26) cell.setTooltipText(title);
        cell.getTextView().setVisibility(View.GONE);
        cell.getImageView().setLayoutParams(LayoutHelper.createFrame(24, 40, Gravity.CENTER));
        row.addView(cell, LayoutHelper.createLinear(0, 48, 1f));
    }
}
