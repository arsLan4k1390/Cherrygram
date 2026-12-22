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

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.Activity;
import android.util.Range;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;


import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.Components.InstantCameraViewBase;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.Stories.recorder.SliderView;

import uz.unnarsx.cherrygram.camera.CameraXController;
import uz.unnarsx.cherrygram.chats.ui.WindowBlurHelper;
import uz.unnarsx.cherrygram.core.configs.CherrygramCameraConfig;

public class VideoMessagesHelper {

    public static final int ZOOM_SLIDER_MIN_GAP_DP = 8;
    public static final int CIRCLE_MIN_TOP_MARGIN_DP = 8;
    public static final float CIRCLE_MIN_FIT_SCALE = 0.6f;

    public CameraXController cameraXController;
    private final CameraXController.CameraLifecycle camLifecycle = new CameraXController.CameraLifecycle();

    public void prepareCameraSwitch(InstantCameraViewBase view) {
        if (view.zoomControlView != null) {
            view.zoomControlView.collapse();
            view.zoomControlView.prepareForCameraChange();
        }
        checkFlash(view);

        if (view.evControlView != null) {
            view.evControlView.setValue(0.5f);
        }
    }

    public boolean createFlashConfigurator(InstantCameraViewBase instantCameraView) {
        boolean isFrontFace = instantCameraView.isFrontFaceCamera();
        boolean isBackConfiguratorAvailable = instantCameraView.isRearFlashConfigurable();

        if (!isFrontFace && !isBackConfiguratorAvailable) {
            return false;
        }

        if (!instantCameraView.isFlashOn()) {
            instantCameraView.setFlashOn(true);
            checkFlash(instantCameraView);
        }

        checkFrontFaceFlashModes(instantCameraView);

        WindowBlurHelper.applyBlur(instantCameraView.getParentActivity(), 1f, 2f, isBackConfiguratorAvailable ? 0.25f : 0.15f);

        ItemOptions.makeOptions(instantCameraView.getButtonsContainer(), instantCameraView.getCameraResourcesProvider(), instantCameraView.getFlashButton(), false, false, false, true)
                .addViewIf(
                        isFrontFace,
                        new SliderView(instantCameraView.getContext(), SliderView.TYPE_WARMTH_CG)
                                .setValue(CherrygramCameraConfig.INSTANCE.getVideoMessagesFlashWarmthIntensity())
                                .setOnValueChange(value -> {
                                    instantCameraView.getFlashViews().setWarmth(value);
                                    CherrygramCameraConfig.INSTANCE.setVideoMessagesFlashWarmthIntensity(value);
                                })
                )
                .addSpaceGapCGIf(isFrontFace, 50)
                .addViewIf(
                        isFrontFace || isBackConfiguratorAvailable,
                        new SliderView(instantCameraView.getContext(), SliderView.TYPE_BRIGHTNESS_CG)
                                .setMinMax(
                                        isBackConfiguratorAvailable ? 0.1f : 0.5f,
                                        1f
                                )
                                .setValue(isFrontFace
                                        ? CherrygramCameraConfig.INSTANCE.getVideoMessagesFlashIntensity()
                                        : CherrygramCameraConfig.INSTANCE.getVideoMessagesRearFlashIntensity()
                                )
                                .setOnValueChange(value -> {
                                    if (isFrontFace) {
                                        setFrontFlashIntensity(instantCameraView, value);
                                        CherrygramCameraConfig.INSTANCE.setVideoMessagesFlashIntensity(value);
                                    } else {
                                        if (cameraXController != null) cameraXController.setRearFlashIntensity(value);
                                        CherrygramCameraConfig.INSTANCE.setVideoMessagesRearFlashIntensity(value);
                                    }
                                })
                )
                .setOnDismiss(() -> {
                    if (instantCameraView != null) {
                        WindowBlurHelper.applyBlur(instantCameraView.getParentActivity(), 0f);
                    }
                })
                .setDimAlpha(0)
                .setGravity(Gravity.RIGHT)
                .translate(dp(46), -dp(isBackConfiguratorAvailable ? 130 : 170))
                .setBackgroundColor(0xbb1b1b1b)
                .show();
        return true;
    }

    private void checkFrontFaceFlashModes(InstantCameraViewBase instantCameraView) {
        instantCameraView.getFlashViews().setWarmth(CherrygramCameraConfig.INSTANCE.getVideoMessagesFlashWarmthIntensity());
    }

    public void checkFlash(InstantCameraViewBase instantCameraView) {
        instantCameraView.applyFlashState();
    }

    private void setFrontFlashIntensity(InstantCameraViewBase instantCameraView, float value) {
        AndroidUtilities.runOnUIThread(() -> {
            Activity activity = instantCameraView.getParentActivity();
            if (activity == null) activity = LaunchActivity.instance;
            if (activity == null || activity.isFinishing()) return;

            Window window = activity.getWindow();
            if (window == null) return;

            WindowManager.LayoutParams params = new WindowManager.LayoutParams();
            params.copyFrom(window.getAttributes());
            params.screenBrightness = value;

            window.setAttributes(params);
        });
    }

    public void showExposureControls(InstantCameraViewBase instantCameraView, boolean show) {
        if (instantCameraView.evControlView == null) {
            return;
        }
        if (instantCameraView.evControlView.getTag() != null && show || instantCameraView.evControlView.getTag() == null && !show) {
            if (show) {
                if (instantCameraView.evControlHideRunnable != null) {
                    AndroidUtilities.cancelRunOnUIThread(instantCameraView.evControlHideRunnable);
                }
                AndroidUtilities.runOnUIThread(instantCameraView.evControlHideRunnable = () -> {
                    showExposureControls(instantCameraView, false);
                    instantCameraView.evControlHideRunnable = null;
                    instantCameraView.evControlView.setVisibility(View.INVISIBLE);
                }, 3000);
            }
            return;
        }
        if (instantCameraView.evControlAnimation != null) {
            instantCameraView.evControlAnimation.cancel();
        }
        instantCameraView.evControlView.setTag(show ? 1 : null);
        instantCameraView.evControlAnimation = new AnimatorSet();
        instantCameraView.evControlAnimation.setDuration(500);
        instantCameraView.evControlAnimation.playTogether(ObjectAnimator.ofFloat(instantCameraView.evControlView, View.ALPHA, show ? 1.0f : 0.0f));
        instantCameraView.evControlAnimation.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                instantCameraView.evControlAnimation = null;
            }
        });
        instantCameraView.evControlAnimation.start();
        if (show) {
            AndroidUtilities.runOnUIThread(instantCameraView.evControlHideRunnable = () -> {
                showExposureControls(instantCameraView, false);
                instantCameraView.evControlHideRunnable = null;
                instantCameraView.evControlView.setVisibility(View.INVISIBLE);
            }, 3000);
        }
    }

    public static Range<Integer> getCameraXFpsRange() {
        return isCamera60Fps() ? new Range<>(60, 60) : new Range<>(30, 30);
    }

    public static boolean isCamera60Fps() {
        return CherrygramCameraConfig.INSTANCE.getCameraXFpsRange() == CherrygramCameraConfig.CameraXFpsRange60;
    }

}