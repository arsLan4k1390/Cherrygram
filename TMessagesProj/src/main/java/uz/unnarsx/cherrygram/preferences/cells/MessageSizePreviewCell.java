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

package uz.unnarsx.cherrygram.preferences.cells;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.INavigationLayout;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Cells.ThemePreviewMessagesCell;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;

public class MessageSizePreviewCell extends ThemePreviewMessagesCell implements NotificationCenter.NotificationCenterDelegate {

    public static final int PAGE_MEDIA = 0;
    public static final int PAGE_STICKERS = 1;
    public static final int PAGE_GIFS = 2;
    public static final int PAGE_VOICE = 3;

    private final int currentAccount = UserConfig.selectedAccount;
    private final long selfId = UserConfig.getInstance(currentAccount).getClientUserId();
    private final int date = (int) (System.currentTimeMillis() / 1000) - 60 * 60;
    private final ArrayList<ChatMessageCell> messageCells = new ArrayList<>();
    private final LinearLayout[] pages = new LinearLayout[4];
    private final MessageObject.GroupedMessages album = new MessageObject.GroupedMessages();
    private final AlbumView albumView;
    private final Theme.ResourcesProvider resourcesProvider;
    private boolean gifAdded;
    private MessageObject gifPlaceholder;

    private int currentPage;
    private ValueAnimator heightAnimator;
    private int animateFromHeight;
    private float heightProgress = 1f;

