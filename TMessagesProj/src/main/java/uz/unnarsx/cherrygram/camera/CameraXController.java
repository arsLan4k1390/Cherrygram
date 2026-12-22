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
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CameraMetadata;
import android.hardware.camera2.CaptureRequest;
import android.media.MediaMetadataRetriever;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Range;
import android.util.SizeF;
import android.view.Display;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.annotation.RestrictTo;
import androidx.camera.camera2.interop.Camera2CameraControl;
import androidx.camera.camera2.interop.Camera2CameraInfo;
import androidx.camera.camera2.interop.CaptureRequestOptions;
import androidx.camera.camera2.interop.ExperimentalCamera2Interop;
import androidx.camera.core.AspectRatio;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraInfo;
import androidx.camera.core.CameraInfoUnavailableException;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ConcurrentCamera;
import androidx.camera.core.FocusMeteringAction;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.MeteringPoint;
import androidx.camera.core.MeteringPointFactory;
import androidx.camera.core.Preview;
import androidx.camera.core.UseCaseGroup;
import androidx.camera.core.ZoomState;
import androidx.camera.core.impl.utils.Exif;
import androidx.camera.core.internal.compat.workaround.ExifRotationAvailability;
import androidx.camera.core.resolutionselector.AspectRatioStrategy;
import androidx.camera.core.resolutionselector.ResolutionSelector;
import androidx.camera.core.resolutionselector.ResolutionStrategy;
import androidx.camera.extensions.ExtensionMode;
import androidx.camera.extensions.ExtensionsManager;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.video.FallbackStrategy;
import androidx.camera.video.FileOutputOptions;
import androidx.camera.video.Quality;
import androidx.camera.video.QualitySelector;
import androidx.camera.video.Recorder;
import androidx.camera.video.Recording;
import androidx.camera.video.VideoCapture;
import androidx.camera.video.VideoRecordEvent;
import androidx.camera.video.internal.muxer.MediaMuxerImpl;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LifecycleRegistry;

import com.google.common.util.concurrent.ListenableFuture;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.ImageLoader;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.camera.Size;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import uz.unnarsx.cherrygram.camera.roundvideo.VideoMessagesHelper;
import uz.unnarsx.cherrygram.core.CherrygramLogger;
import uz.unnarsx.cherrygram.core.configs.CherrygramCameraConfig;
import uz.unnarsx.cherrygram.core.firebase.crashlytics.FirebaseCrashlyticsHelper;

public class CameraXController implements CherryZoomSliderView.ZoomController {
    private static final Executor CAMERA_IO_EXECUTOR = Executors.newCachedThreadPool();

    public static final int CAMERA_NONE = 0;
    public static final int CAMERA_NIGHT = 1;
    public static final int CAMERA_HDR = 2;
    public static final int CAMERA_AUTO = 3;
    public static final int CAMERA_WIDE = 4;
    public static final int CAMERA_ASPECT_RATIO_SELECTOR = 5;

    private static final long LENS_SWITCH_TIMEOUT_MS = 2500L;
    private static final float UW_ENTER_RATIO = 0.96f;

    private static final long TORCH_FLASH_PRECAPTURE_MS = 600L;

    private static final long LENS_SETTLE_QUIET_MS = 120L;
    private static final long LENS_SETTLE_MAX_MS = 1500L;

    private boolean isFrontface;
    private boolean isInitiated = false;
    private final CameraLifecycle lifecycle;
    private ProcessCameraProvider provider;
    private Camera camera;

    private CameraSelector cameraSelector;
    private CameraXView.VideoSavedCallback videoSavedCallback;
    private boolean abandonCurrentVideo = false;
    private ImageCapture iCapture;
    private Preview previewUseCase;
    private VideoCapture<Recorder> vCapture;
    private Recording recording;
    private MeteringPointFactory meteringPointFactory;
    private final Preview.SurfaceProvider surfaceProvider;
    private ExtensionsManager extensionsManager;
    private boolean stableFPSPreviewOnly = false;
    private boolean photoCaptureOptions;
    private boolean safeCaptureOptions;
    private Range<Integer> fpsRangeOverride;
    private boolean noSupportedSurfaceCombinationWorkaround = false;

    private int selectedEffect = CAMERA_NONE;

    private final Preview.SurfaceProvider frontProvider;
    private final Preview.SurfaceProvider backProvider;
    private Camera frontConcurrentCamera;
    private Camera backConcurrentCamera;
    private VideoCapture<Recorder> vCaptureFront;
    private VideoCapture<Recorder> vCaptureBack;
    private Context appContext;
    private Consumer<Float> zoomAppliedListener;
    private int zoomRequestGeneration = 0;
    private Runnable zoomSettledListener;

    private boolean baselineSettledOnce;

    private boolean ultraWideStartAllowed = true;

    private float keptZoomRatio = -1f;

    private boolean torchStrengthApplied;
    private Camera breakpointsCamera;
    private float[] lensBreakpoints;
    private Camera switchRatiosCamera;
    private float[] lensSwitchRatios;
    private boolean breakpointsSmart;
    private boolean switchRatiosSmart;

    private float zoomTarget = Float.NaN;
    private CameraXUtils.UltraWideInfo virtualUw;
    private float mainMaxZoom = 1f;
    private boolean onUltraWide;
    private boolean lensSwitching;
    private float pendingVirtualZoom = Float.NaN;
    private Runnable onLensSwitchStarted;
    private LensSwitcher lensSwitcher;
    private float lastRearFlashIntensity;
    private float lastExposureValue = Float.NaN;
    private Boolean forcedStartUltraWide;
    private String externalTorchCameraId;
    private int pendingExternalTorchLevel = -1;
    private CameraManager.TorchCallback externalTorchCallback;

    private Runnable onLensSwitchFinished;
    private boolean lensBound;

    private Runnable onLensSettled;
    private final ArrayList<LensSwitchListener> lensSwitchListeners = new ArrayList<>();
    private boolean awaitingLensSettle;
    private int lensSettleGeneration;
    private final Runnable lensSettleCap = this::fireLensSettled;
    private final Runnable lensSwitchTimeout = () -> {
        if (lensSwitching) {
            CherrygramLogger.d("CherryCam", () -> "Lens switch timed out");
            finishLensSwitch();
        }
    };

    public float oldZoomSelection = 0F;
    private float currentZoom;
    private float targetZoom;

    private final Runnable zoomUpdater = new Runnable() {
        @Override
        public void run() {
            if (camera == null) {
                return;
            }

            currentZoom += (targetZoom - currentZoom) * 0.10f;

            if (Math.abs(targetZoom - currentZoom) < 0.001f) {
                currentZoom = targetZoom;
            }

            camera.getCameraControl().setLinearZoom(currentZoom);

            if (currentZoom != targetZoom) {
                AndroidUtilities.runOnUIThread(this, 16);
            }
        }
    };

    public CameraXController(CameraLifecycle lifecycle, MeteringPointFactory factory, Preview.SurfaceProvider surfaceProvider) {
        this.lifecycle = lifecycle;
        this.meteringPointFactory = factory;
        this.surfaceProvider = surfaceProvider;
        this.frontProvider = null;
        this.backProvider = null;
    }

    public CameraXController(
            CameraLifecycle lifecycle,
            MeteringPointFactory factory,
            Preview.SurfaceProvider frontProvider,
            Preview.SurfaceProvider backProvider
    ) {
        this.lifecycle = lifecycle;
        this.meteringPointFactory = factory;
        this.frontProvider = frontProvider;
        this.backProvider = backProvider;
        this.surfaceProvider = isFrontface ? frontProvider : backProvider;
    }

    public void setOnZoomAppliedListener(Consumer<Float> listener) {
        this.zoomAppliedListener = listener;
    }

    public boolean isInitiated() {
        return isInitiated;
    }

    public void setFrontFace(boolean isFrontFace) {
        Camera outgoingCamera = camera;
        boolean outgoingWasFront = this.isFrontface;
        this.isFrontface = isFrontFace;
        if (frontConcurrentCamera != null && backConcurrentCamera != null) {
            camera = isFrontface ? frontConcurrentCamera : backConcurrentCamera;
            vCapture = isFrontface ? vCaptureFront : vCaptureBack;

            resetZoomAnimation();

            if (outgoingCamera != null) {
                applyBaselineZoom(outgoingCamera, outgoingWasFront, false);
            }

            applyBaselineZoom(camera, isFrontface, true);
        }
    }

    public boolean isFrontface() {
        return isFrontface;
    }

    public void setUltraWideStartAllowed(boolean allowed) {
        ultraWideStartAllowed = allowed;
    }

    public void setStableFPSPreviewOnly(boolean isEnabled) {
        stableFPSPreviewOnly = isEnabled;
    }

