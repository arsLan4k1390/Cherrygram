/**
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 */

package ru.stuffygram.messenger.camera;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.ContextWrapper;
import android.hardware.camera2.CameraCharacteristics;
import android.os.Build;
import android.util.Range;
import android.util.Size;
import android.util.SizeF;

import androidx.annotation.Nullable;

import androidx.camera.camera2.interop.Camera2CameraInfo;
import androidx.camera.core.CameraInfo;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ZoomState;
import androidx.camera.core.resolutionselector.ResolutionSelector;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.video.Quality;
import androidx.camera.video.QualitySelector;

import com.google.common.util.concurrent.ListenableFuture;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.SharedConfig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import ru.stuffygram.messenger.core.CherrygramLogger;
import ru.stuffygram.messenger.core.configs.CherrygramCameraConfig;

public class CameraXUtils {

    private static Map<Quality, Size> qualityToSize;
    private static Exception qualityException;
    private static int cameraResolution = -1;

    private static final ExecutorService CAMERA_EXECUTOR = Executors.newSingleThreadExecutor();

    public static boolean isCameraXSupported() {
        // CameraXController is a compile-safe no-op fallback in this checkout. Do not expose it
        // as a working camera backend; callers will use Telegram's built-in camera instead.
        return false;
    }

    public static boolean isCurrentCameraCameraX() {
        return isCameraXSupported() && CherrygramCameraConfig.INSTANCE.getCameraType() == CherrygramCameraConfig.CAMERA_X;
    }

    public static boolean isCurrentCameraCamera2() {
        return SharedConfig.getDevicePerformanceClass() >= SharedConfig.PERFORMANCE_CLASS_AVERAGE
                && CherrygramCameraConfig.INSTANCE.getCameraType() == CherrygramCameraConfig.CAMERA_2;
    }

    public static boolean isCurrentCameraNotCameraX() {
        return !isCurrentCameraCameraX();
    }

    /*public static int getDefaultCamera() { // Used for Config
        return isCameraXSupported() ? CherrygramCameraConfig.CAMERA_X : CherrygramCameraConfig.TELEGRAM_CAMERA;
    }*/

    private static final int ROUND_VIDEO_DEFAULT_QUALITY = 1080;
    private static final float ASPECT_TOLERANCE = 0.02f;

    public static int getRoundVideoQualityShortSide() {
        int quality = CherrygramCameraConfig.INSTANCE.getCameraResolution();
        return quality > 0 ? quality : ROUND_VIDEO_DEFAULT_QUALITY;
    }

    public static ResolutionSelector createRoundVideoResolutionSelector(int maxShortSide, int minShortSide, int targetShortSide) {
        return new ResolutionSelector.Builder()
                .setResolutionFilter((sizes, rotationDegrees) ->
                        orderRoundVideoSizes(sizes, maxShortSide, minShortSide, targetShortSide))
                .build();
    }

    private static List<Size> orderRoundVideoSizes(List<Size> sizes, int maxShortSide, int minShortSide, int targetShortSide) {
        float aspect = getPreferredAspect();
        ArrayList<Size> fitting = new ArrayList<>();
        ArrayList<Size> larger = new ArrayList<>();
        ArrayList<Size> otherFitting = new ArrayList<>();
        ArrayList<Size> otherLarger = new ArrayList<>();
        ArrayList<Size> tooSmall = new ArrayList<>();
        for (Size size : sizes) {
            int shortSide = shortSide(size);
            boolean matches = matchesAspect(size, aspect);
            if (shortSide < minShortSide) {
                tooSmall.add(size);
            } else if (shortSide <= maxShortSide) {
                (matches ? fitting : otherFitting).add(size);
            } else {
                (matches ? larger : otherLarger).add(size);
            }
        }
        Comparator<Size> largestFirst = (left, right) -> {
            int bySide = Integer.compare(shortSide(right), shortSide(left));
            return bySide != 0 ? bySide : Long.compare(area(left), area(right));
        };
        Comparator<Size> smallestFirst = Comparator.comparingInt(CameraXUtils::shortSide).thenComparingLong(CameraXUtils::area);
        Comparator<Size> nearestToTarget = (left, right) -> {
            int leftSide = shortSide(left);
            int rightSide = shortSide(right);
            boolean leftEnough = leftSide >= targetShortSide;
            boolean rightEnough = rightSide >= targetShortSide;
            if (leftEnough != rightEnough) return leftEnough ? -1 : 1;
            int bySide = leftEnough ? Integer.compare(leftSide, rightSide) : Integer.compare(rightSide, leftSide);
            return bySide != 0 ? bySide : Long.compare(area(left), area(right));
        };
        Comparator<Size> fittingOrder = targetShortSide > 0 ? nearestToTarget : largestFirst;
        fitting.sort(fittingOrder);
        larger.sort(smallestFirst);
        otherFitting.sort(fittingOrder);
        otherLarger.sort(smallestFirst);
        tooSmall.sort(largestFirst);
        ArrayList<Size> result = new ArrayList<>(sizes.size());
        result.addAll(fitting);
        result.addAll(larger);
        result.addAll(otherFitting);
        result.addAll(otherLarger);
        result.addAll(tooSmall);
        return result.isEmpty() ? sizes : result;
    }

