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

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import org.telegram.messenger.DocumentObject;
import org.telegram.messenger.Emoji;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.R;
import org.telegram.messenger.SvgHelper;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import uz.unnarsx.cherrygram.chats.ui.MessageMenuGlassDrawable;
import uz.unnarsx.cherrygram.chats.ui.MessageMenuGlassLayout;
import uz.unnarsx.cherrygram.chats.ui.MessageMenuHelper;

public final class MessageMenuDemoViews {

    private MessageMenuDemoViews() {
    }

    public static final String[] DEMO_REACTIONS = {"❤", "👍", "🔥", "🥰", "👏", "😁"};

    public static final class Menu {
        public final MessageMenuGlassLayout view;
        public final List<ActionBarMenuSubItem> cells = new ArrayList<>();
        public final Map<String, ActionBarMenuSubItem> cellsByKey = new HashMap<>();
        public final List<View> compactIcons = new ArrayList<>();
        public View compactRow;
        public final Rect padding = new Rect();

        Menu(MessageMenuGlassLayout view) {
            this.view = view;
        }
    }

    public static Menu createMenu(
            Context context,
            int currentAccount,
            List<MessageMenuItemsModel.DemoItem> items,
            List<MessageMenuItemsModel.CompactIcon> compactIcons,
            Theme.ResourcesProvider resourcesProvider,
            View.OnClickListener onItemClick
    ) {
        final ActionBarPopupWindow.ActionBarPopupWindowLayout popup =
                new ActionBarPopupWindow.ActionBarPopupWindowLayout(context, R.drawable.popup_fixed_alert4, resourcesProvider, 0);
        popup.setMinimumWidth(dp(200));

        final Menu menu;
        final ArrayList<ActionBarMenuSubItem> cells = new ArrayList<>();
        for (int a = 0, N = items.size(); a < N; a++) {
            final MessageMenuItemsModel.DemoItem item = items.get(a);
            final ActionBarMenuSubItem cell = new CollapsibleSubItem(context, a == 0, a == N - 1, resourcesProvider);
            cell.setMinimumWidth(dp(200));
            cell.setTextAndIcon(item.title, item.iconRes);
            cell.setTag(item);
            if (item.red) {
                final int red = Theme.getColor(Theme.key_text_RedRegular, resourcesProvider);
                cell.setTextColor(red);
                cell.setIconColor(red);
                cell.setSelectorColorKey(Theme.key_text_RedRegular, .12f);
            }
            if (onItemClick != null) {
                cell.setOnClickListener(onItemClick);
            } else {
                cell.setClickable(false);
                cell.setBackground(null);
            }
            popup.addView(cell);
            cells.add(cell);
        }

        View compactRow = null;
        final ArrayList<View> compactViews = new ArrayList<>();
        if (compactIcons != null && !compactIcons.isEmpty()) {
            if (!items.isEmpty()) {
                popup.addView(MessageMenuHelper.getInstance(currentAccount).createGap(context, resourcesProvider), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 8));
            }
            final LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER);
            for (MessageMenuItemsModel.CompactIcon icon : compactIcons) {
                final View v = createCompactIcon(context, icon, resourcesProvider, onItemClick);
                row.addView(v);
                compactViews.add(v);
            }
            popup.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            compactRow = row;
        }

        final Rect popupPadding = new Rect(popup.getPadding());
        final MessageMenuGlassLayout glass = new MessageMenuGlassLayout(context, popup, true, resourcesProvider);
        glass.setPadding(popupPadding.left, popupPadding.top, popupPadding.right, popupPadding.bottom);
        menu = new Menu(glass);
        menu.padding.set(popupPadding);
        menu.cells.addAll(cells);
        for (ActionBarMenuSubItem cell : cells) {
            final MessageMenuItemsModel.DemoItem item = (MessageMenuItemsModel.DemoItem) cell.getTag();
            if (item.key != null) menu.cellsByKey.put(item.key, cell);
        }
        menu.compactRow = compactRow;
        menu.compactIcons.addAll(compactViews);
        return menu;
    }

    private static View createCompactIcon(Context context, MessageMenuItemsModel.CompactIcon icon, Theme.ResourcesProvider resourcesProvider, View.OnClickListener onClick) {
        final FrameLayout container = new FrameLayout(context);
        final ImageView imageView = new ImageView(context);
        imageView.setPadding(dp(8), dp(8), dp(8), dp(8));
        imageView.setScaleType(ImageView.ScaleType.CENTER);
        final android.graphics.drawable.Drawable d = ContextCompat.getDrawable(context, icon.iconRes);
        if (d != null) imageView.setImageDrawable(d.mutate());
        final int iconColor = Theme.getColor(Theme.key_actionBarDefaultSubmenuItemIcon, resourcesProvider);
        imageView.setColorFilter(new PorterDuffColorFilter(iconColor, PorterDuff.Mode.SRC_IN));
        imageView.setBackground(Theme.createSelectorDrawable(Theme.multAlpha(Theme.getColor(Theme.key_actionBarDefaultSubmenuItem, resourcesProvider), 0.1f), Theme.RIPPLE_MASK_CIRCLE_20DP));
        container.addView(imageView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));
        if (icon.withDot) {
            final View dot = new View(context);
            dot.setBackground(Theme.createRoundRectDrawable(dp(2), iconColor));
            container.addView(dot, LayoutHelper.createFrame(4, 4, Gravity.BOTTOM | Gravity.END, 0, 0, 4, 4));
        }
        if (onClick != null) {
            imageView.setOnClickListener(onClick);
        } else {
            imageView.setClickable(false);
        }
        final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(6), dp(6), dp(6), dp(6));
        container.setLayoutParams(lp);
        return container;
    }

    @SuppressLint("ViewConstructor")
    public static class CollapsibleSubItem extends ActionBarMenuSubItem {
        private float visibleFraction = 1f;
        private ValueAnimator animator;

        public CollapsibleSubItem(Context context, boolean top, boolean bottom, Theme.ResourcesProvider resourcesProvider) {
            super(context, top, bottom, resourcesProvider);
        }

        private void setVisibleFraction(float fraction) {
            visibleFraction = fraction;
            setAlpha(fraction * fraction);
            requestLayout();
        }

        public void animateVisible(boolean visible, Runnable onEnd) {
            if (animator != null) animator.cancel();
            if (visible && getVisibility() != VISIBLE) {
                setVisibleFraction(0f);
                setVisibility(VISIBLE);
            }
            animator = ValueAnimator.ofFloat(visibleFraction, visible ? 1f : 0f);
            animator.setDuration(280);
            animator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
            animator.addUpdateListener(a -> setVisibleFraction((float) a.getAnimatedValue()));
            animator.addListener(new android.animation.AnimatorListenerAdapter() {
                private boolean cancelled;

                @Override
                public void onAnimationCancel(android.animation.Animator animation) {
                    cancelled = true;
                }

                @Override
                public void onAnimationEnd(android.animation.Animator animation) {
                    animator = null;
                    if (cancelled) return;
                    if (!visible) {
                        setVisibility(GONE);
                        setVisibleFraction(1f);
                    }
                    if (onEnd != null) onEnd.run();
                }
            });
            animator.start();
        }

        public void setVisibleNow(boolean visible) {
            if (animator != null) animator.cancel();
            setVisibleFraction(1f);
            setVisibility(visible ? VISIBLE : GONE);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            if (visibleFraction < 1f) {
                int width = getMeasuredWidth();
                if (MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.EXACTLY) {
                    width = Math.round(width * visibleFraction);
                }
                setMeasuredDimension(width, Math.round(getMeasuredHeight() * visibleFraction));
            }
        }
    }

    private static final class HoverDrawable extends ColorDrawable {
        HoverDrawable(int color) {
            super(color);
        }
    }

    public static void setHovered(View cell, boolean hovered, Theme.ResourcesProvider resourcesProvider) {
        if (cell == null) return;
        final boolean isHovered = cell.getForeground() instanceof HoverDrawable;
        if (hovered && !isHovered && cell.getForeground() == null) {
            cell.setForeground(new HoverDrawable(Theme.multAlpha(Theme.getColor(Theme.key_actionBarDefaultSubmenuItem, resourcesProvider), 0.1f)));
        } else if (!hovered && isHovered) {
            cell.setForeground(null);
        }
    }

    public static void flash(View cell, Theme.ResourcesProvider resourcesProvider) {
        if (cell == null) return;
        final int color = Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider);
        final ColorDrawable drawable = new ColorDrawable(Theme.multAlpha(color, 0.18f));
        cell.setForeground(drawable);
        final ValueAnimator animator = ValueAnimator.ofFloat(1f, 0f);
        animator.setStartDelay(450);
        animator.setDuration(750);
        animator.setInterpolator(CubicBezierInterpolator.EASE_OUT);
        animator.addUpdateListener(a -> drawable.setAlpha((int) (255 * (float) a.getAnimatedValue())));
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (cell.getForeground() == drawable) cell.setForeground(null);
            }
        });
        animator.start();
    }

    @SuppressLint("ViewConstructor")
    public static class ReactionsBar extends LinearLayout {
        private final MessageMenuGlassDrawable glass;
        private final RectF rect = new RectF();

        public ReactionsBar(Context context, int currentAccount, Theme.ResourcesProvider resourcesProvider) {
            super(context);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(dp(6), 0, dp(6), 0);
            setWillNotDraw(false);
            glass = new MessageMenuGlassDrawable(MessageMenuGlassDrawable.menuColors(resourcesProvider));
            final Map<String, TLRPC.TL_availableReaction> reactions = MediaDataController.getInstance(currentAccount).getReactionsMap();
            for (String emoji : DEMO_REACTIONS) {
                final TLRPC.TL_availableReaction reaction = reactions != null ? reactions.get(emoji) : null;
                if (reaction != null && reaction.select_animation != null) {
                    final BackupImageView image = new BackupImageView(context);
                    final SvgHelper.SvgDrawable svgThumb = DocumentObject.getSvgThumb(reaction.select_animation, Theme.key_windowBackgroundWhiteGrayIcon, 0.2f);
                    image.getImageReceiver().setImage(ImageLocation.getForDocument(reaction.select_animation), "60_60_firstframe", null, null, svgThumb, 0, "tgs", reaction, 0);
                    final FrameLayout slot = new FrameLayout(context);
                    slot.addView(image, LayoutHelper.createFrame(30, 30, Gravity.CENTER));
                    addView(slot, LayoutHelper.createLinear(40, 44));
                } else {
                    final TextView tv = new TextView(context);
                    tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22);
                    tv.setText(Emoji.replaceEmoji(emoji, tv.getPaint().getFontMetricsInt(), false));
                    tv.setGravity(Gravity.CENTER);
                    tv.setIncludeFontPadding(false);
                    addView(tv, LayoutHelper.createLinear(40, 44));
                }
            }
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            rect.set(0, 0, getWidth(), getHeight());
            glass.draw(canvas, rect, getHeight() / 2f, 1f);
            super.onDraw(canvas);
        }
    }

}