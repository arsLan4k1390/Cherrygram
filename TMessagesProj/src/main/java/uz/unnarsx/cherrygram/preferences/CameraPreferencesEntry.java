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

package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.getString;

import static uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper.applySpan;

import android.content.Context;
import android.util.Size;
import android.view.View;

import androidx.camera.video.Quality;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.SimpleActionBarMenuItem;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.utils.recorder.round.RoundVideoSession;
import org.telegram.utils.settings.SharedSettings;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import uz.unnarsx.cherrygram.camera.CameraCapabilitiesInfo;
import uz.unnarsx.cherrygram.camera.CameraTypeSelector;
import uz.unnarsx.cherrygram.camera.CameraXUtils;
import uz.unnarsx.cherrygram.camera.roundvideo.VideoMessagesHelper;
import uz.unnarsx.cherrygram.core.configs.CherrygramCameraConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramCoreConfig;
import uz.unnarsx.cherrygram.core.firebase.FirebaseAnalyticsHelper;
import uz.unnarsx.cherrygram.core.helpers.DeeplinkHelper;
import uz.unnarsx.cherrygram.helpers.ui.PopupHelper;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

public class CameraPreferencesEntry extends BaseCGPreferencesEntry {

    private final int cameraTypeSelectorRow = 0;

    private final int disableAttachCameraRow = 1;
    private final int cameraAspectRatioRow = 2;

    private final int cameraUseDualCameraRow = 3;
    private final int rearCamRow = 4;
    private final int startFromUltraWideRow = 5;

    private final int cameraXQualityRow = 6;
    private final int cameraXFpsRangeRow = 7;

    private final int cameraEnhancementsRow = 8;
    private final int opticalStabilisationRow = 9;
    private final int videoStabilisationRow = 10;
    private final int continuousAutofocusRow = 11;
    private final int noiceReductionRow = 12;
    private final int faceDetectionRow = 13;
    private final int bokehEffectRow = 14;

    private final int exposureSliderRow = 15;
    private final int cameraControlButtonsRow = 16;

    private final int outputResolutionRow = 17;
    private final int newEncoderBitrateRow = 19;

    private static final int[] NEW_ENCODER_BITRATES = {
            750_000,
            1_000_000,
            1_200_000
    };

    private static final int MENU_OTHER = 1;
    private static final int MENU_CAMERA_INFO = 2;

    private SimpleActionBarMenuItem otherItem;

    private boolean expandedCameraEnhancementsSection = false;

    private static final Set<String> ENHANCEMENTS_SECTION_SLUGS = Set.of(
            ""
    );

    @Override
    protected CharSequence getTitle() {
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("camera_preferences_screen");
        return getString(R.string.CP_Category_Camera);
    }

    @Override
    protected String getKey() {
        return DeeplinkHelper.DeepLinksRepo.CG_Camera;
    }

