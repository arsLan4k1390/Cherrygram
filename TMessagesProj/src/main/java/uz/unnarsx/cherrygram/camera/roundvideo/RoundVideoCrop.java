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
import android.graphics.BitmapFactory;
import android.graphics.Matrix;

import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.VideoEditedInfo;
import org.telegram.utils.settings.SharedSettings;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;

public class RoundVideoCrop {

    public static final float MAX_ZOOM = 5f;

    private static final int AUDIO_BITRATE = 128_000;

    static final long MAX_FILE_SIZE = 10L * 1024 * 1024;

    private final VideoEditedInfo info;
    private final MediaController.CropState cropState;

    private final int fileRotation;
    public final float sourceWidth, sourceHeight;
    private final float paintWidth, paintHeight;

    private float frameWidth, frameHeight;
    private float cropWidth, cropHeight;

    private float panX, panY;
    private float zoom = 1f;

    private int turns;
    private boolean mirrored;

    public RoundVideoCrop(VideoEditedInfo info) {
        this.info = info;
        cropState = info.cropState != null ? info.cropState.clone() : new MediaController.CropState();
        cropState.useMatrix = null;

        fileRotation = ((info.rotationValue - cropState.transformRotation) % 360 + 360) % 360;
        boolean fileSwap = fileRotation == 90 || fileRotation == 270;
        sourceWidth = fileSwap ? info.originalHeight : info.originalWidth;
        sourceHeight = fileSwap ? info.originalWidth : info.originalHeight;
        boolean editorSwap = cropState.transformRotation == 90 || cropState.transformRotation == 270;
        frameWidth = editorSwap ? sourceHeight : sourceWidth;
        frameHeight = editorSwap ? sourceWidth : sourceHeight;
        cropWidth = paintWidth = frameWidth * cropState.cropPw;
        cropHeight = paintHeight = frameHeight * cropState.cropPh;
    }

    public float getSide() {
        return Math.min(cropWidth, cropHeight) / zoom;
    }

    public void rotate() {
        cropState.transformRotation = (cropState.transformRotation + 90) % 360;
        float px = cropState.cropPx * frameWidth;
        float py = cropState.cropPy * frameHeight;
        float temp = frameWidth;
        frameWidth = frameHeight;
        frameHeight = temp;
        cropState.cropPx = -py / frameWidth;
        cropState.cropPy = px / frameHeight;

        temp = cropWidth;
        cropWidth = cropHeight;
        cropHeight = temp;

        temp = panX;
        panX = -panY;
        panY = temp;
        turns = (turns + 1) % 4;
    }

    public void mirror() {
        cropState.mirrored = !cropState.mirrored;
        cropState.transformRotation = (360 - cropState.transformRotation) % 360;
        cropState.cropRotate = -cropState.cropRotate;
        cropState.cropPx = -cropState.cropPx;
        panX = -panX;
        turns = (4 - turns) % 4;
        mirrored = !mirrored;
    }

    public void move(float dx, float dy) {
        panX -= dx * getSide();
        panY -= dy * getSide();
        clamp();
    }

    public void zoom(float factor, float focusX, float focusY) {
        float oldSide = getSide();
        zoom = Utilities.clamp(zoom * factor, MAX_ZOOM, 1f);
        panX += focusX * (oldSide - getSide());
        panY += focusY * (oldSide - getSide());
        clamp();
    }

    private void clamp() {
        float maxX = (cropWidth - getSide()) / 2f;
        float maxY = (cropHeight - getSide()) / 2f;
        panX = Utilities.clamp(panX, maxX, -maxX);
        panY = Utilities.clamp(panY, maxY, -maxY);
    }

    public void getVideoMatrix(Matrix matrix, float viewWidth, float viewHeight, float circleSize) {
        boolean swap = cropState.transformRotation == 90 || cropState.transformRotation == 270;
        matrix.reset();
        matrix.postTranslate(-viewWidth / 2f, -viewHeight / 2f);
        matrix.postScale((swap ? frameHeight : frameWidth) / viewWidth, (swap ? frameWidth : frameHeight) / viewHeight);
        if (cropState.mirrored) {
            matrix.postScale(-1f, 1f);
        }
        matrix.postRotate(cropState.transformRotation + cropState.cropRotate);
        matrix.postTranslate(cropState.cropPx * frameWidth, cropState.cropPy * frameHeight);
        matrix.postScale(cropState.cropScale, cropState.cropScale);
        postCircle(matrix, circleSize);
    }

    public void getPaintMatrix(Matrix matrix, float bitmapWidth, float bitmapHeight, float circleSize) {
        matrix.reset();
        matrix.postTranslate(-bitmapWidth / 2f, -bitmapHeight / 2f);
        matrix.postScale(paintWidth / bitmapWidth, paintHeight / bitmapHeight);
        if (mirrored) {
            matrix.postScale(-1f, 1f);
        }
        matrix.postRotate(turns * 90);
        postCircle(matrix, circleSize);
    }

