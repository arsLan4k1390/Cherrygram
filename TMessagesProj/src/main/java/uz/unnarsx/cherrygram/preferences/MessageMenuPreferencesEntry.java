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

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import static uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper.applyProSpan;

import android.os.Build;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;
import uz.unnarsx.cherrygram.core.firebase.FirebaseAnalyticsHelper;
import uz.unnarsx.cherrygram.core.helpers.DeeplinkHelper;
import uz.unnarsx.cherrygram.donates.DonatesManager;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;
import uz.unnarsx.cherrygram.preferences.messagemenu.MessageMenuDemoBubbleView;
import uz.unnarsx.cherrygram.preferences.messagemenu.MessageMenuDemoOverlay;
import uz.unnarsx.cherrygram.preferences.messagemenu.MessageMenuItemsModel;
import uz.unnarsx.cherrygram.preferences.messagemenu.MessageMenuPreviewCell;
import uz.unnarsx.cherrygram.preferences.messagemenu.MessageMenuProBannerCell;
import uz.unnarsx.cherrygram.preferences.messagemenu.MessageMenuProSheet;
import uz.unnarsx.cherrygram.premium.PremiumLicense;

public class MessageMenuPreferencesEntry extends BaseCGPreferencesEntry {

    private final int enableNewMessageMenuRow = 1;
    private final int useNativeBlurRow = 2;
    private final int openByLongPressRow = 3;
    private final int fixAnimationDurationRow = 4;
    private final int showWholeAlbumRow = 5;
    private final int rememberKeyboardStateRow = 6;

    private final int messageMenuItemsRow = 7;
    private final int messageMenuItemsCompactViewRow = 8;

    private final int previewRow = 9;
    private final int proBannerRow = 10;

    private static final String PRO_BANNER_SLUG = "howItWorks";

    private MessageMenuPreviewCell previewCell;
    private MessageMenuProBannerCell proBannerCell;
    private MessageMenuDemoOverlay demoOverlay;
    private boolean forceCompactOnce;
    private boolean destroyed;

    @Override
    protected CharSequence getTitle() {
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("message_menu_preferences_screen");
        return getString(R.string.CP_MessageMenu);
    }

    @Override
    protected String getKey() {
        return DeeplinkHelper.DeepLinksRepo.CG_Message_Menu;
    }

    private static boolean requireDonateIos() {
        return !PremiumLicense.isFeatureUnlocked(PremiumLicense.FEATURE_IOS_MESSAGE_MENU);
    }

    private static boolean requireDonateCompact() {
        return !DonatesManager.INSTANCE.checkAllDonatedAccounts() && !DonatesManager.INSTANCE.checkAllDonatedAccountsForMarketplace();
    }

    @Override
    public void onResume() {
        super.onResume();
        updateRows(false);
    }

    @Override
    public boolean onBackPressed(boolean invoked) {
        if (demoOverlay != null) {
            if (invoked) demoOverlay.close();
            return false;
        }
        return super.onBackPressed(invoked);
    }

