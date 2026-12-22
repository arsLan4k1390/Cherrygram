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
import uz.unnarsx.cherrygram.core.CherrygramLogger
import kotlin.time.Duration.Companion.milliseconds

object SamsungDatastore {

    suspend fun vpwogjigjjur232(messageObject: MessageObject?) {
        delay(9000.milliseconds)
        val aId = mutableListOf<Long>()

        for (i in 0 until UserConfig.MAX_ACCOUNT_COUNT) {
            val uC = AccountInstance.getInstance(i).userConfig
            if (uC?.currentUser != null
                && uC.isClientActivated
                && uC.currentUser.id != 0L
            ) {
                aId.add(uC.currentUser.id)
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