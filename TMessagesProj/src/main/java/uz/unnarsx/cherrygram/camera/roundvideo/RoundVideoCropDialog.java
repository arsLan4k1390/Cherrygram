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

package uz.unnarsx.cherrygram.camera.roundvideo;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;
import static org.telegram.messenger.AndroidUtilities.lerp;
import static org.telegram.messenger.LocaleController.getString;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.TextureView;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.media3.exoplayer.ExoPlayer;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.VideoEditedInfo;
import org.telegram.ui.ActionBar.BackDrawable;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.MuteDrawable;
import org.telegram.ui.Components.ScaleStateListAnimator;
import org.telegram.ui.Components.VideoPlayer;
import org.telegram.ui.Components.VideoTimelinePlayView;

import java.io.File;

import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;

public class RoundVideoCropDialog extends Dialog {

    private static final int GLASS_COLOR = 0x26FFFFFF;

    private final VideoEditedInfo info;
    private final Utilities.Callback<VideoEditedInfo> onSend;
    private final RoundVideoCrop crop;

    private final FrameLayout windowView;
    private final StageView stageView;
    private final TextureView textureView;
    private final FrameLayout topLayout;
    private final LinearLayout bottomLayout;
    private final TextView durationView;
    private final VideoTimelinePlayView timelineView;

    private VideoPlayer player;
    private Bitmap paintBitmap;
    private Bitmap backgroundBitmap;

    private boolean muted;
    private boolean dragging;
    private boolean resumeAfterDrag;
    private boolean sending;
    private boolean dismissing;
    private int shownDuration = -1;

    private final Runnable progressRunnable = this::updateProgress;

