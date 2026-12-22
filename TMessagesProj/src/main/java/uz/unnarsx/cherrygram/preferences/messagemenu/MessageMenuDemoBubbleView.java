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

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Emoji;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.MessageDrawable;
import org.telegram.ui.ActionBar.Theme;

@SuppressLint("ViewConstructor")
public class MessageMenuDemoBubbleView extends View implements NotificationCenter.NotificationCenterDelegate {

    private final Theme.ResourcesProvider resourcesProvider;
    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint timePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint checkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path checkPath = new Path();
    private final MessageDrawable bubbleDrawable;

    private CharSequence text;
    private StaticLayout layout;
    private final String time = "12:30";
    private int maxWidth = dp(260);

    public MessageMenuDemoBubbleView(Context context, CharSequence text, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        this.resourcesProvider = resourcesProvider;
        bubbleDrawable = new MessageDrawable(MessageDrawable.TYPE_TEXT, true, false, resourcesProvider);
        textPaint.setTextSize(dp(SharedConfig.fontSize));
        timePaint.setTextSize(dp(12));
        checkPaint.setStyle(Paint.Style.STROKE);
        checkPaint.setStrokeCap(Paint.Cap.ROUND);
        checkPaint.setStrokeJoin(Paint.Join.ROUND);
        checkPaint.setStrokeWidth(dp(1.33f));
        setText(text);
    }

    public void setText(CharSequence text) {
        this.text = Emoji.replaceEmoji(text, textPaint.getFontMetricsInt(), false);
        layout = null;
        requestLayout();
        invalidate();
    }

    public void setMaxBubbleWidth(int maxWidth) {
        if (this.maxWidth != maxWidth) {
            this.maxWidth = maxWidth;
            layout = null;
            requestLayout();
        }
    }

    public int getMaxBubbleWidth() {
        return maxWidth;
    }

    public CharSequence getText() {
        return text;
    }

    private static final int PAD = 2, TAIL = 8;

    public static int getTailInset() {
        return dp(TAIL);
    }

    private int timeWidth() {
        return (int) Math.ceil(timePaint.measureText(time)) + dp(4) + dp(16);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        final int available = MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED
                ? maxWidth : Math.min(maxWidth, MeasureSpec.getSize(widthMeasureSpec) - dp(PAD + TAIL));
        final int padH = dp(11);
        final int textMax = Math.max(dp(40), available - padH * 2);
        if (layout == null || layout.getWidth() != textMax) {
            layout = new StaticLayout(text == null ? "" : text, textPaint, textMax, Layout.Alignment.ALIGN_NORMAL, 1f, 0f, false);
        }
        float lineMax = 0;
        for (int i = 0; i < layout.getLineCount(); i++) {
            lineMax = Math.max(lineMax, layout.getLineWidth(i));
        }
        final float lastLine = layout.getLineWidth(layout.getLineCount() - 1);
        final boolean timeFits = lastLine + timeWidth() + dp(6) <= textMax;
        int width = (int) Math.ceil(Math.max(lineMax, timeFits ? lastLine + timeWidth() + dp(6) : timeWidth())) + padH * 2;
        int height = layout.getHeight() + dp(7) + dp(8) + (timeFits ? 0 : dp(16));
        setMeasuredDimension(Math.min(width, available) + dp(PAD + TAIL), height + dp(PAD * 2));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        bubbleDrawable.setTop(0, getMeasuredWidth(), getMeasuredHeight(), false, false);
        bubbleDrawable.setBounds(0, 0, getMeasuredWidth(), getMeasuredHeight());
        bubbleDrawable.draw(canvas);

        canvas.save();
        canvas.translate(dp(PAD), dp(PAD));
        final int w = getMeasuredWidth() - dp(PAD + TAIL);
        final int h = getMeasuredHeight() - dp(PAD * 2);

        if (layout != null) {
            textPaint.setColor(Theme.getColor(Theme.key_chat_messageTextOut, resourcesProvider));
            canvas.save();
            canvas.translate(dp(11), dp(7));
            layout.draw(canvas);
            canvas.restore();
        }

        final int timeColor = Theme.getColor(Theme.key_chat_outTimeText, resourcesProvider);
        timePaint.setColor(timeColor);
        final float checksWidth = dp(16);
        final float timeX = w - dp(9) - checksWidth - timePaint.measureText(time);
        final float baseline = h - dp(7);
        canvas.drawText(time, timeX, baseline, timePaint);

        checkPaint.setColor(Theme.getColor(Theme.key_chat_outSentCheckRead, resourcesProvider));
        final float cx = w - dp(9) - checksWidth + dp(2);
        final float cy = baseline - dp(4.5f);
        checkPath.rewind();
        checkPath.moveTo(cx, cy);
        checkPath.lineTo(cx + dp(2.8f), cy + dp(2.8f));
        checkPath.lineTo(cx + dp(8), cy - dp(3.2f));
        checkPath.moveTo(cx + dp(5.2f), cy + dp(2.1f));
        checkPath.lineTo(cx + dp(5.9f), cy + dp(2.8f));
        checkPath.lineTo(cx + dp(11.2f), cy - dp(3.2f));
        canvas.drawPath(checkPath, checkPaint);
        canvas.restore();
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.emojiLoaded);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.emojiLoaded);
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.emojiLoaded) {
            invalidate();
        }
    }

    public static int defaultMaxWidth() {
        return Math.min(dp(270), (int) (AndroidUtilities.displaySize.x * 0.72f));
    }

}