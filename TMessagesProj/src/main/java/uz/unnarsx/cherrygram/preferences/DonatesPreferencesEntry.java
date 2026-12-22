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
import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.getString;
import static uz.unnarsx.cherrygram.donates.CherrygramDonatesConfig.*;

import android.content.Context;
import android.os.Build;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.ActionBar.SimpleActionBarMenuItem;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.ColoredImageSpan;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.StickerImageView;
import org.telegram.ui.Components.TableView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.SettingsActivity;
import org.telegram.ui.Wallet.WalletRecipientView;

import java.util.ArrayList;

import kotlin.coroutines.Continuation;
import kotlin.coroutines.CoroutineContext;
import kotlin.coroutines.EmptyCoroutineContext;
import uz.unnarsx.cherrygram.chats.ui.WindowBlurHelper;
import uz.unnarsx.cherrygram.core.configs.CherrygramCoreConfig;
import uz.unnarsx.cherrygram.core.firebase.FirebaseAnalyticsHelper;
import uz.unnarsx.cherrygram.core.firebase.remoteConfig.RemoteConfigHelper;
import uz.unnarsx.cherrygram.core.helpers.DeeplinkHelper;
import uz.unnarsx.cherrygram.donates.CherrygramDonatesConfig;
import uz.unnarsx.cherrygram.donates.DonatesManager;
import uz.unnarsx.cherrygram.misc.Constants;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

public class DonatesPreferencesEntry extends BaseCGPreferencesEntry implements NotificationCenter.NotificationCenterDelegate {

    private final boolean isTestBackend = getConnectionsManager().isTestBackend();
    private boolean didDonate = DonatesManager.INSTANCE.checkAllDonatedAccounts() || DonatesManager.INSTANCE.checkAllDonatedAccountsForMarketplace();
    private boolean showDonates = !isTestBackend && (ApplicationLoader.isStandaloneBuild() || didDonate);
    public DonatesPreferencesEntry forceShowDonates(boolean force) {
        if (force) this.showDonates = !isTestBackend;
        return this;
    }

    private static final float BADGE_BLUR_RADIUS_DP = 10f;

    private static final int MENU_REFRESH = 1;

    private FrameLayout stickerFrame;
    private StickerImageView stickerImageView;

    @Override
    protected CharSequence getTitle() {
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("donates_screen");
        return getString(R.string.DP_SupportOptions);
    }

    @Override
    protected String getKey() {
        return DeeplinkHelper.DeepLinksRepo.CG_Support;
    }

    @Override
    public boolean onFragmentCreate() {
        getNotificationCenter().addObserver(this, NotificationCenter.cgDonatesLoaded);
        if (!isTestBackend) CherrygramDonatesConfig.refresh(false);
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        getNotificationCenter().removeObserver(this, NotificationCenter.cgDonatesLoaded);
    }

    @Override
    public View createView(Context context) {
        if (!isTestBackend) {
            simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
                @Override
                public void onItemClick(int id) {
                    if (id == -1) {
                        finishFragment();
                    } else if (id == MENU_REFRESH) {
                        Continuation<Object> suspendResult = new Continuation<>() {
                            @NonNull
                            @Override
                            public CoroutineContext getContext() {
                                return EmptyCoroutineContext.INSTANCE;
                            }

                            @Override
                            public void resumeWith(@NonNull Object o) {

                            }
                        };
                        DonatesManager.INSTANCE.startAutoRefresh(getContext(), true, false, suspendResult);
                        RemoteConfigHelper.INSTANCE.fetchAndActivate(true, suspendResult);
                    }
                }
            });