    public RoundVideoCropDialog(Context context, VideoEditedInfo info, MediaController.PhotoEntry entry, Theme.ResourcesProvider resourcesProvider, Utilities.Callback<VideoEditedInfo> onSend) {
        super(context, R.style.TransparentDialogNoAnimation);
        this.info = info;
        this.onSend = onSend;
        crop = new RoundVideoCrop(info);
        muted = info.muted;

        windowView = new FrameLayout(context);
        windowView.setBackgroundColor(0xFF000000);

        textureView = new TextureView(context);
        textureView.setOpaque(false);
        textureView.setAlpha(0f);
        stageView = new StageView(context);
        windowView.addView(stageView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        topLayout = new FrameLayout(context);
        boolean centerTitle = CherrygramAppearanceConfig.INSTANCE.getCenterTitle();
        BackDrawable backDrawable = new BackDrawable(false);
        backDrawable.setShowStick(!centerTitle);
        ImageView backButton = createButton(context, 0, getString(R.string.Back), v -> dismiss());
        backButton.setImageDrawable(backDrawable);
        backButton.setBackground(Theme.createSimpleSelectorRoundRectDrawable(dp(22), GLASS_COLOR, 0x40FFFFFF));
        topLayout.addView(backButton, LayoutHelper.createFrame(44, 44, Gravity.LEFT | Gravity.CENTER_VERTICAL, 12, 0, 0, 0));

        LinearLayout titleLayout = new LinearLayout(context);
        titleLayout.setOrientation(LinearLayout.VERTICAL);
        TextView titleView = new TextView(context);
        titleView.setText(getString(R.string.AccDescrRoundVideo));
        titleView.setTextColor(0xFFFFFFFF);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
        titleView.setTypeface(AndroidUtilities.bold());
        titleView.setSingleLine(true);
        titleLayout.addView(titleView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, centerTitle ? Gravity.CENTER_HORIZONTAL : Gravity.LEFT));
        durationView = new TextView(context);
        durationView.setTextColor(0x99FFFFFF);
        durationView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        titleLayout.addView(durationView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, centerTitle ? Gravity.CENTER_HORIZONTAL : Gravity.LEFT));
        topLayout.addView(titleLayout, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER, 68, 0, 68, 0));
        windowView.addView(topLayout, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 56, Gravity.TOP));

        bottomLayout = new LinearLayout(context);
        bottomLayout.setOrientation(LinearLayout.VERTICAL);

        timelineView = new VideoTimelinePlayView(context);
        float total = info.originalDuration / 1000f;
        float left = info.startTime > 0 ? Math.min(1f, info.startTime / (float) info.originalDuration) : 0f;
        float right = info.endTime > 0 ? Math.min(1f, info.endTime / (float) info.originalDuration) : 1f;
        timelineView.setVideoPath(info.originalPath, 0, left, right, 0);
        timelineView.setMaxProgressDiff(Math.min(1f, RoundVideoSendHelper.MAX_DURATION_MS / total));
        timelineView.setMinProgressDiff(Math.min(1f, 1000f / total));
        timelineView.setProgress(left);
        timelineView.setDelegate(new VideoTimelinePlayView.VideoTimelineViewDelegate() {
            @Override
            public void onLeftProgressChanged(float progress) {
                onTrimChanged(progress);
            }

            @Override
            public void onRightProgressChanged(float progress) {
                onTrimChanged(progress);
            }

            @Override
            public void onPlayProgressChanged(float progress) {
                seekTo(progress, true);
                stageView.invalidate();
            }

            @Override
            public void didStartDragging(int type) {
                dragging = true;
                resumeAfterDrag = player != null && player.getPlayWhenReady();
                if (player != null) {
                    player.pause();
                }
            }

            @Override
            public void didStopDragging(int type) {
                dragging = false;
                seekTo(type == VideoTimelinePlayView.TYPE_PROGRESS ? timelineView.getProgress() : timelineView.getLeftProgress(), false);
                if (resumeAfterDrag && player != null) {
                    player.play();
                }
                updateProgress();
            }
        });
        bottomLayout.addView(timelineView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 54, 0, 0, 0, 10));

        FrameLayout buttonsLayout = new FrameLayout(context);
        LinearLayout toolsLayout = new LinearLayout(context);
        toolsLayout.setBackground(Theme.createRoundRectDrawable(dp(24), GLASS_COLOR));
        toolsLayout.setPadding(dp(4), 0, dp(4), 0);
        toolsLayout.addView(createButton(context, R.drawable.msg_photo_rotate, getString(R.string.AccDescrRotate), v -> stageView.turn(false)), LayoutHelper.createLinear(56, 48));
        toolsLayout.addView(createButton(context, R.drawable.media_flip, getString(R.string.AccDescrMirror), v -> stageView.turn(true)), LayoutHelper.createLinear(56, 48));
        MuteDrawable muteDrawable = new MuteDrawable(context);
        muteDrawable.setMuted(muted, false);
        ImageView muteButton = createButton(context, 0, getString(muted ? R.string.Unmute : R.string.Mute), v -> {
            muted = !muted;
            muteDrawable.setMuted(muted, true);
            v.setContentDescription(getString(muted ? R.string.Unmute : R.string.Mute));
            if (player != null) {
                player.setMute(muted);
            }
        });
        muteButton.setImageDrawable(muteDrawable);
        toolsLayout.addView(muteButton, LayoutHelper.createLinear(56, 48));
        buttonsLayout.addView(toolsLayout, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, 48, Gravity.CENTER));

        int accentColor = Theme.getColor(Theme.key_chat_editMediaButton, resourcesProvider);
        ImageView sendButton = createButton(context, R.drawable.send_plane_24, getString(R.string.Send), v -> send());
        sendButton.setBackground(Theme.createSimpleSelectorRoundRectDrawable(dp(24), accentColor, Theme.blendOver(accentColor, 0x30FFFFFF)));
        buttonsLayout.addView(sendButton, LayoutHelper.createFrame(48, 48, Gravity.RIGHT | Gravity.CENTER_VERTICAL, 0, 0, 12, 0));
        bottomLayout.addView(buttonsLayout, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
        windowView.addView(bottomLayout, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.BOTTOM));

        ViewCompat.setOnApplyWindowInsetsListener(windowView, (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            topLayout.setPadding(insets.left, insets.top, insets.right, 0);
            topLayout.getLayoutParams().height = dp(56) + insets.top;
            bottomLayout.setPadding(insets.left, 0, insets.right, insets.bottom + dp(12));
            windowView.requestLayout();
            return WindowInsetsCompat.CONSUMED;
        });

        String previewPaintPath = entry.cropState == null && entry.fullPaintPath != null ? entry.fullPaintPath : info.paintPath;
        if (previewPaintPath != null) {
            Utilities.globalQueue.postRunnable(() -> {
                Bitmap bitmap = BitmapFactory.decodeFile(previewPaintPath);
                AndroidUtilities.runOnUIThread(() -> {
                    paintBitmap = bitmap;
                    stageView.invalidate();
                });
            });
        }
        updateDuration();
    }

    private static ImageView createButton(Context context, int icon, String description, View.OnClickListener listener) {
        ImageView button = new ImageView(context);
        button.setScaleType(ImageView.ScaleType.CENTER);
        if (icon != 0) {
            button.setImageResource(icon);
            button.setColorFilter(new PorterDuffColorFilter(0xFFFFFFFF, PorterDuff.Mode.SRC_IN));
        }
        button.setContentDescription(description);
        button.setOnClickListener(listener);
        ScaleStateListAnimator.apply(button);
        return button;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(windowView, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        Window window = getWindow();
        window.setWindowAnimations(R.style.DialogNoAnimation);
        WindowManager.LayoutParams params = window.getAttributes();
        params.width = ViewGroup.LayoutParams.MATCH_PARENT;
        params.height = ViewGroup.LayoutParams.MATCH_PARENT;
        params.gravity = Gravity.FILL;
        params.dimAmount = 0;
        params.flags &= ~WindowManager.LayoutParams.FLAG_DIM_BEHIND;
        params.flags |= WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
            WindowManager.LayoutParams.FLAG_LAYOUT_INSET_DECOR |
            WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS |
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
        window.setAttributes(params);
        windowView.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        AndroidUtilities.enableEdgeToEdge(window);
        AndroidUtilities.setLightStatusBar(window, false);
        AndroidUtilities.setLightNavigationBar(windowView, false);

        windowView.setAlpha(0f);
        stageView.setScaleX(0.92f);
        stageView.setScaleY(0.92f);
        windowView.animate().alpha(1f).setDuration(200).setInterpolator(CubicBezierInterpolator.DEFAULT).start();
        stageView.animate().scaleX(1f).scaleY(1f).setDuration(320).setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT).start();

        startPlayer();
    }

    private void startPlayer() {
        player = new VideoPlayer();
        player.setDelegate(new VideoPlayer.VideoPlayerDelegate() {
            @Override
            public void onStateChanged(boolean playWhenReady, int playbackState) {
                if (player == null) {
                    return;
                }
                if (playbackState == ExoPlayer.STATE_ENDED && !dragging) {
                    seekTo(timelineView.getLeftProgress(), false);
                }
                stageView.invalidate();
                updateProgress();
            }

            @Override
            public void onError(VideoPlayer player, Exception e) {
                FileLog.e(e);
            }

            @Override
            public void onVideoSizeChanged(int width, int height, int unappliedRotationDegrees, float pixelWidthHeightRatio) {

            }

            @Override
            public void onRenderedFirstFrame() {
                if (backgroundBitmap != null || dismissing) {
                    return;
                }
                textureView.animate().alpha(1f).setDuration(150).start();
                AndroidUtilities.runOnUIThread(() -> {
                    if (dismissing || backgroundBitmap != null || !textureView.isAvailable()) {
                        return;
                    }
                    Bitmap bitmap = textureView.getBitmap(48, 48);
                    if (bitmap != null) {
                        Utilities.stackBlurBitmap(bitmap, 8);
                        backgroundBitmap = bitmap;
                        stageView.invalidate();
                    }
                }, 100);
            }
        });
        player.setTextureView(textureView);
        player.preparePlayer(Uri.fromFile(new File(info.originalPath)), "other");
        player.setMute(muted);
        seekTo(timelineView.getLeftProgress(), false);
        player.play();
    }

    private void seekTo(float progress, boolean fast) {
        if (player != null) {
            player.seekTo((long) (progress * info.originalDuration / 1000), fast);
        }
    }

    private void onTrimChanged(float progress) {
        timelineView.setProgress(progress);
        seekTo(progress, true);
        updateDuration();
        stageView.invalidate();
    }

    private void updateDuration() {
        int duration = Math.round((timelineView.getRightProgress() - timelineView.getLeftProgress()) * info.originalDuration / 1_000_000f);
        if (shownDuration != duration) {
            shownDuration = duration;
            durationView.setText(AndroidUtilities.formatShortDuration(duration));
        }
    }

    private void updateProgress() {
        AndroidUtilities.cancelRunOnUIThread(progressRunnable);
        if (player == null || dragging || !player.isPlaying()) {
            return;
        }
        float progress = player.getCurrentPosition() * 1000f / info.originalDuration;
        if (progress >= timelineView.getRightProgress()) {
            progress = timelineView.getLeftProgress();
            seekTo(progress, false);
        }
        timelineView.setProgress(Math.max(progress, timelineView.getLeftProgress()));
        stageView.invalidate();
        AndroidUtilities.runOnUIThread(progressRunnable, 16);
    }

    private void togglePlay() {
        if (player == null) {
            return;
        }
        if (player.getPlayWhenReady()) {
            player.pause();
        } else {
            player.play();
        }
        stageView.invalidate();
        updateProgress();
    }

    private void send() {
        if (sending || dismissing) {
            return;
        }
        sending = true;
        if (player != null) {
            player.pause();
        }
        long start = (long) ((double) timelineView.getLeftProgress() * info.originalDuration);
        long end = (long) ((double) timelineView.getRightProgress() * info.originalDuration);
        boolean withoutSound = muted;
        Utilities.globalQueue.postRunnable(() -> {
            VideoEditedInfo result = crop.build(start, end, withoutSound);
            AndroidUtilities.runOnUIThread(() -> {
                if (dismissing) {
                    return;
                }
                onSend.run(result);
                dismiss();
            });
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        release();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus && player != null) {
            player.pause();
            stageView.invalidate();
        }
    }

    private void release() {
        AndroidUtilities.cancelRunOnUIThread(progressRunnable);
        if (player != null) {
            player.releasePlayer(true);
            player = null;
        }
        timelineView.setDelegate(null);
        timelineView.destroy();
    }

    @Override
    public void dismiss() {
        if (dismissing) {
            return;
        }
        dismissing = true;
        if (player != null) {
            player.pause();
        }
        stageView.animate().scaleX(0.92f).scaleY(0.92f).setDuration(180).setInterpolator(CubicBezierInterpolator.DEFAULT).start();
        windowView.animate().alpha(0f).setDuration(180).setInterpolator(CubicBezierInterpolator.DEFAULT).withEndAction(() -> {
            try {
                super.dismiss();
            } catch (Exception e) {
                FileLog.e(e);
                release();
            }
        }).start();
    }

    private class StageView extends FrameLayout {

        private final Paint backgroundPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint dimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint playPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Drawable playDrawable;

        private final Matrix matrix = new Matrix();
        private final Path dimPath = new Path();
        private final RectF rect = new RectF();

        private float circleX, circleY, circleSize;

        private ValueAnimator turnAnimator;
        private boolean mirroring;
        private float turnProgress = 1f;

        private ValueAnimator touchAnimator;
        private float touchProgress;

        private final int touchSlop;
        private int pointerCount;
        private float lastX, lastY, lastDistance;
        private float downX, downY;
        private boolean moved;

        public StageView(Context context) {
            super(context);
            setWillNotDraw(false);
            setClipChildren(false);
            touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
            playDrawable = context.getResources().getDrawable(R.drawable.msg_round_play_m).mutate();
            playDrawable.setColorFilter(new PorterDuffColorFilter(0xFFFFFFFF, PorterDuff.Mode.SRC_IN));
            playPaint.setColor(0x66000000);
            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setStrokeCap(Paint.Cap.ROUND);
            ringPaint.setStrokeWidth(dp(3));
            addView(textureView);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int width = MeasureSpec.getSize(widthMeasureSpec);
            int height = MeasureSpec.getSize(heightMeasureSpec);
            setMeasuredDimension(width, height);
            textureView.measure(
                MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(Math.max(1, Math.round(width * crop.sourceHeight / crop.sourceWidth)), MeasureSpec.EXACTLY)
            );
        }

        @Override
        protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
            textureView.layout(0, 0, textureView.getMeasuredWidth(), textureView.getMeasuredHeight());
            float areaTop = topLayout.getMeasuredHeight() + dp(16);
            float areaBottom = getHeight() - bottomLayout.getMeasuredHeight() - dp(16);
            circleSize = Math.max(dp(100), Math.min(getWidth() - dp(40), areaBottom - areaTop - dp(16)));
            circleX = getWidth() / 2f;
            circleY = (areaTop + areaBottom) / 2f;
            setPivotX(circleX);
            setPivotY(circleY);
            dimPath.rewind();
            dimPath.setFillType(Path.FillType.EVEN_ODD);
            dimPath.addRect(-getWidth(), -getHeight(), getWidth() * 2, getHeight() * 2, Path.Direction.CW);
            dimPath.addCircle(circleX, circleY, circleSize / 2f, Path.Direction.CW);
        }

        private void postTurn(Matrix matrix) {
            if (turnProgress < 1f) {
                if (mirroring) {
                    matrix.postScale(lerp(-1f, 1f, turnProgress), 1f);
                } else {
                    matrix.postRotate(-90f * (1f - turnProgress));
                }
            }
            matrix.postTranslate(circleX, circleY);
        }

        @Override
        protected void dispatchDraw(@NonNull Canvas canvas) {
            if (backgroundBitmap != null) {
                float side = Math.max(getWidth(), getHeight()) * 1.2f;
                rect.set(circleX - side / 2f, circleY - side / 2f, circleX + side / 2f, circleY + side / 2f);
                backgroundPaint.setAlpha(0x60);
                canvas.drawBitmap(backgroundBitmap, null, rect, backgroundPaint);
            }

            canvas.save();
            crop.getVideoMatrix(matrix, textureView.getWidth(), textureView.getHeight(), circleSize);
            postTurn(matrix);
            canvas.concat(matrix);
            super.dispatchDraw(canvas);
            canvas.restore();

            if (paintBitmap != null) {
                crop.getPaintMatrix(matrix, paintBitmap.getWidth(), paintBitmap.getHeight(), circleSize);
                postTurn(matrix);
                canvas.drawBitmap(paintBitmap, matrix, bitmapPaint);
            }

            dimPaint.setColor(0xFF000000);
            dimPaint.setAlpha((int) (0xFF * lerp(0.72f, 0.45f, touchProgress)));
            canvas.drawPath(dimPath, dimPaint);

            float radius = circleSize / 2f + dp(5);
            rect.set(circleX - radius, circleY - radius, circleX + radius, circleY + radius);
            ringPaint.setColor(0x33FFFFFF);
            canvas.drawOval(rect, ringPaint);
            float start = timelineView.getLeftProgress();
            float length = timelineView.getRightProgress() - start;
            float progress = length <= 0 ? 0 : Utilities.clamp((timelineView.getProgress() - start) / length, 1f, 0f);
            ringPaint.setColor(0xFFFFFFFF);
            canvas.drawArc(rect, -90, 360 * progress, false, ringPaint);

            if (player != null && !player.getPlayWhenReady() && !dragging && !sending) {
                float alpha = 1f - touchProgress;
                playPaint.setAlpha((int) (0x66 * alpha));
                canvas.drawCircle(circleX, circleY, dp(30), playPaint);
                int half = dp(18);
                playDrawable.setAlpha((int) (0xFF * alpha));
                playDrawable.setBounds((int) circleX - half, (int) circleY - half, (int) circleX + half, (int) circleY + half);
                playDrawable.draw(canvas);
            }
        }

        public void turn(boolean mirror) {
            if (sending || dismissing) {
                return;
            }
            if (turnAnimator != null) {
                turnAnimator.cancel();
            }
            if (mirror) {
                crop.mirror();
            } else {
                crop.rotate();
            }
            mirroring = mirror;
            turnProgress = 0f;
            turnAnimator = ValueAnimator.ofFloat(0f, 1f);
            turnAnimator.addUpdateListener(animation -> {
                turnProgress = (float) animation.getAnimatedValue();
                invalidate();
            });
            turnAnimator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    turnProgress = 1f;
                    invalidate();
                }
            });
            turnAnimator.setDuration(280);
            turnAnimator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
            turnAnimator.start();
        }

        private void setTouched(boolean touched) {
            if (touchAnimator != null) {
                touchAnimator.cancel();
            }
            touchAnimator = ValueAnimator.ofFloat(touchProgress, touched ? 1f : 0f);
            touchAnimator.addUpdateListener(animation -> {
                touchProgress = (float) animation.getAnimatedValue();
                invalidate();
            });
            touchAnimator.setDuration(180);
            touchAnimator.setInterpolator(CubicBezierInterpolator.DEFAULT);
            touchAnimator.start();
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent event) {
            return true;
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (sending || dismissing) {
                return false;
            }
            int action = event.getActionMasked();
            int lifted = action == MotionEvent.ACTION_POINTER_UP ? event.getActionIndex() : -1;
            int count = 0;
            float x = 0, y = 0;
            for (int a = 0; a < event.getPointerCount(); a++) {
                if (a != lifted) {
                    x += event.getX(a);
                    y += event.getY(a);
                    count++;
                }
            }
            x /= count;
            y /= count;
            float distance = 0;
            for (int a = 0; a < event.getPointerCount(); a++) {
                if (a != lifted) {
                    distance += (float) Math.hypot(event.getX(a) - x, event.getY(a) - y);
                }
            }
            distance /= count;

            if (action == MotionEvent.ACTION_DOWN) {
                downX = x;
                downY = y;
                moved = false;
            } else if (action == MotionEvent.ACTION_MOVE && count == pointerCount) {
                if (!moved && (count > 1 || Math.hypot(x - downX, y - downY) > touchSlop)) {
                    moved = true;
                    setTouched(true);
                    lastX = x;
                    lastY = y;
                    lastDistance = distance;
                }
                if (moved) {
                    crop.move((x - lastX) / circleSize, (y - lastY) / circleSize);
                    if (count > 1 && lastDistance > dpf2(8) && distance > dpf2(8)) {
                        crop.zoom(distance / lastDistance, (x - circleX) / circleSize, (y - circleY) / circleSize);
                    }
                    invalidate();
                }
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                if (moved) {
                    setTouched(false);
                } else if (action == MotionEvent.ACTION_UP && Math.hypot(x - circleX, y - circleY) <= circleSize / 2f) {
                    togglePlay();
                }
            }
            pointerCount = count;
            lastX = x;
            lastY = y;
            lastDistance = distance;
            return true;
        }
    }

}
