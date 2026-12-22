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

package uz.unnarsx.cherrygram.preferences.messagemenu;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.content.Context;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RLottieImageView;

@SuppressLint("ViewConstructor")
public class MessageMenuProBannerCell extends FrameLayout {

    public static final int HEIGHT = 78;

    private final RLottieImageView star;

    public MessageMenuProBannerCell(Context context, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        final int accent = Theme.getColor(Theme.key_cgGradient2, resourcesProvider);
        setBackground(Theme.getSelectorDrawable(false));

        final LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        addView(row, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        star = new RLottieImageView(context);
        star.setScaleType(ImageView.ScaleType.CENTER);
        star.setAnimation(R.raw.cg_star_reaction, 36, 36);
        row.addView(star, LayoutHelper.createLinear(36, 36, 0, Gravity.CENTER_VERTICAL, 18, 0, 14, 0));

        final LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        row.addView(texts, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL));

        final TextView title = new TextView(context);
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        title.setTypeface(AndroidUtilities.bold());
        title.setSingleLine();
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourcesProvider));
        title.setText(getString(R.string.CP_MsgMenuPro_Banner));
        texts.addView(title);

        final TextView subtitle = new TextView(context);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        subtitle.setMaxLines(2);
        subtitle.setLineSpacing(dp(1), 1f);
        subtitle.setEllipsize(TextUtils.TruncateAt.END);
        subtitle.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, resourcesProvider));
        subtitle.setText(getString(R.string.CP_MsgMenuPro_BannerDesc));
        texts.addView(subtitle, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

        final TextView action = new TextView(context);
        action.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        action.setTypeface(AndroidUtilities.bold());
        action.setTextColor(0xffffffff);
        action.setSingleLine();
        action.setText(getString(R.string.CP_MsgMenuPro_BannerAction));
        action.setGravity(Gravity.CENTER);
        action.setPadding(dp(14), 0, dp(14), 0);
        action.setBackground(Theme.createRoundRectDrawable(dp(14), accent));
        row.addView(action, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 28, 0, Gravity.CENTER_VERTICAL, 12, 0, 16, 0));
        action.setClickable(false);
        action.setFocusable(false);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        star.playAnimation();
    }

}