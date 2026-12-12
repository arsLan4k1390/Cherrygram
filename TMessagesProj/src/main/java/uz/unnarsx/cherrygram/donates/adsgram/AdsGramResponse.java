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

import java.util.List;

public class AdsGramResponse {

    public BannerData banner;

    public static class BannerData {
        public String vast;

        public List<BannerAsset> bannerAssets;
        public List<Tracking> trackings;
        public List<String> flags;

        public String getAsset(String key) {
            if (bannerAssets == null) {
                return null;
            }

            for (BannerAsset asset : bannerAssets) {
                if (key.equals(asset.name)) {
                    return asset.value;
                }
            }

            return null;
        }

        public String getTracking(String key) {
            if (trackings == null) {
                return null;
            }

            for (Tracking tracking : trackings) {
                if (key.equals(tracking.name)) {
                    return tracking.value;
                }
            }

            return null;
        }
    }

    public static class BannerAsset {
        public String name;
        public String value;
    }

    public static class Tracking {
        public String name;
        public String value;
    }

}
