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

package uz.unnarsx.cherrygram.camera;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Rect;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.hardware.Camera;
import android.os.Build;
import android.util.Range;
import android.view.Surface;
import android.view.WindowManager;

import androidx.annotation.OptIn;
import androidx.camera.camera2.interop.Camera2CameraInfo;
import androidx.camera.camera2.interop.ExperimentalCamera2Interop;
import androidx.camera.core.AspectRatio;
import androidx.camera.core.CameraInfo;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ConcurrentCamera;
import androidx.camera.core.ExposureState;
import androidx.camera.core.FocusMeteringAction;
import androidx.camera.core.MeteringPoint;
import androidx.camera.core.Preview;
import androidx.camera.core.SurfaceOrientedMeteringPointFactory;
import androidx.camera.core.SurfaceRequest;
import androidx.camera.core.UseCaseGroup;
import androidx.camera.core.resolutionselector.AspectRatioStrategy;
import androidx.camera.core.resolutionselector.ResolutionSelector;
import androidx.camera.core.resolutionselector.ResolutionStrategy;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.camera.CameraSessionWrapper;
import org.telegram.messenger.camera.Size;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;

import uz.unnarsx.cherrygram.core.configs.CherrygramCameraConfig;

public class CameraXDualSource {

    private static Boolean dualSupported;

    private final Context context;
    private final Executor mainExecutor;
    private final CameraXController.CameraLifecycle lifecycle = new CameraXController.CameraLifecycle();
    private final CameraXController controller;
    private final ArrayList<Session> sessions = new ArrayList<>();
    private ProcessCameraProvider provider;
    private boolean mainFront;
    private boolean bindScheduled;
    private boolean released;
    private Runnable onMainCameraChanged;
    private Runnable onError;

    private final Runnable bindRunnable = this::bind;

    public CameraXDualSource(Context context, boolean mainFront) {
        this.context = context;
        this.mainFront = mainFront;
        mainExecutor = ContextCompat.getMainExecutor(context);
        controller = new CameraXController(lifecycle, new SurfaceOrientedMeteringPointFactory(1f, 1f), (Preview.SurfaceProvider) null);
        final ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(context);
        future.addListener(() -> {
            try {
                provider = future.get();
            } catch (Exception e) {
                FileLog.e(e);
                return;
            }
            if (!sessions.isEmpty()) {
                scheduleBind();
            }
        }, mainExecutor);
    }