    public void initCamera(Context context, boolean isInitialFrontface, Runnable onPreInit) {
        this.appContext = context;
        this.isFrontface = isInitialFrontface;
        ListenableFuture<ProcessCameraProvider> providerFtr = ProcessCameraProvider.getInstance(context);
        providerFtr.addListener(
                () -> {
                    try {
                        provider = providerFtr.get();
                        ListenableFuture<ExtensionsManager> extensionFuture = ExtensionsManager.getInstanceAsync(context, provider);
                        extensionFuture.addListener(() -> {
                            try {
                                extensionsManager = extensionFuture.get();
                                detectVirtualUltraWide();
                                bindUseCases();
                                keptZoomRatio = -1f;
                                if (lensSwitching) {
                                    lensBound = true;
                                    applyZoomToBoundLens(pendingVirtualZoom);
                                }
                                lifecycle.start();
                                onPreInit.run();
                                isInitiated = true;
                            } catch (ExecutionException | InterruptedException e) {
                                CherrygramLogger.e(e);
                            }
                        }, ContextCompat.getMainExecutor(context));
                    } catch (ExecutionException | InterruptedException e) {
                        CherrygramLogger.e(e);
                    }
                }, ContextCompat.getMainExecutor(context)
        );
    }

    public void setCameraEffect(@EffectFacing int effect) {
        selectedEffect = effect;
        onUltraWide = startsOnUltraWide();
        bindUseCases();
    }

    public int getCameraEffect() {
        return selectedEffect;
    }

    public void switchCamera() {
        isFrontface = !isFrontface;
        onUltraWide = startsOnUltraWide();
        bindUseCases();
    }

    public void closeCamera() {
        turnOffExternalTorch();
        unregisterExternalTorchCallback();
        if (provider != null) provider.unbindAll();
        if (lifecycle != null) lifecycle.stop();
    }

    public void clearConcurrentCameras() {
        this.frontConcurrentCamera = null;
        this.backConcurrentCamera = null;
        this.vCaptureFront = null;
        this.vCaptureBack = null;
        this.isInitiated = false;
    }

    public void attachCamera(Context context, Camera boundCamera, boolean isFrontFace) {
        this.appContext = context;
        this.camera = boundCamera;
        this.isFrontface = isFrontFace;
        photoCaptureOptions = false;
        resetZoomAnimation();
        baselineSettledOnce = false;
        torchStrengthApplied = false;
        if (safeCaptureOptions) {
            clearCaptureOptions(boundCamera);
        } else if (useCaptureRequestOptions()) {
            try {
                applyCaptureRequestOptions(0);
            } catch (Exception e) {
                CherrygramLogger.e(e);
            }
        }
        if (lensSwitching) {
            lensBound = true;
            applyZoomToBoundLens(pendingVirtualZoom);
        }
    }

    public void setCaptureOptionsPolicy(boolean safe, @Nullable Range<Integer> fpsRange) {
        safeCaptureOptions = safe;
        fpsRangeOverride = fpsRange;
    }

    @OptIn(markerClass = ExperimentalCamera2Interop.class)
    private void clearCaptureOptions(Camera target) {
        try {
            Camera2CameraControl.from(target.getCameraControl()).clearCaptureRequestOptions();
        } catch (Exception e) {
            CherrygramLogger.e(e);
        }
    }

    public void detachCamera() {
        turnOffExternalTorch();
        unregisterExternalTorchCallback();
        this.camera = null;
        resetZoomAnimation();
        baselineSettledOnce = false;
        torchStrengthApplied = false;
    }

    public void notifyZoomSettled() {
        if (lensSwitching) {
            finishLensSwitch();
            return;
        }
        baselineSettledOnce = true;
        if (zoomSettledListener != null) zoomSettledListener.run();
    }

    private void resetZoomAnimation() {
        AndroidUtilities.cancelRunOnUIThread(zoomUpdater);
        currentZoom = 0f;
        targetZoom = 0f;
        oldZoomSelection = 0f;
    }

    public void setMeteringPointFactory(MeteringPointFactory factory) {
        this.meteringPointFactory = factory;
    }

    @SuppressLint("RestrictedApi")
    public boolean hasFrontFaceCamera() {
        if (provider == null) {
            return false;
        }
        try {
            return provider.hasCamera(new CameraSelector.Builder().requireLensFacing(CameraSelector.LENS_FACING_FRONT).build());
        } catch (CameraInfoUnavailableException e) {
            return false;
        }
    }