    public MessageSizePreviewCell(Context context, INavigationLayout layout, int page, Theme.ResourcesProvider resourcesProvider) {
        super(context, layout, TYPE_CHERRY_MESSAGE_SIZE, 0, resourcesProvider);
        this.resourcesProvider = resourcesProvider;
        currentPage = page;
        for (int i = 0; i < pages.length; i++) {
            pages[i] = new LinearLayout(context);
            pages[i].setOrientation(LinearLayout.VERTICAL);
            pages[i].setVisibility(i == page ? VISIBLE : GONE);
            addView(pages[i], LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }
        final MediaDataController mediaDataController = MediaDataController.getInstance(currentAccount);

        for (int i = 0; i < 3; i++) {
            TLRPC.TL_message message = createMessage(false, i + 1);
            message.grouped_id = i == 0 ? 0 : 1;
            message.media = new TLRPC.TL_messageMediaPhoto();
            message.media.flags |= 3;
            message.media.photo = new TLRPC.TL_photo();
            message.media.photo.file_reference = new byte[0];
            message.media.photo.id = i + 1;
            message.media.photo.date = date;
            TLRPC.TL_photoSize photoSize = new TLRPC.TL_photoSize();
            photoSize.w = 500;
            photoSize.h = i == 0 ? 302 : 500;
            photoSize.type = "s";
            photoSize.location = new TLRPC.TL_fileLocationUnavailable();
            message.media.photo.sizes.add(photoSize);
            MessageObject messageObject = new MessageObject(currentAccount, message, true, false);
            messageObject.useCustomPhoto = true;
            messageObject.mediaExists = true;
            if (i == 0) {
                addMessageCell(PAGE_MEDIA, messageObject);
            } else {
                album.messages.add(messageObject);
            }
        }
        album.groupId = 1;
        album.calculate();
        albumView = new AlbumView(context);
        for (MessageObject messageObject : album.messages) {
            albumView.addView(createCell(messageObject, album));
        }
        pages[PAGE_MEDIA].addView(albumView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        final ArrayList<TLRPC.Document> recentStickers = mediaDataController.getRecentStickersNoCopy(MediaDataController.TYPE_IMAGE);
        final ArrayList<TLRPC.Document> stickers = new ArrayList<>();
        if (recentStickers != null && !recentStickers.isEmpty()) {
            stickers.addAll(recentStickers.subList(0, Math.min(2, recentStickers.size())));
        } else if (mediaDataController.getEmojiAnimatedSticker("👋") != null) {
            stickers.add(mediaDataController.getEmojiAnimatedSticker("👋"));
        }
        for (int i = 0; i < stickers.size(); i++) {
            TLRPC.TL_message message = createMessage(stickers.size() == 1 || i == 1, 1);
            message.media = new TLRPC.TL_messageMediaDocument();
            message.media.flags |= 1;
            message.media.document = stickers.get(i);
            addMessageCell(PAGE_STICKERS, new MessageObject(currentAccount, message, true, false));
        }

        for (int i = 0; i < 2; i++) {
            TLRPC.TL_message message = createMessage(i == 1, 1);
            message.media = new TLRPC.TL_messageMediaDocument();
            message.media.flags |= 3;
            message.media.document = new TLRPC.TL_document();
            message.media.document.mime_type = "audio/ogg";
            message.media.document.file_reference = new byte[0];
            TLRPC.TL_documentAttributeAudio audio = new TLRPC.TL_documentAttributeAudio();
            audio.flags = 1028;
            audio.duration = i == 0 ? 14 : 125;
            audio.voice = true;
            audio.waveform = new byte[]{0, 4, 17, -50, -93, 86, -103, -45, -12, -26, 63, -25, -3, 109, -114, -54, -4, -1,
                    -1, -1, -1, -29, -1, -1, -25, -1, -1, -97, -43, 57, -57, -108, 1, -91, -4, -47, 21, 99, 10, 97, 43,
                    45, 115, -112, -77, 51, -63, 66, 40, 34, -122, -116, 48, -124, 16, 66, -120, 16, 68, 16, 33, 4, 1};
            message.media.document.attributes.add(audio);
            MessageObject voice = new MessageObject(currentAccount, message, true, false);
            if (i == 0) {
                voice.mediaExists = true;
            } else {
                voice.audioProgressSec = 37;
                voice.audioProgress = 0.3f;
                voice.useCustomPhoto = true;
            }
            addMessageCell(PAGE_VOICE, voice);
        }

        if (!addGif()) {
            TLRPC.TL_message message = createMessage(true, 1);
            message.media = new TLRPC.TL_messageMediaDocument();
            message.media.flags |= 1;
            message.media.document = new TLRPC.TL_document();
            message.media.document.mime_type = "video/mp4";
            message.media.document.file_reference = new byte[0];
            message.media.document.attributes.add(new TLRPC.TL_documentAttributeAnimated());
            TLRPC.TL_documentAttributeVideo video = new TLRPC.TL_documentAttributeVideo();
            video.w = 500;
            video.h = 302;
            message.media.document.attributes.add(video);
            TLRPC.TL_photoSize thumb = new TLRPC.TL_photoSize();
            thumb.w = 500;
            thumb.h = 302;
            thumb.type = "s";
            thumb.location = new TLRPC.TL_fileLocationUnavailable();
            message.media.document.thumbs.add(thumb);
            gifPlaceholder = new MessageObject(currentAccount, message, true, false);
            gifPlaceholder.mediaExists = true;
            addMessageCell(PAGE_GIFS, gifPlaceholder);
            mediaDataController.loadRecents(MediaDataController.TYPE_IMAGE, true, true, false);
        }
    }

    private TLRPC.TL_message createMessage(boolean out, int id) {
        TLRPC.TL_message message = new TLRPC.TL_message();
        message.message = "";
        message.date = date;
        message.dialog_id = 1;
        message.flags = out ? 259 : 257;
        message.from_id = new TLRPC.TL_peerUser();
        message.id = id;
        message.out = out;
        message.peer_id = new TLRPC.TL_peerUser();
        if (out) {
            message.from_id.user_id = selfId;
        } else {
            message.peer_id.user_id = selfId;
        }
        return message;
    }

    private boolean addGif() {
        final ArrayList<TLRPC.Document> recentGifs = MediaDataController.getInstance(currentAccount).getRecentGifs();
        if (gifAdded || recentGifs.isEmpty()) {
            return gifAdded;
        }
        for (TLRPC.Document document : recentGifs) {
            TLRPC.TL_message message = createMessage(true, 1);
            message.media = new TLRPC.TL_messageMediaDocument();
            message.media.flags |= 1;
            message.media.document = document;
            MessageObject messageObject = new MessageObject(currentAccount, message, true, false);
            if (messageObject.type == MessageObject.TYPE_GIF) {
                gifAdded = true;
                if (gifPlaceholder != null) {
                    pages[PAGE_GIFS].removeAllViews();
                    messageCells.removeIf(cell -> cell.getMessageObject() == gifPlaceholder);
                    gifPlaceholder = null;
                }
                addMessageCell(PAGE_GIFS, messageObject);
                break;
            }
        }
        return true;
    }

    private ChatMessageCell createCell(MessageObject messageObject, MessageObject.GroupedMessages group) {
        ChatMessageCell cell = new ChatMessageCell(getContext(), currentAccount, false, null, resourcesProvider) {
            @Override
            public void setMessageObject(MessageObject messageObject, MessageObject.GroupedMessages groupedMessages, boolean bottomNear, boolean topNear, boolean firstInChat, boolean lastInChatList) {
                super.setMessageObject(messageObject, groupedMessages, bottomNear, topNear, firstInChat, lastInChatList);
                setGifPlaceholderImage();
            }

            @Override
            protected void onAttachedToWindow() {
                super.onAttachedToWindow();
                setGifPlaceholderImage();
            }

            private void setGifPlaceholderImage() {
                if (gifPlaceholder != null && getMessageObject() == gifPlaceholder) {
                    getPhotoImage().setImageBitmap(ContextCompat.getDrawable(getContext(), R.drawable.theme_preview_image));
                }
            }
        };
        cell.setDelegate(new ChatMessageCell.ChatMessageCellDelegate() { });
        cell.setFullyDraw(true);
        cell.setMessageObject(messageObject, group, false, false, false);
        messageCells.add(cell);
        return cell;
    }

    private void addMessageCell(int page, MessageObject messageObject) {
        pages[page].addView(createCell(messageObject, null), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    public void setPage(int page, Runnable onResized) {
        if (page == currentPage) {
            return;
        }
        animateFromHeight = getMeasuredHeight();
        pages[currentPage].setVisibility(GONE);
        currentPage = page;

        final View newPage = pages[page];
        newPage.setVisibility(VISIBLE);
        newPage.setAlpha(0f);
        newPage.animate().alpha(1f).setDuration(250).setInterpolator(CubicBezierInterpolator.EASE_OUT).start();

        if (heightAnimator != null) {
            heightAnimator.cancel();
        }
        heightProgress = 0f;
        heightAnimator = ValueAnimator.ofFloat(0f, 1f);
        heightAnimator.addUpdateListener(animation -> {
            heightProgress = (float) animation.getAnimatedValue();
            requestLayout();
        });
        heightAnimator.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled;

            @Override
            public void onAnimationCancel(Animator animation) {
                cancelled = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                heightProgress = 1f;
                requestLayout();
                if (!cancelled && onResized != null) {
                    post(onResized);
                }
            }
        });
        heightAnimator.setDuration(320);
        heightAnimator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
        heightAnimator.start();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        if (heightProgress < 1f && animateFromHeight > 0) {
            setMeasuredDimension(getMeasuredWidth(), AndroidUtilities.lerp(animateFromHeight, getMeasuredHeight(), heightProgress));
        }
    }

    public void updateSizes() {
        album.calculate();
        for (ChatMessageCell cell : messageCells) {
            MessageObject messageObject = cell.getMessageObject();
            messageObject.forceUpdate = true;
            cell.setMessageObject(messageObject, cell.getCurrentMessagesGroup(), false, false, false);
            messageObject.forceUpdate = false;
        }
        albumView.requestLayout();
        requestLayout();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        NotificationCenter.getInstance(currentAccount).addObserver(this, NotificationCenter.recentDocumentsDidLoad);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        NotificationCenter.getInstance(currentAccount).removeObserver(this, NotificationCenter.recentDocumentsDidLoad);
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.recentDocumentsDidLoad && (Boolean) args[0]) {
            addGif();
        }
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (messageCells == null) {
            return;
        }
        for (ChatMessageCell cell : messageCells) {
            cell.invalidate();
        }
        if (albumView != null) {
            albumView.invalidate();
        }
    }

    private static class AlbumView extends ViewGroup {

        public AlbumView(Context context) {
            super(context);
            setWillNotDraw(false);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            final int width = MeasureSpec.getSize(widthMeasureSpec);
            final int[] rowHeights = new int[10];
            for (int i = 0; i < getChildCount(); i++) {
                ChatMessageCell cell = (ChatMessageCell) getChildAt(i);
                final MessageObject.GroupedMessagePosition position = cell.getCurrentPosition();
                cell.measure(
                        MeasureSpec.makeMeasureSpec((int) Math.ceil(position.spanSize / 1000f * width), MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
                );
                rowHeights[position.minY] = Math.max(rowHeights[position.minY], cell.getMeasuredHeight());
            }
            int height = 0;
            for (int rowHeight : rowHeights) {
                height += rowHeight;
            }
            setMeasuredDimension(width, height);
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int x = 0, y = 0, row = 0, rowHeight = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View cell = getChildAt(i);
                final MessageObject.GroupedMessagePosition position = ((ChatMessageCell) cell).getCurrentPosition();
                if (position.minY != row) {
                    row = position.minY;
                    y += rowHeight;
                    x = 0;
                    rowHeight = 0;
                }
                x += (int) Math.ceil(position.leftSpanOffset / 1000f * getMeasuredWidth());
                cell.layout(x, y, x + cell.getMeasuredWidth(), y + cell.getMeasuredHeight());
                x += cell.getMeasuredWidth();
                rowHeight = Math.max(rowHeight, cell.getMeasuredHeight());
            }
        }

        @Override
        protected void dispatchDraw(@NonNull Canvas canvas) {
            if (getChildCount() == 0) {
                return;
            }
            int left = 0, top = 0, right = 0, bottom = 0;
            for (int i = 0; i < getChildCount(); i++) {
                ChatMessageCell c = (ChatMessageCell) getChildAt(i);
                final int l = c.getLeft() + c.getBackgroundDrawableLeft();
                final int r = c.getLeft() + c.getBackgroundDrawableRight();
                int t = c.getTop() + c.getPaddingTop() + c.getBackgroundDrawableTop();
                int b = c.getTop() + c.getPaddingTop() + c.getBackgroundDrawableBottom();
                if ((c.getCurrentPosition().flags & MessageObject.POSITION_FLAG_TOP) == 0) {
                    t -= dp(10);
                }
                if ((c.getCurrentPosition().flags & MessageObject.POSITION_FLAG_BOTTOM) == 0) {
                    b += dp(10);
                }
                left = i == 0 ? l : Math.min(left, l);
                top = i == 0 ? t : Math.min(top, t);
                right = Math.max(right, r);
                bottom = Math.max(bottom, b);
            }
            final ChatMessageCell first = (ChatMessageCell) getChildAt(0);
            first.drawBackground(canvas, left, top, right, bottom, first.isPinnedTop(), first.isPinnedBottom(), false, 0);

            for (int i = 0; i < getChildCount(); i++) {
                ChatMessageCell c = (ChatMessageCell) getChildAt(i);
                if (c.drawBackgroundInParent()) {
                    canvas.save();
                    canvas.translate(c.getLeft(), c.getTop() + c.starsPriceTopPadding);
                    c.drawBackgroundInternal(canvas, true);
                    canvas.restore();
                }
                drawChild(canvas, c, getDrawingTime());
            }

            for (int i = 0; i < getChildCount(); i++) {
                ChatMessageCell c = (ChatMessageCell) getChildAt(i);
                if (c.getCurrentPosition().last) {
                    canvas.save();
                    canvas.translate(c.getLeft(), c.getTop() + c.getPaddingTop());
                    c.drawTime(canvas, 1f, true);
                    canvas.restore();
                }
            }
        }

    }

}
