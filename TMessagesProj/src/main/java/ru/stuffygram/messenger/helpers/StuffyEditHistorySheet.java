package ru.stuffygram.messenger.helpers;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import ru.stuffygram.messenger.core.helpers.StuffyHistoryStorage;

/**
 * Stuffygram: шторка «История изменений» — прошлые версии сообщения, сохранённые на устройстве,
 * и текущая версия.
 */
public class StuffyEditHistorySheet extends BottomSheet {

    private final MessageObject message;
    private final LinearLayout content;
    @Nullable
    private final Theme.ResourcesProvider resourcesProvider;
    private boolean loaded;

    public StuffyEditHistorySheet(Context context, @Nullable Theme.ResourcesProvider provider, MessageObject messageObject) {
        super(context, false, provider);
        resourcesProvider = provider;
        message = messageObject;

        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(4), AndroidUtilities.dp(16), AndroidUtilities.dp(16));

        ScrollView scrollView = new ScrollView(context);
        scrollView.setVerticalScrollBarEnabled(false);
        scrollView.addView(content, new android.view.ViewGroup.LayoutParams(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        setCustomView(scrollView);
        setTitle(LocaleController.getString(R.string.ST_EditHistory), true);
    }

    private int color(int key) {
        return Theme.getColor(key, resourcesProvider);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (loaded) {
            return;
        }
        loaded = true;

        if (message == null || message.messageOwner == null) {
            return;
        }
        StuffyHistoryStorage.getEdits(message.getDialogId(), message.getId(), edits -> {
            content.removeAllViews();
            if (edits.isEmpty()) {
                addSection(null, LocaleController.getString(R.string.ST_EditHistory_Empty), color(Theme.key_windowBackgroundWhiteGrayText));
            } else {
                int n = 1;
                for (StuffyHistoryStorage.Edit edit : edits) {
                    final String title = LocaleController.formatString("ST_EditVersion", R.string.ST_EditVersion, n)
                            + " · " + LocaleController.formatDateTime(edit.editDate * 1000L, true);
                    addSection(title, edit.text, color(Theme.key_windowBackgroundWhiteBlackText));
                    n++;
                }
            }
            if (message.messageText != null && !TextUtils.isEmpty(message.messageText)) {
                addSection(LocaleController.getString(R.string.ST_EditCurrent), message.messageText.toString(), color(Theme.key_windowBackgroundWhiteBlackText));
            }
        });
    }

    private void addSection(@Nullable String title, String text, int textColor) {
        if (!TextUtils.isEmpty(title)) {
            TextView titleView = new TextView(getContext());
            titleView.setText(title);
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            titleView.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
            titleView.setTextColor(color(Theme.key_windowBackgroundWhiteBlueText));
            titleView.setGravity(Gravity.START);
            titleView.setPadding(0, AndroidUtilities.dp(12), 0, AndroidUtilities.dp(4));
            content.addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }
        TextView textView = new TextView(getContext());
        textView.setText(text == null || text.isEmpty() ? "—" : text);
        textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        textView.setTypeface(Typeface.DEFAULT);
        textView.setTextColor(textColor);
        textView.setLineSpacing(AndroidUtilities.dp(2), 1f);
        textView.setBackground(new ColorDrawable(color(Theme.key_windowBackgroundWhite)));
        textView.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        content.addView(textView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        View divider = new View(getContext());
        divider.setBackgroundColor(color(Theme.key_divider));
        LinearLayout.LayoutParams lp = LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 1);
        lp.topMargin = AndroidUtilities.dp(12);
        content.addView(divider, lp);
    }
}