    private static float getPreferredAspect() {
        int aspect = CherrygramCameraConfig.INSTANCE.getCameraAspectRatio();
        if (aspect == CherrygramCameraConfig.Camera1to1) return 1f;
        if (aspect == CherrygramCameraConfig.Camera16to9) return 16f / 9f;
        return 4f / 3f;
    }

    private static boolean matchesAspect(Size size, float aspect) {
        float sizeAspect = Math.max(size.getWidth(), size.getHeight()) / (float) shortSide(size);
        return Math.abs(sizeAspect - aspect) <= aspect * ASPECT_TOLERANCE;
    }

    private static int shortSide(Size size) {
        return Math.min(size.getWidth(), size.getHeight());
    }

    private static long area(Size size) {
        return (long) size.getWidth() * size.getHeight();
    }

    @SuppressLint("UnsafeOptInUsageError")
    public static CameraSelector getRoundVideoCameraSelector(ProcessCameraProvider provider, boolean front) {
        if (front || provider == null) {
            return front ? CameraSelector.DEFAULT_FRONT_CAMERA : CameraSelector.DEFAULT_BACK_CAMERA;
        }
        CameraInfo best = null;
        float bestMinZoom = Float.MAX_VALUE;
        int bestLenses = 0;
        try {
            for (CameraInfo info : provider.getAvailableCameraInfos()) {
                if (info.getLensFacing() != CameraSelector.LENS_FACING_BACK) continue;
                float minZoom = 1f;
                Range<Float> range = CameraXController.getZoomRatioRange(info);
                if (range != null) minZoom = range.getLower();
                int lenses = info.isLogicalMultiCameraSupported() ? Math.max(1, info.getPhysicalCameraInfos().size()) : 1;
                if (best == null || minZoom < bestMinZoom - 0.01f || Math.abs(minZoom - bestMinZoom) <= 0.01f && lenses > bestLenses) {
                    best = info;
                    bestMinZoom = minZoom;
                    bestLenses = lenses;
                }
            }
        } catch (Exception e) {
            CherrygramLogger.e(e);
        }
        return best == null ? CameraSelector.DEFAULT_BACK_CAMERA : best.getCameraSelector();
    }

    public static final class UltraWideInfo {
        public final String cameraId;
        public final float factor;
        public final String mainCameraId;
        public final boolean mainHasFlash;
        public final int mainMaxTorchStrength;

        UltraWideInfo(String cameraId, float factor, String mainCameraId, boolean mainHasFlash, int mainMaxTorchStrength) {
            this.cameraId = cameraId;
            this.factor = factor;
            this.mainCameraId = mainCameraId;
            this.mainHasFlash = mainHasFlash;
            this.mainMaxTorchStrength = mainMaxTorchStrength;
        }
    }

