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

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CameraMetadata;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.os.Build;
import android.util.Range;
import android.util.Size;

import org.telegram.messenger.R;

import java.util.Arrays;
import java.util.Locale;

import uz.unnarsx.cherrygram.core.CherrygramLogger;

public final class CameraCapabilitiesInfo {

    private static final int MIN_SHORT_SIDE = 480;
    private static final int MAX_SHORT_SIDE = 2160;

    private CameraCapabilitiesInfo() {
    }

    public static String build(Context context) {
        StringBuilder out = new StringBuilder();
        out.append(getString(R.string.CP_CameraInfo_Desc)).append('\n');
        out.append(Build.MANUFACTURER).append(' ').append(Build.MODEL)
                .append(", Android ").append(Build.VERSION.RELEASE).append('\n');
        try {
            CameraManager manager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
            for (String id : manager.getCameraIdList()) {
                try {
                    appendCamera(out, id, manager.getCameraCharacteristics(id));
                } catch (Exception e) {
                    CherrygramLogger.e(e);
                    out.append("\n#").append(id).append(": ").append(e.getClass().getSimpleName()).append('\n');
                }
            }
        } catch (Exception e) {
            CherrygramLogger.e(e);
            out.append('\n').append(e.getClass().getSimpleName());
        }
        return out.toString().trim();
    }

    private static void appendCamera(StringBuilder out, String id, CameraCharacteristics info) {
        Integer facing = info.get(CameraCharacteristics.LENS_FACING);
        int name = R.string.CP_CameraInfo_External;
        if (facing != null && facing == CameraMetadata.LENS_FACING_BACK) {
            name = R.string.CP_CameraInfo_Back;
        } else if (facing != null && facing == CameraMetadata.LENS_FACING_FRONT) {
            name = R.string.CP_CameraInfo_Front;
        }
        out.append("\n— ").append(getString(name)).append(" (#").append(id).append(") —\n");

        Range<Integer>[] fpsRanges = info.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES);
        int maxFps = 0;
        if (fpsRanges != null) {
            out.append(getString(R.string.CP_CameraInfo_DeclaredFps)).append(": ");
            for (int i = 0; i < fpsRanges.length; i++) {
                if (i > 0) out.append(", ");
                out.append(fpsRanges[i].getLower()).append('-').append(fpsRanges[i].getUpper());
                maxFps = Math.max(maxFps, fpsRanges[i].getUpper());
            }
            out.append('\n');
        }

        appendZoom(out, info);
        appendFocalLengths(out, info);

        appendFeature(out, R.string.CP_OpticalStabilisation, has(
                info.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION),
                CameraMetadata.LENS_OPTICAL_STABILIZATION_MODE_ON));
        appendFeature(out, R.string.CP_VideoStabilisation, has(
                info.get(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES),
                CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_ON));
        appendFeature(out, R.string.CP_ContinuousAutofocus, has(
                info.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES),
                CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_VIDEO));
        int[] noiseModes = info.get(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES);
        appendFeature(out, R.string.CP_NoiseReduction,
                has(noiseModes, CameraMetadata.NOISE_REDUCTION_MODE_FAST)
                        || has(noiseModes, CameraMetadata.NOISE_REDUCTION_MODE_HIGH_QUALITY));
        int[] faceModes = info.get(CameraCharacteristics.STATISTICS_INFO_AVAILABLE_FACE_DETECT_MODES);
        appendFeature(out, R.string.CP_FaceDetection,
                has(faceModes, CameraMetadata.STATISTICS_FACE_DETECT_MODE_SIMPLE)
                        || has(faceModes, CameraMetadata.STATISTICS_FACE_DETECT_MODE_FULL));
        appendFeature(out, R.string.CP_CameraInfo_Flash,
                Boolean.TRUE.equals(info.get(CameraCharacteristics.FLASH_INFO_AVAILABLE)));

        appendSizes(out, info, maxFps);
    }

    private static void appendZoom(StringBuilder out, CameraCharacteristics info) {
        float min = 1f;
        Float max = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Range<Float> range = info.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE);
            if (range != null) {
                min = range.getLower();
                max = range.getUpper();
            }
        }
        if (max == null) {
            max = info.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);
        }
        if (max != null) {
            out.append(getString(R.string.CP_CameraInfo_Zoom)).append(": ")
                    .append(String.format(Locale.US, "%.1fx - %.1fx", min, max)).append('\n');
        }
    }

    private static void appendFocalLengths(StringBuilder out, CameraCharacteristics info) {
        float[] lengths = info.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
        if (lengths != null && lengths.length > 0) {
            out.append(getString(R.string.CP_CameraInfo_FocalLength)).append(": ");
            for (int i = 0; i < lengths.length; i++) {
                if (i > 0) out.append(", ");
                out.append(String.format(Locale.US, "%.1f mm", lengths[i]));
            }
            out.append('\n');
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            int lenses = info.getPhysicalCameraIds().size();
            if (lenses > 1) {
                out.append(getString(R.string.CP_CameraInfo_Lenses)).append(": ").append(lenses).append('\n');
            }
        }
    }

    private static void appendSizes(StringBuilder out, CameraCharacteristics info, int maxFps) {
        StreamConfigurationMap map = info.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
        if (map == null) return;
        Size[] sizes = map.getOutputSizes(SurfaceTexture.class);
        if (sizes == null) return;

        Arrays.sort(sizes, (a, b) -> Long.compare(
                (long) b.getWidth() * b.getHeight(), (long) a.getWidth() * a.getHeight()));

        out.append(getString(R.string.CP_CameraInfo_Sizes)).append(":\n");
        for (Size size : sizes) {
            int longSide = Math.max(size.getWidth(), size.getHeight());
            int shortSide = Math.min(size.getWidth(), size.getHeight());
            if (shortSide < MIN_SHORT_SIDE || shortSide > MAX_SHORT_SIDE) continue;

            String aspect;
            if (longSide == shortSide) {
                aspect = "1:1";
            } else if (Math.abs(longSide * 3 - shortSide * 4) <= 16) {
                aspect = "4:3";
            } else if (Math.abs(longSide * 9 - shortSide * 16) <= 144) {
                aspect = "16:9";
            } else {
                continue;
            }

            out.append("  ").append(size.getWidth()).append('×').append(size.getHeight())
                    .append(" (").append(aspect).append(')');
            long frameDuration = map.getOutputMinFrameDuration(SurfaceTexture.class, size);
            int fps = frameDuration > 0 ? (int) Math.round(1_000_000_000d / frameDuration) : maxFps;
            if (fps > 0) out.append(" — ").append(fps).append(" FPS");
            if (maxFps > 0 && fps > maxFps) out.append('*');
            out.append('\n');
        }
        out.append('\n');
        out.append(getString(R.string.CP_CameraInfo_FpsNote)).append('\n');
    }

    private static void appendFeature(StringBuilder out, int name, boolean supported) {
        out.append(supported ? "✅ " : "❌ ").append(getString(name)).append('\n');
    }

    private static boolean has(int[] modes, int mode) {
        if (modes == null) return false;
        for (int value : modes) {
            if (value == mode) return true;
        }
        return false;
    }
}