    @SuppressLint("RestrictedApi")
    public static boolean hasGoodCamera(Context context) {
        return context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY);
    }

    public int setNextFlashMode() {
        if (iCapture == null) {
            return ImageCapture.FLASH_MODE_OFF;
        }

        int currentMode = iCapture.getFlashMode();
        int nextMode;

        if (currentMode == ImageCapture.FLASH_MODE_AUTO) {
            nextMode = ImageCapture.FLASH_MODE_ON;
        } else if (currentMode == ImageCapture.FLASH_MODE_ON) {
            nextMode = ImageCapture.FLASH_MODE_OFF;
        } else {
            nextMode = ImageCapture.FLASH_MODE_AUTO;
        }

        iCapture.setFlashMode(nextMode);
        return nextMode;
    }

    public int getCurrentFlashMode() {
        return iCapture != null ? iCapture.getFlashMode() : ImageCapture.FLASH_MODE_OFF;
    }

    public boolean isFlashAvailable() {
        if (camera == null) return false;
        return camera.getCameraInfo().hasFlashUnit() || canUseExternalTorch();
    }

    public void setTorchEnabled(boolean enabled) {
        if (canUseExternalTorch()) {
            setExternalTorch(enabled, 0);
            return;
        }
        if (isFlashAvailable()) {
            final ListenableFuture<Void> future = camera.getCameraControl().enableTorch(enabled);
            future.addListener(() -> {
                try {
                    future.get();
                } catch (Exception e) {
                    CherrygramLogger.e(() -> "Camera torch " + enabled + " failed: " + e);
                }
            }, CAMERA_IO_EXECUTOR);
        }
    }

    private boolean canUseExternalTorch() {
        return camera != null && !isFrontface && isVirtualUwActive() && onUltraWide
                && virtualUw.mainHasFlash && !camera.getCameraInfo().hasFlashUnit();
    }

    private void setExternalTorch(boolean on, int level) {
        if (appContext == null) return;
        final String id = on ? (virtualUw != null ? virtualUw.mainCameraId : null) : externalTorchCameraId;
        pendingExternalTorchLevel = -1;
        if (id == null) return;
        try {
            CameraManager manager = (CameraManager) appContext.getSystemService(Context.CAMERA_SERVICE);
            if (on && level > 1 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && virtualUw.mainMaxTorchStrength > 1) {
                manager.turnOnTorchWithStrengthLevel(id, Math.min(level, virtualUw.mainMaxTorchStrength));
            } else {
                manager.setTorchMode(id, on);
            }
            externalTorchCameraId = on ? id : null;
            CherrygramLogger.d("CherryCam", () -> "Main-module torch on the ultra-wide: on=" + on + ", level=" + level);
        } catch (Exception e) {
            CherrygramLogger.e(() -> "Main-module torch failed: " + e);
            if (on) {
                retryExternalTorchWhenFree(level);
            } else {
                externalTorchCameraId = null;
            }
        }
    }

    private void retryExternalTorchWhenFree(int level) {
        pendingExternalTorchLevel = level;
        if (externalTorchCallback != null || appContext == null) return;
        externalTorchCallback = new CameraManager.TorchCallback() {
            @Override
            public void onTorchModeChanged(@NonNull String cameraId, boolean enabled) {
                final int pending = pendingExternalTorchLevel;
                if (pending < 0 || enabled || virtualUw == null || !cameraId.equals(virtualUw.mainCameraId)) return;
                if (!canUseExternalTorch()) {
                    pendingExternalTorchLevel = -1;
                    return;
                }
                CherrygramLogger.d("CherryCam", () -> "Main-module torch is free again, lighting it");
                setExternalTorch(true, pending);
            }
        };
        try {
            CameraManager manager = (CameraManager) appContext.getSystemService(Context.CAMERA_SERVICE);
            manager.registerTorchCallback(externalTorchCallback, new Handler(Looper.getMainLooper()));
        } catch (Exception e) {
            CherrygramLogger.e(e);
            externalTorchCallback = null;
        }
    }

    private void unregisterExternalTorchCallback() {
        pendingExternalTorchLevel = -1;
        if (externalTorchCallback == null || appContext == null) return;
        try {
            CameraManager manager = (CameraManager) appContext.getSystemService(Context.CAMERA_SERVICE);
            manager.unregisterTorchCallback(externalTorchCallback);
        } catch (Exception e) {
            CherrygramLogger.e(e);
        }
        externalTorchCallback = null;
    }

    private void handOverExternalTorchToMain() {
        externalTorchCameraId = null;
        pendingExternalTorchLevel = -1;
    }

    private void setExternalTorchIntensity(float value) {
        if (value <= 0.05f) {
            setExternalTorch(false, 0);
            return;
        }
        final int max = virtualUw.mainMaxTorchStrength;
        setExternalTorch(true, max > 1 ? Math.max(1, (int) (value * max)) : 0);
    }

    private void turnOffExternalTorch() {
        pendingExternalTorchLevel = -1;
        if (externalTorchCameraId != null) setExternalTorch(false, 0);
    }

    @OptIn(markerClass = ExperimentalCamera2Interop.class)
    public int getMaxTorchStrength() {
        if (canUseExternalTorch()) return Math.max(1, virtualUw.mainMaxTorchStrength);
        return camera == null ? 1 : getMaxTorchStrength(camera.getCameraInfo());
    }

    @OptIn(markerClass = ExperimentalCamera2Interop.class)
    public static int getMaxTorchStrength(CameraInfo cameraInfo) {
        if (cameraInfo == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return 1;

        try {
            Camera2CameraInfo info = Camera2CameraInfo.from(cameraInfo);

            Integer max = info.getCameraCharacteristic(
                    CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL
            );

            return max != null ? max : 1;
        } catch (Exception e) {
            CherrygramLogger.e(e);
            return 1;
        }
    }

    public void setRearFlashIntensity(float value) {
        lastRearFlashIntensity = value;
        if (camera == null) return;

        if (canUseExternalTorch()) {
            setExternalTorchIntensity(value);
            return;
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            setTorchEnabled(value >= 0.05f);
            return;
        }

        if (value <= 0.05f) {
            clearTorchStrength();
            setTorchEnabled(false);
            return;
        }

        int max = getMaxTorchStrength();
        int level = Math.max(1, (int) (value * max));

        setTorchEnabled(true);
        setTorchStrength(level);
    }

    @OptIn(markerClass = ExperimentalCamera2Interop.class)
    private void setTorchStrength(int level) {
        if (camera == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return;
        if (getMaxTorchStrength() <= 1) return;

        try {
            applyCaptureRequestOptions(level);
            torchStrengthApplied = true;
        } catch (Exception e) {
            CherrygramLogger.e(e);
        }
    }

    @OptIn(markerClass = ExperimentalCamera2Interop.class)
    public void clearTorchStrength() {
        if (camera == null || !torchStrengthApplied || Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return;

        try {
            applyCaptureRequestOptions(0);
            torchStrengthApplied = false;
        } catch (Exception e) {
            CherrygramLogger.e(e);
        }
    }

    public boolean isAvailableHdrMode() {
        if (extensionsManager != null) {
            try {
                return extensionsManager.isExtensionAvailable(cameraSelector, ExtensionMode.HDR);
            } catch (Exception e) {
                CherrygramLogger.e(e);
                return false;
            }
        } else {
            return false;
        }
    }

    public boolean isAvailableNightMode() {
        if (extensionsManager != null) {
            try {
                return extensionsManager.isExtensionAvailable(cameraSelector, ExtensionMode.NIGHT);
            } catch (Exception e) {
                CherrygramLogger.e(e);
                return false;
            }
        } else {
            return false;
        }
    }

    public boolean isAvailableWideMode() {
        if (provider != null && virtualUw == null) {
            return CameraXUtils.isWideAngleAvailable(provider);
        } else {
            return false;
        }
    }

    public boolean isAvailableAutoMode() {
        if (extensionsManager != null) {
            try {
                return extensionsManager.isExtensionAvailable(cameraSelector, ExtensionMode.AUTO);
            } catch (Exception e) {
                CherrygramLogger.e(e);
                return false;
            }
        } else {
            return false;
        }
    }

    @Nullable
    private static Integer getAspectRatio() {
        int cfg = CherrygramCameraConfig.INSTANCE.getCameraAspectRatio();

        if (cfg == CherrygramCameraConfig.Camera1to1) {
            return null;
        } else if (cfg == CherrygramCameraConfig.Camera4to3) {
            return AspectRatio.RATIO_4_3;
        } else if (cfg == CherrygramCameraConfig.Camera16to9) {
            return AspectRatio.RATIO_16_9;
        } else {
            return AspectRatio.RATIO_DEFAULT;
        }
    }

    public static ResolutionSelector createPreviewResolutionSelector() {
        Integer aspect = getAspectRatio();
        if (aspect != null) {
            return new ResolutionSelector.Builder()
                    .setAspectRatioStrategy(new AspectRatioStrategy(aspect, AspectRatioStrategy.FALLBACK_RULE_NONE))
                    .build();
        }
        return new ResolutionSelector.Builder()
                .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                .setResolutionFilter((sizes, rotationDegrees) -> {
                    List<android.util.Size> out = new ArrayList<>();
                    for (android.util.Size s : sizes) {
                        if (s.getWidth() == s.getHeight()) {
                            out.add(s);
                        }
                    }
                    return out.isEmpty() ? sizes : out;
                }).build();
    }

    @SuppressLint("RestrictedApi")
    public static VideoCapture<Recorder> createSettingsVideoCapture() {
        Quality quality = CameraXUtils.getVideoQuality();
        QualitySelector selector = QualitySelector.from(quality, FallbackStrategy.higherQualityOrLowerThan(quality));
        Recorder.Builder recorder = new Recorder.Builder()
                .setMuxerFactory(format -> new MediaMuxerImpl())
                .setQualitySelector(selector);

        Integer aspect = getAspectRatio();
        if (aspect != null) {
            recorder.setAspectRatio(aspect);
        }

        return VideoCapture.withOutput(recorder.build());
    }

    public void bindUseCasesKeepingZoom() {
        keptZoomRatio = camera != null ? getZoomRatio() : -1f;
        try {
            bindUseCases();
        } finally {
            keptZoomRatio = -1f;
        }
    }

    @SuppressLint({"RestrictedApi", "UnsafeExperimentalUsageError", "UnsafeOptInUsageError"})
    public void bindUseCases() {
        if (provider == null) return;
        if (externalTorchCameraId != null && !(isVirtualUwActive() && onUltraWide)) {
            turnOffExternalTorch();
        }

        if (useDualCameraX() && stableFPSPreviewOnly) {
            bindDualCameraUseCases();
        } else {
            bindSingleCameraUseCase();
        }
    }

    @OptIn(markerClass = ExperimentalCamera2Interop.class)
    @SuppressLint("UnsafeOptInUsageError")
    private void bindDualCameraUseCases() {
        photoCaptureOptions = false;
        provider.unbindAll();
        frontConcurrentCamera = null;
        backConcurrentCamera = null;
        vCaptureFront = null;
        vCaptureBack = null;
        iCapture = null;

        try {
            Preview previewFront = createPreview();
            VideoCapture<Recorder> newVCaptureFront = createVideoCapture();
            previewFront.setSurfaceProvider(frontProvider);

            ConcurrentCamera.SingleCameraConfig frontConfig = new ConcurrentCamera.SingleCameraConfig(
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    new UseCaseGroup.Builder().addUseCase(previewFront).addUseCase(newVCaptureFront).build(),
                    lifecycle
            );

            Preview previewBack = createPreview();
            VideoCapture<Recorder> newVCaptureBack = createVideoCapture();
            previewBack.setSurfaceProvider(backProvider);

            ConcurrentCamera.SingleCameraConfig backConfig = new ConcurrentCamera.SingleCameraConfig(
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    new UseCaseGroup.Builder().addUseCase(previewBack).addUseCase(newVCaptureBack).build(),
                    lifecycle
            );

            ConcurrentCamera concurrent = provider.bindToLifecycle(Arrays.asList(frontConfig, backConfig));
            List<Camera> boundCameras = concurrent.getCameras();

            for (Camera cam : boundCameras) {
                Integer lensFacing = Camera2CameraInfo.from(cam.getCameraInfo()).getCameraCharacteristic(CameraCharacteristics.LENS_FACING);
                if (lensFacing != null && lensFacing == CameraMetadata.LENS_FACING_FRONT) {
                    frontConcurrentCamera = cam;
                } else {
                    backConcurrentCamera = cam;
                }
            }

            if (frontConcurrentCamera == null || backConcurrentCamera == null) {
                throw new UnsupportedOperationException("Could not resolve front/back cameras from ConcurrentCamera by LENS_FACING");
            }

            vCaptureFront = newVCaptureFront;
            vCaptureBack = newVCaptureBack;

            camera = isFrontface ? frontConcurrentCamera : backConcurrentCamera;
            vCapture = isFrontface ? vCaptureFront : vCaptureBack;

            if (useCaptureRequestOptions()) {
                Camera2CameraControl cameraControl = Camera2CameraControl.from(camera.getCameraControl());
                cameraControl.setCaptureRequestOptions(buildCaptureRequestOptions(isFrontface));
            }

            applyBaselineZoom(frontConcurrentCamera, true, isFrontface);
            applyBaselineZoom(backConcurrentCamera, false, !isFrontface);
            if (false) throw new UnsupportedOperationException("Manual test: Concurrent camera is not supported");
        } catch (UnsupportedOperationException e) {
            fallbackToSingleCamera("Concurrent camera is not supported on this device. ", e);
        } catch (Exception e) {
            fallbackToSingleCamera("Unknown error during binding concurrent camera: ", e);
        }
    }

    private void fallbackToSingleCamera(String errorText, Exception e) {
        CherrygramLogger.e(() -> errorText + e);
        CherrygramCameraConfig.INSTANCE.setUseDualCamera(false);

        AndroidUtilities.runOnUIThread(() -> {
            Toast.makeText(ApplicationLoader.applicationContext, errorText, Toast.LENGTH_LONG).show();
            NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(NotificationCenter.cgDestroyCameraX);
        });
    }

    private Preview createPreview() {
        Preview.Builder builder = new Preview.Builder();
        builder.setTargetRotation(getDisplayOrientation());

        int cfg = CherrygramCameraConfig.INSTANCE.getCameraAspectRatio();

        ResolutionSelector.Builder selectorBuilder = new ResolutionSelector.Builder();

        if (cfg == CherrygramCameraConfig.Camera1to1) {
            ResolutionSelector selector = new ResolutionSelector.Builder()
                    .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                    .setResolutionFilter((sizes, rotationDegrees) -> {
                        List<android.util.Size> out = new ArrayList<>();
                        for (android.util.Size s : sizes) {
                            if (s.getWidth() == s.getHeight()) out.add(s);
                        }
                        return out.isEmpty() ? sizes : out;
                    }).build();
            builder.setResolutionSelector(selector);
        } else {
            int aspectInt = AspectRatio.RATIO_DEFAULT;
            if (cfg == CherrygramCameraConfig.Camera4to3) {
                aspectInt = AspectRatio.RATIO_4_3;
            } else if (cfg == CherrygramCameraConfig.Camera16to9) {
                aspectInt = AspectRatio.RATIO_16_9;
            }

            selectorBuilder.setAspectRatioStrategy(new AspectRatioStrategy(
                    aspectInt,
                    AspectRatioStrategy.FALLBACK_RULE_NONE
            ));
            builder.setResolutionSelector(selectorBuilder.build());
        }

        builder.setTargetFrameRate(VideoMessagesHelper.getCameraXFpsRange());

        return builder.build();
    }

    private VideoCapture<Recorder> createVideoCapture() {
        return createVideoCapture(CameraXUtils.getVideoQuality());
    }

    public static VideoCapture<Recorder> createVideoCapture(Quality quality) {
        QualitySelector selector = QualitySelector.from(quality, FallbackStrategy.higherQualityOrLowerThan(quality));

        Recorder recorder = new Recorder.Builder()
                .setQualitySelector(selector)
                .build();

        return VideoCapture.withOutput(recorder);
    }

    @SuppressLint({"RestrictedApi", "UnsafeExperimentalUsageError", "UnsafeOptInUsageError"})
    public void bindSingleCameraUseCase() {
        if (provider == null) return;
        photoCaptureOptions = !stableFPSPreviewOnly;

        int targetRotation = getDisplayOrientation();

        Preview.Builder previewBuilder = new Preview.Builder();
        previewBuilder.setTargetRotation(targetRotation);
        ResolutionSelector resolutionSelector = createPreviewResolutionSelector();
        previewBuilder.setResolutionSelector(resolutionSelector);

        previewBuilder.setTargetFrameRate(VideoMessagesHelper.getCameraXFpsRange());

        if (!isFrontface && selectedEffect == CAMERA_WIDE) {
            cameraSelector = CameraXUtils.getDefaultWideAngleCamera(provider);
        } else if (isVirtualUwActive() && onUltraWide) {
            cameraSelector = CameraXUtils.selectorForId(virtualUw.cameraId);
        } else {
            cameraSelector = isFrontface ? CameraSelector.DEFAULT_FRONT_CAMERA : CameraSelector.DEFAULT_BACK_CAMERA;
        }

        int extensionMode = isFrontface ? (CherrygramCameraConfig.INSTANCE.getBokehEffect() ? ExtensionMode.BOKEH : ExtensionMode.NONE) : switch (selectedEffect) {
            case CAMERA_NIGHT -> ExtensionMode.NIGHT;
            case CAMERA_HDR -> ExtensionMode.HDR;
            case CAMERA_AUTO -> ExtensionMode.AUTO;
            default -> ExtensionMode.NONE;
        };

        try {
            cameraSelector = extensionsManager.getExtensionEnabledCameraSelector(cameraSelector, extensionMode);
        } catch (Exception e) {
            CherrygramCameraConfig.INSTANCE.setBokehEffect(false);
            FirebaseCrashlyticsHelper.INSTANCE.logAsNonFatal(e);
            cameraSelector = extensionsManager.getExtensionEnabledCameraSelector(cameraSelector, ExtensionMode.NONE);
        }

        vCapture = createSettingsVideoCapture();

        ImageCapture.Builder iCaptureBuilder = new ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                .setTargetRotation(getDisplayOrientation())
                .setResolutionSelector(resolutionSelector);

        provider.unbindAll();
        previewUseCase = previewBuilder.build();
        previewUseCase.setSurfaceProvider(surfaceProvider);

        if (lifecycle.getLifecycle().getCurrentState() == Lifecycle.State.DESTROYED) return;
        if (stableFPSPreviewOnly) {
            try {
                camera = provider.bindToLifecycle(lifecycle, cameraSelector, previewUseCase, vCapture);
            } catch (Exception e) {
                if (handleUltraWideBindFailure(e)) return;
                CherrygramCameraConfig.INSTANCE.setBokehEffect(false);
                FirebaseCrashlyticsHelper.INSTANCE.logAsNonFatal(e);
            }

            if (useCaptureRequestOptions()) {
                Camera2CameraControl cameraControl = Camera2CameraControl.from(camera.getCameraControl());
                cameraControl.setCaptureRequestOptions(buildCaptureRequestOptions(isFrontface));
            }
        } else {
            if (iCapture != null) {
                iCaptureBuilder.setFlashMode(iCapture.getFlashMode());
            }
            iCapture = iCaptureBuilder.build();
            boolean bound = false;
            Exception bindError = null;
            try {
                camera = provider.bindToLifecycle(lifecycle, cameraSelector, previewUseCase, vCapture, iCapture);
                noSupportedSurfaceCombinationWorkaround = false;
                bound = true;
            } catch (IllegalArgumentException e) {
                FirebaseCrashlyticsHelper.INSTANCE.logAsNonFatal(e);
                noSupportedSurfaceCombinationWorkaround = true;
                bindError = e;
                try {
                    camera = provider.bindToLifecycle(lifecycle, cameraSelector, previewUseCase, iCapture);
                    bound = true;
                } catch (IllegalArgumentException e2) {
                    bindError = e2;
                }
            }
            if (!bound && handleUltraWideBindFailure(bindError)) return;
            if (camera != null && extensionMode == ExtensionMode.NONE && useCaptureRequestOptions()) {
                try {
                    Camera2CameraControl.from(camera.getCameraControl()).setCaptureRequestOptions(buildCaptureRequestOptions(isFrontface));
                } catch (Exception e) {
                    CherrygramLogger.e(e);
                }
            }
        }
        checkUltraWideZoom();
    }

    private void checkUltraWideZoom() {
        if (camera == null) return;
        applyBaselineZoom(camera, isFrontface, true);
    }

    @OptIn(markerClass = ExperimentalCamera2Interop.class)
    @SuppressLint("UnsafeOptInUsageError")
    public static float computeBaselineZoomRatio(CameraInfo cameraInfo, boolean isFront) {
        if (!CherrygramCameraConfig.INSTANCE.getStartFromUltraWideCam() || isFront) return 1.0f;

        float minZoom = 1.0f;
        try {
            Range<Float> zoomRange = getZoomRatioRange(cameraInfo);
            if (zoomRange != null) {
                minZoom = zoomRange.getLower();
            }
        } catch (Exception e) {
            CherrygramLogger.e(e);
        }

        return Math.min(minZoom, 1.0f);
    }

    @Nullable
    @OptIn(markerClass = ExperimentalCamera2Interop.class)
    @SuppressLint("UnsafeOptInUsageError")
    public static Range<Float> getZoomRatioRange(CameraInfo cameraInfo) {
        if (cameraInfo == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null;
        return Camera2CameraInfo.from(cameraInfo)
                .getCameraCharacteristic(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE);
    }

    public void setOnZoomSettledListener(Runnable listener) {
        this.zoomSettledListener = listener;
        if (baselineSettledOnce && listener != null) {
            listener.run();
        }
    }

    private void applyBaselineZoom(Camera cam, boolean isFront, boolean notify) {
        if (cam == null) return;

        float target;
        if (notify && keptZoomRatio > 0f) {
            final float kept = isVirtualUwActive() ? toPhysical(keptZoomRatio) : keptZoomRatio;
            final Range<Float> range = getZoomRatioRange(cam.getCameraInfo());
            target = range != null ? Math.max(range.getLower(), Math.min(range.getUpper(), kept)) : kept;
        } else {
            target = ultraWideStartAllowed ? computeBaselineZoomRatio(cam.getCameraInfo(), isFront) : 1.0f;
        }
        ZoomState state = cam.getCameraInfo().getZoomState().getValue();
        float currentRatio = state != null ? state.getZoomRatio() : target;

        if (Math.abs(currentRatio - target) < 0.01f) {
            if (lensSwitching) {
                if (notify) finishLensSwitch();
                return;
            }
            if (notify && zoomAppliedListener != null && state != null) {
                zoomAppliedListener.accept(state.getLinearZoom());
            }
            baselineSettledOnce = true;
            if (zoomSettledListener != null) zoomSettledListener.run();
            return;
        }

        CherrygramLogger.d("CherryCam", () -> "Applying Zoom: " + target);

        final int requestId = ++zoomRequestGeneration;
        final Camera boundCamera = cam;

        ListenableFuture<Void> future = cam.getCameraControl().setZoomRatio(target);
        if (!notify) return;

        future.addListener(() -> {
            if (boundCamera != camera || requestId != zoomRequestGeneration) return;
            if (lensSwitching) {
                finishLensSwitch();
                return;
            }
            if (zoomAppliedListener != null) {
                ZoomState finalState = boundCamera.getCameraInfo().getZoomState().getValue();
                zoomAppliedListener.accept(finalState != null ? finalState.getLinearZoom() : 0f);
            }
            baselineSettledOnce = true;
            if (zoomSettledListener != null) zoomSettledListener.run();
        }, appContext != null ? ContextCompat.getMainExecutor(appContext) : Runnable::run);
    }

    @OptIn(markerClass = ExperimentalCamera2Interop.class)
    @SuppressLint({"UnsafeExperimentalUsageError", "RestrictedApi"})
    public CaptureRequestOptions buildCaptureRequestOptions(boolean isFrontface) {
        return newCaptureRequestOptionsBuilder(isFrontface).build();
    }

    @OptIn(markerClass = ExperimentalCamera2Interop.class)
    @SuppressLint({"UnsafeExperimentalUsageError", "RestrictedApi"})
    public CaptureRequestOptions.Builder newCaptureRequestOptionsBuilder(boolean isFrontface) {
        CaptureRequestOptions.Builder builder = new CaptureRequestOptions.Builder();
        if (safeCaptureOptions) return builder;

        if (CherrygramCameraConfig.INSTANCE.getOpticalStabilisation()) {
            builder.setCaptureRequestOption(
                    CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,
                    CameraMetadata.LENS_OPTICAL_STABILIZATION_MODE_ON
            );
        }

        if (CherrygramCameraConfig.INSTANCE.getVideoStabilisation()) {
            builder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                    CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_ON
            );
        }

        if (CherrygramCameraConfig.INSTANCE.getContinuousAutofocus()) {
            builder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AF_MODE,
                    photoCaptureOptions ? CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_PICTURE : CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_VIDEO
            );
        }

        if (CherrygramCameraConfig.INSTANCE.getNoiceReduction()) {
            builder.setCaptureRequestOption(
                    CaptureRequest.NOISE_REDUCTION_MODE,
                    CameraMetadata.NOISE_REDUCTION_MODE_FAST
            );
        }

        if (CherrygramCameraConfig.INSTANCE.getFaceDetection()) {
            builder.setCaptureRequestOption(
                    CaptureRequest.STATISTICS_FACE_DETECT_MODE,
                    SharedConfig.getDevicePerformanceClass() >= SharedConfig.PERFORMANCE_CLASS_AVERAGE && isFrontface ? CaptureRequest.STATISTICS_FACE_DETECT_MODE_FULL : CaptureRequest.STATISTICS_FACE_DETECT_MODE_SIMPLE
            );
        }

        if (!photoCaptureOptions) {
            builder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,
                    fpsRangeOverride != null ? fpsRangeOverride : VideoMessagesHelper.getCameraXFpsRange()
            );
        }

        return builder;
    }

    @OptIn(markerClass = ExperimentalCamera2Interop.class)
    @SuppressLint({"UnsafeExperimentalUsageError", "RestrictedApi"})
    public void applyCaptureRequestOptions(int torchStrengthLevel) {
        if (camera == null) return;
        applyCaptureRequestOptions(camera, isFrontface, torchStrengthLevel);
    }

    @OptIn(markerClass = ExperimentalCamera2Interop.class)
    @SuppressLint({"UnsafeExperimentalUsageError", "RestrictedApi"})
    public void applyCaptureRequestOptions(Camera target, boolean isFront, int torchStrengthLevel) {
        CaptureRequestOptions.Builder builder = newCaptureRequestOptionsBuilder(isFront);
        if (torchStrengthLevel > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            builder.setCaptureRequestOption(CaptureRequest.FLASH_MODE, CameraMetadata.FLASH_MODE_TORCH);
            builder.setCaptureRequestOption(CaptureRequest.FLASH_STRENGTH_LEVEL, torchStrengthLevel);
        }
        Camera2CameraControl.from(target.getCameraControl()).setCaptureRequestOptions(builder.build());
    }

    public boolean useCaptureRequestOptions() {
        if (safeCaptureOptions) return false;
        return CherrygramCameraConfig.INSTANCE.getOpticalStabilisation() || CherrygramCameraConfig.INSTANCE.getVideoStabilisation()
                || CherrygramCameraConfig.INSTANCE.getContinuousAutofocus()
                || CherrygramCameraConfig.INSTANCE.getNoiceReduction()
                || CherrygramCameraConfig.INSTANCE.getFaceDetection()
                || !photoCaptureOptions && VideoMessagesHelper.isCamera60Fps();
    }

    public boolean useDualCameraX() {
        return CherrygramCameraConfig.INSTANCE.getUseDualCamera();
    }

    public void setZoom(float value) {
        if (camera == null) {
            return;
        }

        ZoomState zoomState = camera.getCameraInfo().getZoomState().getValue();

        if (Math.abs(currentZoom - targetZoom) < 0.001f && zoomState != null) {
            currentZoom = zoomState.getLinearZoom();
        }

        targetZoom = value;

        AndroidUtilities.cancelRunOnUIThread(zoomUpdater);
        AndroidUtilities.runOnUIThread(zoomUpdater);
    }

    public float resetZoom() {
        if (camera == null) {
            return 0.0f;
        }

        resetZoomAnimation();

        camera.getCameraControl().setLinearZoom(0f);

        return 0f;
    }

    public boolean isCameraReady() {
        return camera != null;
    }

    public float getZoomRatio() {
        final float ratio = getPhysicalZoomRatio();
        return isVirtualUwActive() && onUltraWide ? ratio * virtualUw.factor : ratio;
    }

    public float getPhysicalZoomRatio() {
        ZoomState state = camera != null ? camera.getCameraInfo().getZoomState().getValue() : null;
        return state != null ? state.getZoomRatio() : 1f;
    }

    public float getMinZoomRatio() {
        if (isVirtualUwActive()) return virtualUw.factor;
        ZoomState state = camera != null ? camera.getCameraInfo().getZoomState().getValue() : null;
        return state != null ? state.getMinZoomRatio() : 1f;
    }

    public float getMaxZoomRatio() {
        if (isVirtualUwActive()) return Math.max(1f, mainMaxZoom);
        ZoomState state = camera != null ? camera.getCameraInfo().getZoomState().getValue() : null;
        return state != null ? state.getMaxZoomRatio() : 1f;
    }

    public void setZoomRatio(float ratio) {
        if (lensSwitching) {
            pendingVirtualZoom = ratio;
            applyZoomToBoundLens(ratio);
            return;
        }
        if (camera == null) return;
        if (!isVirtualUwActive()) {
            camera.getCameraControl().setZoomRatio(ratio);
            return;
        }
        final boolean wantUltraWide = wantsUltraWide(ratio);
        if (wantUltraWide != onUltraWide && canSwitchLens()) {
            pendingVirtualZoom = ratio;
            switchLens(wantUltraWide);
            return;
        }
        setPhysicalZoomRatio(toPhysical(ratio));
    }

    public void setPhysicalZoomRatio(float ratio) {
        if (camera == null) return;
        final Range<Float> range = getZoomRatioRange(camera.getCameraInfo());
        if (range != null) {
            ratio = Math.max(range.getLower(), Math.min(range.getUpper(), ratio));
        }
        final ListenableFuture<Void> future = camera.getCameraControl().setZoomRatio(ratio);
        if (awaitingLensSettle) {
            watchLensSettle(future);
        }
    }

    public void setOnLensSettled(@Nullable Runnable listener) {
        onLensSettled = listener;
    }

    public void addLensSwitchListener(@NonNull LensSwitchListener listener) {
        if (!lensSwitchListeners.contains(listener)) lensSwitchListeners.add(listener);
    }

    public void removeLensSwitchListener(@NonNull LensSwitchListener listener) {
        lensSwitchListeners.remove(listener);
    }

    @Override
    public void setZoomTarget(float target) {
        zoomTarget = target;
    }

    public float getZoomTarget() {
        return zoomTarget;
    }

    private boolean wantsUltraWide(float ratio) {
        final float target = Float.isNaN(zoomTarget) ? ratio : zoomTarget;
        return onUltraWide ? target < 1f - 1.0E-3f : target < UW_ENTER_RATIO;
    }

    private void applyZoomToBoundLens(float virtualRatio) {
        if (!lensBound || camera == null || Float.isNaN(virtualRatio) || !isVirtualUwActive()) return;
        if (wantsUltraWide(virtualRatio) != onUltraWide) return;
        setPhysicalZoomRatio(toPhysical(virtualRatio));
    }

    private void beginLensSettle() {
        awaitingLensSettle = true;
        AndroidUtilities.cancelRunOnUIThread(lensSettleCap);
        AndroidUtilities.runOnUIThread(lensSettleCap, LENS_SETTLE_MAX_MS);
    }

    private void watchLensSettle(@Nullable ListenableFuture<Void> future) {
        final int generation = ++lensSettleGeneration;
        final Runnable check = () -> AndroidUtilities.runOnUIThread(() -> {
            if (generation == lensSettleGeneration && awaitingLensSettle && !lensSwitching) {
                fireLensSettled();
            }
        }, LENS_SETTLE_QUIET_MS);
        if (future == null) {
            check.run();
        } else {
            future.addListener(check, appContext != null ? ContextCompat.getMainExecutor(appContext) : Runnable::run);
        }
    }

    private void fireLensSettled() {
        if (!awaitingLensSettle || lensSwitching) return;
        awaitingLensSettle = false;
        lensSettleGeneration++;
        AndroidUtilities.cancelRunOnUIThread(lensSettleCap);
        CherrygramLogger.d("CherryCam", () -> "Lens settled: ultraWide=" + onUltraWide + ", zoom=" + getZoomRatio());
        restoreTorchOnSettledLens();
        if (onLensSettled != null) {
            onLensSettled.run();
        }
        for (LensSwitchListener listener : new ArrayList<>(lensSwitchListeners)) {
            listener.onLensSettled();
        }
    }

    private void restoreTorchOnSettledLens() {
        if (camera == null || isFrontface || lastRearFlashIntensity <= 0.05f) return;
        final boolean flashUnit = camera.getCameraInfo().hasFlashUnit();
        final boolean external = canUseExternalTorch();
        CherrygramLogger.d("CherryCam", () -> "Torch restore on the settled lens: ultraWide=" + onUltraWide
                + ", hasFlashUnit=" + flashUnit + ", mainModuleTorch=" + external
                + ", intensity=" + lastRearFlashIntensity);
        setRearFlashIntensity(lastRearFlashIntensity);
    }

    private void releaseLensSettle() {
        awaitingLensSettle = true;
        lensSwitching = false;
        fireLensSettled();
    }

    public void setLensSwitcher(@Nullable LensSwitcher switcher) {
        lensSwitcher = switcher;
    }

    public void setOnLensSwitchStarted(@Nullable Runnable listener) {
        onLensSwitchStarted = listener;
    }

    public void setVirtualUltraWide(@Nullable CameraXUtils.UltraWideInfo info, float mainMax) {
        virtualUw = info;
        mainMaxZoom = mainMax;
        if (info == null) {
            onUltraWide = false;
            if (lensSwitching) {
                AndroidUtilities.cancelRunOnUIThread(lensSwitchTimeout);
                lensSwitching = false;
                pendingVirtualZoom = Float.NaN;
                releaseLensSettle();
            }
        }
    }

    public void resetUltraWideToStart() {
        onUltraWide = startsOnUltraWide();
    }

    public boolean isOnUltraWide() {
        return onUltraWide;
    }

    @Nullable
    public CameraXUtils.UltraWideInfo getVirtualUltraWide() {
        return virtualUw;
    }

    public void prepareLensStart(boolean ultraWide, float virtualZoom, float rearFlashIntensity, float exposureValue) {
        forcedStartUltraWide = ultraWide;
        keptZoomRatio = virtualZoom > 0f ? virtualZoom : -1f;
        lastRearFlashIntensity = rearFlashIntensity;
        lastExposureValue = exposureValue;
        lensSwitching = true;
        pendingVirtualZoom = virtualZoom > 0f ? virtualZoom : Float.NaN;
        AndroidUtilities.cancelRunOnUIThread(lensSwitchTimeout);
        AndroidUtilities.runOnUIThread(lensSwitchTimeout, LENS_SWITCH_TIMEOUT_MS);
    }

    public float getRequestedZoomRatio() {
        return lensSwitching && !Float.isNaN(pendingVirtualZoom) ? pendingVirtualZoom : getZoomRatio();
    }

    public float getLastRearFlashIntensity() {
        return lastRearFlashIntensity;
    }

    public float getLastExposureValue() {
        return lastExposureValue;
    }

    public void abandonLensSwitch() {
        AndroidUtilities.cancelRunOnUIThread(lensSwitchTimeout);
        AndroidUtilities.cancelRunOnUIThread(lensSettleCap);
        lensSwitching = false;
        lensBound = false;
        awaitingLensSettle = false;
        pendingVirtualZoom = Float.NaN;
    }

    private void detectVirtualUltraWide() {
        virtualUw = null;
        try {
            List<CameraInfo> mains = CameraSelector.DEFAULT_BACK_CAMERA.filter(provider.getAvailableCameraInfos());
            if (!mains.isEmpty()) {
                CameraInfo main = mains.get(0);
                virtualUw = CameraXUtils.findSeparateUltraWide(provider, main);
                mainMaxZoom = CameraXUtils.getMaxZoomRatio(main);
            }
        } catch (Exception e) {
            CherrygramLogger.e(e);
        }
        onUltraWide = forcedStartUltraWide != null
                ? forcedStartUltraWide && virtualUw != null
                : startsOnUltraWide();
        forcedStartUltraWide = null;
    }

    private boolean isVirtualUwActive() {
        return virtualUw != null
                && !isFrontface
                && selectedEffect == CAMERA_NONE
                && frontConcurrentCamera == null;
    }

    private boolean startsOnUltraWide() {
        return virtualUw != null && ultraWideStartAllowed
                && CherrygramCameraConfig.INSTANCE.getStartFromUltraWideCam();
    }

    private boolean canSwitchLens() {
        if (lensSwitcher != null) return lensSwitcher.canSwitchLens();
        return recording == null && provider != null && !lifecycle.isDestroyed();
    }

    private float toPhysical(float virtualRatio) {
        return onUltraWide ? virtualRatio / virtualUw.factor : Math.max(1f, virtualRatio);
    }

    private void switchLens(boolean toUltraWide) {
        if (toUltraWide) {
            turnOffExternalTorch();
        } else {
            handOverExternalTorchToMain();
        }
        lensSwitching = true;
        lensBound = false;
        onUltraWide = toUltraWide;
        AndroidUtilities.cancelRunOnUIThread(lensSwitchTimeout);
        AndroidUtilities.runOnUIThread(lensSwitchTimeout, LENS_SWITCH_TIMEOUT_MS);
        CherrygramLogger.d("CherryCam", () -> "Lens switch: ultraWide=" + toUltraWide);
        if (onLensSwitchStarted != null) {
            onLensSwitchStarted.run();
        }
        for (LensSwitchListener listener : new ArrayList<>(lensSwitchListeners)) {
            listener.onLensSwitchStarted(toUltraWide);
        }
        if (lensSwitcher != null) {
            lensSwitcher.switchLens(toUltraWide);
            return;
        }
        keptZoomRatio = pendingVirtualZoom;
        try {
            bindUseCases();
        } finally {
            keptZoomRatio = -1f;
        }
        if (lensSwitching) {
            lensBound = true;
        }
    }

    public void setOnLensSwitchFinished(@Nullable Runnable listener) {
        onLensSwitchFinished = listener;
    }

    private void finishLensSwitch() {
        AndroidUtilities.cancelRunOnUIThread(lensSwitchTimeout);
        lensSwitching = false;
        baselineSettledOnce = true;
        final float pending = pendingVirtualZoom;
        pendingVirtualZoom = Float.NaN;
        if (camera != null) {
            if (!Float.isNaN(lastExposureValue)) {
                setExposureCompensation(lastExposureValue);
            }
        }
        if (onLensSwitchFinished != null) {
            onLensSwitchFinished.run();
        }
        lensBound = false;
        beginLensSettle();
        final int generation = lensSettleGeneration;
        if (camera != null && !Float.isNaN(pending)) {
            setZoomRatio(pending);
        }
        if (generation == lensSettleGeneration && !lensSwitching) {
            watchLensSettle(null);
        }
    }

    private boolean handleUltraWideBindFailure(@Nullable Exception e) {
        if (!onUltraWide || !isVirtualUwActive()) return false;
        CherrygramLogger.e(() -> "Ultra-wide bind failed, using the main camera: " + e);
        virtualUw = null;
        onUltraWide = false;
        AndroidUtilities.cancelRunOnUIThread(lensSwitchTimeout);
        lensSwitching = false;
        pendingVirtualZoom = Float.NaN;
        keptZoomRatio = -1f;
        bindUseCases();
        releaseLensSettle();
        return true;
    }

    public float[] getLensZoomBreakpoints() {
        if (isVirtualUwActive()) {
            return new float[]{virtualUw.factor, 1f, 2f};
        }
        if (camera == null || appContext == null) {
            return null;
        }
        final boolean smart = CherryZoomSliderView.useSmartZoomPresets();
        if (breakpointsCamera != camera || breakpointsSmart != smart) {
            breakpointsCamera = camera;
            breakpointsSmart = smart;
            Range<Float> range = getZoomRatioRange(camera.getCameraInfo());
            lensBreakpoints = getLensZoomBreakpoints(
                    appContext,
                    camera.getCameraInfo(),
                    range != null ? range.getLower() : getMinZoomRatio()
            );
        }
        return lensBreakpoints;
    }

    @Override
    public float[] getLensSwitchRatios() {
        if (isVirtualUwActive()) {
            return new float[]{virtualUw.factor};
        }
        if (camera == null || appContext == null) {
            return null;
        }
        final boolean smart = CherryZoomSliderView.useSmartZoomPresets();
        if (switchRatiosCamera != camera || switchRatiosSmart != smart) {
            switchRatiosCamera = camera;
            switchRatiosSmart = smart;
            Range<Float> range = getZoomRatioRange(camera.getCameraInfo());
            lensSwitchRatios = getLensZoomBreakpoints(
                    appContext,
                    camera.getCameraInfo(),
                    range != null ? range.getLower() : getMinZoomRatio(),
                    false
            );
        }
        return lensSwitchRatios;
    }

    public static float[] getLensZoomBreakpoints(Context appContext, CameraInfo cameraInfo, float minZoom) {
        return getLensZoomBreakpoints(appContext, cameraInfo, minZoom, true);
    }

    @OptIn(markerClass = ExperimentalCamera2Interop.class)
    @SuppressLint("UnsafeOptInUsageError")
    public static float[] getLensZoomBreakpoints(Context appContext, CameraInfo cameraInfo, float minZoom, boolean roundToIntegers) {
        if (cameraInfo == null || appContext == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return null;
        }
        try {
            Camera2CameraInfo info = Camera2CameraInfo.from(cameraInfo);
            String logicalId = info.getCameraId();
            CameraManager manager = (CameraManager) appContext.getSystemService(Context.CAMERA_SERVICE);
            CameraCharacteristics logicalChars = manager.getCameraCharacteristics(logicalId);
            Set<String> physicalIds = logicalChars.getPhysicalCameraIds();
            if (physicalIds == null || physicalIds.size() < 2) return null;

            final boolean smartPresets = CherryZoomSliderView.useSmartZoomPresets();
            ArrayList<Float> fovFactors = new ArrayList<>();
            for (String physId : physicalIds) {
                try {
                    CameraCharacteristics physChars = manager.getCameraCharacteristics(physId);
                    float[] focals = physChars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
                    SizeF sensorSize = physChars.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE);
                    if (focals == null || focals.length == 0 || sensorSize == null) continue;
                    if (!smartPresets) {
                        fovFactors.add(sensorSize.getWidth() / focals[0]);
                        continue;
                    }
                    if (focals[0] <= 0f) continue;
                    final Integer orientation = physChars.get(CameraCharacteristics.SENSOR_ORIENTATION);
                    final boolean rotated = orientation != null && orientation % 180 == 90;
                    float width = rotated ? sensorSize.getHeight() : sensorSize.getWidth();
                    final android.graphics.Rect active = physChars.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
                    final android.util.Size pixels = physChars.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE);
                    if (active != null && pixels != null) {
                        final float activeSide = rotated ? active.height() : active.width();
                        final float pixelSide = rotated ? pixels.getHeight() : pixels.getWidth();
                        if (activeSide > 0f && pixelSide > 0f) width *= Math.min(1f, activeSide / pixelSide);
                    }
                    fovFactors.add(width / focals[0]);
                } catch (Exception e) {
                    CherrygramLogger.e(e);
                }
            }
            if (fovFactors.size() < 2) return null;

            fovFactors.sort(Collections.reverseOrder());

            if (smartPresets) {
                return smartLensRatios(fovFactors, minZoom, roundToIntegers, logicalId);
            }

            final float[] ratios = new float[fovFactors.size()];
            ratios[0] = minZoom;
            for (int i = 1; i < fovFactors.size(); i++) {
                ratios[i] = ratios[i - 1] * (fovFactors.get(i - 1) / fovFactors.get(i));
            }

            if (roundToIntegers) {
                for (int i = 0; i < ratios.length; i++) {
                    float rounded = Math.round(ratios[i]);
                    if (Math.abs(ratios[i] - rounded) < 0.15f * rounded) ratios[i] = rounded;
                }
            }

            return ratios;
        } catch (Exception e) {
            CherrygramLogger.e(e);
            return null;
        }
    }

    private static float[] smartLensRatios(ArrayList<Float> fovFactors, float minZoom, boolean roundToIntegers, String logicalId) {
        int mainIndex = 0;
        double bestDistance = Double.MAX_VALUE;
        for (int i = 0; i < fovFactors.size(); i++) {
            final double distance = Math.abs(Math.log(minZoom * fovFactors.get(0) / fovFactors.get(i)));
            if (distance < bestDistance) {
                bestDistance = distance;
                mainIndex = i;
            }
        }
        final float mainFov = fovFactors.get(mainIndex);

        final float[] ratios = new float[fovFactors.size()];
        for (int i = 0; i < ratios.length; i++) {
            ratios[i] = mainFov / fovFactors.get(i);
        }
        ratios[0] = mainIndex > 0 ? minZoom : 1f;

        for (int i = mainIndex > 0 ? 1 : 0; i < ratios.length; i++) {
            final float label = CherryZoomSliderView.niceLensRatio(ratios[i]);
            if (roundToIntegers || label < ratios[i]) ratios[i] = label;
        }
        if (!roundToIntegers) {
            CherrygramLogger.d("CherryCam", () -> "Lens switch ratios of " + logicalId + ": " + Arrays.toString(ratios));
        }
        return ratios;
    }

    @SuppressLint("UnsafeExperimentalUsageError")
    public boolean isExposureCompensationSupported() {
        if (camera == null) return false;
        return camera.getCameraInfo().getExposureState().isExposureCompensationSupported();
    }

    @SuppressLint("UnsafeExperimentalUsageError")
    public void setExposureCompensation(float value) {
        lastExposureValue = value;
        if (camera == null) return;
        if (!camera.getCameraInfo().getExposureState().isExposureCompensationSupported()) return;
        Range<Integer> evRange = camera.getCameraInfo().getExposureState().getExposureCompensationRange();
        float clamped = Math.max(0f, Math.min(1f, value));
        int index = Math.round(mix(evRange.getLower().floatValue(), evRange.getUpper().floatValue(), clamped));
        camera.getCameraControl().setExposureCompensationIndex(index);
    }

    public void setPreviewRotation(int rotation) {
        if (previewUseCase != null) {
            previewUseCase.setTargetRotation(rotation);
        }
    }

    public void setCaptureRotation(int rotation) {
        if (iCapture != null) {
            iCapture.setTargetRotation(rotation);
        }
        if (vCapture != null) {
            vCapture.setTargetRotation(rotation);
        }
    }

    @SuppressLint({"UnsafeExperimentalUsageError", "RestrictedApi"})
    public void focusToPoint(int x, int y, boolean disableAutoCancel) {
        focusToPoint((float) x, (float) y, disableAutoCancel);
    }

    @SuppressLint({"UnsafeExperimentalUsageError", "RestrictedApi"})
    public void focusToPoint(float x, float y, boolean disableAutoCancel) {
        MeteringPoint point = meteringPointFactory.createPoint(x, y);
        FocusMeteringAction.Builder actionBuilder = new FocusMeteringAction.Builder(
                point, FocusMeteringAction.FLAG_AE | FocusMeteringAction.FLAG_AF | FocusMeteringAction.FLAG_AWB
        );

        if (disableAutoCancel) actionBuilder.disableAutoCancel();

        if (camera != null && camera.getCameraControl() != null) {
            camera.getCameraControl().startFocusAndMetering(actionBuilder.build());
        }
    }

    @SuppressLint({"RestrictedApi", "MissingPermission"})
    public void recordVideo(final File path, boolean mirror, CameraXView.VideoSavedCallback onStop) {
        if (iCapture == null || vCapture == null) return;

        if (recording != null) {
            try {
                recording.stop();
            } catch (Exception e) {
                CherrygramLogger.e(e);
            }
            recording = null;
        }

        if (noSupportedSurfaceCombinationWorkaround && provider != null && lifecycle != null) {
            try {
                provider.unbindAll();
                provider.bindToLifecycle(lifecycle, cameraSelector, previewUseCase, vCapture);
            } catch (Exception e) {
                CherrygramLogger.e(e);
            }
        }

        videoSavedCallback = onStop;
        FileOutputOptions fileOpt = new FileOutputOptions
                .Builder(path)
                .build();

        if (iCapture.getFlashMode() == ImageCapture.FLASH_MODE_ON && camera != null) {
            try {
                setTorchEnabled(true);
            } catch (Exception e) {
                CherrygramLogger.e(e);
            }
        }

        try {
            recording = vCapture.getOutput()
                    .prepareRecording(ApplicationLoader.applicationContext, fileOpt)
                    .withAudioEnabled()
                    .start(CAMERA_IO_EXECUTOR, videoRecordEvent -> {
                        if (videoRecordEvent instanceof VideoRecordEvent.Finalize finalize) {
                            recording = null;

                            if (noSupportedSurfaceCombinationWorkaround && provider != null && lifecycle != null) {
                                AndroidUtilities.runOnUIThread(() -> {
                                    try {
                                        provider.unbindAll();
                                        provider.bindToLifecycle(lifecycle, cameraSelector, previewUseCase, iCapture);
                                    } catch (Exception e) {
                                        CherrygramLogger.e(e);
                                    }
                                });
                            }

                            if (finalize.hasError()) {
                                CherrygramLogger.e(finalize::toString);
                                if (finalize.getCause() != null) {
                                    CherrygramLogger.e(finalize.getCause());
                                }
                            } else {
                                if (abandonCurrentVideo) {
                                    abandonCurrentVideo = false;
                                } else {
                                    finishRecordingVideo(path, mirror);
                                    if (iCapture.getFlashMode() == ImageCapture.FLASH_MODE_ON && camera != null) {
                                        try {
                                            setTorchEnabled(false);
                                        } catch (Exception e) {
                                            CherrygramLogger.e(e);
                                        }
                                    }
                                }
                            }
                        }
                    });
        } catch (Exception e) {
            CherrygramLogger.e(e);
            recording = null;
        }
    }

    private void finishRecordingVideo(final File path, boolean mirror) {
        MediaMetadataRetriever mediaMetadataRetriever = null;
        long duration = 0;
        try {
            mediaMetadataRetriever = new MediaMetadataRetriever();
            mediaMetadataRetriever.setDataSource(path.getAbsolutePath());
            String d = mediaMetadataRetriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            if (d != null) {
                duration = (int) Math.ceil(Long.parseLong(d) / 1000.0f);
            }
        } catch (Exception e) {
            CherrygramLogger.e(e);
        } finally {
            try {
                if (mediaMetadataRetriever != null) {
                    mediaMetadataRetriever.release();
                }
            } catch (Exception e) {
                CherrygramLogger.e(e);
            }
        }

        Bitmap bitmap = SendMessagesHelper.createVideoThumbnail(path.getAbsolutePath(), MediaStore.Video.Thumbnails.MINI_KIND);
        if (bitmap != null && mirror) {
            Bitmap mirroredBitmap = Bitmap.createBitmap(bitmap.getWidth(), bitmap.getHeight(), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(mirroredBitmap);
            canvas.scale(-1, 1, mirroredBitmap.getWidth() / 2f, mirroredBitmap.getHeight() / 2f);
            canvas.drawBitmap(bitmap, 0, 0, null);
            bitmap.recycle();
            bitmap = mirroredBitmap;
        }

        String fileName = Integer.MIN_VALUE + "_" + SharedConfig.getLastLocalId() + ".jpg";
        final File cacheFile = new File(FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE), fileName);
        if (bitmap != null) {
            try (FileOutputStream stream = new FileOutputStream(cacheFile)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 87, stream);
            } catch (IOException e) {
                CherrygramLogger.e(e);
            }
        }
        SharedConfig.saveConfig();
        final long durationFinal = duration;
        final Bitmap bitmapFinal = bitmap;
        AndroidUtilities.runOnUIThread(() -> {
            if (videoSavedCallback != null) {
                String cachePath = cacheFile.getAbsolutePath();
                if (bitmapFinal != null) {
                    ImageLoader.getInstance().putImageToCache(new BitmapDrawable(ApplicationLoader.applicationContext.getResources(), bitmapFinal), Utilities.MD5(cachePath), false);
                }
                videoSavedCallback.onFinishVideoRecording(cachePath, durationFinal);
                videoSavedCallback = null;
            }
        });
    }

    @SuppressLint("RestrictedApi")
    public void stopVideoRecording(final boolean abandon) {
        abandonCurrentVideo = abandon;
        if (recording != null) {
            recording.stop();
        }
    }

    public void takePicture(final File file, Runnable onTake) {
        if (stableFPSPreviewOnly || iCapture == null) return;
        if (canUseExternalTorch() && iCapture.getFlashMode() == ImageCapture.FLASH_MODE_ON) {
            setExternalTorch(true, 0);
            AndroidUtilities.runOnUIThread(() -> captureImage(file, onTake, () -> AndroidUtilities.runOnUIThread(this::turnOffExternalTorch)), TORCH_FLASH_PRECAPTURE_MS);
            return;
        }
        captureImage(file, onTake, null);
    }

    private void captureImage(final File file, Runnable onTake, @Nullable Runnable afterCapture) {
        if (iCapture == null) {
            if (afterCapture != null) afterCapture.run();
            return;
        }
        iCapture.takePicture(CAMERA_IO_EXECUTOR, new ImageCapture.OnImageCapturedCallback() {
            @SuppressLint("RestrictedApi")
            @Override
            public void onCaptureSuccess(@NonNull ImageProxy image) {
                try (image) {
                    int orientation = image.getImageInfo().getRotationDegrees();

                    Exif originalExif = null;
                    try {
                        if (new ExifRotationAvailability().shouldUseExifOrientation(image)) {
                            ByteBuffer buffer = image.getPlanes()[0].getBuffer();
                            buffer.rewind();
                            byte[] data = new byte[buffer.remaining()];
                            buffer.get(data);
                            InputStream inputStream = new ByteArrayInputStream(data);
                            originalExif = Exif.createFromInputStream(inputStream);
                        }
                    } catch (Throwable e) {
                        CherrygramLogger.e(e);
                    }

                    int flipState = 0;
                    if (isFrontface && (orientation == 90 || orientation == 270)) {
                        flipState = JpegImageUtils.FLIP_Y;
                    } else if (isFrontface && (orientation == 0 || orientation == 180)) {
                        flipState = JpegImageUtils.FLIP_X;
                    }

                    byte[] jpegByteArray = JpegImageUtils.imageToJpegByteArray(image, flipState);

                    try (FileOutputStream output = new FileOutputStream(file)) {
                        output.write(jpegByteArray);
                    }

                    try {
                        Exif exif = Exif.createFromFile(file);
                        exif.attachTimestamp();

                        if (originalExif != null) {
                            exif.setOrientation(originalExif.getOrientation());
                        } else {
                            exif.rotate(orientation);
                        }
                        exif.save();
                    } catch (Throwable e) {
                        CherrygramLogger.e(e);
                    }
                } catch (JpegImageUtils.CodecFailedException | IOException e) {
                    CherrygramLogger.e(e);
                } finally {
                    if (afterCapture != null) {
                        afterCapture.run();
                    }
                    if (onTake != null) {
                        AndroidUtilities.runOnUIThread(onTake);
                    }
                }
            }

            @Override
            public void onError(@NonNull ImageCaptureException exception) {
                CherrygramLogger.e(exception);
                if (afterCapture != null) {
                    afterCapture.run();
                }
            }
        });
    }

    @SuppressLint("RestrictedApi")
    public Size getPreviewSize() {
        Size size = new Size(0, 0);
        if (previewUseCase != null) {
            android.util.Size s = previewUseCase.getAttachedSurfaceResolution();
            if (s != null) {
                size = new Size(s.getWidth(), s.getHeight());
            }
        }
        return size;
    }

    public int getDisplayOrientation() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && appContext != null) {
            try {
                Display display = appContext.getDisplay();
                return display.getRotation();
            } catch (UnsupportedOperationException e) {
                CherrygramLogger.e(e);
            }
        }

        WindowManager mgr = (WindowManager) ApplicationLoader.applicationContext.getSystemService(Context.WINDOW_SERVICE);
        return mgr.getDefaultDisplay().getRotation();
    }

    private float mix(Float x, Float y, Float f) {
        return x * (1 - f) + y * f;
    }

    public interface LensSwitchListener {
        default void onLensSwitchStarted(boolean ultraWide) {
        }

        default void onLensSettled() {
        }
    }

    public interface LensSwitcher {
        boolean canSwitchLens();

        void switchLens(boolean ultraWide);
    }

    public static class CameraLifecycle implements LifecycleOwner {
        private final LifecycleRegistry lifecycleRegistry;

        public CameraLifecycle() {
            lifecycleRegistry = new LifecycleRegistry(this);
            lifecycleRegistry.setCurrentState(Lifecycle.State.CREATED);
        }

        public void start() {
            try {
                lifecycleRegistry.setCurrentState(Lifecycle.State.RESUMED);
            } catch (IllegalStateException ignored) {
            }
        }

        public void stop() {
            try {
                lifecycleRegistry.setCurrentState(Lifecycle.State.DESTROYED);
            } catch (IllegalStateException ignored) {
            }
        }

        public void pause() {
            if (isDestroyed()) {
                return;
            }
            try {
                lifecycleRegistry.setCurrentState(Lifecycle.State.CREATED);
            } catch (IllegalStateException ignored) {
            }
        }

        public boolean isDestroyed() {
            return lifecycleRegistry.getCurrentState() == Lifecycle.State.DESTROYED;
        }

        @NonNull
        public Lifecycle getLifecycle() {
            return lifecycleRegistry;
        }
    }

    @IntDef({CAMERA_NONE, CAMERA_AUTO, CAMERA_HDR, CAMERA_NIGHT})
    @Retention(RetentionPolicy.SOURCE)
    @RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
    public @interface EffectFacing {
    }

}