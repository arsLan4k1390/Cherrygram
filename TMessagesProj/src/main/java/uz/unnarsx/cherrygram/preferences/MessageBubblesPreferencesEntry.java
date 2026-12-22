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

package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.MessageDrawable;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Cells.SlideIntChooseView;
import org.telegram.ui.Cells.ThemePreviewMessagesCell;
import org.telegram.ui.Components.AnimatedEmojiDrawable;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.Paint.ColorPickerBottomSheet;
import org.telegram.ui.Components.Premium.PremiumGradient;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.ViewPagerFixed;

import java.util.ArrayList;
import java.util.Locale;

import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;
import uz.unnarsx.cherrygram.core.firebase.FirebaseAnalyticsHelper;
import uz.unnarsx.cherrygram.core.helpers.DeeplinkHelper;
import uz.unnarsx.cherrygram.misc.Constants;
import uz.unnarsx.cherrygram.preferences.cells.MessageSizePreviewCell;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

public class MessageBubblesPreferencesEntry extends BaseCGPreferencesEntry {

    private final int strokeRow = 1;
    private final int strokeColorInRow = 2;
    private final int strokeColorOutRow = 3;
    private final int strokeResetRow = 4;

    private final int forwardDateRow = 5;
    private final int pencilIconRow = 6;
    private final int secondsRow = 7;

    private final int replyBackgroundRow = 8;
    private final int replyColorsRow = 9;
    private final int replyEmojiRow = 10;

    private final int largerVoiceRow = 11;
    private final int sizeResetRow = 12;

    private ThemePreviewMessagesCell previewCell;
    private SlideIntChooseView strokeWidthView;
    private ViewPagerFixed.TabsView sizeTabsView;
    private MessageSizePreviewCell sizePreviewCell;
    private SlideIntChooseView mediaSizeView, stickerSizeView, gifsSizeView;
    private int sizePage = MessageSizePreviewCell.PAGE_MEDIA;
    private ValueAnimator tailAnimator;

    @Override
    protected CharSequence getTitle() {
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("message_bubbles_preferences_screen");
        return getString(R.string.CP_MessageBubbles);
    }

    @Override
    protected String getKey() {
        return DeeplinkHelper.DeepLinksRepo.CG_Message_Bubbles;
    }