    @Override
    public View createView(Context context) {
        simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == MENU_CAMERA_INFO) {
                    showCameraInfo();
                }
            }
        });
        otherItem = simpleActionBar.createMenu().addItem(MENU_OTHER, R.drawable.ic_ab_other);
        otherItem.setContentDescription(getString(R.string.AccDescrMoreOptions));
        otherItem.addSubItem(MENU_CAMERA_INFO, R.drawable.msg_info, getString(R.string.CP_CameraInfo));
        otherItem.setShown(CameraXUtils.isCurrentCameraCameraX(), false);

        return super.createView(context);
    }

    private void showCameraInfo() {
        Context context = getContext();
        if (context == null) return;

        String info = CameraCapabilitiesInfo.build(context);
        showDialog(new AlertDialog.Builder(context, resourcesProvider)
                .setTitle(getString(R.string.CP_CameraInfo))
                .setMessage(info)
                .setPositiveButton(getString(R.string.OK), null)
                .setNeutralButton(getString(R.string.Copy), (dialog, which) -> {
                    AndroidUtilities.addToClipboard(info);
                    BulletinFactory.of(this).createCopyBulletin(getString(R.string.TextCopied)).show();
                })
                .create());
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (CameraXUtils.isCameraXSupported()) {
            items.add(UItem.asHeader(getString(R.string.CP_CameraType)));
            items.add(SettingsHelper.asCustomWithBackground(new CameraTypeSelector(getContext()) {
                @Override
                protected void onSelectedCamera(int cameraSelected) {
                    super.onSelectedCamera(cameraSelected);

                    CherrygramCameraConfig.INSTANCE.setCameraType(cameraSelected);

                    if (otherItem != null) {
                        otherItem.setShown(CameraXUtils.isCurrentCameraCameraX(), true);
                    }
                    updateRows(true);
                }
            })
                .slug("cameraType")
            );
            items.add(UItem.asShadow(null));
        }

        items.add(UItem.asHeader(getString(R.string.CP_Category_Camera)));
        items.add(SettingsHelper.asSwitchCG(disableAttachCameraRow, getString(R.string.CP_DisableCam), getString(R.string.CP_DisableCam_Desc))
                .setChecked(CherrygramCameraConfig.INSTANCE.getDisableAttachCamera())
                .slug("disableAttachCamera")
        );
        items.add(UItem.asButton(cameraAspectRatioRow, getString(R.string.CP_CameraAspectRatio), getCameraAspectRatio())
                .slug("aspectRatio")
        );
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.CP_Header_Videomessages)));
        items.add(SettingsHelper.asSwitchCG(cameraUseDualCameraRow, getString(R.string.CP_CameraDualCamera), getString(R.string.CP_CameraDualCamera_Desc))
                .setChecked(CherrygramCameraConfig.INSTANCE.getUseDualCamera())
                .slug("dualCamera")
        );
        items.add(SettingsHelper.asSwitchCG(rearCamRow, getString(R.string.CP_RearCam), getString(R.string.CP_RearCam_Desc))
                .setChecked(CherrygramCameraConfig.INSTANCE.getRearCam())
                .slug("rearCamera")
        );
        if (CameraXUtils.isCurrentCameraCameraX()) {
            items.add(SettingsHelper.asSwitchCG(startFromUltraWideRow, getString(R.string.CP_CameraUW), getString(R.string.CP_CameraUW_Desc))
                    .setChecked(CherrygramCameraConfig.INSTANCE.getStartFromUltraWideCam())
                    .slug("startFromUW")
            );
        }

        items.add(UItem.asShadow(null));
        items.add(UItem.asButton(cameraXQualityRow, getString(R.string.CP_CameraQuality), getCameraQuality())
                .slug("cameraQuality")
        );
        items.add(UItem.asButton(outputResolutionRow, getString(R.string.RoundVideoOutputResolution), SharedSettings.roundVideoOutputResolution.get().getSize() + "p")
                .slug("outputResolution")
        );
        items.add(UItem.asButton(newEncoderBitrateRow, getString(R.string.RoundVideoBitrate), formatBitrate(SharedSettings.roundVideoVideoBitrate.get()))
                .slug("bitrate")
        );
        items.add(UItem.asButton(cameraXFpsRangeRow, "FPS", getCameraXFpsRange())
                .slug("fps")
        );
        items.add(UItem.asShadow(getString(R.string.RoundVideoGeneralInfo)));
        items.add(
                SettingsHelper.asExpandableSwitch(
                        cameraEnhancementsRow,
                        R.drawable.magic_stick_solar,
                        getString(R.string.CP_CategoryEnhancements),
                        getArchiveStoriesCountText()
                )
                .setChecked(useCaptureRequestOptions())
                .setCollapsed(!expandedCameraEnhancementsSection)
                .setClickCallback(v -> {
                    boolean newValue = !(useCaptureRequestOptions());

                    CherrygramCameraConfig.INSTANCE.setOpticalStabilisation(newValue);
                    CherrygramCameraConfig.INSTANCE.setVideoStabilisation(newValue);
                    CherrygramCameraConfig.INSTANCE.setContinuousAutofocus(newValue);
                    CherrygramCameraConfig.INSTANCE.setNoiceReduction(newValue);
                    CherrygramCameraConfig.INSTANCE.setFaceDetection(newValue);
                    CherrygramCameraConfig.INSTANCE.setBokehEffect(newValue);

                    expandedCameraEnhancementsSection = !expandedCameraEnhancementsSection;
                    updateRows(true);
                })
        );
        if (expandedCameraEnhancementsSection) {
            items.add(UItem.asRoundCheckbox(opticalStabilisationRow, getString(R.string.CP_OpticalStabilisation))
                    .setChecked(CherrygramCameraConfig.INSTANCE.getOpticalStabilisation())
                    .setPad(1)
            );

            items.add(UItem.asRoundCheckbox(videoStabilisationRow, getString(R.string.CP_VideoStabilisation))
                    .setChecked(CherrygramCameraConfig.INSTANCE.getVideoStabilisation())
                    .setPad(1)
            );

            if (CameraXUtils.isCurrentCameraCameraX()) {
                items.add(UItem.asRoundCheckbox(continuousAutofocusRow, getString(R.string.CP_ContinuousAutofocus))
                        .setChecked(CherrygramCameraConfig.INSTANCE.getContinuousAutofocus())
                        .setPad(1)
                );
            }

            items.add(UItem.asRoundCheckbox(noiceReductionRow, getString(R.string.CP_NoiseReduction))
                    .setChecked(CherrygramCameraConfig.INSTANCE.getNoiceReduction())
                    .setPad(1)
            );

            items.add(UItem.asRoundCheckbox(faceDetectionRow, getString(R.string.CP_FaceDetection))
                    .setChecked(CherrygramCameraConfig.INSTANCE.getFaceDetection())
                    .setPad(1)
            );

            if (isBokehAvailable()) {
                items.add(UItem.asRoundCheckbox(bokehEffectRow, applySpan(getString(R.string.CP_BokehEffect), "BETA", Theme.key_cgGradient2, resourcesProvider))
                        .setChecked(CherrygramCameraConfig.INSTANCE.getBokehEffect())
                        .setPad(1)
                );
            }
        }
        items.add(UItem.asShadow(getString(R.string.CP_EnhancementsNote)));

        if (CameraXUtils.isCurrentCameraCameraX()) {
            items.add(UItem.asButton(exposureSliderRow, getString(R.string.CP_ExposureSliderPosition), getExposureSliderPosition())
                    .slug("exposureSlider")
            );
        }
        items.add(SettingsHelper.asSwitchCG(cameraControlButtonsRow, getString(R.string.CP_CenterCameraControlButtons), getString(R.string.CP_CenterCameraControlButtons_Desc))
                .setChecked(CherrygramCameraConfig.INSTANCE.getCenterCameraControlButtons())
                .slug("centerControlButtons")
        );
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == disableAttachCameraRow) {
            CherrygramCameraConfig.INSTANCE.setDisableAttachCamera(!CherrygramCameraConfig.INSTANCE.getDisableAttachCamera());
            SettingsHelper.updateCheckState(view, CherrygramCameraConfig.INSTANCE.getDisableAttachCamera());
        } else if (item.id == cameraAspectRatioRow) {
            showAspectRatioSelector(getContext(), () -> SettingsHelper.updateButtonValue(view, getCameraAspectRatio()));
        } else if (item.id == cameraUseDualCameraRow) {
            CherrygramCameraConfig.INSTANCE.setUseDualCamera(!CherrygramCameraConfig.INSTANCE.getUseDualCamera());
            SettingsHelper.updateCheckState(view, CherrygramCameraConfig.INSTANCE.getUseDualCamera());

            if (CameraXUtils.isCurrentCameraCameraX()) {
                CherrygramCameraConfig.INSTANCE.setCameraAspectRatio(CherrygramCameraConfig.Camera4to3);
            }

            updateRows(true);
        } else if (item.id == rearCamRow) {
            CherrygramCameraConfig.INSTANCE.setRearCam(!CherrygramCameraConfig.INSTANCE.getRearCam());
            SettingsHelper.updateCheckState(view, CherrygramCameraConfig.INSTANCE.getRearCam());
        } else if (item.id == startFromUltraWideRow) {
            CherrygramCameraConfig.INSTANCE.setStartFromUltraWideCam(!CherrygramCameraConfig.INSTANCE.getStartFromUltraWideCam());
            SettingsHelper.updateCheckState(view, CherrygramCameraConfig.INSTANCE.getStartFromUltraWideCam());
        } else if (item.id == cameraXQualityRow && !CameraXUtils.isCurrentCameraCameraX()) {
            ArrayList<String> configStringKeys = new ArrayList<>();
            for (RoundVideoSession.CameraResolution resolution : RoundVideoSession.CameraResolution.values()) {
                configStringKeys.add(getTelegramCameraResolution(resolution));
            }
            PopupHelper.show(configStringKeys, getString(R.string.CP_CameraQuality), SharedSettings.roundVideoCameraResolution.get().ordinal(), getContext(), i -> {
                SharedSettings.roundVideoCameraResolution.set(RoundVideoSession.CameraResolution.values()[i]);
                SettingsHelper.updateButtonValue(view, getCameraQuality());
            });
        } else if (item.id == cameraXQualityRow) {
            Map<Quality, Size> availableSizes;
            try {
                availableSizes = CameraXUtils.getAvailableVideoSizes();
            } catch (Exception e) {
                availableSizes = new HashMap<>();
            }
            Stream<Integer> tmp = availableSizes.values().stream().sorted(Comparator.comparingInt(Size::getWidth).reversed()).map(Size::getHeight).distinct();
            ArrayList<Integer> types = tmp.collect(Collectors.toCollection(ArrayList::new));
            if (types.isEmpty()) {
                // Sizes are loaded asynchronously at startup; never show an empty list.
                CameraXUtils.loadCameraXSizes();
                types.addAll(Arrays.asList(2160, 1080, 720));
            }
            ArrayList<String> arrayList = types.stream().map(p -> p + "p").collect(Collectors.toCollection(ArrayList::new));

            PopupHelper.show(arrayList, getString(R.string.CP_CameraQuality), types.indexOf(CherrygramCameraConfig.INSTANCE.getCameraResolution()), getContext(), i -> {
                CherrygramCameraConfig.INSTANCE.setCameraResolution(types.get(i));
                SettingsHelper.updateButtonValue(view, CherrygramCameraConfig.INSTANCE.getCameraResolution() + "p");
            });
        } else if (item.id == cameraXFpsRangeRow) {
            ArrayList<String> configStringKeys = new ArrayList<>();
            ArrayList<Integer> configValues = new ArrayList<>();

            configStringKeys.add("30");
            configValues.add(CherrygramCameraConfig.CameraXFpsRange30);

            configStringKeys.add("60");
            configValues.add(CherrygramCameraConfig.CameraXFpsRange60);

            PopupHelper.show(configStringKeys, "FPS", configValues.indexOf(CherrygramCameraConfig.INSTANCE.getCameraXFpsRange()), getContext(), i -> {
                CherrygramCameraConfig.INSTANCE.setCameraXFpsRange(configValues.get(i));
                SettingsHelper.updateButtonValue(view, getCameraXFpsRange());
            });
        } else if (item.id == cameraEnhancementsRow) {
            expandedCameraEnhancementsSection = !expandedCameraEnhancementsSection;
            item.collapsed = !item.collapsed;

            updateRows(true);
        } else if (item.id == opticalStabilisationRow) {
            CherrygramCameraConfig.INSTANCE.setOpticalStabilisation(!CherrygramCameraConfig.INSTANCE.getOpticalStabilisation());
            updateRows(true);
        } else if (item.id == videoStabilisationRow) {
            CherrygramCameraConfig.INSTANCE.setVideoStabilisation(!CherrygramCameraConfig.INSTANCE.getVideoStabilisation());
            updateRows(true);
        } else if (item.id == continuousAutofocusRow) {
            CherrygramCameraConfig.INSTANCE.setContinuousAutofocus(!CherrygramCameraConfig.INSTANCE.getContinuousAutofocus());
            updateRows(true);
        } else if (item.id == noiceReductionRow) {
            CherrygramCameraConfig.INSTANCE.setNoiceReduction(!CherrygramCameraConfig.INSTANCE.getNoiceReduction());
            updateRows(true);
        } else if (item.id == faceDetectionRow) {
            CherrygramCameraConfig.INSTANCE.setFaceDetection(!CherrygramCameraConfig.INSTANCE.getFaceDetection());
            updateRows(true);
        } else if (item.id == bokehEffectRow) {
            CherrygramCameraConfig.INSTANCE.setBokehEffect(!CherrygramCameraConfig.INSTANCE.getBokehEffect());
            updateRows(true);
        } else if (item.id == exposureSliderRow) {
            ArrayList<String> configStringKeys = new ArrayList<>();
            ArrayList<Integer> configValues = new ArrayList<>();

            /*configStringKeys.add(getString(R.string.CP_ZoomSliderPosition_Bottom));
            configValues.add(CherrygramCameraConfig.EXPOSURE_SLIDER_BOTTOM);*/

            configStringKeys.add(getString(R.string.CP_ZoomSliderPosition_Right));
            configValues.add(CherrygramCameraConfig.EXPOSURE_SLIDER_RIGHT);

            configStringKeys.add(getString(R.string.CP_ZoomSliderPosition_Left));
            configValues.add(CherrygramCameraConfig.EXPOSURE_SLIDER_LEFT);

            configStringKeys.add(getString(R.string.Disable));
            configValues.add(CherrygramCameraConfig.EXPOSURE_SLIDER_NONE);

            PopupHelper.show(configStringKeys, getString(R.string.CP_ExposureSliderPosition), configValues.indexOf(CherrygramCameraConfig.INSTANCE.getExposureSlider()), getContext(), i -> {
                CherrygramCameraConfig.INSTANCE.setExposureSlider(configValues.get(i));
                SettingsHelper.updateButtonValue(view, getExposureSliderPosition());
            });
        } else if (item.id == cameraControlButtonsRow) {
            CherrygramCameraConfig.INSTANCE.setCenterCameraControlButtons(!CherrygramCameraConfig.INSTANCE.getCenterCameraControlButtons());
            SettingsHelper.updateCheckState(view, CherrygramCameraConfig.INSTANCE.getCenterCameraControlButtons());
        } else if (item.id == outputResolutionRow) {
            RoundVideoSession.OutputResolution[] resolutions = {
                    RoundVideoSession.OutputResolution.P512,
                    RoundVideoSession.OutputResolution.P480,
                    RoundVideoSession.OutputResolution.P360
            };
            ArrayList<String> configStringKeys = new ArrayList<>();
            for (RoundVideoSession.OutputResolution resolution : resolutions) {
                configStringKeys.add(resolution.getSize() + "p");
            }

            PopupHelper.show(configStringKeys, getString(R.string.RoundVideoOutputResolution), Arrays.asList(resolutions).indexOf(SharedSettings.roundVideoOutputResolution.get()), getContext(), i -> {
                SharedSettings.roundVideoOutputResolution.set(resolutions[i]);
                SettingsHelper.updateButtonValue(view, SharedSettings.roundVideoOutputResolution.get().getSize() + "p");
            });
        } else if (item.id == newEncoderBitrateRow) {
            ArrayList<String> configStringKeys = new ArrayList<>();
            ArrayList<Integer> configValues = new ArrayList<>();
            for (int bitrate : NEW_ENCODER_BITRATES) {
                configStringKeys.add(formatBitrate(bitrate));
                configValues.add(bitrate);
            }

            PopupHelper.show(configStringKeys, getString(R.string.RoundVideoBitrate), configValues.indexOf(SharedSettings.roundVideoVideoBitrate.get()), getContext(), i -> {
                SharedSettings.roundVideoVideoBitrate.set(configValues.get(i));
                SettingsHelper.updateButtonValue(view, formatBitrate(SharedSettings.roundVideoVideoBitrate.get()));
            });
        }
    }

    @Override
    public void scrollToRow(String slug, Runnable unknown) {
        boolean needsExpand = false;
        if (ENHANCEMENTS_SECTION_SLUGS.contains(slug) && !expandedCameraEnhancementsSection) {
            expandedCameraEnhancementsSection = true;
            needsExpand = true;
        }
        if (needsExpand) {
            updateRows(true);
        }
        super.scrollToRow(slug, unknown);
    }

    private String getArchiveStoriesCountText() {
        int count = 0;

        if (CherrygramCameraConfig.INSTANCE.getOpticalStabilisation()) count++;
        if (CherrygramCameraConfig.INSTANCE.getVideoStabilisation()) count++;
        if (CherrygramCameraConfig.INSTANCE.getContinuousAutofocus() && CameraXUtils.isCurrentCameraCameraX()) count++;
        if (CherrygramCameraConfig.INSTANCE.getNoiceReduction()) count++;
        if (CherrygramCameraConfig.INSTANCE.getFaceDetection()) count++;
        if (CherrygramCameraConfig.INSTANCE.getBokehEffect() && isBokehAvailable()) count++;

        int total = 4 + (CameraXUtils.isCurrentCameraCameraX() ? 1 : 0) + (isBokehAvailable() ? 1 : 0);
        return count + "/" + total;
    }

    private boolean useCaptureRequestOptions() {
        return CherrygramCameraConfig.INSTANCE.getOpticalStabilisation() || CherrygramCameraConfig.INSTANCE.getVideoStabilisation()
                || (CherrygramCameraConfig.INSTANCE.getContinuousAutofocus() && CameraXUtils.isCurrentCameraCameraX())
                || CherrygramCameraConfig.INSTANCE.getNoiceReduction()
                || CherrygramCameraConfig.INSTANCE.getFaceDetection()
                || (CherrygramCameraConfig.INSTANCE.getBokehEffect() && isBokehAvailable());
    }

    public static void showAspectRatioSelector(Context context, Runnable runnable) {
        ArrayList<String> configStringKeys = new ArrayList<>();
        ArrayList<Integer> configValues = new ArrayList<>();

        configStringKeys.add("1:1");
        configValues.add(CherrygramCameraConfig.Camera1to1);

        configStringKeys.add("4:3");
        configValues.add(CherrygramCameraConfig.Camera4to3);

        configStringKeys.add("16:9");
        configValues.add(CherrygramCameraConfig.Camera16to9);

        if (!CherrygramCameraConfig.INSTANCE.getUseDualCamera() && CameraXUtils.isCurrentCameraCameraX()) {
            configStringKeys.add(getString(R.string.Default));
            configValues.add(CherrygramCameraConfig.CameraAspectDefault);
        }

        PopupHelper.show(configStringKeys, getString(R.string.CP_CameraAspectRatio), configValues.indexOf(CherrygramCameraConfig.INSTANCE.getCameraAspectRatio()), context, i -> {
            CherrygramCameraConfig.INSTANCE.setCameraAspectRatio(configValues.get(i));
            if (runnable != null) runnable.run();
        });
    }

    private boolean isBokehAvailable() {
        return CameraXUtils.isCurrentCameraCameraX()
//                && !CherrygramCameraConfig.INSTANCE.getUseDualCamera()
                && SharedConfig.getDevicePerformanceClass() >= SharedConfig.PERFORMANCE_CLASS_AVERAGE; // PERFORMANCE_CLASS_HIGH
    }

    public static String getCameraName() {
        return switch (CherrygramCameraConfig.INSTANCE.getCameraType()) {
            case CherrygramCameraConfig.CAMERA_X -> "CameraX";
            default -> "Telegram";
        };
    }

    private static String getCameraAspectRatio()  {
        return switch (CherrygramCameraConfig.INSTANCE.getCameraAspectRatio()) {
            case CherrygramCameraConfig.Camera1to1 -> "1:1";
            case CherrygramCameraConfig.Camera4to3 -> "4:3";
            case CherrygramCameraConfig.Camera16to9 -> "16:9";
            default -> getString(R.string.Default);
        };
    }

    private static String getCameraQuality() {
        return CameraXUtils.isCurrentCameraCameraX()
                ? CherrygramCameraConfig.INSTANCE.getCameraResolution() + "p"
                : getTelegramCameraResolution(SharedSettings.roundVideoCameraResolution.get());
    }

    private static String getTelegramCameraResolution(RoundVideoSession.CameraResolution resolution) {
        return switch (resolution) {
            case HIGH -> getString(R.string.RoundVideoCameraResolutionHigh);
            case MEDIUM -> getString(R.string.RoundVideoCameraResolutionMedium);
            default -> getString(R.string.RoundVideoCameraResolutionLow);
        };
    }

    private String getCameraXFpsRange() {
        return VideoMessagesHelper.isCamera60Fps() ? "60" : "30";
    }

    private String getExposureSliderPosition() {
        return switch (CherrygramCameraConfig.INSTANCE.getExposureSlider()) {
            case CherrygramCameraConfig.EXPOSURE_SLIDER_BOTTOM -> getString(R.string.CP_ZoomSliderPosition_Bottom);
            case CherrygramCameraConfig.EXPOSURE_SLIDER_RIGHT -> getString(R.string.CP_ZoomSliderPosition_Right);
            case CherrygramCameraConfig.EXPOSURE_SLIDER_LEFT -> getString(R.string.CP_ZoomSliderPosition_Left);
            default -> getString(R.string.Disable);
        };
    }

    private String formatBitrate(int bitrate) {
        if (bitrate % 1_000_000 == 0) {
            return (bitrate / 1_000_000) + " Mbps";
        }
        if (bitrate > 1_000_000) {
            return String.format(Locale.US, "%.1f Mbps", bitrate / 1_000_000f);
        }
        return (bitrate / 1_000) + " kbps";
    }

}