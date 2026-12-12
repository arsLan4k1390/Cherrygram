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

package uz.unnarsx.cherrygram.donates.adsgram;

import android.text.TextUtils;

import androidx.annotation.NonNull;

import com.google.gson.Gson;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;
import uz.unnarsx.cherrygram.core.CherrygramLogger;
import uz.unnarsx.cherrygram.core.configs.CherrygramCoreConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramFirebaseConfig;

public class NewsAdsGram {

    public static boolean isEnabled() {
        if (CherrygramCoreConfig.isStandalonePremiumBuild()) {
            return false;
        }

        boolean showAds = CherrygramFirebaseConfig.INSTANCE.getShowAdsScreenInSettings();
        if (CherrygramCoreConfig.isPlayStoreBuild()) {
            showAds = showAds && CherrygramFirebaseConfig.INSTANCE.getShowAdsInPlayStoreBuilds();
        }
        if (!showAds) {
            return false;
        }

        return CherrygramFirebaseConfig.INSTANCE.getAlwaysShowAdsGramInChats() || Utilities.random.nextBoolean();
    }

    public static void load(int account, Utilities.Callback<AdsGramResponse.BannerData> callback) {
        AdsGramApi.fetchRealIp(ip -> AndroidUtilities.runOnUIThread(() -> request(account, ip, false, callback)));
    }

    private static void request(int account, String ip, boolean retryWithRu, Utilities.Callback<AdsGramResponse.BannerData> callback) {
        UserConfig userConfig = UserConfig.getInstance(account);
        new AdsGramApi(ApplicationLoader.applicationContext).loadAd(
                AdsScreen.large_banner_in_news_id,
                userConfig.getClientUserId(),
                userConfig.isPremium(),
                AndroidUtilities.displaySize.x,
                AndroidUtilities.displaySize.y,
                ip,
                retryWithRu ? "ru" : null,
                new Callback() {
                    @Override
                    public void onFailure(@NonNull Call call, @NonNull IOException e) {
                        CherrygramLogger.d("AdsGram", () -> "News onFailure" + (retryWithRu ? " (retry ru)" : "") + ": " + e);
                        finish(account, ip, retryWithRu, null, callback);
                    }

                    @Override
                    public void onResponse(@NonNull Call call, @NonNull Response response) {
                        AdsGramResponse.BannerData banner = null;
                        try (response) {
                            if (response.isSuccessful() && response.body() != null) {
                                String body = response.body().string();
                                CherrygramLogger.d("AdsGram", () -> "News onResponse" + (retryWithRu ? " (retry ru)" : "") + ": raw body = " + body);
                                AdsGramResponse ad = new Gson().fromJson(body, AdsGramResponse.class);
                                if (ad != null) banner = ad.banner;
                            }
                        } catch (Exception e) {
                            CherrygramLogger.e(e);
                        }
                        finish(account, ip, retryWithRu, banner, callback);
                    }
                }
        );
    }

    private static void finish(int account, String ip, boolean retryWithRu, AdsGramResponse.BannerData banner, Utilities.Callback<AdsGramResponse.BannerData> callback) {
        AndroidUtilities.runOnUIThread(() -> {
            if (banner == null && !retryWithRu) {
                request(account, ip, true, callback);
                return;
            }
            if (banner != null) {
                AdsGramCell.openTracking(banner.getTracking("render"));
                CherrygramLogger.d("ADSgram", () -> "render request sent");
            }
            callback.run(banner);
        });
    }

    public static TLRPC.TL_sponsoredMessage toSponsoredMessage(AdsGramResponse.BannerData banner) {
        TLRPC.TL_sponsoredMessage message = new TLRPC.TL_sponsoredMessage();
        String title = banner.getAsset("title");
        String description = banner.getAsset("description");
        String advertiser = banner.getAsset("advertiserName");
        message.title = title != null ? title : "";
        message.message = !TextUtils.isEmpty(description) ? description : message.title;
        message.button_text = banner.getAsset("buttonName");
        message.url = banner.getAsset("url");
        message.sponsor_info = advertiser != null ? advertiser : "AdsGram";
        return message;
    }

    public static String getImageUrl(AdsGramResponse.BannerData banner, String key) {
        String value = banner.getAsset(key);
        if (TextUtils.isEmpty(value)) {
            return null;
        }
        return value.startsWith("http") ? value : "https://images.adsgram.me/" + value;
    }

}
