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

package uz.unnarsx.cherrygram.premium

import androidx.annotation.Keep
import org.telegram.messenger.UserConfig
import uz.unnarsx.cherrygram.donates.DonatesManager

@Keep
object PremiumLicense {

    const val FEATURE_IOS_MESSAGE_MENU = "ios_message_menu"
    const val FEATURE_MESSAGE_FILTERS = "message_filters"
    const val FEATURE_FOLDERS_AT_BOTTOM = "folders_at_bottom"

    @JvmStatic
    fun isFeatureUnlocked(feature: String): Boolean {
        return hasLicense(marketplaceOnly = feature != FEATURE_FOLDERS_AT_BOTTOM)
    }

    private fun hasLicense(marketplaceOnly: Boolean): Boolean {
        for (a in 0 until UserConfig.MAX_ACCOUNT_COUNT) {
            val userConfig = UserConfig.getInstance(a)
            val userId = userConfig.clientUserId
            if (!userConfig.isClientActivated || userId == 0L) continue

            if (if (marketplaceOnly) DonatesManager.didUserDonateForMarketplace(userId) else DonatesManager.didUserDonate(userId)) {
                return true
            }
        }
        return false
    }

}