    public static boolean isDualSupported(Context context) {
        if (dualSupported == null) {
            boolean supported = false;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    CameraManager manager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
                    for (Set<String> ids : manager.getConcurrentCameraIds()) {
                        boolean front = false, back = false;
                        for (String id : ids) {
                            Integer facing = manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING);
                            if (facing == null) continue;
                            if (facing == CameraCharacteristics.LENS_FACING_FRONT) {
                                front = true;
                            } else if (facing == CameraCharacteristics.LENS_FACING_BACK) {
                                back = true;
                            }
                        }
                        if (front && back) {
                            supported = true;
                            break;
                        }
                    }
                } catch (Exception e) {
                    FileLog.e(e);
                }
            }
            dualSupported = supported;
        }
        return dualSupported;
    }

    public static Size estimateDisplaySize() {
        return CherrygramCameraConfig.INSTANCE.getCameraAspectRatio() == CherrygramCameraConfig.Camera16to9
                ? toDisplaySize(1920, 1080)
                : toDisplaySize(1440, 1080);
    }

    private static Size toDisplaySize(int width, int height) {
        final int ratio = CherrygramCameraConfig.INSTANCE.getCameraAspectRatio();
        final float target = ratio == CherrygramCameraConfig.Camera1to1 ? 1f : ratio == CherrygramCameraConfig.Camera16to9 ? 16f / 9f : 4f / 3f;
        int longSide = Math.max(width, height), shortSide = Math.min(width, height);
        if (longSide / (float) shortSide > target) {
            longSide = Math.round(shortSide * target);
        } else {
            shortSide = Math.round(longSide / target);
        }
        return new Size(longSide & ~15, shortSide & ~15);
    }

    public CameraXController getController() {
        return controller;
    }

    public void setOnMainCameraChanged(Runnable listener) {
        onMainCameraChanged = listener;
    }

    public void setOnError(Runnable listener) {
        onError = listener;
    }

    public float getMainExposureValue() {
        final Session main = findSession(mainFront);
        if (main == null || main.camera == null) {
            return .5f;
        }
        final ExposureState state = main.camera.getCameraInfo().getExposureState();
        final Range<Integer> range = state.getExposureCompensationRange();
        if (!state.isExposureCompensationSupported() || range.getUpper() <= range.getLower()) {
            return .5f;
        }
        return (state.getExposureCompensationIndex() - range.getLower()) / (float) (range.getUpper() - range.getLower());
    }

    public void setMainFront(boolean front) {
        if (mainFront == front) {
            return;
        }
        mainFront = front;
        if (onMainCameraChanged != null) {
            onMainCameraChanged.run();
        }
        final Session main = findSession(front);
        if (main != null && main.camera != null) {
            controller.attachCamera(context, main.camera, front);
            controller.notifyZoomSettled();
        }
    }

    public Session open(boolean front, SurfaceTexture texture, OnConfigured onConfigured) {
        if (released) {
            return null;
        }
        final Session previous = findSession(front);
        if (previous != null) {
            previous.destroyed = true;
            sessions.remove(previous);
        }
        final Session session = new Session(this, front, texture, onConfigured);
        sessions.add(session);
        scheduleBind();
        return session;
    }

    private void close(Session session) {
        session.destroyed = true;
        if (!sessions.remove(session) || released) {
            return;
        }
        if (sessions.isEmpty()) {
            unbind();
        } else {
            scheduleBind();
        }
    }

    public void release() {
        if (released) {
            return;
        }
        released = true;
        AndroidUtilities.cancelRunOnUIThread(bindRunnable);
        for (Session session : sessions) {
            session.destroyed = true;
        }
        sessions.clear();
        unbind();
        lifecycle.stop();
    }

    private Session findSession(boolean front) {
        for (Session session : sessions) {
            if (session.front == front) {
                return session;
            }
        }
        return null;
    }

    private void scheduleBind() {
        if (bindScheduled) {
            return;
        }
        bindScheduled = true;
        AndroidUtilities.runOnUIThread(bindRunnable, 50);
    }

    private void unbind() {
        controller.detachCamera();
        if (provider != null) {
            try {
                provider.unbindAll();
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
    }

    @SuppressLint({"RestrictedApi", "UnsafeOptInUsageError"})
    private void bind() {
        bindScheduled = false;
        if (released || provider == null || sessions.isEmpty()) {
            return;
        }
        try {
            unbind();
            for (Session session : sessions) {
                session.camera = null;
            }
            lifecycle.start();
            if (sessions.size() > 1) {
                final CameraInfo[] pair = findConcurrentPair();
                if (pair == null) {
                    throw new UnsupportedOperationException("No concurrent front + back camera pair");
                }
                final List<ConcurrentCamera.SingleCameraConfig> configs = new ArrayList<>();
                for (Session session : sessions) {
                    configs.add(new ConcurrentCamera.SingleCameraConfig(
                            pair[session.front ? 0 : 1].getCameraSelector(),
                            new UseCaseGroup.Builder().addUseCase(createPreview(session)).build(),
                            lifecycle
                    ));
                }
                final ConcurrentCamera concurrent = provider.bindToLifecycle(configs);
                for (androidx.camera.core.Camera camera : concurrent.getCameras()) {
                    final Session session = findSession(camera.getCameraInfo().getLensFacing() == CameraSelector.LENS_FACING_FRONT);
                    if (session != null) {
                        session.camera = camera;
                    }
                }
            } else {
                final Session session = sessions.get(0);
                session.camera = provider.bindToLifecycle(
                        lifecycle,
                        session.front ? CameraSelector.DEFAULT_FRONT_CAMERA : CameraSelector.DEFAULT_BACK_CAMERA,
                        createPreview(session)
                );
            }
            for (Session session : sessions) {
                setupCamera(session);
            }
        } catch (Exception e) {
            FileLog.e(e);
            unbind();
            if (onError != null) {
                onError.run();
            }
        }
    }

    private CameraInfo[] findConcurrentPair() {
        for (List<CameraInfo> group : provider.getAvailableConcurrentCameraInfos()) {
            CameraInfo front = null, back = null;
            for (CameraInfo info : group) {
                if (info.getLensFacing() == CameraSelector.LENS_FACING_FRONT) {
                    if (front == null) front = info;
                } else if (info.getLensFacing() == CameraSelector.LENS_FACING_BACK) {
                    if (back == null) back = info;
                }
            }
            if (front != null && back != null) {
                return new CameraInfo[] { front, back };
            }
        }
        return null;
    }

    private Preview createPreview(Session session) {
        final boolean wide = CherrygramCameraConfig.INSTANCE.getCameraAspectRatio() == CherrygramCameraConfig.Camera16to9;
        final Preview preview = new Preview.Builder()
                .setResolutionSelector(new ResolutionSelector.Builder()
                        .setAspectRatioStrategy(new AspectRatioStrategy(
                                wide ? AspectRatio.RATIO_16_9 : AspectRatio.RATIO_4_3,
                                AspectRatioStrategy.FALLBACK_RULE_AUTO
                        ))
                        .setResolutionStrategy(new ResolutionStrategy(
                                wide ? new android.util.Size(1920, 1080) : new android.util.Size(1440, 1080),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                        ))
                        .build())
                .build();
        preview.setSurfaceProvider(mainExecutor, request -> provideSurface(session, request));
        return preview;
    }

    private void provideSurface(Session session, SurfaceRequest request) {
        if (released || session.destroyed) {
            request.willNotProvideSurface();
            return;
        }
        final android.util.Size resolution = request.getResolution();
        final Surface surface;
        try {
            session.texture.setDefaultBufferSize(resolution.getWidth(), resolution.getHeight());
            surface = new Surface(session.texture);
        } catch (Exception e) {
            FileLog.e(e);
            request.willNotProvideSurface();
            return;
        }
        request.provideSurface(surface, mainExecutor, result -> surface.release());
        session.resolution = resolution;
        session.initiated = true;
        session.onConfigured.run(session);
    }

    @OptIn(markerClass = ExperimentalCamera2Interop.class)
    private void setupCamera(Session session) {
        final androidx.camera.core.Camera camera = session.camera;
        if (camera == null) {
            return;
        }
        try {
            final Integer sensorOrientation = Camera2CameraInfo.from(camera.getCameraInfo()).getCameraCharacteristic(CameraCharacteristics.SENSOR_ORIENTATION);
            if (sensorOrientation != null) {
                session.sensorOrientation = sensorOrientation;
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        final boolean main = session.front == mainFront;
        if (!main && controller.useCaptureRequestOptions()) {
            try {
                controller.applyCaptureRequestOptions(camera, session.front, 0);
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        final ListenableFuture<Void> zoom = camera.getCameraControl().setZoomRatio(CameraXController.computeBaselineZoomRatio(camera.getCameraInfo(), session.front));
        if (main) {
            controller.attachCamera(context, camera, session.front);
            zoom.addListener(() -> {
                if (session.camera == camera && session.front == mainFront) {
                    controller.notifyZoomSettled();
                }
            }, mainExecutor);
        }
    }

    public interface OnConfigured {
        void run(Session session);
    }

    public static class Session extends CameraSessionWrapper {
        private final CameraXDualSource source;
        public final boolean front;
        private final SurfaceTexture texture;
        private final OnConfigured onConfigured;
        private androidx.camera.core.Camera camera;
        private volatile android.util.Size resolution;
        private volatile boolean initiated;
        private boolean destroyed;
        private int sensorOrientation;

        private Session(CameraXDualSource source, boolean front, SurfaceTexture texture, OnConfigured onConfigured) {
            this.source = source;
            this.front = front;
            this.texture = texture;
            this.onConfigured = onConfigured;
            sensorOrientation = front ? 270 : 90;
        }

        public android.util.Size getResolution() {
            return resolution;
        }

        public Size getDisplaySize() {
            final android.util.Size resolution = this.resolution;
            return resolution == null ? estimateDisplaySize() : toDisplaySize(resolution.getWidth(), resolution.getHeight());
        }

        @Override
        public boolean isInitiated() {
            return initiated && !destroyed;
        }

        @Override
        public int getWorldAngle() {
            return 0;
        }

        @Override
        public int getCurrentOrientation() {
            return getDisplayOrientation();
        }

        @Override
        public int getDisplayOrientation() {
            int degrees = 0;
            try {
                switch (((WindowManager) source.context.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRotation()) {
                    case Surface.ROTATION_90: degrees = 90; break;
                    case Surface.ROTATION_180: degrees = 180; break;
                    case Surface.ROTATION_270: degrees = 270; break;
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
            if (front) {
                return (360 - (sensorOrientation + degrees) % 360) % 360;
            } else {
                return (sensorOrientation - degrees + 360) % 360;
            }
        }

        @Override
        public int getCameraId() {
            return front ? 1 : 0;
        }

        @Override
        public void stopVideoRecording() {
        }

        @Override
        public void setOptimizeForBarcode(boolean optimize) {
        }

        @Override
        public void setCurrentFlashMode(String flashMode) {
        }

        @Override
        public String getCurrentFlashMode() {
            return Camera.Parameters.FLASH_MODE_OFF;
        }

        @Override
        public String getNextFlashMode() {
            return Camera.Parameters.FLASH_MODE_OFF;
        }

        @Override
        public boolean hasFlashModes() {
            return false;
        }

        @Override
        public void setFlipFront(boolean flip) {
        }

        @Override
        public boolean isSameTakePictureOrientation() {
            return true;
        }

        @Override
        public void updateRotation() {
        }

        @Override
        public void setZoom(float zoom) {
            if (camera != null) {
                camera.getCameraControl().setLinearZoom(zoom);
            }
        }

        @Override
        public void focusToRect(Rect focusRect, Rect meteringRect) {
            if (camera == null) {
                return;
            }
            final float x = Math.max(0f, Math.min(1f, (focusRect.centerX() + 1000) / 2000f));
            final float y = Math.max(0f, Math.min(1f, (focusRect.centerY() + 1000) / 2000f));
            final MeteringPoint point = new SurfaceOrientedMeteringPointFactory(1f, 1f).createPoint(x, y);
            camera.getCameraControl().startFocusAndMetering(new FocusMeteringAction.Builder(
                    point, FocusMeteringAction.FLAG_AF | FocusMeteringAction.FLAG_AE | FocusMeteringAction.FLAG_AWB
            ).build());
        }

        @Override
        public void destroy(boolean async, Runnable before, Runnable after) {
            if (before != null) {
                before.run();
            }
            source.close(this);
            if (after != null) {
                AndroidUtilities.runOnUIThread(after);
            }
        }

        @Override
        public Object getObject() {
            return this;
        }

        @Override
        public boolean equals(Object obj) {
            return obj == this;
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(this);
        }
    }

}