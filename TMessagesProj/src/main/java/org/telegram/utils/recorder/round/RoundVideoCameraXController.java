package org.telegram.utils.recorder.round;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.TextureView;

import androidx.annotation.NonNull;

import ru.stuffygram.messenger.camera.CameraXController;
import ru.stuffygram.messenger.camera.CherryZoomSliderView;

/**
 * Compile-safe fallback for the optional CameraX round-video adapter. This checkout does not
 * include its implementation; RoundVideoSession uses the stock camera controller instead.
 */
@SuppressLint({"UnsafeOptInUsageError", "RestrictedApi"})
final class RoundVideoCameraXController extends RoundVideoCameraSource {

    static boolean isAvailable() {
        return false;
    }

    RoundVideoCameraXController(
            @NonNull Context context,
            @NonNull TextureView previewView,
            @NonNull RoundVideoSession.OutputResolution outputResolution,
            int videoBitrate,
            @NonNull RoundVideoSession.CameraResolution cameraResolution,
            @NonNull RoundVideoSession.FrameRate frameRate,
            boolean compositionEnabled,
            @NonNull RoundVideoDiagnostics diagnostics,
            @NonNull RoundVideoCameraController.Callback callback
    ) {
    }

    @Override
    void startSegment(
            @NonNull RoundVideoMp4Writer writer,
            long timelineOffsetUs,
            @NonNull RoundVideoSession.CameraFacing facing
    ) {
    }

    @Override
    boolean setCameraFacing(@NonNull RoundVideoSession.CameraFacing facing) {
        return false;
    }

    @Override
    boolean setZoom(float progress) {
        return false;
    }

    @Override
    boolean setTorchEnabled(boolean enabled) {
        return false;
    }

    @Override
    boolean stopSegment() {
        return false;
    }

    @Override
    void release() {
    }

    CameraXController getCameraXController() {
        return null;
    }

    CherryZoomSliderView.ZoomController getZoomController() {
        return null;
    }

    void focusToPoint(float x, float y) {
    }
}
