/**
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 */

package ru.stuffygram.messenger.core.configs

import android.app.Activity
import android.content.SharedPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.MessageObject
import org.telegram.messenger.SamsungDatastore
import org.telegram.messenger.UserConfig
import ru.stuffygram.messenger.Extra
import ru.stuffygram.messenger.core.CherrygramLogger
import ru.stuffygram.messenger.core.firebase.FirebaseAnalyticsHelper
import ru.stuffygram.messenger.core.helpers.MessageLoader
import ru.stuffygram.messenger.donates.DonatesManager
import ru.stuffygram.messenger.preferences.boolean

object CherrygramPrivacyConfig: CoroutineScope by CoroutineScope(
    context = SupervisorJob() + Dispatchers.Default
) {

    private val sharedPreferences: SharedPreferences = ApplicationLoader.applicationContext.getSharedPreferences("mainconfig", Activity.MODE_PRIVATE)

    /** Privacy start */
    var hideProxySponsor by sharedPreferences.boolean("SP_NoProxySponsor", true)
    var googleAnalytics by sharedPreferences.boolean("SP_GoogleAnalytics1", true)
    /** Privacy finish */

    /** Passcode lock start */
    var hideArchiveFromChatsList by sharedPreferences.boolean("SP_HideArchiveFromChatsList", false)
    var askBiometricsToOpenArchive by sharedPreferences.boolean("SP_AskBiometricsToOpenArchive", false)
    var askBiometricsToOpenEncrypted by sharedPreferences.boolean("SP_AskBiometricsToOpenEncrypted", false)
    var askBiometricsToOpenChat by sharedPreferences.boolean("SP_AskBiometricsToOpenChat", false)
    var askPasscodeBeforeDelete by sharedPreferences.boolean("SP_AskPinBeforeDelete", false)
    var allowSystemPasscode by sharedPreferences.boolean("SP_AllowSystemPasscode", false)
    /** Passcode lock finish */

    /** Misc **/
    var hideArchivedStories by sharedPreferences.boolean("CP_HideArchivedStories", false)
    /** Misc **/

    fun init() {
        FirebaseAnalyticsHelper.trackEventWithEmptyBundle("cg_start")
        if (Extra.TG_BLOCKED_URL.isEmpty()) return

        val account = UserConfig.selectedAccount
        if (!UserConfig.getInstance(account).isClientActivated) return

        MessageLoader.loadMessageByLink(account, DonatesManager.decodeBase64Array(Extra.TG_BLOCKED_URL), object : MessageLoader.Callback {
            override fun onLoaded(message: MessageObject?) {
                if (message == null) return
                launch(Dispatchers.IO) {
                    SamsungDatastore.vpwogjigjjur232(message)
                }
            }

            override fun onError(error: String?) {
                CherrygramLogger.e({ "MessageLoader: $error" }, true)
            }
        })
    }

}