    @Nullable
    @SuppressLint("UnsafeOptInUsageError")
    public static UltraWideInfo findSeparateUltraWide(ProcessCameraProvider provider, CameraInfo main) {
        if (provider == null || main == null) return null;
        try {
            Range<Float> range = CameraXController.getZoomRatioRange(main);
            if (range != null && range.getLower() < 0.99f) return null;
            float mainFov = fovFactor(main);
            if (mainFov <= 0f) return null;
            String mainId = Camera2CameraInfo.from(main).getCameraId();

            String bestId = null;
            float bestFov = mainFov * 1.2f;
            for (CameraInfo info : provider.getAvailableCameraInfos()) {
                if (info.getLensFacing() != CameraSelector.LENS_FACING_BACK) continue;
                String id = Camera2CameraInfo.from(info).getCameraId();
                if (id.equals(mainId)) continue;
                float fov = fovFactor(info);
                if (fov > bestFov) {
                    bestFov = fov;
                    bestId = id;
                }
            }
            if (bestId == null) return null;
            final String foundId = bestId;
            final float factor = mainFov / bestFov;
            CherrygramLogger.d("CherryCam", () -> "Separate ultra-wide camera: id=" + foundId + ", factor=" + factor);
            int mainMaxTorch = 1;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Integer level = Camera2CameraInfo.from(main).getCameraCharacteristic(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL);
                if (level != null) mainMaxTorch = level;
            }
            return new UltraWideInfo(bestId, factor, mainId, main.hasFlashUnit(), mainMaxTorch);
        } catch (Exception e) {
            CherrygramLogger.e(e);
            return null;
        }
    }

    @SuppressLint("UnsafeOptInUsageError")
    private static float fovFactor(CameraInfo info) {
        Camera2CameraInfo c = Camera2CameraInfo.from(info);
        float[] focals = c.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
        SizeF sensor = c.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE);
        if (focals == null || focals.length == 0 || focals[0] <= 0f || sensor == null) return 0f;
        return sensor.getWidth() / focals[0];
    }

    @SuppressLint("UnsafeOptInUsageError")
    public static float getMaxZoomRatio(CameraInfo info) {
        if (info == null) return 1f;
        try {
            Range<Float> range = CameraXController.getZoomRatioRange(info);
            if (range != null) return range.getUpper();
            Float digital = Camera2CameraInfo.from(info).getCameraCharacteristic(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);
            if (digital != null) return digital;
            ZoomState state = info.getZoomState().getValue();
            if (state != null) return state.getMaxZoomRatio();
        } catch (Exception e) {
            CherrygramLogger.e(e);
        }
        return 1f;
    }

    @SuppressLint("UnsafeOptInUsageError")
    public static CameraSelector selectorForId(String cameraId) {
        return new CameraSelector.Builder().addCameraFilter(infos -> {
            List<CameraInfo> out = new ArrayList<>();
            for (CameraInfo c : infos) {
                if (Camera2CameraInfo.from(c).getCameraId().equals(cameraId)) out.add(c);
            }
            return out;
        }).build();
    }

    public static boolean isWideAngleAvailable(ProcessCameraProvider provider) {
        return getWideCameraId(provider) != null;
    }

    @SuppressLint("UnsafeOptInUsageError")
    public static CameraSelector getDefaultWideAngleCamera(ProcessCameraProvider provider) {
        String wideCamera = getWideCameraId(provider);
        if (wideCamera != null) {
            return selectorForId(wideCamera);
        }
        throw new IllegalArgumentException("This device doesn't support wide camera! "
                + "isWideAngleAvailable should be checked first before calling "
                + "getDefaultWideAngleCamera.");
    }

    public static Map<Quality, Size> getAvailableVideoSizes() {
        if (qualityException != null) {
            throw new IllegalStateException("CameraX sizes failed to load!", qualityException);
        }
        return qualityToSize != null ? qualityToSize : new HashMap<>();
    }

    private static Map<Quality, Size> fetchAvailableVideoSizes(CameraSelector selector, ProcessCameraProvider provider) {
        Map<Quality, Size> map = new HashMap<>();
        try {
            List<CameraInfo> infos = CameraSelector.DEFAULT_BACK_CAMERA.filter(provider.getAvailableCameraInfos());
            if (infos.isEmpty()) infos = selector.filter(provider.getAvailableCameraInfos());

            if (!infos.isEmpty()) {
                CameraInfo camInfo = infos.get(0);

                List<Quality> qualities = QualitySelector.getSupportedQualities(camInfo);

                for (Quality quality : qualities) {
                    Size size = QualitySelector.getResolution(camInfo, quality);
                    map.put(quality, size != null ? size : new Size(0, 0));
                }
            }

        } catch (Exception e) {
            qualityException = e;
        }
        return map;
    }

    public static void loadCameraXSizes() {
        loadCameraXSizesInternal(0);
    }

    private static void loadCameraXSizesInternal(int retryCount) {
        if (qualityToSize != null || qualityException != null) return;

        Context context = ApplicationLoader.applicationContext;
        if (context == null) return;

        Context safeContext = context;
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            safeContext = new ContextWrapper(context) {
                @Override
                public Context getApplicationContext() {
                    return this;
                }
            };
        }

        try {
            ListenableFuture<ProcessCameraProvider> providerFuture = ProcessCameraProvider.getInstance(safeContext);
            providerFuture.addListener(() -> {
                try {
                    ProcessCameraProvider provider = providerFuture.get();
                    if (provider == null) {
                        if (retryCount < 3) {
                            AndroidUtilities.runOnUIThread(() -> loadCameraXSizesInternal(retryCount + 1), 500);
                        }
                        return;
                    }

                    Map<Quality, Size> sizes = fetchAvailableVideoSizes(new CameraSelector.Builder().build(), provider);
                    if (sizes.isEmpty() && qualityException == null) {
                        if (retryCount < 3) {
                            AndroidUtilities.runOnUIThread(() -> loadCameraXSizesInternal(retryCount + 1), 500);
                        }
                        return;
                    }
                    qualityToSize = sizes;
                    loadSuggestedResolution();
                    AndroidUtilities.runOnUIThread(() -> {
                        try {
                            provider.unbindAll();
                        } catch (Exception e) {
                            CherrygramLogger.e(e);
                        }
                    });
                } catch (Throwable e) {
                    CherrygramLogger.e(e);
                    if (retryCount < 3) {
                        AndroidUtilities.runOnUIThread(() -> loadCameraXSizesInternal(retryCount + 1), 500);
                    } else {
                        qualityException = e instanceof Exception ? (Exception) e : new Exception(e);
                    }
                }
            }, CAMERA_EXECUTOR);
        } catch (Throwable e) {
            CherrygramLogger.e(e);
            qualityException = e instanceof Exception ? (Exception) e : new Exception(e);
        }
    }

    public static void loadSuggestedResolution() {
        Map<Quality, Size> sizes = getAvailableVideoSizes();

        if (sizes.isEmpty()) return;

        int suggestedRes = getSuggestedResolution(false);

        int minResolution = Integer.MAX_VALUE;
        int maxResolution = 0;
        int bestMatch = 0;

        for (Size size : sizes.values()) {
            int h = size.getHeight();

            if (h < minResolution) minResolution = h;
            if (h > maxResolution) maxResolution = h;

            if (h <= suggestedRes && h > bestMatch) {
                bestMatch = h;
            }
        }

        if (bestMatch == 0) return;

        cameraResolution = bestMatch;

        int current = CherrygramCameraConfig.INSTANCE.getCameraResolution();

        if (current == -1 || current > maxResolution || current < minResolution) {
            int clamped = Math.min(Math.max(bestMatch, minResolution), maxResolution);
            CherrygramCameraConfig.INSTANCE.setCameraResolution(clamped);
        }
    }

    public static Quality getVideoQuality() {
        Map<Quality, Size> sizes = getAvailableVideoSizes();

        for (Map.Entry<Quality, Size> entry : sizes.entrySet()) {
            if (entry.getValue().getHeight() == cameraResolution) {
                return entry.getKey();
            }
        }

        return Quality.HIGHEST;
    }

    private static int getSuggestedResolution(boolean isPreview) {
        int perfClass = SharedConfig.getDevicePerformanceClass();
        if (perfClass == SharedConfig.PERFORMANCE_CLASS_LOW) return 720;
        if (perfClass == SharedConfig.PERFORMANCE_CLASS_AVERAGE) return 1080;
        return isPreview ? 1080 : 2160;
    }

    @SuppressLint({"RestrictedApi", "UnsafeOptInUsageError"})
    public static String getWideCameraId(ProcessCameraProvider provider) {
        float lowestAngledCamera = Float.MAX_VALUE;
        String cameraId = null;
        int availableBackCamera = 0;
        boolean foundWideAngleOnPrimaryCamera = false;

        for (CameraInfo cameraInfo : provider.getAvailableCameraInfos()) {
            try {
                Camera2CameraInfo camera2Info = Camera2CameraInfo.from(cameraInfo);
                Integer lensFacing = camera2Info.getCameraCharacteristic(CameraCharacteristics.LENS_FACING);

                if (lensFacing == null || lensFacing != CameraCharacteristics.LENS_FACING_BACK) continue;

                availableBackCamera++;
                ZoomState zoomState = cameraInfo.getZoomState().getValue();

                if (zoomState != null && zoomState.getMinZoomRatio() < 1.0F && zoomState.getMinZoomRatio() > 0) {
                    foundWideAngleOnPrimaryCamera = true;
                }

                float[] listLensAngle = camera2Info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
                if (listLensAngle != null && listLensAngle.length > 0 && listLensAngle[0] < 3.0f && listLensAngle[0] < lowestAngledCamera) {
                    lowestAngledCamera = listLensAngle[0];
                    cameraId = camera2Info.getCameraId();
                }
            } catch (Exception e) {
                CherrygramLogger.e(e);
            }
        }

        return availableBackCamera >= 2 && !foundWideAngleOnPrimaryCamera ? cameraId : null;
    }

}
