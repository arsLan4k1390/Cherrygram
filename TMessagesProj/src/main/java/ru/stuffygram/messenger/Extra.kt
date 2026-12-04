/**
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 */

package ru.stuffygram.messenger

import android.app.Activity
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.BuildConfig
import org.telegram.messenger.ChatObject
import org.telegram.messenger.LocaleController
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.MessagesController
import org.telegram.messenger.R
import org.telegram.messenger.UserConfig
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.CountrySelectActivity
import ru.stuffygram.messenger.core.CherrygramLogger
import ru.stuffygram.messenger.core.helpers.CGResourcesHelper
import ru.stuffygram.messenger.helpers.UserHelper

object Extra {

    // https://core.telegram.org/api/obtaining_api_id

    fun getAppID() : Int {
        return BuildConfig.TELEGRAM_API_ID
    }

    fun getAppHash() : String {
        return BuildConfig.TELEGRAM_API_HASH
    }

    // https://developers.google.com/identity/sms-retriever/verify#computing_your_apps_hash_string
    const val SMS_HASH = ""

    // Optional fork-specific service links are not present in this checkout.
    // Empty values deliberately disable those integrations instead of inventing URLs.
    val TG_BLOCKED_URL = emptyArray<String>()
    val VERIF_LOG = emptyArray<String>()

    /** Donates links start */
    val FILE_NAME_HASH = emptyArray<String>()
    val GITLAB_RAW_URL_HASH = emptyArray<String>()

    val FILE_NAME_MARKETPLACE_HASH = emptyArray<String>()
    val GITLAB_RAW_URL_MARKETPLACE_HASH = emptyArray<String>()

    val FILE_NAME_BLOCKED_HASH = emptyArray<String>()
    val GITLAB_RAW_URL_BLOCKED_HASH = emptyArray<String>()

    val FILE_NAME_BADGE_COLORS_HASH = emptyArray<String>()
    val GITLAB_RAW_URL_BADGE_COLORS_HASH = emptyArray<String>()

    val FILE_NAME_TON_RATE_HASH = arrayOf("dG9u", "X3Vz", "ZHRf", "cmF0", "ZS5q", "c29u")
    val TON_RATE_URL_HASH = arrayOf(
        "aHR0", "cHM6", "Ly9j", "ZG4u", "anNk", "ZWxp", "dnIu",
        "bmV0", "L25w", "bS9A", "ZmF3", "YXph", "aG1l", "ZDAv",
        "Y3Vy", "cmVu", "Y3kt", "YXBp", "QGxh", "dGVz", "dC92",
        "MS9j", "dXJy", "ZW5j", "aWVz", "L3Rv", "bi5q", "c29u"
    )
    /** Donates links finish */

    fun getRegistrationDate(fragment: BaseFragment?, userID: Long, chatId: Long): CharSequence? {
        if (fragment == null) return ""

        if (chatId != 0L) {
            val chat = fragment.messagesController?.getChat(chatId)
            if (chat != null) {
                val date: CharSequence = if (ChatObject.isInChat(chat)) {
                    AndroidUtilities.replaceTags(
                        LocaleController.formatString(
                            R.string.CG_JoinedDate, chat.title,
                            LocaleController.formatDateTime(chat.date.toLong(), true)
                        )
                    )
                } else {
                    AndroidUtilities.replaceTags(
                        LocaleController.formatString(
                            R.string.CG_CreatedDate, chat.title,
                            LocaleController.formatDateTime(chat.date.toLong(), true)
                        )
                    )
                }
                return date
            }
        }

        val regDateFromTelegram = fragment.messagesController?.getPeerSettings(userID)?.registration_month
        val finalRegDate = UserHelper.getUserTime(userID, regDateFromTelegram)

        return finalRegDate
    }

    fun addBirthdayToCalendar(parentActivity: Activity, userId: Long) {
        UserHelper.addBirthdayEvent(parentActivity, userId)
    }

    fun getProfileDC(fragment: BaseFragment, user: TLRPC.User?, chat: TLRPC.Chat?): StringBuilder {
        val sb = StringBuilder()

        val dcId: Int = if (chat?.photo != null && chat.photo.dc_id > 0) {
            chat.photo.dc_id
        } else if (user != null) {
            user.photo?.dc_id?.takeIf { it > 0 }
                ?: run {
                    val userFull = MessagesController.getInstance(UserConfig.selectedAccount).getUserFull(user.id)
                    userFull?.profile_photo?.dc_id?.takeIf { it > 0 }
                        ?: userFull?.personal_photo?.dc_id?.takeIf { it > 0 }
                        ?: userFull?.fallback_photo?.dc_id?.takeIf { it > 0 }
                        ?: 0
                }
        } else {
            0
        }

        if (dcId > 0) {
            sb.append("DC: ")
                .append(dcId)
                .append(", ")
                .append(CGResourcesHelper.getDCName(dcId))
                .append(", ")
                .append(CGResourcesHelper.getDCGeo(dcId))
        } else {
            sb.append("DC: ").append(getString(R.string.NumberUnknown))
        }

        if (user != null && user.phone == null) {
            sb.append(getCountryByPhone(fragment, user))
        }

        return sb
    }

    @JvmOverloads
    fun getCountryByPhone(fragment: BaseFragment, user: TLRPC.User, numberUnknown: Boolean = false) : StringBuilder {
        val sb = StringBuilder()

        if (!numberUnknown) {
            val regCountry = fragment.messagesController?.getPeerSettings(user.id)?.phone_country
            if (!regCountry.isNullOrEmpty()) {
                sb.append(" • ")
                sb.append(LocaleController.getCountryWithFlag(regCountry, 12, R.string.ContactInfoPhoneFragment))
            } else {
                getCountryByPhoneInternal(user.phone)?.let {
                    sb.append(" • ")
                    sb.append(LocaleController.getCountryWithFlag(it.shortname, 12, R.string.ContactInfoPhoneFragment))
                }
            }
        }

        return sb
    }

    private val countryLines: List<List<String>> by lazy {
        try {
            ApplicationLoader.applicationContext.assets
                .open("countries.txt")
                .bufferedReader()
                .useLines { lines ->
                    lines.map { it.split(";") }
                        .filter { it.size >= 3 }
                        .toList()
                }
        } catch (e: Exception) {
            CherrygramLogger.e(e)
            emptyList()
        }
    }

    private fun getCountryByPhoneInternal(phone: String?): CountrySelectActivity.Country? {
        if (phone.isNullOrBlank()) return null

        val digits = phone.filter { it.isDigit() }
        if (digits.isEmpty()) return null

        val matches = countryLines.filter { digits.startsWith(it[0]) }
        if (matches.isEmpty()) return null

        val code = matches.maxBy { it[0].length }[0]
        val sameCode = matches.filter { it[0] == code }
        val national = digits.substring(code.length)

        val preferred = when (code) {
            "7" -> if (national.firstOrNull() in '6'..'7') "KZ" else "RU"
            "1" -> "US"
            "599" -> if (national.startsWith('9')) "CW" else "BQ"
            else -> null
        }
        val args = sameCode.firstOrNull { it[1] == preferred } ?: sameCode.first()

        return CountrySelectActivity.Country().apply {
            this.code = args[0]
            shortname = args[1]
            defaultName = args[2]
            name = LocaleController.getCountryName(args[1]).takeIf { it.isNotEmpty() } ?: args[2]
        }
    }

}