            SimpleActionBarMenu menu = simpleActionBar.createMenu();
            SimpleActionBarMenuItem otherItem = menu.addItem(0, R.drawable.ic_ab_other);
            otherItem.setContentDescription(getString(R.string.AccDescrMoreOptions));
            otherItem.addSubItem(MENU_REFRESH, R.drawable.msg_retry, getString(R.string.Refresh));
        }

        return super.createView(context);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (stickerFrame == null) {
            stickerFrame = new FrameLayout(getContext()) {
                @Override
                protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                    super.onMeasure(MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY), heightMeasureSpec);
                }
            };
            stickerImageView = new StickerImageView(getContext(), getCurrentAccount());
            stickerImageView.setStickerPackName(isTestBackend ? AndroidUtilities.STICKERS_PLACEHOLDER_PACK_NAME : "HotCherry");
            stickerImageView.getImageReceiver().setAutoRepeat(1);
            stickerFrame.addView(stickerImageView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));
        }
        int width = 180, height = 180, top = dp(4), bottom = dp(4);
        if (showDonates && DonatesManager.INSTANCE.checkAllDonatedAccountsForMarketplace()) {
            stickerImageView.setStickerNum(33);
            width = dp(65);
            height = dp(55);
            top = 0;
            bottom = dp(2);
        } else if (showDonates && DonatesManager.INSTANCE.checkAllDonatedAccounts()) {
            stickerImageView.setStickerNum(24);
        } else {
            stickerImageView.setStickerNum(7);
        }
        stickerImageView.setLayoutParams(LayoutHelper.createFrame(width, height, Gravity.CENTER, 0, top, 0, bottom));
        stickerImageView.invalidate();
        items.add(UItem.asFullyCustom(stickerFrame));

        TableView stickerInfoTable = new TableView(getContext(), getResourceProvider());
        stickerInfoTable.setPadding(dp(15), 0, dp(15), dp(10));
        CharSequence moreInfoText = AndroidUtilities.replaceSingleTag(getString(R.string.DP_DonatesMoreInfo),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> Browser.openUrl(getContext(), "https://t.me/CherrygramSupport")
        );
        stickerInfoTable.addFullRow(
                didDonate && !isTestBackend ? getString(R.string.DP_DonatesThanks) : moreInfoText,
                false, true, 15, true
        );
        items.add(UItem.asFullyCustom(stickerInfoTable));

        if (!showDonates) return;

        items.add(UItem.asHeader(getString(R.string.DP_DonateBadge)));
        TextInfoPrivacyCell bonusesInfoCell = new TextInfoPrivacyCell(getContext(), 18);
        bonusesInfoCell.setTopPadding(dp(1));
        bonusesInfoCell.setBottomPadding(dp(2));
        bonusesInfoCell.setText(getString(R.string.DP_Donate_Desc));
