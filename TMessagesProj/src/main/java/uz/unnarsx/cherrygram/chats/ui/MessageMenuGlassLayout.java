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
import android.content.Context;
import android.widget.FrameLayout;

import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.Theme;

@SuppressLint("ViewConstructor")
public class MessageMenuGlassLayout extends FrameLayout {

    public MessageMenuGlassLayout(Context context, ActionBarPopupWindow.ActionBarPopupWindowLayout popupLayout, boolean preview, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        addView(popupLayout);
    }

    @Override
    public void setPadding(int left, int top, int right, int bottom) {

    }

}
