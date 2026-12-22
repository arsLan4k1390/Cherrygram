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

package org.telegram.utils.recorder.round;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraCharacteristics;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Range;
import android.util.Size;
import android.view.Display;
import android.view.Surface;
import android.view.TextureView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.camera.camera2.interop.Camera2CameraInfo;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraInfo;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.CameraState;
import androidx.camera.core.ConcurrentCamera;
import androidx.camera.core.DisplayOrientedMeteringPointFactory;
import androidx.camera.core.MeteringPointFactory;
import androidx.camera.core.Preview;
import androidx.camera.core.SurfaceOrientedMeteringPointFactory;
import androidx.camera.core.SurfaceRequest;
import androidx.camera.core.UseCaseGroup;
import androidx.camera.core.ZoomState;
import androidx.camera.extensions.ExtensionMode;
import androidx.camera.extensions.ExtensionsManager;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.video.Recorder;
import androidx.camera.video.VideoCapture;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.Observer;

import com.google.common.util.concurrent.ListenableFuture;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;

import uz.unnarsx.cherrygram.camera.CameraXController;
import uz.unnarsx.cherrygram.camera.CameraXUtils;
import uz.unnarsx.cherrygram.camera.CherryZoomSliderView;
import uz.unnarsx.cherrygram.camera.roundvideo.VideoMessagesHelper;
import uz.unnarsx.cherrygram.core.configs.CherrygramCameraConfig;
import uz.unnarsx.cherrygram.core.firebase.crashlytics.FirebaseCrashlyticsHelper;

@SuppressLint({"UnsafeOptInUsageError", "RestrictedApi"})
final class RoundVideoCameraXController extends RoundVideoCameraSource {

    private static final int ENCODER_SOURCE_OVERSAMPLING = 2;
    private static final float MAXIMUM_UI_ZOOM_RATIO = 4f;
    private static final float MAXIMUM_BACK_ZOOM_RATIO = 10f;
    private static final float ZOOM_SMOOTHING = 0.3f;
    private static final double ZOOM_SETTLE_LOG_DELTA = 0.01;
    private static final long ZOOM_STEP_DELAY_MS = 16L;
    private static final long COMMON_START_TIMEOUT_MS = 3_000L;
    private static final long SURFACE_RELEASE_TIMEOUT_MS = 1_500L;
    private static final long SURFACE_RELEASE_POLL_MS = 10L;
    private static final int GL_PREVIEW_SHORT_SIDE = 1080;

    private static final int FALLBACK_NONE = 0;
    private static final int FALLBACK_DEFAULT_CAMERA = 1;
    private static final int FALLBACK_SAFE_SESSION = 2;
    private static final int FALLBACK_720P = 3;
    private static final int FALLBACK_CAMERAX_DEFAULTS = 4;
    private static final long WATCHDOG_INTERVAL_MS = 250L;
    private static final long FIRST_FRAME_TIMEOUT_MS = 2_500L;
    private static final long FRAME_STALL_TIMEOUT_MS = 2_000L;
    private static final int CAMERA_IN_USE_MAX_WAITS = 3;
    private static final long STABLE_FRAMES_MS = 1_500L;

    private final Context context;
    private final TextureView previewView;
    private final int outputSize;
    private final int videoBitrate;
    private final boolean compositionEnabled;
    private final boolean bokehEnabled;
    private final RoundVideoDiagnostics diagnostics;
    private final RoundVideoCameraController.Callback callback;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final CameraXController.CameraLifecycle lifecycle = new CameraXController.CameraLifecycle();
    private final CameraXController cameraXController;

    private HandlerThread cameraThread;
    private volatile Handler cameraHandler;
    private final Executor cameraExecutor = command -> {
        Handler handler = cameraHandler;
        if (handler == null || !handler.post(command)) command.run();
    };

    private ProcessCameraProvider provider;
    private boolean providerRequested;
    private ExtensionsManager extensionsManager;
    private boolean extensionsResolved;
    private boolean vendorBokehFailed;
    private boolean bindRequested;
    private boolean frameRatePolicyResolved;
    private boolean frameRateFallbackAttempted;
    private boolean backCamera60FpsRejected;
    private boolean switchingCamera;
    private Camera camera;
    private BoundCamera boundCamera;
    private Range<Integer> cherrygramFpsRange;
    private boolean dualDisabled;
    private boolean dualStandbyFailed;
    private boolean activeInputSecondary;
    private Camera dualPrimaryCamera;
    private Camera dualSecondaryCamera;
    private BoundCamera dualPrimaryBound;
    private BoundCamera dualSecondaryBound;
    private Observer<CameraState> dualPrimaryObserver;
    private Observer<CameraState> dualSecondaryObserver;
    private RoundVideoSession.CameraFacing pendingDualSwitchFacing;
    private CameraXUtils.UltraWideInfo ultraWide;
    private float mainMaxZoomRatio = 1f;
    private boolean ultraWideResolved;
    private boolean ultraWideForDefaultCamera;
    private boolean lensSwitchBind;
    private int backFallbackLevel;
    private int watchedFrameCount;
    private long lastFrameProgressMs;
    private boolean watchedFramesSeen;
    private long firstFrameSeenMs;
    private boolean levelSaved;
    private int cameraInUseWaits;
    private final Runnable watchdogRunnable = this::checkCameraFrames;
    private volatile boolean recordingAnnounced;

    private volatile RoundVideoMp4Writer writer;
    private volatile long timelineOffsetUs;
    private volatile RoundVideoSession.CameraFacing requestedFacing;
    private volatile RoundVideoSession.FrameRate activeFrameRate;
    private volatile RoundVideoSession.CameraResolution activeCameraResolution;
    private volatile int bindGeneration;
    private volatile boolean active;
    private volatile boolean stopping;
    private volatile boolean released;
    private volatile float zoomProgress;
    private float currentZoomRatio = -1f;
    private final Runnable zoomStepRunnable = this::stepZoom;
    private volatile Size recordingSize;
    private volatile RoundVideoGlProcessor glProcessor;
    private volatile boolean dualActiveMode;
    private volatile boolean dualPrimaryReady;
    private volatile boolean dualSecondaryReady;
    private volatile RoundVideoCodecRecorder recorder;

    private RoundVideoCodecRecorder commonStartRecorder;
    private boolean encoderSurfaceInUse;
    private PendingRequest pendingEncoderRequest;
    private long segmentStartedNs;
    private boolean secondarySurfaceInUse;
    private PendingRequest pendingSecondaryRequest;
    private Surface glPreviewSurface;
    private volatile int displayRotationDegrees;

    private final Runnable commonStartTimeoutRunnable = () -> {
        RoundVideoCodecRecorder pendingRecorder = commonStartRecorder;
        if (!active || stopping || pendingRecorder == null || recorder != pendingRecorder) return;
        commonStartRecorder = null;
        reportError(new IllegalStateException(
                "Timed out waiting for synchronized audio and video start"
        ));
    };

    private final Observer<CameraState> cameraStateObserver = state -> {
        CameraState.StateError error = state.getError();
        if (error == null || !active || stopping) return;
        if (error.getType() == CameraState.ErrorType.CRITICAL) {
            handleCriticalCameraError(error);
        }
    };

    private final CameraXController.LensSwitcher lensSwitcher = new CameraXController.LensSwitcher() {
        @Override
        public boolean canSwitchLens() {
            BoundCamera bound = boundCamera;
            return active && !stopping && !switchingCamera && !dualActiveMode && ultraWide != null
                    && camera != null && bound != null && bound.facing == RoundVideoSession.CameraFacing.BACK;
        }

        @Override
        public void switchLens(boolean toUltraWide) {
            BoundCamera bound = boundCamera;
            if (bound == null) return;
            switchingCamera = true;
            lensSwitchBind = true;
            mainHandler.removeCallbacks(zoomStepRunnable);
            diagnostics.log("CameraX lens switch started: ultraWide=" + toUltraWide
                    + ", recording=" + (recorder != null));
            if (glProcessor != null) {
                glProcessor.setSwitchHold(true);
                glProcessor.beginCameraSwitch(bound.facing, bound.facing,
                        () -> diagnostics.log("CameraX lens switch first preview frame"));
            }
            bindCamera(bound.facing, true);
        }
    };