//        items.add(SettingsHelper.asCustomWithBackground(bonusesInfoCell));

        TableView bonusesPriceTable = new TableView(getContext(), getResourceProvider());
        bonusesPriceTable.setPadding(dp(15), 0, dp(15), dp(10));
        bonusesPriceTable.addRow(getString(R.string.GiftValue2), getString(R.string.Gift2UniqueTitle2), null);
        String amount2 = DonatesManager.INSTANCE.getTonAmountForUsd(getContext(), 3.0, false) + " TON (GRAM)";
        bonusesPriceTable.addRow(getTonSpanned("$3 / €3 / 300₽ \n\n" + amount2), generateDescForDonates(bonusesPriceTable));
        String amount5 = DonatesManager.INSTANCE.getTonAmountForUsd(getContext(), 6.0, true) + " TON (GRAM)";
        bonusesPriceTable.addRow(getTonSpanned("$6 / €6 / 600₽ \n\n" + amount5), generateDescForMarketplace(bonusesPriceTable));
        bonusesPriceTable.addFullRow(AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_Cheque),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> Browser.openUrl(getContext(), "https://t.me/arsLan")
        ));
        int counter = DonatesManager.INSTANCE.donatesCounter(2);
        if (counter > 1) {
            CharSequence countText = AndroidUtilities.replaceSingleTag(formatPluralString("DP_Donate_Counter", counter) + " 🍒",
                    Theme.key_windowBackgroundWhiteLinkText,
                    AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                    null
            );
            bonusesPriceTable.addFullRow(countText, false, true, 15, false);
        }
        items.add(SettingsHelper.asCustomWithBackground(bonusesPriceTable));
        items.add(UItem.asShadow(AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_Terms),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> Browser.openUrl(getContext(), Constants.CG_DONATIONS_AND_TERMS_URL)
        )));

        CharSequence personalDataText = AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_Method_Surname),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> Browser.openUrl(getContext(), "https://t.me/arsLan")
        );

        addSection(items, getString(R.string.DP_Donate_Method_Int), personalDataText,
                card("VISA USD (Visa Direct)", R.drawable.card_visa_light, R.drawable.card_visa_dark, VISA_USD),
                card("MasterCard (MoneySend)", R.drawable.card_master_light, R.drawable.card_master_dark, MASTERCARD),
                wallet("DonationAlerts", R.drawable.card_da_light, R.drawable.card_da_dark, DONATIONALERTS)
        );

        CharSequence rusHintText = AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_Method_Rus_Hint),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> Browser.openUrl(getContext(), "https://t.me/arsLan")
        );
        addSection(items, getString(R.string.DP_Donate_Method_Rus), new SpannableStringBuilder(rusHintText).append("\n\n").append(personalDataText),
                card("Альфа-Банк", R.drawable.card_alfa_light, R.drawable.card_alfa_dark, ALFABANK),
                card("ВТБ", R.drawable.card_vtb_light, R.drawable.card_vtb_dark, VTB),
                card("СберБанк", R.drawable.card_sber_light, R.drawable.card_sber_dark, SBER),
                card("МИР", R.drawable.card_mir_light, R.drawable.card_mir_dark, MIR),
                card("Т-Банк", R.drawable.card_tinkoff_light, R.drawable.card_tinkoff_dark, TBANK),
                wallet("YooMoney", R.drawable.card_ym_light, R.drawable.card_ym_dark, YOOMONEY),
                wallet("Boosty", R.drawable.card_boosty_light, R.drawable.card_boosty_dark, BOOSTY)
        );

        addSection(items, getString(R.string.DP_Donate_Method_Uzb), null,
                card("HUMO", R.drawable.card_humo_light, R.drawable.card_humo_dark, HUMO),
                card("UzCard", R.drawable.card_uzcard_light, R.drawable.card_uzcard_dark, UZCARD),
                card("UzCard-MIR Co-Badge", R.drawable.card_uzcard_mir_light, R.drawable.card_uzcard_mir_dark, UZCARD_MIR)
        );

        addSection(items, "Crypto // TON Network", null,
                wallet("GRAM (ex. TON Coin)", R.drawable.card_ton_light, R.drawable.card_ton_dark, TONKEEPER_TON),
                wallet("USDT", R.drawable.card_usdt_light, R.drawable.card_usdt_dark, TONKEEPER_USDT)
        );

        addSection(items, "Crypto // @walt", null,
                wallet("GRAM (ex. TON Coin)", R.drawable.card_ton_light, R.drawable.card_ton_dark, WALLET_TON),
                wallet("USDT (TON Network)", R.drawable.card_usdt_light, R.drawable.card_usdt_dark, WALLET_USDT),
                wallet("Bitcoin (BTC)", R.drawable.card_btc_light, R.drawable.card_btc_dark, WALLET_BTC)
        );

        addSection(items, "Crypto // Binance", null,
                wallet("Binance ID", R.drawable.card_binance_light, R.drawable.card_binance_dark, BINANCE_ID),
                wallet("Bitcoin (BTC)", R.drawable.card_btc_light, R.drawable.card_btc_dark, BINANCE_BTC),
                CherrygramCoreConfig.isDevBuild() ? wallet("Ethereum (ERC20)", R.drawable.card_eth_light, R.drawable.card_eth_dark, BINANCE_ETH) : null,
                wallet("TetherUS - USDT (TRC20)", R.drawable.card_usdt_light, R.drawable.card_usdt_dark, BINANCE_USDT)
        );
    }

    /** Payments start */
    private static class Payment {
        final CharSequence title;
        final int iconLight, iconDark;
        final String key;
        final boolean isCard;

        Payment(CharSequence title, int iconLight, int iconDark, String key, boolean isCard) {
            this.title = title;
            this.iconLight = iconLight;
            this.iconDark = iconDark;
            this.key = key;
            this.isCard = isCard;
        }
    }

    private static Payment card(CharSequence title, int iconLight, int iconDark, String key) {
        return new Payment(title, iconLight, iconDark, key, true);
    }

    private static Payment wallet(CharSequence title, int iconLight, int iconDark, String key) {
        return new Payment(title, iconLight, iconDark, key, false);
    }

    private void addSection(ArrayList<UItem> items, CharSequence header, CharSequence footer, Payment... payments) {
        ArrayList<UItem> cells = new ArrayList<>();
        for (Payment p : payments) {
            if (p == null || !CherrygramDonatesConfig.isShown(p.key)) continue;
            String address = CherrygramDonatesConfig.getValue(p.key);
            boolean plainValue = address.startsWith("https://") || BINANCE_ID.equals(p.key);
            cells.add(asPaymentCell(p.title, p.iconLight, p.iconDark, address, p.isCard, plainValue));
        }
        if (cells.isEmpty()) return;

        items.add(UItem.asHeader(header));
        items.addAll(cells);
        items.add(UItem.asShadow(footer));
    }
    /** Payments finish */

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.cgDonatesLoaded) {
            didDonate = DonatesManager.INSTANCE.checkAllDonatedAccounts() || DonatesManager.INSTANCE.checkAllDonatedAccountsForMarketplace();
            updateRows(true);
        }
    }

    private UItem asPaymentCell(CharSequence title, int iconLight, int iconDark, String address, boolean isCard, boolean plainValue) {
        WalletRecipientView recipientView = new WalletRecipientView(getContext(), getResourceProvider(), null, null, true);
        recipientView.setCustom(title, Theme.isCurrentThemeDay() ? iconLight : iconDark, address, plainValue);
        recipientView.setOnClickListener(v -> {
            if (address.startsWith("https://")) {
                Browser.openInExternalBrowser(getContext(), address, false);
                return;
            }
            AndroidUtilities.addToClipboard(address);
            Toast.makeText(getParentActivity(), getString(isCard ? R.string.CardNumberCopied : R.string.TextCopied), Toast.LENGTH_SHORT).show();
        });

        FrameLayout frame = new FrameLayout(getContext()) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                super.onMeasure(MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY), heightMeasureSpec);
            }
        };
        frame.setPadding(dp(12), dp(4), dp(12), dp(4));
        frame.addView(recipientView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return UItem.asCustom(frame);
    }

    private SpannableStringBuilder generateDescForDonates(TableView tableView) {
        CharSequence badgeTitle = AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_Badge_desc),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> {
                    WindowBlurHelper.setWindowBlur(getParentActivity(), true, true, BADGE_BLUR_RADIUS_DP, 0f);
                    ItemOptions.makeOptions(DonatesPreferencesEntry.this, tableView)
                            .addEmojiStatus(getUserConfig().getCurrentUser(), Constants.CHERRY_EMOJI_ID_VERIFIED, false)
                            .forceTop(true)
                            .setDrawScrim(false)
                            .setGravity(Gravity.RIGHT)
                            .translate(-dp(30), dp(50))
                            .setOnDismiss(() -> WindowBlurHelper.setWindowBlur(getParentActivity(), false, false))
                            .show();
                }
        );

        CharSequence compactMessageMenuText = AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_MsgMenuCompactView_Desc),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> Browser.openUrl(getContext(), "https://t.me/cgSettings/message_menu?r=compactMsgMenu")
        );

        CharSequence foldersAtTheBottomText = AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_FoldersAtBottom_Desc),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> Browser.openUrl(getContext(), "https://t.me/cgSettings/folders?r=foldersAtBottom")
        );

        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.append(badgeTitle);
        sb.append("\n");
        sb.append(compactMessageMenuText);
        sb.append("\n");
        sb.append(foldersAtTheBottomText);

        return sb;
    }

    private SpannableStringBuilder generateDescForMarketplace(TableView tableView) {
        CharSequence epicBadgeTitle = AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_EpicBadge_desc),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> {
                    WindowBlurHelper.setWindowBlur(getParentActivity(), true, true, BADGE_BLUR_RADIUS_DP, 0f);
                    ItemOptions.makeOptions(DonatesPreferencesEntry.this, tableView)
                            .addEmojiStatus(getUserConfig().getCurrentUser(), Constants.CHERRY_EMOJI_ID_VERIFIED, true)
                            .forceTop(true)
                            .setDrawScrim(false)
                            .setGravity(Gravity.RIGHT)
                            .translate(-dp(30), dp(100))
                            .setOnDismiss(() -> WindowBlurHelper.setWindowBlur(getParentActivity(), false, false))
                            .show();
                }
        );
        CharSequence marketPlaceText = AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_GiftMarket_Desc),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> presentFragment(new SettingsActivity())
        );
        CharSequence filterText = AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_MessageFilter_Desc),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> CherrygramPreferencesNavigator.INSTANCE.createMessageFilter(DonatesPreferencesEntry.this)
        );
        CharSequence messageMenuText = AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_MessageMenu_Desc),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> Browser.openUrl(getContext(), "https://t.me/cgSettings/message_menu?r=iosMsgMenu")
        );

        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.append(epicBadgeTitle);
        sb.append("\n");
        sb.append(marketPlaceText);
        sb.append("\n");
        sb.append(filterText);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            sb.append("\n");
            sb.append(messageMenuText);
        }

        return sb;
    }

    private CharSequence getTonSpanned(String textWithTon) {
        SpannableString tonIcon = new SpannableString("TON");
        ColoredImageSpan span = new ColoredImageSpan(R.drawable.mini_gram_16);
        span.setWidth(dp(13));
        tonIcon.setSpan(span, 0, tonIcon.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        return AndroidUtilities.replaceCharSequence("TON", textWithTon, tonIcon);
    }

}