    @Override
    public boolean onFragmentCreate() {
        getMediaDataController().loadReplyIcons();
        return super.onFragmentCreate();
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (previewCell == null) {
            createPreview();
        }
        items.add(SettingsHelper.asCustomWithBackground(previewCell));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.CP_BubbleTail)));
        items.add(UItem.asSlideView(
                new String[] { "Telegram", "iOS", getString(R.string.None) },
                CherrygramMessagesConfig.INSTANCE.getBubbleTailStyle(),
                style -> {
                    final int fromStyle = CherrygramMessagesConfig.INSTANCE.getBubbleTailStyle();
                    CherrygramMessagesConfig.INSTANCE.setBubbleTailStyle(style);
                    MessageDrawable.cgReloadBubbleSettings();
                    animateTail(fromStyle);
                }
        ).slug("tailStyle"));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.CP_BubbleStroke)));
        items.add(SettingsHelper.asSwitchCG(strokeRow, getString(R.string.CP_BubbleStroke), getString(R.string.CP_BubbleStroke_Desc))
                .setChecked(CherrygramMessagesConfig.INSTANCE.getBubbleStroke())
                .slug("bubbleStroke")
        );
        if (CherrygramMessagesConfig.INSTANCE.getBubbleStroke()) {
            if (strokeWidthView == null) {
                strokeWidthView = new SlideIntChooseView(getContext(), getResourceProvider());
                strokeWidthView.set(
                        CherrygramMessagesConfig.INSTANCE.getBubbleStrokeWidth(),
                        SlideIntChooseView.Options.make(0, 1, 16, width -> String.format(Locale.US, "%.2f dp", width / 4f)),
                        width -> {
                            final boolean wasDefault = isStrokeDefault();
                            CherrygramMessagesConfig.INSTANCE.setBubbleStrokeWidth(width);
                            applyBubbleSettings();
                            if (wasDefault != isStrokeDefault()) {
                                updateRows(true);
                            }
                        }
                );
            }
            items.add(SettingsHelper.asCustomWithBackground(strokeWidthView, 75).slug("strokeWidth"));
            items.add(UItem.asShadow(null));

            items.add(UItem.asButton(strokeColorInRow, getString(R.string.CP_BubbleStrokeColorIn), getStrokeColorValue(false))
                    .slug("strokeColorIn")
            );
            items.add(UItem.asButton(strokeColorOutRow, getString(R.string.CP_BubbleStrokeColorOut), getStrokeColorValue(true))
                    .slug("strokeColorOut")
            );
            if (!isStrokeDefault()) {
                items.add(UItem.asShadow(null));

                items.add(UItem.asButton(strokeResetRow, R.drawable.msg_reset, getString(R.string.ThemeResetToDefaults))
                        .slug("strokeReset")
                );
            }
            items.add(UItem.asShadow(getString(R.string.CP_BubbleStroke_Info)));
        } else {
            items.add(UItem.asShadow(null));
        }

        items.add(UItem.asHeader(getString(R.string.CP_CustomizeMessage)));
        items.add(SettingsHelper.asSwitchCG(forwardDateRow, getString(R.string.CP_ForwardMsgDate))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getMsgForwardDate())
                .slug("showForwardDate")
        );
        items.add(SettingsHelper.asSwitchCG(pencilIconRow, getString(R.string.AP_ShowPencilIcon))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getShowPencilIcon())
                .slug("showPencilIcon")
        );
        items.add(SettingsHelper.asSwitchCG(secondsRow, getString(R.string.CP_ShowSeconds), getString(R.string.CP_ShowSeconds_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getShowSeconds())
                .slug("showSeconds")
        );
        items.add(UItem.asShadow(null));

        items.add(SettingsHelper.asSwitchCG(replyBackgroundRow, getString(R.string.CP_ReplyBackground))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getReplyBackground())
                .slug("replyBackground")
        );
        items.add(SettingsHelper.asSwitchCG(replyColorsRow, getString(R.string.CP_ReplyCustomColors))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getReplyCustomColors())
                .slug("replyColors")
        );
        items.add(SettingsHelper.asSwitchCG(replyEmojiRow, getString(R.string.CP_ReplyBackgroundEmoji))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getReplyBackgroundEmoji())
                .slug("replyEmoji")
        );
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.CP_Messages_Size)));
        if (sizeTabsView == null) {
            sizeTabsView = new ViewPagerFixed.TabsView(getContext(), false, ViewPagerFixed.SELECTOR_TYPE_BUBBLE_STYLE, getResourceProvider());
            sizeTabsView.addTab(MessageSizePreviewCell.PAGE_MEDIA, getString(R.string.SharedMediaTab2));
            sizeTabsView.addTab(MessageSizePreviewCell.PAGE_STICKERS, getString(R.string.AccDescrStickers));
            sizeTabsView.addTab(MessageSizePreviewCell.PAGE_GIFS, getString(R.string.SharedGIFsTab2));
            sizeTabsView.addTab(MessageSizePreviewCell.PAGE_VOICE, getString(R.string.SharedVoiceTab2));
            sizeTabsView.finishAddingTabs();
            sizeTabsView.setDelegate(new ViewPagerFixed.TabsView.TabsViewDelegate() {
                @Override
                public void onPageSelected(int page, boolean forward) {
                    sizePage = page;
                    sizePreviewCell.setPage(page, () -> listView.smoothScrollToPosition(listView.adapter.getItemCount() - 1));
                    updateRows(true);
                }
            });
        }
        items.add(SettingsHelper.asCustomWithBackground(sizeTabsView, 48).slug("bubbleSize"));
        if (sizePreviewCell == null) {
            sizePreviewCell = new MessageSizePreviewCell(getContext(), getParentLayout(), sizePage, getResourceProvider());
            sizePreviewCell.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        }
        items.add(SettingsHelper.asCustomWithBackground(sizePreviewCell));

        switch (sizePage) {
            case MessageSizePreviewCell.PAGE_MEDIA:
                if (mediaSizeView == null) {
                    mediaSizeView = createSizeSlider(
                            CherrygramMessagesConfig.INSTANCE.getSlider_mediaAmplifier(),
                            CherrygramMessagesConfig.INSTANCE::setSlider_mediaAmplifier
                    );
                }
                items.add(SettingsHelper.asCustomWithBackground(mediaSizeView, 75).slug("mediaSize"));
                break;
            case MessageSizePreviewCell.PAGE_STICKERS:
                if (stickerSizeView == null) {
                    stickerSizeView = createSizeSlider(
                            CherrygramMessagesConfig.INSTANCE.getSlider_stickerAmplifier(),
                            CherrygramMessagesConfig.INSTANCE::setSlider_stickerAmplifier
                    );
                }
                items.add(SettingsHelper.asCustomWithBackground(stickerSizeView, 75).slug("stickerSize"));
                break;
            case MessageSizePreviewCell.PAGE_GIFS:
                if (gifsSizeView == null) {
                    gifsSizeView = createSizeSlider(
                            CherrygramMessagesConfig.INSTANCE.getSlider_gifsAmplifier(),
                            CherrygramMessagesConfig.INSTANCE::setSlider_gifsAmplifier
                    );
                }
                items.add(SettingsHelper.asCustomWithBackground(gifsSizeView, 75).slug("gifsSize"));
                break;
            case MessageSizePreviewCell.PAGE_VOICE:
                items.add(SettingsHelper.asSwitchCG(largerVoiceRow, getString(R.string.CP_LargeVoiceMessages), getString(R.string.CP_LargeVoiceMessages_Desc))
                        .setChecked(CherrygramMessagesConfig.INSTANCE.getLargerVoiceMessagesLayout())
                        .slug("largeVoiceMessages")
                );
                break;
        }
        items.add(UItem.asShadow(null));

        if (!isSizeDefault()) {
            items.add(UItem.asButton(sizeResetRow, R.drawable.msg_reset, getString(R.string.ThemeResetToDefaults))
                    .slug("sizeReset")
            );
            items.add(UItem.asShadow(null));
        }
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == strokeRow) {
            CherrygramMessagesConfig.INSTANCE.setBubbleStroke(!CherrygramMessagesConfig.INSTANCE.getBubbleStroke());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getBubbleStroke());
            applyBubbleSettings();
            updateRows(true);
        } else if (item.id == strokeColorInRow || item.id == strokeColorOutRow) {
            final boolean out = item.id == strokeColorOutRow;
            if (getStrokeColor(out) == 0) {
                showStrokeColorPicker(out);
                return;
            }
            ItemOptions.makeOptions(this, view)
                    .setScrimViewBackground(listView.getClipBackground(view))
                    .add(R.drawable.msg_palette, getString(R.string.SelectColor), () -> showStrokeColorPicker(out))
                    .add(R.drawable.msg_reset, getString(R.string.Reset), () -> setStrokeColor(out, 0))
                    .setMinWidth(190)
                    .show();
        } else if (item.id == strokeResetRow) {
            CherrygramMessagesConfig.INSTANCE.setBubbleStrokeWidth(CherrygramMessagesConfig.BUBBLE_STROKE_WIDTH_DEFAULT);
            CherrygramMessagesConfig.INSTANCE.setBubbleStrokeColorIn(0);
            CherrygramMessagesConfig.INSTANCE.setBubbleStrokeColorOut(0);
            applyBubbleSettings();
            strokeWidthView = null;
            updateRows(true);
        } else if (item.id == forwardDateRow) {
            CherrygramAppearanceConfig.INSTANCE.setMsgForwardDate(!CherrygramAppearanceConfig.INSTANCE.getMsgForwardDate());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getMsgForwardDate());
            createPreview();
            updateRows(false);
        } else if (item.id == pencilIconRow) {
            CherrygramAppearanceConfig.INSTANCE.setShowPencilIcon(!CherrygramAppearanceConfig.INSTANCE.getShowPencilIcon());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getShowPencilIcon());
            createPreview();
            updateRows(false);
        } else if (item.id == secondsRow) {
            CherrygramAppearanceConfig.INSTANCE.setShowSeconds(!CherrygramAppearanceConfig.INSTANCE.getShowSeconds());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getShowSeconds());
            LocaleController.getInstance().recreateFormatters();
            createPreview();
            updateRows(false);
        } else if (item.id == replyBackgroundRow) {
            CherrygramAppearanceConfig.INSTANCE.setReplyBackground(!CherrygramAppearanceConfig.INSTANCE.getReplyBackground());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getReplyBackground());
            updatePreview();
        } else if (item.id == replyColorsRow) {
            CherrygramAppearanceConfig.INSTANCE.setReplyCustomColors(!CherrygramAppearanceConfig.INSTANCE.getReplyCustomColors());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getReplyCustomColors());
            updatePreview();
        } else if (item.id == replyEmojiRow) {
            CherrygramAppearanceConfig.INSTANCE.setReplyBackgroundEmoji(!CherrygramAppearanceConfig.INSTANCE.getReplyBackgroundEmoji());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getReplyBackgroundEmoji());
            updatePreview();
        } else if (item.id == largerVoiceRow) {
            CherrygramMessagesConfig.INSTANCE.setLargerVoiceMessagesLayout(!CherrygramMessagesConfig.INSTANCE.getLargerVoiceMessagesLayout());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getLargerVoiceMessagesLayout());
            sizePreviewCell.updateSizes();
            updateRows(true);
        } else if (item.id == sizeResetRow) {
            switch (sizePage) {
                case MessageSizePreviewCell.PAGE_MEDIA -> {
                    CherrygramMessagesConfig.INSTANCE.setSlider_mediaAmplifier(CherrygramMessagesConfig.MESSAGE_SIZE_DEFAULT);
                    mediaSizeView = null;
                }
                case MessageSizePreviewCell.PAGE_STICKERS -> {
                    CherrygramMessagesConfig.INSTANCE.setSlider_stickerAmplifier(CherrygramMessagesConfig.MESSAGE_SIZE_DEFAULT);
                    stickerSizeView = null;
                }
                case MessageSizePreviewCell.PAGE_GIFS -> {
                    CherrygramMessagesConfig.INSTANCE.setSlider_gifsAmplifier(CherrygramMessagesConfig.MESSAGE_SIZE_DEFAULT);
                    gifsSizeView = null;
                }
                case MessageSizePreviewCell.PAGE_VOICE -> CherrygramMessagesConfig.INSTANCE.setLargerVoiceMessagesLayout(true);
            }
            sizePreviewCell.updateSizes();
            updateRows(true);
        }
    }

    private void applyBubbleSettings() {
        MessageDrawable.cgReloadBubbleSettings();
        if (previewCell != null) {
            for (int i = 0; i < previewCell.getChildCount(); i++) {
                previewCell.getChildAt(i).requestLayout();
            }
        }
        invalidatePreviews();
    }

    private void invalidatePreviews() {
        if (previewCell != null) {
            previewCell.invalidate();
        }
        if (sizePreviewCell != null) {
            sizePreviewCell.invalidate();
        }
    }

    private void animateTail(int fromStyle) {
        if (tailAnimator != null) {
            tailAnimator.cancel();
        }
        tailAnimator = ValueAnimator.ofFloat(0f, 1f);
        tailAnimator.addUpdateListener(animation -> {
            MessageDrawable.cgSetTailMorph(fromStyle, (float) animation.getAnimatedValue());
            invalidatePreviews();
        });
        tailAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                MessageDrawable.cgSetTailMorph(fromStyle, 1f);
                invalidatePreviews();
            }
        });
        tailAnimator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
        tailAnimator.setDuration(350);
        tailAnimator.start();
    }

    private void createPreview() {
        final ThemePreviewMessagesCell cell = new ThemePreviewMessagesCell(getContext(), getParentLayout(), ThemePreviewMessagesCell.TYPE_PEER_COLOR_CHERRY);
        cell.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        cell.fragment = this;
        for (ChatMessageCell messageCell : cell.getCells()) {
            final MessageObject msg = messageCell.getMessageObject();
            if (msg == null) continue;
            msg.messageOwner.flags |= TLRPC.MESSAGE_FLAG_EDITED;
            msg.messageOwner.edit_date = msg.messageOwner.date;
            msg.forceUpdate = true;

            if (!msg.isOut()) {
                msg.messageOwner.flags |= TLRPC.MESSAGE_FLAG_FWD;
                msg.messageOwner.fwd_from = new TLRPC.TL_messageFwdHeader();
                msg.messageOwner.fwd_from.flags |= 1;
                msg.messageOwner.fwd_from.from_id = new TLRPC.TL_peerUser();
                msg.messageOwner.fwd_from.from_id.user_id = getUserConfig().getClientUserId();
                msg.messageOwner.fwd_from.date = msg.messageOwner.date - 60 * 60 * 24;
            }
            messageCell.setMessageObject(msg, null, false, false, false);
        }
        previewCell = cell;
        updatePreview();
    }

    private void updatePreview() {
        if (previewCell == null) {
            return;
        }
        final TLRPC.User user = getUserConfig().getCurrentUser();
        final long replyEmoji;
        if (!CherrygramAppearanceConfig.INSTANCE.getReplyBackgroundEmoji()) {
            replyEmoji = 0;
        } else {
            replyEmoji = user.premium && UserObject.getEmojiId(user) != 0 ? UserObject.getEmojiId(user) : Constants.CHERRY_EMOJI_ID;
        }
        final TLRPC.TL_peerColorCollectible peerCollectible = CherrygramAppearanceConfig.INSTANCE.getProfileBackgroundColor() && user.color instanceof TLRPC.TL_peerColorCollectible
                ? (TLRPC.TL_peerColorCollectible) user.color : null;

        for (ChatMessageCell cell : previewCell.getCells()) {
            if (cell == null) continue;
            final MessageObject msg = cell.getMessageObject();
            if (msg == null) continue;

            msg.overrideLinkEmoji = replyEmoji;
            msg.overrideLinkPeerColor = peerCollectible;
            cell.setAvatar(msg);

            if (cell.currentNameStatusDrawable == null) {
                cell.currentNameStatusDrawable = new AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable(previewCell, dp(26));
            }
            if (!CherrygramAppearanceConfig.INSTANCE.getDisablePremiumStatuses()) {
                final Long emojiStatusId = UserObject.getEmojiStatusDocumentId(user.emoji_status);
                if (emojiStatusId != null) {
                    cell.currentNameStatusDrawable.set(emojiStatusId, false);
                    cell.currentNameStatusDrawable.play();
                } else {
                    cell.currentNameStatusDrawable.set(PremiumGradient.getInstance().premiumStarDrawableMini, false);
                }
            } else {
                cell.currentNameStatusDrawable.set((Drawable) null, false);
            }
            cell.invalidate();
        }
    }

    @Override
    public void scrollToRow(String key, Runnable unknown) {
        final int page = switch (key) {
            case "mediaSize" -> MessageSizePreviewCell.PAGE_MEDIA;
            case "stickerSize" -> MessageSizePreviewCell.PAGE_STICKERS;
            case "gifsSize" -> MessageSizePreviewCell.PAGE_GIFS;
            case "largeVoiceMessages" -> MessageSizePreviewCell.PAGE_VOICE;
            default -> -1;
        };
        if (page != -1 && page != sizePage && sizeTabsView != null) {
            sizeTabsView.scrollToTab(page, page);
        }
        super.scrollToRow(key, unknown);
    }

    @Override
    public void onFragmentDestroy() {
        if (tailAnimator != null) {
            tailAnimator.cancel();
        }
        super.onFragmentDestroy();
    }

    private SlideIntChooseView createSizeSlider(int value, Utilities.Callback<Integer> setter) {
        SlideIntChooseView slider = new SlideIntChooseView(getContext(), getResourceProvider());
        slider.set(
                value,
                SlideIntChooseView.Options.make(0, 50, 100, size -> size + "%"),
                size -> {
                    final boolean wasDefault = isSizeDefault();
                    setter.run(size);
                    sizePreviewCell.updateSizes();
                    if (wasDefault != isSizeDefault()) {
                        updateRows(true);
                    }
                }
        );
        return slider;
    }

    private boolean isSizeDefault() {
        return switch (sizePage) {
            case MessageSizePreviewCell.PAGE_MEDIA -> CherrygramMessagesConfig.INSTANCE.getSlider_mediaAmplifier() == CherrygramMessagesConfig.MESSAGE_SIZE_DEFAULT;
            case MessageSizePreviewCell.PAGE_STICKERS -> CherrygramMessagesConfig.INSTANCE.getSlider_stickerAmplifier() == CherrygramMessagesConfig.MESSAGE_SIZE_DEFAULT;
            case MessageSizePreviewCell.PAGE_GIFS -> CherrygramMessagesConfig.INSTANCE.getSlider_gifsAmplifier() == CherrygramMessagesConfig.MESSAGE_SIZE_DEFAULT;
            default -> CherrygramMessagesConfig.INSTANCE.getLargerVoiceMessagesLayout();
        };
    }

    private boolean isStrokeDefault() {
        return CherrygramMessagesConfig.INSTANCE.getBubbleStrokeWidth() == CherrygramMessagesConfig.BUBBLE_STROKE_WIDTH_DEFAULT
                && CherrygramMessagesConfig.INSTANCE.getBubbleStrokeColorIn() == 0
                && CherrygramMessagesConfig.INSTANCE.getBubbleStrokeColorOut() == 0;
    }

    private int getStrokeColor(boolean out) {
        return out ? CherrygramMessagesConfig.INSTANCE.getBubbleStrokeColorOut() : CherrygramMessagesConfig.INSTANCE.getBubbleStrokeColorIn();
    }

    private void setStrokeColor(boolean out, int color) {
        if (out) {
            CherrygramMessagesConfig.INSTANCE.setBubbleStrokeColorOut(color);
        } else {
            CherrygramMessagesConfig.INSTANCE.setBubbleStrokeColorIn(color);
        }
        applyBubbleSettings();
        updateRows(true);
    }

    private String getStrokeColorValue(boolean out) {
        final int color = getStrokeColor(out);
        return color == 0 ? getString(R.string.QualityAuto) : String.format("#%08X", color);
    }

    private void showStrokeColorPicker(boolean out) {
        final int color = getStrokeColor(out);
        final int initialColor = color != 0 ? color : getThemedColor(out ? Theme.key_chat_outBubble : Theme.key_chat_inBubble);
        new ColorPickerBottomSheet(getContext(), getResourceProvider())
                .setColor(initialColor)
                .setColorListener(newColor -> {
                    if (newColor != initialColor) {
                        setStrokeColor(out, newColor);
                    }
                })
                .setPipetteDelegate(new ColorPickerBottomSheet.PipetteDelegate() {
                    @Override
                    public void onStartColorPipette() {}

                    @Override
                    public void onStopColorPipette() {}

                    @Override
                    public ViewGroup getContainerView() {
                        return null;
                    }

                    @Override
                    public View getSnapshotDrawingView() {
                        return null;
                    }

                    @Override
                    public void onDrawImageOverCanvas(Bitmap bitmap, Canvas canvas) {}

                    @Override
                    public boolean isPipetteVisible() {
                        return false;
                    }

                    @Override
                    public boolean isPipetteAvailable() {
                        return false;
                    }

                    @Override
                    public void onColorSelected(int color) {}
                })
                .show();
    }

}