    private final TextureView.SurfaceTextureListener previewListener =
            new TextureView.SurfaceTextureListener() {
                @Override
                public void onSurfaceTextureAvailable(
                        @NonNull SurfaceTexture surfaceTexture,
                        int width,
                        int height
                ) {
                    diagnostics.log("CameraX preview surface available: view=" + width + "x" + height);
                    maybeBindCamera();
                }

                @Override
                public void onSurfaceTextureSizeChanged(
                        @NonNull SurfaceTexture surfaceTexture,
                        int width,
                        int height
                ) {
                }

                @Override
                public boolean onSurfaceTextureDestroyed(@NonNull SurfaceTexture surfaceTexture) {
                    diagnostics.log("CameraX preview surface destroyed: active=" + active);
                    if (active) {
                        reportError(new IllegalStateException("Preview SurfaceTexture was destroyed"));
                    }
                    return true;
                }

                @Override
                public void onSurfaceTextureUpdated(@NonNull SurfaceTexture surfaceTexture) {
                }
            };

    private final CherryZoomSliderView.ZoomController zoomController =
            new CherryZoomSliderView.ZoomController() {
                @Override
                public boolean isCameraReady() {
                    return active && !stopping && boundCamera != null && cameraXController.isCameraReady();
                }

                @Override
                public float getZoomRatio() {
                    return cameraXController.getZoomRatio();
                }

                @Override
                public float getMinZoomRatio() {
                    return cameraXController.getMinZoomRatio();
                }

                @Override
                public float getMaxZoomRatio() {
                    return cameraXController.getMaxZoomRatio();
                }

                @Override
                public void setZoomRatio(float ratio) {
                    if (!active || camera == null) return;
                    mainHandler.removeCallbacks(zoomStepRunnable);
                    currentZoomRatio = ratio;
                    cameraXController.setZoomRatio(ratio);
                }

                @Override
                public void setZoomTarget(float target) {
                    cameraXController.setZoomTarget(target);
                }

                @Override
                public boolean isFrontface() {
                    return cameraXController.isFrontface();
                }

                @Override
                public float[] getLensZoomBreakpoints() {
                    return cameraXController.getLensZoomBreakpoints();
                }

                @Override
                public float[] getLensSwitchRatios() {
                    return cameraXController.getLensSwitchRatios();
                }

                @Override
                public void setOnZoomSettledListener(Runnable listener) {
                    cameraXController.setOnZoomSettledListener(listener);
                }
            };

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
        this.context = context.getApplicationContext();
        this.previewView = previewView;
        this.outputSize = outputResolution.getSize();
        this.videoBitrate = videoBitrate;
        this.activeFrameRate = frameRate;
        this.compositionEnabled = compositionEnabled;
        this.diagnostics = diagnostics;
        this.callback = callback;
        this.bokehEnabled = CherrygramCameraConfig.INSTANCE.getBokehEffect();
        this.cameraXController = createCameraXController();
        this.cameraXController.setLensSwitcher(lensSwitcher);
        this.cameraXController.addLensSwitchListener(new CameraXController.LensSwitchListener() {
            @Override
            public void onLensSettled() {
                RoundVideoGlProcessor processor = glProcessor;
                if (processor != null) processor.setSwitchHold(false);
                diagnostics.log("CameraX lens settled");
            }
        });
    }

    @NonNull
    private CameraXController createCameraXController() {
        int width = Math.max(1, previewView.getWidth());
        int height = Math.max(1, previewView.getHeight());
        MeteringPointFactory factory = new SurfaceOrientedMeteringPointFactory(width, height);
        Preview.SurfaceProvider surfaceProvider = request -> request.willNotProvideSurface();
        return new CameraXController(lifecycle, factory, surfaceProvider);
    }

    @Override
    void startSegment(
            @NonNull RoundVideoMp4Writer writer,
            long timelineOffsetUs,
            @NonNull RoundVideoSession.CameraFacing facing
    ) {
        if (released) return;
        ensureThread();
        this.writer = writer;
        this.timelineOffsetUs = timelineOffsetUs;
        requestedFacing = facing;
        active = true;
        stopping = false;
        bindRequested = false;
        switchingCamera = false;
        dualActiveMode = false;
        dualStandbyFailed = false;
        dualPrimaryReady = false;
        dualSecondaryReady = false;
        activeInputSecondary = false;
        pendingDualSwitchFacing = null;
        lensSwitchBind = false;
        recordingAnnounced = false;
        cameraInUseWaits = 0;
        backFallbackLevel = savedBackLevel();
        segmentStartedNs = SystemClock.elapsedRealtimeNanos();
        diagnostics.log("CameraX segment start: facing=" + facing
                + ", timelineOffsetUs=" + timelineOffsetUs
                + ", textureAvailable=" + previewView.isAvailable());
        previewView.setTransform(new Matrix());
        previewView.setSurfaceTextureListener(previewListener);
        requestProvider();
    }

    @Override
    boolean setCameraFacing(@NonNull RoundVideoSession.CameraFacing facing) {
        requestedFacing = facing;
        if (!active || stopping || camera == null) return false;
        switchCameraIfNeeded(facing);
        return switchingCamera;
    }

    @Override
    boolean setZoom(float progress) {
        zoomProgress = clamp(progress, 0f, 1f);
        if (!active || camera == null) return false;
        applyZoom();
        return true;
    }

    @Override
    boolean setTorchEnabled(boolean enabled) {
        BoundCamera bound = boundCamera;
        if (!active || camera == null || bound == null) return false;
        diagnostics.log("CameraX torch requested: enabled=" + enabled
                + ", available=" + bound.torchAvailable
                + ", facing=" + bound.facing);
        if (bound.torchAvailable) {
            cameraXController.setRearFlashIntensity(enabled
                    ? CherrygramCameraConfig.INSTANCE.getVideoMessagesRearFlashIntensity()
                    : 0f);
        }
        return true;
    }

    @Override
    boolean stopSegment() {
        Handler handler = cameraHandler;
        if (!active || stopping || handler == null) return false;
        stopping = true;
        active = false;
        diagnostics.log("CameraX segment stop requested");
        handler.post(() -> {
            cancelCommonStartWait();
            requestRecorderStop();
            mainHandler.post(this::unbindCamera);
            awaitSurfacesReleased(SystemClock.elapsedRealtime(), this::finishStopSegment);
        });
        return true;
    }

    @Override
    void release() {
        active = false;
        released = true;
        previewView.setSurfaceTextureListener(null);
        unbindCamera();
        lifecycle.stop();
        Handler handler = cameraHandler;
        HandlerThread thread = cameraThread;
        cameraHandler = null;
        cameraThread = null;
        if (handler == null || thread == null) return;
        handler.post(() -> {
            cancelCommonStartWait(handler);
            requestRecorderStop();
            dropPendingRequests();
            releasePipeline();
            thread.quitSafely();
        });
    }

    private void ensureThread() {
        if (cameraThread != null) return;
        cameraThread = new HandlerThread("RoundVideoCameraX");
        cameraThread.start();
        cameraHandler = new Handler(cameraThread.getLooper());
    }

    private void requestProvider() {
        if (provider != null) {
            maybeBindCamera();
            return;
        }
        if (providerRequested) return;
        providerRequested = true;
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(context);
        future.addListener(() -> {
            try {
                provider = future.get();
                diagnostics.log("CameraX provider ready");
                resolveUltraWide();
            } catch (Exception e) {
                reportError(e);
                return;
            }
            if (!bokehEnabled) {
                extensionsResolved = true;
                maybeBindCamera();
                return;
            }
            ListenableFuture<ExtensionsManager> extensionsFuture =
                    ExtensionsManager.getInstanceAsync(context, provider);
            extensionsFuture.addListener(() -> {
                try {
                    extensionsManager = extensionsFuture.get();
                } catch (Exception e) {
                    diagnostics.log("CameraX extensions unavailable: " + e);
                }
                extensionsResolved = true;
                maybeBindCamera();
            }, ContextCompat.getMainExecutor(context));
        }, ContextCompat.getMainExecutor(context));
    }

    private void resolveUltraWide() {
        final boolean defaultCamera = backFallbackLevel >= FALLBACK_DEFAULT_CAMERA;
        if (provider == null || ultraWideResolved && ultraWideForDefaultCamera == defaultCamera) return;
        ultraWideResolved = true;
        ultraWideForDefaultCamera = defaultCamera;
        try {
            CameraInfo main = provider.getCameraInfo(backCameraSelector());
            ultraWide = CameraXUtils.findSeparateUltraWide(provider, main);
            mainMaxZoomRatio = Math.min(MAXIMUM_BACK_ZOOM_RATIO, CameraXUtils.getMaxZoomRatio(main));
        } catch (Exception e) {
            diagnostics.log("CameraX virtual ultra-wide unavailable: " + e);
            ultraWide = null;
        }
        cameraXController.setVirtualUltraWide(ultraWide, mainMaxZoomRatio);
        cameraXController.resetUltraWideToStart();
        diagnostics.log("CameraX virtual ultra-wide: " + (ultraWide == null
                ? "none"
                : "id=" + ultraWide.cameraId + ", factor=" + ultraWide.factor
                + ", startOnUltraWide=" + cameraXController.isOnUltraWide()));
    }

    private boolean isFrontVendorBokehAvailable() {
        if (!bokehEnabled || vendorBokehFailed || extensionsManager == null) {
            return false;
        }
        try {
            return extensionsManager.isExtensionAvailable(
                    CameraXUtils.getRoundVideoCameraSelector(provider, true),
                    ExtensionMode.BOKEH
            );
        } catch (Exception e) {
            diagnostics.log("CameraX vendor bokeh availability check failed: " + e);
            return false;
        }
    }

    private void maybeBindCamera() {
        if (!active || stopping || bindRequested || provider == null || !extensionsResolved
                || !previewView.isAvailable()) {
            return;
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            reportError(new SecurityException("Camera permission is not granted"));
            return;
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            reportError(new SecurityException("Audio recording permission is not granted"));
            return;
        }
        bindRequested = true;
        bindCamera(requestedFacing, false);
    }

    private void bindCamera(@NonNull RoundVideoSession.CameraFacing facing, boolean cameraSwitch) {
        if (!active || stopping || provider == null) return;
        bindRequested = false;
        displayRotationDegrees = getDisplayRotationDegrees();
        boolean vendorBokehAvailable = isFrontVendorBokehAvailable();
        boolean vendorBokeh = vendorBokehAvailable && facing == RoundVideoSession.CameraFacing.FRONT;
        if (!cameraSwitch && recorder == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                && backFallbackLevel == FALLBACK_NONE
                && !vendorBokehAvailable && isDualCapable(facing) && bindDualCameras(facing)) {
            return;
        }
        dualActiveMode = false;
        final int level = facing == RoundVideoSession.CameraFacing.BACK ? backFallbackLevel : FALLBACK_NONE;
        cameraXController.setVirtualUltraWide(ultraWide, mainMaxZoomRatio);
        final boolean bindUltraWide = facing == RoundVideoSession.CameraFacing.BACK
                && ultraWide != null && cameraXController.isOnUltraWide();
        CameraSelector baseSelector = bindUltraWide
                ? CameraXUtils.selectorForId(ultraWide.cameraId)
                : facing == RoundVideoSession.CameraFacing.FRONT
                  ? CameraXUtils.getRoundVideoCameraSelector(provider, true)
                  : backCameraSelector();
        long bindStartedNs = SystemClock.elapsedRealtimeNanos();
        try {
            if (!hasCamera(baseSelector)) {
                throw new IllegalStateException("Requested camera is not available: " + facing);
            }
            resolveFrameRatePolicy();
            CameraInfo cameraInfo = provider.getCameraInfo(baseSelector);
            BoundCamera bound = new BoundCamera(++bindGeneration, facing, cameraSwitch, cameraInfo, false);
            bound.lensSwitch = lensSwitchBind;
            if (bindUltraWide && ultraWide.mainHasFlash) {
                bound.torchAvailable = true;
            }
            int qualityShortSide = level >= FALLBACK_720P
                    ? Math.min(720, CameraXUtils.getRoundVideoQualityShortSide())
                    : CameraXUtils.getRoundVideoQualityShortSide();
            final Range<Integer> fpsRange = level <= FALLBACK_DEFAULT_CAMERA ? cherrygramFpsRange : new Range<>(30, 30);
            cameraXController.setCaptureOptionsPolicy(level > FALLBACK_DEFAULT_CAMERA, fpsRange);
            final Preview encoderUseCase;
            if (level == FALLBACK_CAMERAX_DEFAULTS) {
                encoderUseCase = new Preview.Builder().build();
            } else if (level > FALLBACK_DEFAULT_CAMERA) {
                Preview.Builder builder = new Preview.Builder().setResolutionSelector(
                        CameraXUtils.createRoundVideoResolutionSelector(
                                qualityShortSide,
                                outputSize,
                                outputSize * ENCODER_SOURCE_OVERSAMPLING,
                                4f / 3f
                        )
                );
                builder.setTargetFrameRate(fpsRange);
                encoderUseCase = builder.build();
            } else {
                encoderUseCase = createLegacyPreview(vendorBokeh ? null : fpsRange);
            }
            encoderUseCase.setSurfaceProvider(
                    cameraExecutor,
                    request -> onEncoderSurfaceRequested(request, bound)
            );

            unbindCamera();
            lifecycle.start();
            Camera newCamera = vendorBokeh
                    ? provider.bindToLifecycle(
                    lifecycle,
                    extensionsManager.getExtensionEnabledCameraSelector(baseSelector, ExtensionMode.BOKEH),
                    encoderUseCase
            )
                    : level <= FALLBACK_DEFAULT_CAMERA
                      ? bindUseCases(baseSelector, encoderUseCase)
                      : provider.bindToLifecycle(lifecycle, baseSelector, encoderUseCase);
            newCamera.getCameraInfo().getCameraState().observeForever(cameraStateObserver);
            activateCamera(newCamera, bound);
            diagnostics.log("CameraX bound: facing=" + facing
                    + ", switch=" + cameraSwitch
                    + ", vendorBokeh=" + vendorBokeh
                    + ", ultraWide=" + bindUltraWide
                    + ", lensSwitch=" + bound.lensSwitch
                    + ", cameraId=" + bound.cameraId
                    + ", fallbackLevel=" + level
                    + ", fps=" + activeFrameRate.getValue()
                    + ", fpsRange=" + fpsRange
                    + ", quality=" + qualityShortSide + "p"
                    + ", aspect=" + CherrygramCameraConfig.INSTANCE.getCameraAspectRatio()
                    + ", captureOptions=" + cameraXController.useCaptureRequestOptions()
                    + ", maxZoom=" + bound.maximumZoomRatio
                    + ", baseZoom=" + bound.baseZoomRatio
                    + ", torch=" + bound.torchAvailable
                    + ", sensorOrientation=" + bound.sensorOrientation
                    + ", displayRotation=" + displayRotationDegrees
                    + ", timestampSource=" + (bound.timestampRealtime ? "REALTIME" : "UNKNOWN")
                    + ", elapsedMs=" + elapsedMs(bindStartedNs));
            startWatchdog();
        } catch (Exception e) {
            if (vendorBokeh) {
                vendorBokehFailed = true;
                diagnostics.log("CameraX vendor bokeh bind rejected, binding without it: " + e);
                bindCamera(facing, cameraSwitch);
                return;
            }
            if (bindUltraWide) {
                diagnostics.log("CameraX ultra-wide bind rejected, using the main camera: " + e);
                ultraWide = null;
                cameraXController.setVirtualUltraWide(null, mainMaxZoomRatio);
                lensSwitchBind = false;
                bindCamera(facing, cameraSwitch);
                return;
            }
            if (recorder == null && downgradeTo30Fps("CameraX 60 fps bind rejected, falling back to 30 fps", e)) {
                backCamera60FpsRejected |= facing == RoundVideoSession.CameraFacing.BACK;
                bindCamera(facing, cameraSwitch);
                return;
            }
            if (facing == RoundVideoSession.CameraFacing.BACK && advanceBackFallback("bind failed: " + e)) {
                bindCamera(facing, cameraSwitch);
                return;
            }
            switchingCamera = false;
            if (facing == RoundVideoSession.CameraFacing.BACK) {
                giveUpOnBackCamera(e);
            } else {
                reportError(e);
            }
        }
    }

    private void startWatchdog() {
        mainHandler.removeCallbacks(watchdogRunnable);
        RoundVideoGlProcessor processor = glProcessor;
        watchedFrameCount = processor == null ? 0 : processor.getUsableFrameCount();
        watchedFramesSeen = false;
        levelSaved = false;
        lastFrameProgressMs = SystemClock.elapsedRealtime();
        mainHandler.postDelayed(watchdogRunnable, WATCHDOG_INTERVAL_MS);
    }

    private void checkCameraFrames() {
        BoundCamera bound = boundCamera;
        Camera current = camera;
        if (!active || stopping || bound == null || current == null) return;
        long now = SystemClock.elapsedRealtime();
        RoundVideoGlProcessor processor = glProcessor;
        int frames = processor == null ? 0 : processor.getUsableFrameCount();
        boolean configured = !switchingCamera;
        if (frames != watchedFrameCount && configured) {
            if (!watchedFramesSeen) firstFrameSeenMs = now;
            if (!levelSaved && now - firstFrameSeenMs >= STABLE_FRAMES_MS
                    && bound.facing == RoundVideoSession.CameraFacing.BACK && !dualActiveMode) {
                levelSaved = true;
                if (backCamera60FpsRejected) {
                    CherrygramCameraConfig.INSTANCE.setCameraXFpsRange(CherrygramCameraConfig.CameraXFpsRange30);
                }
                saveWorkingLevel(backFallbackLevel);
            }
            watchedFrameCount = frames;
            watchedFramesSeen = true;
            lastFrameProgressMs = now;
            cameraInUseWaits = 0;
        } else if (now - lastFrameProgressMs
                >= (watchedFramesSeen ? FRAME_STALL_TIMEOUT_MS : FIRST_FRAME_TIMEOUT_MS)) {
            if (bound.facing == RoundVideoSession.CameraFacing.BACK) {
                recoverBackCamera(watchedFramesSeen ? "frames stalled" : "no frames after bind");
                return;
            }
            lastFrameProgressMs = now;
        }
        mainHandler.postDelayed(watchdogRunnable, WATCHDOG_INTERVAL_MS);
    }

    private void handleCriticalCameraError(@NonNull CameraState.StateError error) {
        final Exception exception = new IllegalStateException(
                "CameraX critical error: " + error.getCode(), error.getCause());
        BoundCamera bound = boundCamera;
        if (bound == null || bound.facing != RoundVideoSession.CameraFacing.BACK
                || error.getCode() == CameraState.ERROR_CAMERA_DISABLED
                || error.getCode() == CameraState.ERROR_DO_NOT_DISTURB_MODE_ENABLED) {
            reportError(exception);
            return;
        }
        final int generation = bound.generation;
        mainHandler.post(() -> {
            if (active && !stopping && generation == bindGeneration) {
                recoverBackCamera("critical error " + error.getCode());
            }
        });
    }

    private void recoverBackCamera(@NonNull String reason) {
        mainHandler.removeCallbacks(watchdogRunnable);
        if (!active || stopping) return;
        Camera current = camera;
        CameraState state = current == null ? null : current.getCameraInfo().getCameraState().getValue();
        CameraState.StateError error = state == null ? null : state.getError();
        if (error != null && error.getCode() == CameraState.ERROR_CAMERA_IN_USE
                && cameraInUseWaits++ < CAMERA_IN_USE_MAX_WAITS) {
            startWatchdog();
            return;
        }
        if (dualActiveMode) {
            diagnostics.log("CameraX rear camera recovery: leaving dual-active, reason=" + reason);
            dualDisabled = true;
            dualActiveMode = false;
            activeInputSecondary = false;
            pendingDualSwitchFacing = null;
            if (glProcessor != null) glProcessor.setSecondaryInputActive(false);
        } else if (!advanceBackFallback(reason)) {
            giveUpOnBackCamera(new IllegalStateException("Rear camera delivers no frames: " + reason));
            return;
        }
        switchingCamera = true;
        lensSwitchBind = false;
        postToCameraThread(() -> {
            Handler handler = cameraHandler;
            if (handler == null || commonStartRecorder == null) return;
            handler.removeCallbacks(commonStartTimeoutRunnable);
            handler.postDelayed(commonStartTimeoutRunnable, FIRST_FRAME_TIMEOUT_MS + COMMON_START_TIMEOUT_MS);
        });
        if (glProcessor != null) {
            glProcessor.setSwitchHold(false);
            glProcessor.beginCameraSwitch(RoundVideoSession.CameraFacing.BACK,
                    RoundVideoSession.CameraFacing.BACK, null);
        }
        bindCamera(RoundVideoSession.CameraFacing.BACK, true);
    }

    @NonNull
    private CameraSelector backCameraSelector() {
        return backFallbackLevel >= FALLBACK_DEFAULT_CAMERA
                ? CameraSelector.DEFAULT_BACK_CAMERA
                : CameraXUtils.getRoundVideoCameraSelector(provider, false);
    }

    private boolean isRoundVideoBackCameraDefault() {
        try {
            CameraInfo preferred = provider.getCameraInfo(CameraXUtils.getRoundVideoCameraSelector(provider, false));
            CameraInfo fallback = provider.getCameraInfo(CameraSelector.DEFAULT_BACK_CAMERA);
            return Camera2CameraInfo.from(preferred).getCameraId()
                    .equals(Camera2CameraInfo.from(fallback).getCameraId());
        } catch (Exception e) {
            diagnostics.log("CameraX default camera check failed: " + e);
            return false;
        }
    }

    private boolean advanceBackFallback(@NonNull String reason) {
        while (backFallbackLevel < FALLBACK_CAMERAX_DEFAULTS) {
            backFallbackLevel++;
            if (backFallbackLevel == FALLBACK_720P && CameraXUtils.getRoundVideoQualityShortSide() <= 720) {
                continue;
            }
            if (backFallbackLevel == FALLBACK_DEFAULT_CAMERA) {
                if (isRoundVideoBackCameraDefault()) continue;
                if (recorder == null) {
                    frameRatePolicyResolved = false;
                    frameRateFallbackAttempted = false;
                    backCamera60FpsRejected = false;
                }
            }
            resolveUltraWide();
            String message = "CameraX rear camera fallback: level=" + backFallbackLevel
                    + ", reason=" + reason
                    + ", " + cameraSettingsKey()
                    + ", output=" + outputSize
                    + ", device=" + Build.MANUFACTURER + " " + Build.MODEL;
            diagnostics.log(message);
            FirebaseCrashlyticsHelper.INSTANCE.logAsNonFatal(new IllegalStateException(message));
            return true;
        }
        return false;
    }

    private void giveUpOnBackCamera(@NonNull Exception error) {
        mainHandler.removeCallbacks(watchdogRunnable);
        switchingCamera = false;
        CherrygramCameraConfig.INSTANCE.setRearCamFallbackLevel(FALLBACK_NONE);
        if (recordingAnnounced) {
            diagnostics.error("CameraX rear camera unavailable", error);
            callback.onSegmentInterrupted(error);
        } else {
            reportError(error);
        }
    }

    private static String cameraSettingsKey() {
        CherrygramCameraConfig config = CherrygramCameraConfig.INSTANCE;
        return String.format(Locale.US, "v2, fps60=%b, quality=%d, aspect=%d, ultraWideStart=%b, enhancements=%b%b%b%b%b",
                VideoMessagesHelper.isCamera60Fps(),
                CameraXUtils.getRoundVideoQualityShortSide(),
                config.getCameraAspectRatio(),
                config.getStartFromUltraWideCam(),
                config.getOpticalStabilisation(),
                config.getVideoStabilisation(),
                config.getContinuousAutofocus(),
                config.getNoiceReduction(),
                config.getFaceDetection());
    }

    private static int savedBackLevel() {
        CherrygramCameraConfig config = CherrygramCameraConfig.INSTANCE;
        return config.getRearCamFallbackSettings() == cameraSettingsKey().hashCode()
                ? config.getRearCamFallbackLevel()
                : FALLBACK_NONE;
    }

    private static void saveWorkingLevel(int level) {
        CherrygramCameraConfig config = CherrygramCameraConfig.INSTANCE;
        if (level > FALLBACK_DEFAULT_CAMERA) {
            config.setCameraXFpsRange(CherrygramCameraConfig.CameraXFpsRange30);
            config.setVideoStabilisation(false);
            config.setOpticalStabilisation(false);
            config.setContinuousAutofocus(false);
            config.setNoiceReduction(false);
            config.setFaceDetection(false);
            if (level == FALLBACK_720P && config.getCameraResolution() > 720) {
                config.setCameraResolution(720);
            }
        }
        config.setRearCamFallbackLevel(level);
        config.setRearCamFallbackSettings(cameraSettingsKey().hashCode());
    }

    @NonNull
    private Camera bindUseCases(@NonNull CameraSelector selector, @NonNull Preview encoderUseCase) {
        try {
            VideoCapture<Recorder> videoCapture = CameraXController.createSettingsVideoCapture();
            Camera bound = provider.bindToLifecycle(lifecycle, selector, encoderUseCase, videoCapture);
            diagnostics.log("CameraX bound with idle VideoCapture");
            return bound;
        } catch (IllegalArgumentException e) {
            diagnostics.log("CameraX Preview+VideoCapture rejected, using Preview only: " + e);
            return provider.bindToLifecycle(lifecycle, selector, encoderUseCase);
        }
    }

    private boolean hasCamera(@NonNull CameraSelector selector) {
        try {
            return provider.hasCamera(selector);
        } catch (Exception e) {
            return false;
        }
    }

    @NonNull
    private Preview createLegacyPreview(@Nullable Range<Integer> fpsRange) {
        Preview.Builder builder = new Preview.Builder()
                .setResolutionSelector(CameraXController.createPreviewResolutionSelector());
        if (fpsRange != null) builder.setTargetFrameRate(fpsRange);
        return builder.build();
    }

    @NonNull
    private Preview createPreview(@Nullable Range<Integer> fpsRange, int maximumShortSide, int targetShortSide) {
        Preview.Builder builder = new Preview.Builder().setResolutionSelector(
                CameraXUtils.createRoundVideoResolutionSelector(
                        maximumShortSide,
                        outputSize,
                        targetShortSide
                )
        );
        if (fpsRange != null) builder.setTargetFrameRate(fpsRange);
        return builder.build();
    }

    private void activateCamera(@NonNull Camera target, @NonNull BoundCamera bound) {
        camera = target;
        boundCamera = bound;
        currentZoomRatio = -1f;
        cameraXController.attachCamera(context, target, bound.facing == RoundVideoSession.CameraFacing.FRONT);
        if (bound.lensSwitch) {
            mainHandler.removeCallbacks(zoomStepRunnable);
        } else {
            applyZoom();
        }
    }

    private void resolveFrameRatePolicy() {
        if (frameRatePolicyResolved) return;
        frameRatePolicyResolved = true;
        cherrygramFpsRange = VideoMessagesHelper.getCameraXFpsRange();
        activeFrameRate = VideoMessagesHelper.isCamera60Fps()
                ? RoundVideoSession.FrameRate.FPS_60
                : RoundVideoSession.FrameRate.FPS_30;
        diagnostics.log("CameraX fps: " + cherrygramFpsRange
                + ", encoderFps=" + activeFrameRate.getValue());
    }

    private boolean downgradeTo30Fps(@NonNull String reason, @NonNull Exception error) {
        if (activeFrameRate != RoundVideoSession.FrameRate.FPS_60 || frameRateFallbackAttempted) return false;
        frameRateFallbackAttempted = true;
        activeFrameRate = RoundVideoSession.FrameRate.FPS_30;
        cherrygramFpsRange = new Range<>(30, 30);
        diagnostics.log(reason + ": " + error);
        return true;
    }

    private void unbindCamera() {
        mainHandler.removeCallbacks(watchdogRunnable);
        mainHandler.removeCallbacks(zoomStepRunnable);
        currentZoomRatio = -1f;
        boundCamera = null;
        if (dualPrimaryCamera != null && dualPrimaryObserver != null) {
            dualPrimaryCamera.getCameraInfo().getCameraState().removeObserver(dualPrimaryObserver);
        }
        if (dualSecondaryCamera != null && dualSecondaryObserver != null) {
            dualSecondaryCamera.getCameraInfo().getCameraState().removeObserver(dualSecondaryObserver);
        }
        dualPrimaryCamera = null;
        dualSecondaryCamera = null;
        dualPrimaryBound = null;
        dualSecondaryBound = null;
        dualPrimaryObserver = null;
        dualSecondaryObserver = null;
        if (camera != null) {
            camera.getCameraInfo().getCameraState().removeObserver(cameraStateObserver);
            camera = null;
        }
        cameraXController.detachCamera();
        if (provider != null) {
            try {
                provider.unbindAll();
            } catch (Exception e) {
                diagnostics.error("CameraX unbind failed", e);
            }
        }
    }

    private void switchCameraIfNeeded(@NonNull RoundVideoSession.CameraFacing facing) {
        BoundCamera bound = boundCamera;
        if (!active || stopping || switchingCamera || bound == null || facing == bound.facing) return;
        if (dualActiveMode && dualStandbyFailed) {
            diagnostics.log("CameraX dual-active switch skipped: standby camera is unavailable");
            return;
        }
        switchingCamera = true;
        zoomProgress = 0f;
        callback.onCameraSwitchStarted(facing);
        diagnostics.log("CameraX switch started: from=" + bound.facing + ", to=" + facing
                + ", dualActive=" + dualActiveMode);
        if (dualActiveMode) {
            if (!switchDualActiveCamera(facing)) {
                pendingDualSwitchFacing = facing;
                diagnostics.log("CameraX switch path: waiting for DUAL_ACTIVE standby camera");
            }
            return;
        }
        if (glProcessor != null) {
            glProcessor.beginCameraSwitch(bound.facing, facing, () -> {
                diagnostics.log("CameraX switch first preview frame");
                callback.onCameraSwitchFirstFrame();
            });
        }
        bindCamera(facing, true);
    }

    private void onCameraConfiguredOnMain(@NonNull BoundCamera bound) {
        if (bound.generation != bindGeneration || !active) return;
        switchingCamera = false;
        lensSwitchBind = false;
        startWatchdog();
        cameraXController.notifyZoomSettled();
        RoundVideoSession.CameraFacing facing = requestedFacing;
        if (facing != null && facing != bound.facing) switchCameraIfNeeded(facing);
    }

    @RequiresApi(api = Build.VERSION_CODES.R)
    private boolean isDualCapable(@NonNull RoundVideoSession.CameraFacing facing) {
        if (dualDisabled || !CherrygramCameraConfig.INSTANCE.getUseDualCamera()) return false;
        try {
            String frontId = Camera2CameraInfo.from(provider.getCameraInfo(
                    CameraXUtils.getRoundVideoCameraSelector(provider, true))).getCameraId();
            String backId = Camera2CameraInfo.from(provider.getCameraInfo(
                    CameraXUtils.getRoundVideoCameraSelector(provider, false))).getCameraId();
            for (List<CameraInfo> group : provider.getAvailableConcurrentCameraInfos()) {
                boolean hasFront = false;
                boolean hasBack = false;
                for (CameraInfo info : group) {
                    String id = Camera2CameraInfo.from(info).getCameraId();
                    if (id.equals(frontId)) hasFront = true;
                    if (id.equals(backId)) hasBack = true;
                }
                if (hasFront && hasBack) {
                    diagnostics.log("CameraX dual-active capability: supported=true, pair="
                            + frontId + "+" + backId);
                    return true;
                }
            }
            diagnostics.log("CameraX dual-active capability: supported=false, reason=pair not advertised");
        } catch (Exception e) {
            diagnostics.log("CameraX dual-active capability unavailable: " + e);
        }
        dualDisabled = true;
        return false;
    }

    @RequiresApi(api = Build.VERSION_CODES.R)
    private boolean bindDualCameras(@NonNull RoundVideoSession.CameraFacing facing) {
        displayRotationDegrees = getDisplayRotationDegrees();
        boolean primaryFront = facing == RoundVideoSession.CameraFacing.FRONT;
        RoundVideoSession.CameraFacing other = primaryFront
                ? RoundVideoSession.CameraFacing.BACK
                : RoundVideoSession.CameraFacing.FRONT;
        CameraSelector primarySelector = CameraXUtils.getRoundVideoCameraSelector(provider, primaryFront);
        CameraSelector secondarySelector = CameraXUtils.getRoundVideoCameraSelector(provider, !primaryFront);
        long bindStartedNs = SystemClock.elapsedRealtimeNanos();
        try {
            resolveFrameRatePolicy();
            CameraInfo primaryInfo = provider.getCameraInfo(primarySelector);
            CameraInfo secondaryInfo = provider.getCameraInfo(secondarySelector);
            int generation = ++bindGeneration;
            BoundCamera primary = new BoundCamera(generation, facing, false, primaryInfo, false);
            BoundCamera secondary = new BoundCamera(generation, other, false, secondaryInfo, true);
            int qualityShortSide = CameraXUtils.getRoundVideoQualityShortSide();
            int targetShortSide = outputSize * ENCODER_SOURCE_OVERSAMPLING;
            Preview primaryUseCase = createPreview(cherrygramFpsRange, qualityShortSide, targetShortSide);
            Preview secondaryUseCase = createPreview(cherrygramFpsRange, qualityShortSide, targetShortSide);
            cameraXController.setCaptureOptionsPolicy(false, cherrygramFpsRange);
            primaryUseCase.setSurfaceProvider(
                    cameraExecutor,
                    request -> onDualSurfaceRequested(request, primary)
            );
            secondaryUseCase.setSurfaceProvider(
                    cameraExecutor,
                    request -> onDualSurfaceRequested(request, secondary)
            );

            unbindCamera();
            lifecycle.start();
            dualActiveMode = true;
            ConcurrentCamera concurrent = provider.bindToLifecycle(Arrays.asList(
                    new ConcurrentCamera.SingleCameraConfig(
                            primarySelector,
                            new UseCaseGroup.Builder().addUseCase(primaryUseCase).build(),
                            lifecycle
                    ),
                    new ConcurrentCamera.SingleCameraConfig(
                            secondarySelector,
                            new UseCaseGroup.Builder().addUseCase(secondaryUseCase).build(),
                            lifecycle
                    )
            ));
            Camera frontCamera = null;
            Camera backCamera = null;
            for (Camera bound : concurrent.getCameras()) {
                Integer lensFacing = Camera2CameraInfo.from(bound.getCameraInfo())
                        .getCameraCharacteristic(CameraCharacteristics.LENS_FACING);
                if (lensFacing != null && lensFacing == CameraCharacteristics.LENS_FACING_FRONT) {
                    frontCamera = bound;
                } else {
                    backCamera = bound;
                }
            }
            if (frontCamera == null || backCamera == null) {
                throw new UnsupportedOperationException("Could not resolve front/back cameras of the ConcurrentCamera");
            }
            dualPrimaryCamera = primaryFront ? frontCamera : backCamera;
            dualSecondaryCamera = primaryFront ? backCamera : frontCamera;
            dualPrimaryBound = primary;
            dualSecondaryBound = secondary;
            dualPrimaryObserver = createDualStateObserver(dualPrimaryCamera);
            dualSecondaryObserver = createDualStateObserver(dualSecondaryCamera);
            dualPrimaryCamera.getCameraInfo().getCameraState().observeForever(dualPrimaryObserver);
            dualSecondaryCamera.getCameraInfo().getCameraState().observeForever(dualSecondaryObserver);

            activeInputSecondary = false;
            dualStandbyFailed = false;
            cameraXController.setVirtualUltraWide(null, mainMaxZoomRatio);
            activateCamera(dualPrimaryCamera, primary);
            try {
                if (cameraXController.useCaptureRequestOptions()) {
                    cameraXController.applyCaptureRequestOptions(dualSecondaryCamera, !primaryFront, 0);
                }
                dualSecondaryCamera.getCameraControl().setZoomRatio(secondary.baseZoomRatio);
            } catch (Exception e) {
                diagnostics.error("CameraX standby camera setup failed", e);
            }
            diagnostics.log("CameraX bound DUAL_ACTIVE: active=" + facing
                    + ", activeId=" + primary.cameraId
                    + ", standbyId=" + secondary.cameraId
                    + ", fps=" + activeFrameRate.getValue()
                    + ", fpsRange=" + cherrygramFpsRange
                    + ", quality=" + qualityShortSide + "p"
                    + ", captureOptions=" + cameraXController.useCaptureRequestOptions()
                    + ", maxZoom=" + primary.maximumZoomRatio
                    + ", baseZoom=" + primary.baseZoomRatio
                    + ", torch=" + primary.torchAvailable
                    + ", displayRotation=" + displayRotationDegrees
                    + ", elapsedMs=" + elapsedMs(bindStartedNs));
            startWatchdog();
            return true;
        } catch (Exception e) {
            unbindCamera();
            if (downgradeTo30Fps("CameraX dual-active 60 fps bind rejected, retrying at 30 fps", e)) {
                return bindDualCameras(facing);
            }
            dualDisabled = true;
            dualActiveMode = false;
            diagnostics.log("CameraX dual-active fallback: reason=bind rejected, error=" + e);
            return false;
        }
    }

    @NonNull
    private Observer<CameraState> createDualStateObserver(@NonNull Camera owner) {
        return state -> {
            CameraState.StateError error = state.getError();
            if (error == null || !active || stopping) return;
            if (error.getType() != CameraState.ErrorType.CRITICAL) return;
            if (owner == camera) {
                reportError(new IllegalStateException("CameraX critical error: " + error.getCode(),
                        error.getCause()));
            } else {
                dualStandbyFailed = true;
                diagnostics.log("CameraX standby camera error: code=" + error.getCode());
            }
        };
    }

    private boolean switchDualActiveCamera(@NonNull RoundVideoSession.CameraFacing facing) {
        BoundCamera outgoingBound = boundCamera;
        Camera standby = activeInputSecondary ? dualPrimaryCamera : dualSecondaryCamera;
        BoundCamera standbyBound = activeInputSecondary ? dualPrimaryBound : dualSecondaryBound;
        if (!dualActiveMode || glProcessor == null || !dualPrimaryReady || !dualSecondaryReady
                || camera == null || outgoingBound == null
                || standby == null || standbyBound == null || standbyBound.facing != facing) {
            return false;
        }
        long switchStartedNs = SystemClock.elapsedRealtimeNanos();
        mainHandler.removeCallbacks(zoomStepRunnable);
        try {
            cameraXController.setRearFlashIntensity(0f);
            cameraXController.setZoomRatio(outgoingBound.baseZoomRatio);
        } catch (Exception e) {
            diagnostics.error("CameraX outgoing camera reset failed", e);
        }
        activeInputSecondary = !activeInputSecondary;
        activateCamera(standby, standbyBound);
        startWatchdog();
        glProcessor.setSecondaryInputActive(activeInputSecondary, () -> previewView.post(() -> {
            if (!active || boundCamera != standbyBound) return;
            diagnostics.log("CameraX switch first preview frame: path=DUAL_ACTIVE"
                    + ", totalElapsedMs=" + elapsedMs(switchStartedNs));
            callback.onCameraSwitchFirstFrame();
        }));
        switchingCamera = false;
        diagnostics.log("CameraX switch path: DUAL_ACTIVE, activeId=" + standbyBound.cameraId
                + ", standbyId=" + outgoingBound.cameraId
                + ", input=" + (activeInputSecondary ? 1 : 0)
                + ", elapsedMs=" + elapsedMs(switchStartedNs));
        callback.onConfigured(createCameraInfo(standbyBound, recordingSize), true);
        mainHandler.post(() -> {
            if (active && boundCamera == standbyBound) cameraXController.notifyZoomSettled();
        });
        return true;
    }

    private void completePendingDualSwitchIfReady() {
        RoundVideoSession.CameraFacing pending = pendingDualSwitchFacing;
        if (pending == null || !dualActiveMode || !dualPrimaryReady || !dualSecondaryReady) return;
        pendingDualSwitchFacing = null;
        if (!switchDualActiveCamera(pending)) switchingCamera = false;
    }

    private void fallbackFromDualMode(@NonNull Exception error) {
        if (!active || stopping || !dualActiveMode) return;
        diagnostics.log("CameraX dual-active fallback: reason=GL pipeline initialization failed, error=" + error);
        dualDisabled = true;
        postToCameraThread(() -> {
            dropPendingRequests();
            releasePipeline();
            mainHandler.post(() -> {
                if (!active || stopping) return;
                RoundVideoSession.CameraFacing facing = requestedFacing;
                if (facing != null) bindCamera(facing, false);
            });
        });
    }

    boolean focusToPoint(float x, float y) {
        BoundCamera bound = boundCamera;
        Size recording = recordingSize;
        if (!active || camera == null || bound == null || recording == null
                || previewView.getDisplay() == null
                || previewView.getWidth() == 0 || previewView.getHeight() == 0) {
            return false;
        }
        int relativeRotation = (bound.sensorOrientation
                - previewView.getDisplay().getRotation() * 90 + 360) % 360;
        boolean swapped = relativeRotation == 90 || relativeRotation == 270;
        float frameWidth = swapped ? recording.getHeight() : recording.getWidth();
        float frameHeight = swapped ? recording.getWidth() : recording.getHeight();
        float visibleSide = Math.min(frameWidth, frameHeight);
        float centerX = previewView.getWidth() * 0.5f;
        float centerY = previewView.getHeight() * 0.5f;
        cameraXController.setMeteringPointFactory(new DisplayOrientedMeteringPointFactory(
                previewView.getDisplay(),
                camera.getCameraInfo(),
                previewView.getWidth(),
                previewView.getHeight()
        ));
        cameraXController.focusToPoint(
                centerX + (x - centerX) * visibleSide / frameWidth,
                centerY + (y - centerY) * visibleSide / frameHeight,
                true
        );
        return true;
    }

    @NonNull
    CameraXController getCameraXController() {
        return cameraXController;
    }

    @NonNull
    CherryZoomSliderView.ZoomController getZoomController() {
        return zoomController;
    }

    private void applyZoom() {
        mainHandler.removeCallbacks(zoomStepRunnable);
        stepZoom();
    }

    private void stepZoom() {
        BoundCamera bound = boundCamera;
        if (camera == null || bound == null) return;
        float target = bound.baseZoomRatio * (float) Math.pow(bound.zoomSpan, zoomProgress);
        ZoomState state = camera.getCameraInfo().getZoomState().getValue();
        if (state != null) target = clamp(target, state.getMinZoomRatio(), state.getMaxZoomRatio());
        float current = currentZoomRatio > 0f ? currentZoomRatio : target;
        double logDelta = Math.log(target / current);
        double logStep = logDelta * ZOOM_SMOOTHING;
        float next = Math.abs(logDelta) < ZOOM_SETTLE_LOG_DELTA
                ? target
                : (float) (current * Math.exp(logStep));
        currentZoomRatio = next;
        cameraXController.setPhysicalZoomRatio(next);
        if (next != target) mainHandler.postDelayed(zoomStepRunnable, ZOOM_STEP_DELAY_MS);
    }

    private void onEncoderSurfaceRequested(@NonNull SurfaceRequest request, @NonNull BoundCamera bound) {
        if (!active || stopping || bound.generation != bindGeneration) {
            request.willNotProvideSurface();
            return;
        }
        diagnostics.log("CameraX encoder surface requested: size=" + request.getResolution()
                + ", expectedFps=" + request.getExpectedFrameRate()
                + ", segmentElapsedMs=" + elapsedMs(segmentStartedNs));
        request.setTransformationInfoListener(cameraExecutor, info -> diagnostics.log(
                "CameraX encoder transform: rotation=" + info.getRotationDegrees()
                        + ", hasCameraTransform=" + info.hasCameraTransform()
                        + ", mirroring=" + info.isMirroring()
                        + ", crop=" + info.getCropRect()));
        if (pendingEncoderRequest != null) pendingEncoderRequest.request.willNotProvideSurface();
        pendingEncoderRequest = new PendingRequest(request, bound);
        providePendingEncoderSurface();
    }

    private void providePendingEncoderSurface() {
        PendingRequest pending = pendingEncoderRequest;
        if (encoderSurfaceInUse || pending == null) return;
        pendingEncoderRequest = null;
        if (!active || stopping || pending.bound.generation != bindGeneration) {
            pending.request.willNotProvideSurface();
            return;
        }
        Size size = pending.request.getResolution();
        int cropSize = chooseCropSize(size);
        try {
            if (glProcessor == null) {
                createRecordingPipeline(size, cropSize, pending.bound.timestampRealtime);
            } else {
                glProcessor.updateInputConfiguration(size, cropSize, pending.bound.timestampRealtime);
                glProcessor.setDisplayRotation(displayRotationDegrees);
            }
        } catch (Exception e) {
            pending.request.willNotProvideSurface();
            if (dualActiveMode && glProcessor == null) {
                mainHandler.post(() -> fallbackFromDualMode(e));
                return;
            }
            reportError(e);
            return;
        }
        recordingSize = size;
        encoderSurfaceInUse = true;
        pending.request.provideSurface(glProcessor.getCameraSurface(), cameraExecutor, result -> {
            encoderSurfaceInUse = false;
            providePendingEncoderSurface();
        });
        if (dualActiveMode) {
            dualPrimaryReady = true;
            mainHandler.post(this::completePendingDualSwitchIfReady);
            providePendingSecondarySurface();
        }
        glProcessor.onCameraSessionConfigured();
        if (!pending.bound.lensSwitch) {
            callback.onConfigured(createCameraInfo(pending.bound, size), pending.bound.cameraSwitch);
        }
        diagnostics.log("CameraX encoder input configured: size=" + size
                + ", crop=" + cropSize
                + ", cameraMode=" + activeCameraResolution
                + ", displayRotation=" + displayRotationDegrees
                + ", segmentElapsedMs=" + elapsedMs(segmentStartedNs));
        BoundCamera bound = pending.bound;
        mainHandler.post(() -> onCameraConfiguredOnMain(bound));
    }

    @NonNull
    private RoundVideoCameraController.CameraInfo createCameraInfo(
            @NonNull BoundCamera bound,
            @NonNull Size recording
    ) {
        return new RoundVideoCameraController.CameraInfo(
                bound.facing,
                activeCameraResolution,
                activeFrameRate,
                recording,
                bound.zoomSpan,
                bound.torchAvailable
        );
    }

    private void onDualSurfaceRequested(@NonNull SurfaceRequest request, @NonNull BoundCamera bound) {
        if (!active || stopping || bound.generation != bindGeneration) {
            request.willNotProvideSurface();
            return;
        }
        diagnostics.log("CameraX dual surface requested: input=" + (bound.secondaryInput ? 1 : 0)
                + ", facing=" + bound.facing
                + ", size=" + request.getResolution()
                + ", expectedFps=" + request.getExpectedFrameRate()
                + ", segmentElapsedMs=" + elapsedMs(segmentStartedNs));
        request.setTransformationInfoListener(cameraExecutor, info -> diagnostics.log(
                "CameraX dual transform: input=" + (bound.secondaryInput ? 1 : 0)
                        + ", rotation=" + info.getRotationDegrees()
                        + ", hasCameraTransform=" + info.hasCameraTransform()
                        + ", mirroring=" + info.isMirroring()
                        + ", crop=" + info.getCropRect()));
        if (bound.secondaryInput) {
            if (pendingSecondaryRequest != null) pendingSecondaryRequest.request.willNotProvideSurface();
            pendingSecondaryRequest = new PendingRequest(request, bound);
            providePendingSecondarySurface();
        } else {
            if (pendingEncoderRequest != null) pendingEncoderRequest.request.willNotProvideSurface();
            pendingEncoderRequest = new PendingRequest(request, bound);
            providePendingEncoderSurface();
        }
    }

    private void providePendingSecondarySurface() {
        PendingRequest pending = pendingSecondaryRequest;
        if (secondarySurfaceInUse || pending == null || glProcessor == null || !dualActiveMode) return;
        pendingSecondaryRequest = null;
        if (!active || stopping || pending.bound.generation != bindGeneration) {
            pending.request.willNotProvideSurface();
            return;
        }
        Size size = pending.request.getResolution();
        int cropSize = shortSide(size);
        Surface surface;
        try {
            glProcessor.configureSecondaryInput(size, cropSize, pending.bound.timestampRealtime);
            surface = glProcessor.getSecondaryCameraSurface();
            if (surface == null) throw new IllegalStateException("Secondary camera surface is unavailable");
        } catch (Exception e) {
            pending.request.willNotProvideSurface();
            mainHandler.post(() -> fallbackFromDualMode(e));
            return;
        }
        secondarySurfaceInUse = true;
        pending.request.provideSurface(surface, cameraExecutor, result -> {
            secondarySurfaceInUse = false;
            providePendingSecondarySurface();
        });
        dualSecondaryReady = true;
        diagnostics.log("CameraX dual secondary input configured: size=" + size
                + ", crop=" + cropSize
                + ", segmentElapsedMs=" + elapsedMs(segmentStartedNs));
        mainHandler.post(this::completePendingDualSwitchIfReady);
    }

    private void dropPendingRequests() {
        if (pendingEncoderRequest != null) {
            pendingEncoderRequest.request.willNotProvideSurface();
            pendingEncoderRequest = null;
        }
        if (pendingSecondaryRequest != null) {
            pendingSecondaryRequest.request.willNotProvideSurface();
            pendingSecondaryRequest = null;
        }
    }

    private void createRecordingPipeline(
            @NonNull Size inputSize,
            int cropSize,
            boolean timestampRealtime
    ) throws Exception {
        RoundVideoCodecRecorder newRecorder = new RoundVideoCodecRecorder(
                writer,
                timelineOffsetUs,
                outputSize,
                videoBitrate,
                activeFrameRate.getValue(),
                diagnostics,
                callback::onError,
                callback::onSegmentInterrupted
        );
        newRecorder.setAmplitudeListener(callback::onAmplitude);
        Surface encoderSurface = newRecorder.prepare();
        Surface previewSurface = null;
        try {
            SurfaceTexture texture = previewView.getSurfaceTexture();
            if (texture == null) throw new IllegalStateException("Preview SurfaceTexture is not available");
            int side = Math.max(1, Math.min(
                    GL_PREVIEW_SHORT_SIDE,
                    Math.min(previewView.getWidth(), previewView.getHeight())
            ));
            texture.setDefaultBufferSize(side, side);
            previewSurface = new Surface(texture);
            glProcessor = new RoundVideoGlProcessor(
                    inputSize,
                    encoderSurface,
                    previewSurface,
                    dualActiveMode,
                    outputSize,
                    cropSize,
                    timestampRealtime,
                    compositionEnabled,
                    diagnostics,
                    0,
                    newRecorder,
                    callback::onError
            );
            glProcessor.setDisplayRotation(displayRotationDegrees);
            glProcessor.setFirstFrameListener(() -> postToCameraThread(this::startRecordingAfterFirstFrame));
            glProcessor.start();
        } catch (RuntimeException e) {
            if (glProcessor != null) {
                glProcessor.stop();
                glProcessor = null;
            }
            if (previewSurface != null) previewSurface.release();
            newRecorder.stop();
            throw e;
        }
        glPreviewSurface = previewSurface;
        recorder = newRecorder;
    }

    private void startRecordingAfterFirstFrame() {
        RoundVideoCodecRecorder currentRecorder = recorder;
        if (!active || stopping || currentRecorder == null || currentRecorder.isStarted()) return;
        try {
            commonStartRecorder = currentRecorder;
            Handler handler = cameraHandler;
            if (handler != null) {
                handler.removeCallbacks(commonStartTimeoutRunnable);
                handler.postDelayed(commonStartTimeoutRunnable, COMMON_START_TIMEOUT_MS);
            }
            currentRecorder.startRecording(
                    () -> postToCameraThread(() -> startVideoAfterAudioReady(currentRecorder)),
                    () -> postToCameraThread(() -> announceRecordingStarted(currentRecorder))
            );
            diagnostics.log("CameraX first frame received; audio startup requested: segmentElapsedMs="
                    + elapsedMs(segmentStartedNs));
        } catch (RuntimeException e) {
            cancelCommonStartWait();
            reportError(e);
        }
    }

    private void startVideoAfterAudioReady(@NonNull RoundVideoCodecRecorder expectedRecorder) {
        if (!active || stopping || recorder != expectedRecorder || glProcessor == null) return;
        try {
            glProcessor.startRecording(expectedRecorder.getTimeOriginNs());
            diagnostics.log("CameraX common A/V start armed: segmentElapsedMs="
                    + elapsedMs(segmentStartedNs));
        } catch (RuntimeException e) {
            cancelCommonStartWait();
            reportError(e);
        }
    }

    private void announceRecordingStarted(@NonNull RoundVideoCodecRecorder expectedRecorder) {
        if (!active || stopping || recorder != expectedRecorder) return;
        cancelCommonStartWait();
        recordingAnnounced = true;
        diagnostics.log("CameraX common A/V start completed: segmentElapsedMs="
                + elapsedMs(segmentStartedNs));
        callback.onRecordingStarted();
    }

    private void requestRecorderStop() {
        RoundVideoCodecRecorder currentRecorder = recorder;
        if (currentRecorder == null) return;
        long stopPresentationTimeUs = currentRecorder.requestStop();
        if (glProcessor != null && stopPresentationTimeUs != Long.MAX_VALUE) {
            glProcessor.stopRecordingAt(stopPresentationTimeUs);
        }
    }

    private void awaitSurfacesReleased(long startedAtMs, @NonNull Runnable onReleased) {
        Handler handler = cameraHandler;
        boolean inUse = encoderSurfaceInUse || secondarySurfaceInUse;
        boolean timedOut = SystemClock.elapsedRealtime() - startedAtMs >= SURFACE_RELEASE_TIMEOUT_MS;
        if (inUse && !timedOut && !released && handler != null) {
            handler.postDelayed(() -> awaitSurfacesReleased(startedAtMs, onReleased), SURFACE_RELEASE_POLL_MS);
            return;
        }
        if (inUse) {
            diagnostics.log("CameraX surfaces still attached after stop: encoder=" + encoderSurfaceInUse
                    + ", secondary=" + secondarySurfaceInUse
                    + ", timedOut=" + timedOut);
        }
        onReleased.run();
    }

    private void finishStopSegment() {
        dropPendingRequests();
        releasePipeline();
        stopping = false;
        diagnostics.log("CameraX segment stopped");
        callback.onRecordingStopped();
    }

    private void releasePipeline() {
        if (glProcessor != null) {
            glProcessor.stop();
            glProcessor = null;
        }
        Surface previewSurface = glPreviewSurface;
        glPreviewSurface = null;
        if (previewSurface != null) previewSurface.release();
        dualActiveMode = false;
        dualPrimaryReady = false;
        dualSecondaryReady = false;
        RoundVideoCodecRecorder currentRecorder = recorder;
        recorder = null;
        if (currentRecorder != null) currentRecorder.stop();
    }

    private void postToCameraThread(@NonNull Runnable runnable) {
        Handler handler = cameraHandler;
        if (handler != null) handler.post(runnable);
    }

    private void cancelCommonStartWait() {
        cancelCommonStartWait(cameraHandler);
    }

    private void cancelCommonStartWait(@Nullable Handler handler) {
        if (handler != null) handler.removeCallbacks(commonStartTimeoutRunnable);
        commonStartRecorder = null;
    }

    private void reportError(@NonNull Exception error) {
        diagnostics.error("CameraX error", error);
        callback.onError(error);
    }

    private int chooseCropSize(@NonNull Size size) {
        int cropSize = shortSide(size);
        activeCameraResolution = cropSize >= outputSize * 2
                ? RoundVideoSession.CameraResolution.HIGH
                : cropSize > outputSize
                  ? RoundVideoSession.CameraResolution.MEDIUM
                  : RoundVideoSession.CameraResolution.LOW;
        return cropSize;
    }

    private static int shortSide(@NonNull Size size) {
        return Math.min(size.getWidth(), size.getHeight());
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static long elapsedMs(long startedNs) {
        return startedNs == 0
                ? -1
                : (SystemClock.elapsedRealtimeNanos() - startedNs) / 1_000_000L;
    }

    private int getDisplayRotationDegrees() {
        Display display = previewView.getDisplay();
        return display == null ? 0 : display.getRotation() * 90;
    }

    private static final class BoundCamera {
        final int generation;
        final RoundVideoSession.CameraFacing facing;
        final boolean cameraSwitch;
        final float maximumZoomRatio;
        final float baseZoomRatio;
        final float zoomSpan;
        boolean torchAvailable;
        final int sensorOrientation;
        final boolean timestampRealtime;
        final String cameraId;
        final boolean secondaryInput;
        volatile boolean lensSwitch;

        BoundCamera(
                int generation,
                @NonNull RoundVideoSession.CameraFacing facing,
                boolean cameraSwitch,
                @NonNull CameraInfo cameraInfo,
                boolean secondaryInput
        ) {
            this.generation = generation;
            this.secondaryInput = secondaryInput;
            this.facing = facing;
            this.cameraSwitch = cameraSwitch;
            Camera2CameraInfo camera2Info = Camera2CameraInfo.from(cameraInfo);
            cameraId = camera2Info.getCameraId();

            float maximumZoom = 1f;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Range<Float> range = CameraXController.getZoomRatioRange(cameraInfo);
                if (range != null) maximumZoom = range.getUpper();
            } else {
                Float value = camera2Info.getCameraCharacteristic(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);
                if (value != null) maximumZoom = value;
            }
            maximumZoomRatio = clamp(
                    maximumZoom,
                    1f,
                    facing == RoundVideoSession.CameraFacing.BACK
                            ? MAXIMUM_BACK_ZOOM_RATIO
                            : MAXIMUM_UI_ZOOM_RATIO
            );
            baseZoomRatio = CameraXController.computeBaselineZoomRatio(
                    cameraInfo,
                    facing == RoundVideoSession.CameraFacing.FRONT
            );
            zoomSpan = maximumZoomRatio / baseZoomRatio;

            torchAvailable = facing == RoundVideoSession.CameraFacing.BACK && cameraInfo.hasFlashUnit();

            Integer orientation = camera2Info.getCameraCharacteristic(CameraCharacteristics.SENSOR_ORIENTATION);
            sensorOrientation = orientation == null ? -1 : orientation;

            Integer timestampSource = camera2Info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_TIMESTAMP_SOURCE);
            timestampRealtime = timestampSource != null
                    && timestampSource == CameraCharacteristics.SENSOR_INFO_TIMESTAMP_SOURCE_REALTIME;
        }
    }

    private static final class PendingRequest {
        final SurfaceRequest request;
        final BoundCamera bound;

        PendingRequest(@NonNull SurfaceRequest request, @NonNull BoundCamera bound) {
            this.request = request;
            this.bound = bound;
        }
    }

}