    @Override
    public void onFragmentDestroy() {
        destroyed = true;
        if (demoOverlay != null) {
            demoOverlay.dismiss();
            demoOverlay = null;
        }
        super.onFragmentDestroy();
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        boolean requireDonate = requireDonateIos();
        boolean requireDonate2 = requireDonateCompact();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (previewCell == null) {
                previewCell = new MessageMenuPreviewCell(getContext(), MessageMenuPreviewCell.MODE_TRIGGER, currentAccount, getResourceProvider());
                previewCell.setDelegate((cell, bubble) -> openDemoMenu(bubble));
            }
            previewCell.setPreviewBadgeVisible(requireDonate);
            previewCell.updateHint(false);
            final UItem space = SettingsHelper.asSpaceCG(dp(8));
            space.id = -1;
            space.transparent = true;
            items.add(space);
            items.add(SettingsHelper.asCustomWithBackground(previewRow, previewCell, MessageMenuPreviewCell.TRIGGER_HEIGHT));

            if (proBannerCell == null) {
                proBannerCell = new MessageMenuProBannerCell(getContext(), getResourceProvider());
                proBannerCell.setOnClickListener(v -> showProSheet(MessageMenuProSheet.PAGE_IOS));
                proBannerCell.setOnLongClickListener(v -> {
                    final int position = listView.findPositionByItemSlug(PRO_BANNER_SLUG);
                    final UItem bannerItem = position >= 0 ? listView.adapter.getItem(position) : null;
                    return bannerItem != null && handleItemLongClick(listView, bannerItem, v, position, 0, 0);
                });
            }
            items.add(SettingsHelper.asCustomWithBackground(proBannerRow, proBannerCell, MessageMenuProBannerCell.HEIGHT)
                    .slug(PRO_BANNER_SLUG));
            items.add(UItem.asShadow(null));

            items.add(UItem.asHeader(getString(R.string.AP_Header_Appearance)));
            items.add(
                    SettingsHelper.asSwitchCG
                            (
                                    enableNewMessageMenuRow,
                                    applyProSpan(getString(R.string.CP_BlurMessageMenu), getResourceProvider()),
                                    getString(R.string.CP_BlurMessageMenu_Desc)
                            )
                    .setChecked(CherrygramMessagesConfig.INSTANCE.getBlurMessageMenuBackground())
                    .setLocked(requireDonate)
                    .slug("iosMsgMenu")
            );
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                items.add(SettingsHelper.asSwitchCG(useNativeBlurRow, getString(R.string.CP_MessageMenuNativeBlur), getString(R.string.CP_MessageMenuNativeBlur_Desc))
                        .setChecked(CherrygramMessagesConfig.INSTANCE.getMsgMenuNativeBlur())
                        .setEnabled(CherrygramMessagesConfig.INSTANCE.getBlurMessageMenuBackground())
                        .slug("nativeBlur")
                );
            }
            items.add(UItem.asShadow(null));
            items.add(
                    SettingsHelper.asSwitchCG
                            (
                                    openByLongPressRow,
                                    getString(R.string.CG_MsgMenuOpenByLongPress),
                                    getString(R.string.CG_MsgMenuOpenByLongPress_Desc)
                            )
                    .setChecked(CherrygramMessagesConfig.INSTANCE.getMsgMenuOpenByLongPress())
                    .setEnabled(CherrygramMessagesConfig.INSTANCE.getBlurMessageMenuBackground())
                    .slug("openByLongPress")
            );
            items.add(
                    SettingsHelper.asSwitchCG
                            (
                                    showWholeAlbumRow,
                                    getString(R.string.CG_MsgMenuShowWholeAlbum),
                                    getString(R.string.CG_MsgMenuShowWholeAlbum_Desc)
                            )
                    .setChecked(CherrygramMessagesConfig.INSTANCE.getMsgMenuShowWholeAlbum())
                    .setEnabled(CherrygramMessagesConfig.INSTANCE.getBlurMessageMenuBackground())
                    .slug("showWholeAlbum")
            );
            items.add(SettingsHelper.asSwitchCG(rememberKeyboardStateRow, getString(R.string.CP_RememberKeyboardState))
                    .setChecked(CherrygramMessagesConfig.INSTANCE.getRememberKeyboardState())
                    .setEnabled(CherrygramMessagesConfig.INSTANCE.getBlurMessageMenuBackground())
                    .slug("rememberKbdState")
            );
            /*if (CherrygramCoreConfig.isDevBuild()) {
                items.add(SettingsHelper.asSwitchCG(fixAnimationDurationRow, "Fix animation duration")
                        .setChecked(CherrygramMessagesConfig.INSTANCE.getFixMsgMenuAnimation())
                        .setEnabled(CherrygramMessagesConfig.INSTANCE.getBlurMessageMenuBackground())
                );
            }*/
            items.add(UItem.asShadow(null));
        }

        items.add(UItem.asHeader(getString(R.string.LocalMiscellaneousCache)));
        items.add(UItem.asButton(
                        messageMenuItemsRow,
                        R.drawable.msg_list,
                        getString(R.string.CP_MessageMenuItems),
                        LocaleController.formatString(R.string.Of, MessageMenuItemsModel.countEnabled(), MessageMenuItemsModel.countAll())
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Message_Menu_Items)
        );
        items.add(
                SettingsHelper.asSwitchCG
                        (
                            messageMenuItemsCompactViewRow,
                            applyProSpan(getString(R.string.CP_MessageMenuCompactLayout), getResourceProvider()),
                            getString(R.string.CP_MessageMenuCompactLayout_Desc) + "\n\n" + getString(R.string.CP_MessageMenuCompactLayout_Dot)
                        )
                .setChecked(CherrygramMessagesConfig.INSTANCE.getMsgMenuItemsCompactView())
                .setLocked(requireDonate2)
                .slug("compactMsgMenu")
        );
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        boolean requireDonate;

        if (item.id == messageMenuItemsCompactViewRow) {
            requireDonate = requireDonateCompact();
        } else {
            requireDonate = requireDonateIos();
        }

        var holder = listView.findViewHolderForAdapterPosition(position);
        if (holder == null || !listView.adapter.isEnabled(holder)) {
            return;
        }
        if (requireDonate && item.id != messageMenuItemsRow) {
            if (item.id == messageMenuItemsCompactViewRow) {
                showProSheet(MessageMenuProSheet.PAGE_COMPACT);
            } else {
                showProSheet(MessageMenuProSheet.PAGE_IOS);
            }
            return;
        }

        if (item.id == enableNewMessageMenuRow) {
            DonatesManager.INSTANCE.syncFeatureUsage(5);
            CherrygramMessagesConfig.INSTANCE.setBlurMessageMenuBackground(!CherrygramMessagesConfig.INSTANCE.getBlurMessageMenuBackground());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getBlurMessageMenuBackground());

            updateRows(true);
        } else if (item.id == useNativeBlurRow) {
            CherrygramMessagesConfig.INSTANCE.setMsgMenuNativeBlur(!CherrygramMessagesConfig.INSTANCE.getMsgMenuNativeBlur());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getMsgMenuNativeBlur());
        } else if (item.id == openByLongPressRow) {
            CherrygramMessagesConfig.INSTANCE.setMsgMenuOpenByLongPress(!CherrygramMessagesConfig.INSTANCE.getMsgMenuOpenByLongPress());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getMsgMenuOpenByLongPress());
            if (previewCell != null) previewCell.updateHint(true);
        } else if (item.id == fixAnimationDurationRow) {
            CherrygramMessagesConfig.INSTANCE.setFixMsgMenuAnimation(!CherrygramMessagesConfig.INSTANCE.getFixMsgMenuAnimation());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getFixMsgMenuAnimation());
        } else if (item.id == showWholeAlbumRow) {
            CherrygramMessagesConfig.INSTANCE.setMsgMenuShowWholeAlbum(!CherrygramMessagesConfig.INSTANCE.getMsgMenuShowWholeAlbum());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getMsgMenuShowWholeAlbum());
        } else if (item.id == rememberKeyboardStateRow) {
            CherrygramMessagesConfig.INSTANCE.setRememberKeyboardState(!CherrygramMessagesConfig.INSTANCE.getRememberKeyboardState());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getRememberKeyboardState());
        } else if (item.id == messageMenuItemsRow) {
            CherrygramPreferencesNavigator.INSTANCE.createMessageMenuItems(this);
        } else if (item.id == messageMenuItemsCompactViewRow) {
            CherrygramMessagesConfig.INSTANCE.setMsgMenuItemsCompactView(!CherrygramMessagesConfig.INSTANCE.getMsgMenuItemsCompactView());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getMsgMenuItemsCompactView());
        }
    }

    private void openDemoMenu(MessageMenuDemoBubbleView bubble) {
        if (demoOverlay != null || getParentActivity() == null) {
            resetBubbleScale(bubble);
            return;
        }
        final boolean preview = requireDonateIos();
        final MessageMenuDemoOverlay.Options options = new MessageMenuDemoOverlay.Options();
        options.compact = forceCompactOnce || MessageMenuItemsModel.compactActive();
        forceCompactOnce = false;
        demoOverlay = MessageMenuDemoOverlay.show(getParentActivity(), currentAccount, bubble, options, getResourceProvider(), () -> {
            demoOverlay = null;
            if (destroyed) return;
            if (preview) {
                BulletinFactory.of(this).createSimpleBulletin(
                        R.raw.cg_star_reaction,
                        getString(R.string.CP_MsgMenuPreview_LikeIt),
                        getString(R.string.DP_Donate_ExclusiveDesc),
                        getString(R.string.CP_MsgMenuPro_SupportShort),
                        () -> CherrygramPreferencesNavigator.INSTANCE.createDonate(this, !getConnectionsManager().isTestBackend())
                ).show();
            }
        });
        if (demoOverlay == null) {
            resetBubbleScale(bubble);
        }
    }

    private static void resetBubbleScale(MessageMenuDemoBubbleView bubble) {
        bubble.animate().scaleX(1f).scaleY(1f).setDuration(180).start();
    }

    private void showProSheet(int page) {
        MessageMenuProSheet.show(this, page, previewCell == null ? null : this::tryFeature);
    }

    private void tryFeature(int page) {
        if (previewCell == null || listView == null) return;
        listView.smoothScrollToPosition(0);
        AndroidUtilities.runOnUIThread(() -> {
            if (previewCell == null || !previewCell.isAttachedToWindow()) return;
            switch (page) {
                case MessageMenuProSheet.PAGE_PRESS -> {
                    previewCell.setForceLongPress(true);
                    previewCell.bounce();
                }
                case MessageMenuProSheet.PAGE_COMPACT -> {
                    forceCompactOnce = true;
                    previewCell.open();
                }
                default -> previewCell.open();
            }
        }, 380);
    }

}
