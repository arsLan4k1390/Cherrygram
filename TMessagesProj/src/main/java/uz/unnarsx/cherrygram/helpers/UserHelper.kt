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

package uz.unnarsx.cherrygram.helpers

import android.app.Activity
import android.content.Intent
import org.json.JSONObject
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.ChatObject
import org.telegram.messenger.ContactsController
import org.telegram.messenger.LocaleController
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.MessagesController
import org.telegram.messenger.R
import org.telegram.messenger.UserConfig
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.CountrySelectActivity
import uz.unnarsx.cherrygram.core.CherrygramLogger
import uz.unnarsx.cherrygram.core.helpers.CGResourcesHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object UserHelper {

    private val profileDates: List<ProfileDateData> by lazy {
        try {
            val json = ApplicationLoader.applicationContext.assets
                .open("id_date.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val data = JSONObject(json).getJSONArray("data")
            List(data.length()) { i ->
                val o = data.getJSONObject(i)
                ProfileDateData(o.getLong("id"), o.getLong("date"))
            }
        } catch (e: Exception) {
            CherrygramLogger.e(e)
            emptyList()
        }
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

    @JvmStatic
    fun getRegistrationDate(fragment: BaseFragment?, userId: Long, chatId: Long): CharSequence {
        if (fragment == null) return ""

        if (chatId != 0L) {
            val chat = fragment.messagesController?.getChat(chatId)
            if (chat != null) {
                return AndroidUtilities.replaceTags(
                    LocaleController.formatString(
                        if (ChatObject.isInChat(chat)) R.string.CG_JoinedDate else R.string.CG_CreatedDate,
                        chat.title,
                        LocaleController.formatDateTime(chat.date.toLong(), true)
                    )
                )
            }
        }

        val user = MessagesController.getInstance(UserConfig.selectedAccount).getUser(userId)
        val name = if (user != null) ContactsController.formatName(user.first_name, user.last_name) else ""

        val regDateFromTelegram = fragment.messagesController?.getPeerSettings(userId)?.registration_month
        val date = if (!regDateFromTelegram.isNullOrEmpty()) regDateFromTelegram else calculateDateFromJson(userId)

        return AndroidUtilities.replaceTags(
            LocaleController.formatString(R.string.CG_RegistrationDate, name, date)
        )
    }

    @JvmStatic
    fun addBirthdayToCalendar(parentActivity: Activity, userId: Long) {
        val userFull = MessagesController.getInstance(UserConfig.selectedAccount).getUserFull(userId)
        if (userFull?.birthday == null) return

        try {
            val cal = Calendar.getInstance()
            cal.set(Calendar.MONTH, userFull.birthday.month - 1)
            cal.set(Calendar.DAY_OF_MONTH, userFull.birthday.day)

            val intent = Intent(Intent.ACTION_EDIT).apply {
                type = "vnd.android.cursor.item/event"
                putExtra("beginTime", cal.timeInMillis)
                putExtra("allDay", true)
                putExtra("rrule", "FREQ=YEARLY;WKST=MO;INTERVAL=1;BYMONTH=${userFull.birthday.month};BYMONTHDAY=${userFull.birthday.day}")
                putExtra("endTime", cal.timeInMillis + 60 * 60 * 1000)
                putExtra("title", "Birthday of " + userFull.user.first_name)
            }
            parentActivity.startActivity(intent)
        } catch (ignored: Exception) {
        }
    }

    @JvmStatic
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

    @JvmStatic
    @JvmOverloads
    fun getCountryByPhone(fragment: BaseFragment, user: TLRPC.User, numberUnknown: Boolean = false): StringBuilder {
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

    private fun calculateDateFromJson(userId: Long): String {
        if (profileDates.isEmpty()) {
            return getString(R.string.CG_RegistrationDateFailed)
        }

        for (i in 1 until profileDates.size) {
            val data1 = profileDates[i - 1]
            val data2 = profileDates[i]
            if (userId >= data1.id && userId <= data2.id) {
                val t = (userId - data1.id).toDouble() / (data2.id - data1.id)
                val date = (data1.date + t * (data2.date - data1.date)) * 1000.0
                return formatCreationDate("~", date.roundToLong())
            }
        }

        if (userId <= 1000000) {
            return formatCreationDate("=", 1380326400000L)
        }
        return formatCreationDate(">", 1711889200000L)
    }

    private fun formatCreationDate(prefix: String, timestamp: Long): String {
        val formattedDate = formatDateTime(timestamp)

        return when (prefix) {
            "~" -> LocaleController.formatString(R.string.CG_RegistrationDateApproximately, formattedDate)
            ">" -> LocaleController.formatString(R.string.CG_RegistrationDateNewer, formattedDate)
            "<" -> LocaleController.formatString(R.string.CG_RegistrationDateOlder, formattedDate)
            else -> formattedDate
        }
    }

    private fun formatDateTime(timestamp: Long): String {
        return try {
            val calNow = Calendar.getInstance()
            val calDate = Calendar.getInstance().apply { timeInMillis = timestamp }

            val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            val monthYearFormat = SimpleDateFormat("MMMM, yyyy", Locale.getDefault())
            val fullFormat = SimpleDateFormat("d MMMM, yyyy", Locale.getDefault())

            if (calNow.get(Calendar.YEAR) == calDate.get(Calendar.YEAR)) {
                val dayNow = calNow.get(Calendar.DAY_OF_YEAR)
                val dayDate = calDate.get(Calendar.DAY_OF_YEAR)
                if (dayNow == dayDate) {
                    return "Today at " + timeFormat.format(Date(timestamp))
                } else if (dayNow - 1 == dayDate) {
                    return "Yesterday at " + timeFormat.format(Date(timestamp))
                }
            }

            if (abs(calNow.timeInMillis - timestamp) < 31536000000L) {
                monthYearFormat.format(Date(timestamp))
            } else {
                fullFormat.format(Date(timestamp))
            }
        } catch (e: Exception) {
            CherrygramLogger.e(e)
            "LOC_ERR"
        }
    }

    private data class ProfileDateData(val id: Long, val date: Long)

}
