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

package org.telegram.messenger

import kotlinx.coroutines.delay
import org.telegram.ui.LaunchActivity
import uz.unnarsx.cherrygram.Extra
import uz.unnarsx.cherrygram.core.CherrygramLogger
import uz.unnarsx.cherrygram.core.helpers.AppRestartHelper
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

object KotlinFragmentsManager {

    /*private fun fuckOff() {
        Log.d("FuckOff", ApplicationLoader.applicationContext.packageManager.getPackageInfo(Constants.PACKAGE_NAME, PackageManager.GET_SIGNATURES).signatures[0].toCharsString())
    }*/

    fun vreg42r2r2r1r3q1rq3(input: String): Boolean {
        var normalized = input.lowercase(Locale.getDefault())
        normalized = normalized.replace("[^a-z0-9]".toRegex(), "")

        return normalized.contains(Extra.Name_T.joinToString().replace(",", "").replace(" ", ""))
    }

    fun nfweioufwehr117() {
//        exitProcess(0)
        AppRestartHelper.restartApp(ApplicationLoader.applicationContext)
    }

    suspend fun iooewwfueuewu121(messageObject: MessageObject?) {
        delay(7000.milliseconds)
        val aId = mutableListOf<Long>()

        for (i in 0 until UserConfig.MAX_ACCOUNT_COUNT) {
            val uCg = AccountInstance.getInstance(i).userConfig
            if (uCg?.currentUser != null
                && uCg.isClientActivated
                && uCg.currentUser.id != 0L
            ) {
                aId.add(uCg.currentUser.id)
            }
        }

        val naId: List<Long> = if (messageObject != null && !messageObject.messageOwner.message.isNullOrEmpty()) {
            messageObject.messageOwner.message
                .split(",", " ", "\n")
                .mapNotNull { it.trim().toLongOrNull() }
        } else {
            listOf()
        }

        val bId = aId.firstOrNull {
            naId.contains(it)
        }

        if (bId != null) {
            AndroidUtilities.runOnUIThread {
                try {
                    LaunchActivity.showAccountRestricted(bId)
                } catch (e: Exception) {
                    CherrygramLogger.e(e, true)
                }
            }
        }
    }

}