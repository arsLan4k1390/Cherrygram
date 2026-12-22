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

package uz.unnarsx.cherrygram

object Extra {

    // https://core.telegram.org/api/obtaining_api_id

    fun getAppID() : Int {
        return 12345678
    }

    fun getAppHash() : String {
        return "abcdefg"
    }

    // https://developers.google.com/identity/sms-retriever/verify#computing_your_apps_hash_string
    const val SMS_HASH = ""

    /** Donates links start */
    val FILE_NAME_HASH = arrayOf("")
    val GITLAB_RAW_URL_HASH = arrayOf("")

    val FILE_NAME_MARKETPLACE_HASH = arrayOf("")
    val GITLAB_RAW_URL_MARKETPLACE_HASH = arrayOf("")

    val FILE_NAME_BLOCKED_HASH = arrayOf("")
    val GITLAB_RAW_URL_BLOCKED_HASH = arrayOf("")

    val FILE_NAME_BADGE_COLORS_HASH = arrayOf("")
    val GITLAB_RAW_URL_BADGE_COLORS_HASH = arrayOf("")

    val FILE_NAME_TON_RATE_HASH = arrayOf("dG9u", "X3Vz", "ZHRf", "cmF0", "ZS5q", "c29u")
    val TON_RATE_URL_HASH = arrayOf(
        "aHR0", "cHM6", "Ly9j", "ZG4u", "anNk", "ZWxp", "dnIu",
        "bmV0", "L25w", "bS9A", "ZmF3", "YXph", "aG1l", "ZDAv",
        "Y3Vy", "cmVu", "Y3kt", "YXBp", "QGxh", "dGVz", "dC92",
        "MS9j", "dXJy", "ZW5j", "aWVz", "L3Rv", "bi5q", "c29u"
    )
    /** Donates links finish */

}