    private void postCircle(Matrix matrix, float circleSize) {
        matrix.postTranslate(-panX, -panY);
        matrix.postScale(circleSize / getSide(), circleSize / getSide());
    }

    public VideoEditedInfo build(long start, long end, boolean muted) {
        int size = SharedSettings.roundVideoOutputResolution.get().getSize();
        float side = getSide();
        MediaController.CropState cropState = this.cropState.clone();

        if (info.paintPath != null) {
            info.paintPath = cropPaint(size);
        }
        if (info.mediaEntities != null) {
            ArrayList<VideoEditedInfo.MediaEntity> entities = new ArrayList<>(info.mediaEntities.size());
            for (VideoEditedInfo.MediaEntity source : info.mediaEntities) {
                entities.add(cropEntity(source, side));
            }
            info.mediaEntities = entities;
        }

        info.rotationValue = (fileRotation + cropState.transformRotation) % 360;
        boolean swap = info.rotationValue == 90 || info.rotationValue == 270;
        int width = Math.max(size, Math.round(frameWidth * size / side));
        int height = Math.max(size, Math.round(frameHeight * size / side));
        info.resultWidth = swap ? height : width;
        info.resultHeight = swap ? width : height;
        cropState.cropPx -= panX / (frameWidth * cropState.cropScale);
        cropState.cropPy -= panY / (frameHeight * cropState.cropScale);
        cropState.cropPw = (size + 0.25f) / width;
        cropState.cropPh = (size + 0.25f) / height;
        cropState.transformWidth = cropState.transformHeight = size;
        info.cropState = cropState;

        end = Math.min(end, start + RoundVideoSendHelper.MAX_DURATION_MS * 1000);
        info.startTime = start <= 0 ? -1 : start;
        info.endTime = end >= info.originalDuration ? -1 : end;
        info.start = start / (float) info.originalDuration;
        info.end = end / (float) info.originalDuration;
        info.estimatedDuration = (end - start) / 1000;

        info.muted = false;
        info.volume = muted ? 0f : 1f;
        info.framerate = Math.min(info.framerate, 60);
        info.bitrate = getBitrate(info.estimatedDuration, info.framerate);
        info.originalBitrate = 0;
        info.estimatedSize = Math.max(1, (info.bitrate + (muted ? 0 : AUDIO_BITRATE)) / 8 * info.estimatedDuration / 1000);
        info.roundVideo = true;
        return info;
    }

    private static int getBitrate(long durationMs, int framerate) {
        long limit = MAX_FILE_SIZE * 8 * 1000 / Math.max(1000, durationMs) * 9 / 10 - AUDIO_BITRATE;
        return (int) Math.min(SharedSettings.roundVideoVideoBitrate.get() * (framerate > 40 ? 3L : 2L), limit);
    }

    private VideoEditedInfo.MediaEntity cropEntity(VideoEditedInfo.MediaEntity source, float side) {
        VideoEditedInfo.MediaEntity entity = source.copy();
        entity.segmentedPath = source.segmentedPath;
        entity.crop = source.crop;

        float x = (source.x + source.width / 2f - 0.5f) * paintWidth;
        float y = (source.y + source.height / 2f - 0.5f) * paintHeight;
        if (mirrored) {
            x = -x;
            entity.rotation = -entity.rotation;
            if (source.type == VideoEditedInfo.MediaEntity.TYPE_STICKER || source.type == VideoEditedInfo.MediaEntity.TYPE_PHOTO) {
                entity.subType ^= 2;
            }
        }
        for (int a = 0; a < turns; a++) {
            float temp = x;
            x = -y;
            y = temp;
            entity.rotation -= (float) (Math.PI / 2);
        }
        entity.width = source.width * paintWidth / side;
        entity.height = source.height * paintHeight / side;
        entity.x = (x - panX) / side + 0.5f - entity.width / 2f;
        entity.y = (y - panY) / side + 0.5f - entity.height / 2f;
        return entity;
    }

    private String cropPaint(int size) {
        Bitmap bitmap = BitmapFactory.decodeFile(info.paintPath);
        if (bitmap == null) {
            return null;
        }
        Matrix matrix = new Matrix();
        getPaintMatrix(matrix, bitmap.getWidth(), bitmap.getHeight(), size);
        matrix.postTranslate(size / 2f, size / 2f);
        Bitmap result = RoundVideoSendHelper.drawSquare(bitmap, matrix, size);
        bitmap.recycle();

        File file = new File(FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE), Integer.MIN_VALUE + "_" + SharedConfig.getLastLocalId() + "_round.png");
        SharedConfig.saveConfig();
        try (FileOutputStream stream = new FileOutputStream(file)) {
            result.compress(Bitmap.CompressFormat.PNG, 100, stream);
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        } finally {
            result.recycle();
        }
        return file.getAbsolutePath();
    }

}
