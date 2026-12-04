/**
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 */

package ru.stuffygram.messenger.misc

object Constants {

    const val STUFFYGRAM_PROJECT_URL = "https://github.com/DranikTT/EclipseGram"

    @JvmField
    var CG_AUTHOR = "Stuffygram"

    /** Stuffygram-specific community and service destinations stay unset until official URLs exist. */
    @JvmField
    var CG_CHANNEL_USERNAME = ""
    @JvmField
    var CG_CHANNEL_URL = ""

    @JvmField
    var CG_APKS_CHANNEL_USERNAME = ""
    @JvmField
    var CG_APKS_CHANNEL_URL = ""

    @JvmField
    var CG_BETA_APKS_CHANNEL_USERNAME = ""
    @JvmField
    var CG_BETA_APKS_CHANNEL_URL = ""

    @JvmField
    var CG_CHAT_USERNAME = ""
    @JvmField
    var CG_CHAT_URL = ""

    @JvmField
    var CG_OFFTOPIC_CHAT_USERNAME = ""

    // Use the known source repository until an official Stuffygram store/update URL is provided.
    @JvmField
    var UPDATE_APP_URL = STUFFYGRAM_PROJECT_URL

    @JvmField
    var CG_WEB_SITE_URL = ""
    @JvmField
    var CG_PRIVACY_URL = ""
    @JvmField
    var CG_DONATIONS_AND_TERMS_URL = ""

    @JvmField
    var CG_CROWDIN_URL = ""
    @JvmField
    var CG_GITHUB_URL = STUFFYGRAM_PROJECT_URL

    @JvmField
    var TIKTOK_URL = ""

    const val PACKAGE_NAME = "ru.stuffygram.messenger"

    /** CG Chats IDs start */
    const val Cherrygram_Owner = 282287840L // Cherrygram Owner (Arslan)
    const val Cherrygram_Channel = 1776033848L // Cherrygram Channel
    const val Cherrygram_Support = 1554776538L // Cherrygram Support Group
    const val Cherrygram_APKs = 1557718915L // Cherrygram APKs
    const val Cherrygram_Beta = 1544768810L // Cherrygram Beta APKs
    const val Cherrygram_Archive = 1719103382L // Cherrygram Archive
    /** CG Chats IDs finish */

    /** OWNer's friends start */
    const val Yuki = 706402791L
    const val Alina = 553511970L
    const val Samir = 5710829964L
    /** OWNer's friends finish */

    /** Misc start */
    const val CHERRY_EMOJI_ID = 5220045200780458122L // Cherrygram logo
    const val CHERRY_EMOJI_ID_BRA = 5222458839256825177L // Cherrygram logo (bra)
    const val CHERRY_EMOJI_ID_VERIFIED = 5449476181864779205L // Cherrygram Verified adaptive logo
    const val CHERRY_EMOJI_ID_VERIFIED_BRA = 5451850156318181341L // Cherrygram Verified Bra adaptive logo
    const val CHERRY_EMOJI_ID_DONATE = 5411229175971322671L // Cherry emoji with eyeglasses
    const val CHERRY_EMOJI_ID_PREMIUM = 5393391313502609448L // Cherry emoji with stars
    const val CHERRY_EMOJI_ID_PREMIUM_MOON = 5370777017904011118L // Evil moon emoji
    const val PROFILE_BACKGROUND_COLOR_ID_GREEN_BLUE = 12 // Blue-Green gradient
    const val PROFILE_BACKGROUND_COLOR_ID_RED = 14 // Red-Pink gradient
    const val REPLY_BACKGROUND_COLOR_ID = 13 // Red-Pink gradient
    /** Misc finish */

}
