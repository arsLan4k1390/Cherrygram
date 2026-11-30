package ru.stuffygram.messenger.profile;

import android.content.Context;
import android.view.View;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.Stars.ProfileGiftsView;

/**
 * Fallback profile gifts view. Reuses Telegram's built-in gifts rendering while omitting
 * Cherrygram's unavailable carousel and custom interaction enhancements.
 */
public class CGProfileGiftsView extends ProfileGiftsView {

    public CGProfileGiftsView(
            Context context,
            int currentAccount,
            long dialogId,
            View avatarContainer,
            ProfileActivity.AvatarImageView avatarImage,
            Theme.ResourcesProvider resourcesProvider
    ) {
        super(context, currentAccount, dialogId, avatarContainer, avatarImage, resourcesProvider);
    }

    public boolean isInCarouselZoneOnScreen(float rawX, float rawY) {
        return false;
    }
}
