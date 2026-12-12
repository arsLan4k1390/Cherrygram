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

import org.telegram.ui.Components.InstantCameraViewBase;

import uz.unnarsx.cherrygram.camera.CameraXController;
import uz.unnarsx.cherrygram.core.configs.CherrygramCameraConfig;

public class VideoMessagesHelper {

    public CameraXController cameraXController;
    private final CameraXController.CameraLifecycle camLifecycle = new CameraXController.CameraLifecycle();

    public void prepareCameraSwitch(InstantCameraViewBase view) {

    }

    @Deprecated
    public void setZoom(float zoom) {

    }

    public boolean createFlashConfigurator(InstantCameraViewBase instantCameraView) {
        return false;
    }

    public void checkFlash(InstantCameraViewBase instantCameraView) {

    }

    public void showExposureControls(InstantCameraViewBase instantCameraView, boolean show) {

    }

    public static boolean isCamera60Fps() {
        return CherrygramCameraConfig.INSTANCE.getCameraXFpsRange() == CherrygramCameraConfig.CameraXFpsRange60;
    }

}