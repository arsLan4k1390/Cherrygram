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

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.media.MediaCodecList;
import android.media.MediaExtractor;
import android.media.MediaFormat;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.VideoEditedInfo;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AnimatedFileNative;
import org.telegram.ui.Components.voip.AnimatedFileInfo;

import java.util.concurrent.ConcurrentHashMap;

public class RoundVideoSendHelper {

    public static final long MAX_DURATION_MS = 59_000L;

    private static final int THUMB_SIZE = 320;

    private static final ConcurrentHashMap<String, Boolean> convertible = new ConcurrentHashMap<>();

    public static boolean canSend(ChatActivity chatActivity, Object entry) {
        if (chatActivity == null || !(entry instanceof MediaController.PhotoEntry)) {
            return false;
        }
        MediaController.PhotoEntry photoEntry = (MediaController.PhotoEntry) entry;
        if (!photoEntry.isVideo || photoEntry.isLivePhoto() || photoEntry.starsAmount > 0) {
            return false;
        }
        TLRPC.Chat chat = chatActivity.getCurrentChat();
        if (chat != null) {
            return ChatObject.canSendRoundVideo(chat);
        }
        TLRPC.UserFull userFull = chatActivity.getCurrentUserInfo();
        return UserObject.isUserSelf(chatActivity.getCurrentUser()) || userFull == null || !userFull.voice_messages_forbidden;
    }

    public static boolean isConverted(VideoEditedInfo info) {
        return info != null && info.roundVideo && info.cropState != null;
    }

    public static Boolean isConvertible(String path) {
        return path == null ? Boolean.FALSE : convertible.get(path);
    }

    public static void checkConvertible(String path) {
        if (path != null && !convertible.containsKey(path)) {
            Utilities.globalQueue.postRunnable(() -> checkVideo(path, new int[AnimatedFileInfo.PARAM_NUM_COUNT]));
        }
    }

    private static boolean checkVideo(String path, int[] params) {
        if (path == null) {
            return false;
        }
        AnimatedFileNative.getVideoInfo(path, params, 0);
        boolean supported = params[AnimatedFileInfo.PARAM_NUM_WIDTH] > 0 && params[AnimatedFileInfo.PARAM_NUM_HEIGHT] > 0
                && params[AnimatedFileInfo.PARAM_NUM_DURATION] > 0
                && (params[AnimatedFileInfo.PARAM_NUM_HAS_AUDIO] == 0 || params[AnimatedFileInfo.PARAM_NUM_SUPPORTED_AUDIO_CODEC] != 0)
                && (params[AnimatedFileInfo.PARAM_NUM_SUPPORTED_VIDEO_CODEC] != 0 || hasAv1Decoder(path));
        convertible.put(path, supported);
        return supported;
    }

    private static boolean hasAv1Decoder(String path) {
        MediaExtractor extractor = new MediaExtractor();
        try {
            extractor.setDataSource(path);
            int track = MediaController.findTrack(extractor, false);
            if (track < 0) {
                return false;
            }
            MediaFormat source = extractor.getTrackFormat(track);
            String mime = source.getString(MediaFormat.KEY_MIME);
            if (!"video/av01".equals(mime)) {
                return false;
            }
            MediaFormat format = MediaFormat.createVideoFormat(mime, source.getInteger(MediaFormat.KEY_WIDTH), source.getInteger(MediaFormat.KEY_HEIGHT));
            if (source.containsKey(MediaFormat.KEY_PROFILE)) {
                format.setInteger(MediaFormat.KEY_PROFILE, source.getInteger(MediaFormat.KEY_PROFILE));
            }
            return new MediaCodecList(MediaCodecList.REGULAR_CODECS).findDecoderForFormat(format) != null;
        } catch (Throwable e) {
            FileLog.e(e);
            return false;
        } finally {
            extractor.release();
        }
    }

    public static void loadInfo(MediaController.PhotoEntry entry, Utilities.Callback<VideoEditedInfo> onLoaded) {
        Utilities.globalQueue.postRunnable(() -> {
            int[] params = new int[AnimatedFileInfo.PARAM_NUM_COUNT];
            boolean supported = checkVideo(entry.path, params);
            AndroidUtilities.runOnUIThread(() -> {
                if (!supported) {
                    onLoaded.run(null);
                    return;
                }
                VideoEditedInfo info = new VideoEditedInfo();
                info.originalPath = entry.path;
                info.originalWidth = params[AnimatedFileInfo.PARAM_NUM_WIDTH];
                info.originalHeight = params[AnimatedFileInfo.PARAM_NUM_HEIGHT];
                info.originalDuration = params[AnimatedFileInfo.PARAM_NUM_DURATION] * 1000L;
                info.framerate = params[AnimatedFileInfo.PARAM_NUM_FRAMERATE];
                info.rotationValue = params[AnimatedFileInfo.PARAM_NUM_ROTATION];

                info.startTime = entry.editedInfo != null ? entry.editedInfo.startTime : -1;
                info.endTime = entry.editedInfo != null ? entry.editedInfo.endTime : -1;
                info.muted = entry.editedInfo != null && entry.editedInfo.muted;
                info.filterState = entry.savedFilterState;
                info.paintPath = entry.croppedPaintPath != null ? entry.croppedPaintPath : entry.paintPath;
                info.mediaEntities = entry.croppedPaintPath != null ? entry.croppedMediaEntities : entry.mediaEntities;
                if (info.mediaEntities != null && info.mediaEntities.isEmpty()) {
                    info.mediaEntities = null;
                }
                info.cropState = entry.cropState;
                if (info.cropState != null) {
                    info.rotationValue = (info.rotationValue + info.cropState.transformRotation) % 360;
                }
                onLoaded.run(info);
            });
        });
    }

    public static Bitmap cropThumb(Bitmap bitmap, VideoEditedInfo info) {
        if (bitmap == null || !isConverted(info)) {
            return bitmap;
        }
        MediaController.CropState cropState = info.cropState;
        boolean swapSides = info.rotationValue == 90 || info.rotationValue == 270;
        float width = swapSides ? info.resultHeight : info.resultWidth;
        float height = swapSides ? info.resultWidth : info.resultHeight;
        boolean rotated = cropState.transformRotation == 90 || cropState.transformRotation == 270;

        Matrix matrix = new Matrix();
        matrix.postTranslate(-bitmap.getWidth() / 2f, -bitmap.getHeight() / 2f);
        matrix.postScale((rotated ? height : width) / bitmap.getWidth(), (rotated ? width : height) / bitmap.getHeight());
        if (cropState.mirrored) {
            matrix.postScale(-1f, 1f);
        }
        matrix.postRotate(cropState.transformRotation + cropState.cropRotate);
        matrix.postTranslate(cropState.cropPx * width, cropState.cropPy * height);
        float scale = cropState.cropScale * THUMB_SIZE / cropState.transformWidth;
        matrix.postScale(scale, scale);
        matrix.postTranslate(THUMB_SIZE / 2f, THUMB_SIZE / 2f);

        return drawSquare(bitmap, matrix, THUMB_SIZE);
    }

    static Bitmap drawSquare(Bitmap bitmap, Matrix matrix, int size) {
        Bitmap result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        new Canvas(result).drawBitmap(bitmap, matrix, new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
        return result;
    }

}
